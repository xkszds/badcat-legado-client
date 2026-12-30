package app.badcat.engine

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/**
 * Bounded adapter for official Legado BookInfoRule field names.
 * Script/template expansion and source-specific initialization remain unsupported.
 */
class CssBookInfoParser {

    /** Executes bounded JavaScript scalar fields for production detail loading. */
    suspend fun parseWithScripts(
        source: BookSource,
        response: SourceHttpResponse,
        requestedBookUrl: String,
        scriptRuntime: SourceScriptRuntime,
        fallbackBookName: String? = null,
    ): EngineResult<BookDetail> {
        if (requestedBookUrl.isBlank()) {
            return EngineResult.Failure(EngineErrorCode.INVALID_SOURCE, "Requested book URL must not be blank")
        }
        val rules = when (val result = SourceRuleResolver.resolveObject(source, SourceRuleStage.BOOK_INFO)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value.fields
        }
        val safeBookUrl = runCatching { WebUrlResolver.resolve(response.finalUrl, requestedBookUrl) }
            .getOrElse {
                return EngineResult.Failure(
                    EngineErrorCode.UNSUPPORTED_RULE,
                    "Requested book URL could not be resolved using the pinned Legado URL rules",
                    it,
                )
            }
        var currentResult = response.body
        var document = SourceDocument(response.finalUrl, currentResult, response.contentType)
        val initRule = rules["init"]?.trim().orEmpty()
        if (initRule.isNotBlank()) {
            val withoutPut = when (val put = LegadoPutRule.resolve(source, initRule, document, scriptRuntime)) {
                is EngineResult.Failure -> return put
                is EngineResult.Success -> put.value
            }
            if (withoutPut.isNotBlank()) {
                val initialized = if (withoutPut.startsWith("@js:", true) || withoutPut.startsWith("javascript:", true)) {
                    when (val result = scriptRuntime.evaluate(
                        source,
                        withoutPut.substringAfter(':').trim(),
                        mapOf(
                            "result" to currentResult,
                            "baseUrl" to response.finalUrl,
                            "sourceUrl" to source.id,
                            "sourceId" to source.id,
                            "sourceName" to source.name,
                            "ruleName" to "init",
                        ),
                    )) {
                        is EngineResult.Failure -> return result
                        is EngineResult.Success -> result.value
                    }
                } else {
                    val path = normalizeJsonRule(withoutPut)
                    val selected = when (val result = LegadoJsonPathResultAdapter.getObject(document.body, path)) {
                        is EngineResult.Failure -> return result
                        is EngineResult.Success -> result.value
                            ?: return EngineResult.Failure(EngineErrorCode.NOT_FOUND, "Book-info init rule returned no data")
                    }
                    // AnalyzeRule.getElement(init) returns the native JSON object.
                    // Keep it valid JSON when the string-backed SourceDocument is rebuilt.
                    if (selected is String) selected else com.google.gson.Gson().toJson(selected)
                }
                currentResult = initialized
                document = SourceDocument(response.finalUrl, currentResult, "application/json")
            }
        }

        suspend fun field(name: String): EngineResult<String?> {
            currentCoroutineContext().ensureActive()
            val expression = rules[name]?.takeIf(String::isNotBlank) ?: return EngineResult.Success(null)
            val directGet = LegadoPutRule.isDirectGet(expression)
            var trimmed = when (val put = LegadoPutRule.resolve(source, expression.trim(), document, scriptRuntime)) {
                is EngineResult.Failure -> return put
                is EngineResult.Success -> put.value
            }
            trimmed = when (val expanded = LegadoEmbeddedRuleTemplate.resolve(
                    source = source,
                    template = trimmed,
                    result = currentResult,
                    baseUrl = response.finalUrl,
                    ruleName = name,
                    scriptRuntime = scriptRuntime,
                )) {
                    is EngineResult.Failure -> return expanded
                    is EngineResult.Success -> expanded.value
                }
            if (directGet) {
                val value = trimmed.trim().takeIf(String::isNotEmpty) ?: return EngineResult.Success(null)
                if (name == "coverUrl" || name == "tocUrl") {
                    return runCatching { EngineResult.Success(WebUrlResolver.resolve(response.finalUrl, value)) }
                        .getOrElse { EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Book-info $name value could not be resolved", it) }
                }
                return EngineResult.Success(value)
            }
            if ((name == "coverUrl" || name == "tocUrl") && isLiteralUrlRule(trimmed)) {
                return runCatching { EngineResult.Success(WebUrlResolver.resolve(response.finalUrl, trimmed)) }
                    .getOrElse { EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Book-info $name literal could not be resolved", it) }
            }
            if (trimmed.startsWith("@js:", true) || trimmed.startsWith("javascript:", true)) {
                val script = trimmed.substringAfter(':').trim()
                if (script.isBlank()) return EngineResult.Failure(
                    EngineErrorCode.UNSUPPORTED_RULE, "Empty JavaScript rule for book-info field '$name'",
                )
                return when (val result = scriptRuntime.evaluate(
                    source,
                    script,
                    mapOf(
                        "result" to currentResult,
                        "baseUrl" to response.finalUrl,
                        "sourceUrl" to source.id,
                        "sourceId" to source.id,
                        "sourceName" to source.name,
                        "ruleName" to name,
                    ),
                )) {
                    is EngineResult.Failure -> result
                    is EngineResult.Success -> EngineResult.Success(result.value.trim().takeIf(String::isNotEmpty))
                }
            }
            trimmed = normalizeJsonRuleForDocument(document, trimmed)
            val normalized = when (name) {
                "coverUrl", "tocUrl" -> trimmed
                else -> trimmed
            }
            return when (val result = LegadoRuleExpressionDispatcher.evaluate(document, normalized)) {
                is EngineResult.Failure -> result
                is EngineResult.Success -> EngineResult.Success(
                    LegadoRuleExpressionDispatcher.firstScalarValue(normalized, result.value)
                        ?.trim()?.takeIf(String::isNotEmpty),
                )
            }
        }

        val values = linkedMapOf<String, String?>()
        val optionalMetadataFields = setOf("kind", "wordCount", "intro", "coverUrl", "lastChapter", "bookStatus")
        for (name in listOf("name", "author", "kind", "wordCount", "intro", "coverUrl", "lastChapter", "tocUrl", "bookStatus")) {
            val result = try {
                field(name)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                // Pinned BookInfo catches thrown exceptions for optional metadata fields,
                // then checks cancellation and continues with the remaining fields.
                if (name !in optionalMetadataFields) throw failure
                // Pinned BookInfo checks the owning Job immediately after each optional-field catch.
                currentCoroutineContext().ensureActive()
                values[name] = null
                continue
            }
            when (result) {
                is EngineResult.Failure -> {
                    if (name !in optionalMetadataFields) return result
                    // A non-cancellation field failure must not mask cancellation of the parent Job.
                    currentCoroutineContext().ensureActive()
                    if (result.code == EngineErrorCode.CANCELLED) return result
                    values[name] = null
                }
                is EngineResult.Success -> values[name] = result.value
            }
        }
        val name = values["name"] ?: fallbackBookName?.trim()?.takeIf(String::isNotEmpty) ?: return EngineResult.Failure(
            EngineErrorCode.NOT_FOUND,
            "Book-info rule did not produce a book name for source '${source.id}'",
        )
        fun resolveOptionalUrl(key: String): EngineResult<String?> {
            val raw = values[key] ?: return EngineResult.Success(null)
            return runCatching { WebUrlResolver.resolve(response.finalUrl, raw) }.fold(
                onSuccess = { EngineResult.Success(it) },
                onFailure = {
                    EngineResult.Failure(
                        EngineErrorCode.UNSUPPORTED_RULE,
                        "Book-info $key could not be resolved",
                        it,
                    )
                },
            )
        }
        val cover = when (val result = resolveOptionalUrl("coverUrl")) {
            is EngineResult.Failure -> {
                if (result.code == EngineErrorCode.CANCELLED) return result
                null
            }
            is EngineResult.Success -> result.value
        }
        val toc = when (val result = resolveOptionalUrl("tocUrl")) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value ?: response.finalUrl
        }
        return EngineResult.Success(
            BookDetail(
                sourceId = source.id,
                name = name,
                author = values["author"],
                bookUrl = safeBookUrl,
                coverUrl = cover,
                intro = values["intro"],
                latestChapter = values["lastChapter"],
                tocUrl = toc,
                status = values["bookStatus"],
                kind = values["kind"],
                wordCount = values["wordCount"],
            ),
        )
    }


    private fun isLiteralUrlRule(value: String): Boolean =
        value.startsWith("http://", true) || value.startsWith("https://", true) ||
            value.startsWith("/") || value.startsWith("./") || value.startsWith("../")

    private fun normalizeJsonRule(rule: String): String {
        val trimmed = rule.trim()
        return if (trimmed.startsWith("$") || trimmed.startsWith("@json", true)) trimmed else "$.$trimmed"
    }

    private fun normalizeJsonRuleForDocument(document: SourceDocument, rule: String): String {
        val trimmed = rule.trim()
        val isJson = document.body.trimStart().let { it.startsWith("{") || it.startsWith("[") }
        val isBarePath = trimmed.matches(Regex("[A-Za-z_$][A-Za-z0-9_$]*(\\.[A-Za-z_$][A-Za-z0-9_$]*)*"))
        return if (isJson && isBarePath) "$.$trimmed" else trimmed
    }

    fun parse(
        source: BookSource,
        response: SourceHttpResponse,
        requestedBookUrl: String,
        fallbackBookName: String? = null,
    ): EngineResult<BookDetail> {
        if (requestedBookUrl.isBlank()) {
            return EngineResult.Failure(
                EngineErrorCode.INVALID_SOURCE,
                "Requested book URL must not be blank",
            )
        }
        val rules = when (val result = SourceRuleResolver.resolveObject(source, SourceRuleStage.BOOK_INFO)) {
            is EngineResult.Failure -> return result
            is EngineResult.Success -> result.value.fields
        }
        val safeBookUrl = runCatching {
            WebUrlResolver.resolve(response.finalUrl, requestedBookUrl)
        }.getOrElse {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "Requested book URL could not be resolved",
                it,
            )
        }
        val document = SourceDocument(response.finalUrl, response.body, response.contentType)

        fun field(name: String): EngineResult<String?> {
            val expression = rules[name]?.takeIf(String::isNotBlank) ?: return EngineResult.Success(null)
            if (expression.contains("@js:", true) || expression.contains("{{") ||
                expression.contains("}}") || expression.contains("替换")
            ) {
                return EngineResult.Failure(
                    EngineErrorCode.UNSUPPORTED_RULE,
                    "Book-info field '$name' requires unsupported script/template/replace behavior",
                )
            }
            val extractionRule = when (name) {
                "coverUrl", "tocUrl" -> expression
                else -> expression
            }
            return when (val result = LegadoRuleExpressionDispatcher.evaluate(document, extractionRule)) {
                is EngineResult.Failure -> result
                is EngineResult.Success -> EngineResult.Success(
                    LegadoRuleExpressionDispatcher.firstScalarValue(extractionRule, result.value)
                        ?.trim()?.takeIf(String::isNotEmpty),
                )
            }
        }

        val name = when (val value = field("name")) {
            is EngineResult.Failure -> return value
            is EngineResult.Success -> value.value
        } ?: fallbackBookName?.trim()?.takeIf(String::isNotEmpty) ?: return EngineResult.Failure(
            EngineErrorCode.NOT_FOUND,
            "Book-info rule did not produce a book name for source '${source.id}'",
        )

        fun resolveUrl(value: String?): EngineResult<String?> = if (value == null) {
            EngineResult.Success(null)
        } else {
            runCatching { WebUrlResolver.resolve(response.finalUrl, value) }.fold(
                onSuccess = { EngineResult.Success(it) },
                onFailure = { EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Book-info URL could not be resolved", it) },
            )
        }

        fun optionalField(name: String): EngineResult<String?> = try {
            when (val value = field(name)) {
                is EngineResult.Failure -> if (value.code == EngineErrorCode.CANCELLED) value else EngineResult.Success(null)
                is EngineResult.Success -> value
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            EngineResult.Success(null)
        }
        val author = when (val value = field("author")) {
            is EngineResult.Failure -> return value
            is EngineResult.Success -> value.value
        }
        val kind = when (val value = optionalField("kind")) {
            is EngineResult.Failure -> return value
            is EngineResult.Success -> value.value
        }
        val wordCount = when (val value = optionalField("wordCount")) {
            is EngineResult.Failure -> return value
            is EngineResult.Success -> value.value
        }
        val intro = when (val value = optionalField("intro")) {
            is EngineResult.Failure -> return value
            is EngineResult.Success -> value.value
        }
        val cover = when (val value = optionalField("coverUrl")) {
            is EngineResult.Failure -> return value
            is EngineResult.Success -> value.value
        }
        val latest = when (val value = optionalField("lastChapter")) {
            is EngineResult.Failure -> return value
            is EngineResult.Success -> value.value
        }
        val toc = when (val value = field("tocUrl")) {
            is EngineResult.Failure -> return value
            is EngineResult.Success -> value.value
        }
        val bookStatus = when (val value = optionalField("bookStatus")) {
            is EngineResult.Failure -> return value
            is EngineResult.Success -> value.value
        }

        val resolvedCover = when (val value = resolveUrl(cover)) {
            is EngineResult.Failure -> {
                if (value.code == EngineErrorCode.CANCELLED) return value
                null
            }
            is EngineResult.Success -> value.value
        }
        val resolvedToc = when (val value = resolveUrl(toc)) {
            is EngineResult.Failure -> return value
            is EngineResult.Success -> value.value ?: response.finalUrl
        }

        return EngineResult.Success(
            BookDetail(
                sourceId = source.id,
                name = name,
                author = author,
                bookUrl = safeBookUrl,
                coverUrl = resolvedCover,
                intro = intro,
                latestChapter = latest,
                tocUrl = resolvedToc,
                status = bookStatus,
                kind = kind,
                wordCount = wordCount,
            ),
        )
    }
}
