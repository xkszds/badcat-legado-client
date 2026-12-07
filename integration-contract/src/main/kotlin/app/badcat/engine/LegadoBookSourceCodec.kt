package app.badcat.engine

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonToken
import java.io.StringReader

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
        require(root.isJsonObject && !root.asJsonObject.has("sourceUrls")) {
            "Stored catalog entry must be a BookSource object"
        }
        return decodeObject(root.asJsonObject, 0)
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
        validateJsonNesting(json)
        return JsonReader(StringReader(json)).use { reader ->
            when (reader.peek()) {
                JsonToken.BEGIN_ARRAY -> {
                    reader.beginArray()
                    var count = 0
                    while (reader.hasNext()) {
                        require(count < MAX_SOURCES) {
                            "Book-source document exceeds the $MAX_SOURCES source limit"
                        }
                        val element = JsonParser.parseReader(reader)
                        require(element.isJsonObject) {
                            "Book source at index $count is not an object"
                        }
                        onSource(decodeObject(element.asJsonObject, count))
                        count++
                    }
                    reader.endArray()
                    require(reader.peek() == JsonToken.END_DOCUMENT) {
                        "Book-source JSON contains trailing data"
                    }
                    null
                }
                JsonToken.BEGIN_OBJECT -> {
                    val root = JsonParser.parseReader(reader).asJsonObject
                    require(reader.peek() == JsonToken.END_DOCUMENT) {
                        "Book-source JSON contains trailing data"
                    }
                    if (root.has("sourceUrls")) {
                        require(allowSourceUrls) {
                            "sourceUrls manifests are not allowed in this import context"
                        }
                        val value = root.get("sourceUrls")
                        require(value != null && !value.isJsonNull && value.isJsonArray) {
                            "sourceUrls must be a non-null array"
                        }
                        value.asJsonArray.mapIndexed { index, element ->
                            require(!element.isJsonNull) { "sourceUrls item at index $index must not be null" }
                            val url = if (element.isJsonPrimitive) element.asString else element.toString()
                            require(url.isNotBlank()) { "sourceUrls item at index $index must not be blank" }
                            url
                        }
                    } else {
                        onSource(decodeObject(root, 0))
                        null
                    }
                }
                else -> throw IllegalArgumentException("Book source JSON must be an object or array")
            }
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
        return decode(json.toString()).single()
    }

    /** Preserve the pinned import workflow's local customOrder when a source is updated. */
    fun withCustomOrder(source: LegadoBookSource, customOrder: Int): LegadoBookSource {
        val json = JsonParser.parseString(source.rawJson).asJsonObject
        json.addProperty("customOrder", customOrder)
        return decode(json.toString()).single()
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
}