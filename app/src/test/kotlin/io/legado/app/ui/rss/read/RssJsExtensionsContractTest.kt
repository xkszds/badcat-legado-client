package io.legado.app.ui.rss.read

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class RssJsExtensionsContractTest {
    @Test
    fun pinnedHostBridgeKeepsNavigationAndReaderRuleContracts() {
        val source = File("src/main/java/io/legado/app/ui/rss/read/RssJsExtensions.kt").readText()
        listOf(
            "open(name: String",
            "resolveLoginSource(",
            "ReadRssActivity.start(",
            "SearchActivity.start(",
            "ExploreShowActivity",
            "AnalyzeRule(book, source = getSource()).setChapter(chapter)",
            "fun setContent(content: Any?",
            "fun setBaseUrl(baseUrl: String?)",
            "fun setRedirectUrl(url: String)",
        ).forEach { assertTrue("Missing pinned RssJsExtensions contract: $it", source.contains(it)) }
    }
}
