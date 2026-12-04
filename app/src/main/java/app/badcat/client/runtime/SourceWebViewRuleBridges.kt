package app.badcat.client.runtime

import android.webkit.JavascriptInterface

/**
 * The source/cache part of pinned BackstageWebView's rule-mode JavaScript host.
 *
 * These interfaces are installed only for a preloaded HTML response handoff.
 * Ordinary GET navigation deliberately receives no native JavaScript bridge.
 * Network-capable `java.*` methods are implemented by SourceWebViewJavaBridge
 * and forwarded to the foreground source transport under its credential policy.
 */
class SourceWebViewRuleBridges(
    sourceId: String,
    keyValueStore: SourceScriptKeyValueStore,
    loginStore: SourceLoginSessionStore,
    fileStore: SourceScriptFileCacheStore,
) {
    val cache = CacheBridge(
        RhinoSourceCacheExtensions(
            sourceId = sourceId,
            store = keyValueStore,
            fileStore = fileStore,
        ),
    )
    val source = SourceBridge(
        sourceId = sourceId,
        keyValueStore = keyValueStore,
        login = RhinoSourceLoginExtensions(sourceId, loginStore, keyValueStore, sourceId),
    )

    class CacheBridge internal constructor(
        private val delegate: RhinoSourceCacheExtensions,
    ) {
        @JavascriptInterface fun put(key: String, value: String) { delegate.put(key, value) }
        @JavascriptInterface fun put(key: String, value: String, saveTimeSeconds: Int) {
            delegate.put(key, value, saveTimeSeconds)
        }
        @JavascriptInterface fun putMemory(key: String, value: String) { delegate.putMemory(key, value) }
        @JavascriptInterface fun getFromMemory(key: String): String? = delegate.getFromMemory(key)?.toString()
        @JavascriptInterface fun deleteMemory(key: String) { delegate.deleteMemory(key) }
        @JavascriptInterface fun get(key: String): String? = delegate.get(key)
        @JavascriptInterface fun get(key: String, onlyDisk: Boolean): String? = delegate.get(key)
        @JavascriptInterface fun putFile(key: String, value: String) { delegate.putFile(key, value) }
        @JavascriptInterface fun putFile(key: String, value: String, saveTimeSeconds: Int) {
            delegate.putFile(key, value, saveTimeSeconds)
        }
        @JavascriptInterface fun getFile(key: String): String? = delegate.getFile(key)
        @JavascriptInterface fun delete(key: String) { delegate.delete(key) }
    }

    class SourceBridge internal constructor(
        private val sourceId: String,
        private val keyValueStore: SourceScriptKeyValueStore,
        private val login: RhinoSourceLoginExtensions,
    ) {
        @JavascriptInterface fun getKey(): String = login.getKey()
        @JavascriptInterface fun get(key: String): String =
            keyValueStore.get(sourceId, sourceValueKey(key)).orEmpty()
        @JavascriptInterface fun put(key: String, value: String): String {
            require(key.isNotBlank() && key.length <= MAX_SOURCE_KEY_CHARS) {
                "Source storage key is blank or too long"
            }
            require(value.length <= MAX_SOURCE_VALUE_CHARS) { "Source storage value exceeds the size limit" }
            keyValueStore.put(sourceId, sourceValueKey(key), value)
            return value
        }
        @JavascriptInterface fun getVariable(): String = login.getVariable()
        @JavascriptInterface fun setVariable(value: String?): String = login.setVariable(value)
        @JavascriptInterface fun getLoginHeader(): String = login.getLoginHeader()
        @JavascriptInterface fun putLoginHeader(headerJson: String): String = login.putLoginHeader(headerJson)
        @JavascriptInterface fun removeLoginHeader() { login.removeLoginHeader() }
        @JavascriptInterface fun getLoginInfo(): String = login.getLoginInfo()
        @JavascriptInterface fun putLoginInfo(infoJson: String): String = login.putLoginInfo(infoJson)
        @JavascriptInterface fun removeLoginInfo() { login.removeLoginInfo() }

        private fun sourceValueKey(key: String): String {
            require(key.isNotBlank() && key.length <= MAX_SOURCE_KEY_CHARS) {
                "Source storage key is blank or too long"
            }
            return SOURCE_VALUE_PREFIX + key
        }

        private companion object {
            const val SOURCE_VALUE_PREFIX = "__legado_webview_source_value__:"
            const val MAX_SOURCE_KEY_CHARS = 256
            const val MAX_SOURCE_VALUE_CHARS = 16 * 1024
        }
    }
}
