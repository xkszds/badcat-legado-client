package app.badcat.engine

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser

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
    val bookUrlPattern: String?,
    val customOrder: Int,
    val enabled: Boolean,
    val enabledExplore: Boolean,
    val enabledCookieJar: Boolean?,
    val concurrentRate: String?,
    val header: String?,
    val coverDecodeJs: String?,
    val bookSourceComment: String?,
    val variableComment: String?,
    val lastUpdateTime: Long,
    val respondTime: Long,
    val weight: Int,
    val jsLib: String?,
    val loginUrl: String?,
    val loginUi: String?,
    val loginCheckJs: String?,
    val exploreUrl: String?,
    val exploreScreen: String?,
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
        exploreUrl = exploreUrl,
        searchUrl = searchUrl,
        mainJs = mainJs,
        ruleExploreJson = ruleExploreJson,
        ruleSearchJson = ruleSearchJson,
        ruleBookInfoJson = ruleBookInfoJson,
        ruleTocJson = ruleTocJson,
        ruleContentJson = ruleContentJson,
        rawJson = LegadoBookSourceCodec.encodeSingle(this),
    )
}

object LegadoBookSourceCodec {

    const val MAX_IMPORT_BYTES = 5 * 1024 * 1024
    const val MAX_SOURCES = 2_000
    const val MAX_JSON_NESTING = 64
    const val MAX_FIELDS_PER_SOURCE = 512

