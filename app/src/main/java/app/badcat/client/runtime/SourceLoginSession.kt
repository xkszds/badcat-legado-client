package app.badcat.client.runtime

import android.content.Context
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import app.badcat.engine.EngineResult
import app.badcat.engine.SourceHttpRequest
import app.badcat.engine.SourceHttpResponse
import app.badcat.engine.SourceRequestClient

/** Per-source persistent authentication state used by Legado's source.* helpers. */
interface SourceLoginSessionStore {
    fun getLoginHeader(sourceId: String): String?
    fun putLoginHeader(sourceId: String, headerJson: String)
    fun removeLoginHeader(sourceId: String)
    fun getLoginInfo(sourceId: String): String?
    fun putLoginInfo(sourceId: String, infoJson: String)
    fun removeLoginInfo(sourceId: String)
    fun clearSource(sourceId: String)
}

object InMemorySourceLoginSessionStore : SourceLoginSessionStore {
    private val headers = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val infos = java.util.concurrent.ConcurrentHashMap<String, String>()
    override fun getLoginHeader(sourceId: String) = headers[sourceId]
    override fun putLoginHeader(sourceId: String, headerJson: String) { headers[sourceId] = headerJson }
    override fun removeLoginHeader(sourceId: String) { headers.remove(sourceId) }
    override fun getLoginInfo(sourceId: String) = infos[sourceId]
    override fun putLoginInfo(sourceId: String, infoJson: String) { infos[sourceId] = infoJson }
    override fun removeLoginInfo(sourceId: String) { infos.remove(sourceId) }
    override fun clearSource(sourceId: String) { headers.remove(sourceId); infos.remove(sourceId) }
}

/** App-private storage. Values may contain authentication secrets and are never logged. */
class SharedPreferencesSourceLoginSessionStore(context: Context) : SourceLoginSessionStore {
    private val preferences = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private fun key(kind: String, sourceId: String) = "${kind}_${sourceId}"
    override fun getLoginHeader(sourceId: String) = preferences.getString(key("header", sourceId), null)
    override fun putLoginHeader(sourceId: String, headerJson: String) {
        preferences.edit().putString(key("header", sourceId), headerJson).apply()
    }
    override fun removeLoginHeader(sourceId: String) { preferences.edit().remove(key("header", sourceId)).apply() }
    override fun getLoginInfo(sourceId: String) = preferences.getString(key("info", sourceId), null)
    override fun putLoginInfo(sourceId: String, infoJson: String) {
        preferences.edit().putString(key("info", sourceId), infoJson).apply()
    }
    override fun removeLoginInfo(sourceId: String) { preferences.edit().remove(key("info", sourceId)).apply() }
    override fun clearSource(sourceId: String) {
        preferences.edit().remove(key("header", sourceId)).remove(key("info", sourceId)).apply()
    }
    private companion object { const val PREFS = "badcat_legado_source_login_session" }
}

