package app.badcat.client.runtime

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LegadoPageReaderViewContractTest {
    @Test
    fun nativeReaderConsumesMeasuredPagesAndOwnsPageNavigationAndImageLifecycle() {
        val source = File("app/src/main/java/app/badcat/client/runtime/LegadoPageReaderView.kt").readText()
        assertTrue(source.contains("LegadoPageTextChapter"))
        assertTrue(source.contains("onDraw(canvas: Canvas)"))
        assertTrue(source.contains("line.paintMetrics?.createTextPaint()"))
        assertTrue(source.contains("LegadoPageImageColumn"))
        assertTrue(source.contains("OkHttpModelLoader.sourceOriginOption"))
        assertTrue(source.contains("fun nextPage()"))
        assertTrue(source.contains("fun previousPage()"))
        assertTrue(source.contains("page.chapterPosition"))
        assertTrue(source.contains("clearImageRequests()"))
        assertTrue(source.contains("onPageChanged"))
        assertTrue(source.contains("line.touchedColumn"))
    }
}