    /** Decode bounded UTF-8 documents without silently replacing malformed byte sequences. */
    fun decodeUtf8ToString(bytes: ByteArray): String {
        require(bytes.size <= MAX_IMPORT_BYTES) {
            "Book-source JSON exceeds the 5 MiB import limit"
        }
        return Charsets.UTF_8.newDecoder()
            .onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
            .onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT)
            .decode(java.nio.ByteBuffer.wrap(bytes))
            .toString()
    }

    fun decode(json: String): List<LegadoBookSource> {
        // Use the shared bounded importer so single and array inputs retain each
        // original object slice instead of passing through JsonElement.toString().
        val imported = LegadoUpstreamModelJson.decodeBookSourceImport(
            json, allowSourceUrls = false
        )
        val entries = when (imported) {
            is LegadoBookSourceImportDocument.Sources -> imported.items
            is LegadoBookSourceImportDocument.SourceUrls ->
                throw IllegalArgumentException("Source URL wrappers are not book-source documents")
        }
        // Pinned Legado import accepts repeated source URLs; its Room DAO uses REPLACE.
        return entries.mapIndexed { index, source ->
            val rawObject = JsonParser.parseString(source.rawJson)
            require(rawObject.isJsonObject) {
                "Book source at index $index is not an object"
            }
            decodeObject(rawObject.asJsonObject, index, source.rawJson)
        }
    }

    fun withEnabled(source: LegadoBookSource, enabled: Boolean): LegadoBookSource {
        val original = LegadoUpstreamBookSource.decode(source.rawJson)
        val updated = original.copy(enabled = enabled)
        val updatedRaw = LegadoUpstreamModelJson.encodeLossless(source.rawJson, updated)
        return decode(updatedRaw).single()
    }

    fun encode(sources: List<LegadoBookSource>): String {
        require(sources.size <= MAX_SOURCES) {
            "Book-source export exceeds the $MAX_SOURCES source limit"
        }
        // Keep duplicate entries in the wire document; upstream DAO applies REPLACE on insert.
        val array = JsonArray()
        sources.forEach { source -> array.add(encodeSourceObject(source)) }
        return array.toString().also { encoded ->
            require(encoded.toByteArray(Charsets.UTF_8).size <= MAX_IMPORT_BYTES) {
                "Book-source export exceeds the 5 MiB size limit"
            }
        }
    }

    internal fun encodeSingle(source: LegadoBookSource): String =
        encodeSourceJson(source)

    private fun encodeSourceObject(source: LegadoBookSource): JsonObject {
        val encoded = JsonParser.parseString(encodeSourceJson(source))
        require(encoded.isJsonObject) { "Stored source JSON is not an object: ${source.sourceId}" }
        return encoded.asJsonObject
    }

    private fun encodeSourceJson(source: LegadoBookSource): String {
        val originalProjection = source.rawJson.takeIf { it.isNotBlank() }?.let { raw ->
            val root = JsonParser.parseString(raw)
            require(root.isJsonObject) { "Stored source JSON is not an object: ${source.sourceId}" }
            decodeObject(root.asJsonObject, 0, raw)
        }
        val baseline = source.rawJson.takeIf { it.isNotBlank() }
            ?.let(LegadoUpstreamBookSource::decode)
            ?: LegadoUpstreamBookSource()
        fun <T> keepWireWhenUnchanged(current: T, unchanged: Boolean, wireValue: T): T =
            if (unchanged) wireValue else current
        fun <T : Any> rule(json: String?, type: Class<T>): T? {
            if (json.isNullOrBlank()) return null
            val parsed = JsonParser.parseString(json)
            if (!parsed.isJsonObject) return null
            return LegadoUpstreamModelJson.gson.fromJson(parsed, type)
        }
        val original = originalProjection
        val projection = baseline.copy(
            bookSourceUrl = keepWireWhenUnchanged(source.sourceId, original != null && source.sourceId == original.sourceId, baseline.bookSourceUrl),
            bookSourceName = keepWireWhenUnchanged(source.name, original != null && source.name == original.name, baseline.bookSourceName),
            bookSourceGroup = keepWireWhenUnchanged(source.group, original != null && source.group == original.group, baseline.bookSourceGroup),
            bookSourceType = keepWireWhenUnchanged(source.sourceType, original != null && source.sourceType == original.sourceType, baseline.bookSourceType),
            bookUrlPattern = keepWireWhenUnchanged(source.bookUrlPattern, original != null && source.bookUrlPattern == original.bookUrlPattern, baseline.bookUrlPattern),
            customOrder = keepWireWhenUnchanged(source.customOrder, original != null && source.customOrder == original.customOrder, baseline.customOrder),
            enabled = keepWireWhenUnchanged(source.enabled, original != null && source.enabled == original.enabled, baseline.enabled),
            enabledExplore = keepWireWhenUnchanged(source.enabledExplore, original != null && source.enabledExplore == original.enabledExplore, baseline.enabledExplore),
            enabledCookieJar = keepWireWhenUnchanged(source.enabledCookieJar, original != null && source.enabledCookieJar == original.enabledCookieJar, baseline.enabledCookieJar),
            concurrentRate = keepWireWhenUnchanged(source.concurrentRate, original != null && source.concurrentRate == original.concurrentRate, baseline.concurrentRate),
            header = keepWireWhenUnchanged(source.header, original != null && source.header == original.header, baseline.header),
            coverDecodeJs = keepWireWhenUnchanged(source.coverDecodeJs, original != null && source.coverDecodeJs == original.coverDecodeJs, baseline.coverDecodeJs),
            bookSourceComment = keepWireWhenUnchanged(source.bookSourceComment, original != null && source.bookSourceComment == original.bookSourceComment, baseline.bookSourceComment),
            variableComment = keepWireWhenUnchanged(source.variableComment, original != null && source.variableComment == original.variableComment, baseline.variableComment),
            lastUpdateTime = keepWireWhenUnchanged(source.lastUpdateTime, original != null && source.lastUpdateTime == original.lastUpdateTime, baseline.lastUpdateTime),
            respondTime = keepWireWhenUnchanged(source.respondTime, original != null && source.respondTime == original.respondTime, baseline.respondTime),
            weight = keepWireWhenUnchanged(source.weight, original != null && source.weight == original.weight, baseline.weight),
            jsLib = keepWireWhenUnchanged(source.jsLib, original != null && source.jsLib == original.jsLib, baseline.jsLib),
            loginUrl = keepWireWhenUnchanged(source.loginUrl, original != null && source.loginUrl == original.loginUrl, baseline.loginUrl),
            loginUi = keepWireWhenUnchanged(source.loginUi, original != null && source.loginUi == original.loginUi, baseline.loginUi),
            loginCheckJs = keepWireWhenUnchanged(source.loginCheckJs, original != null && source.loginCheckJs == original.loginCheckJs, baseline.loginCheckJs),
            exploreUrl = keepWireWhenUnchanged(source.exploreUrl, original != null && source.exploreUrl == original.exploreUrl, baseline.exploreUrl),
            exploreScreen = keepWireWhenUnchanged(source.exploreScreen, original != null && source.exploreScreen == original.exploreScreen, baseline.exploreScreen),
            searchUrl = keepWireWhenUnchanged(source.searchUrl, original != null && source.searchUrl == original.searchUrl, baseline.searchUrl),
            mainJs = keepWireWhenUnchanged(source.mainJs, original != null && source.mainJs == original.mainJs, baseline.mainJs),
            ruleExplore = if (original != null && source.ruleExploreJson == original.ruleExploreJson) baseline.ruleExplore else rule(source.ruleExploreJson, LegadoExploreRule::class.java),
            ruleSearch = if (original != null && source.ruleSearchJson == original.ruleSearchJson) baseline.ruleSearch else rule(source.ruleSearchJson, LegadoSearchRule::class.java),
            ruleBookInfo = if (original != null && source.ruleBookInfoJson == original.ruleBookInfoJson) baseline.ruleBookInfo else rule(source.ruleBookInfoJson, LegadoBookInfoRule::class.java),
            ruleToc = if (original != null && source.ruleTocJson == original.ruleTocJson) baseline.ruleToc else rule(source.ruleTocJson, LegadoTocRule::class.java),
            ruleContent = if (original != null && source.ruleContentJson == original.ruleContentJson) baseline.ruleContent else rule(source.ruleContentJson, LegadoContentRule::class.java),
            ruleReview = if (original != null && source.ruleReviewJson == original.ruleReviewJson) baseline.ruleReview else rule(source.ruleReviewJson, LegadoReviewRule::class.java),
            eventListener = keepWireWhenUnchanged(source.eventListener, original != null && source.eventListener == original.eventListener, baseline.eventListener),
            customButton = keepWireWhenUnchanged(source.customButton, original != null && source.customButton == original.customButton, baseline.customButton),
        )
        val encoded = LegadoUpstreamModelJson.encodeLossless(source.rawJson, projection)
        val parsed = JsonParser.parseString(encoded)
        require(parsed.isJsonObject) { "Stored source JSON is not an object: ${source.sourceId}" }
        return encoded
    }

    internal fun validateImportDocumentBounds(json: String) {
        // UTF-8 byte length is never smaller than UTF-16 code-unit length.
        // Reject obviously oversized input before allocating a second full byte array.
        require(json.length <= MAX_IMPORT_BYTES) {
            "Book-source JSON exceeds the 5 MiB import limit"
        }
        require(json.toByteArray(Charsets.UTF_8).size <= MAX_IMPORT_BYTES) {
            "Book-source JSON exceeds the 5 MiB import limit"
        }
        validateJsonNesting(json)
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

    private fun decodeObject(
        source: JsonObject,
        index: Int,
        rawJson: String,
    ): LegadoBookSource {
        require(source.entrySet().size <= MAX_FIELDS_PER_SOURCE) {
            "Book source at index $index exceeds the $MAX_FIELDS_PER_SOURCE field limit"
        }
        val upstream = LegadoUpstreamBookSource.decode(rawJson)
        val sourceId = runCatching { upstream.bookSourceUrl }.getOrNull()
            ?.takeIf(String::isNotBlank)
            ?: throw IllegalArgumentException("Book source at index $index has no bookSourceUrl")

        fun ruleJson(key: String, projectedRule: Any?): String? {
            if (projectedRule == null) return null
            val value = source.get(key) ?: return null
            val original = when {
                value.isJsonObject -> value.asJsonObject.deepCopy()
                value.isJsonPrimitive && value.asJsonPrimitive.isString -> {
                    val parsed = JsonParser.parseString(value.asString)
                    parsed.takeIf { it.isJsonObject }?.asJsonObject?.deepCopy()
                }
                else -> null
            } ?: return null
            // Reproduce upstream Gson's typed-field conversion while retaining
            // unknown nested rule keys for forward-compatible export/debugging.
            val projected = LegadoUpstreamModelJson.gson.toJsonTree(projectedRule).asJsonObject
            projectedRule.javaClass.declaredFields
                .filterNot { java.lang.reflect.Modifier.isStatic(it.modifiers) || it.isSynthetic }
                .forEach { original.remove(it.name) }
            projected.entrySet().forEach { (field, fieldValue) -> original.add(field, fieldValue) }
            return original.toString()
        }

        return LegadoBookSource(
            sourceId = sourceId,
            name = runCatching { upstream.bookSourceName }.getOrNull().orEmpty(),
            group = upstream.bookSourceGroup,
            sourceType = runCatching { upstream.bookSourceType }.getOrDefault(0),
            bookUrlPattern = upstream.bookUrlPattern,
            customOrder = runCatching { upstream.customOrder }.getOrDefault(0),
            enabled = runCatching { upstream.enabled }.getOrDefault(true),
            enabledExplore = runCatching { upstream.enabledExplore }.getOrDefault(true),
            enabledCookieJar = upstream.enabledCookieJar,
            concurrentRate = upstream.concurrentRate,
            header = upstream.header,
            coverDecodeJs = upstream.coverDecodeJs,
            bookSourceComment = upstream.bookSourceComment,
            variableComment = upstream.variableComment,
            lastUpdateTime = runCatching { upstream.lastUpdateTime }.getOrDefault(0L),
            respondTime = runCatching { upstream.respondTime }.getOrDefault(180000L),
            weight = runCatching { upstream.weight }.getOrDefault(0),
            jsLib = upstream.jsLib,
            loginUrl = upstream.loginUrl,
            loginUi = upstream.loginUi,
            loginCheckJs = upstream.loginCheckJs,
            exploreUrl = upstream.exploreUrl,
            exploreScreen = upstream.exploreScreen,
            searchUrl = upstream.searchUrl,
            mainJs = upstream.mainJs,
            ruleExploreJson = ruleJson("ruleExplore", upstream.ruleExplore),
            ruleSearchJson = ruleJson("ruleSearch", upstream.ruleSearch),
            ruleBookInfoJson = ruleJson("ruleBookInfo", upstream.ruleBookInfo),
            ruleTocJson = ruleJson("ruleToc", upstream.ruleToc),
            ruleContentJson = ruleJson("ruleContent", upstream.ruleContent),
            ruleReviewJson = ruleJson("ruleReview", upstream.ruleReview),
            eventListener = runCatching { upstream.eventListener }.getOrDefault(false),
            customButton = runCatching { upstream.customButton }.getOrDefault(false),
            rawJson = rawJson,
        )
    }
}
