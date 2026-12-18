package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertFailsWith

class LegadoElementIndexTest {

    private val items = listOf("a", "b", "c", "d", "e")

    @Test
    fun supportsLegacySinglePositiveAndNegativeIndexes() {
        val positive = LegadoElementIndex.parse("li.item.1")!!
        val negative = LegadoElementIndex.parse("li.item.-1")!!
        assertEquals(listOf("b"), LegadoElementIndex.apply(items, positive))
        assertEquals(listOf("e"), LegadoElementIndex.apply(items, negative))
    }

    @Test
    fun supportsBracketIndexListsAndRanges() {
        val parsed = LegadoElementIndex.parse("li.item[0, 2:4, -1]")!!
        assertEquals(listOf("a", "c", "d", "e"), LegadoElementIndex.apply(items, parsed))
    }

    @Test
    fun supportsLegacyColonSeparatedIndexListsAndExclusion() {
        val range = LegadoElementIndex.parse("li.item.1:4:2")!!
        val exclusion = LegadoElementIndex.parse("li.item!1:3")!!
        // Upstream ElementsSingle treats ':' as a list separator in the
        // legacy dot/bang syntax. Ranges use the bracket form above.
        assertEquals(listOf("b", "e", "c"), LegadoElementIndex.apply(items, range))
        assertEquals(listOf("a", "c", "e"), LegadoElementIndex.apply(items, exclusion))
    }

    @Test
    fun indexSuffixWhitespaceMatchesUpstreamAsciiOnlyTrimming() {
        assertNull(LegadoElementIndex.parse("li.item[1]\u00A0"))
        assertNull(LegadoElementIndex.parse("li.item[0,\u00A02]"))
        assertNull(LegadoElementIndex.parse("li.item.1\u00A0"))
        assertNull(LegadoElementIndex.parse("li.item[0,\t2]"))

        val asciiSpaces = LegadoElementIndex.parse("li.item[0, 2]")!!
        assertEquals(listOf("a", "c"), LegadoElementIndex.apply(items, asciiSpaces))
    }

    @Test
    fun bracketExclusionAllowsOnlyAsciiSpacesBeforeTheMarker() {
        val spaced = LegadoElementIndex.parse("li.item[ ! 0, 2 ]")!!
        assertEquals(listOf("b", "d", "e"), LegadoElementIndex.apply(items, spaced))
    }

    @Test
    fun indexIntegersUseUpstreamAsciiDigitsAndOverflowBehavior() {
        assertNull(LegadoElementIndex.parse("li.item.+1"))
        assertFailsWith<NumberFormatException> {
            LegadoElementIndex.parse("li.item.2147483648")
        }
        assertFailsWith<NumberFormatException> {
            LegadoElementIndex.parse("li.item[2147483648]")
        }
        // Upstream parses the positive magnitude before applying the sign.
        assertFailsWith<NumberFormatException> {
            LegadoElementIndex.parse("li.item.-2147483648")
        }
        assertFailsWith<NumberFormatException> {
            LegadoElementIndex.parse("li.item[-2147483648]")
        }
    }

    @Test
    fun indexNegativeMarkerMatchesUpstreamReverseScanner() {
        val expressions = listOf(
            "li.item.1-",
            "li.item.--1",
            "li.item[1-]",
            "li.item[--1]",
        )
        expressions.forEach { expression ->
            val parsed = LegadoElementIndex.parse(expression)!!
            assertEquals(listOf("e"), LegadoElementIndex.apply(items, parsed), expression)
        }
    }

    @Test
    fun supportsReverseRangesAndOutOfRangeClamping() {
        val reverse = LegadoElementIndex.parse("li.item[4:1]")!!
        val clamped = LegadoElementIndex.parse("li.item[0:99]")!!
        assertEquals(listOf("e", "d", "c", "b"), LegadoElementIndex.apply(items, reverse))
        assertEquals(items, LegadoElementIndex.apply(items, clamped))
    }

    @Test
    fun leavesOrdinaryCssClassPseudoClassAndAttributeSelectorsUntouched() {
        assertNull(LegadoElementIndex.parse("div.book"))
        assertNull(LegadoElementIndex.parse("li:first-child"))
        assertNull(LegadoElementIndex.parse("a[href]"))
        assertNull(LegadoElementIndex.parse("div[data-index='1']"))
    }

    @Test
    fun rejectsMalformedIndexSuffixes() {
        assertNull(LegadoElementIndex.parse("li.item[]"))
        assertNull(LegadoElementIndex.parse("li.item[1:2:3:4]"))
    }

    @Test
    fun zeroStepMatchesUpstreamSingleStartIndexBehavior() {
        val parsed = LegadoElementIndex.parse("li.item[1:2:0]")!!
        assertEquals(listOf("b"), LegadoElementIndex.apply(items, parsed))
    }

    @Test
    fun supportsBracketExclusionAndLegadoReverseSentinel() {
        val excluded = LegadoElementIndex.parse("li.item[!0, -1]")!!
        val reversed = LegadoElementIndex.parse("li.item[-1:0]")!!
        assertEquals(listOf("b", "c", "d"), LegadoElementIndex.apply(items, excluded))
        assertEquals(listOf("e", "d", "c", "b", "a"), LegadoElementIndex.apply(items, reversed))
    }

    @Test
    fun appliesLegadoNegativeStepNormalization() {
        val parsed = LegadoElementIndex.parse("li.item[0:4:-1]")!!
        assertEquals(listOf("a", "e"), LegadoElementIndex.apply(items, parsed))
    }


    @Test
    fun supportsIndexOnlySelectorsAgainstRootChildren() {
        val dot = LegadoElementIndex.parse(".0")!!
        val bracket = LegadoElementIndex.parse("[0]")!!
        val bang = LegadoElementIndex.parse("!0")!!

        assertEquals("", dot.selector)
        assertEquals("", bracket.selector)
        assertEquals("", bang.selector)
        assertEquals(listOf("a"), LegadoElementIndex.apply(items, dot))
        assertEquals(listOf("a"), LegadoElementIndex.apply(items, bracket))
        assertEquals(listOf("b", "c", "d", "e"), LegadoElementIndex.apply(items, bang))
    }

}
