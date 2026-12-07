package app.badcat.engine

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonToken
import com.google.gson.stream.JsonWriter
import java.io.StringReader
import java.io.Reader
import java.io.StringWriter
import java.io.FilterReader

/** Metadata used by the import update-selection merge without materializing a full source model. */
data class LegadoBookSourceMergeMetadata(
    val sourceId: String,
    val lastUpdateTime: Long,
    val customOrder: Int,
)

/**
 * A source descriptor retains the complete upstream JSON document.
 *
 * Legado's BookSource contains many nested rule models and script fields. Keeping
 * the original JSON avoids silently dropping fields this host does not yet model.
 */
data class LegadoBookSource(
    val sourceId: String,
    val name: String,
    val group: String?,
    val sourceType: Int,
    val enabled: Boolean,
    val enabledExplore: Boolean,
    val enabledCookieJar: Boolean?,
    val header: String?,
    val jsLib: String?,
    val loginUrl: String?,
    val loginUi: String?,
    val loginCheckJs: String?,
    val coverDecodeJs: String?,
    val bookUrlPattern: String?,
    val bookSourceComment: String?,
    val variableComment: String?,
    val exploreUrl: String?,
    val exploreScreen: String?,
    val lastUpdateTime: Long,
    val respondTime: Long,
    val weight: Int,
    val searchUrl: String?,
    val mainJs: String?,
    val ruleExploreJson: String?,
    val ruleSearchJson: String?,
    val ruleBookInfoJson: String?,
    val ruleTocJson: String?,
    val ruleContentJson: String?,
    val ruleReviewJson: String?,
    val eventListener: Boolean,
    val customButton: Boolean,
    val rawJson: String,
    val concurrentRate: String? = null,
    /** Upstream BookSource.customOrder; kept at the end to preserve positional host callers. */
    val customOrder: Int = 0,
) {
    fun toEngineSource(): BookSource = BookSource(
        id = sourceId,
        name = name,
        baseUrl = sourceId,
        enabled = enabled,
        group = group,
        sourceType = sourceType,
        enabledExplore = enabledExplore,
        enabledCookieJar = enabledCookieJar,
        header = header,
        jsLib = jsLib,
        loginUrl = loginUrl,
        loginUi = loginUi,
        loginCheckJs = loginCheckJs,
        coverDecodeJs = coverDecodeJs,
        bookUrlPattern = bookUrlPattern,
        bookSourceComment = bookSourceComment,
        variableComment = variableComment,
        exploreUrl = exploreUrl,
        exploreScreen = exploreScreen,
        lastUpdateTime = lastUpdateTime,
        respondTime = respondTime,
        weight = weight,
        searchUrl = searchUrl,
        mainJs = mainJs,
        ruleExploreJson = ruleExploreJson,
        ruleSearchJson = ruleSearchJson,
        ruleBookInfoJson = ruleBookInfoJson,
        ruleTocJson = ruleTocJson,
        ruleContentJson = ruleContentJson,
        ruleReviewJson = ruleReviewJson,
        eventListener = eventListener,
        customButton = customButton,
        rawJson = rawJson,
        concurrentRate = concurrentRate,
        customOrder = customOrder,
    )
}

sealed interface LegadoBookSourceImportDocument {
    data class Sources(val items: List<LegadoBookSource>) : LegadoBookSourceImportDocument
    data class SourceUrls(val items: List<String>) : LegadoBookSourceImportDocument
}

object LegadoBookSourceCodec {

    const val MAX_IMPORT_BYTES = 32 * 1024 * 1024
    const val MAX_SOURCES = 5_000
    const val MAX_JSON_NESTING = 64
    const val MAX_FIELDS_PER_SOURCE = 512

    /** Count UTF-8 bytes without allocating a second byte array for a large input String. */
    fun utf8Size(value: String): Long {
        var size = 0L
        var index = 0
        while (index < value.length) {
            val char = value[index]
            size += when {
                char.code <= 0x7f -> 1L
                char.code <= 0x7ff -> 2L
                Character.isHighSurrogate(char) &&
                    index + 1 < value.length && Character.isLowSurrogate(value[index + 1]) -> {
                    index++
                    4L
                }
                Character.isSurrogate(char) -> 1L
                else -> 3L
            }
            if (size > MAX_IMPORT_BYTES) return size
            index++
        }
        return size
    }

