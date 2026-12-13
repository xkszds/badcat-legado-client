package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class RuleExpressionTokenizerTest {
    // Authorized test-only Stage 1 validation trigger; no APK build is requested.

    @Test
    fun preservesWhitespaceWhenNoTopLevelOperatorExists() {
        val expression = "  div.book@text  "
        assertEquals(
            RuleExpressionParts(null, listOf(expression)),
            RuleExpressionTokenizer.splitByFirstTopLevelOperator(expression),
        )
    }

    @Test
    fun splitsOnlyTopLevelOperators() {
        assertEquals(
            listOf("div.a@text ", " span.b@text ", " p.c@text"),
            RuleExpressionTokenizer.splitTopLevel(
                "div.a@text && span.b@text && p.c@text",
                "&&",
            ),
        )
    }

    @Test
    fun preservesOperatorsInsideQuotesAndNestedGroups() {
        val expression = """a[data-label="A && B"] || :contains('x || y') || :not(.a%%.b)"""
        assertEquals(
            listOf(
                """a[data-label="A && B"] """,
                """ :contains('x || y') """,
                """ :not(.a%%.b)""",
            ),
            RuleExpressionTokenizer.splitTopLevel(expression, "||"),
        )
    }

    @Test
    fun preservesOperatorsInsideJsonPathFilterAndEscapedText() {
        val expression = """$.store[?(@.name == 'a || b')] && $.other"""
        assertEquals(
            listOf("""$.store[?(@.name == 'a || b')] """, " $.other"),
            RuleExpressionTokenizer.splitTopLevel(expression, "&&"),
        )

    }

    @Test
    fun preservesQuotedHtmlAttributesAndStagesInsideRegexBranches() {
        val expression = """@regex:class="next||previous" href="([^"]+)""""
        assertEquals(
            listOf(expression, "div.next"),
            RuleExpressionTokenizer.splitTopLevel("$expression||div.next", "||"),
        )
        assertEquals(
            listOf(expression),
            RuleExpressionTokenizer.splitTopLevel(expression, "||"),
        )

        val staged = """@regex:<b>(.*?)</b>&&href="([^"]+)""""
        assertEquals(null, RuleExpressionTokenizer.splitByFirstTopLevelOperator(staged).operator)
    }

    @Test
    fun protectsSeparatorsInsideRegexCharacterClassesAndAttributeValues() {
        val expression = """@regex:<a data-label="left&&right" href="([^"]+)">"""
        assertEquals(
            listOf(expression, "div.result"),
            RuleExpressionTokenizer.splitTopLevel("$expression||div.result", "||"),
        )
        val characterClass = """@regex:[a&&b]+"""
        assertEquals(
            listOf(characterClass, "p@text"),
            RuleExpressionTokenizer.splitTopLevel("$characterClass||p@text", "||"),
            "Separators inside a regex character class must remain literal",
        )
    }

    @Test
    fun rejectsUnclosedRegexGroupsAndCharacterClasses() {
        assertFailsWith<IllegalArgumentException> {
            RuleExpressionTokenizer.splitTopLevel("@regex:(unfinished", "||")
        }
        assertFailsWith<IllegalArgumentException> {
            RuleExpressionTokenizer.splitTopLevel("@regex:[unfinished", "||")
        }
    }

    @Test
    fun balancesOnlyTheActiveSelectorPairLikePinnedRuleAnalyzer() {
        assertEquals(
            listOf("a[foo(bar]", "b"),
            RuleExpressionTokenizer.splitTopLevel("a[foo(bar] && b", "&&"),
        )
        assertEquals(
            listOf("a(foo[bar)", "b"),
            RuleExpressionTokenizer.splitTopLevel("a(foo[bar) && b", "&&"),
        )
        assertFailsWith<IllegalArgumentException> {
            RuleExpressionTokenizer.splitTopLevel("a(foo[bar) && b", "&&", codeMode = true)
        }
    }

    @Test
    fun codeModeRejectsUnclosedSelectorGroupsLikePinnedRuleAnalyzer() {
        assertFailsWith<IllegalArgumentException> {
            RuleExpressionTokenizer.splitTopLevel("$.items[?(@.name == 'Alpha') && $.other", "&&", codeMode = true)
        }
        assertFailsWith<IllegalArgumentException> {
            RuleExpressionTokenizer.splitTopLevel("$.items[0 && $.other", "&&", codeMode = true)
        }
        assertEquals(
            listOf("$.items[0].name ", " $.other"),
            RuleExpressionTokenizer.splitTopLevel("$.items[0].name && $.other", "&&", codeMode = true),
        )
    }

    @Test
    fun onlyBalancesSelectorGroupsWhenASeparatorFollowsThem() {
        assertEquals(
            listOf("""a[data-label="unfinished"""),
            RuleExpressionTokenizer.splitTopLevel("""a[data-label="unfinished""", "&&"),
        )
        assertEquals(
            listOf("a ", " b[unfinished"),
            RuleExpressionTokenizer.splitTopLevel("a && b[unfinished", "&&"),
        )
        assertFailsWith<IllegalArgumentException> {
            RuleExpressionTokenizer.splitTopLevel("a[unfinished && b", "&&")
        }
    }

    @Test
    fun rejectsMalformedGroupsAndUnknownDelimiter() {
        assertFailsWith<IllegalArgumentException> {
            RuleExpressionTokenizer.splitTopLevel("a[foo && b", "&&")
        }
        assertFailsWith<IllegalArgumentException> {
            RuleExpressionTokenizer.splitTopLevel("a && b", "??")
        }
    }

    @Test
    fun ruleModeMatchesUpstreamWhereEscapesInsideQuotesDoNotEscapeQuotes() {
        val expression = """a[data-value="one\\\"&&two"]&&b"""
        assertFailsWith<IllegalArgumentException> {
            RuleExpressionTokenizer.splitTopLevel(expression, "&&")
        }
    }

    @Test
    fun codeModeHonorsEscapedQuotesInsideJsonPathFilters() {
        val expression = """$.items[?(@.name == 'a\' && b')] && $.other"""
        assertEquals(
            listOf("""$.items[?(@.name == 'a\' && b')] """, " $.other"),
            RuleExpressionTokenizer.splitTopLevel(expression, "&&", codeMode = true),
        )
    }

    @Test
    fun strayClosingDelimitersRemainLiteralLikeUpstream() {
        assertEquals(
            listOf("a] ", " b)"),
            RuleExpressionTokenizer.splitTopLevel("a] && b)", "&&"),
        )
    }

    @Test
    fun topLevelBackslashDoesNotEscapeRuleAnalyzerSeparators() {
        assertEquals(
            listOf("left\\", "right"),
            RuleExpressionTokenizer.splitTopLevel("left\\&&right", "&&"),
        )
    }

    @Test
    fun codeModeInterpolationBracesDoNotHideRuleAnalyzerSeparators() {
        assertEquals(
            listOf("{$.left ", " $.right}"),
            RuleExpressionTokenizer.splitTopLevel("{$.left && $.right}", "&&", codeMode = true),
        )
    }

    @Test
    fun choosesEarliestOperatorBeforeValidatingLaterFallbackBranches() {
        val expression = "$.books[0].name || $.books[0 && $.meta.count"
        assertEquals(
            RuleExpressionParts(
                "||",
                listOf("$.books[0].name ", " $.books[0 && $.meta.count"),
            ),
            RuleExpressionTokenizer.splitByFirstTopLevelOperator(expression, codeMode = true),
        )
    }

    @Test
    fun acceptsExpressionsLongerThanTheFormerLocalLimitLikeUpstreamRuleAnalyzer() {
        val longBranch = "a".repeat(16 * 1024 + 1)
        assertEquals(
            listOf("$longBranch ", " b"),
            RuleExpressionTokenizer.splitTopLevel("$longBranch && b", "&&"),
        )
        assertEquals(
            "&&",
            RuleExpressionTokenizer.splitByFirstTopLevelOperator("$longBranch && b").operator,
        )
    }
    @Test
    fun topLevelQuotesDoNotProtectOperatorsLikePinnedRuleAnalyzer() {
        listOf("&&", "||", "%%").forEach { operator ->
            assertEquals(
                listOf("'left ", " right'"),
                RuleExpressionTokenizer.splitTopLevel("'left $operator right'", operator),
                "operator=$operator",
            )
        }
    }

}
