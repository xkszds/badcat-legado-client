package app.badcat.client

import android.app.Application
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.nio.charset.StandardCharsets

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class BookmarkBackupCodecTest {

    private fun validRecord(): JSONObject {
        val digest = Base64.encodeToString(ByteArray(32) { it.toByte() }, Base64.URL_SAFE or Base64.NO_WRAP)
        val identity = "source-1\nhttps://book.example/book\nhttps://book.example/chapter\n4\nselection\n23\n$digest"
        val key = "chapter_bookmark_" + Base64.encodeToString(identity.toByteArray(StandardCharsets.UTF_8), Base64.URL_SAFE or Base64.NO_WRAP)
        return JSONObject().apply {
            put("bookmarkKey", key)
            put("time", 1700000000000L)
            put("bookName", "测试小说")
            put("bookAuthor", "作者")
            put("chapterIndex", 4)
            put("chapterPos", 23)
            put("chapterName", "第四章")
            put("bookText", "选中的文字")
            put("content", "书签备注")
            put("sourceId", "source-1")
            put("bookUrl", "https://book.example/book")
            put("chapterUrl", "https://book.example/chapter")
            put("positionUtf16", 23)
            put("nativePage", 2)
            put("scrollY", 0)
            put("viewportItem", "p:1:2")
            put("viewportOffset", 14)
        }
    }

    private fun backup(vararg records: JSONObject): ByteArray =
        JSONObject().put("schema", "badcat-bookmarks-v1")
            .put("bookmarks", JSONArray().apply { records.forEach { put(it) } })
            .toString().toByteArray(StandardCharsets.UTF_8)

    private fun parse(bytes: ByteArray): List<ImportedReaderBookmark> =
        BookmarkBackupCodec.parse(ByteArrayInputStream(bytes))

    @Test
    fun restoresStableSelectionIdentityAndEveryNativeAnchorField() {
        val imported = parse(backup(validRecord())).single()
        assertEquals("source-1", imported.sourceId)
        assertEquals("https://book.example/book", imported.bookUrl)
        assertEquals("https://book.example/chapter", imported.chapterUrl)
        assertEquals(4, imported.chapterIndex)
        assertEquals("测试小说", imported.bookName)
        assertEquals("作者", imported.bookAuthor)
        assertEquals("第四章", imported.chapterTitle)
        assertEquals("选中的文字", imported.selectedText)
        assertEquals("书签备注", imported.note)
        assertEquals(0, imported.scrollY)
        assertEquals(1700000000000L, imported.savedAt)
        assertEquals(23, imported.positionUtf16)
        assertEquals(2, imported.nativePage)
        assertEquals("p:1:2", imported.viewportItem)
        assertEquals(14, imported.viewportOffset)
        assertTrue(imported.key.startsWith("chapter_bookmark_"))
    }

    @Test
    fun acceptsLegacyThreeAndFourSegmentBookmarkKeys() {
        val record = validRecord()
        val threePart = "chapter_bookmark_" + Base64.encodeToString(
            "source-1\nhttps://book.example/book\nhttps://book.example/chapter".toByteArray(StandardCharsets.UTF_8),
            Base64.URL_SAFE or Base64.NO_WRAP
        )
        record.put("bookmarkKey", threePart).put("chapterIndex", 4)
        assertEquals(4, parse(backup(record)).single().chapterIndex)

        val fourPart = "chapter_bookmark_" + Base64.encodeToString(
            "source-1\nhttps://book.example/book\nhttps://book.example/chapter\n4".toByteArray(StandardCharsets.UTF_8),
            Base64.URL_SAFE or Base64.NO_WRAP
        )
        record.put("bookmarkKey", fourPart)
        assertEquals(4, parse(backup(record)).single().chapterIndex)
    }

    @Test
    fun rejectsDuplicateKeysAndIdentityMismatchAsWholeBackup() {
        val record = validRecord()
        assertTrue(runCatching { parse(backup(record, JSONObject(record.toString()))) }.isFailure)
        val mismatch = validRecord().put("sourceId", "different-source")
        assertTrue(runCatching { parse(backup(mismatch)) }.isFailure)
        val wrongAnchor = validRecord().put("positionUtf16", 24)
        assertTrue(runCatching { parse(backup(wrongAnchor)) }.isFailure)
    }

    @Test
    fun rejectsMalformedUtf8AndUnsupportedSchema() {
        assertTrue(runCatching { parse(byteArrayOf(0xC3.toByte(), 0x28)) }.isFailure)
        val wrongSchema = JSONObject().put("schema", "other").put("bookmarks", JSONArray())
        assertTrue(runCatching { parse(wrongSchema.toString().toByteArray(StandardCharsets.UTF_8)) }.isFailure)
    }

    @Test
    fun rejectsOversizedBackupBeforeJsonParsing() {
        assertTrue(runCatching {
            BookmarkBackupCodec.parse(ByteArrayInputStream(ByteArray(5 * 1024 * 1024 + 1)))
        }.isFailure)
    }
}
