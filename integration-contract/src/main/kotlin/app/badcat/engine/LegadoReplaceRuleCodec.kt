package app.badcat.engine

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction

/**
 * Legado ReplaceRule JSON adapter. Unknown JSON fields are retained verbatim
 * so importing and exporting rules does not discard upstream extensions.
 */
data class LegadoReplaceRuleRecord(
    val scopeRule: LegadoReplaceRuleScope,
    val name: String,
    val group: String?,
    val pattern: String,
    val replacement: String,
    val isRegex: Boolean,
    val timeoutMillisecond: Long,
    val rawJson: String,
) {
    fun executableLiteral(): LegadoReplaceRule = LegadoReplaceRule(
        scopeRule = scopeRule,
        pattern = pattern,
        replacement = replacement,
        isRegex = isRegex,
        timeoutMillisecond = validTimeoutMillisecond(),
        name = name,
    )

    /** Legado falls back to 3000 ms for non-positive timeout values. */
    fun validTimeoutMillisecond(): Long =
        timeoutMillisecond.takeIf { it > 0 } ?: LegadoReplaceRuleCodec.DEFAULT_TIMEOUT_MILLISECOND

    /** Mirrors Legado's rule validation without executing the expression. */
    fun isValid(): Boolean {
        if (pattern.isEmpty()) return false
        if (!isRegex) return true
        if (runCatching { java.util.regex.Pattern.compile(pattern) }.isFailure) return false
        return !(pattern.endsWith("|") && !pattern.endsWith("\\|"))
    }
}

data class LegadoReplaceRuleEditorFields(
    val name: String,
    val group: String?,
    val pattern: String,
    val replacement: String,
    val scope: String?,
    val excludeScope: String?,
    val scopeTitle: Boolean,
    val scopeSource: Boolean,
    val scopeContent: Boolean,
    val enabled: Boolean,
    val isRegex: Boolean,
    val timeoutMillisecond: Long,
    val order: Int,
)

object LegadoReplaceRuleCodec {
    const val DEFAULT_TIMEOUT_MILLISECOND = 3000L
    const val MAX_IMPORT_BYTES = 5 * 1024 * 1024

    /** Decode imported UTF-8 strictly; malformed byte sequences must not be silently replaced. */
    fun decodeUtf8(bytes: ByteArray): List<LegadoReplaceRuleRecord> {
        require(bytes.size <= MAX_IMPORT_BYTES) {
            "Replace-rule JSON exceeds the 5 MiB import limit"
        }
        val decoder = Charsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
        val json = decoder.decode(ByteBuffer.wrap(bytes)).toString()
        return decodeImport(json)
    }

    /** Decode without filtering; used for already-persisted catalog snapshots. */
    fun decode(json: String): List<LegadoReplaceRuleRecord> =
        decodeDocument(json).second

    /**
     * Mirrors ReplaceAnalyzer: array imports silently omit invalid regex rules,
     * while a single-object import keeps a non-empty but invalid regex rule.
     */
    fun decodeImport(json: String): List<LegadoReplaceRuleRecord> {
        val (isArray, records) = decodeDocument(json)
        return if (isArray) records.filter(LegadoReplaceRuleRecord::isValid) else records
    }

    private fun decodeDocument(json: String): Pair<Boolean, List<LegadoReplaceRuleRecord>> {
        require(json.toByteArray(Charsets.UTF_8).size <= MAX_IMPORT_BYTES) {
            "Replace-rule JSON exceeds the 5 MiB import limit"
        }
        val root = JsonParser.parseString(json)
        val (isArray, elements) = when {
            root.isJsonArray -> true to root.asJsonArray.toList()
            root.isJsonObject -> false to listOf(root)
            else -> throw IllegalArgumentException("Replace-rule JSON must be an object or array")
        }
        val decoded = elements.mapIndexed { index, element ->
            require(element.isJsonObject) { "Replace rule at index $index is not an object" }
            decodeObject(element.asJsonObject, index)
        }
        return isArray to decoded
    }

