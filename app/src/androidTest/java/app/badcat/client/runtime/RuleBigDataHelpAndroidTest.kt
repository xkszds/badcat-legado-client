package app.badcat.client.runtime

import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import io.legado.app.data.entities.BaseBook
import io.legado.app.data.entities.BaseRssArticle
import io.legado.app.help.RuleBigDataHelp
import io.legado.app.modelruntime.host.RuleBigDataStoreProvider
import io.legado.app.utils.GSON
import io.legado.app.utils.fromJsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class RuleBigDataHelpAndroidTest {

    private class TestBook(override var bookUrl: String) : BaseBook {
        override var name: String = "test"
        override var author: String = "author"
        override var kind: String? = null
        override var wordCount: String? = null
        override var variable: String? = null
        override var infoHtml: String? = null
        override var tocHtml: String? = null
        override val variableMap: HashMap<String, String> by lazy {
            GSON.fromJsonObject<HashMap<String, String>>(variable).getOrNull() ?: hashMapOf()
        }
    }

    private class TestRssArticle(
        override var origin: String,
        override var link: String,
    ) : BaseRssArticle {
        override var variable: String? = null
        override val variableMap: HashMap<String, String> by lazy {
            GSON.fromJsonObject<HashMap<String, String>>(variable).getOrNull() ?: hashMapOf()
        }
    }

    @Test
    fun bookChapterAndRssVariablesRoundTripAndDelete() {
        val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
        RuleBigDataHelp.install(context)
        val bookUrl = "https://rule-data.example/${UUID.randomUUID()}"
        val chapterUrl = "https://rule-data.example/chapter/${UUID.randomUUID()}"

        RuleBigDataHelp.putBookVariable(bookUrl, "large", "book-value")
        assertEquals("book-value", RuleBigDataHelp.getBookVariable(bookUrl, "large"))
        assertTrue(RuleBigDataHelp.hasBookVariable(bookUrl, "large"))
        RuleBigDataHelp.putBookVariable(bookUrl, "large", null)
        assertNull(RuleBigDataHelp.getBookVariable(bookUrl, "large"))
        assertFalse(RuleBigDataHelp.hasBookVariable(bookUrl, "large"))

        val chapterStore = RuleBigDataStoreProvider.requireStore()
        chapterStore.putChapterVariable(bookUrl, chapterUrl, "chapter", "chapter-value")
        assertEquals("chapter-value", chapterStore.getChapterVariable(bookUrl, chapterUrl, "chapter"))
        assertEquals("chapter-value", RuleBigDataHelp.getChapterVariable(bookUrl, chapterUrl, "chapter"))
        RuleBigDataHelp.putChapterVariable(bookUrl, chapterUrl, "danmaku", "danmaku-value")
        assertNotNull(RuleBigDataHelp.getDanmakuFile(bookUrl, chapterUrl))
        chapterStore.putChapterVariable(bookUrl, chapterUrl, "chapter", null)
        assertNull(chapterStore.getChapterVariable(bookUrl, chapterUrl, "chapter"))

        val origin = "https://rss.example/${UUID.randomUUID()}"
        val link = "https://rss.example/item/${UUID.randomUUID()}"
        RuleBigDataHelp.putRssVariable(origin, link, "custom", "rss-value")
        assertEquals("rss-value", RuleBigDataHelp.getRssVariable(origin, link, "custom"))
        RuleBigDataHelp.putRssVariable(origin, link, "custom", null)
        assertNull(RuleBigDataHelp.getRssVariable(origin, link, "custom"))

        val rssArticle = TestRssArticle(origin, link)
        val largeRssValue = "r".repeat(10_000)
        assertTrue(rssArticle.putVariable("custom", largeRssValue))
        assertEquals(largeRssValue, rssArticle.getVariable("custom"))
        assertTrue(rssArticle.putVariable("custom", null))
        assertEquals("", rssArticle.getVariable("custom"))

        val book = TestBook("https://rule-data.example/base-book/${UUID.randomUUID()}")
        val largeValue = "v".repeat(10_000)
        book.putVariable("large", largeValue)
        assertEquals(largeValue, book.getVariable("large"))
    }
}
