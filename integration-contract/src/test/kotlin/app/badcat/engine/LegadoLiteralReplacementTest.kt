package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield

class LegadoLiteralReplacementTest {
    private fun context() = LegadoReplacementContext(
        book = LegadoReplacementBookContext(
            bookUrl = "book-url",
            origin = "source-url",
            originName = "Source",
            name = "Book",
        ),
        chapter = LegadoReplacementChapterContext(
            url = "chapter-url",
            title = "Chapter",
            bookUrl = "book-url",
            index = 0,
            baseUrl = "source-url",
        ),
    )

    @Test
    fun appliesEnabledLiteralContentRulesInLegadoOrderAndScope() {
        val rules = listOf(
            LegadoReplaceRule(LegadoReplaceRuleScope(1, order = 0), "foo", "bar", isRegex = false),
            LegadoReplaceRule(LegadoReplaceRuleScope(2, scope = "Other Book", order = 0), "foo", "wrong", isRegex = false),
            LegadoReplaceRule(LegadoReplaceRuleScope(3, order = 1), "bar", "done", isRegex = false),
            LegadoReplaceRule(LegadoReplaceRuleScope(4, enabled = false, order = -1), "foo", "disabled", isRegex = false),
        )
        val replacement = LegadoLiteralReplacement(rules, "Current Book", "source-x")
        assertEquals("done done", replacement.replace("foo foo"))
    }

    @Test
    fun appliesRegexReplacementWithCaptureGroups() {
        val rules = listOf(
            LegadoReplaceRule(
                LegadoReplaceRuleScope(9),
                """(\d+)""",
                """[$1]""",
                isRegex = true,
                timeoutMillisecond = 1000,
            ),
        )
        val replacement = LegadoLiteralReplacement(rules, "Book", "source")
        assertEquals("chapter [123]", replacement.replace("chapter 123"))
    }

    @Test
    fun acceptsLargePositiveTimeoutWithoutDeadlineOverflow() {
        val rules = listOf(
            LegadoReplaceRule(
                LegadoReplaceRuleScope(13),
                """\d+""",
                "x",
                isRegex = true,
                timeoutMillisecond = Long.MAX_VALUE,
            ),
        )
        val replacement = LegadoLiteralReplacement(rules, "Book", "source")
        assertEquals("chapter x", replacement.replace("chapter 123"))
    }

    @Test
    fun stopsCatastrophicRegexWithinConfiguredDeadline(): Unit {
        val rules = listOf(
            LegadoReplaceRule(
                LegadoReplaceRuleScope(10),
                """^(a+)+$""",
                "x",
                isRegex = true,
                timeoutMillisecond = 1,
            ),
        )
        val replacement = LegadoLiteralReplacement(rules, "Book", "source")
        assertFailsWith<LegadoRegexTimeoutException> {
            replacement.replace("a".repeat(4096) + "!")
        }
    }

    @Test
    fun evaluatesJsReplacementPerMatchWithContext() {
        val rules = listOf(
            LegadoReplaceRule(
                LegadoReplaceRuleScope(11),
                """\d+""",
                "@js:result + ':' + book.name",
                isRegex = true,
                name = "JS rule",
            ),
        )
        val evaluator = LegadoJsReplacementEvaluator {
            LegadoJsReplacementSession { script, jsContext ->
                assertEquals("result + ':' + book.name", script)
                assertEquals("123", jsContext.result)
                assertEquals("Book", jsContext.book?.name)
                jsContext.result + ":" + jsContext.book?.name.orEmpty()
            }
        }
        val replacement = LegadoLiteralReplacement(
            rules = rules,
            bookName = "Book",
            bookOrigin = "source",
            replacementContext = context(),
            jsEvaluator = evaluator,
        )

        assertEquals("chapter 123:Book", replacement.replace("chapter 123"))
    }

    @Test
    fun propagatesParentJobCancellationThroughSynchronousReplaceBridge() {
        val rules = listOf(
            LegadoReplaceRule(LegadoReplaceRuleScope(140), """\d+""", "@js:result", isRegex = true),
        )
        val evaluator = LegadoJsReplacementEvaluator {
            LegadoJsReplacementSession { _, _ -> awaitCancellation() }
        }
        val replacement = LegadoLiteralReplacement(
            rules = rules, bookName = "Book", bookOrigin = "source",
            replacementContext = context(), jsEvaluator = evaluator,
        )
        val parentJob = kotlinx.coroutines.Job()
        val cancelThread = Thread {
            Thread.sleep(50)
            parentJob.cancel()
        }
        cancelThread.start()
        try {
            assertFailsWith<kotlinx.coroutines.CancellationException> {
                replacement.replace("chapter 123", parentJob)
            }
        } finally {
            cancelThread.join()
        }
    }

