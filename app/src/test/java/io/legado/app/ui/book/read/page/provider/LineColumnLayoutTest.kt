package io.legado.app.ui.book.read.page.provider

import org.junit.Assert.assertEquals
import org.junit.Test

class LineColumnLayoutTest {

    @Test
    fun hangingWidthIsBoundedByTheActualIndentWidth() {
        assertEquals(
            9f,
            LineColumnLayout.hangingWidth(floatArrayOf(8f, 8f, 9f, 12f), 2, 8f),
            0f,
        )
        assertEquals(
            0f,
            LineColumnLayout.hangingWidth(floatArrayOf(8f, 8f, 17f), 2, 8f),
            0f,
        )
    }

    @Test
    fun naturalLayoutMovesOnlyTheFirstPostIndentPunctuationIntoIndent() {
        val columns = mutableListOf<Triple<Int, Float, Float>>()
        var bodyStart = -1f

        LineColumnLayout.natural(
            widths = listOf(10f, 10f, 12f, 8f),
            startX = 5f,
            hasIndent = true,
            indentLength = 2,
            hangingWidth = 12f,
            hangingPadding = 2f,
            onIndentWidth = { bodyStart = it },
            emit = { index, start, end, _ -> columns += Triple(index, start, end) },
        )

        assertEquals(
            listOf(
                Triple(0, 5f, 15f),
                Triple(1, 15f, 15f),
                Triple(2, 15f, 27f),
                Triple(3, 27f, 35f),
            ),
            columns,
        )
        assertEquals(15f, bodyStart, 0f)
    }

    @Test
    fun justifiedLayoutDistributesRemainingWidthAcrossGlyphGaps() {
        val columns = mutableListOf<Pair<Float, Float>>()
        var gap = -1f

        LineColumnLayout.justified(
            words = listOf("甲", "乙", "丙"),
            widths = listOf(10f, 10f, 10f),
            visibleWidth = 40f,
            desiredWidth = 30f,
            startX = 5f,
            onJustify = { _, value, isWordSpacing ->
                assertEquals(false, isWordSpacing)
                gap = value
            },
            emit = { _, start, end, _ -> columns += start to end },
        )

        assertEquals(5f, gap, 0f)
        assertEquals(listOf(5f to 20f, 20f to 35f, 35f to 45f), columns)
    }

    @Test
    fun justifiedLayoutUsesWordSpacingWhenThereAreMultipleSpaces() {
        val columns = mutableListOf<Pair<Float, Float>>()
        var isWordSpacing = false

        LineColumnLayout.justified(
            words = listOf("甲", " ", "乙", " "),
            widths = listOf(8f, 4f, 8f, 4f),
            visibleWidth = 40f,
            desiredWidth = 24f,
            startX = 0f,
            onJustify = { _, _, wordSpacing -> isWordSpacing = wordSpacing },
            emit = { _, start, end, _ -> columns += start to end },
        )

        assertEquals(true, isWordSpacing)
        assertEquals(40f, columns.last().second, 0f)
    }

    @Test
    fun justifiedFirstKeepsIndentAndHangingColumnKindsDistinct() {
        val kinds = mutableListOf<Int>()
        var bodyStart = -1f

        val firstBodyIndex = LineColumnLayout.justifiedFirst(
            words = listOf("　", "　", "，", "甲", "乙"),
            widths = listOf(10f, 10f, 10f, 10f, 10f),
            visibleWidth = 40f,
            desiredWidth = 40f,
            indentLength = 2,
            indentCharWidth = 10f,
            hangingWidth = 10f,
            onIndentWidth = { bodyStart = it },
            onJustify = { _, _, _ -> },
            emit = { _, _, _, kind -> kinds += kind },
        )

        assertEquals(3, firstBodyIndex)
        assertEquals(10f, bodyStart, 0f)
        assertEquals(
            listOf(
                LineColumnLayout.kindIndent,
                LineColumnLayout.kindIndent,
                LineColumnLayout.kindHanging,
                LineColumnLayout.kindText,
                LineColumnLayout.kindText,
            ),
            kinds,
        )
    }
}
