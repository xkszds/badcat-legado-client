package app.badcat.engine

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException

/**
 * Runs the bounded search-result parser. URL script expressions are handled by
 * the gateway's opt-in, string-only Rhino evaluator before the HTTP request.
 */
class SourceSearchService(
    private val http: SourceHttpGateway,
    private val parser: CssSearchResultsParser = CssSearchResultsParser(),
    private val scriptRuntime: SourceScriptRuntime? = null,
    private val diagnostics: SourceRuntimeDiagnostics? = null,
) {
    suspend fun search(
        source: BookSource,
        searchRuleUrl: String,
        page: Int? = null,
        keyword: String = "",
    ): EngineResult<List<BookCandidate>> {
        MainJsSourceGuard.failure(source, "search", scriptRuntimeAvailable = scriptRuntime != null)?.let { return it }
        if (!source.enabled) {
            return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "Search is disabled for source '${source.id}'",
            )
        }
        val requestStarted = System.nanoTime()
        val responseResult = try {
            http.execute(source, searchRuleUrl, page, keyword, resolveJsonPathUrlTemplates = false)
        } catch (cancelled: CancellationException) {
            emit(
                SourceSearchPhaseDiagnostic(
                    sourceIdentityHash = sourceIdentityHashForDiagnostics(source.id),
                    phase = SourceSearchDiagnosticPhase.REQUEST,
                    elapsedMillis = elapsedMillis(requestStarted),
                    errorCode = if (cancelled is TimeoutCancellationException) "TIMEOUT" else "CANCELLED",
                ),
            )
            throw cancelled
        } catch (failure: Throwable) {
            emit(
                SourceSearchPhaseDiagnostic(
                    sourceIdentityHash = sourceIdentityHashForDiagnostics(source.id),
                    phase = SourceSearchDiagnosticPhase.REQUEST,
                    elapsedMillis = elapsedMillis(requestStarted),
                    errorCode = failure.javaClass.simpleName,
                ),
            )
            throw failure
        }
        val requestElapsed = elapsedMillis(requestStarted)
        val response = when (responseResult) {
            is EngineResult.Failure -> {
                emit(
                    SourceSearchPhaseDiagnostic(
                        sourceIdentityHash = sourceIdentityHashForDiagnostics(source.id),
                        phase = SourceSearchDiagnosticPhase.REQUEST,
                        elapsedMillis = requestElapsed,
                        errorCode = responseResult.cause?.let { "${responseResult.code.name}:${it.javaClass.simpleName}" } ?: responseResult.code.name,
                    ),
                )
                return responseResult
            }
            is EngineResult.Success -> responseResult.value.also { value ->
                emit(
                    SourceSearchPhaseDiagnostic(
                        sourceIdentityHash = sourceIdentityHashForDiagnostics(source.id),
                        phase = SourceSearchDiagnosticPhase.REQUEST,
                        elapsedMillis = requestElapsed,
                        transportCallTimeMillis = value.callTime.takeIf { it > 0 }?.toLong(),
                        httpStatusCode = value.statusCode,
                        errorCode = if (value.statusCode in 200..299) null else "HTTP_STATUS",
                    ),
                )
            }
        }
        if (response.statusCode !in 200..299) {
            return EngineResult.Failure(
                EngineErrorCode.NETWORK,
                "Search request for source '${source.id}' returned HTTP ${response.statusCode}",
            )
        }
        val parseStarted = System.nanoTime()
        val parsed = try {
            scriptRuntime?.let {
                parser.parseWithScripts(source, response, it, key = keyword, page = page ?: 1)
            } ?: parser.parse(source, response)
        } catch (cancelled: CancellationException) {
            emit(
                SourceSearchPhaseDiagnostic(
                    sourceIdentityHash = sourceIdentityHashForDiagnostics(source.id),
                    phase = SourceSearchDiagnosticPhase.PARSE,
                    elapsedMillis = elapsedMillis(parseStarted),
                    errorCode = if (cancelled is TimeoutCancellationException) "TIMEOUT" else "CANCELLED",
                ),
            )
            throw cancelled
        } catch (failure: Throwable) {
            emit(
                SourceSearchPhaseDiagnostic(
                    sourceIdentityHash = sourceIdentityHashForDiagnostics(source.id),
                    phase = SourceSearchDiagnosticPhase.PARSE,
                    elapsedMillis = elapsedMillis(parseStarted),
                    errorCode = failure.javaClass.simpleName,
                ),
            )
            throw failure
        }
        when (parsed) {
            is EngineResult.Success -> emit(
                SourceSearchPhaseDiagnostic(
                    sourceIdentityHash = sourceIdentityHashForDiagnostics(source.id),
                    phase = SourceSearchDiagnosticPhase.PARSE,
                    elapsedMillis = elapsedMillis(parseStarted),
                    candidateCount = parsed.value.size,
                ),
            )
            is EngineResult.Failure -> emit(
                SourceSearchPhaseDiagnostic(
                    sourceIdentityHash = sourceIdentityHashForDiagnostics(source.id),
                    phase = SourceSearchDiagnosticPhase.PARSE,
                    elapsedMillis = elapsedMillis(parseStarted),
                    errorCode = parsed.cause?.let { "${parsed.code.name}:${it.javaClass.simpleName}" } ?: parsed.code.name,
                ),
            )
        }
        return parsed
    }

    private fun emit(event: SourceSearchPhaseDiagnostic) {
        runCatching { diagnostics?.onSearchPhase(event) }
    }

    private fun elapsedMillis(startedAtNanos: Long): Long =
        ((System.nanoTime() - startedAtNanos) / 1_000_000L).coerceAtLeast(0L)
}
