package app.badcat.client

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SourceImageClickHostContractTest {
    @Test
    fun imageClickUsesThePinnedSourceLoginJavaBridgeAndCurrentReaderContext() {
        val reader = File("src/main/java/app/badcat/client/SourceBookActivity.kt").readText()
        val bridge = File("src/main/java/io/legado/app/ui/login/SourceLoginJsExtensions.kt").readText()
        val rss = File("src/main/java/io/legado/app/ui/rss/read/RssJsExtensions.kt").readText()
        val activityExtensions = File("src/main/java/io/legado/app/utils/ActivityExtensions.kt").readText()

        assertTrue(reader.contains("class SourceChapterActivity : FragmentActivity(), ReadAloudReaderHost"))
        assertTrue(reader.contains("SourceLoginJsExtensions("))
        assertTrue(reader.contains("readerContextProvider = { book to chapter }"))
        assertTrue(reader.contains("put(\"java\", java)"))
        assertTrue(reader.contains("put(\"book\", book)"))
        assertTrue(reader.contains("put(\"chapter\", chapter)"))
        assertTrue(reader.contains("put(\"result\", sourceExpression)"))

        assertTrue(bridge.contains(": RssJsExtensions(activity, source, bookType, readerContextProvider)"))
        assertTrue(bridge.contains("fun upLoginData(data: Map<String, Any?>?)"))
        assertTrue(bridge.contains("fun reLoginView(deltaUp: Boolean = false)"))
        assertTrue(bridge.contains("fun refreshExplore()"))
        assertTrue(bridge.contains("fun copyText(text: String)"))
        assertTrue(bridge.contains("ClipboardManager::class.java"))
        assertTrue(bridge.contains("ClipData.newPlainText(\"text\", text)"))
        assertTrue(bridge.contains("fun clearTtsCache()"))
        assertTrue(bridge.contains("ReadAloud.stop(activity)"))
        assertTrue(bridge.contains("override fun showBrowser("))
        assertTrue(bridge.contains("BottomWebViewDialog("))

        assertTrue(rss.contains("readerContextProvider?.invoke() ?: (null to null)"))
        assertTrue(activityExtensions.contains("FragmentActivity.showDialogFragment"))
    }
}
