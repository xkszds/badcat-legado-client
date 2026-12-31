package io.legado.app.model.localBook

import io.legado.app.data.entities.BookChapter
import io.legado.app.help.RuleBigDataHelp
import androidx.test.core.app.ApplicationProvider
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class MobiFileChapterIdentityTest {
    @Test
    fun appendsUniqueChapterIndexesAndKeepsVolumeSkipAndNextUrlSemantics() {
        RuleBigDataHelp.install(ApplicationProvider.getApplicationContext())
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
    fun kf6ChaptersSharingOneSectionAreSlicedAtTheirOwnTocPositions() {
        val first = resolveMobiKf6SectionSlice(
            sectionStart = 100,
            sectionTextLength = 80,
            chapterFilePosition = 110,
            nextChapterFilePosition = 145,
            currentSectionIndex = 2,
            nextChapterSectionIndex = 2,
        )
        val second = resolveMobiKf6SectionSlice(
            sectionStart = 100,
            sectionTextLength = 80,
            chapterFilePosition = 145,
            nextChapterFilePosition = null,
            currentSectionIndex = 2,
            nextChapterSectionIndex = null,
        )

        assertEquals(10, first?.startOffset)
        assertEquals(45, first?.endOffset)
        assertEquals(true, first?.endsAtNextChapter)
        assertEquals(45, second?.startOffset)
        assertEquals(80, second?.endOffset)
        assertEquals(false, second?.endsAtNextChapter)
    }

    @Test
    fun kf6StopsBeforeTheNextChapterEvenWhenItStartsInAnotherSection() {
        val slice = resolveMobiKf6SectionSlice(
            sectionStart = 100,
            sectionTextLength = 80,
            chapterFilePosition = 110,
            nextChapterFilePosition = 220,
            currentSectionIndex = 2,
            nextChapterSectionIndex = 3,
        )

        assertEquals(10, slice?.startOffset)
        assertEquals(80, slice?.endOffset)
        assertEquals(false, slice?.endsAtNextChapter)
    }

    @Test
    fun kf6RejectsChapterPositionsOutsideTheResolvedSection() {
        assertEquals(null, resolveMobiKf6SectionSlice(
            sectionStart = 100,
            sectionTextLength = 80,
            chapterFilePosition = 181,
            nextChapterFilePosition = null,
            currentSectionIndex = 2,
            nextChapterSectionIndex = null,
        ))
    }

    @Test
    fun productionKf6PathUsesTocBoundarySlicingAndStopsAtNextSection() {
        val root = generateSequence(File(requireNotNull(System.getProperty("user.dir"))).absoluteFile) {
            it.parentFile
        }.first { File(it, "app/src/main").isDirectory }
        val source = File(root, "app/src/main/java/io/legado/app/model/localBook/MobiFile.kt").readText()

        assertTrue(source.contains("resolveMobiKf6SectionSlice("))
        assertTrue(source.contains("nextChapterSection?.index == section.index"))
        assertTrue(source.contains("firstSectionText.substring(firstSectionSlice.startOffset"))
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
