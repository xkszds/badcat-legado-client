package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotSame
import kotlin.test.assertSame
import kotlin.test.assertTrue

class LegadoSourceRuleParserTest {

    @Test
    fun recognizesExplicitModesAndUpstreamDefaultInference() {
        assertEquals(LegadoRuleMode.XPATH, LegadoSourceRuleParser.parseSingle("@XPath: //a").mode)
        assertEquals(LegadoRuleMode.JSON, LegadoSourceRuleParser.parseSingle("@Json: $.items").mode)
        assertEquals(LegadoRuleMode.JSON, LegadoSourceRuleParser.parseSingle("$.items[*]").mode)
        assertEquals(LegadoRuleMode.XPATH, LegadoSourceRuleParser.parseSingle("/html/body").mode)
        assertEquals(LegadoRuleMode.DEFAULT, LegadoSourceRuleParser.parseSingle("@@div.book").mode)
        assertEquals("div.book", LegadoSourceRuleParser.parseSingle("@@div.book").rule)
    }

    @Test
    fun parsesPutVariablesAndEmbeddedGetAndJsWithoutExecutingThem() {
        val parsed = LegadoSourceRuleParser.parseSingle(
            """@put:{"page":2,"token":"abc"}@get:{token}{{page + 1}}"""
        )
        assertEquals(mapOf("page" to "2", "token" to "abc"), parsed.putValues)
        assertEquals(
            listOf(LegadoRulePart(LegadoRulePartKind.GET_VARIABLE, "token"),
                LegadoRulePart(LegadoRulePartKind.JAVASCRIPT, "page + 1")),
            parsed.parts,
        )
        assertEquals(LegadoRuleMode.REGEX, parsed.mode)
    }

    @Test
    fun parsesPutArrayValuesAsCompactJsonStringsLikeUpstream() {
        val parsed = LegadoSourceRuleParser.parseSingle(
            """@put:{"items":[1,"two",null],"enabled":true,"empty":null}div.book"""
        )

        assertEquals("[1,\"two\",null]", parsed.putValues["items"])
        assertEquals("true", parsed.putValues["enabled"])
        assertEquals("", parsed.putValues["empty"])
    }

    @Test
    fun parsesLegacyStrictPutJsonAfterStrictGsonRejectsUppercaseBoolean() {
        val parsed = LegadoSourceRuleParser.parseSingle(
            """@put:{"page":2, "token":"abc", "enabled":TRUE, "empty":null}div.book""",
        )

        assertEquals(
            mapOf("page" to "2", "token" to "abc", "enabled" to "true", "empty" to ""),
            parsed.putValues,
        )
        assertEquals("div.book", parsed.rule)
    }

    @Test
    fun rejectsFullyLenientPutJsonSyntaxLikePinnedGsonFallback() {
        val parsed = LegadoSourceRuleParser.parseSingle(
            """@put:{page:2, token:'abc'}div.book""",
        )

        assertEquals(emptyMap(), parsed.putValues)
        assertEquals("div.book", parsed.rule)
    }

    @Test
    fun keepsZeroCaptureAsSeparateLiteralParameterForUpstreamParamCount() {
        val parsed = LegadoSourceRuleParser.parseSingle("prefix\$0suffix")

        assertEquals(LegadoRuleMode.REGEX, parsed.mode)
        assertEquals(
            listOf(
                LegadoRulePart(LegadoRulePartKind.LITERAL, "prefix"),
                LegadoRulePart(LegadoRulePartKind.LITERAL, "\$0"),
                LegadoRulePart(LegadoRulePartKind.LITERAL, "suffix"),
            ),
            parsed.parts,
        )
    }

    @Test
    fun extractsRegexCaptureReferencesAndReplacementSuffix() {
        val parsed = LegadoSourceRuleParser.parseSingle(
            """@XPath: //a##(\d+)##chapter-$1###"""
        )
        assertEquals(LegadoRuleMode.XPATH, parsed.mode)
        assertEquals("//a", parsed.rule)
        assertEquals("""(\d+)""", parsed.replaceRegex)
        assertEquals("chapter-$1", parsed.replacement)
        assertTrue(parsed.replaceFirst)
    }

    @Test
    fun infersRegexModeWhenTheExpressionReferencesCaptureGroups() {
        val parsed = LegadoSourceRuleParser.parseSingle("@XPath: //a[$1]")
        assertEquals(LegadoRuleMode.REGEX, parsed.mode)
        assertTrue(parsed.parts.any { it.kind == LegadoRulePartKind.CAPTURE_GROUP && it.value == "\$1" })
    }

