package app.badcat.engine

import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class LegadoAnalyzeRulePipelineTest {
    @Test
    fun passesTypedJsonObjectBetweenSelectorAndRhinoStages() = runBlocking {
        val jsonObject = linkedMapOf("title" to "Novel", "count" to 3)
        val seen = mutableListOf<Any?>()
        val pipeline = LegadoAnalyzeRulePipeline(host = LegadoAnalyzeRuleStageHost { mode, expression, input ->
            seen += input
            when (mode) {
                LegadoSourceRuleMode.JAVASCRIPT -> {
                    assertEquals("return result.title;", expression)
                    assertEquals(jsonObject, input)
                    EngineResult.Success("Novel")
                }
                else -> EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Unexpected mode")
            }
        })

        val result = pipeline.evaluate("<js>return result.title;</js>", jsonObject)

        val success = assertIs<EngineResult.Success<LegadoAnalyzeRulePipelineResult>>(result)
        assertEquals("Novel", success.value.value as String)
        assertEquals(1, success.value.completedStages)
        assertEquals<List<Any?>>(listOf(jsonObject), seen)
    }

    @Test
    fun expandsRegexCapturesBeforeTheFollowingJavaScriptStage() = runBlocking {
        val calls = mutableListOf<Pair<String, Any?>>()
        val pipeline = LegadoAnalyzeRulePipeline(host = LegadoAnalyzeRuleStageHost { mode, expression, input ->
            calls += expression to input
            when (mode) {
                LegadoSourceRuleMode.REGEX -> EngineResult.Success(
                    LegadoRuleElementValue.RegexCapture("Chapter 12", listOf("Chapter 12", "12")),
                )
                LegadoSourceRuleMode.JAVASCRIPT -> EngineResult.Success(expression)
                else -> EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "Unexpected mode")
            }
        })

        val result = pipeline.evaluate(
            ":(Chapter (\\d+))<js>return '$1';</js>",
            "source",
            allInOne = true,
        )

        val success = assertIs<EngineResult.Success<LegadoAnalyzeRulePipelineResult>>(result)
        assertEquals(2, success.value.completedStages)
        assertEquals("return '12';", calls[1].first)
        assertIs<LegadoRuleElementValue.RegexCapture>(calls[1].second)
        Unit
    }

    @Test
    fun captureInterpolationReadsGroupsFromTypedRegexMatchCollections() {
        val matches = listOf(
            LegadoRuleElementValue.RegexCapture("Chapter 12", listOf("Chapter 12", "12")),
            LegadoRuleElementValue.RegexCapture("Chapter 13", listOf("Chapter 13", "13")),
        )

        assertEquals("return '12';", LegadoSourceRuleCaptureInterpolator.interpolate("return '$1';", matches))
        assertEquals("return '13';", LegadoSourceRuleCaptureInterpolator.interpolate(
            "return '$1';",
            matches.last(),
        ))
    }

    @Test
    fun captureInterpolationKeepsLiteralReferenceForNonListPreviousValues() {
        assertEquals(
            "return '$1';",
            LegadoSourceRuleCaptureInterpolator.interpolate("return '$1';", "plain text"),
        )
    }

    @Test
    fun appliesReplacementAtTheStageBoundaryAndPreservesFollowingStageInput() = runBlocking {
        val inputs = mutableListOf<Any?>()
        val pipeline = LegadoAnalyzeRulePipeline(host = LegadoAnalyzeRuleStageHost { mode, _, input ->
            inputs += input
            when (mode) {
                LegadoSourceRuleMode.JAVASCRIPT -> EngineResult.Success(input)
                else -> EngineResult.Success("one  two  three")
            }
        })

        val result = pipeline.evaluate(
            "div##\\s+## |<js>return result;</js>",
            "<p/>",
        )

        val success = assertIs<EngineResult.Success<LegadoAnalyzeRulePipelineResult>>(result)
        assertEquals("one |two |three", success.value.value)
        assertEquals("one |two |three", inputs.last())
    }

    @Test
    fun stopsImmediatelyWhenAStageFails() = runBlocking {
        var calls = 0
        val pipeline = LegadoAnalyzeRulePipeline(host = LegadoAnalyzeRuleStageHost { _, _, _ ->
            calls++
            EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "stage failed")
        })

        val result = pipeline.evaluate("div<js>return result;</js>", "<p/>")

        assertIs<EngineResult.Failure>(result)
        assertEquals(1, calls)
        Unit
    }
}
