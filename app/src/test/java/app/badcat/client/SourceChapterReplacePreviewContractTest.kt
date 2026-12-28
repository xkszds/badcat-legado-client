package app.badcat.client

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

class SourceChapterReplacePreviewContractTest {
    private fun source(path: String): String {
        val direct = File("src/main/java/$path")
        return (if (direct.isFile) direct else File("app/src/main/java/$path")).readText()
    }

    @Test
    fun twoFingerPreviewUsesThePinnedDefaultPreferenceAndIsUserConfigurable() {
        val appConfig = source("io/legado/app/help/config/AppConfig.kt")
        val settings = source("app/badcat/client/ReaderSettingsActivity.kt")
        val view = source("app/badcat/client/runtime/LegadoPageReaderView.kt")
        val activity = source("app/badcat/client/SourceBookActivity.kt")
        assertTrue(appConfig.contains("PreferKey.twoFingerReplacePreview, false"))
        assertTrue(settings.contains("PreferKey.twoFingerReplacePreview"))
        assertTrue(settings.contains("preferenceStore = legadoPrefs"))
        assertTrue(view.contains("fun canStartReplacePreviewGesture()"))
        assertTrue(activity.contains("MotionEvent.ACTION_POINTER_DOWN"))
        assertTrue(activity.contains("ViewConfiguration.getLongPressTimeout()"))
        assertTrue(activity.indexOf("override fun dispatchTouchEvent") > activity.indexOf("class SourceChapterActivity"))
    }

    @Test
    fun previewReprocessesOppositeReplaceStateAndNeverPersistsPreviewPosition() {
        val activity = source("app/badcat/client/SourceBookActivity.kt")
        val builder = activity.substringAfter("private suspend fun buildReaderReplacePreviewContent(")
            .substringBefore("private fun currentNativeSourcePosition()")
        val finish = activity.substringAfter("private fun finishReaderReplacePreview(")
            .substringBefore("override fun onPause()")
        val pageCallback = activity.substringAfter("onPageChanged = { pageIndex, chapterPosition ->")
            .substringBefore("onUserPageNavigation = {")
        assertTrue(builder.contains("BookHelp.getContent(book, chapter)"))
        assertTrue(builder.contains("CssChapterContentParser().parseRenderedContent"))
        assertTrue(builder.contains("val replaceEnabled = !book.getUseReplaceRule()"))
        assertTrue(builder.contains("replaceEnabledOverride = replaceEnabled"))
        assertTrue(builder.contains("remapImageAnchors"))
        assertTrue(finish.contains("replacePreviewLayoutSourcePosition = null"))
        assertTrue(finish.contains("currentChapterText = snapshot.text"))
        assertTrue(finish.contains("currentChapterBookContent = snapshot.bookContent?.immutableCopy()"))
        assertTrue(pageCallback.contains("nativePageReaderActive && !isReplacePreviewActive"))
        assertTrue(activity.contains("replacePreviewLayoutSourcePosition ?: preferences.getInt"))
    }
}
