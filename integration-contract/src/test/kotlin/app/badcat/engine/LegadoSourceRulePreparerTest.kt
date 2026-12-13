package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertSame

class LegadoSourceRulePreparerTest {

    private open class Context : LegadoSourceRuleContext {
        val variables = linkedMapOf<String, String>()
        val evaluationOrder = mutableListOf<String>()
        override fun getVariable(name: String): String = variables[name].orEmpty()
        override fun putVariable(name: String, value: String) { variables[name] = value }
        override fun evaluateNestedRule(rule: String, content: Any?): EngineResult<String> {
            evaluationOrder += "rule:$rule"
            return EngineResult.Success(if (rule == "nextPage") "3" else "nested:$rule")
        }
        override fun evaluateJavaScript(script: String, content: Any?): EngineResult<String> {
            evaluationOrder += "js:$script"
            return EngineResult.Success("js:$script")
        }
    }

    @Test
    fun evaluatesPutRulesInOrderBeforeResolvingGetVariables() {
        val context = Context()
        val parsed = LegadoSourceRuleParser.parseSingle(
            """@put:{"page":"2"}@put:{"page":"nextPage","token":"abc"}@get:{page}/book"""
        )
        val prepared = assertIs<EngineResult.Success<PreparedLegadoSourceRule>>(
            LegadoSourceRulePreparer.prepare(parsed, "<html/>", context),
        ).value
        assertEquals("3/book", prepared.expression)
        assertEquals("3", context.variables["page"])
        assertEquals("nested:abc", context.variables["token"])
    }

    @Test
    fun expandsCaptureGroupsAndDistinguishesNestedRulesFromInlineJavaScript() {
        val context = Context()
        val parsed = LegadoSourceRuleParser.parseSingle(
            """@get:{token}-$1-{{page + 1}}-{{@XPath: //a}}"""
        )
        context.variables["token"] = "saved"
        val prepared = assertIs<EngineResult.Success<PreparedLegadoSourceRule>>(
            LegadoSourceRulePreparer.prepare(parsed, listOf("whole", "capture-one"), context),
        ).value
        assertEquals("saved-capture-one-js:page + 1-nested:@XPath: //a", prepared.expression)
    }

    @Test
    fun captureGroupListElementsFollowUpstreamStringElementContract() {
        val context = Context()
        val parsed = LegadoSourceRuleParser.parseSingle("item-\$1")

        val nullCapture = assertIs<EngineResult.Success<PreparedLegadoSourceRule>>(
            LegadoSourceRulePreparer.prepare(parsed, listOf("whole", null), context),
        ).value
        assertEquals("item-", nullCapture.expression)

        assertFailsWith<ClassCastException> {
            LegadoSourceRulePreparer.prepare(parsed, listOf("whole", 7), context)
        }
    }

    @Test
    fun separatesReplacementSuffixOnlyAfterDynamicPartsAreExpanded() {
        val context = Context()
        val parsed = LegadoSourceRuleParser.parseSingle("""title-{{suffix}}##old##new###""")
        val prepared = assertIs<EngineResult.Success<PreparedLegadoSourceRule>>(
            LegadoSourceRulePreparer.prepare(parsed, null, context),
        ).value
        assertEquals("title-js:suffix", prepared.expression)
        assertEquals("old", prepared.replacement.replaceRegex)
        assertEquals("new", prepared.replacement.replacement)
        assertEquals(true, prepared.replacement.replaceFirst)
    }

    @Test
    fun getVariableCallbackOwnsLookupAndPreservesExplicitEmptyValues() {
        val lookedUp = mutableListOf<String>()
        val context = object : Context() {
            override fun getVariable(name: String): String {
                lookedUp += name
                return when (name) {
                    "bookName" -> "Novel"
                    "empty" -> ""
                    else -> ""
                }
            }
        }
        val prepared = LegadoSourceRulePreparer.prepare(
            LegadoSourceRuleParser.parseSingle("@get:{bookName}/@get:{empty}/@get:{missing}"),
            "<html/>",
            context,
        )
        assertEquals(
            "Novel//",
            assertIs<EngineResult.Success<PreparedLegadoSourceRule>>(prepared).value.expression,
        )
        assertEquals(listOf("missing", "empty", "bookName"), lookedUp)
    }

