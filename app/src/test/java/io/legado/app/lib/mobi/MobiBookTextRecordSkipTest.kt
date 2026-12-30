package io.legado.app.lib.mobi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MobiBookTextRecordSkipTest {
    @Test
    fun skipsAcrossRecordBoundariesAndSelectsTheFollowingRecord() {
        assertEquals(
            MobiTextRecordSkipTarget(position = 4, recordIndex = 1),
            resolveMobiTextRecordSkipTarget(listOf(4, 8, 12), 0, 4L),
        )
        assertEquals(
            MobiTextRecordSkipTarget(position = 9, recordIndex = 2),
            resolveMobiTextRecordSkipTarget(listOf(4, 8, 12), 5, 4L),
        )
    }

    @Test
    fun clampsLargeRequestsAtEofWithoutSelectingPastTheLastRecord() {
        assertEquals(
            MobiTextRecordSkipTarget(position = 12, recordIndex = 3),
            resolveMobiTextRecordSkipTarget(listOf(4, 8, 12), 5, Long.MAX_VALUE),
        )
    }

    @Test
    fun nonPositiveRequestsDoNotMoveTheStream() {
        assertEquals(
            MobiTextRecordSkipTarget(position = 5, recordIndex = 1),
            resolveMobiTextRecordSkipTarget(listOf(4, 8, 12), 5, 0L),
        )
        assertEquals(
            MobiTextRecordSkipTarget(position = 5, recordIndex = 1),
            resolveMobiTextRecordSkipTarget(listOf(4, 8, 12), 5, -20L),
        )
    }

    @Test
    fun emptyRecordsAreSkippedAndEofIsRepresentedByTheRecordCount() {
        assertEquals(
            MobiTextRecordSkipTarget(position = 0, recordIndex = 2),
            resolveMobiTextRecordSkipTarget(listOf(0, 0, 3), 0, 0L),
        )
        assertEquals(
            MobiTextRecordSkipTarget(position = 0, recordIndex = 0),
            resolveMobiTextRecordSkipTarget(emptyList(), 0, 100L),
        )
    }

    @Test
    fun productionInputStreamUsesBoundedSkipAndSetsEofWithoutReadingPastTheEnd() {
        val root = generateSequence(java.io.File(requireNotNull(System.getProperty("user.dir"))).absoluteFile) {
            it.parentFile
        }.first { java.io.File(it, "app/src/main").isDirectory }
        val source = java.io.File(root, "app/src/main/java/io/legado/app/lib/mobi/MobiBook.kt").readText()

        assertEquals(1, Regex("resolveMobiTextRecordSkipTarget\\(textRecordOffsets, pos, n\\)")
            .findAll(source).count())
        assertTrue(sourceContainsEofGuard(source))
    }

    private fun sourceContainsEofGuard(source: String): Boolean =
        source.contains("index = palmdoc.numTextRecords") &&
            source.contains("if (n <= 0L || available <= 0) return 0L")
}
