package app.badcat.client

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderErrorDocumentTest {
    @Test
    fun escapesUntrustedErrorTextBeforeEmbeddingInHtml() {
        val html = ReaderErrorDocument.build("""<img src=x onerror="alert(1)"> & 'reader'""")
        assertTrue(html.contains("&lt;img"))
        assertTrue(html.contains("&quot;alert(1)&quot;"))
        assertTrue(html.contains("&amp;"))
        assertTrue(html.contains("&#39;reader&#39;"))
        assertFalse(html.contains("<img"))
        assertFalse(html.contains("onerror="))
    }

    @Test
    fun keepsPlainDiagnosticTextReadable() {
        val html = ReaderErrorDocument.build("章节加载失败，请点击重试")
        assertTrue(html.contains("章节加载失败，请点击重试"))
    }
}
