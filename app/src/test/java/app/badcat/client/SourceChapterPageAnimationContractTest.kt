package app.badcat.client

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SourceChapterPageAnimationContractTest {
    @Test
    fun nativeReaderExposesAndPersistsThePinnedPerBookPageAnimationChoices() {
        val activity = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val menu = activity.substringAfter("private fun showReaderTools()")
            .substringBefore("private fun showPageAnimationDialog()")
        assertTrue(menu.contains("翻页动画"))
        assertTrue(menu.contains("14 -> showPageAnimationDialog()"))

        val dialog = activity.substringAfter("private fun showPageAnimationDialog()")
            .substringBefore("private fun toggleAutoPage()")
        listOf("跟随默认设置", "覆盖翻页", "滑动翻页", "仿真翻页", "连续滚动", "无动画").forEach {
            assertTrue(dialog.contains(it))
        }
        assertTrue(dialog.contains("val pageAnim = which - 1"))
        assertTrue(dialog.contains("book.setPageAnim(pageAnim)"))
        assertTrue(dialog.contains("appDb.bookDao.update(book)"))
        assertTrue(dialog.contains("renderReaderDocument()"))
        assertTrue(dialog.contains("pageReaderView.pauseAutoPageForDialog(dialog)"))
        assertTrue(dialog.contains("pageReaderView.resumeAutoPageForDialog(dialog)"))

        val layout = activity.substringAfter("private fun scheduleNativePageLayout()")
            .substringBefore("private fun ensureLegacyReaderDocumentLoaded()")
        assertTrue(layout.contains("models.book.config.pageAnim"))
        assertTrue(layout.contains("configuredPageAnim == null || configuredPageAnim < 0"))
        assertTrue(layout.contains("pageAnimMode == io.legado.app.constant.PageAnim.scrollPageAnim"))
        assertFalse(layout.contains("isScrollPageAnimation = models.book.getPageAnim()"))
    }
}
