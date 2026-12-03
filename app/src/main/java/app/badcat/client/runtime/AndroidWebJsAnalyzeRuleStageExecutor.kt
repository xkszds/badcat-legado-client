package app.badcat.client.runtime

import app.badcat.engine.BookSource
import app.badcat.engine.EngineErrorCode
import app.badcat.engine.EngineResult
import app.badcat.engine.SourceAnalyzeRuleContext
import app.badcat.engine.SourceDocument
import app.badcat.engine.SourceHttpRequest
import app.badcat.engine.SourceHttpResponse
import app.badcat.engine.SourceWebViewClient
import app.badcat.engine.SourceWebViewRequest
import app.badcat.engine.LegadoRuleElementValue
import app.badcat.engine.LegadoSourceElement
import app.badcat.engine.LegadoSourceElementList
import com.google.gson.Gson
import com.google.gson.JsonParser
import kotlinx.coroutines.CancellationException

/**
 * Executes one AnalyzeRule @webjs stage in the isolated Android WebView process.
 *
 * This adapter deliberately does not fall back to Rhino. The current response is
 * rendered as a preloaded document, so WebJS sees the page DOM and the request-
 * scoped java/source/cache bridges installed by SourceWebViewService.
 *
 * The WebView IPC boundary returns JSON text for object/array results. Decode
 * those values back to ordinary host maps/lists while preserving primitive
 * strings and explicit JSON null. DOM objects are intentionally not fabricated
 * from serialized HTML; those require a live WebView-side object handoff.
 */
internal class AndroidWebJsAnalyzeRuleStageExecutor(
    private val webViewClient: SourceWebViewClient,
    private val gson: Gson = Gson(),
) {
    suspend fun evaluate(
        source: BookSource,
        request: SourceHttpRequest,
        document: SourceDocument,
        ruleContext: SourceAnalyzeRuleContext,
        expression: String,
        initialResult: Any? = null,
    ): EngineResult<Any?> {
        if (expression.isBlank() || expression.length > MAX_SCRIPT_CHARS) {
            return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "AnalyzeRule WebJS expression is blank or exceeds the size limit",
            )
        }
        if (document.body.toByteArray(Charsets.UTF_8).size > MAX_DOCUMENT_BYTES) {
            return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "AnalyzeRule WebJS document exceeds the size limit",
            )
        }

        val preloaded = SourceHttpResponse(
            statusCode = 200,
            finalUrl = document.url,
            body = document.body,
            contentType = document.contentType ?: "text/html",
            statusMessage = "OK",
        )
        val initialResultJson = try {
            SourceWebViewElementCodec.encode(normalizeInitialResult(initialResult), document.url)
        } catch (error: Exception) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "AnalyzeRule WebJS cannot preserve the previous typed result across the process boundary",
                error,
            )
        }
        val webRequest = SourceWebViewRequest(
            httpRequest = request.copy(
                url = document.url,
                method = "GET",
                body = null,
                preserveBodyBytes = false,
            ),
            javaScript = expression,
            preloadedResponse = preloaded,
            source = source,
            ruleContext = ruleContext,
            initialResultJson = initialResultJson,
        )

        val response = when (val result = webViewClient.execute(webRequest)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value
        }
        if (response.statusCode !in 200..299) {
            return EngineResult.Failure(
                EngineErrorCode.NETWORK,
                "AnalyzeRule WebJS returned HTTP ${response.statusCode}",
            )
        }
        val body = response.body
        if (body.toByteArray(Charsets.UTF_8).size > MAX_RESULT_BYTES) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "AnalyzeRule WebJS result exceeds the size limit",
            )
        }
        return try {
            EngineResult.Success(decodeResult(body))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            EngineResult.Failure(
                EngineErrorCode.PARSE,
                "Unable to decode AnalyzeRule WebJS result",
                error,
            )
        }
    }

    /** Preserve CSS wrappers for service-side rehydration; reject XPath nodes without a live JXNode. */
    private fun normalizeInitialResult(value: Any?): Any? = when (value) {
        null, is String, is Number, is Boolean -> value
        is LegadoRuleElementValue.JsonValue -> normalizeInitialResult(value.value)
        is LegadoRuleElementValue.XPathNode, is LegadoXPathNodeValue ->
            throw UnsupportedOperationException("XPath nodes cannot cross the WebView process boundary without their live JXNode")
        is LegadoRuleElementValue.CssElement ->
            throw UnsupportedOperationException("A CSS parser fragment without its native selection context cannot cross the WebView boundary")
        is LegadoSourceElement, is LegadoSourceElementList -> value
        is LegadoRuleElementValue.RegexCapture -> value.groups
        is Map<*, *> -> value.entries.associate { (key, item) -> key.toString() to normalizeInitialResult(item) }
        is Iterable<*> -> value.map(::normalizeInitialResult)
        is Array<*> -> value.map(::normalizeInitialResult)
        else -> throw UnsupportedOperationException("Unsupported typed AnalyzeRule result: ${value.javaClass.name}")
    }

    private fun decodeResult(value: String): Any? {
        val parsed = runCatching { JsonParser.parseString(value) }.getOrNull() ?: return value
        if (parsed.isJsonNull) return null
        if (parsed.isJsonPrimitive && parsed.asJsonPrimitive.isString) return parsed.asString
        return gson.fromJson(parsed, Any::class.java)
    }

    private companion object {
        const val MAX_SCRIPT_CHARS = 64 * 1024
        const val MAX_DOCUMENT_BYTES = 8 * 1024 * 1024
        const val MAX_RESULT_BYTES = 2 * 1024 * 1024
    }
}