    @Test
    fun propagatesNestedRuleFailuresWithoutReturningAPreparedSelector() {
        val context = object : Context() {
            override fun evaluateNestedRule(rule: String, content: Any?): EngineResult<String> =
                EngineResult.Failure(EngineErrorCode.PARSE, "nested failed")
        }
        val parsed = LegadoSourceRuleParser.parseSingle("{{@XPath: //missing}}")
        val result = LegadoSourceRulePreparer.prepare(parsed, null, context)
        assertEquals(EngineErrorCode.PARSE, assertIs<EngineResult.Failure>(result).code)
    }
    @Test
    fun appliesUpstreamSourceRuleFirstReplacementSemantics() {
        assertEquals(
            "chapter-12",
            assertIs<EngineResult.Success<String>>(
                LegadoRegexElementEvaluator.replaceSourceRule("chapter-12-tail", "(\\d+)", "chapter-\$1", true),
            ).value,
        )
        assertEquals(
            "",
            assertIs<EngineResult.Success<String>>(
                LegadoRegexElementEvaluator.replaceSourceRule("no match", "(\\\\d+)", "x", true),
            ).value,
        )
        assertEquals(
            "x x",
            assertIs<EngineResult.Success<String>>(
                LegadoRegexElementEvaluator.replaceSourceRule("1 2", "\\d+", "x", false),
            ).value,
        )
    }

    @Test
    fun captureReferencesFollowUpstreamListAndNonListFallbackRules() {
        val context = Context()
        val parsed = LegadoSourceRuleParser.parseSingle("item-\$0-\$1")
        val listResult = assertIs<EngineResult.Success<PreparedLegadoSourceRule>>(
            LegadoSourceRulePreparer.prepare(parsed, listOf("whole"), context),
        ).value
        assertEquals("item-\$0-", listResult.expression)

        val scalarResult = assertIs<EngineResult.Success<PreparedLegadoSourceRule>>(
            LegadoSourceRulePreparer.prepare(parsed, "scalar", context),
        ).value
        assertEquals("item-\$0-\$1", scalarResult.expression)

        // A leading-zero capture resolves as index 1 for List content,
        // but upstream retains its exact spelling when content is not a List.
        val padded = LegadoSourceRuleParser.parseSingle("item-\$01")
        val paddedList = assertIs<EngineResult.Success<PreparedLegadoSourceRule>>(
            LegadoSourceRulePreparer.prepare(padded, listOf("whole", "capture-one"), context),
        ).value
        assertEquals("item-capture-one", paddedList.expression)

        val paddedScalar = assertIs<EngineResult.Success<PreparedLegadoSourceRule>>(
            LegadoSourceRulePreparer.prepare(padded, "scalar", context),
        ).value
        assertEquals("item-\$01", paddedScalar.expression)
    }

    @Test
    fun fallsBackToLiteralReplacementWhenFirstReplacementPatternIsInvalid() {
        assertEquals(
            "replacement",
            assertIs<EngineResult.Success<String>>(
                LegadoRegexElementEvaluator.replaceSourceRule("source", "[", "replacement", true),
            ).value,
        )
    }


