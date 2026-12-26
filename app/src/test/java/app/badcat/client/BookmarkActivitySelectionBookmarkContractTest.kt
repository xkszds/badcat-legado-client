package app.badcat.client

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class BookmarkActivitySelectionBookmarkContractTest {

    @Test
    fun managerListsMultipleSelectionBookmarksAndSupportsNotes() {
        val source = File("src/main/java/app/badcat/client/BookmarkActivity.kt").readText()
        assertTrue(source.contains("decoded.size !in 3..7"))
        assertTrue(source.contains("prefs.getString(key + \"_selected_text\", null)"))
        assertTrue(source.contains("prefs.getString(key + \"_content\", null)"))
        assertTrue(source.contains("showEditBookmarkNote(item)"))
        assertTrue(source.contains("putString(item.key + \"_content\", note)"))
        assertTrue(source.contains("remove(item.key + \"_content\")"))
        assertTrue(source.contains("SourceChapterActivity.EXTRA_BOOKMARK_KEY, item.key"))
    }
}
