package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class LegadoJsonPathRuleAdapterTest {

    private val json = """{"title":"Alpha","empty":"","nil":null,"names":["A","B"],"left":["L1","L2"],"right":["R1"]}"""

    @Test
    fun getStringJoinsListAndStringifiesScalarIncludingNull() {
        assertEquals(
            "A\nB",
            assertIs<EngineResult.Success<String?>>(
                LegadoJsonPathRuleAdapter.getString(json, "$.names"),
            ).value,
        )
        assertEquals(
            "null",
            assertIs<EngineResult.Success<String?>>(
                LegadoJsonPathRuleAdapter.getString(json, "$.nil"),
            ).value,
        )
    }

    @Test
    fun getStringListPreservesListItemsAndWrapsScalarIncludingNull() {
        assertEquals(
            listOf("A", "B"),
            assertIs<EngineResult.Success<List<String>>>(
                LegadoJsonPathRuleAdapter.getStringList(json, "$.names"),
            ).value,
        )
        assertEquals(
            listOf("null"),
            assertIs<EngineResult.Success<List<String>>>(
                LegadoJsonPathRuleAdapter.getStringList(json, "$.nil"),
            ).value,
        )
    }

    @Test
    fun innerRuleReplacesOnlyNonEmptyNestedValuesAndKeepsUnresolvedTokens() {
        assertEquals(
            "before Alpha after",
            assertIs<EngineResult.Success<String?>>(
                LegadoJsonPathRuleAdapter.getString(
                    json,
                    "before {$.title} after",
                ),
            ).value,
        )
        assertEquals(
            "x{$.missing}---yAlpha",
            assertIs<EngineResult.Success<String?>>(
                LegadoJsonPathRuleAdapter.getString(
                    json,
                    "x{$.missing}---y{$.title}",
                ),
            ).value,
        )
    }

    @Test
    fun scalarCombinationUsesAndConcatenationAndOrFirstNonEmptyFallback() {
        assertEquals(
            "Alpha\nA\nB",
            assertIs<EngineResult.Success<String?>>(
                LegadoJsonPathRuleAdapter.getString(
                    json,
                    "$.title && $.names",
                ),
            ).value,
        )
        assertEquals(
            "Alpha",
            assertIs<EngineResult.Success<String?>>(
                LegadoJsonPathRuleAdapter.getString(
                    json,
                    "$.missing || $.title || $.names",
                ),
            ).value,
        )
    }

    @Test
    fun listCombinationInterleavesAndOrStopsAfterFirstNonEmptyBranch() {
        assertEquals(
            listOf("L1", "R1", "L2"),
            assertIs<EngineResult.Success<List<String>>>(
                LegadoJsonPathRuleAdapter.getStringList(
                    json,
                    "$.left %% $.right",
                ),
            ).value,
        )
        assertEquals(
            listOf("L1", "L2", "R1"),
            assertIs<EngineResult.Success<List<String>>>(
                LegadoJsonPathRuleAdapter.getStringList(
                    json,
                    "$.left && $.right",
                ),
            ).value,
        )
        assertEquals(
            listOf("A", "B"),
            assertIs<EngineResult.Success<List<String>>>(
                LegadoJsonPathRuleAdapter.getStringList(
                    json,
                    "$.missing[*] || $.names || $.left",
                ),
            ).value,
        )
    }

    @Test
    fun successfulFallbackDoesNotInspectMalformedLaterBranch() {
        val expression = "$.title || $.names[0 && $.nil"
        assertEquals(
            "Alpha",
            assertIs<EngineResult.Success<String?>>(
                LegadoJsonPathRuleAdapter.getString(json, expression),
            ).value,
        )
        assertEquals(
            listOf("Alpha"),
            assertIs<EngineResult.Success<List<String>>>(
                LegadoJsonPathRuleAdapter.getStringList(json, expression),
            ).value,
        )
    }

    @Test
    fun readFailuresUseUpstreamEmptyDefaultsAndEmptyRulesKeepTheirDistinctResults() {
        assertEquals(
            "",
            assertIs<EngineResult.Success<String?>>(
                LegadoJsonPathRuleAdapter.getString(json, "$.missing.value"),
            ).value,
        )
        assertEquals(
            emptyList(),
            assertIs<EngineResult.Success<List<String>>>(
                LegadoJsonPathRuleAdapter.getStringList(json, "$.missing.value"),
            ).value,
        )
        assertEquals(
            null,
            assertIs<EngineResult.Success<String?>>(
                LegadoJsonPathRuleAdapter.getString(json, ""),
            ).value,
        )
        assertEquals(
            emptyList(),
            assertIs<EngineResult.Success<List<String>>>(
                LegadoJsonPathRuleAdapter.getStringList(json, ""),
            ).value,
        )
    }
}