    @Test
    fun appliesPreparedSourceRuleReplacementAfterDynamicExpansion() {
        val context = Context()
        val regular = LegadoSourceRuleParser.parseSingle("title##old##new")
        val regularPrepared = assertIs<EngineResult.Success<PreparedLegadoSourceRule>>(
            LegadoSourceRulePreparer.prepare(regular, null, context),
        ).value
        assertEquals(
            listOf("a new value"),
            assertIs<EngineResult.Success<List<String>>>(
                regularPrepared.applyReplacement(listOf("a old value")),
            ).value,
        )

        val first = LegadoSourceRuleParser.parseSingle("title##old##new###")
        val firstPrepared = assertIs<EngineResult.Success<PreparedLegadoSourceRule>>(
            LegadoSourceRulePreparer.prepare(first, null, context),
        ).value
        assertEquals(
            listOf("new"),
            assertIs<EngineResult.Success<List<String>>>(
                firstPrepared.applyReplacement(listOf("a old value")),
            ).value,
        )
    }


    @Test
    fun onlyPinnedRulePrefixesDispatchEmbeddedExpressionsAsNestedRules() {
        val context = Context()
        val singleSlash = LegadoSourceRulePreparer.prepare(
            LegadoSourceRuleParser.parseSingle("{{/html/body/h1/text()}}"),
            "<h1>Title</h1>",
            context,
        )
        assertEquals(
            "js:/html/body/h1/text()",
            assertIs<EngineResult.Success<PreparedLegadoSourceRule>>(singleSlash).value.expression,
        )

        val doubleSlash = LegadoSourceRulePreparer.prepare(
            LegadoSourceRuleParser.parseSingle("{{//html/body/h1/text()}}"),
            "<h1>Title</h1>",
            context,
        )
        assertEquals(
            "nested://html/body/h1/text()",
            assertIs<EngineResult.Success<PreparedLegadoSourceRule>>(doubleSlash).value.expression,
        )
    }

    @Test
    fun evaluatesDynamicPartsInReverseSideEffectOrderButPreservesTheirTextOrder() {
        val context = Context()
        val prepared = LegadoSourceRulePreparer.prepare(
            LegadoSourceRuleParser.parseSingle("{{first}}-{{second}}-@get:{saved}"),
            "<h1>Title</h1>",
            context.apply { variables["saved"] = "value" },
        )
        assertEquals(
            "js:first-js:second-value",
            assertIs<EngineResult.Success<PreparedLegadoSourceRule>>(prepared).value.expression,
        )
        assertEquals(
            listOf("js:second", "js:first"),
            context.evaluationOrder,
        )
    }


    private class HostValue(private val text: String) {
        override fun toString(): String = text
    }

    @Test
    fun interpolationPreservesUpstreamNullUndefinedNotFoundAndArrayStringificationTiming() {
        val array = arrayOf("one", "two")
        val context = object : Context() {
            override fun evaluateJavaScriptInterpolation(
                script: String,
                content: Any?,
            ): EngineResult<Any?> {
                evaluationOrder += "js:$script"
                return EngineResult.Success(
                    when (script) {
                        "nullValue" -> null
                        "undefinedValue" -> HostValue("undefined")
                        "notFoundValue" -> HostValue("NOT_FOUND")
                        "arrayValue" -> array
                        else -> "value"
                    },
                )
            }
        }

        val result = LegadoSourceRulePreparer.prepare(
            LegadoSourceRuleParser.parseSingle(
                "{{nullValue}}|{{undefinedValue}}|{{notFoundValue}}|{{arrayValue}}",
            ),
            "<html/>",
            context,
        )

        assertEquals(
            "|undefined|NOT_FOUND|${array.toString()}",
            assertIs<EngineResult.Success<PreparedLegadoSourceRule>>(result).value.expression,
        )
        assertEquals(
            listOf("js:arrayValue", "js:notFoundValue", "js:undefinedValue", "js:nullValue"),
            context.evaluationOrder,
        )
    }

