package app.badcat.client

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SourceBookActivityNativeBookmarkContractTest {

    @Test
    fun nativeBookmarkStoresAndRestoresTheMappedSourcePosition() {
        val activity = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val save = activity.substringAfter("private fun saveChapterBookmark()")
            .substringBefore("private fun currentChapterBookmarkKey()")
        val jump = activity.substringAfter("private fun jumpToChapterBookmark()")
            .substringBefore("private fun showReaderTools()")

        assertTrue(save.contains("LegadoPageReaderProgress.sourcePosition("))
        assertTrue(save.contains("nativeBookmarkSourcePosition"))
        assertTrue(save.contains("_position_utf16"))
        assertTrue(jump.contains("LegadoPageReaderProgress.layoutPosition("))
        assertTrue(jump.contains("pageReaderView.showLayoutPosition(bookmarkLayoutPosition)"))
        assertTrue(jump.contains("pageReaderView.showPage(savedPage"))
    }
}
