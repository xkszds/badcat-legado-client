package app.badcat.client.runtime

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SourceWebViewHostEventPolicyTest {
    @Test
    fun startBrowserAllowsOnlyCredentialFreeHttpUrlsAndBoundedHtml() {
        assertTrue(SourceWebViewHostEventPolicy.isValidAction(
            SourceWebViewHostEventPolicy.START_BROWSER,
            listOf("https://reader.example.test/challenge", "Verify", "<html>challenge</html>"),
        ))
        assertTrue(SourceWebViewHostEventPolicy.isValidAction(
            SourceWebViewHostEventPolicy.START_BROWSER,
            listOf("http://reader.example.test/challenge", "Verify", null),
        ))
        assertFalse(SourceWebViewHostEventPolicy.isValidAction(
            SourceWebViewHostEventPolicy.START_BROWSER,
            listOf("https://user:secret@reader.example.test/challenge", "Verify", null),
        ))
        assertFalse(SourceWebViewHostEventPolicy.isValidAction(
            SourceWebViewHostEventPolicy.START_BROWSER,
            listOf("javascript:alert(1)", "Verify", null),
        ))
        assertFalse(SourceWebViewHostEventPolicy.isValidAction(
            SourceWebViewHostEventPolicy.START_BROWSER,
            listOf("https://reader.example.test/challenge", "Verify", "x".repeat(64 * 1024 + 1)),
        ))
    }

    @Test
    fun startBrowserDeliveryPreservesSourceUrlTitleAndPreloadedHtml() {
        var delivered: List<String?>? = null
        val listener = object : SourceWebViewHostEventListener {
            override fun onUpConfig(sourceId: String, config: String) = Unit
            override fun onStartBrowser(sourceId: String, url: String, title: String, html: String?) {
                delivered = listOf(sourceId, url, title, html)
            }
        }
        val args = listOf("https://reader.example.test/challenge", "Verify", "<html>ready</html>")

        assertNull(SourceWebViewHostEventDelivery.deliverAction(
            listener, "source-A", SourceWebViewHostEventPolicy.START_BROWSER, args,
        ))
        assertEquals(
            listOf("source-A", args[0], args[1], args[2]),
            delivered,
        )
    }
}


    @Test
    fun openUrlAllowsOnlyCredentialFreeHttpLinksAndValidMimeTypes() {
        assertTrue(SourceWebViewHostEventPolicy.isValidAction(
            SourceWebViewHostEventPolicy.OPEN_URL,
            listOf("https://reader.example.test/next", null, "测试书源"),
        ))
        assertTrue(SourceWebViewHostEventPolicy.isValidAction(
            SourceWebViewHostEventPolicy.OPEN_URL,
            listOf("https://reader.example.test/file", "application/pdf", "测试书源"),
        ))
        assertFalse(SourceWebViewHostEventPolicy.isValidAction(
            SourceWebViewHostEventPolicy.OPEN_URL,
            listOf("javascript:alert(1)", null, "测试书源"),
        ))
        assertFalse(SourceWebViewHostEventPolicy.isValidAction(
            SourceWebViewHostEventPolicy.OPEN_URL,
            listOf("https://user:secret@reader.example.test/", null, "测试书源"),
        ))
        assertFalse(SourceWebViewHostEventPolicy.isValidAction(
            SourceWebViewHostEventPolicy.OPEN_URL,
            listOf("file:///etc/passwd", null, "测试书源"),
        ))
        assertFalse(SourceWebViewHostEventPolicy.isValidAction(
            SourceWebViewHostEventPolicy.OPEN_URL,
            listOf("https://reader.example.test/", "application/pdf;evil", "测试书源"),
        ))
    }

    @Test
    fun openUrlDeliveryKeepsSourceNameUrlAndMimeType() {
        var delivered: List<String?>? = null
        val listener = object : SourceWebViewHostEventListener {
            override fun onUpConfig(sourceId: String, config: String) = Unit
            override fun onOpenUrl(sourceId: String, sourceName: String, url: String, mimeType: String?) {
                delivered = listOf(sourceId, sourceName, url, mimeType)
            }
        }
        val args = listOf("https://reader.example.test/file", "application/pdf", "测试书源")

        assertNull(SourceWebViewHostEventDelivery.deliverAction(
            listener, "source-key", SourceWebViewHostEventPolicy.OPEN_URL, args,
        ))
        assertEquals(listOf("source-key", "测试书源", args[0], args[1]), delivered)
    }