    @Test
    fun preparerConvertsThrownNestedJsGetAndPutCallbacksToTypedFailures() {
        val jsFailure = object : Context() {
            override fun evaluateJavaScriptInterpolation(
                script: String,
                content: Any?,
            ): EngineResult<Any?> = throw IllegalStateException("interpolation exploded")
        }
        val jsResult = LegadoSourceRulePreparer.prepare(
            LegadoSourceRuleParser.parseSingle("{{value}}"),
            "<html/>",
            jsFailure,
        )
        assertEquals("interpolation exploded", assertIs<EngineResult.Failure>(jsResult).cause?.message)

        val nestedFailure = object : Context() {
            override fun evaluateNestedRule(rule: String, content: Any?): EngineResult<String> =
                throw IllegalArgumentException("nested exploded")
        }
        val nestedResult = LegadoSourceRulePreparer.prepare(
            LegadoSourceRuleParser.parseSingle("{{@XPath://a}}"),
            "<html/>",
            nestedFailure,
        )
        assertEquals("nested exploded", assertIs<EngineResult.Failure>(nestedResult).cause?.message)

        val getFailure = object : Context() {
            override fun getVariable(name: String): String = throw IllegalStateException("get exploded")
        }
        val getResult = LegadoSourceRulePreparer.prepare(
            LegadoSourceRuleParser.parseSingle("@get:{token}"),
            "<html/>",
            getFailure,
        )
        assertEquals("get exploded", assertIs<EngineResult.Failure>(getResult).cause?.message)

        val putFailure = object : Context() {
            override fun putVariable(name: String, value: String) {
                throw IllegalStateException("put exploded")
            }
        }
        val putResult = LegadoSourceRulePreparer.prepare(
            LegadoSourceRuleParser.parseSingle("""@put:{"token":"value"}title"""),
            "<html/>",
            putFailure,
        )
        assertEquals("put exploded", assertIs<EngineResult.Failure>(putResult).cause?.message)
    }

    @Test
    fun preparerPreservesCancellationFromEveryHostCallbackBoundary() {
        val jsCancelled = object : Context() {
            override fun evaluateJavaScriptInterpolation(
                script: String,
                content: Any?,
            ): EngineResult<Any?> = throw java.util.concurrent.CancellationException("cancelled")
        }
        val nestedCancelled = object : Context() {
            override fun evaluateNestedRule(rule: String, content: Any?): EngineResult<String> =
                throw java.util.concurrent.CancellationException("cancelled")
        }
        val getCancelled = object : Context() {
            override fun getVariable(name: String): String =
                throw java.util.concurrent.CancellationException("cancelled")
        }
        val putCancelled = object : Context() {
            override fun putVariable(name: String, value: String) {
                throw java.util.concurrent.CancellationException("cancelled")
            }
        }

        val cases = listOf(
            LegadoSourceRuleParser.parseSingle("{{value}}") to jsCancelled,
            LegadoSourceRuleParser.parseSingle("{{@XPath://a}}") to nestedCancelled,
            LegadoSourceRuleParser.parseSingle("@get:{token}") to getCancelled,
            LegadoSourceRuleParser.parseSingle("""@put:{"token":"value"}title""") to putCancelled,
        )
        for ((parsed, context) in cases) {
            assertFailsWith<java.util.concurrent.CancellationException> {
                LegadoSourceRulePreparer.prepare(parsed, "<html/>", context)
            }
        }
    }

    @Test
    fun formatsRawScalarJavaScriptInterpolationValuesLikePinnedUpstream() {
        val context = object : Context() {
            override fun evaluateJavaScriptInterpolation(
                script: String,
                content: Any?,
            ): EngineResult<Any?> = EngineResult.Success(
                when (script) {
                    "integer" -> 12.0
                    "fraction" -> 12.5
                    "null" -> null
                    "text" -> "chapter"
                    else -> linkedMapOf("key" to "value")
                },
            )
        }
        val prepared = LegadoSourceRulePreparer.prepare(
            LegadoSourceRuleParser.parseSingle(
                "{{integer}}/{{fraction}}/{{null}}/{{text}}/{{object}}",
            ),
            "<main/>",
            context,
        )
        assertEquals(
            "12/12.5//chapter/{key=value}",
            assertIs<EngineResult.Success<PreparedLegadoSourceRule>>(prepared).value.expression,
        )
    }

