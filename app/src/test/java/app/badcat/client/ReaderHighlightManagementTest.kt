package app.badcat.client

import io.legado.app.help.HighlightStyle
import io.legado.app.utils.GSON
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.charset.StandardCharsets
import java.util.Base64

class ReaderHighlightManagementTest {
    private fun encoded(value: String) =
        Base64.getUrlEncoder().encodeToString(value.toByteArray(StandardCharsets.UTF_8))

    @Test
    fun legacyThreeAndFourFieldRecordsRemainReadableAndCanRecoverCurrentExcerpt() {
        val style = encoded(GSON.toJson(HighlightStyle(fill = 0x66FFEB3B)))
        val decoded = ReaderSelectionHighlightStore.decode(
            "1:5:$style\n2:7:$style:${encoded("note")}", "abcdefgh",
        )
        assertEquals(2, decoded.size)
        assertEquals("bcde", decoded[0].selectedText)
        assertNull(decoded[0].note)
        assertEquals("note", decoded[1].note)
        assertEquals("cdefg", decoded[1].selectedText)
    }

    @Test
    fun fifthFieldRoundTripsExcerptAndKeepsExactUtf16RangeAndNote() {
        val record = ReaderSelectionHighlightStore.Record(
            4, 9, HighlightStyle(fill = 0x6654D6A0, bold = true), "my note", "选中文字啊",
        )
        val decoded = ReaderSelectionHighlightStore.decode(
            ReaderSelectionHighlightStore.encode(listOf(record)),
        ).single()
        assertEquals(4, decoded.startUtf16)
        assertEquals(9, decoded.endUtf16)
        assertEquals(record.style.fill, decoded.style.fill)
        assertEquals("my note", decoded.note)
        assertEquals("选中文字啊", decoded.selectedText)
        val staleExcerpt = record.copy(selectedText = "oops")
        val recovered = ReaderSelectionHighlightStore.decode(
            ReaderSelectionHighlightStore.encode(listOf(staleExcerpt)), "0123456789",
        ).single()
        assertEquals("45678", recovered.selectedText)
    }

    @Test
    fun preferenceIdentityRoundTripsAndRejectsMalformedKeys() {
        val identity = ReaderSelectionHighlightStore.Identity("source", "book", "chapter", 12)
        val key = ReaderSelectionHighlightStore.preferenceKey(identity)
        assertEquals(identity, ReaderSelectionHighlightStore.parseIdentity(key))
        assertNull(ReaderSelectionHighlightStore.parseIdentity("chapter_bookmark_x"))
        assertNull(ReaderSelectionHighlightStore.parseIdentity("reader_selection_highlights_bad"))
        assertTrue(ReaderSelectionHighlightStore.metadataKey(key, "book_name").contains("book_name"))
    }

    @Test
    fun managerIsWiredToSharedStoreAndReaderJumpPath() {
        val source = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val manager = File("src/main/java/app/badcat/client/ReaderHighlightManagement.kt").readText()
        val manifest = File("src/main/AndroidManifest.xml").readText()
        assertTrue(source.contains("ReaderSelectionHighlightStore.decode(raw, bodyText)"))
        assertTrue(source.contains("takeIf { end <= it.length }?.substring(start, end)"))
        assertTrue(source.contains("needsExcerptBackfill"))
        assertTrue(source.contains("records.size == rawLines.size"))
        assertTrue(source.contains("ReaderHighlightActivity::class.java"))
        assertTrue(source.contains("applyPendingHighlightPositionIfReady()"))
        assertTrue(source.contains("pageReaderView.showLayoutPosition(mapped, 0)"))
        assertTrue(manager.contains("ReaderSelectionHighlightStore.PREFERENCE_PREFIX"))
        assertTrue(manager.contains("ReaderSelectionHighlightStore.encode(updated)"))
        assertTrue(manager.contains("EXTRA_HIGHLIGHT_POSITION_UTF16"))
        assertTrue(manifest.contains("ReaderHighlightActivity"))
    }
}
