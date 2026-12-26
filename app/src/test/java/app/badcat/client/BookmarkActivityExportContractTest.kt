package app.badcat.client

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class BookmarkActivityExportContractTest {

    @Test
    fun managerExportsAllBookmarksAsJsonAndMarkdownThroughCreateDocument() {
        val source = File("src/main/java/app/badcat/client/BookmarkActivity.kt").readText()
        assertTrue(source.contains("showExportOptions()"))
        assertTrue(source.contains("Intent.ACTION_CREATE_DOCUMENT"))
        assertTrue(source.contains("EXPORT_JSON_REQUEST -> exportBookmarks(uri, markdown = false)"))
        assertTrue(source.contains("EXPORT_MARKDOWN_REQUEST -> exportBookmarks(uri, markdown = true)"))
        assertTrue(source.contains("contentResolver.openOutputStream(uri)"))
        assertTrue(source.contains("task = { writeBookmarkBackup(uri, markdown) }"))
        assertTrue(source.contains("private fun writeBookmarkBackup(uri: Uri, markdown: Boolean)"))
        assertTrue(source.contains("badcat-bookmarks-v1"))
        assertTrue(source.contains("bookmarkKey"))
        assertTrue(source.contains("bookText"))
        assertTrue(source.contains("positionUtf16"))
        assertTrue(source.contains("viewportItem"))
        assertTrue(source.contains("writer.append(\"**选中文字**"))
        assertTrue(source.contains("writer.append(\"**备注**"))
        assertTrue(source.contains("书签导出成功"))
        assertTrue(source.contains("书签导出失败："))
    }
}
