package app.badcat.engine

import java.util.regex.Pattern
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.runBlocking
import kotlin.coroutines.EmptyCoroutineContext

/** The Legado replacement-rule target selected from DAO scope flags. */
enum class LegadoReplaceRuleTarget { CONTENT, TITLE }

/** Executable subset of a Legado replacement rule. */
data class LegadoReplaceRule(
    val scopeRule: LegadoReplaceRuleScope,
    val pattern: String,
    val replacement: String,
    val isRegex: Boolean = true,
    val timeoutMillisecond: Long = LegadoReplaceRuleCodec.DEFAULT_TIMEOUT_MILLISECOND,
    val name: String = scopeRule.id.toString(),
)

/** Raised when a rule's regular expression or JavaScript exceeds its time budget. */
class LegadoRegexTimeoutException(
    val ruleId: Long,
    val timeoutMillisecond: Long,
) : RuntimeException(
    "Legado replacement rule '" + ruleId + "' exceeded " + timeoutMillisecond + "ms execution budget"
)

/**
 * Executes scoped Legado replacement rules. Regex matching uses a deadline-aware
 * CharSequence; @js expressions run in the caller's suspend context for deadline and cancellation parity.
 */
class LegadoLiteralReplacement(
    private val rules: List<LegadoReplaceRule>,
    private val bookName: String,
    private val bookOrigin: String,
    private val target: LegadoReplaceRuleTarget = LegadoReplaceRuleTarget.CONTENT,
    private val replacementContext: LegadoReplacementContext? = null,
    private val jsEvaluator: LegadoJsReplacementEvaluator? = null,
) : BookTextReplacement {

    override fun replace(chapterText: String): String = replace(chapterText, null)

    /** Synchronous Legado callers can link replacement execution to their request Job. */
    fun replace(chapterText: String, parentJob: Job?): String =
        runBlocking(parentJob ?: EmptyCoroutineContext) { replaceSuspend(chapterText) }

    /** Suspendable path used by the reading pipeline so Rhino observes its parent Job. */
    suspend fun replaceSuspend(chapterText: String): String {
        currentCoroutineContext().ensureActive()
        val scopes = rules.map { it.scopeRule }
        val selectedScopes = when (target) {
            LegadoReplaceRuleTarget.CONTENT ->
                LegadoReplaceRuleSelector.forContent(scopes, bookName, bookOrigin)
            LegadoReplaceRuleTarget.TITLE ->
                LegadoReplaceRuleSelector.forTitle(scopes, bookName, bookOrigin)
        }
        val selected = selectedScopes.mapNotNull { selectedScope ->
            rules.firstOrNull { it.scopeRule.id == selectedScope.id }
        }.filter { it.pattern.isNotEmpty() }

        var text = chapterText
        for (rule in selected) {
            currentCoroutineContext().ensureActive()
            text = if (!rule.isRegex) {
                text.replace(rule.pattern, rule.replacement)
            } else {
                replaceRegexBounded(text, rule)
            }
            currentCoroutineContext().ensureActive()
        }
        return text
    }

    private suspend fun replaceRegexBounded(input: String, rule: LegadoReplaceRule): String {
        val timeout = rule.timeoutMillisecond.takeIf { it > 0 }
            ?: LegadoReplaceRuleCodec.DEFAULT_TIMEOUT_MILLISECOND
        currentCoroutineContext().ensureActive()
        val job = currentCoroutineContext()[Job]
        val timeoutNanos = timeout.coerceAtMost(Long.MAX_VALUE / 1_000_000L) * 1_000_000L
        val startedAtNanos = System.nanoTime()
        val boundedInput = DeadlineCharSequence(input, startedAtNanos, timeoutNanos, rule.scopeRule.id, timeout, job)
        val pattern = Pattern.compile(rule.pattern)
        currentCoroutineContext().ensureActive()
        val matcher = pattern.matcher(boundedInput)
        val output = StringBuffer()
        val isJs = rule.replacement.startsWith("@js:")
        val jsScript = if (isJs) rule.replacement.substring(4) else rule.replacement
        val jsSession = if (isJs) {
            jsEvaluator?.createSession(rule.name) ?: throw UnsupportedOperationException(
                "JavaScript replacement for rule '" + rule.scopeRule.id + "' has no Rhino host"
            )
        } else {
            null
        }
        while (matcher.find()) {
            val replacement = if (isJs) {
                val context = replacementContext ?: throw UnsupportedOperationException(
                    "JavaScript replacement for rule '" + rule.scopeRule.id + "' has no book/chapter context"
                )
                jsSession!!.evaluate(
                    jsScript,
                    LegadoJsReplacementContext(
                        ruleId = rule.scopeRule.id,
                        ruleName = rule.name,
                        result = matcher.group(),
                        timeoutMillisecond = boundedInput.remainingMilliseconds(),
                        configuredTimeoutMillisecond = timeout,
                        book = if (context.jsBookIsNull) null else context.book,
                        chapter = context.chapter,
                    ),
                )
            } else {
                rule.replacement
            }
            matcher.appendReplacement(
                output,
                if (isJs) replacement.quoteReplacementJs() else replacement,
            )
        }
        matcher.appendTail(output)
        return output.toString()
    }

    private class DeadlineCharSequence(
        private val delegate: CharSequence,
        private val startedAtNanos: Long,
        private val timeoutNanos: Long,
        private val ruleId: Long,
        private val timeoutMillisecond: Long,
        private val job: Job?,
    ) : CharSequence {
        override val length: Int
            get() {
                checkDeadline()
                return delegate.length
            }

        override fun get(index: Int): Char {
            checkDeadline()
            return delegate[index]
        }

        override fun subSequence(startIndex: Int, endIndex: Int): CharSequence {
            checkDeadline()
            return DeadlineCharSequence(
                delegate.subSequence(startIndex, endIndex),
                startedAtNanos,
                timeoutNanos,
                ruleId,
                timeoutMillisecond,
                job,
            )
        }

        override fun toString(): String {
            checkDeadline()
            return delegate.toString()
        }

        fun remainingMilliseconds(): Long {
            job?.ensureActive()
            val elapsedNanos = System.nanoTime() - startedAtNanos
            val remainingNanos = timeoutNanos - elapsedNanos
            if (remainingNanos <= 0L) {
                throw LegadoRegexTimeoutException(ruleId, timeoutMillisecond)
            }
            return (remainingNanos / 1_000_000L).coerceAtLeast(1L)
        }

        private fun checkDeadline() {
            job?.ensureActive()
            if (System.nanoTime() - startedAtNanos >= timeoutNanos) {
                throw LegadoRegexTimeoutException(ruleId, timeoutMillisecond)
            }
        }
    }
}


/** Pinned String.quoteReplacementJs(): escape backslashes only; dollar groups remain active. */
private fun String.quoteReplacementJs(): String {
    if (!contains('\\')) return this
    return buildString(length + 4) {
        for (character in this@quoteReplacementJs) {
            if (character == '\\') append("\\\\") else append(character)
        }
    }
}
