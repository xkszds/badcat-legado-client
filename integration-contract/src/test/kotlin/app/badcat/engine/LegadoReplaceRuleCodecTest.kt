package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LegadoReplaceRuleCodecTest {

    @Test
    fun decodesLegadoFieldsAndPreservesUnknownJsonOnRoundTrip() {
        val json = """[
            {
              "id": 7,
              "name": "cleanup",
              "group": "default",
              "pattern": "foo",
              "replacement": "bar",
              "scope": "Book%",
              "excludeScope": "Book X",
              "scopeTitle": true,
              "scopeSource": false,
              "scopeContent": true,
              "isEnabled": true,
              "isRegex": false,
              "timeoutMillisecond": 1250,
              "order": 4,
              "futureLegadoField": {"keep": true}
            }
        ]"""

        val decoded = LegadoReplaceRuleCodec.decode(json).single()
        assertEquals(7L, decoded.scopeRule.id)
        assertEquals("cleanup", decoded.name)
        assertEquals("default", decoded.group)
        assertEquals("Book%", decoded.scopeRule.scope)
        assertEquals("Book X", decoded.scopeRule.excludeScope)
        assertTrue(decoded.scopeRule.scopeTitle)
        assertFalse(decoded.scopeRule.scopeSource)
        assertTrue(decoded.scopeRule.scopeContent)
        assertTrue(decoded.scopeRule.enabled)
        assertFalse(decoded.isRegex)
        assertEquals(1250L, decoded.validTimeoutMillisecond())

        val exported = LegadoReplaceRuleCodec.encode(listOf(decoded))
        assertTrue(exported.contains("futureLegadoField"))
        assertTrue(exported.contains("\"keep\":true"))
    }

    @Test
    fun appliesLegadoDefaultsAndTimeoutFallback() {
        val decoded = LegadoReplaceRuleCodec.decode(
            """{"id":1,"pattern":"x","replacement":"y","timeoutMillisecond":0}"""
        ).single()

        assertTrue(decoded.scopeRule.enabled)
        assertTrue(decoded.scopeRule.scopeContent)
        assertFalse(decoded.scopeRule.scopeTitle)
        assertFalse(decoded.scopeRule.scopeSource)
        assertTrue(decoded.isRegex)
        assertEquals(3000L, decoded.validTimeoutMillisecond())
    }

    @Test
    fun defaultsMissingOrderToPinnedReplaceRuleConstructorValue() {
        val omitted = LegadoReplaceRuleCodec.decode(
            """{"id":41,"pattern":"x","replacement":"y"}"""
        ).single()
        assertEquals(Int.MIN_VALUE, omitted.scopeRule.order)

        val explicitZero = LegadoReplaceRuleCodec.decode(
            """{"id":42,"pattern":"x","replacement":"y","order":0}"""
        ).single()
        assertEquals(0, explicitZero.scopeRule.order)
    }

    @Test
    fun updatesEnabledFlagWithoutDroppingUnknownFields() {
        val decoded = LegadoReplaceRuleCodec.decode(
            """{"id":2,"pattern":"x","replacement":"y","extension":"retained"}"""
        ).single()

        val updated = LegadoReplaceRuleCodec.withEnabled(decoded, false)
        assertFalse(updated.scopeRule.enabled)
        assertTrue(LegadoReplaceRuleCodec.encode(listOf(updated)).contains("retained"))
    }

    @Test
    fun validatesRegexSyntaxAndTrailingAlternationLikeLegado() {
        val invalidTrailingPipe = LegadoReplaceRuleCodec.decode(
            """{"id":10,"pattern":"abc|","replacement":"","isRegex":true}"""
        ).single()
        assertFalse(invalidTrailingPipe.isValid())

        val escapedPipe = LegadoReplaceRuleCodec.decode(
            """{"id":11,"pattern":"abc\\\\|","replacement":"","isRegex":true}"""
        ).single()
        assertTrue(escapedPipe.isValid())

        val invalidRegex = LegadoReplaceRuleCodec.decode(
            """{"id":12,"pattern":"(","replacement":"","isRegex":true}"""
        ).single()
        assertFalse(invalidRegex.isValid())

        val literal = LegadoReplaceRuleCodec.decode(
            """{"id":13,"pattern":"[","replacement":"","isRegex":false}"""
        ).single()
        assertTrue(literal.isValid())
    }

    @Test
    fun rejectsOversizedCatalogBeforeEncoding() {
        val largeRecord = LegadoReplaceRuleCodec.decode(
            """{"id":21,"pattern":"x","replacement":"y"}"""
        ).single().copy(
            rawJson = """{"id":21,"pattern":"x","replacement":"${"z".repeat(LegadoReplaceRuleCodec.MAX_IMPORT_BYTES)}"}"""
        )
        assertFailsWith<IllegalArgumentException> {
            LegadoReplaceRuleCodec.encode(listOf(largeRecord))
        }
    }

    @Test
    fun decodesValidUtf8BytesAndRejectsMalformedSequences() {
        val valid = """{"id":31,"pattern":"猫","replacement":"书"}"""
            .toByteArray(Charsets.UTF_8)
        assertEquals("猫", LegadoReplaceRuleCodec.decodeUtf8(valid).single().pattern)

        val malformed = byteArrayOf(
            '{'.code.toByte(), '"'.code.toByte(), 'i'.code.toByte(), 'd'.code.toByte(),
            '"'.code.toByte(), ':'.code.toByte(), '3'.code.toByte(), '2'.code.toByte(),
            ','.code.toByte(), '"'.code.toByte(), 'p'.code.toByte(), 'a'.code.toByte(),
            't'.code.toByte(), 't'.code.toByte(), 'e'.code.toByte(), 'r'.code.toByte(),
            'n'.code.toByte(), '"'.code.toByte(), ':'.code.toByte(), '"'.code.toByte(),
            0xC3.toByte(), 0x28.toByte(), '"'.code.toByte(), '}'.code.toByte(),
        )
        assertFailsWith<java.nio.charset.CharacterCodingException> {
            LegadoReplaceRuleCodec.decodeUtf8(malformed)
        }
    }

    @Test
    fun rejectsOversizedJsonBeforeParsing() {
        val oversized = " ".repeat(LegadoReplaceRuleCodec.MAX_IMPORT_BYTES + 1)
        assertFailsWith<IllegalArgumentException> {
            LegadoReplaceRuleCodec.decode(oversized)
        }
    }

    @Test
    fun acceptsDuplicateAndNegativeIdsButRejectsInvalidKnownFieldTypes() {
        val duplicates = LegadoReplaceRuleCodec.decode(
            """[{"id":-7,"pattern":"first"},{"id":-7,"pattern":"last"}]"""
        )
        assertEquals(listOf(-7L, -7L), duplicates.map { it.scopeRule.id })

        assertFailsWith<IllegalArgumentException> {
            LegadoReplaceRuleCodec.decode("""{"id":1,"isEnabled":1}""")
        }
    }

    @Test
    fun decodesLegacyAliasesAndPersistsTheGeneratedUpstreamId() {
        val legacy = LegadoReplaceRuleCodec.decode(
            """{"regex":"legacy-pattern","replaceSummary":"legacy name","replacement":"new","useTo":"Novel%","enable":true,"isRegex":true,"serialNumber":7,"futureLegacy":{"keep":true}}"""
        ).single()

        assertTrue(legacy.scopeRule.id > 0L)
        assertEquals("legacy name", legacy.name)
        assertEquals("legacy-pattern", legacy.pattern)
        assertEquals("Novel%", legacy.scopeRule.scope)
        assertTrue(legacy.scopeRule.enabled)
        assertTrue(legacy.isRegex)
        assertEquals(7, legacy.scopeRule.order)
        assertTrue(legacy.rawJson.contains("\"id\":${legacy.scopeRule.id}"))

        val reread = LegadoReplaceRuleCodec.decode(LegadoReplaceRuleCodec.encode(listOf(legacy))).single()
        assertEquals(legacy.scopeRule.id, reread.scopeRule.id)
    }

    @Test
    fun usesLegacyConstructorDefaultsAndUpdatesTheLegacyEnableField() {
        val legacy = LegadoReplaceRuleCodec.decode(
            """{"id":41,"regex":"x","replacement":"y"}"""
        ).single()
        assertFalse(legacy.scopeRule.enabled)
        assertFalse(legacy.isRegex)
        assertTrue(legacy.scopeRule.scopeContent)
        assertFalse(legacy.scopeRule.scopeTitle)
        assertFalse(legacy.scopeRule.scopeSource)
        assertEquals(0, legacy.scopeRule.order)

        val enabled = LegadoReplaceRuleCodec.withEnabled(legacy, true)
        assertTrue(enabled.scopeRule.enabled)
        val exported = LegadoReplaceRuleCodec.encode(listOf(enabled))
        assertTrue(exported.contains("\"enable\":true"))
        assertFalse(exported.contains("\"isEnabled\""))
    }

    @Test
    fun filtersInvalidRegexOnlyForArrayImportsLikeReplaceAnalyzer() {
        val arrayImport = LegadoReplaceRuleCodec.decodeImport(
            """[{"id":51,"pattern":"valid","isRegex":true},{"id":52,"pattern":"(","isRegex":true}]"""
        )
        assertEquals(listOf(51L), arrayImport.map { it.scopeRule.id })

        val singleImport = LegadoReplaceRuleCodec.decodeImport(
            """{"id":53,"pattern":"(","isRegex":true}"""
        ).single()
        assertFalse(singleImport.isValid())

        assertFailsWith<IllegalArgumentException> {
            LegadoReplaceRuleCodec.decode("""{"id":54,"pattern":""}""")
        }
    }

    @Test
    fun coercesKnownFieldsLikePinnedGsonAdapters() {
        val rule = LegadoReplaceRuleCodec.decode(
            """{"id":"12","name":123,"pattern":true,"replacement":{"v":1},"isEnabled":"true","isRegex":"false","timeoutMillisecond":"500","order":3.8}"""
        ).single()

        assertEquals(12L, rule.scopeRule.id)
        assertEquals("123", rule.name)
        assertEquals("true", rule.pattern)
        assertEquals("{\"v\":1}", rule.replacement)
        assertTrue(rule.scopeRule.enabled)
        assertFalse(rule.isRegex)
        assertEquals(500L, rule.timeoutMillisecond)
        assertEquals(3, rule.scopeRule.order)
    }

    @Test
    fun decodesIdZeroForTheFileOwnerToAllocateAndPreservesNegativeIds() {
        val zero = LegadoReplaceRuleCodec.decode(
            """{"id":0,"pattern":"zero"}"""
        ).single()
        assertEquals(0L, zero.scopeRule.id)

        val negative = LegadoReplaceRuleCodec.decode(
            """{"id":-99,"pattern":"negative"}"""
        ).single()
        assertEquals(-99L, negative.scopeRule.id)
    }

    @Test
    fun createsCanonicalEditorRecordsWithAnUnallocatedId() {
        val fields = LegadoReplaceRuleEditorFields(
            name = "cleanup",
            group = "reader",
            pattern = "foo",
            replacement = "bar",
            scope = "Book%",
            excludeScope = "Book X",
            scopeTitle = false,
            scopeSource = false,
            scopeContent = true,
            enabled = true,
            isRegex = false,
            timeoutMillisecond = 1250L,
            order = 3,
        )
        val created = LegadoReplaceRuleCodec.createEditorRule(fields)
        assertEquals(0L, created.scopeRule.id)
        assertEquals("cleanup", created.name)
        assertEquals("Book%", created.scopeRule.scope)
        assertEquals(3, created.scopeRule.order)
    }

    @Test
    fun editorUpdatesKnownFieldsAndRetainsUnknownFieldsAndStableId() {
        val original = LegadoReplaceRuleCodec.decode(
            """{"id":77,"name":"old","pattern":"old","replacement":"x","isRegex":false,"futureField":{"keep":true},"legacyExtra":"retained"}"""
        ).single()
        val fields = LegadoReplaceRuleEditorFields(
            name = "new",
            group = "edited",
            pattern = "new-pattern",
            replacement = "new-value",
            scope = "Novel",
            excludeScope = "Novel X",
            scopeTitle = true,
            scopeSource = false,
            scopeContent = true,
            enabled = false,
            isRegex = true,
            timeoutMillisecond = 900L,
            order = 8,
        )
        val updated = LegadoReplaceRuleCodec.withEditorFields(original, fields)
        assertEquals(77L, updated.scopeRule.id)
        assertEquals("new", updated.name)
        assertEquals("edited", updated.group)
        assertEquals("new-pattern", updated.pattern)
        assertEquals("new-value", updated.replacement)
        assertEquals("Novel", updated.scopeRule.scope)
        assertEquals("Novel X", updated.scopeRule.excludeScope)
        assertTrue(updated.scopeRule.scopeTitle)
        assertFalse(updated.scopeRule.enabled)
        assertTrue(updated.isRegex)
        assertEquals(900L, updated.timeoutMillisecond)
        assertEquals(8, updated.scopeRule.order)
        assertTrue(updated.rawJson.contains("futureField"))
        assertTrue(updated.rawJson.contains("legacyExtra"))
        assertFalse(updated.rawJson.contains("replaceSummary"))
        assertFalse(updated.rawJson.contains("useTo"))
    }


}
