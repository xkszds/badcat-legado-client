package app.badcat.client.runtime

import java.io.File
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BadcatWapReaderActivityContractTest {
    @Test
    fun wapReaderUsesEphemeralLegadoModelsAndExistingCanvasPipeline() {
        val source = projectFile("src/main/java/app/badcat/client/BadcatWapReaderActivity.kt").readText()
        assertTrue(source.contains("LegadoPageLayoutModels("))
        assertTrue(source.contains("LegadoPageLayoutInputResolver.resolve("))
        assertTrue(source.contains("LegadoPageReaderLayoutCoordinator.layout("))
        assertTrue(source.contains("pageReaderView.submitChapter("))
        assertTrue(source.contains("getSharedPreferences(\"badcat_reading_progress\", MODE_PRIVATE)"))
        assertTrue(source.contains("readerPreferences.getFloat(\"reader_text_size\", 18f).coerceIn(14f, 32f)"))
        assertTrue(source.contains("readerPreferences.getFloat(\"reader_line_spacing\", 1.15f).coerceIn(1.0f, 2.0f)"))
        assertTrue(source.contains("lineSpacingMultiplier = lineSpacingMultiplier"))
        assertTrue(source.contains("imageSourceForUrl = { imageUrl ->"))
        assertTrue(source.contains("imageRequestSource(activeModels.source, imageUrl)"))
        assertTrue(source.contains("ImageProvider.cacheImage(activeModels.book, source, requestSource)"))
        assertFalse(source.contains("val textSizeSp = 18f"))
        assertTrue(source.contains("BadcatWapPageSessionRegistry.getChapterContent"))
        assertTrue(source.contains("sourceMap.sourceToLayout(htmlOffset)"))
        assertFalse(source.contains("appDb."))
        assertFalse(source.contains("SourceHelp.getSource"))
        assertFalse(source.contains("SourceBookActivity"))
        assertFalse(source.contains("android.webkit.WebView"))
    }

    @Test
    fun parsedWapChapterHandsOffToCanvasAndManifestRegistersTheHost() {
        val browser = projectFile("src/main/java/io/legado/app/ui/browser/WebViewActivity.kt").readText()
        val manifest = projectFile("src/main/AndroidManifest.xml").readText()
        assertTrue(browser.contains("BadcatWapReaderActivity.EXTRA_DETAIL_URL"))
        assertTrue(browser.contains("BadcatWapReaderActivity.EXTRA_CHAPTER_URL"))
        assertTrue(browser.contains("startActivity(Intent(this@WebViewActivity, BadcatWapReaderActivity::class.java)"))
        assertTrue(manifest.contains("app.badcat.client.BadcatWapReaderActivity"))
    }

    private fun projectFile(path: String): File {
        val primary = File(path)
        return if (primary.isFile) primary else File("app/$path")
    }
}
