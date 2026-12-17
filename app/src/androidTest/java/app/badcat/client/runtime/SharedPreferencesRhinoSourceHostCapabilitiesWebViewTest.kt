package app.badcat.client.runtime

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.legado.app.help.CacheManager
import io.legado.app.help.webView.WebViewJavascriptInterfaceNames
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.coroutines.EmptyCoroutineContext

@RunWith(AndroidJUnit4::class)
class SharedPreferencesRhinoSourceHostCapabilitiesWebViewTest {
    @Test
    fun sourceAwareHostLoadsHtmlAndEvaluatesJavascriptOnPooledWebView() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        CacheManager.install(RhinoSourceCacheExtensions(InMemorySourceScriptKeyValueStore))
        try {
            val host = SharedPreferencesRhinoSourceHostCapabilities(context)
            val sourceId = "https://source.example/"
            val rawJson = """{"bookSourceUrl":"$sourceId","bookSourceName":"WebView fixture","enabledCookieJar":false}"""
            val html = """<html><body><span id="probe">webview-host-ok</span></body></html>"""
            val result = host.webView(
                sourceId = sourceId,
                sourceRawJson = rawJson,
                navigationContext = EmptyCoroutineContext,
                html = html,
                url = sourceId,
                js = "document.getElementById('probe').textContent",
                cacheFirst = false,
            )
            assertEquals("webview-host-ok", result)
        } finally {
            CacheManager.install(null)
        }
    }

    @Test
    fun pooledWebViewCleanupUsesFourDistinctPinnedBridgeNames() {
        val names = setOf(
            WebViewJavascriptInterfaceNames.nameBasic,
            WebViewJavascriptInterfaceNames.nameJava,
            WebViewJavascriptInterfaceNames.nameSource,
            WebViewJavascriptInterfaceNames.nameCache,
        )
        assertEquals(4, names.size)
        assertTrue(names.all(String::isNotBlank))
    }
}
