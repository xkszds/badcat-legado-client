package app.badcat.client.runtime

import app.badcat.engine.BookSource
import app.badcat.engine.OkHttpSourceRequestClient
import app.badcat.engine.SourceHttpGateway
import app.badcat.engine.SourceRequestClient
import app.badcat.engine.SourceRequestRateLimiter
import app.badcat.engine.LegadoConcurrentRateLimiter
import app.badcat.engine.SourceScriptRuntime
import io.legado.app.lib.icu4j.CharsetDetector

/**
 * Creates gateways whose bounded URL-template evaluator is selected per request.
 * The provider receives the actual BookSource passed to execute(), preventing a
 * shared service graph from evaluating every source with the first source's context.
 * The default Rhino host routes java.connect through the full bounded AnalyzeUrl
 * gateway (URL templates/options, bodyJs and the shared request limiter). Static
 * java.ajax evaluates embedded URL expressions and URL-option js/bodyJs in the active source Rhino scope.
 * WebView transport and unrestricted upstream Java host APIs remain unsupported.
 */
class BadcatSourceHttpGatewayFactory(
    private val client: SourceRequestClient = OkHttpSourceRequestClient(
        responseCharsetDetector = ::detectPinnedLegadoCharset,
    ),
    scriptRuntime: SourceScriptRuntime? = null,
    private val requestRateLimiter: SourceRequestRateLimiter = LegadoConcurrentRateLimiter(),
    private val sourceHostCapabilities: RhinoSourceHostCapabilities = UnavailableRhinoSourceHostCapabilities,
) {
    private val javaAjaxAdapter = createLegadoJavaAjaxRequestAdapter(client, requestRateLimiter)
    private val scriptRuntime: SourceScriptRuntime = scriptRuntime ?: RhinoSourceScriptRuntime(
        sourceAjax = javaAjaxAdapter::execute,
        sourceAjaxWithTimeout = { source, baseUrl, urlAndOptions, timeoutMillis ->
            javaAjaxAdapter.execute(source, baseUrl, urlAndOptions, timeoutMillis)
        },
        sourceHostCapabilities = sourceHostCapabilities,
        sourceConcurrentRateUpdater = requestRateLimiter::updateConcurrentRate,
        sourceConnectAnalyzeUrl = { source, ruleUrl, evaluator, headerMapOverride, callTimeoutMillis ->
            SourceHttpGateway(
                client = client,
                embeddedScriptEvaluator = evaluator,
                requestRateLimiter = requestRateLimiter,
            ).execute(
                source = source,
                ruleUrl = ruleUrl,
                headerMapOverride = headerMapOverride,
                callTimeoutMillis = callTimeoutMillis,
            )
        },
        sourceConnectAnalyzeUrlBytes = { source, ruleUrl, evaluator, headerMapOverride ->
            SourceHttpGateway(
                client = client,
                embeddedScriptEvaluator = evaluator,
                requestRateLimiter = requestRateLimiter,
            ).execute(
                source = source,
                ruleUrl = ruleUrl,
                useWebView = false,
                headerMapOverride = headerMapOverride,
                rawBytes = true,
            )
        },
        sourceConnectAnalyzeUrlBytesStream = { source, ruleUrl, evaluator, headerMapOverride, streamConsumer ->
            SourceHttpGateway(
                client = client,
                embeddedScriptEvaluator = evaluator,
                requestRateLimiter = requestRateLimiter,
            ).execute(
                source = source,
                ruleUrl = ruleUrl,
                useWebView = false,
                headerMapOverride = headerMapOverride,
                rawBytes = true,
                streamBody = streamConsumer,
            )
        },
    )

    /** Use this gateway in shared Source*Service instances handling many sources. */
    fun create(): SourceHttpGateway =
        SourceHttpGateway(
            client = client,
            embeddedScriptEvaluatorProvider = { source ->
                RhinoEmbeddedUrlScriptEvaluator(source = source, runtime = scriptRuntime)
            },
            requestRateLimiter = requestRateLimiter,
        )

    /** Convenience for an intentionally single-source service graph. */
    fun forSource(source: BookSource): SourceHttpGateway =
        SourceHttpGateway(
            client = client,
            embeddedScriptEvaluator = RhinoEmbeddedUrlScriptEvaluator(
                source = source,
                runtime = scriptRuntime,
            ),
            requestRateLimiter = requestRateLimiter,
        )
}


/** Uses the exact ICU4J detector bundled from the pinned Legado upstream. */
private fun detectPinnedLegadoCharset(bytes: ByteArray): String? =
    CharsetDetector().setText(bytes).detect()?.name
