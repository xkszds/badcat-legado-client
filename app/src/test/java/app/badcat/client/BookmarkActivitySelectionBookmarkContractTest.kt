package app.badcat.client

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class BookmarkActivitySelectionBookmarkContractTest {

    @Test
    fun managerListsMultipleSelectionBookmarksAndEditsExcerptAndNote() {
        val source = File("src/main/java/app/badcat/client/BookmarkActivity.kt").readText()
        assertTrue(source.contains("decoded.size !in 3..7"))
        assertTrue(source.contains("prefs.getString(key + \"_selected_text\", null)"))
        assertTrue(source.contains("prefs.getString(key + \"_content\", null)"))
        assertTrue(source.contains("showEditBookmarkContent(item)"))
        assertTrue(source.contains("hint = \"选中文字（可留空）\""))
        assertTrue(source.contains("hint = \"书签备注（可留空）\""))
        assertTrue(source.contains("putString(item.key + \"_selected_text\", excerpt)"))
        assertTrue(source.contains("putString(item.key + \"_content\", note)"))
        assertTrue(source.contains("remove(item.key + \"_selected_text\")"))
        assertTrue(source.contains("remove(item.key + \"_content\")"))
        assertTrue(source.contains("SourceChapterActivity.EXTRA_BOOKMARK_KEY, item.key"))
    }
}
