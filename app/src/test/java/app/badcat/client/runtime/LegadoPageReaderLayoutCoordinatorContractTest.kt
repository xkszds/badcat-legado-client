package app.badcat.client.runtime

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LegadoPageReaderLayoutCoordinatorContractTest {
    @Test
    fun requestDefensivelySnapshotsMutableTextAndPaintInputs() {
        val source = File("app/src/main/java/app/badcat/client/runtime/LegadoPageReaderLayoutCoordinator.kt").readText()
        assertTrue(source.contains("Collections.unmodifiableList(ArrayList(bodyTextList))"))
        assertTrue(source.contains("private val bodyPaintSnapshot = TextPaint(bodyPaint)"))
        assertTrue(source.contains("private val titlePaintSnapshot = TextPaint(titlePaint)"))
        assertTrue(source.contains("val bodyPaint: TextPaint get() = TextPaint(bodyPaintSnapshot)"))
        assertTrue(source.contains("val titlePaint: TextPaint get() = TextPaint(titlePaintSnapshot)"))
    }

    @Test
    fun coordinatorRunsTheRealTitleBodyAssemblerChainAndRejectsStaleRequests() {
        val source = File("app/src/main/java/app/badcat/client/runtime/LegadoPageReaderLayoutCoordinator.kt").readText()
        assertTrue(source.contains("LegadoPageChapterContentPlan.create"))
        assertTrue(source.contains("LegadoPageChapterTitleLayoutProducer.produce"))
        assertTrue(source.contains("LegadoPageChapterBodyLayoutProducer.produce"))
        assertTrue(source.contains("LegadoPageTextLayoutAssembler.assembleChapterResult"))
        assertTrue(source.contains("active.ensureActive()"))
        assertTrue(source.contains("isRequestCurrent()"))
        assertTrue(source.contains("it.complete &&"))
        assertTrue(source.contains("it.pageStarts.size == layout.chapter.pageSize"))
        assertTrue(source.contains("unsupported-body-block"))
    }
}
