package app.badcat.client

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class BookmarkActivitySelectionBookmarkContractTest {

    @Test
    fun managerListsMultipleSelectionBookmarksAndEditsExcerptAndNote() {
        val source = File("src/main/java/app/badcat/client/BookmarkActivity.kt").readText()
        assertTrue(source.contains("decoded.size !in 3..7"))
        val emptyState = source.substringAfter("text = \"还没有书签").substringBefore("\"")
        assertTrue(emptyState.startsWith("\\n在小说阅读页面"))
        assertFalse(emptyState.startsWith("\\\\n在小说阅读页面"))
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
    @Test
    fun deletingBookmarkRemovesItsAuthorAndAllOwnedMetadata() {
        val source = File("src/main/java/app/badcat/client/BookmarkActivity.kt").readText()
        val delete = source.substringAfter("addView(action(\"删除\") {")
            .substringBefore("addView(actions)")
        assertTrue(delete.contains(".remove(\"chapter_bookmark_author_\" + raw)"))
        assertTrue(delete.contains(".remove(item.key + \"_selected_text\")"))
        assertTrue(delete.contains(".remove(item.key + \"_content\")"))
        assertTrue(delete.contains(".remove(item.key + \"_position_utf16\")"))
        assertTrue(delete.contains(".remove(item.key + \"_viewport_offset\")"))
    }
    @Test
    fun bookmarkManagerLoadsAndDisplaysLargeListsOffMainThreadInPages() {
        val source = File("src/main/java/app/badcat/client/BookmarkActivity.kt").readText()
        val refresh = source.substringAfter("private fun refresh()")
            .substringBefore("private fun renderBookmarkList")
        val render = source.substringAfter("private fun renderBookmarkList")
            .substringBefore("private fun showEditBookmarkContent")
        assertTrue(refresh.contains("bookmarkIoExecutor.submit"))
        assertTrue(refresh.contains("mainHandler.post"))
        assertTrue(refresh.contains("generation != bookmarkListGeneration"))
        assertTrue(render.contains("items.subList(start, end)"))
        assertTrue(render.contains("BOOKMARK_PAGE_SIZE"))
        assertTrue(render.contains("上一页"))
        assertTrue(render.contains("下一页"))
        assertTrue(source.contains("bookmarkListTask?.cancel(true)"))
    }
}
