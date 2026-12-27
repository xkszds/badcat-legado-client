package io.legado.app.model.localBook

import io.legado.app.data.entities.BookChapter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class MobiFileChapterIdentityTest {
    @Test
    fun appendsUniqueChapterIndexesAndKeepsVolumeSkipAndNextUrlSemantics() {
        val chapters = arrayListOf(
            BookChapter(bookUrl = "local-book", index = 0, url = "0:front-matter"),
        )
        val volume = BookChapter(bookUrl = "local-book", title = "Part One", isVolume = true)
        val first = BookChapter(bookUrl = "local-book", title = "Chapter One")
        val second = BookChapter(bookUrl = "local-book", title = "Chapter Two")

        appendMobiTocChapter(chapters, volume, "text/chapter-one.xhtml")
        appendMobiTocChapter(chapters, first, "text/chapter-one.xhtml")
        appendMobiTocChapter(chapters, second, "text/chapter-two.xhtml")

        assertEquals(listOf(0, 1, 2, 3), chapters.map { it.index })
        assertEquals("skip:1:text/chapter-one.xhtml", volume.url)
        assertEquals("2:text/chapter-one.xhtml", first.url)
        assertEquals("3:text/chapter-two.xhtml", second.url)
        assertEquals(first.url, volume.getVariable("nextUrl"))
        assertEquals(second.url, first.getVariable("nextUrl"))
    }

    @Test
    fun kf8FinalChapterKeepsItsInitialSectionWhenThereIsNoNextPosition() {
        val result = resolveMobiKf8InitialSectionContent(
            hasValidNextPosition = false,
            fullSectionContent = { "first-section-and-rest" },
            boundedSectionContent = { "empty-range" },
        )

        assertEquals("first-section-and-rest", result)
    }

    @Test
    fun kf8UsesBoundedRangeWhenValidAndFallsBackWhenRangeFails() {
        val bounded = resolveMobiKf8InitialSectionContent(
            hasValidNextPosition = true,
            fullSectionContent = { "whole-section" },
            boundedSectionContent = { "bounded-section" },
        )
        val failed = resolveMobiKf8InitialSectionContent(
            hasValidNextPosition = true,
            fullSectionContent = { "whole-section" },
            boundedSectionContent = { throw IllegalArgumentException("invalid fragment range") },
        )

        assertEquals("bounded-section", bounded)
        assertEquals("whole-section", failed)
    }

    @Test
    fun productionKf8PathUsesTheGuardedInitialSectionResolver() {
        val root = generateSequence(File(requireNotNull(System.getProperty("user.dir"))).absoluteFile) {
            it.parentFile
        }.first { File(it, "app/src/main").isDirectory }
        val source = File(root, "app/src/main/java/io/legado/app/model/localBook/MobiFile.kt").readText()

        assertTrue(source.contains("resolveMobiKf8InitialSectionContent("))
        assertTrue(source.contains("hasValidNextPosition = nextPos != null"))
    }

    @Test
    fun bothMobiVariantsUseTheSharedIdentityAppender() {
        val root = generateSequence(File(requireNotNull(System.getProperty("user.dir"))).absoluteFile) {
            it.parentFile
        }.first { File(it, "app/src/main").isDirectory }
        val source = File(root, "app/src/main/java/io/legado/app/model/localBook/MobiFile.kt").readText()

        assertEquals(2, Regex("appendMobiTocChapter\\(chapterList, chapter, ref\\.href\\)")
            .findAll(source).count())
        assertTrue(source.contains("chapter.index = index"))
        assertTrue(source.contains("previous?.putVariable(\"nextUrl\", chapter.url)"))
    }
}
