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
        require(json.toByteArray(Charsets.UTF_8).size <= MAX_IMPORT_BYTES) {
            "Book-source JSON exceeds the 5 MiB import limit"
        }
        validateJsonNesting(json)
        val root = JsonParser.parseString(json)
        val entries = when {
            root.isJsonArray -> root.asJsonArray.toList()
            root.isJsonObject -> listOf(root)
            else -> throw IllegalArgumentException("Book source JSON must be an object or array")
        }
        require(entries.size <= MAX_SOURCES) {
            "Book-source document exceeds the $MAX_SOURCES source limit"
        }

        val decoded = entries.mapIndexed { index, element ->
            if (!element.isJsonObject) {
                throw IllegalArgumentException("Book source at index $index is not an object")
            }
            decodeObject(element.asJsonObject, index)
        }
        val duplicateIds = decoded.groupingBy { it.sourceId }
            .eachCount()
            .filterValues { count -> count > 1 }
            .keys
        require(duplicateIds.isEmpty()) {
            "Duplicate bookSourceUrl values: ${duplicateIds.joinToString()}"
        }
        return decoded
    }

    fun withEnabled(source: LegadoBookSource, enabled: Boolean): LegadoBookSource {
        val json = JsonParser.parseString(source.rawJson).asJsonObject
        json.addProperty("enabled", enabled)
        return decode(json.toString()).single()
    }

    fun encode(sources: List<LegadoBookSource>): String {
        require(sources.size <= MAX_SOURCES) {
            "Book-source export exceeds the $MAX_SOURCES source limit"
        }
        val duplicateIds = sources.groupingBy { it.sourceId }.eachCount().filterValues { it > 1 }.keys
        require(duplicateIds.isEmpty()) {
            "Duplicate bookSourceUrl values: \${duplicateIds.joinToString()}"
        }
        val array = JsonArray()
        sources.forEach { source -> array.add(encodeSourceObject(source)) }
        return array.toString().also { encoded ->
            require(encoded.toByteArray(Charsets.UTF_8).size <= MAX_IMPORT_BYTES) {
                "Book-source export exceeds the 5 MiB size limit"
            }
        }
    }

    internal fun encodeSingle(source: LegadoBookSource): String =
        encodeSourceObject(source).toString()

    private fun encodeSourceObject(source: LegadoBookSource): JsonObject {
        val baseline = source.rawJson.takeIf { it.isNotBlank() }
            ?.let(LegadoUpstreamBookSource::decode)
            ?: LegadoUpstreamBookSource()
        fun <T : Any> rule(json: String?, type: Class<T>): T? {
            if (json.isNullOrBlank()) return null
            val parsed = JsonParser.parseString(json)
            if (!parsed.isJsonObject) return null
            return LegadoUpstreamModelJson.gson.fromJson(parsed, type)
        }
        val projection = baseline.copy(
            bookSourceUrl = source.sourceId,
            bookSourceName = source.name,
            bookSourceGroup = source.group,
            bookSourceType = source.sourceType,
            bookUrlPattern = source.bookUrlPattern,
            customOrder = source.customOrder,
            enabled = source.enabled,
            enabledExplore = source.enabledExplore,
            enabledCookieJar = source.enabledCookieJar,
            concurrentRate = source.concurrentRate,
            header = source.header,
            coverDecodeJs = source.coverDecodeJs,
            bookSourceComment = source.bookSourceComment,
            variableComment = source.variableComment,
            lastUpdateTime = source.lastUpdateTime,
            respondTime = source.respondTime,
            weight = source.weight,
            jsLib = source.jsLib,
            loginUrl = source.loginUrl,
            loginUi = source.loginUi,
            loginCheckJs = source.loginCheckJs,
            exploreUrl = source.exploreUrl,
            exploreScreen = source.exploreScreen,
            searchUrl = source.searchUrl,
            mainJs = source.mainJs,
            ruleExplore = rule(source.ruleExploreJson, LegadoExploreRule::class.java),
            ruleSearch = rule(source.ruleSearchJson, LegadoSearchRule::class.java),
            ruleBookInfo = rule(source.ruleBookInfoJson, LegadoBookInfoRule::class.java),
            ruleToc = rule(source.ruleTocJson, LegadoTocRule::class.java),
            ruleContent = rule(source.ruleContentJson, LegadoContentRule::class.java),
            ruleReview = rule(source.ruleReviewJson, LegadoReviewRule::class.java),
            eventListener = source.eventListener,
            customButton = source.customButton,
        )
        val encoded = LegadoUpstreamModelJson.encodeLossless(source.rawJson, projection)
        val parsed = JsonParser.parseString(encoded)
        require(parsed.isJsonObject) { "Stored source JSON is not an object: ${source.sourceId}" }
        return parsed.asJsonObject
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
        val upstream = LegadoUpstreamBookSource.decode(source.toString())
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
            rawJson = source.toString(),
        )
    }
}