    @Test
    fun cachedSourceRuleRetainsReplacementFieldsWhenDynamicResultDropsSuffix() {
        var call = 0
        val context = object : Context() {
            override fun evaluateJavaScriptInterpolation(
                script: String,
                content: Any?,
            ): EngineResult<Any?> {
                call += 1
                return EngineResult.Success(
                    if (call == 1) "value##old##new###" else "value",
                )
            }
        }
        val parsed = LegadoSourceRuleParser.Session()
            .splitSourceRuleCacheString("{{dynamic}}")
            .single()

        val first = assertIs<EngineResult.Success<PreparedLegadoSourceRule>>(
            LegadoSourceRulePreparer.prepare(parsed, "<main/>", context),
        ).value
        assertEquals("old", first.replacement.replaceRegex)
        assertEquals("new", first.replacement.replacement)
        assertEquals(true, first.replacement.replaceFirst)

        val second = assertIs<EngineResult.Success<PreparedLegadoSourceRule>>(
            LegadoSourceRulePreparer.prepare(parsed, "<main/>", context),
        ).value
        assertEquals("value", second.expression)
        assertEquals("old", second.replacement.replaceRegex)
        assertEquals("new", second.replacement.replacement)
        assertEquals(true, second.replacement.replaceFirst)
        assertEquals(
            listOf("new"),
            assertIs<EngineResult.Success<List<String>>>(
                second.applyReplacement(listOf("prefix old suffix")),
            ).value,
        )
    }

    @Test
    fun cachedSourceRuleCanAcquireReplacementFieldsOnLaterMakeUpRuleCall() {
        var call = 0
        val context = object : Context() {
            override fun evaluateJavaScriptInterpolation(
                script: String,
                content: Any?,
            ): EngineResult<Any?> {
                call += 1
                return EngineResult.Success(
                    if (call == 1) "value" else "value##fresh##next",
                )
            }
        }
        val parsed = LegadoSourceRuleParser.Session()
            .splitSourceRuleCacheString("{{dynamic}}")
            .single()

        val first = assertIs<EngineResult.Success<PreparedLegadoSourceRule>>(
            LegadoSourceRulePreparer.prepare(parsed, "<main/>", context),
        ).value
        assertEquals("", first.replacement.replaceRegex)

        val second = assertIs<EngineResult.Success<PreparedLegadoSourceRule>>(
            LegadoSourceRulePreparer.prepare(parsed, "<main/>", context),
        ).value
        assertEquals("fresh", second.replacement.replaceRegex)
        assertEquals("next", second.replacement.replacement)
        assertEquals(false, second.replacement.replaceFirst)
    }


    @Test
    fun nestedRuleReferencesReuseTheSessionSingleSourceRuleAcrossMakeUpRuleCalls() {
        val session = LegadoSourceRuleParser.Session()
        val nestedInstances = mutableListOf<ParsedLegadoSourceRule>()
        val context = object : Context() {
            override val sourceRuleParserSession = session

            override fun evaluateNestedRule(rule: String, content: Any?): EngineResult<String> {
                val nested = sourceRuleParserSession.getOrCreateSingleSourceRule(rule).first()
                nestedInstances += nested
                return when (val prepared = LegadoSourceRulePreparer.prepare(nested, content, this)) {
                    is EngineResult.Failure -> prepared
                    is EngineResult.Success -> EngineResult.Success(prepared.value.expression)
                }
            }
        }
        val outer = session.splitSourceRuleCacheString("{{@XPath: //a}}").single()

        repeat(2) {
            assertIs<EngineResult.Success<PreparedLegadoSourceRule>>(
                LegadoSourceRulePreparer.prepare(outer, "<a/>", context),
            )
        }

        assertEquals(2, nestedInstances.size)
        assertSame(nestedInstances[0], nestedInstances[1])
        assertSame(nestedInstances[0].executionState, nestedInstances[1].executionState)
    }