    @Test
    fun propagatesParentJobCancellationDuringSynchronousRegexReplacement() {
        val rules = listOf(
            LegadoReplaceRule(
                LegadoReplaceRuleScope(141),
                """^(a+)+$""",
                "x",
                isRegex = true,
                timeoutMillisecond = 5_000,
            ),
        )
        val replacement = LegadoLiteralReplacement(rules, "Book", "source")
        val parentJob = kotlinx.coroutines.Job()
        val cancelThread = Thread {
            Thread.sleep(50)
            parentJob.cancel()
        }
        cancelThread.start()
        try {
            assertFailsWith<kotlinx.coroutines.CancellationException> {
                replacement.replace("a".repeat(4096) + "!", parentJob)
            }
        } finally {
            cancelThread.join()
        }
    }

    @Test
    fun propagatesParentCancellationIntoJsReplacementSession() = runBlocking {
        val rules = listOf(
            LegadoReplaceRule(
                LegadoReplaceRuleScope(14),
                """\d+""",
                "@js:result",
                isRegex = true,
            ),
        )
        val evaluator = LegadoJsReplacementEvaluator {
            LegadoJsReplacementSession { _, _ -> awaitCancellation() }
        }
        val replacement = LegadoLiteralReplacement(
            rules = rules,
            bookName = "Book",
            bookOrigin = "source",
            replacementContext = context(),
            jsEvaluator = evaluator,
        )

        val job = launch { replacement.replaceSuspend("chapter 123") }
        yield()
        job.cancelAndJoin()
    }

    @Test
    fun failsClosedWhenJsReplacementHasNoHost() {
        val rules = listOf(
            LegadoReplaceRule(LegadoReplaceRuleScope(12), """\d+""", "@js:result", isRegex = true),
        )
        val replacement = LegadoLiteralReplacement(rules, "Book", "source")
        assertFailsWith<UnsupportedOperationException> {
            replacement.replace("chapter 123")
        }
    }

    @Test
    fun ignoresEmptyPatternsLikeLegadoContentProcessor() {
        val replacement = LegadoLiteralReplacement(
            listOf(LegadoReplaceRule(LegadoReplaceRuleScope(1), "", "ignored", isRegex = false)),
            "Book",
            "source",
        )
        assertEquals("unchanged", replacement.replace("unchanged"))
    }

    @Test
    fun bindsNullBookWhenOptionalTitleReplacementBookIsAbsent() {
        val rules = listOf(
            LegadoReplaceRule(
                LegadoReplaceRuleScope(31, scopeTitle = true),
                """\d+""",
                "@js:result + ':' + (book == null)",
                isRegex = true,
            ),
        )
        val nullBookContext = context().copy(jsBookIsNull = true)
        val evaluator = LegadoJsReplacementEvaluator {
            LegadoJsReplacementSession { _, jsContext ->
                assertEquals(null, jsContext.book)
                jsContext.result + ":true"
            }
        }
        val replacement = LegadoLiteralReplacement(
            rules = rules,
            bookName = "",
            bookOrigin = "",
            target = LegadoReplaceRuleTarget.TITLE,
            replacementContext = nullBookContext,
            jsEvaluator = evaluator,
        )
        assertEquals("123:true", replacement.replace("123"))
    }

    @Test
    fun jsReplacementEscapesBackslashButKeepsDollarCaptureExpansion() {
        val rules = listOf(
            LegadoReplaceRule(
                LegadoReplaceRuleScope(32),
                "(a)",
                "@js:result",
                isRegex = true,
            ),
        )
        val evaluator = LegadoJsReplacementEvaluator {
            LegadoJsReplacementSession { _, _ -> "$1\\tail" }
        }
        val replacement = LegadoLiteralReplacement(
            rules = rules,
            bookName = "Book",
            bookOrigin = "source",
            replacementContext = context(),
            jsEvaluator = evaluator,
        )
        assertEquals("a\\tail", replacement.replace("a"))
    }
}
