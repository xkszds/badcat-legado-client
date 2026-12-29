package app.badcat.client

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ReadAloudFacadeContractTest {
    @Test
    fun readerToolsExposeTheForegroundReadAloudControls() {
        val reader = projectFile("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        assertTrue(reader.contains("\"朗读控制\""))
        assertTrue(reader.contains("ReadAloud.play(this, readAloudSessionId, snapshot.progressUtf16)"))
        assertTrue(reader.contains("ReadAloud.pause(this)"))
        assertTrue(reader.contains("ReadAloud.resume(this)"))
        assertTrue(reader.contains("ReadAloud.prevParagraph(this)"))
        assertTrue(reader.contains("ReadAloud.nextParagraph(this)"))
        assertTrue(reader.contains("ReadAloud.prevChapter(this)"))
        assertTrue(reader.contains("ReadAloud.nextChapter(this)"))
        assertTrue(reader.contains("if (ReadAloud.isPlaying)"))
        assertTrue(reader.contains("ReadAloud.stop(this)"))
        assertTrue(reader.contains("readAloudSession.updateSnapshot(snapshot)"))
    }

    @Test
    fun facadeRoutesEveryControlToTheSinglePlaybackService() {
        val facade = projectFile("src/main/java/io/legado/app/model/ReadAloud.kt").readText()
        assertTrue(facade.contains("ReadAloudPlaybackService.start"))
        assertTrue(facade.contains("val isPlaying: Boolean"))
        val service = projectFile("src/main/java/io/legado/app/service/ReadAloudPlaybackService.kt").readText()
        assertTrue(service.contains("val isPlaying: Boolean"))
        assertTrue(service.contains("activeService?.playing == true"))
        assertTrue(facade.contains("ReadAloudPlaybackService.startParagraph"))
        assertTrue(facade.contains("dispatchParagraphChapter(next)"))
        assertTrue(facade.contains("fun playParagraph("))
        assertTrue(facade.contains("fun changeParagraphChapter(next: Boolean)"))
        assertTrue(facade.contains("fun cancelParagraphChapterPlayback()"))
        assertTrue(facade.contains("dispatchCancelParagraphChapterPlayback()"))
        assertTrue(facade.contains("ReadAloudPlaybackService.dispatchPause()"))
        assertTrue(facade.contains("ReadAloudPlaybackService.dispatchResume()"))
        assertTrue(facade.contains("ReadAloudPlaybackService.dispatchStop()"))
        assertTrue(facade.contains("ReadAloudPlaybackService.dispatchPreviousParagraph()"))
        assertTrue(facade.contains("ReadAloudPlaybackService.dispatchNextParagraph()"))
        assertTrue(facade.contains("ReadAloudPlaybackService.dispatchPreviousChapter()"))
        assertTrue(facade.contains("ReadAloudPlaybackService.dispatchNextChapter()"))
        assertTrue(facade.contains("ReadAloudPlaybackService.dispatchAddTimer()"))
        assertTrue(facade.contains("ReadAloudPlaybackService.dispatchSetTimer(minute)"))
        assertTrue(facade.contains("ReadAloudPlaybackService.dispatchSetChapterStop(count)"))
        assertTrue(facade.contains("ReadAloudPlaybackService.isRunning"))
        assertTrue(facade.contains("ReadAloudPlaybackService.followReadAloudPosition"))
        assertTrue(facade.contains("ReadAloudPlaybackService.readAloudChapterIndex"))
        assertTrue(facade.contains("ReadAloudPlaybackService.readAloudChapterStart"))
        assertTrue(facade.contains("fun playByEventBus"))
        assertTrue(facade.contains("EventBus.post(EventBus.READ_ALOUD_PLAY, bundle)"))
        assertTrue(facade.contains("resolveReadAloudEventStartPosition"))
        assertTrue(facade.contains("data class ParagraphTtsStart"))
        assertTrue(facade.contains("data class ParagraphTtsStopped"))
        assertTrue(facade.contains("dispatchDetachFollow()"))
        assertTrue(facade.contains("dispatchRestoreFollow()"))
        assertTrue(facade.contains("ReadAloudReaderSession"))
    }

    private fun projectFile(path: String): File {
        return listOf(File("app/$path"), File(path)).firstOrNull { it.isFile }
            ?: error("Missing project file: $path")
    }
}
