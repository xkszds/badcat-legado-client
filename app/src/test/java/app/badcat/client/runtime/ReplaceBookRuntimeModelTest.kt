package app.badcat.client.runtime

import com.google.gson.Gson
import io.legado.app.constant.BookType
import io.legado.app.data.entities.ReplaceBook
import org.junit.Assert.assertEquals
import org.junit.Test

class ReplaceBookRuntimeModelTest {

    @Test
    fun pinnedDefaultsAndAllProjectionFieldsRoundTrip() {
        val defaults = ReplaceBook()
        assertEquals(BookType.text, defaults.type)
        assertEquals("", defaults.bookUrl)
        assertEquals("", defaults.tocUrl)
        assertEquals(0, defaults.originOrder)

        val original = ReplaceBook(
            bookUrl = "https://example.test/book/1",
            origin = "https://example.test/source",
            originName = "source",
            type = BookType.audio,
            name = "title",
            author = "author",
            kind = "kind",
            coverUrl = "https://example.test/cover.jpg",
            intro = "intro",
            wordCount = "12万字",
            latestChapterTitle = "chapter 12",
            tocUrl = "https://example.test/toc",
            originOrder = 17,
        )

        assertEquals(original, Gson().fromJson(Gson().toJson(original), ReplaceBook::class.java))
    }
}