    @Test
    fun nestedRuleCallbackReusesAnExistingMultiStageStringCacheValue() {
        val session = LegadoSourceRuleParser.Session()
        val nestedRule = "@XPath: //a<js>run()</js>"
        val cachedStages = session.splitSourceRuleCacheString(nestedRule)
        assertEquals(2, cachedStages.size)

        val seenLists = mutableListOf<List<ParsedLegadoSourceRule>>()
        val context = object : Context() {
            override val sourceRuleParserSession = session

            override fun evaluateNestedRule(rule: String, content: Any?): EngineResult<String> {
                val nestedStages = sourceRuleParserSession.getOrCreateSingleSourceRule(rule)
                seenLists += nestedStages
                return EngineResult.Success(nestedStages.joinToString("|") { it.mode.name })
            }
        }
        val outer = session.splitSourceRuleCacheString("{{$nestedRule}}").single()

        repeat(2) {
            assertIs<EngineResult.Success<PreparedLegadoSourceRule>>(
                LegadoSourceRulePreparer.prepare(outer, "<a/>", context),
            )
        }

        assertEquals(2, seenLists.size)
        assertSame(cachedStages, seenLists[0])
        assertSame(seenLists[0], seenLists[1])
        assertEquals(
            listOf(LegadoRuleMode.XPATH, LegadoRuleMode.JS),
            seenLists[0].map { it.mode },
        )
    }

    @Test
    fun nestedMakeUpRulePrepopulatesSingleRuleCacheBeforeHostCallback() {
        val session = LegadoSourceRuleParser.Session()
        var observed: List<ParsedLegadoSourceRule>? = null
        val context = object : Context() {
            override val sourceRuleParserSession = session

            override fun evaluateNestedRule(rule: String, content: Any?): EngineResult<String> {
                observed = sourceRuleParserSession.splitSourceRuleCacheString(rule)
                return EngineResult.Success("nested")
            }
        }
        val nestedRule = """$.items<js>run()</js>"""
        val parsed = LegadoSourceRuleParser.parseSingle("{{${nestedRule}}}", contentIsJson = true)

        val prepared = LegadoSourceRulePreparer.prepare(
            parsed = parsed,
            content = "<root/>",
            context = context,
            contentIsJson = true,
        )
        assertEquals("nested", assertIs<EngineResult.Success<PreparedLegadoSourceRule>>(prepared).value.expression)
        assertEquals(1, observed?.size)
        assertEquals(LegadoRuleMode.JSON, observed?.single()?.mode)
    }

    @Test
    fun putRulePrepopulatesOrdinaryStringCacheBeforeHostCallback() {
        val session = LegadoSourceRuleParser.Session()
        var observed: List<ParsedLegadoSourceRule>? = null
        val context = object : Context() {
            override val sourceRuleParserSession = session

            override fun evaluateNestedRule(rule: String, content: Any?): EngineResult<String> {
                observed = sourceRuleParserSession.splitSourceRuleCacheString(rule)
                return EngineResult.Success("put-value")
            }
        }
        val nestedRule = """$.items<js>run()</js>"""
        val parsed = LegadoSourceRuleParser.parseSingle(
            """@put:{"value":"$nestedRule"}div""",
            contentIsJson = true,
        )

        val prepared = LegadoSourceRulePreparer.prepare(
            parsed = parsed,
            content = "<root/>",
            context = context,
            contentIsJson = true,
        )
        assertEquals("div", assertIs<EngineResult.Success<PreparedLegadoSourceRule>>(prepared).value.expression)
        assertEquals(2, observed?.size)
        assertEquals(
            listOf(LegadoRuleMode.JSON, LegadoRuleMode.JS),
            observed?.map { it.mode },
        )
    }