    @Test
    fun infersRegexModeFromLiteralCaptureAfterAnEarlierReplacementAndJsToken() {
        val literalCapture = LegadoSourceRuleParser.splitSourceRule(
            "prefix##replacement <js>return 1</js> tail\$1",
        )
        assertEquals(LegadoRuleMode.REGEX, literalCapture.last().mode)
        assertTrue(literalCapture.last().parts.any {
            it.kind == LegadoRulePartKind.CAPTURE_GROUP && it.value == "\$1"
        })

        val captureInsideJs = LegadoSourceRuleParser.splitSourceRule(
            "prefix##replacement <js>return '\$1'</js> tail",
        )
        assertEquals(LegadoRuleMode.DEFAULT, captureInsideJs.last().mode)
    }
    @Test
    fun splitsInlineJavaScriptAndWebJavaScriptSegments() {
        val parsed = LegadoSourceRuleParser.splitSourceRule(
            """@XPath: //a<js>result + 1</js>@webjs:window.document.title"""
        )
        assertEquals(3, parsed.size)
        assertEquals(LegadoRuleMode.XPATH, parsed[0].mode)
        assertEquals(LegadoRuleMode.JS, parsed[1].mode)
        assertEquals("result + 1", parsed[1].rule)
        assertEquals(LegadoRuleMode.WEB_JS, parsed[2].mode)
    }

    @Test
    fun supportsAllInOneLeadingColonRegexMode() {
        val parsed = LegadoSourceRuleParser.splitSourceRule(""":(\d+)""", allInOne = true)
        assertEquals(1, parsed.size)
        assertEquals(LegadoRuleMode.REGEX, parsed.single().mode)
        assertEquals("""(\d+)""", parsed.single().rule)
    }

    @Test
    fun removesMalformedPutBlocksLikeUpstreamWithoutCreatingVariables() {
        val parsed = LegadoSourceRuleParser.parseSingle("@put:{broken}div.book")
        assertEquals("div.book", parsed.rule)
        assertEquals(emptyMap(), parsed.putValues)
    }

    @Test
    fun mergesMultiplePutBlocksInEncounterOrder() {
        val parsed = LegadoSourceRuleParser.parseSingle(
            """@put:{"page":"1","token":"old"}@put:{"page":"2","extra":"yes"}div.book"""
        )
        assertEquals(mapOf("page" to "2", "token" to "old", "extra" to "yes"), parsed.putValues)
        assertEquals("div.book", parsed.rule)
    }

    @Test
    fun separatesCaptureReferencesFromReplacementSuffix() {
        val parsed = LegadoSourceRuleParser.parseSingle(
            """@XPath: //a-$1##(chapter)-(\d+)##$2"""
        )
        assertEquals(LegadoRuleMode.REGEX, parsed.mode)
        assertEquals("//a-$1", parsed.rule)
        assertEquals("""(chapter)-(\d+)""", parsed.replaceRegex)
        assertEquals("$2", parsed.replacement)
        assertTrue(parsed.parts.any {
            it.kind == LegadoRulePartKind.CAPTURE_GROUP && it.value == "\$1"
        })
        assertTrue(parsed.parts.none {
            it.kind == LegadoRulePartKind.CAPTURE_GROUP && it.value == "2"
        })
    }

    @Test
    fun preservesAdditionalReplacementDelimitersAfterTheFirstThreeFields() {
        val parsed = LegadoSourceRuleParser.parseSingle(
            """div.title##old##new##tail##more"""
        )
        assertEquals("div.title", parsed.rule)
        assertEquals("old", parsed.replaceRegex)
        assertEquals("new", parsed.replacement)
        assertEquals("tail##more", parsed.replacementTail)
        assertTrue(parsed.replaceFirst)
    }

    @Test
    fun preservesJsonContentModeAcrossJavaScriptSegmentBoundaries() {
        val beforeWebJs = LegadoSourceRuleParser.splitSourceRule(
            "items@webjs:window.document.title",
            contentIsJson = true,
        )
        assertEquals(LegadoRuleMode.JSON, beforeWebJs.first().mode)

        val afterJs = LegadoSourceRuleParser.splitSourceRule(
            "<js>result</js>items",
            contentIsJson = true,
        )
        assertEquals(LegadoRuleMode.JSON, afterJs.last().mode)
    }


