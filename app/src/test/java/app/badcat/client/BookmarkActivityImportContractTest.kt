package app.badcat.client

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class BookmarkActivityImportContractTest {

    @Test
    fun managerImportsOwnJsonBackupThroughSafAndMergesByStableIdentity() {
        val source = File("src/main/java/app/badcat/client/BookmarkActivity.kt").readText()
        val codec = File("src/main/java/app/badcat/client/BookmarkBackupCodec.kt").readText()
        assertTrue(source.contains("text = \"导入\""))
        assertTrue(source.contains("Intent.ACTION_OPEN_DOCUMENT"))
        assertTrue(source.contains("IMPORT_JSON_REQUEST -> importBookmarks(uri)"))
        assertTrue(source.contains("contentResolver.openInputStream(uri)"))
        assertTrue(source.contains("input.use(BookmarkBackupCodec::parse)"))
        assertTrue(codec.contains("BOOKMARK_BACKUP_SCHEMA = \"badcat-bookmarks-v1\""))
        assertTrue(codec.contains("CodingErrorAction.REPORT"))
        assertTrue(codec.contains("MAX_IMPORT_BYTES = 5 * 1024 * 1024"))
        assertTrue(codec.contains("MAX_IMPORT_BOOKMARKS = 10_000"))
        assertTrue(codec.contains("Base64.URL_SAFE or Base64.NO_WRAP"))
        assertTrue(codec.contains("identity[0] != sourceId"))
        assertTrue(codec.contains("identity.size !in setOf(3, 4, 7)"))
        assertTrue(codec.contains("selectionDigest == null || selectionDigest.size != 32"))
        assertTrue(codec.contains("书签备份包含重复身份键"))
        assertTrue(source.contains("相同 bookmarkKey 的记录会被备份内容覆盖"))
        assertTrue(source.contains("editor.putInt(item.key, item.scrollY)"))
        assertTrue(source.contains("editor.putInt(item.key + \"_position_utf16\", item.positionUtf16)"))
        assertTrue(source.contains("editor.putString(item.key + \"_viewport_item\", item.viewportItem)"))
        assertTrue(source.contains("editor.apply()"))
        assertTrue(source.contains("refresh()"))
        assertFalse(source.contains("prefs.edit().clear()"))
    }
}