    /** Decode bounded UTF-8 documents without silently replacing malformed byte sequences. */
    fun decodeUtf8ToString(bytes: ByteArray): String {
        require(bytes.size <= MAX_IMPORT_BYTES) {
            "Book-source JSON exceeds the 32 MiB import limit"
        }
        return Charsets.UTF_8.newDecoder()
            .onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
            .onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT)
            .decode(java.nio.ByteBuffer.wrap(bytes))
            .toString()
    }

    /** Decode one stored catalog object while streaming a large catalog from disk. */
    fun decodeSingleSourceObject(json: String): LegadoBookSource {
        require(utf8Size(json) <= MAX_IMPORT_BYTES) {
            "Book-source JSON exceeds the 32 MiB import limit"
        }
        validateJsonNesting(json)
        val root = JsonParser.parseString(json)
        require(root.isJsonObject) { "Stored catalog entry must be a BookSource object" }
        return decodeSingleSourceObject(root.asJsonObject)
    }

    /**
     * Decode one bounded staged record directly from a Reader. The caller owns the
     * Reader; nesting and trailing-data checks remain identical to other import paths.
     */
    fun decodeSingleSourceObject(reader: Reader): LegadoBookSource =
        decodeSingleSourceObjectFromReader(reader, customOrderOverride = null)

    /**
     * Apply a local import preference while the staged JSON tree is already parsed,
     * before constructing the BookSource model and canonical rawJson string.
     */
    fun decodeSingleSourceObject(reader: Reader, customOrderOverride: Int): LegadoBookSource =
        decodeSingleSourceObjectFromReader(reader, customOrderOverride)

    private fun decodeSingleSourceObjectFromReader(
        reader: Reader,
        customOrderOverride: Int?,
    ): LegadoBookSource {
        val jsonReader = newValidatedJsonReader(reader)
        val root = JsonParser.parseReader(jsonReader)
        require(jsonReader.peek() == JsonToken.END_DOCUMENT) {
            "Stored catalog entry contains trailing data"
        }
        require(root.isJsonObject) { "Stored catalog entry must be a BookSource object" }
        val source = root.asJsonObject
        if (customOrderOverride != null) {
            source.addProperty("customOrder", customOrderOverride)
        }
        return decodeSingleSourceObject(source)
    }

    /** Decode an object already parsed by the validated streaming catalog reader. */
    fun decodeSingleSourceObject(root: JsonObject): LegadoBookSource {
        require(!root.has("sourceUrls")) {
            "Stored catalog entry must be a BookSource object"
        }
        return decodeObject(root, 0)
    }

    /**
     * Validate a stored source and read only the fields needed for import conflict
     * resolution. This deliberately avoids constructing rule/script model fields and
     * the duplicate rawJson string when the existing descriptor wins.
     */
    fun readMergeMetadata(root: JsonObject): LegadoBookSourceMergeMetadata {
        require(!root.has("sourceUrls")) {
            "Stored catalog entry must be a BookSource object"
        }
        require(root.entrySet().size <= MAX_FIELDS_PER_SOURCE) {
            "Book source exceeds the $MAX_FIELDS_PER_SOURCE field limit"
        }
        validateKnownFieldTypes(root, 0)
        val sourceId = root.stringOrNull("bookSourceUrl")
            ?.takeIf(String::isNotBlank)
            ?: throw IllegalArgumentException("Book source has no bookSourceUrl")
        if (root.has("bookSourceName") && root.get("bookSourceName").isJsonNull) {
            throw IllegalArgumentException("Book source '$sourceId' has a null bookSourceName")
        }
        return LegadoBookSourceMergeMetadata(
            sourceId = sourceId,
            lastUpdateTime = root.longOrDefault("lastUpdateTime", 0L),
            customOrder = root.intOrDefault("customOrder", 0),
        )
    }

    /**
     * Copy one already-persisted canonical source object from JsonReader to JsonWriter
     * while reading only merge metadata. Catalog entries are canonical JsonObject output,
     * so duplicate object keys cannot occur in valid on-disk records. Rejecting such a
     * duplicate treats a tampered/non-canonical local catalog as corrupt instead of
     * silently changing its meaning during a streaming rewrite.
     */
    fun copyStoredSourceForMerge(
        reader: JsonReader,
        writer: JsonWriter,
    ): LegadoBookSourceMergeMetadata {
        require(reader.peek() == JsonToken.BEGIN_OBJECT) {
            "Stored book-source entry is not an object"
        }
        reader.beginObject()
        writer.beginObject()
        val fieldNames = HashSet<String>()
        var sourceId: String? = null
        var lastUpdateTime = 0L
        var customOrder = 0
        var hasSourceName = false
        var sourceNameIsNull = false

        while (reader.hasNext()) {
            val key = reader.nextName()
            require(fieldNames.add(key)) {
                "Stored book-source entry contains a duplicate '$key' field"
            }
            require(fieldNames.size <= MAX_FIELDS_PER_SOURCE) {
                "Stored book-source entry exceeds the $MAX_FIELDS_PER_SOURCE field limit"
            }
            require(key != "sourceUrls") {
                "Stored catalog entry must be a BookSource object"
            }
            writer.name(key)
            when (key) {
                "bookSourceUrl" -> {
                    val token = reader.peek()
                    if (token == JsonToken.BEGIN_OBJECT || token == JsonToken.BEGIN_ARRAY) {
                        val capture = StringWriter()
                        val captureWriter = newCanonicalJsonWriter(capture)
                        copyJsonValue(reader, listOf(writer, captureWriter))
                        captureWriter.flush()
                        sourceId = capture.toString()
                    } else {
                        sourceId = copyJsonValue(reader, listOf(writer)).text
                    }
                }
                "bookSourceName" -> {
                    hasSourceName = true
                    sourceNameIsNull = reader.peek() == JsonToken.NULL
                    copyJsonValue(reader, listOf(writer))
                }
                "enabled", "enabledExplore", "enabledCookieJar", "enabledReview",
                "eventListener", "customButton" -> {
                    val value = copyJsonValue(reader, listOf(writer))
                    require(value.kind == JsonToken.NULL || value.kind == JsonToken.BOOLEAN) {
                        "Stored book source has a non-boolean '$key' field"
                    }
                }
                "bookSourceType", "customOrder", "weight" -> {
                    val value = copyJsonValue(reader, listOf(writer))
                    require(value.kind == JsonToken.NULL || (
                        value.kind == JsonToken.NUMBER &&
                            runCatching { java.math.BigDecimal(value.text).intValueExact() }.isSuccess
                        )
                    ) {
                        "Stored book source has an invalid '$key' field"
                    }
                    if (key == "customOrder" && value.kind == JsonToken.NUMBER) {
                        customOrder = java.math.BigDecimal(value.text).intValueExact()
                    }
                }
                "lastUpdateTime", "respondTime" -> {
                    val value = copyJsonValue(reader, listOf(writer))
                    require(value.kind == JsonToken.NULL || (
                        value.kind == JsonToken.NUMBER &&
                            runCatching { java.math.BigDecimal(value.text).longValueExact() }.isSuccess
                        )
                    ) {
                        "Stored book source has an invalid '$key' field"
                    }
                    if (key == "lastUpdateTime" && value.kind == JsonToken.NUMBER) {
                        lastUpdateTime = java.math.BigDecimal(value.text).longValueExact()
                    }
                }
                "ruleExplore", "ruleSearch", "ruleBookInfo", "ruleToc", "ruleContent", "ruleReview" -> {
                    when (reader.peek()) {
                        JsonToken.NULL -> {
                            reader.nextNull()
                            writer.nullValue()
                        }
                        JsonToken.BEGIN_OBJECT -> {
                            var maxBatchSize: CopiedJsonValue? = null
                            copyJsonValue(reader, listOf(writer)) { field, value ->
                                if (key == "ruleContent" && field == "maxBatchSize") {
                                    maxBatchSize = value
                                }
                            }
                            if (key == "ruleContent") validateCopiedMaxBatchSize(maxBatchSize)
                        }
                        JsonToken.STRING -> {
                            val ruleText = reader.nextString()
                            writer.value(ruleText)
                            val parsed = runCatching { JsonParser.parseString(ruleText) }.getOrNull()
                            require(parsed?.isJsonObject == true) {
                                "Stored book source has an invalid '$key' rule object"
                            }
                            if (key == "ruleContent") {
                                parsed.asJsonObject.get("maxBatchSize")?.let { batch ->
                                    require(batch.isJsonNull || (
                                        batch.isJsonPrimitive && batch.asJsonPrimitive.isNumber &&
                                            runCatching { batch.asBigDecimal.intValueExact() }.isSuccess
                                        )
                                    ) {
                                        "Stored book source has an invalid 'ruleContent.maxBatchSize' field"
                                    }
                                }
                            }
                        }
                        else -> {
                            copyJsonValue(reader, listOf(writer))
                            throw IllegalArgumentException("Stored book source has an invalid '$key' rule object")
                        }
                    }
                }
                else -> copyJsonValue(reader, listOf(writer))
            }
        }
        reader.endObject()
        writer.endObject()

        val id = sourceId?.takeIf(String::isNotBlank)
            ?: throw IllegalArgumentException("Book source has no bookSourceUrl")
        require(!hasSourceName || !sourceNameIsNull) {
            "Book source '$id' has a null bookSourceName"
        }
        return LegadoBookSourceMergeMetadata(id, lastUpdateTime, customOrder)
    }

    private data class CopiedJsonValue(
        val kind: JsonToken,
        val text: String? = null,
    )

    private fun validateCopiedMaxBatchSize(value: CopiedJsonValue?) {
        if (value == null || value.kind == JsonToken.NULL) return
        require(value.kind == JsonToken.NUMBER &&
            runCatching { java.math.BigDecimal(value.text).intValueExact() }.isSuccess
        ) {
            "Stored book source has an invalid 'ruleContent.maxBatchSize' field"
        }
    }

    private fun newCanonicalJsonWriter(writer: java.io.Writer): JsonWriter =
        JsonWriter(writer).apply {
            setLenient(true)
            setSerializeNulls(true)
            setHtmlSafe(false)
        }

    private fun copyJsonValue(
        reader: JsonReader,
        writers: List<JsonWriter>,
        onRootObjectField: ((String, CopiedJsonValue) -> Unit)? = null,
    ): CopiedJsonValue = when (reader.peek()) {
        JsonToken.BEGIN_OBJECT -> {
            reader.beginObject()
            writers.forEach { it.beginObject() }
            while (reader.hasNext()) {
                val name = reader.nextName()
                writers.forEach { it.name(name) }
                val value = copyJsonValue(reader, writers)
                onRootObjectField?.invoke(name, value)
            }
            reader.endObject()
            writers.forEach { it.endObject() }
            CopiedJsonValue(JsonToken.BEGIN_OBJECT)
        }
        JsonToken.BEGIN_ARRAY -> {
            reader.beginArray()
            writers.forEach { it.beginArray() }
            while (reader.hasNext()) copyJsonValue(reader, writers)
            reader.endArray()
            writers.forEach { it.endArray() }
            CopiedJsonValue(JsonToken.BEGIN_ARRAY)
        }
        JsonToken.STRING -> reader.nextString().let { value ->
            writers.forEach { it.value(value) }
            CopiedJsonValue(JsonToken.STRING, value)
        }
        JsonToken.NUMBER -> reader.nextString().let { value ->
            writers.forEach { it.jsonValue(value) }
            CopiedJsonValue(JsonToken.NUMBER, value)
        }
        JsonToken.BOOLEAN -> reader.nextBoolean().let { value ->
            writers.forEach { it.value(value) }
            CopiedJsonValue(JsonToken.BOOLEAN, value.toString())
        }
        JsonToken.NULL -> {
            reader.nextNull()
            writers.forEach { it.nullValue() }
            CopiedJsonValue(JsonToken.NULL)
        }
        else -> throw IllegalArgumentException("Unexpected JSON token in stored book source: ${reader.peek()}")
    }

    /** Decode a document containing BookSource objects only; URL manifests are not sources. */
    fun decode(json: String): List<LegadoBookSource> =
        when (val document = decodeImportDocument(json, allowSourceUrls = false)) {
            is LegadoBookSourceImportDocument.Sources -> document.items
            is LegadoBookSourceImportDocument.SourceUrls ->
                throw IllegalArgumentException("sourceUrls manifest is not a BookSource object")
        }

    /**
     * Stream a source object/array to [onSource]. Returns a sourceUrls manifest when present,
     * otherwise null. Array elements are parsed and released one at a time.
     */
    fun forEachImportDocument(
        json: String,
        allowSourceUrls: Boolean = true,
        onSource: (LegadoBookSource) -> Unit,
    ): List<String>? {
        require(utf8Size(json) <= MAX_IMPORT_BYTES) {
            "Book-source JSON exceeds the 32 MiB import limit"
        }
        return forEachImportDocument(StringReader(json), allowSourceUrls, onSource)
    }

    /**
     * Create a JsonReader that enforces the shared nesting ceiling while reading a
     * persisted or imported JSON document. The caller owns the returned reader.
     */
    fun newValidatedJsonReader(
        reader: Reader,
        ignoreTopLevelArrayDepth: Boolean = false,
    ): JsonReader = JsonReader(JsonNestingValidatingReader(reader, ignoreTopLevelArrayDepth))

    /**
     * Reader-based counterpart used by file/network import. JSON arrays are decoded one
     * object at a time; unknown/script/rule fields are retained only for the current item.
     * The caller owns and closes [reader] and must enforce the aggregate byte budget.
     */
    fun forEachImportDocument(
        reader: Reader,
        allowSourceUrls: Boolean = true,
        onSource: (LegadoBookSource) -> Unit,
    ): List<String>? = forEachImportDocumentBounded(reader, allowSourceUrls, MAX_SOURCES, onSource)

    /** Reader-based parser with an explicit sourceUrls ceiling for import coordinators. */
    fun forEachImportDocumentBounded(
        reader: Reader,
        allowSourceUrls: Boolean,
        maxSourceUrls: Int,
        onSource: (LegadoBookSource) -> Unit,
    ): List<String>? {
        require(maxSourceUrls in 0..MAX_SOURCES) { "Invalid sourceUrls count limit" }
        val jsonReader = newValidatedJsonReader(reader)
        return when (jsonReader.peek()) {
            JsonToken.BEGIN_ARRAY -> {
                jsonReader.beginArray()
                var count = 0
                while (jsonReader.hasNext()) {
                    require(count < MAX_SOURCES) {
                        "Book-source document exceeds the $MAX_SOURCES source limit"
                    }
                    val element = JsonParser.parseReader(jsonReader)
                    require(element.isJsonObject) {
                        "Book source at index $count is not an object"
                    }
                    onSource(decodeObject(element.asJsonObject, count))
                    count++
                }
                jsonReader.endArray()
                require(jsonReader.peek() == JsonToken.END_DOCUMENT) {
                    "Book-source JSON contains trailing data"
                }
                null
            }
            JsonToken.BEGIN_OBJECT -> {
                jsonReader.beginObject()
                val source = JsonObject()
                var sourceUrls: List<String>? = null
                while (jsonReader.hasNext()) {
                    val name = jsonReader.nextName()
                    if (name != "sourceUrls") {
                        source.add(name, JsonParser.parseReader(jsonReader))
                    } else {
                        require(allowSourceUrls) {
                            "sourceUrls manifests are not allowed in this import context"
                        }
                        require(jsonReader.peek() == JsonToken.BEGIN_ARRAY) {
                            "sourceUrls must be a non-null array"
                        }
                        jsonReader.beginArray()
                        val urls = ArrayList<String>(minOf(maxSourceUrls, 32))
                        while (jsonReader.hasNext()) {
                            require(urls.size < maxSourceUrls) {
                                "sourceUrls manifest exceeds the $maxSourceUrls URL limit"
                            }
                            val element = JsonParser.parseReader(jsonReader)
                            require(!element.isJsonNull) {
                                "sourceUrls item at index ${urls.size} must not be null"
                            }
                            val url = if (element.isJsonPrimitive) element.asString else element.toString()
                            require(url.isNotBlank()) {
                                "sourceUrls item at index ${urls.size} must not be blank"
                            }
                            urls += url
                        }
                        jsonReader.endArray()
                        sourceUrls = urls
                    }
                }
                jsonReader.endObject()
                require(jsonReader.peek() == JsonToken.END_DOCUMENT) {
                    "Book-source JSON contains trailing data"
                }
                sourceUrls ?: run {
                    onSource(decodeObject(source, 0))
                    null
                }
            }
            else -> throw IllegalArgumentException("Book source JSON must be an object or array")
        }
    }

    /** Compatibility list API retained for existing callers and tests. */
    fun decodeImportDocument(
        json: String,
        allowSourceUrls: Boolean = true,
    ): LegadoBookSourceImportDocument {
        val sources = ArrayList<LegadoBookSource>()
        val urls = forEachImportDocument(json, allowSourceUrls) { sources += it }
        return if (urls == null) {
            LegadoBookSourceImportDocument.Sources(sources)
        } else {
            LegadoBookSourceImportDocument.SourceUrls(urls)
        }
    }

    fun withEnabled(source: LegadoBookSource, enabled: Boolean): LegadoBookSource {
        val json = JsonParser.parseString(source.rawJson).asJsonObject
        json.addProperty("enabled", enabled)
        return decodeSingleSourceObject(json)
    }

    /** Preserve the pinned import workflow's local customOrder when a source is updated. */
    fun withCustomOrder(source: LegadoBookSource, customOrder: Int): LegadoBookSource {
        val json = JsonParser.parseString(source.rawJson).asJsonObject
        json.addProperty("customOrder", customOrder)
        return decodeSingleSourceObject(json)
    }

    fun encode(sources: List<LegadoBookSource>): String {
        require(sources.size <= MAX_SOURCES) {
            "Book-source export exceeds the $MAX_SOURCES source limit"
        }
        val duplicateIds = sources.groupingBy { it.sourceId }.eachCount().filterValues { it > 1 }.keys
        require(duplicateIds.isEmpty()) {
            "Duplicate bookSourceUrl values: ${duplicateIds.joinToString()}"
        }
        val array = JsonArray()
        sources.forEach { source ->
            val parsed = JsonParser.parseString(source.rawJson)
            require(parsed.isJsonObject) { "Stored source JSON is not an object: ${source.sourceId}" }
            array.add(parsed)
        }
        return array.toString().also { encoded ->
            require(encoded.toByteArray(Charsets.UTF_8).size <= MAX_IMPORT_BYTES) {
                "Book-source export exceeds the 32 MiB size limit"
            }
        }
    }

    private fun validateJsonNesting(json: String) {
        var depth = 0
        var inString = false
        var escaped = false
        for (char in json) {
            if (inString) {
                when {
                    escaped -> escaped = false
                    char == '\\' -> escaped = true
                    char == '"' -> inString = false
                }
                continue
            }
            when (char) {
                '"' -> inString = true
                '{', '[' -> {
                    depth++
                    require(depth <= MAX_JSON_NESTING) {
                        "Book-source JSON exceeds the maximum nesting depth of $MAX_JSON_NESTING"
                    }
                }
                '}', ']' -> {
                    depth--
                    require(depth >= 0) { "Book-source JSON has unbalanced container delimiters" }
                }
            }
        }
        require(!inString && depth == 0) { "Book-source JSON has unterminated strings or containers" }
    }

    private fun decodeObject(source: JsonObject, index: Int): LegadoBookSource {
        require(source.entrySet().size <= MAX_FIELDS_PER_SOURCE) {
            "Book source at index $index exceeds the $MAX_FIELDS_PER_SOURCE field limit"
        }
        validateKnownFieldTypes(source, index)
        val sourceId = source.stringOrNull("bookSourceUrl")
            ?.takeIf(String::isNotBlank)
            ?: throw IllegalArgumentException("Book source at index $index has no bookSourceUrl")
        val name = source.stringOrNull("bookSourceName")
            ?: if (!source.has("bookSourceName")) {
                ""
            } else {
                throw IllegalArgumentException("Book source '$sourceId' has a null bookSourceName")
            }

        return LegadoBookSource(
            sourceId = sourceId,
            name = name,
            group = source.stringOrNull("bookSourceGroup"),
            sourceType = source.intOrDefault("bookSourceType", 0),
            enabled = source.booleanOrDefault("enabled", true),
            enabledExplore = source.booleanOrDefault("enabledExplore", true),
            enabledCookieJar = source.nullableBooleanOrDefault("enabledCookieJar", true),
            header = source.stringOrNull("header"),
            jsLib = source.stringOrNull("jsLib"),
            loginUrl = source.stringOrNull("loginUrl"),
            loginUi = source.stringOrNull("loginUi"),
            loginCheckJs = source.stringOrNull("loginCheckJs"),
            coverDecodeJs = source.stringOrNull("coverDecodeJs"),
            bookUrlPattern = source.stringOrNull("bookUrlPattern"),
            bookSourceComment = source.stringOrNull("bookSourceComment"),
            variableComment = source.stringOrNull("variableComment"),
            exploreUrl = source.stringOrNull("exploreUrl"),
            exploreScreen = source.stringOrNull("exploreScreen"),
            lastUpdateTime = source.longOrDefault("lastUpdateTime", 0L),
            respondTime = source.longOrDefault("respondTime", 180000L),
            weight = source.intOrDefault("weight", 0),
            searchUrl = source.stringOrNull("searchUrl"),
            mainJs = source.stringOrNull("mainJs"),
            concurrentRate = source.stringOrNull("concurrentRate"),
            customOrder = source.intOrDefault("customOrder", 0),
            ruleExploreJson = source.objectOrNull("ruleExplore"),
            ruleSearchJson = source.objectOrNull("ruleSearch"),
            ruleBookInfoJson = source.objectOrNull("ruleBookInfo"),
            ruleTocJson = source.objectOrNull("ruleToc"),
            ruleContentJson = source.objectOrNull("ruleContent"),
            ruleReviewJson = source.objectOrNull("ruleReview"),
            eventListener = source.booleanOrDefault("eventListener", false),
            customButton = source.booleanOrDefault("customButton", false),
            rawJson = source.toString(),
        )
    }

    private fun validateKnownFieldTypes(source: JsonObject, index: Int) {
        // Pinned Legado's StringJsonDeserializer accepts all JSON value shapes:
        // primitives use asString, null stays null, arrays/objects become compact JSON.
        listOf(
            "enabled", "enabledExplore", "enabledCookieJar", "enabledReview",
            "eventListener", "customButton",
        ).forEach { key ->
            val value = source.get(key) ?: return@forEach
            require(value.isJsonNull || (value.isJsonPrimitive && value.asJsonPrimitive.isBoolean)) {
                "Book source at index $index has a non-boolean '$key' field"
            }
        }
        val integerFields = mapOf(
            "bookSourceType" to Int.MIN_VALUE..Int.MAX_VALUE,
            "customOrder" to Int.MIN_VALUE..Int.MAX_VALUE,
            "weight" to Int.MIN_VALUE..Int.MAX_VALUE,
        )
        integerFields.forEach { (key, range) ->
            source.get(key)?.let { value ->
                require(value.isJsonNull || (
                    value.isJsonPrimitive && value.asJsonPrimitive.isNumber &&
                        runCatching { value.asBigDecimal.intValueExact() }.getOrNull()?.let(range::contains) == true
                    )
                ) {
                    "Book source at index $index has an invalid '$key' field"
                }
            }
        }
        listOf("lastUpdateTime", "respondTime").forEach { key ->
            source.get(key)?.let { value ->
                require(value.isJsonNull || (
                    value.isJsonPrimitive && value.asJsonPrimitive.isNumber &&
                        runCatching { value.asBigDecimal.longValueExact() }.isSuccess
                    )
                ) {
                    "Book source at index $index has an invalid '$key' field"
                }
            }
        }
        listOf(
            "ruleExplore", "ruleSearch", "ruleBookInfo", "ruleToc", "ruleContent", "ruleReview",
        ).forEach { key ->
            val value = source.get(key) ?: return@forEach
            require(value.isJsonNull || value.isJsonObject || (
                value.isJsonPrimitive && value.asJsonPrimitive.isString &&
                    runCatching {
                        com.google.gson.JsonParser.parseString(value.asString).isJsonObject
                    }.getOrDefault(false)
                )
            ) {
                "Book source at index $index has an invalid '$key' rule object"
            }
        }
        source.get("ruleContent")?.let { value ->
            if (value.isJsonObject || (value.isJsonPrimitive && value.asJsonPrimitive.isString)) {
                val rule = runCatching {
                    if (value.isJsonObject) value.asJsonObject
                    else JsonParser.parseString(value.asString).asJsonObject
                }.getOrNull() ?: return@let
                rule.get("maxBatchSize")?.let { batchSize ->
                    require(batchSize.isJsonNull || (
                        batchSize.isJsonPrimitive && batchSize.asJsonPrimitive.isNumber &&
                            runCatching { batchSize.asBigDecimal.intValueExact() }.isSuccess
                        )
                    ) {
                        "Book source at index $index has an invalid 'ruleContent.maxBatchSize' field"
                    }
                }
            }
        }
    }

    private fun JsonObject.stringOrNull(key: String): String? {
        val value = get(key) ?: return null
        return when {
            value.isJsonNull -> null
            value.isJsonPrimitive -> value.asJsonPrimitive.asString
            else -> value.toString()
        }
    }

    private fun JsonObject.intOrDefault(key: String, default: Int): Int {
        val value: JsonElement = get(key) ?: return default
        return runCatching { value.asInt }.getOrDefault(default)
    }

    private fun JsonObject.longOrDefault(key: String, default: Long): Long {
        val value: JsonElement = get(key) ?: return default
        return runCatching { value.asLong }.getOrDefault(default)
    }


    private fun JsonObject.nullableBooleanOrDefault(key: String, default: Boolean): Boolean? {
        val value = get(key) ?: return default
        return if (value.isJsonNull) null else runCatching { value.asBoolean }.getOrDefault(default)
    }

    private fun JsonObject.booleanOrDefault(key: String, default: Boolean): Boolean {
        val value: JsonElement = get(key) ?: return default
        return runCatching { value.asBoolean }.getOrDefault(default)
    }

    private fun JsonObject.objectOrNull(key: String): String? {
        val value = get(key) ?: return null
        return when {
            value.isJsonObject -> value.asJsonObject.toString()
            value.isJsonPrimitive && value.asJsonPrimitive.isString ->
                com.google.gson.JsonParser.parseString(value.asString).asJsonObject.toString()
            else -> null
        }
    }

    /** Streaming equivalent of validateJsonNesting for Reader-based documents. */
    private class JsonNestingValidatingReader(
        reader: Reader,
        private val ignoreTopLevelArrayDepth: Boolean,
    ) : FilterReader(reader) {
        private var depth = 0
        private var ignoredRootArrayDepth = 0
        private var rootTokenSeen = false
        private var inString = false
        private var escaped = false
        private var finished = false

        override fun read(): Int {
            val value = super.read()
            if (value < 0) finish() else accept(value.toChar())
            return value
        }

        override fun read(buffer: CharArray, offset: Int, length: Int): Int {
            val count = super.read(buffer, offset, length)
            if (count < 0) {
                finish()
            } else {
                for (index in offset until offset + count) accept(buffer[index])
            }
            return count
        }

        private fun accept(char: Char) {
            if (!rootTokenSeen && !char.isWhitespace()) {
                rootTokenSeen = true
                if (ignoreTopLevelArrayDepth && char == '[') ignoredRootArrayDepth = 1
            }
            if (inString) {
                when {
                    escaped -> escaped = false
                    char == '\\' -> escaped = true
                    char == '"' -> inString = false
                }
                return
            }
            when (char) {
                '"' -> inString = true
                '{', '[' -> {
                    depth++
                    require(depth - ignoredRootArrayDepth <= LegadoBookSourceCodec.MAX_JSON_NESTING) {
                        "Book-source JSON exceeds the maximum nesting depth of $LegadoBookSourceCodec.MAX_JSON_NESTING"
                    }
                }
                '}', ']' -> {
                    depth--
                    require(depth >= 0) { "Book-source JSON has unbalanced container delimiters" }
                }
            }
        }

        private fun finish() {
            if (finished) return
            finished = true
            require(!inString && depth == 0) {
                "Book-source JSON has unterminated strings or containers"
            }
        }
    }

}