    @Test
    fun treatsZeroCaptureIndexAsLiteralLikeUpstream() {
        val parsed = LegadoSourceRuleParser.parseSingle("item-\$0-\$1")
        assertEquals(
            listOf(
                LegadoRulePart(LegadoRulePartKind.LITERAL, "item-"),
                LegadoRulePart(LegadoRulePartKind.LITERAL, "\$0"),
                LegadoRulePart(LegadoRulePartKind.LITERAL, "-"),
                LegadoRulePart(LegadoRulePartKind.CAPTURE_GROUP, "\$1"),
            ),
            parsed.parts,
        )
    }


    @Test
    fun recordsAnExplicitButEmptyReplacementSuffixForFailClosedCollectionDispatch() {
        val parsed = LegadoSourceRuleParser.parseSingle("@CSS: li##")
        assertEquals(true, parsed.hasReplacementSuffix)
        assertEquals("", parsed.replaceRegex)
        assertEquals("", parsed.replacement)
    }


    @Test
    fun nestedSingleSourceRuleSharesTheScalarStringCacheKeyAndValue() {
        val rule = """@XPath: //a<js>run()</js>"""

        val splitFirst = LegadoSourceRuleParser.Session()
        assertEquals(2, splitFirst.splitSourceRuleCacheString(rule).size)
        assertEquals(2, splitFirst.getOrCreateSingleSourceRule(rule).size)

        val nestedFirst = LegadoSourceRuleParser.Session()
        assertEquals(1, nestedFirst.getOrCreateSingleSourceRule(rule).size)
        assertEquals(1, nestedFirst.splitSourceRuleCacheString(rule).size)
    }

    @Test
    fun nestedSingleSourceRuleStopsInsertingWhenSharedCacheHasSixteenEntries() {
        val session = LegadoSourceRuleParser.Session()
        repeat(16) { index ->
            session.splitSourceRuleCacheString("ordinary-rule-$index")
        }

        val nestedRule = """@XPath: //a<js>run()</js>"""
        assertEquals(1, session.getOrCreateSingleSourceRule(nestedRule).size)

        // The limited nested insert did not occupy the key; ordinary string
        // parsing still performs its unbounded getOrPut and splits JS segments.
        assertEquals(2, session.splitSourceRuleCacheString(nestedRule).size)
    }

    @Test
    fun allInOneRegexModeIsInheritedAcrossScriptSegments() {
        val parsed = LegadoSourceRuleParser.Session().splitSourceRule(
            """:before<js>run()</js>middle@webjs:window.title""",
            allInOne = true,
        )
        assertEquals(
            listOf(
                LegadoRuleMode.REGEX,
                LegadoRuleMode.JS,
                LegadoRuleMode.REGEX,
                LegadoRuleMode.WEB_JS,
            ),
            parsed.map { it.mode },
        )
    }

    @Test
    fun allInOneRegexModePersistsWithinSessionAndResetsWithANewAnalyzeRuleSession() {
        val session = LegadoSourceRuleParser.Session()
        val initial = session.splitSourceRule(":first", allInOne = true)
        assertEquals(LegadoRuleMode.REGEX, initial.single().mode)
        assertEquals(true, session.isRegex)

        // Upstream SourceRule skips mode-prefix inference when inherited Mode.Regex is active.
        val inherited = session.splitSourceRule("@XPath: //second")
        assertEquals(LegadoRuleMode.REGEX, inherited.single().mode)
        assertEquals("@XPath: //second", inherited.single().rule)

        val freshSession = LegadoSourceRuleParser.Session()
        val reset = freshSession.splitSourceRule("@XPath: //second")
        assertEquals(LegadoRuleMode.XPATH, reset.single().mode)
        assertEquals(false, freshSession.isRegex)
    }

    @Test
    fun splitSourceRuleTrimsOnlyAsciiWhitespaceAndDropsEmptyStages() {
        assertTrue(
            LegadoSourceRuleParser.splitSourceRule(": \t", allInOne = true).isEmpty(),
        )
        val nonBreakingSpace = LegadoSourceRuleParser.splitSourceRule(
            ": ",
            allInOne = true,
        ).single()
        assertEquals(LegadoRuleMode.REGEX, nonBreakingSpace.mode)
        assertEquals(" ", nonBreakingSpace.rawRule)
    }

    @Test
    fun jsPatternGreedyTailAndWebJsSecondPassPreserveUpstreamOverlap() {
        val parsed = LegadoSourceRuleParser.splitSourceRule(
            "@js:alpha@webjs:bravo",
        )
        assertEquals(
            listOf(LegadoRuleMode.JS, LegadoRuleMode.WEB_JS),
            parsed.map { it.mode },
        )
        assertEquals("alpha@webjs:bravo", parsed[0].rawRule)
        assertEquals("bravo", parsed[1].rawRule)
    }

