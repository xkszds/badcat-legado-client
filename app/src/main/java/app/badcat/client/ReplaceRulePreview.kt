package app.badcat.client

import com.script.ScriptBindings
import com.script.rhino.RhinoInterruptError
import com.script.rhino.RhinoScriptEngine
import io.legado.app.data.entities.ReplaceRule
import io.legado.app.exception.NoStackTraceException
import app.badcat.client.runtime.LegadoRegexJsExtensions
import io.legado.app.utils.quoteReplacementJs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.util.concurrent.TimeUnit

object ReplaceRulePreview {

    const val MAX_SAMPLE_LENGTH = 300

    fun normalizeSample(sample: String): String {
        val normalized = sample.take(MAX_SAMPLE_LENGTH)
        return if (normalized.lastOrNull()?.isHighSurrogate() == true) normalized.dropLast(1) else normalized
    }

    suspend fun apply(rule: ReplaceRule, sample: String): String {
        return apply(rule, sample, System::nanoTime)
    }

    internal suspend fun apply(
        rule: ReplaceRule,
        sample: String,
        nanoTime: () -> Long
    ): String {
        if (sample.isEmpty() || rule.pattern.isEmpty()) return sample
        if (!rule.isRegex) return sample.replace(rule.pattern, rule.replacement)
        return try {
            withTimeout(rule.getValidTimeoutMillisecond()) {
                withContext(Dispatchers.Default) {
                    applyRegex(rule, sample, nanoTime)
                }
            }
        } catch (error: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            throw ReplaceRulePreviewException(ReplaceRulePreviewException.Reason.TIMEOUT)
        } catch (_: PreviewDeadlineException) {
            throw ReplaceRulePreviewException(ReplaceRulePreviewException.Reason.TIMEOUT)
        }
    }

    private suspend fun applyRegex(
        rule: ReplaceRule,
        sample: String,
        nanoTime: () -> Long
    ): String {
        val timeoutNanos = TimeUnit.MILLISECONDS.toNanos(rule.getValidTimeoutMillisecond())
        val startedAt = nanoTime()
        val coroutineContext = currentCoroutineContext()
        val input = DeadlineCharSequence(
            sample,
            startedAt,
            timeoutNanos,
            nanoTime,
            shouldContinue = { coroutineContext[Job]?.isActive != false }
        )
        val matcher = rule.pattern.toRegex().toPattern().matcher(input)
        val output = StringBuffer()
        val isJs = rule.replacement.startsWith("@js:")
        val replacement = if (isJs) rule.replacement.substring(4) else rule.replacement
        val jsExtensions by lazy { LegadoRegexJsExtensions(rule.name) }
        while (matcher.find()) {
            coroutineContext.ensureActive()
            if (isJs) {
                val jsResult = evaluateJsReplacement(
                    replacement,
                    matcher.group(),
                    jsExtensions,
                    coroutineContext
                )
                matcher.appendReplacement(output, jsResult.quoteReplacementJs())
            } else {
                matcher.appendReplacement(output, replacement)
            }
        }
        matcher.appendTail(output)
        return output.toString()
    }

    private fun evaluateJsReplacement(
        script: String,
        result: String,
        jsExtensions: LegadoRegexJsExtensions,
        coroutineContext: kotlin.coroutines.CoroutineContext
    ): String {
        // The editor has no real book/chapter object; reject direct property access rather than
        // silently evaluating it against null. String literals such as "book" remain valid.
        if (containsUnavailableContextReference(script)) {
            throw ReplaceRulePreviewException(ReplaceRulePreviewException.Reason.CONTEXT_UNAVAILABLE)
        }
        return try {
            val bindings = ScriptBindings().apply {
                this["result"] = result
                this["chapter"] = null
                this["book"] = null
                this["java"] = jsExtensions
            }
            RhinoScriptEngine.eval(script, bindings, coroutineContext).toString()
        } catch (error: CancellationException) {
            throw error
        } catch (error: RhinoInterruptError) {
            val cancellation = error.cause as? CancellationException
            if (cancellation != null) throw cancellation
            throw error
        } catch (_: Exception) {
            throw ReplaceRulePreviewException(ReplaceRulePreviewException.Reason.JS_EVALUATION)
        }
    }

    private class DeadlineCharSequence(
        private val source: CharSequence,
        private val startedAt: Long,
        private val timeoutNanos: Long,
        private val nanoTime: () -> Long,
        private val shouldContinue: () -> Boolean,
        private val start: Int = 0,
        private val end: Int = source.length
    ) : CharSequence {

        override val length: Int
            get() = end - start

        override fun get(index: Int): Char {
            checkDeadline()
            return source[start + index]
        }

        override fun subSequence(startIndex: Int, endIndex: Int): CharSequence {
            checkDeadline()
            return DeadlineCharSequence(
                source,
                startedAt,
                timeoutNanos,
                nanoTime,
                shouldContinue,
                start + startIndex,
                start + endIndex
            )
        }

        override fun toString(): String {
            checkDeadline()
            return source.subSequence(start, end).toString()
        }

        private fun checkDeadline() {
            if (!shouldContinue()) throw CancellationException("Preview cancelled")
            if (nanoTime() - startedAt > timeoutNanos) {
                throw PreviewDeadlineException()
            }
        }
    }