/** Narrow Rhino bridge for the documented source login/session methods. */
class RhinoSourceLoginExtensions(
    private val sourceId: String,
    private val store: SourceLoginSessionStore,
    private val sourceKeyValueStore: SourceScriptKeyValueStore = InMemorySourceScriptKeyValueStore,
    private val sourceKey: String = sourceId,
    private val cookieRemover: (sourceId: String, key: String) -> Unit = { _, _ ->
        throw UnsupportedOperationException("CookieStore removal is not connected")
    },
    private val cookieReplacer: (sourceId: String, key: String, cookie: String) -> Unit = { _, _, _ ->
        throw UnsupportedOperationException("CookieStore replacement is not connected")
    },
) {
    /** Legado source key is the imported book-source URL, represented by this client's source id. */
    fun getKey(): String = sourceKey

    /** Per-source variable shared by all rules of this source; null clears it. */
    fun getVariable(): String = sourceKeyValueStore.get(sourceId, SOURCE_VARIABLE_STORAGE_KEY).orEmpty()

    fun setVariable(variable: String?): String {
        if (variable == null) {
            sourceKeyValueStore.remove(sourceId, SOURCE_VARIABLE_STORAGE_KEY)
            return ""
        }
        require(variable.length <= MAX_SOURCE_VARIABLE_CHARS) { "Source variable exceeds the size limit" }
        sourceKeyValueStore.put(sourceId, SOURCE_VARIABLE_STORAGE_KEY, variable)
        return variable
    }
    fun getLoginHeader(): String? = store.getLoginHeader(sourceId)
    fun getLoginHeaderMap(): Map<String, String?>? = parseLoginHeaderMap(getLoginHeader())
    fun putLoginHeader(header: String) {
        // Pinned BaseSource persists the caller's original JSON even when parsing
        // fails; parsing is only used to mirror the CookieStore side effect.
        val parsed = runCatching { JsonParser.parseString(header) }
            .getOrNull()
            ?.takeIf { it.isJsonObject }
            ?.asJsonObject
        fun readCookie(key: String): String? {
            val value = parsed?.get(key) ?: return null
            return when {
                value.isJsonNull -> null
                value.isJsonPrimitive -> value.asString
                else -> value.toString()
            }
        }
        val cookie = readCookie("Cookie") ?: readCookie("cookie")
        cookie?.let { cookieReplacer(sourceId, sourceKey, it) }
        store.putLoginHeader(sourceId, header)
    }
    fun removeLoginHeader() {
        store.removeLoginHeader(sourceId)
        cookieRemover(sourceId, sourceKey)
    }
    fun getLoginInfo(): String = store.getLoginInfo(sourceId).orEmpty()
    fun getLoginInfoMap(): HashMap<String, String> = parseStringMap(getLoginInfo(), "login info")
    fun putLoginInfo(info: String): String {
        val parsed = parseStringMap(info, "login info")
        val normalized = JsonObject()
        parsed.forEach { (key, value) -> normalized.addProperty(key, value) }
        store.putLoginInfo(sourceId, normalized.toString())
        return normalized.toString()
    }
    fun removeLoginInfo() { store.removeLoginInfo(sourceId) }

    private fun parseLoginHeaderMap(raw: String?): Map<String, String?>? {
        if (raw == null) return null
        val json = runCatching { JsonParser.parseString(raw) }
            .getOrNull()
            ?.takeIf { it.isJsonObject }
            ?.asJsonObject
            ?: return null
        // Gson's default Map adapter uses a key-sorted LinkedTreeMap. Preserve that
        // ordering and the pinned StringJsonDeserializer's primitive/null/object rules.
        return sortedMapOf<String, String?>().apply {
            json.entrySet().forEach { (key, value) ->
                this[key] = when {
                    value.isJsonNull -> null
                    value.isJsonPrimitive -> value.asString
                    else -> value.toString()
                }
            }
        }
    }

    private fun parseStringMap(raw: String, label: String): HashMap<String, String> {
        if (raw.isBlank()) return hashMapOf()
        require(raw.length <= MAX_JSON_CHARS) { "$label exceeds the total size limit" }
        val element = JsonParser.parseString(raw)
        require(element.isJsonObject) { "$label must be a JSON object" }
        val json = element.asJsonObject
        require(json.size() <= MAX_ENTRIES) { "$label contains too many entries" }
        val result = linkedMapOf<String, String>()
        var totalChars = 0
        json.entrySet().forEach { (key, value) ->
            require(value.isJsonPrimitive && value.asJsonPrimitive.isString) {
                "$label values must be strings"
            }
            val text = value.asString
            require(key.length <= MAX_KEY_CHARS && text.length <= MAX_VALUE_CHARS) {
                "$label entry exceeds the size limit"
            }
            totalChars += key.length + text.length
            require(totalChars <= MAX_TOTAL_ENTRY_CHARS) { "$label exceeds the total entry size limit" }
            result[key] = text
        }
        return result
    }

    private fun validHeader(name: String, value: String): Boolean =
        name.isNotBlank() && name.length <= 256 &&
            name.all { it.isLetterOrDigit() || it in "!#$%&'*+-.^_`|~" } &&
            value.none { it == '\r' || it == '\n' || it.code < 0x20 && it != '\t' || it.code == 0x7f }

    private companion object {
        const val SOURCE_VARIABLE_STORAGE_KEY = "__legado_source_variable__"
        const val MAX_SOURCE_VARIABLE_CHARS = 16 * 1024
        const val MAX_ENTRIES = 100
        const val MAX_KEY_CHARS = 256
        const val MAX_VALUE_CHARS = 8 * 1024
        const val MAX_JSON_CHARS = 64 * 1024
        const val MAX_TOTAL_ENTRY_CHARS = 32 * 1024
    }
}

/** Applies saved login headers only when the initial AnalyzeUrl URL is same-site. */
class SourceLoginSessionRequestClient(
    private val delegate: SourceRequestClient,
    private val sessions: SourceLoginSessionStore,
) : SourceRequestClient {
    override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> {
        if (request.bypassLoginHeaders || request.loginHeaderEligible == false) {
            return delegate.execute(request)
        }
        val raw = sessions.getLoginHeader(request.sourceId)
        if (raw.isNullOrBlank()) return delegate.execute(request)
        val loginHeaders = runCatching {
            RhinoSourceLoginExtensions(request.sourceId, sessions).getLoginHeaderMap()
        }.getOrNull() ?: return delegate.execute(request)
        if (loginHeaders.isEmpty()) return delegate.execute(request)

        // BaseSource.getHeaderMap() applies login headers after source/default headers.
        // AnalyzeUrl then applies URL-option headers last, using exact Map keys.
        // StringJsonDeserializer preserves JSON null as null; AnalyzeUrl later calls
        // toString() on each selected header value, yielding the literal "null".
        val merged = LinkedHashMap(request.baseHeaders ?: request.headers)
        loginHeaders.forEach { (name, value) -> merged[name] = value ?: "null" }
        request.urlOptionHeaders.forEach { (name, value) -> merged[name] = value }

        // An exact login User-Agent replaces the default inserted by BaseSource;
        // differently-cased login keys coexist with that default as upstream does.
        val injectDefaultUserAgent = if (
            request.injectDefaultUserAgentBeforeHeaders == true && "User-Agent" in loginHeaders
        ) false else request.injectDefaultUserAgentBeforeHeaders
        return delegate.execute(
            request.copy(
                headers = merged,
                injectDefaultUserAgentBeforeHeaders = injectDefaultUserAgent,
            ),
        )
    }
}
