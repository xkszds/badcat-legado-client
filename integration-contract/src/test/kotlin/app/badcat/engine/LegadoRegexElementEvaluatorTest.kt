package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue

class LegadoRegexElementEvaluatorTest {
    @Test
    fun evaluatesSingleRegexPredicatesAndReportsMalformedPatterns() {
        assertEquals(
            true,
            assertIs<EngineResult.Success<Boolean>>(
                LegadoRegexElementEvaluator.matches("https://example.test/ad?id=42", """ad\?id=\d+"""),
            ).value,
        )
        assertEquals(
            false,
            assertIs<EngineResult.Success<Boolean>>(
                LegadoRegexElementEvaluator.matches("https://example.test/book", "ad"),
            ).value,
        )
        assertEquals(
            EngineErrorCode.PARSE,
            assertIs<EngineResult.Failure>(
                LegadoRegexElementEvaluator.matches("url", "["),
            ).code,
        )
    }

    @Test
    fun enforcesDeadlineForSingleRegexPredicates() {
        val result = LegadoRegexElementEvaluator.matches(
            "a".repeat(100_000) + "!",
            "^(a+)+$",
            timeoutMilliseconds = 10,
        )
        assertEquals(EngineErrorCode.RULE_TIMEOUT, assertIs<EngineResult.Failure>(result).code)
    }