    fun encode(rules: List<LegadoReplaceRuleRecord>): String {
        val array = JsonArray()
        rules.forEach { rule ->
            val element = JsonParser.parseString(rule.rawJson)
            require(element.isJsonObject) { "Stored replace rule ${rule.scopeRule.id} is not an object" }
            array.add(element)
        }
        val encoded = array.toString()
        require(encoded.toByteArray(Charsets.UTF_8).size <= MAX_IMPORT_BYTES) {
            "Replace-rule catalog exceeds the 5 MiB storage limit"
        }
        return encoded
    }

    fun withEnabled(rule: LegadoReplaceRuleRecord, enabled: Boolean): LegadoReplaceRuleRecord {
        val json = JsonParser.parseString(rule.rawJson).asJsonObject
        val legacy = json.stringOrDefault("pattern", "").isEmpty()
        json.addProperty(if (legacy) "enable" else "isEnabled", enabled)
        return decode(json.toString()).single()
    }

    /** Assign a stable ID when the Room-backed upstream importer would auto-generate one. */
    fun withId(rule: LegadoReplaceRuleRecord, id: Long): LegadoReplaceRuleRecord {
        val json = JsonParser.parseString(rule.rawJson).asJsonObject
        json.addProperty("id", id)
        return decode(json.toString()).single()
    }


    /** Build a canonical editor record for a new rule; the catalog allocates its stable ID. */
    fun createEditorRule(fields: LegadoReplaceRuleEditorFields): LegadoReplaceRuleRecord {
        val json = JsonObject().apply {
            addProperty("id", 0L)
            addProperty("name", fields.name)
            addProperty("group", fields.group)
            addProperty("pattern", fields.pattern)
            addProperty("replacement", fields.replacement)
            addProperty("scope", fields.scope)
            addProperty("excludeScope", fields.excludeScope)
            addProperty("scopeTitle", fields.scopeTitle)
            addProperty("scopeSource", fields.scopeSource)
            addProperty("scopeContent", fields.scopeContent)
            addProperty("isEnabled", fields.enabled)
            addProperty("isRegex", fields.isRegex)
            addProperty("timeoutMillisecond", fields.timeoutMillisecond)
            addProperty("order", fields.order)
        }
        return decode(json.toString()).single()
    }

    /** Update editable fields while preserving unrecognized upstream JSON properties. */
    fun withEditorFields(
        rule: LegadoReplaceRuleRecord,
        fields: LegadoReplaceRuleEditorFields,
    ): LegadoReplaceRuleRecord {
        val json = JsonParser.parseString(rule.rawJson).asJsonObject
        listOf("regex", "replaceSummary", "useTo", "enable", "serialNumber").forEach(json::remove)
        json.addProperty("id", rule.scopeRule.id)
        json.addProperty("name", fields.name)
        json.addProperty("group", fields.group)
        json.addProperty("pattern", fields.pattern)
        json.addProperty("replacement", fields.replacement)
        json.addProperty("scope", fields.scope)
        json.addProperty("excludeScope", fields.excludeScope)
        json.addProperty("scopeTitle", fields.scopeTitle)
        json.addProperty("scopeSource", fields.scopeSource)
        json.addProperty("scopeContent", fields.scopeContent)
        json.addProperty("isEnabled", fields.enabled)
        json.addProperty("isRegex", fields.isRegex)
        json.addProperty("timeoutMillisecond", fields.timeoutMillisecond)
        json.addProperty("order", fields.order)
        return decode(json.toString()).single()
    }