    @Test
    fun webJsSecondPassCanEmitAfterLaterJsMatchLikeUpstream() {
        val parsed = LegadoSourceRuleParser.splitSourceRule(
            "@webjs:bravo<js>alpha</js>",
        )
        assertEquals(
            listOf(LegadoRuleMode.DEFAULT, LegadoRuleMode.JS, LegadoRuleMode.WEB_JS),
            parsed.map { it.mode },
        )
        assertEquals("@webjs:bravo", parsed[0].rawRule)
        assertEquals("alpha", parsed[1].rawRule)
        assertEquals("bravo<js>alpha</js>", parsed[2].rawRule)
    }

    @Test
    fun emptyJsSegmentsAreRetainedAndWebJsRequiresFiveCharacters() {
        val emptyScripts = LegadoSourceRuleParser.splitSourceRule("<js></js>@js:")
        assertEquals(
            listOf(LegadoRuleMode.JS, LegadoRuleMode.JS),
            emptyScripts.map { it.mode },
        )
        assertEquals(listOf("", ""), emptyScripts.map { it.rawRule })

        val belowThreshold = LegadoSourceRuleParser.splitSourceRule("@webjs:1234")
        assertEquals(listOf(LegadoRuleMode.DEFAULT), belowThreshold.map { it.mode })
        assertEquals("@webjs:1234", belowThreshold.single().rawRule)

        val atThreshold = LegadoSourceRuleParser.splitSourceRule("@webjs:12345")
        assertEquals(listOf(LegadoRuleMode.WEB_JS), atThreshold.map { it.mode })
        assertEquals("12345", atThreshold.single().rawRule)
    }


    @Test
    fun stringRuleCacheFreezesTheFirstRegexModeAndUsesOnlyRuleTextAsKey() {
        val session = LegadoSourceRuleParser.Session()
        val cachedBeforeRegex = session.splitSourceRuleCacheString("@XPath: //span")
        assertEquals(LegadoRuleMode.XPATH, cachedBeforeRegex.single().mode)

        session.splitSourceRule(":cache", allInOne = true)

        // Cache hit bypasses splitSourceRule, so the previously parsed XPath stays XPath.
        val cachedHit = session.splitSourceRuleCacheString("@XPath: //span")
        assertEquals(LegadoRuleMode.XPATH, cachedHit.single().mode)
        assertEquals("//span", cachedHit.single().rule)

        // A new key is parsed using the current sticky isRegex state.
        val cacheMiss = session.splitSourceRuleCacheString("@XPath: //p")
        assertEquals(LegadoRuleMode.REGEX, cacheMiss.single().mode)
        assertEquals("@XPath: //p", cacheMiss.single().rule)
    }

    @Test
    fun stringRuleCacheDoesNotIncludeContentJsonFlagAndNewSessionResetsCache() {
        val session = LegadoSourceRuleParser.Session()
        val first = session.splitSourceRuleCacheString("items", contentIsJson = false)
        val sameKeyAfterJsonContent = session.splitSourceRuleCacheString("items", contentIsJson = true)
        val newKeyAfterJsonContent = session.splitSourceRuleCacheString("books", contentIsJson = true)
        val freshSession = LegadoSourceRuleParser.Session()
            .splitSourceRuleCacheString("items", contentIsJson = true)

        assertEquals(LegadoRuleMode.DEFAULT, first.single().mode)
        assertEquals(LegadoRuleMode.DEFAULT, sameKeyAfterJsonContent.single().mode)
        assertEquals(LegadoRuleMode.JSON, newKeyAfterJsonContent.single().mode)
        assertEquals(LegadoRuleMode.JSON, freshSession.single().mode)
    }



    @Test
    fun repeatedNestedSingleSourceRuleCallsReuseTheSameCachedInstanceOnlyBelowLimit() {
        val cachedSession = LegadoSourceRuleParser.Session()
        val first = cachedSession.getOrCreateSingleSourceRule("{{nested}}").single()
        val second = cachedSession.getOrCreateSingleSourceRule("{{nested}}").single()
        assertSame(first, second)
        assertSame(first.executionState, second.executionState)

        val fullSession = LegadoSourceRuleParser.Session()
        repeat(16) { index ->
            fullSession.splitSourceRuleCacheString("ordinary-rule-$index")
        }
        val uncachedFirst = fullSession.getOrCreateSingleSourceRule("{{nested}}").single()
        val uncachedSecond = fullSession.getOrCreateSingleSourceRule("{{nested}}").single()
        assertNotSame(uncachedFirst, uncachedSecond)
        assertNotSame(uncachedFirst.executionState, uncachedSecond.executionState)
    }

}