    private class PreviewDeadlineException : RuntimeException()

    internal fun containsUnavailableContextReference(script: String): Boolean =
        scanJavaScriptCode(script, 0, stopAtClosingBrace = false).first

    /**
     * Only free book/chapter identifiers are unavailable. Member names, object keys,
     * strings, comments and regular-expression literals are not context references.
     * Template literal expressions are scanned recursively.
     */
    private fun scanJavaScriptCode(
        script: String,
        start: Int,
        stopAtClosingBrace: Boolean,
    ): Pair<Boolean, Int> {
        var index = start
        var braceDepth = 0
        while (index < script.length) {
            val current = script[index]
            val next = script.getOrNull(index + 1)
            when {
                current == '\'' || current == '"' -> index = skipQuoted(script, index, current)
                current == '\u0060' -> {
                    val template = scanTemplateLiteral(script, index + 1)
                    if (template.first) return template
                    index = template.second
                }
                current == '/' && next == '/' -> {
                    index += 2
                    while (index < script.length && script[index] != '\n' && script[index] != '\r') index++
                }
                current == '/' && next == '*' -> {
                    index += 2
                    while (index < script.length && !(script[index] == '*' && script.getOrNull(index + 1) == '/')) index++
                    index = (index + 2).coerceAtMost(script.length)
                }
                current == '/' && canStartRegexLiteral(script, index) -> index = skipRegexLiteral(script, index)
                current == '{' -> {
                    braceDepth++
                    index++
                }
                current == '}' -> {
                    if (stopAtClosingBrace && braceDepth == 0) return false to (index + 1)
                    braceDepth = (braceDepth - 1).coerceAtLeast(0)
                    index++
                }
                current.isLetter() || current == '_' || current == '$' -> {
                    val tokenStart = index++
                    while (index < script.length &&
                        (script[index].isLetterOrDigit() || script[index] == '_' || script[index] == '$')
                    ) index++
                    val token = script.substring(tokenStart, index)
                    if ((token == "book" || token == "chapter") &&
                        !isMemberOrKey(script, tokenStart, index)
                    ) return true to index
                }
                else -> index++
            }
        }
        return false to index
    }

    private fun scanTemplateLiteral(script: String, start: Int): Pair<Boolean, Int> {
        var index = start
        while (index < script.length) {
            when {
                script[index] == '\\' -> index = (index + 2).coerceAtMost(script.length)
                script[index] == '\u0060' -> return false to (index + 1)
                script[index] == '$' && script.getOrNull(index + 1) == '{' -> {
                    val expression = scanJavaScriptCode(script, index + 2, stopAtClosingBrace = true)
                    if (expression.first) return expression
                    index = expression.second
                }
                else -> index++
            }
        }
        return false to index
    }

    private fun skipQuoted(script: String, start: Int, quote: Char): Int {
        var index = start + 1
        var escaped = false
        while (index < script.length) {
            val current = script[index++]
            if (escaped) escaped = false
            else if (current == '\\') escaped = true
            else if (current == quote) break
        }
        return index
    }

    private fun canStartRegexLiteral(script: String, slashIndex: Int): Boolean {
        var previous = slashIndex - 1
        while (previous >= 0 && script[previous].isWhitespace()) previous--
        if (previous < 0) return true
        if (script[previous] in "=(:,[!&|?{};>") return true
        if (script[previous].isLetter()) {
            var start = previous
            while (start > 0 && (script[start - 1].isLetterOrDigit() || script[start - 1] == '_')) start--
            return script.substring(start, previous + 1) in setOf(
                "return", "throw", "case", "delete", "void", "typeof", "instanceof",
                "in", "of", "yield", "await", "else", "do",
            )
        }
        return false
    }

    private fun skipRegexLiteral(script: String, start: Int): Int {
        var index = start + 1
        var escaped = false
        var inCharacterClass = false
        while (index < script.length) {
            val current = script[index++]
            if (escaped) escaped = false
            else if (current == '\\') escaped = true
            else if (current == '[') inCharacterClass = true
            else if (current == ']') inCharacterClass = false
            else if (current == '/' && !inCharacterClass) {
                while (index < script.length && script[index].isLetter()) index++
                return index
            } else if (current == '\n' || current == '\r') return index
        }
        return index
    }

    private fun isMemberOrKey(script: String, start: Int, end: Int): Boolean {
        var previous = start - 1
        while (previous >= 0 && script[previous].isWhitespace()) previous--
        var next = end
        while (next < script.length && script[next].isWhitespace()) next++
        return (previous >= 0 && (script[previous] == '.' || script[previous] == '#')) ||
            (next < script.length && script[next] == ':')
    }
}

internal class ReplaceRulePreviewException(val reason: Reason) : NoStackTraceException(reason.name) {
    enum class Reason {
        TIMEOUT,
        CONTEXT_UNAVAILABLE,
        JS_EVALUATION
    }
}
