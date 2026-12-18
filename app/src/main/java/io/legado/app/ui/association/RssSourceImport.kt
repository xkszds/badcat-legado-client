package io.legado.app.ui.association

import com.google.gson.JsonObject
import io.legado.app.data.entities.RssSource
import io.legado.app.data.entities.ReplaceRule
import app.badcat.engine.LegadoLiteralReplacement
import app.badcat.engine.LegadoReplaceRule
import app.badcat.engine.LegadoReplaceRuleScope
import io.legado.app.exception.NoStackTraceException
import io.legado.app.utils.GSON
import io.legado.app.utils.fromJsonArray
import io.legado.app.utils.fromJsonObject
import io.legado.app.utils.isJsonArray
import io.legado.app.utils.isJsonObject

internal sealed interface RssSourceImportJson {
    data class Sources(val items: List<RssSource>) : RssSourceImportJson
    data class SourceUrls(val items: List<String>) : RssSourceImportJson
}

internal fun parseRssSourceJson(text: String): RssSourceImportJson {
    val json = text.trim()
    return when {
        json.isJsonArray() -> {
            val sources = GSON.fromJsonArray<RssSource>(json).getOrThrow()
            sources.forEach(::requireRssSourceUrl)
            RssSourceImportJson.Sources(sources)
        }
        json.isJsonObject() -> {
            val root = GSON.fromJsonObject<JsonObject>(json).getOrThrow()
            if (root.has("sourceUrls")) {
                val element = root.get("sourceUrls")
                if (element?.isJsonNull == true) throw NoStackTraceException("不是订阅源")
                val urls = element?.let { GSON.fromJsonArray<String>(it.toString()).getOrThrow() }.orEmpty()
                if (urls.any(String::isBlank)) throw NoStackTraceException("不是订阅源")
                RssSourceImportJson.SourceUrls(urls)
            } else {
                val source = GSON.fromJsonObject<RssSource>(json).getOrThrow()
                requireRssSourceUrl(source)
                RssSourceImportJson.Sources(listOf(source))
            }
        }
        else -> throw NoStackTraceException("不是订阅源")
    }
}

private fun requireRssSourceUrl(source: RssSource) {
    if (source.sourceUrl.isBlank()) throw NoStackTraceException("不是订阅源")
}

internal data class RssSourceImportCandidate(
    val original: RssSource,
    val originalJson: String,
    val replaced: RssSource? = null,
    val replacementError: String? = null,
    val effectiveRuleIds: List<Long> = emptyList(),
) {
    fun source(useReplacement: Boolean): RssSource =
        if (useReplacement) replaced ?: original else original

    fun canImport(useReplacement: Boolean): Boolean =
        !useReplacement || replacementError == null
}

internal fun ReplaceRule.matchesSourceImport(name: String, url: String): Boolean {
    if (!isEnabled || !scopeSource) return false
    fun String.matchesSourceValue(): Boolean =
        (name.isNotBlank() && contains(name, ignoreCase = true)) ||
            (url.isNotBlank() && contains(url, ignoreCase = true))
    val included = scope.isNullOrEmpty() || scope.orEmpty().matchesSourceValue()
    val excluded = !excludeScope.isNullOrEmpty() && excludeScope.orEmpty().matchesSourceValue()
    return included && !excluded
}

/** Uses the existing bounded Legado regex engine; @js source rules fail closed without a source-import JS context. */
internal fun applySourceImportReplacement(sourceJson: String, rule: ReplaceRule): String {
    if (rule.replacement.startsWith("@js:")) {
        throw UnsupportedOperationException("RSS source-import @js replacement has no pinned source-import context")
    }
    val executable = LegadoReplaceRule(
        scopeRule = LegadoReplaceRuleScope(
            id = rule.id,
            enabled = true,
            scope = null,
            excludeScope = null,
            scopeTitle = false,
            scopeSource = false,
            scopeContent = true,
            order = rule.order,
        ),
        pattern = rule.pattern,
        replacement = rule.replacement,
        isRegex = rule.isRegex,
        timeoutMillisecond = rule.getValidTimeoutMillisecond(),
        name = rule.name,
    )
    return LegadoLiteralReplacement(
        rules = listOf(executable),
        bookName = "",
        bookOrigin = "",
    ).replace(sourceJson)
}

internal fun prepareRssSourceImportCandidate(
    source: RssSource,
    rules: List<ReplaceRule>,
): RssSourceImportCandidate {
    val originalJson = GSON.toJson(source)
    val matchingRules = rules.filter {
        it.pattern.isNotEmpty() && it.matchesSourceImport(source.sourceName, source.sourceUrl)
    }
    if (matchingRules.isEmpty()) return RssSourceImportCandidate(source, originalJson, source)
    val effectiveRuleIds = arrayListOf<Long>()
    var replacedJson = originalJson
    return try {
        matchingRules.forEach { rule ->
            val next = applySourceImportReplacement(replacedJson, rule)
            if (next != replacedJson) effectiveRuleIds.add(rule.id)
            replacedJson = next
        }
        val replaced = GSON.fromJsonObject<RssSource>(replacedJson).getOrThrow().also(::requireRssSourceUrl)
        RssSourceImportCandidate(source, originalJson, replaced, effectiveRuleIds = effectiveRuleIds)
    } catch (error: kotlinx.coroutines.CancellationException) {
        throw error
    } catch (error: Exception) {
        RssSourceImportCandidate(
            original = source,
            originalJson = originalJson,
            replaced = null,
            replacementError = error.localizedMessage ?: error.javaClass.simpleName,
            effectiveRuleIds = effectiveRuleIds,
        )
    }
}