    private fun decodeObject(json: JsonObject, index: Int): LegadoReplaceRuleRecord {
        // Upstream ReplaceRule has a no-arg constructor whose ID defaults to now.
        // Persist that generated value into the raw snapshot so later reads are stable.
        val suppliedId = json.get("id")
        val id = json.longOrDefault("id", System.currentTimeMillis())
        val legacy = json.stringOrDefault("pattern", "").isEmpty()
        val pattern = if (legacy) json.stringOrDefault("regex", "") else json.stringOrDefault("pattern", "")
        require(pattern.isNotEmpty()) {
            "Replace rule at index $index has no pattern"
        }

        val raw = json.deepCopy()
        if (suppliedId == null || suppliedId.isJsonNull) raw.addProperty("id", id)

        val name = if (legacy) json.stringOrDefault("replaceSummary", "") else json.stringOrDefault("name", "")
        val group = if (legacy) null else json.stringOrNull("group")
        val replacement = json.stringOrDefault("replacement", "")
        val enabled = json.booleanOrDefault(if (legacy) "enable" else "isEnabled", !legacy)
        val scope = json.stringOrNull(if (legacy) "useTo" else "scope")
        val excludeScope = if (legacy) null else json.stringOrNull("excludeScope")
        val scopeTitle = if (legacy) false else json.booleanOrDefault("scopeTitle", false)
        val scopeSource = if (legacy) false else json.booleanOrDefault("scopeSource", false)
        val scopeContent = if (legacy) true else json.booleanOrDefault("scopeContent", true)
        val isRegex = json.booleanOrDefault("isRegex", !legacy)
        val timeout = if (legacy) DEFAULT_TIMEOUT_MILLISECOND
            else json.longOrDefault("timeoutMillisecond", DEFAULT_TIMEOUT_MILLISECOND)
        val order = json.intOrDefault(if (legacy) "serialNumber" else "order", if (legacy) 0 else Int.MIN_VALUE)

        return LegadoReplaceRuleRecord(
            scopeRule = LegadoReplaceRuleScope(
                id = id,
                enabled = enabled,
                scope = scope,
                excludeScope = excludeScope,
                scopeTitle = scopeTitle,
                scopeSource = scopeSource,
                scopeContent = scopeContent,
                order = order,
            ),
            name = name,
            group = group,
            pattern = pattern,
            replacement = replacement,
            isRegex = isRegex,
            timeoutMillisecond = timeout,
            rawJson = raw.toString(),
        )
    }

    private fun JsonObject.stringOrNull(key: String): String? {
        val value = get(key) ?: return null
        return when {
            value.isJsonNull -> null
            value.isJsonPrimitive -> value.asString
            else -> value.toString()
        }
    }

    private fun JsonObject.stringOrDefault(key: String, default: String): String =
        stringOrNull(key) ?: default

    private fun JsonObject.booleanOrDefault(key: String, default: Boolean): Boolean {
        val value: JsonElement = get(key) ?: return default
        if (value.isJsonNull) return default
        require(value.isJsonPrimitive) {
            "Replace-rule field '$key' must be a boolean or string"
        }
        val primitive = value.asJsonPrimitive
        return when {
            primitive.isBoolean -> primitive.asBoolean
            primitive.isString -> primitive.asString.toBoolean()
            else -> throw IllegalArgumentException("Replace-rule field '$key' must be a boolean or string")
        }
    }

    private fun JsonObject.longOrDefault(key: String, default: Long): Long {
        val value: JsonElement = get(key) ?: return default
        if (value.isJsonNull) return default
        require(value.isJsonPrimitive && (value.asJsonPrimitive.isNumber || value.asJsonPrimitive.isString)) {
            "Replace-rule field '$key' must be an integer"
        }
        return runCatching { java.math.BigDecimal(value.asString).longValueExact() }.getOrElse {
            throw IllegalArgumentException("Replace-rule field '$key' must be an integer", it)
        }
    }

    private fun JsonObject.intOrDefault(key: String, default: Int): Int {
        val value = get(key) ?: return default
        if (value.isJsonNull || !value.isJsonPrimitive || !value.asJsonPrimitive.isNumber) return default
        // Pinned IntJsonDeserializer uses Number.toInt(), including its truncation behavior.
        return value.asJsonPrimitive.asNumber.toInt()
    }
}
