package app.badcat.client.runtime

import app.badcat.engine.EngineResult
import app.badcat.engine.LegadoRuleExpressionDispatcher
import app.badcat.engine.SourceDocument
import app.badcat.engine.WebUrlResolver

/**
 * Request-local subset of AnalyzeRule's synchronous document API for WebView rule mode.
 * CSS/XPath/JSONPath/regex selection is supported; JS/WebJS, @put/@get interpolation
 * and URL-fetch overloads remain unsupported until their real runtime context exists.
 */
internal class SourceWebViewAnalyzeRuleContext(
    content: String,
    baseUrl: String,
    redirectUrl: String? = null,
    private val contentType: String? = "text/html",
) {
    private var currentContent = content
    private var currentBaseUrl = validateHttpUrl(baseUrl)
    private var currentRedirectUrl = redirectUrl?.let(::validateHttpUrl)

    @Synchronized fun getString(rule: String): String = evaluate(rule, currentContent).joinToString("\n")
    @Synchronized fun getString(rule: String, content: String): String = evaluate(rule, content).joinToString("\n")
    @Synchronized fun getStringList(rule: String): Array<String> = evaluate(rule, currentContent).toTypedArray()
    @Synchronized fun getStringList(rule: String, content: String): Array<String> = evaluate(rule, content).toTypedArray()

    @Synchronized
    fun setContent(content: String): String {
        require(content.toByteArray(Charsets.UTF_8).size <= MAX_CONTENT_BYTES) {
            "AnalyzeRule content exceeds the 8 MiB limit"
        }
        currentContent = content
        return content
    }

    @Synchronized
    fun setContent(content: String, baseUrl: String?): String {
        val value = setContent(content)
        if (!baseUrl.isNullOrBlank()) currentBaseUrl = validateHttpUrl(baseUrl)
        return value
    }

    @Synchronized fun setBaseUrl(baseUrl: String): String {
        currentBaseUrl = validateHttpUrl(baseUrl)
        return currentBaseUrl
    }

    @Synchronized fun setRedirectUrl(url: String): String {
        currentRedirectUrl = validateHttpUrl(url)
        return currentRedirectUrl!!
    }

    private fun evaluate(rule: String, content: String): List<String> {
        require(rule.isNotBlank()) { "AnalyzeRule selector must not be blank" }
        require(!rule.contains("@put:", ignoreCase = true) && !rule.contains("@get:", ignoreCase = true)) {
            "AnalyzeRule @put/@get interpolation requires the live variable runtime"
        }
        val document = SourceDocument(
            url = currentRedirectUrl ?: currentBaseUrl,
            body = content,
            contentType = contentType,
        )
        return when (val result = LegadoRuleExpressionDispatcher.evaluate(document, rule)) {
            is EngineResult.Success -> result.value
            is EngineResult.Failure -> throw IllegalArgumentException(
                "AnalyzeRule selector failed (${result.code}): ${result.message}",
                result.cause,
            )
        }
    }

    private fun validateHttpUrl(value: String): String {
        require(value.length <= MAX_URL_CHARS) { "AnalyzeRule URL exceeds the size limit" }
        return WebUrlResolver.resolve(value, value)
    }

    private companion object {
        const val MAX_CONTENT_BYTES = 8 * 1024 * 1024
        const val MAX_URL_CHARS = 8 * 1024
    }
}