    @Test
    fun putAndNestedMakeUpRuleBothUseOriginalSourceContentLikeUpstream() {
        val originalContent = "original document body"
        val currentContent = "current stage result"
        val seen = mutableListOf<Any?>()
        val context = object : Context() {
            override val sourceRuleParserSession = LegadoSourceRuleParser.Session()

            override fun evaluateNestedRule(rule: String, content: Any?): EngineResult<String> {
                seen += content
                return EngineResult.Success("resolved:$rule")
            }
        }
        val parsed = LegadoSourceRuleParser.parseSingle(
            """@put:{"saved":"@XPath: //title"}{{@XPath: //chapter}}""",
        )

        val prepared = LegadoSourceRulePreparer.prepare(
            parsed = parsed,
            content = currentContent,
            context = context,
            putContent = originalContent,
        )
        assertIs<EngineResult.Success<PreparedLegadoSourceRule>>(prepared)
        assertEquals<List<Any?>>(listOf(originalContent, originalContent), seen)
    }

    @Test
    fun nestedRuleReturnsItsFinalValueBeforeOuterReplacementIsApplied() {
        val context = object : Context() {
            override fun evaluateNestedRule(rule: String, content: Any?): EngineResult<String> =
                EngineResult.Success("inner new")
        }
        val parsed = LegadoSourceRuleParser.parseSingle(
            "{{@XPath: //inner}}##new##outer",
        )

        val prepared = assertIs<EngineResult.Success<PreparedLegadoSourceRule>>(
            LegadoSourceRulePreparer.prepare(parsed, "document", context),
        ).value
        assertEquals("inner new", prepared.expression)
        assertEquals(
            listOf("inner outer"),
            assertIs<EngineResult.Success<List<String>>>(
                prepared.applyReplacement(listOf(prepared.expression)),
            ).value,
        )
    }


    @Test
    fun nestedAndPutRulesUseOriginalContentWhileInlineJsUsesCurrentStageContent() {
        val nestedContents = mutableListOf<Any?>()
        val inlineContents = mutableListOf<Any?>()
        val context = object : Context() {
            override fun evaluateNestedRule(rule: String, content: Any?): EngineResult<String> {
                nestedContents += content
                return EngineResult.Success(
                    if (rule == "@XPath: //put") "put-value" else "nested-value",
                )
            }

            override fun evaluateJavaScriptInterpolation(
                script: String,
                content: Any?,
            ): EngineResult<Any?> {
                inlineContents += content
                return EngineResult.Success("js:$script")
            }
        }
        val parsed = LegadoSourceRuleParser.parseSingle(
            """@put:{"stored":"@XPath: //put"}{{@XPath: //nested}}-{{title}}""",
        )

        val prepared = assertIs<EngineResult.Success<PreparedLegadoSourceRule>>(
            LegadoSourceRulePreparer.prepare(
                parsed = parsed,
                content = "current-stage-result",
                context = context,
                putContent = "original-AnalyzeRule-content",
            ),
        ).value

        assertEquals<List<Any?>>(
            listOf("original-AnalyzeRule-content", "original-AnalyzeRule-content"),
            nestedContents,
        )
        assertEquals<List<Any?>>(listOf("current-stage-result"), inlineContents)
        assertEquals("put-value", context.variables["stored"])
        assertEquals("nested-value-js:title", prepared.expression)
    }

    @Test
    fun nestedResultIsInsertedBeforeTheOuterReplacementRuns() {
        val context = object : Context() {
            override fun evaluateNestedRule(rule: String, content: Any?): EngineResult<String> =
                EngineResult.Success("nested-final-after-its-own-replacement")
        }
        val parsed = LegadoSourceRuleParser.parseSingle(
            """{{@XPath: //nested}}##nested-final-after-its-own-replacement##outer-final""",
        )

        val prepared = assertIs<EngineResult.Success<PreparedLegadoSourceRule>>(
            LegadoSourceRulePreparer.prepare(parsed, "<root/>", context),
        ).value

        assertEquals("nested-final-after-its-own-replacement", prepared.expression)
        assertEquals(
            listOf("outer-final"),
            assertIs<EngineResult.Success<List<String>>>(
                prepared.applyReplacement(listOf("nested-final-after-its-own-replacement")),
            ).value,
        )
    }

}
