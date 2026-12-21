package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class LegadoEmbeddedUrlTemplateTest {


    @Test
    fun acceptsLargeTemplatesExpressionsAndExpandedOutputLikePinnedRuleAnalyzer() = kotlinx.coroutines.runBlocking {
        val largeLiteral = "a".repeat(256 * 1024 + 1)
        val literalResult = LegadoEmbeddedUrlTemplate.resolve(
            largeLiteral,
            "",
            LegadoEmbeddedScriptEvaluator { _, _, _ -> error("literal template must not evaluate") },
        )
        assertEquals(largeLiteral, assertIs<EngineResult.Success<String>>(literalResult).value)

        val largeExpression = "x".repeat(64 * 1024 + 1)
        val expressionResult = LegadoEmbeddedUrlTemplate.resolve(
            "prefix{{$largeExpression}}suffix",
            "",
            LegadoEmbeddedScriptEvaluator { script, _, _ ->
                assertEquals(largeExpression, script)
                EngineResult.Success("ok")
            },
        )
        assertEquals("prefixoksuffix", assertIs<EngineResult.Success<String>>(expressionResult).value)

        val manyExpressions = buildString {
            repeat(513) { append("{{x}}") }
        }
        val manyResult = LegadoEmbeddedUrlTemplate.resolve(
            manyExpressions,
            "",
            LegadoEmbeddedScriptEvaluator { _, _, _ -> EngineResult.Success("x") },
        )
        assertEquals("x".repeat(513), assertIs<EngineResult.Success<String>>(manyResult).value)

        val largeExpanded = "z".repeat(512 * 1024 + 1) + "{{x}}"
        val expandedResult = LegadoEmbeddedUrlTemplate.resolve(
            largeExpanded,
            "",
            LegadoEmbeddedScriptEvaluator { _, _, _ -> EngineResult.Success("y") },
        )
        assertEquals("z".repeat(512 * 1024 + 1) + "y", assertIs<EngineResult.Success<String>>(expandedResult).value)
    }

    @Test
    fun routesEmbeddedLegacyAtSelectorToLegadoRuleEvaluatorInsteadOfRhino() = kotlinx.coroutines.runBlocking {
        val evaluator = object : LegadoEmbeddedScriptEvaluator {
            override suspend fun evaluate(script: String, key: String?, page: Int?): EngineResult<Any?> =
                error("legacy selector must not be executed as JavaScript: $script")

            override suspend fun evaluateRule(rule: String, key: String?, page: Int?): EngineResult<Any?> {
                val document = SourceDocument(
                    url = "https://reader.example/book",
                    body = """<div class="w"><txt><li>zero</li><li>one</li><li>two</li><li>three</li><li>Fifth chapter</li></txt></div>""",
                    page = page ?: 1,
                    key = key.orEmpty(),
                )
                return when (val result = LegadoRuleExpressionDispatcher.evaluate(document, rule)) {
                    is EngineResult.Failure -> result
                    is EngineResult.Success -> EngineResult.Success(
                        LegadoRuleExpressionDispatcher.firstScalarValue(rule, result.value).orEmpty(),
                    )
                }
            }
        }

        val result = LegadoEmbeddedUrlTemplate.resolve(
            template = "{{@.w txt li.4@textNodes}}",
            key = "",
            evaluator = evaluator,
        )
        assertEquals(
            "Fifth chapter",
            assertIs<EngineResult.Success<String>>(result).value,
        )
    }


    @Test
    fun productionRuleTemplateTreatsWhitespacePrefixedAtSelectorAsAnalyzeRuleNotRhino() =
        kotlinx.coroutines.runBlocking {
            val source = BookSource(
                id = "https://reader.example/",
                name = "Public corpus fixture",
                baseUrl = "https://reader.example/",
            )
            val runtime = object : SourceScriptRuntime {
                override suspend fun evaluate(
                    source: BookSource,
                    script: String,
                    bindings: Map<String, String>,
                ): EngineResult<String> = error("selector template must not be sent to Rhino: $script")
            }
            val html = """
                <div class="w_txt">
                  <li>zero</li><li>one</li><li>two</li><li>three</li>
                  <li>Novel title</li>
                </div>
            """.trimIndent()
            val result = LegadoEmbeddedRuleTemplate.resolve(
                source = source,
                template = "{{  @.w_txt li.4@textNodes }}",
                result = html,
                baseUrl = "https://reader.example/book/7",
                ruleName = "intro",
                scriptRuntime = runtime,
            )
            assertEquals(
                "Novel title",
                assertIs<EngineResult.Success<String>>(result).value,
            )
        }

    @Test
    fun analyzeUrlModeEvaluatesLeadingAtExpressionAsJavaScript() = kotlinx.coroutines.runBlocking {
        val scripts = mutableListOf<String>()
        val evaluator = object : LegadoEmbeddedScriptEvaluator {
            override suspend fun evaluate(script: String, key: String?, page: Int?): EngineResult<Any?> {
                scripts += script
                return EngineResult.Success("javascript-result")
            }

            override suspend fun evaluateRule(rule: String, key: String?, page: Int?): EngineResult<Any?> =
                error("AnalyzeUrl must not route embedded expressions to AnalyzeRule: $rule")
        }

        val result = LegadoEmbeddedUrlTemplate.resolve(
            template = "https://example.test/?value={{  @.selector  }}",
            key = "",
            evaluator = evaluator,
            analyzeUrlMode = true,
        )

        assertEquals(listOf("  @.selector  "), scripts)
        assertEquals(
            "https://example.test/?value=javascript-result",
            assertIs<EngineResult.Success<String>>(result).value,
        )
    }

    @Test
    fun evaluatesMultipleEmbeddedExpressionsInOrder() = kotlinx.coroutines.runBlocking {
        val result = LegadoEmbeddedUrlTemplate.resolve(
            "https://example.test/search?q={{key}}&page={{page}}",
            "雪猫",
            LegadoEmbeddedScriptEvaluator { script, key, page ->
                EngineResult.Success(if (script == "key") key else page)
            },
            page = 3,
        )
        assertEquals(
            "https://example.test/search?q=雪猫&page=3",
            assertIs<EngineResult.Success<String>>(result).value,
        )
    }

    @Test
    fun keepsClosingBracesInsideJavaScriptRegexLiteralUntilTemplateEnd() = kotlinx.coroutines.runBlocking {
        val result = LegadoEmbeddedUrlTemplate.resolve(
            template = """https://example.test/search?matched={{/\.*?}}/.test(key)}}""",
            key = "abc..}}",
            evaluator = LegadoEmbeddedScriptEvaluator { script, _, _ ->
                assertEquals("""/\.*?}}/.test(key)""", script)
                EngineResult.Success(true)
            },
        )

        assertEquals(
            "https://example.test/search?matched=true",
            assertIs<EngineResult.Success<String>>(result).value,
        )
    }

    @Test
    fun convertsNullAndIntegralDoubleLikePinnedUpstream() = kotlinx.coroutines.runBlocking {
        val nullResult = LegadoEmbeddedUrlTemplate.resolve(
            "a{{empty}}b",
            "x",
            LegadoEmbeddedScriptEvaluator { _, _, _ -> EngineResult.Success(null) },
        )
        val numberResult = LegadoEmbeddedUrlTemplate.resolve(
            "page={{page}}",
            "x",
            LegadoEmbeddedScriptEvaluator { _, _, _ -> EngineResult.Success(12.0) },
        )
        assertEquals("ab", assertIs<EngineResult.Success<String>>(nullResult).value)
        assertEquals("page=12", assertIs<EngineResult.Success<String>>(numberResult).value)
    }

    @Test
    fun leavesUnclosedMarkerLiteral() = kotlinx.coroutines.runBlocking {
        val result = LegadoEmbeddedUrlTemplate.resolve(
            "https://example.test/{{key",
            "x",
            LegadoEmbeddedScriptEvaluator { _, _, _ -> error("must not evaluate") },
        )
        assertEquals(
            "https://example.test/{{key",
            assertIs<EngineResult.Success<String>>(result).value,
        )
    }

    @Test
    fun propagatesScriptFailureWithoutSendingPartialUrl() = kotlinx.coroutines.runBlocking {
        val result = LegadoEmbeddedUrlTemplate.resolve(
            "https://example.test/{{key}}",
            "x",
            LegadoEmbeddedScriptEvaluator { _, _, _ ->
                EngineResult.Failure(EngineErrorCode.UNSUPPORTED_RULE, "disabled")
            },
        )
        assertEquals(
            EngineErrorCode.UNSUPPORTED_RULE,
            assertIs<EngineResult.Failure>(result).code,
        )
    }
    @Test
    fun putGetVariablesKeepUpstreamBlankKeyAndPrimitiveStringCoercion() = kotlinx.coroutines.runBlocking {
        val values = mutableMapOf<String, String>()
        val source = BookSource(
            id = "https://variable-coercion.example/",
            name = "Variable coercion",
            baseUrl = "https://variable-coercion.example/",
        )
        val runtime = object : SourceScriptRuntime {
            override suspend fun evaluate(
                source: BookSource,
                script: String,
                bindings: Map<String, String>,
            ): EngineResult<String> = EngineResult.Success("")

            override suspend fun getString(source: BookSource, key: String): EngineResult<String?> =
                EngineResult.Success(values[key])

            override suspend fun putString(source: BookSource, key: String, value: String): EngineResult<Unit> {
                values[key] = value
                return EngineResult.Success(Unit)
            }
        }

        val result = LegadoEmbeddedRuleTemplate.resolve(
            source = source,
            template = """@put:{" ":"blank-key","n":123,"flag":true}@get:{ }|@get:{n}|@get:{flag}""",
            result = "",
            baseUrl = source.baseUrl,
            ruleName = "primitive coercion",
            scriptRuntime = runtime,
        )

        assertEquals("blank-key|123|true", assertIs<EngineResult.Success<String>>(result).value)
    }

    @Test
    fun acceptsLargePutGetTemplatesKeysValuesAndOperationCounts() = kotlinx.coroutines.runBlocking {
        val values = mutableMapOf<String, String>()
        val source = BookSource(
            id = "https://large-variables.example/",
            name = "Large variables",
            baseUrl = "https://large-variables.example/",
        )
        val runtime = object : SourceScriptRuntime {
            override suspend fun evaluate(
                source: BookSource,
                script: String,
                bindings: Map<String, String>,
            ): EngineResult<String> = EngineResult.Success("")

            override suspend fun getString(source: BookSource, key: String): EngineResult<String?> =
                EngineResult.Success(values[key])

            override suspend fun putString(source: BookSource, key: String, value: String): EngineResult<Unit> {
                values[key] = value
                return EngineResult.Success(Unit)
            }
        }
        val largeValue = "v".repeat(16 * 1024 + 1)
        val longKeys = (0 until 33).map { "k".repeat(257) + it }
        val template = buildString {
            longKeys.forEach { key ->
                append("@put:{\"").append(key).append("\":\"").append(largeValue).append("\"}")
            }
            longKeys.forEach { key -> append("@get:{").append(key).append("}") }
        }

        val result = LegadoEmbeddedRuleTemplate.resolve(
            source = source,
            template = template,
            result = "",
            baseUrl = source.baseUrl,
            ruleName = "large variable fixture",
            scriptRuntime = runtime,
        )

        assertEquals(33, values.size)
        assertEquals(largeValue.repeat(33), assertIs<EngineResult.Success<String>>(result).value)
    }

    @Test
    fun expandsPersistentGetAndPutTokensBeforeEmbeddedJavaScript() = kotlinx.coroutines.runBlocking {
        val values = mutableMapOf<String, String>()
        val source = BookSource(
            id = "https://variables.example/",
            name = "Variables",
            baseUrl = "https://variables.example/",
        )
        val runtime = object : SourceScriptRuntime {
            override suspend fun evaluate(
                source: BookSource,
                script: String,
                bindings: Map<String, String>,
            ): EngineResult<String> {
                assertEquals("render(result)", script)
                assertEquals("page body", bindings["result"])
                return EngineResult.Success("rendered")
            }

            override suspend fun getString(source: BookSource, key: String): EngineResult<String?> =
                EngineResult.Success(values[key])

            override suspend fun putString(source: BookSource, key: String, value: String): EngineResult<Unit> {
                values[key] = value
                return EngineResult.Success(Unit)
            }
        }

        val result = LegadoEmbeddedRuleTemplate.resolve(
            source = source,
            template = """@put:{"token":"saved"}https://variables.example/{{render(result)}}?v=@get:{token}""",
            result = "page body",
            baseUrl = "https://variables.example/",
            ruleName = "bookList",
            scriptRuntime = runtime,
        )

        assertEquals("https://variables.example/rendered?v=saved", assertIs<EngineResult.Success<String>>(result).value)
        assertEquals("saved", values["token"])
    }

    @Test
    fun validatesAllPutObjectsBeforePersistingAnyValues() = kotlinx.coroutines.runBlocking {
        val values = mutableMapOf<String, String>()
        val evaluator = object : LegadoEmbeddedScriptEvaluator {
            override suspend fun evaluate(script: String, key: String?, page: Int?): EngineResult<Any?> =
                EngineResult.Success("unused")

            override suspend fun getString(key: String): EngineResult<String?> =
                EngineResult.Success(values[key])

            override suspend fun putString(key: String, value: String): EngineResult<Unit> {
                values[key] = value
                return EngineResult.Success(Unit)
            }
        }

        val result = LegadoEmbeddedRuleTemplate.resolve(
            template = """@put:{"first":"would-write"}@put:{invalid}https://example.test/""",
            key = "",
            page = 1,
            result = "",
            evaluator = evaluator,
        )

        assertEquals(EngineErrorCode.UNSUPPORTED_RULE, assertIs<EngineResult.Failure>(result).code)
        assertEquals(emptyMap(), values)
    }

    @Test
    fun parsesPutJsonWhenStringValuesContainBraces() = kotlinx.coroutines.runBlocking {
        val values = mutableMapOf<String, String>()
        val evaluator = object : LegadoEmbeddedScriptEvaluator {
            override suspend fun evaluate(script: String, key: String?, page: Int?): EngineResult<Any?> =
                EngineResult.Success("expanded")

            override suspend fun getString(key: String): EngineResult<String?> =
                EngineResult.Success(values[key])

            override suspend fun putString(key: String, value: String): EngineResult<Unit> {
                values[key] = value
                return EngineResult.Success(Unit)
            }
        }

        val result = LegadoEmbeddedRuleTemplate.resolve(
            template = """@put:{"token":"value } with { braces"}https://example.test/?token=@get:{token}""",
            key = "",
            page = 1,
            result = "",
            evaluator = evaluator,
        )

        assertEquals(
            "https://example.test/?token=value } with { braces",
            assertIs<EngineResult.Success<String>>(result).value,
        )
        assertEquals("value } with { braces", values["token"])
    }

    @Test
    fun expandsPersistentGetAndPutTokensInUrlRules() = kotlinx.coroutines.runBlocking {
        val values = mutableMapOf<String, String>()
        val evaluator = object : LegadoEmbeddedScriptEvaluator {
            override suspend fun evaluate(script: String, key: String?, page: Int?): EngineResult<Any?> =
                EngineResult.Success("rendered")

            override suspend fun getString(key: String): EngineResult<String?> =
                EngineResult.Success(values[key])

            override suspend fun putString(key: String, value: String): EngineResult<Unit> {
                values[key] = value
                return EngineResult.Success(Unit)
            }
        }

        val result = LegadoEmbeddedRuleTemplate.resolve(
            template = """@put:{"session":"ready"}https://example.test/{{path}}?session=@get:{session}""",
            key = "book",
            page = 2,
            result = "https://example.test/",
            evaluator = evaluator,
        )

        assertEquals("https://example.test/rendered?session=ready", assertIs<EngineResult.Success<String>>(result).value)
        assertEquals("ready", values["session"])
    }


    @Test
    fun rejectsOversizedTemplatesAndExcessiveExpressionCountsBeforeUnboundedExpansion() =
        kotlinx.coroutines.runBlocking {
            var calls = 0
            val evaluator = LegadoEmbeddedScriptEvaluator { _, _, _ ->
                calls++
                EngineResult.Success("x")
            }
            val oversized = LegadoEmbeddedUrlTemplate.resolve(
                "x".repeat(256 * 1024 + 1), "k", evaluator, boundedMode = true,
            )
            assertEquals(
                EngineErrorCode.INVALID_SOURCE,
                assertIs<EngineResult.Failure>(oversized).code,
            )
            val tooMany = LegadoEmbeddedUrlTemplate.resolve(
                "{{x}}".repeat(513), "k", evaluator, boundedMode = true,
            )
            assertEquals(
                EngineErrorCode.INVALID_SOURCE,
                assertIs<EngineResult.Failure>(tooMany).code,
            )
            assertEquals(512, calls)
        }

    @Test
    fun rejectsOversizedExpressionAndExpandedOutput() = kotlinx.coroutines.runBlocking {
        val longExpression = LegadoEmbeddedUrlTemplate.resolve(
            "{{" + "x".repeat(64 * 1024 + 1) + "}}", "k",
            LegadoEmbeddedScriptEvaluator { _, _, _ -> error("must not evaluate") },
            boundedMode = true,
        )
        assertEquals(
            EngineErrorCode.INVALID_SOURCE,
            assertIs<EngineResult.Failure>(longExpression).code,
        )
        val expanded = LegadoEmbeddedUrlTemplate.resolve(
            "{{x}}", "k",
            LegadoEmbeddedScriptEvaluator { _, _, _ -> EngineResult.Success("x".repeat(512 * 1024 + 1)) },
            boundedMode = true,
        )
        assertEquals(
            EngineErrorCode.INVALID_SOURCE,
            assertIs<EngineResult.Failure>(expanded).code,
        )
    }

    @Test
    fun analyzeUrlModeUsesFirstClosingMarkerAndDoesNotPassCurrentUrlAsResult() = kotlinx.coroutines.runBlocking {
        val scripts = mutableListOf<String>()
        val evaluator = object : LegadoEmbeddedScriptEvaluator {
            override suspend fun evaluate(script: String, key: String?, page: Int?): EngineResult<Any?> {
                scripts += script
                return EngineResult.Success("expanded")
            }

            override suspend fun evaluateWithResult(
                script: String,
                key: String?,
                page: Int?,
                result: String,
            ): EngineResult<Any?> = error("AnalyzeUrl {{...}} must call evalJS without a result argument")
        }

        val result = LegadoEmbeddedRuleTemplate.resolve(
            template = "prefix{{\"a}}b\"}}suffix",
            result = "https://example.test/current-url",
            baseUrl = "https://example.test/",
            evaluator = evaluator,
            key = "",
            page = 1,
            analyzeUrlMode = true,
        )

        assertEquals(listOf("\"a"), scripts)
        assertEquals(
            "prefixexpandedb\"}}suffix",
            assertIs<EngineResult.Success<String>>(result).value,
        )
    }

    @Test
    fun analyzeUrlModeRemovesEmptyResultMarkerAndPreservesFollowingUnclosedMarker() = kotlinx.coroutines.runBlocking {
        val scripts = mutableListOf<String>()
        val evaluator = LegadoEmbeddedScriptEvaluator { script, _, _ ->
            scripts += script
            EngineResult.Success("")
        }
        val result = LegadoEmbeddedUrlTemplate.resolve(
            template = "prefix{{empty}}middle{{unclosed",
            key = "",
            evaluator = evaluator,
            analyzeUrlMode = true,
        )
        assertEquals(listOf("empty"), scripts)
        assertEquals(
            "prefixmiddle{{unclosed",
            assertIs<EngineResult.Success<String>>(result).value,
        )
    }

    @Test
    fun analyzeUrlModeBypassesParserAndTemplateSizeExpressionAndOutputCaps() = kotlinx.coroutines.runBlocking {
        var calls = 0
        val evaluator = LegadoEmbeddedScriptEvaluator { script, _, _ ->
            calls++
            EngineResult.Success(if (script == "large-output") "y".repeat(512 * 1024 + 1) else "x")
        }

        val oversizedOuterTemplate = "x".repeat(16 * 1024 + 1)
        val outer = LegadoEmbeddedRuleTemplate.resolve(
            template = oversizedOuterTemplate,
            key = "",
            page = 1,
            result = "",
            baseUrl = "https://example.test/",
            evaluator = evaluator,
            analyzeUrlMode = true,
        )
        assertEquals(oversizedOuterTemplate, assertIs<EngineResult.Success<String>>(outer).value)

        val oversizedInnerTemplate = LegadoEmbeddedUrlTemplate.resolve(
            template = "x".repeat(256 * 1024 + 1),
            key = "",
            evaluator = evaluator,
            analyzeUrlMode = true,
            boundedMode = true,
        )
        assertEquals(256 * 1024 + 1, assertIs<EngineResult.Success<String>>(oversizedInnerTemplate).value.length)

        val longExpression = LegadoEmbeddedUrlTemplate.resolve(
            template = "{{" + "a".repeat(64 * 1024 + 1) + "}}",
            key = "",
            evaluator = evaluator,
            analyzeUrlMode = true,
            boundedMode = true,
        )
        assertEquals("x", assertIs<EngineResult.Success<String>>(longExpression).value)

        val manyExpressions = LegadoEmbeddedUrlTemplate.resolve(
            template = "{{x}}".repeat(513),
            key = "",
            evaluator = evaluator,
            analyzeUrlMode = true,
            boundedMode = true,
        )
        assertEquals(513, assertIs<EngineResult.Success<String>>(manyExpressions).value.length)

        val largeOutput = LegadoEmbeddedUrlTemplate.resolve(
            template = "{{large-output}}",
            key = "",
            evaluator = evaluator,
            analyzeUrlMode = true,
            boundedMode = true,
        )
        assertEquals(512 * 1024 + 1, assertIs<EngineResult.Success<String>>(largeOutput).value.length)
        assertEquals(515, calls)
    }



}
