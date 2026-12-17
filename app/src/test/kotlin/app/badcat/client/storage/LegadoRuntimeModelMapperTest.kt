package app.badcat.client.storage

import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.time.LocalDate

class LegadoRuntimeModelMapperTest {
    @Test
    fun bookRuntimeMapperPreservesEveryPersistedFieldAndNestedReadConfig() {
        val original = Book(
            bookUrl = "runtime-book", tocUrl = "https://example.test/toc",
            origin = "source://runtime", originName = "Runtime source",
            name = "Runtime novel", author = "Author", kind = "Fantasy",
            customTag = "tag", coverUrl = "cover", customCoverUrl = "custom-cover",
            intro = "intro", customIntro = "custom-intro", charset = "GBK",
            type = 40, group = 9L, latestChapterTitle = "latest",
            latestChapterTime = 101L, lastCheckTime = 102L, lastCheckCount = 3,
            totalChapterNum = 88, durChapterTitle = "current", durChapterIndex = 7,
            durVolumeIndex = 2, chapterInVolumeIndex = 4, durChapterPos = 55,
            durChapterTime = 103L, wordCount = "10万字", canUpdate = false,
            order = 6, originOrder = 8, variable = """{"v":"value"}""",
            readConfig = Book.ReadConfig(
                reverseToc = true, reverseTocDisplay = true, tocExpanded = false,
                pageAnim = 3, reSegment = true, imageStyle = "FULL",
                useReplaceRule = false, delTag = 6L, ttsEngine = "engine",
                splitLongChapter = false, readSimulating = true,
                startDate = LocalDate.of(2026, 12, 1), startChapter = 5,
                dailyChapters = 4, openCredits = 11, closeCredits = 12,
                playMode = 2, playSpeed = 1.25f, useGlobalAudioSkip = true,
                manualReplaceRuleIds = listOf(4L, 9L),
                paragraphAnchor = Book.ParagraphAnchor("chapter", "item", 17),
            ),
            syncTime = 104L, persistedCoverUrl = "persisted-cover",
        )
        val wireSnapshot = """{"bookUrl":"runtime-book","futureField":{"keep":true}}"""
        val projection = original.toLegadoBook(wireSnapshot)
        val restored = projection.toRuntimeBook()

        assertEquals(original.bookUrl, restored.bookUrl)
        assertEquals(original.tocUrl, restored.tocUrl)
        assertEquals(original.origin, restored.origin)
        assertEquals(original.originName, restored.originName)
        assertEquals(original.name, restored.name)
        assertEquals(original.author, restored.author)
        assertEquals(original.kind, restored.kind)
        assertEquals(original.customTag, restored.customTag)
        assertEquals(original.coverUrl, restored.coverUrl)
        assertEquals(original.customCoverUrl, restored.customCoverUrl)
        assertEquals(original.intro, restored.intro)
        assertEquals(original.customIntro, restored.customIntro)
        assertEquals(original.charset, restored.charset)
        assertEquals(original.type, restored.type)
        assertEquals(original.group, restored.group)
        assertEquals(original.latestChapterTitle, restored.latestChapterTitle)
        assertEquals(original.latestChapterTime, restored.latestChapterTime)
        assertEquals(original.lastCheckTime, restored.lastCheckTime)
        assertEquals(original.lastCheckCount, restored.lastCheckCount)
        assertEquals(original.totalChapterNum, restored.totalChapterNum)
        assertEquals(original.durChapterTitle, restored.durChapterTitle)
        assertEquals(original.durChapterIndex, restored.durChapterIndex)
        assertEquals(original.durVolumeIndex, restored.durVolumeIndex)
        assertEquals(original.chapterInVolumeIndex, restored.chapterInVolumeIndex)
        assertEquals(original.durChapterPos, restored.durChapterPos)
        assertEquals(original.durChapterTime, restored.durChapterTime)
        assertEquals(original.wordCount, restored.wordCount)
        assertEquals(original.canUpdate, restored.canUpdate)
        assertEquals(original.order, restored.order)
        assertEquals(original.originOrder, restored.originOrder)
        assertEquals(original.variable, restored.variable)
        assertEquals(original.readConfig, restored.readConfig)
        assertEquals(original.syncTime, restored.syncTime)
        assertEquals(original.persistedCoverUrl, restored.persistedCoverUrl)
        assertEquals(wireSnapshot, projection.rawJson)
        assertNotNull(restored.variableMap)
    }

    @Test
    fun bookChapterRuntimeMapperPreservesAllPersistedFields() {
        val original = BookChapter(
            url = "chapter-url", title = "Chapter title", isVolume = true,
            baseUrl = "https://example.test/", bookUrl = "runtime-book", index = 13,
            isVip = true, isPay = false, resourceUrl = "audio", tag = "tag",
            wordCount = "1234", start = 10L, end = 20L, startFragmentId = "start",
            endFragmentId = "end", variable = """{"k":"v"}""", imgUrl = "image",
        )
        val raw = """{"url":"chapter-url","bookUrl":"runtime-book","futureField":"preserve"}"""
        val projection = original.toLegadoBookChapter(raw)
        val restored = projection.toRuntimeBookChapter()

        assertEquals(original.url, restored.url)
        assertEquals(original.title, restored.title)
        assertEquals(original.isVolume, restored.isVolume)
        assertEquals(original.baseUrl, restored.baseUrl)
        assertEquals(original.bookUrl, restored.bookUrl)
        assertEquals(original.index, restored.index)
        assertEquals(original.isVip, restored.isVip)
        assertEquals(original.isPay, restored.isPay)
        assertEquals(original.resourceUrl, restored.resourceUrl)
        assertEquals(original.tag, restored.tag)
        assertEquals(original.wordCount, restored.wordCount)
        assertEquals(original.start, restored.start)
        assertEquals(original.end, restored.end)
        assertEquals(original.startFragmentId, restored.startFragmentId)
        assertEquals(original.endFragmentId, restored.endFragmentId)
        assertEquals(original.variable, restored.variable)
        assertEquals(original.imgUrl, restored.imgUrl)
        assertEquals(raw, projection.rawJson)
    }
}
