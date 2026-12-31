package app.badcat.client

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ReaderImagePreviewContractTest {
    @Test
    fun chapterImagePreviewCarriesAltTextIntoPhotoViewAccessibilityLabel() {
        val preview = File("src/main/java/app/badcat/client/ReaderImagePreview.kt").readText()
        val activity = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        assertTrue(preview.contains("imageDescription: String? = null"))
        assertTrue(preview.contains("val accessibleImageDescription = imageDescription?.takeIf(String::isNotEmpty)"))
        assertFalse(preview.contains("imageDescription?.trim()"))
        assertTrue(preview.contains("url.isEmpty()"))
        assertFalse(preview.contains("url.isBlank()"))
        assertTrue(preview.contains("\"章节图片预览：\\\$it，点击关闭\""))
        assertTrue(preview.contains("?: \"章节图片预览，点击关闭\""))
        assertEquals(
            2,
            Regex("""ReaderImagePreview\.show\(\s*this@SourceChapterActivity,\s*imageUrl,\s*sourceId,\s*column\.altText""")
                .findAll(activity).count(),
        )
    }
}
