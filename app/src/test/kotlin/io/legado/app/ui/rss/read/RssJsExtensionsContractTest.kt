package io.legado.app.ui.rss.read

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class RssJsExtensionsContractTest {
    @Test
    fun pinnedHostBridgeKeepsNavigationAndReaderRuleContracts() {
        val source = File("src/main/java/io/legado/app/ui/rss/read/RssJsExtensions.kt").readText()
        listOf(
            "fun open(name: String",
            "SourceLoginUiV2Activity::class.java",
            "SourceSearchActivity::class.java",
            "WebViewActivity::class.java",
            "origin?.let { SourceHelp.getSource(it, SourceType.book) }",
            "AnalyzeRule(book, source = getSource()).setChapter(chapter)",
            "fun setContent(content: Any?",
            "fun setBaseUrl(baseUrl: String?)",
            "fun setRedirectUrl(url: String)",
        ).forEach { assertTrue("Missing active RSS host contract: $it", source.contains(it)) }
    }

    @Test
    fun readerHostUsesItsCurrentPersistedBookAndChapterContext() {
        val source = File("src/main/java/io/legado/app/ui/rss/read/RssJsExtensions.kt").readText()
        assertTrue(source.contains("activity: FragmentActivity?"))
        assertTrue(source.contains("readerContextProvider: (() -> Pair<Book?, BookChapter?>)? = null"))
        assertTrue(source.contains("readerContextProvider?.invoke() ?: (null to null)"))
    }
}