    @Test
    fun extractsFullMatchesInOrder() {
        val result = LegadoRegexElementEvaluator.evaluate(
            "<li>One</li><li>Two</li>",
            """<li>[\s\S]*?</li>""",
        )
        assertEquals(
            listOf("<li>One</li>", "<li>Two</li>"),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }

    @Test
    fun appliesChainedRegexStagesToPriorMatches() {
        val result = LegadoRegexElementEvaluator.evaluate(
            "<section><li>One</li></section><section><li>Two</li></section>",
            """<section>[\s\S]*?</section> && <li>[\s\S]*?</li>""",
        )
        assertEquals(
            listOf("<li>One</li>", "<li>Two</li>"),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }

    @Test
    fun dispatcherSupportsFallbackBetweenRegexCollectionRules() {
        val document = SourceDocument(
            url = "https://example.test/books",
            body = "<li>Fallback book</li>",
        )
        val result = LegadoRuleExpressionDispatcher.evaluateElements(
            document,
            "@regex:missing||@regex:<li>[\\s\\S]*?</li>",
        )
        assertEquals(
            listOf("<li>Fallback book</li>"),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }

    @Test
    fun dispatcherInterleavesRegexCollectionBranches() {
        val document = SourceDocument(
            url = "https://example.test/books",
            body = "<li>A</li><li>B</li>",
        )
        val result = LegadoRuleExpressionDispatcher.evaluateElements(
            document,
            "@regex:<li>A</li>%%<li>B</li>",
        )
        assertEquals(
            listOf("<li>A</li>", "<li>B</li>"),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }

    @Test
    fun rejectsInvalidPatternsAndOversizedStageLists() {
        assertEquals(
            EngineErrorCode.PARSE,
            assertIs<EngineResult.Failure>(
                LegadoRegexElementEvaluator.evaluate("body", "["),
            ).code,
        )
        assertEquals(
            EngineErrorCode.UNSUPPORTED_RULE,
            assertIs<EngineResult.Failure>(
                LegadoRegexElementEvaluator.evaluate("body", List(9) { "x" }.joinToString(" && ")),
            ).code,
        )
    }

    @Test
    fun sourceRuleRegexExtractionDoesNotApplyLocalResourceCaps() {
        val nineStages = List(LegadoRegexElementEvaluator.MAX_STAGES + 1) { "x" }.joinToString("&&")
        assertEquals(
            listOf(listOf("x")),
            assertIs<EngineResult.Success<List<List<String>>>>(
                LegadoRegexElementEvaluator.evaluateSourceRuleRows("x", nineStages),
            ).value,
        )

        val longPattern = "x".repeat(LegadoRegexElementEvaluator.MAX_PATTERN_CHARACTERS + 1)
        assertEquals(
            listOf(listOf(longPattern)),
            assertIs<EngineResult.Success<List<List<String>>>>(
                LegadoRegexElementEvaluator.evaluateSourceRuleRows(longPattern, longPattern),
            ).value,
        )

        val capturePattern = "(x)".repeat(LegadoRegexElementEvaluator.MAX_CAPTURE_GROUPS + 1)
        val captureRow = assertIs<EngineResult.Success<List<List<String>>>>(
            LegadoRegexElementEvaluator.evaluateSourceRuleRows(
                "x".repeat(LegadoRegexElementEvaluator.MAX_CAPTURE_GROUPS + 1),
                capturePattern,
            ),
        ).value.single()
        assertEquals(LegadoRegexElementEvaluator.MAX_CAPTURE_GROUPS + 2, captureRow.size)

        val elementRow = assertIs<EngineResult.Success<List<String>?>>(
            LegadoRegexElementEvaluator.evaluateSourceRuleElementRow(
                "x".repeat(LegadoRegexElementEvaluator.MAX_CAPTURE_GROUPS + 1),
                capturePattern,
            ),
        ).value
        assertEquals(LegadoRegexElementEvaluator.MAX_CAPTURE_GROUPS + 2, elementRow?.size)

        val manyMatches = assertIs<EngineResult.Success<List<List<String>>>>(
            LegadoRegexElementEvaluator.evaluateSourceRuleRows(
                "x".repeat(LegadoRegexElementEvaluator.MAX_MATCHES + 1),
                "x",
            ),
        ).value
        assertEquals(LegadoRegexElementEvaluator.MAX_MATCHES + 1, manyMatches.size)

        val largeInput = "x".repeat(LegadoRegexElementEvaluator.MAX_INPUT_CHARACTERS + 1)
        val largeRow = assertIs<EngineResult.Success<List<List<String>>>>(
            LegadoRegexElementEvaluator.evaluateSourceRuleRows(largeInput, "^x+$"),
        ).value.single()
        assertEquals(largeInput.length, largeRow.first().length)
    }

    @Test
    fun sourceRuleReplacementDoesNotApplyLocalInputPatternOrOutputCaps() {
        val largeInput = "x".repeat(LegadoRegexElementEvaluator.MAX_INPUT_CHARACTERS + 1)
        val largePattern = "x".repeat(LegadoRegexElementEvaluator.MAX_PATTERN_CHARACTERS + 1)
        val largeOutput = "y".repeat(LegadoRegexElementEvaluator.MAX_OUTPUT_CHARACTERS + 1)

        val replacedLargeInput = assertIs<EngineResult.Success<String>>(
            LegadoRegexElementEvaluator.replaceSourceRule(largeInput, "x", "y"),
        ).value
        assertEquals(largeInput.length, replacedLargeInput.length)

        val replacedLargePattern = assertIs<EngineResult.Success<String>>(
            LegadoRegexElementEvaluator.replaceSourceRule(largePattern, largePattern, "z"),
        ).value
        assertEquals("z", replacedLargePattern)

        val replacedLargeOutput = assertIs<EngineResult.Success<String>>(
            LegadoRegexElementEvaluator.replaceSourceRule("x", "x", largeOutput),
        ).value
        assertEquals(largeOutput.length, replacedLargeOutput.length)

        val replacedFirstLargeOutput = assertIs<EngineResult.Success<String>>(
            LegadoRegexElementEvaluator.replaceSourceRule("x", "x", largeOutput, replaceFirst = true),
        ).value
        assertEquals(largeOutput.length, replacedFirstLargeOutput.length)
    }

    @Test
    fun chainedRegexStopsWhenAnIntermediateStageHasNoMatches() {
        val input = "ordinary text"
        val rule = "missing&&^$"

        assertEquals(
            emptyList(),
            assertIs<EngineResult.Success<List<String>>>(
                LegadoRegexElementEvaluator.evaluate(input, rule),
            ).value,
        )
        assertEquals(
            emptyList(),
            assertIs<EngineResult.Success<List<String>>>(
                LegadoRegexElementEvaluator.evaluateScalar(input, rule),
            ).value,
        )
        assertEquals(
            emptyList(),
            assertIs<EngineResult.Success<List<List<String>>>>(
                LegadoRegexElementEvaluator.evaluateRows(input, rule),
            ).value,
        )
        assertEquals(
            emptyList(),
            assertIs<EngineResult.Success<List<List<String>>>>(
                LegadoRegexElementEvaluator.evaluateSourceRuleRowsFromPayload(input, rule),
            ).value,
        )
        assertEquals(
            null,
            assertIs<EngineResult.Success<List<String>?>>(
                LegadoRegexElementEvaluator.evaluateSourceRuleElementRow(input, rule),
            ).value,
        )
    }

    @Test
    fun rejectsOutOfRangeBudgets() {
        assertEquals(
            EngineErrorCode.INVALID_SOURCE,
            assertIs<EngineResult.Failure>(
                LegadoRegexElementEvaluator.evaluate("body", "body", timeoutMilliseconds = 0),
            ).code,
        )
    }
    @Test
    fun extractsHtmlWithSingleQuotedAttributesAndRegexCharacterClasses() {
        val result = LegadoRegexElementEvaluator.evaluate(
            """<div class='book'><h3>Regex Novel</h3></div><div class='other'>Skip</div>""",
            """(?s)<div.*?book.*?>.*?</div>""",
        )
        assertEquals(
            listOf("""<div class='book'><h3>Regex Novel</h3></div>"""),
            assertIs<EngineResult.Success<List<String>>>(result, "Regex evaluation failed: $result").value,
        )
    }

    @Test
    fun enforcesDeadlineDuringCatastrophicBacktracking() {
        val input = "a".repeat(100_000) + "!"
        val started = System.nanoTime()
        val result = LegadoRegexElementEvaluator.evaluate(
            input,
            "^(a+)+$",
            timeoutMilliseconds = 10,
        )
        val elapsedMillis = (System.nanoTime() - started) / 1_000_000
        assertEquals(
            EngineErrorCode.RULE_TIMEOUT,
            assertIs<EngineResult.Failure>(result).code,
        )
        assertTrue(elapsedMillis < 1_000, "Regex deadline was not enforced promptly: ${elapsedMillis}ms")
    }

    @Test
    fun scalarRegexReturnsFirstMatchAndCaptureGroups() {
        val result = LegadoRegexElementEvaluator.evaluateScalar(
            "Title: Regex Novel; Author: Writer",
            """Title:\s*(Regex\s+Novel);\s*Author:\s*(Writer)""",
        )
        assertEquals(
            listOf("Title: Regex Novel; Author: Writer", "Regex Novel", "Writer"),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }

    @Test
    fun scalarRegexSupportsChainedExtractionAndNoMatch() {
        val result = LegadoRegexElementEvaluator.evaluateScalar(
            "<section><h1>Regex Novel</h1></section><section><h1>Other</h1></section>",
            """<section>[\s\S]*?</section> && <h1>(.*?)</h1>""",
        )
        assertEquals(
            listOf("<h1>Regex Novel</h1>", "Regex Novel"),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
        assertEquals(
            emptyList(),
            assertIs<EngineResult.Success<List<String>>>(
                LegadoRegexElementEvaluator.evaluateScalar("nothing", "title:(.*)"),
            ).value,
        )
    }



    @Test
    fun scalarRegexSupportsQuotedHtmlAttributesAndCharacterClassOperators() {
        val result = LegadoRegexElementEvaluator.evaluateScalar(
            """<a class="book">Regex Novel</a>""",
            """<a class="book">([\s\S]*?)</a>""",
        )
        assertEquals(
            listOf("""<a class="book">Regex Novel</a>""", "Regex Novel"),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }


    @Test
    fun collectionRegexSupportsQuotedHtmlAttributes() {
        val result = LegadoRegexElementEvaluator.evaluate(
            """<div class="book">One</div><div class="book">Two</div>""",
            """<div class="book">.*?</div>""",
        )
        assertEquals(
            listOf("""<div class="book">One</div>""", """<div class="book">Two</div>"""),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }

    @Test
    fun regexReplaceFirstPreservesPrefixAndSuffixAndNoMatchReturnsOriginal() {
        assertEquals(
            "before X after two",
            assertIs<EngineResult.Success<String>>(
                LegadoRegexElementEvaluator.replace(
                    "before one after two",
                    "one|two",
                    "X",
                    replaceFirst = true,
                ),
            ).value,
        )
        assertEquals(
            "unchanged",
            assertIs<EngineResult.Success<String>>(
                LegadoRegexElementEvaluator.replace(
                    "unchanged",
                    "missing",
                    "replacement",
                    replaceFirst = true,
                ),
            ).value,
        )
    }

    @Test
    fun invalidRegexReplaceFirstFallsBackToLiteralReplacement() {
        assertEquals(
            "before X after [",
            assertIs<EngineResult.Success<String>>(
                LegadoRegexElementEvaluator.replace(
                    "before [ after [",
                    "[",
                    "X",
                    replaceFirst = true,
                ),
            ).value,
        )
    }

    @Test
    fun invalidReplacementGroupFallsBackToFirstLiteralOccurrence() {
        assertEquals(
            "before $2 after a",
            assertIs<EngineResult.Success<String>>(
                LegadoRegexElementEvaluator.replace(
                    "before a after a",
                    "a",
                    "$2",
                    replaceFirst = true,
                ),
            ).value,
        )
    }

    @Test
    fun regexStageSplitterIgnoresNestedCharacterClassIntersections() {
        val result = LegadoRegexElementEvaluator.evaluateScalar(
            "abcxyz",
            """[a-z&&[^m-p]]+ && ([a-z]+)""",
        )
        assertEquals(
            listOf("abcxyz", "abcxyz"),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }



    @Test
    fun collectionRegexPreservesEveryCaptureGroupAsAnIndependentRow() {
        val result = LegadoRegexElementEvaluator.evaluateRows(
            "Book 12; Book 34",
            """(Book) (\d+)""",
        )
        assertEquals(
            listOf(
                listOf("Book 12", "Book", "12"),
                listOf("Book 34", "Book", "34"),
            ),
            assertIs<EngineResult.Success<List<List<String>>>>(result).value,
        )
    }

    @Test
    fun collectionRegexRowsApplyIntermediateStagesBeforeCapturingFinalRows() {
        val result = LegadoRegexElementEvaluator.evaluateRows(
            "Book 12; Novel 34",
            """(?:Book|Novel) (\d+) && (\d+)""",
        )
        assertEquals(
            listOf(listOf("12", "12"), listOf("34", "34")),
            assertIs<EngineResult.Success<List<List<String>>>>(result).value,
        )
    }

    @Test
    fun collectionRegexRowsReturnEmptyForNoMatchAndRejectMalformedPatterns() {
        assertEquals(
            emptyList(),
            assertIs<EngineResult.Success<List<List<String>>>>(
                LegadoRegexElementEvaluator.evaluateRows("nothing", """Book (\d+)"""),
            ).value,
        )
        assertEquals(
            EngineErrorCode.PARSE,
            assertIs<EngineResult.Failure>(
                LegadoRegexElementEvaluator.evaluateRows("body", "["),
            ).code,
        )
    }

    @Test
    fun collectionRegexRowsEnforceTheSharedExecutionDeadline() {
        val result = LegadoRegexElementEvaluator.evaluateRows(
            "a".repeat(100_000) + "!",
            "^(a+)+$",
            timeoutMilliseconds = 10,
        )
        assertEquals(EngineErrorCode.RULE_TIMEOUT, assertIs<EngineResult.Failure>(result).code)
    }


    @Test
    fun collectionRegexRowsRejectExcessiveCaptureGroupCounts() {
        val excessive = buildString {
            repeat(LegadoRegexElementEvaluator.MAX_CAPTURE_GROUPS + 1) {
                append("(a)")
            }
        }
        val result = LegadoRegexElementEvaluator.evaluateRows(
            "a".repeat(LegadoRegexElementEvaluator.MAX_CAPTURE_GROUPS + 1),
            excessive,
        )
        assertEquals(EngineErrorCode.UNSUPPORTED_RULE, assertIs<EngineResult.Failure>(result).code)
    }


    @Test
    fun genericRegexRowsRetainBalancedCharacterClassIntersectionSupport() {
        val result = LegadoRegexElementEvaluator.evaluateRows(
            "abcxyz",
            """[a-z&&[^m-p]]+""",
        )
        assertEquals(
            listOf(listOf("abcxyz")),
            assertIs<EngineResult.Success<List<List<String>>>>(result).value,
        )
    }



    @Test
    fun sourceRuleRegexPayloadUsesUpstreamToStringConversion() {
        val numberResult = LegadoRegexElementEvaluator.evaluateSourceRuleRowsFromPayload(
            1234,
            """(\d+)""",
        )
        assertEquals(
            listOf(listOf("1234", "1234")),
            assertIs<EngineResult.Success<List<List<String>>>>(numberResult).value,
        )

        val payload = object {
            override fun toString(): String = "Book: Native payload"
        }
        val objectResult = LegadoRegexElementEvaluator.evaluateSourceRuleRowsFromPayload(
            payload,
            """Book: (.+)""",
        )
        assertEquals(
            listOf(listOf("Book: Native payload", "Native payload")),
            assertIs<EngineResult.Success<List<List<String>>>>(objectResult).value,
        )
    }

    @Test
    fun sourceRuleRegexDropsBlankStagesLikeUpstreamSplitNotBlank() {
        val trailing = LegadoRegexElementEvaluator.evaluateSourceRuleRows("a", "a&&")
        val leading = LegadoRegexElementEvaluator.evaluateSourceRuleRows("ab", "&&a")
        val repeated = LegadoRegexElementEvaluator.evaluateSourceRuleRows("ab", "&&a&&  &&")
        val scalar = LegadoRegexElementEvaluator.evaluateSourceRuleElementRow("a", "a&&")
        val blank = LegadoRegexElementEvaluator.evaluateSourceRuleRows("a", "&&")

        assertEquals(listOf(listOf("a", "a")), assertIs<EngineResult.Success<List<List<String>>>>(trailing).value)
        assertEquals(listOf(listOf("a", "a")), assertIs<EngineResult.Success<List<List<String>>>>(leading).value)
        assertEquals(listOf(listOf("a", "a")), assertIs<EngineResult.Success<List<List<String>>>>(repeated).value)
        assertEquals(listOf("a"), assertIs<EngineResult.Success<List<String>?>>(scalar).value)
        assertEquals(EngineErrorCode.UNSUPPORTED_RULE, assertIs<EngineResult.Failure>(blank).code)
    }
    @Test
    fun scalarGetElementThrowsOnNullOptionalCaptureButCollectionUsesEmptyString() {
        assertFailsWith<NullPointerException> {
            LegadoRegexElementEvaluator.evaluateSourceRuleElementRow("book", "(a)?book")
        }
        assertEquals(
            listOf(listOf("book", "")),
            assertIs<EngineResult.Success<List<List<String>>>>(
                LegadoRegexElementEvaluator.evaluateSourceRuleRows("book", "(a)?book"),
            ).value,
        )
    }

}
