package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class RuleCombinationEvaluatorTest {

    private val fixture = mapOf(
        "primary" to listOf("A", "B"),
        "secondary" to listOf("C"),
        "empty" to emptyList(),
        "third" to listOf("D", "E", "F"),
    )

    @Test
    fun andConcatenatesEveryNonEmptyResult() {
        assertEquals(
            listOf("A", "B", "C"),
            RuleCombinationEvaluator.evaluate("primary && secondary") { fixture[it.trim()].orEmpty() },
        )
    }

    @Test
    fun orStopsAtFirstNonEmptyResult() {
        assertEquals(
            listOf("C"),
            RuleCombinationEvaluator.evaluate("empty || secondary || primary") { fixture[it.trim()].orEmpty() },
        )
    }

    @Test
    fun percentPercentInterleavesResultsByPosition() {
        assertEquals(
            listOf("A", "C", "D", "B", "E"),
            RuleCombinationEvaluator.evaluate("primary %% secondary %% third") { fixture[it.trim()].orEmpty() },
        )
    }

    @Test
    fun recursivelyEvaluatesMixedTopLevelOperators() {
        assertEquals(
            listOf("A", "B", "C"),
            RuleCombinationEvaluator.evaluateNested("primary && secondary || third") { fixture[it.trim()].orEmpty() },
        )
        assertEquals(
            listOf("A", "B"),
            RuleCombinationEvaluator.evaluateNested("primary || secondary && third") { fixture[it.trim()].orEmpty() },
        )
    }

    @Test
    fun detectsOnlyMixedNestedTopLevelCombinations() {
        assertEquals(false, RuleCombinationEvaluator.hasNestedTopLevelOperator("primary && secondary && third"))
        assertEquals(true, RuleCombinationEvaluator.hasNestedTopLevelOperator("primary && secondary || third"))
        assertEquals(false, RuleCombinationEvaluator.hasNestedTopLevelOperator("""primary[data-x="x || y"] && secondary"""))
    }

    @Test
    fun nestedOperatorsDoNotSelectTheOuterCombination() {
        val expression = """primary[data-x="x || y"] && secondary"""
        val split = RuleExpressionTokenizer.splitByFirstTopLevelOperator(expression)
        assertEquals("&&", split.operator)
        assertEquals(2, split.rules.size)
        assertEquals("""primary[data-x="x || y"] """, split.rules[0])
    }
    @Test
    fun nestedFallbackDoesNotEvaluateLaterBranchesAfterAHit() {
        val visited = mutableListOf<String>()
        val result = RuleCombinationEvaluator.evaluateNested("primary || secondary || third") {
            visited += it
            fixture[it.trim()].orEmpty()
        }

        assertEquals(listOf("A", "B"), result)
        assertEquals(listOf("primary "), visited)
    }

    @Test
    fun nestedPercentPercentInterleavesEachBranchByPosition() {
        assertEquals(
            listOf("A", "C", "D", "B", "E"),
            RuleCombinationEvaluator.evaluateNested("primary %% secondary %% third") {
                fixture[it.trim()].orEmpty()
            },
        )
    }

    @Test
    fun resultAwareInterleaveUsesFirstNonEmptyBranchAsItsRowBound() {
        val result = RuleCombinationEvaluator.evaluateNestedResult("empty %% secondary %% third") {
            when (it) {
                "empty" -> EngineResult.Success(emptyList())
                else -> EngineResult.Success(fixture[it.trim()].orEmpty())
            }
        }
        assertEquals(
            listOf("C", "D"),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }


    @Test
    fun mixedOperatorsFollowTheFirstTopLevelSeparatorFromPinnedRuleAnalyzer() {
        assertEquals(
            listOf("A", "B", "C", "D", "E", "F"),
            RuleCombinationEvaluator.evaluateNested("primary && empty || secondary && third") {
                fixture[it.trim()].orEmpty()
            },
        )
        assertEquals(
            listOf("C", "D", "E", "F"),
            RuleCombinationEvaluator.evaluateNested("empty || secondary && third") {
                fixture[it.trim()].orEmpty()
            },
        )
        assertEquals(
            listOf("A", "C", "B", "D"),
            RuleCombinationEvaluator.evaluateNested("primary %% secondary && third") {
                fixture[it.trim()].orEmpty()
            },
        )
    }

    @Test
    fun resultAwareMixedOperatorsPreserveLeftToRightFallbackAndFailureRules() {
        val visited = mutableListOf<String>()
        val result = RuleCombinationEvaluator.evaluateNestedResult("empty || secondary && third") {
            visited += it
            EngineResult.Success(fixture[it.trim()].orEmpty())
        }
        assertEquals(listOf("C", "D", "E", "F"), assertIs<EngineResult.Success<List<String>>>(result).value)
        assertEquals(listOf("empty ", " secondary ", " third"), visited)
    }


    @Test
    fun failFastOrDoesNotEvaluateLaterFallbackAfterBranchFailure() {
        val visited = mutableListOf<String>()
        val result = RuleCombinationEvaluator.evaluateNestedResult(
            "broken || fallback",
            failOnOrBranchError = true,
        ) { branch ->
            visited += branch
            if (branch.trim() == "broken") {
                EngineResult.Failure(EngineErrorCode.PARSE, "invalid CSS selector")
            } else {
                EngineResult.Success(listOf("fallback"))
            }
        }

        assertIs<EngineResult.Failure>(result)
        assertEquals(listOf("broken "), visited)
    }

    @Test
    fun emptyNestedBranchesMatchRuleAnalyzerEmptyResults() {
        val visited = mutableListOf<String>()
        val result = RuleCombinationEvaluator.evaluateNested("primary &&  || secondary") {
            visited += it
            fixture[it.trim()].orEmpty()
        }
        assertEquals(listOf("A", "B", "C"), result)
        assertEquals(listOf("primary ", "  ", " secondary"), visited)

        val resultAware = RuleCombinationEvaluator.evaluateNestedResult("primary &&  || secondary") {
            visited += it
            EngineResult.Success(fixture[it.trim()].orEmpty())
        }
        assertEquals(
            listOf("A", "B", "C"),
            assertIs<EngineResult.Success<List<String>>>(resultAware).value,
        )
    }


    @Test
    fun codeModeIsPreservedThroughNestedCombinationBranches() {
        val visited = mutableListOf<String>()
        val filter = """$.items[?(@.name == 'a\' && b')]"""
        val result = RuleCombinationEvaluator.evaluateNested(
            "missing || $filter && tail",
            codeMode = true,
        ) { branch ->
            visited += branch
            if (branch.trim() == "missing") emptyList() else listOf(branch.trim())
        }

        assertEquals(listOf(filter, "tail"), result)
        assertEquals(listOf("missing ", " "+filter+" ", " tail"), visited)
    }

    @Test
    fun resultAwareEvaluatorPropagatesLeadingColonRegexModeAcrossNestedBranches() {
        val visited = mutableListOf<String>()
        val expression = ":Book: [A&&B] && tail || fallback"
        val result = RuleCombinationEvaluator.evaluateNestedResult(
            expression,
            allowLeadingColonRegex = true,
        ) { branch ->
            visited += branch
            EngineResult.Success(listOf(branch))
        }

        assertEquals(
            listOf(":Book: [A&&B]", "tail "),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
        assertEquals(listOf(":Book: [A&&B]", "tail "), visited)
    }


    @Test
    fun singlePassEvaluatorKeepsMixedOperatorsInsideTheSelectedBranches() {
        val visited = mutableListOf<String>()
        val result = RuleCombinationEvaluator.evaluateSplitResult(
            "first && second || third",
        ) { branch ->
            visited += branch
            if (branch == "first ") EngineResult.Success(emptyList())
            else EngineResult.Success(listOf(branch))
        }

        assertEquals(listOf("first ", " second || third"), visited)
        assertEquals(
            listOf(" second || third"),
            assertIs<EngineResult.Success<List<String>>>(result).value,
        )
    }

}
