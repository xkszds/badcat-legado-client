package app.badcat.client.runtime

import android.content.Context
import android.provider.Settings
import io.legado.app.utils.GSON
import com.google.gson.JsonParser
import com.script.ScriptBindings
import app.badcat.engine.BookSource
import app.badcat.engine.EngineResult
import app.badcat.engine.SourceHttpRequest
import app.badcat.engine.SourceHttpResponse
import app.badcat.engine.SourceRequestClient
import app.badcat.engine.LegadoConcurrentRateLimiter
import app.badcat.engine.LegadoLoginUiV2
import io.legado.app.model.BatchContentContext
import io.legado.app.data.entities.BaseSource
import io.legado.app.data.entities.BookSource as LegadoBookSource
import io.legado.app.help.source.SourceJsoupRequest
import io.legado.app.help.source.SourceNestedAjaxRequest
import io.legado.app.help.source.SourceNestedAjaxBatchRequest
import io.legado.app.help.source.SourceNavigationRuntimeState
import io.legado.app.help.source.withSourceNavigationRuntimeState
import java.util.Base64
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec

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

/**
 * Mirrors Legado's LoginInfoMapInitialization ThreadLocal guard so nested
 * loginUi evaluation on the same Rhino thread cannot recursively initialize.
 */
internal object LoginInfoMapInitialization {
    private val initializingSourceKeys = ThreadLocal<MutableSet<String>>()

    fun <T> run(sourceKey: String, onReentry: () -> T, block: () -> T): T {
        val activeKeys = initializingSourceKeys.get() ?: mutableSetOf<String>().also(initializingSourceKeys::set)
        if (!activeKeys.add(sourceKey)) return onReentry()
        return try {
            block()
        } finally {
            activeKeys.remove(sourceKey)
            if (activeKeys.isEmpty()) initializingSourceKeys.remove()
        }
    }
}

/**
 * Pinned BaseSource uses AES(androidId[0..16]) with Hutool's default AES
 * transformation and Android Base64.NO_WRAP. The cipher is intentionally
 * compatible with that legacy format.
 */
internal class LegadoLoginInfoCipher(androidId: String) {
    private val key = SecretKeySpec(
        androidId.take(16).also { require(it.length == 16) { "Android ID must contain at least 16 characters" } }
            .toByteArray(Charsets.UTF_8),
        "AES",
    )

    fun encrypt(value: String): String {
        val cipher = Cipher.getInstance("AES")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        return Base64.getEncoder().encodeToString(cipher.doFinal(value.toByteArray(Charsets.UTF_8)))
    }

    fun decrypt(value: String): String {
        val cipher = Cipher.getInstance("AES")
        cipher.init(Cipher.DECRYPT_MODE, key)
        return cipher.doFinal(Base64.getDecoder().decode(value)).toString(Charsets.UTF_8)
    }
}

/** App-private storage. Login-info values use the pinned Android-ID AES format. */
class SharedPreferencesSourceLoginSessionStore(context: Context) : SourceLoginSessionStore {
    private val appContext = context.applicationContext
    private val preferences = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val loginInfoCipher by lazy {
        val androidId = Settings.System.getString(
            appContext.contentResolver,
            Settings.Secure.ANDROID_ID,
        ) ?: "null"
        LegadoLoginInfoCipher(androidId)
    }
    private fun key(kind: String, sourceId: String) = "${kind}_${sourceId}"
    private fun encryptedInfoKey(sourceId: String) = key("info_encrypted", sourceId)

    override fun getLoginHeader(sourceId: String) = preferences.getString(key("header", sourceId), null)
    override fun putLoginHeader(sourceId: String, headerJson: String) {
        preferences.edit().putString(key("header", sourceId), headerJson).apply()
    }
    override fun removeLoginHeader(sourceId: String) { preferences.edit().remove(key("header", sourceId)).apply() }

    override fun getLoginInfo(sourceId: String): String? {
        val infoKey = key("info", sourceId)
        val stored = preferences.getString(infoKey, null) ?: return null
        if (preferences.getBoolean(encryptedInfoKey(sourceId), false)) {
            return runCatching { loginInfoCipher.decrypt(stored) }.getOrNull()
        }
        // Older Badcat builds stored plaintext. Migrate it once without losing
        // access if the device cannot provide a compatible Android-ID key.
        val encrypted = runCatching { loginInfoCipher.encrypt(stored) }.getOrNull()
        if (encrypted != null) {
            preferences.edit()
                .putString(infoKey, encrypted)
                .putBoolean(encryptedInfoKey(sourceId), true)
                .apply()
        }
        return stored
    }

    override fun putLoginInfo(sourceId: String, infoJson: String) {
        val encrypted = loginInfoCipher.encrypt(infoJson)
        preferences.edit()
            .putString(key("info", sourceId), encrypted)
            .putBoolean(encryptedInfoKey(sourceId), true)
            .apply()
    }

    override fun removeLoginInfo(sourceId: String) {
        preferences.edit().remove(key("info", sourceId)).remove(encryptedInfoKey(sourceId)).apply()
    }

    override fun clearSource(sourceId: String) {
        preferences.edit()
            .remove(key("header", sourceId))
            .remove(key("info", sourceId))
            .remove(encryptedInfoKey(sourceId))
            .apply()
    }
    private companion object { const val PREFS = "badcat_legado_source_login_session" }
}

private fun materializePinnedSource(sourceId: String, rawJson: String?): LegadoBookSource? {
    val json = rawJson?.takeIf(String::isNotBlank) ?: return null
    val decoded = GSON.fromJson(json, LegadoBookSource::class.java)
        ?: throw IllegalStateException("BookSource raw JSON decoded to null")
    check(decoded.getKey() == sourceId) {
        "BookSource identity mismatch: requested=" + sourceId + " decoded=" + decoded.getKey()
    }
    return decoded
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
    loginUrl: String? = null,
    loginUi: String? = null,
    loginInfoMapInitializer: (() -> MutableMap<String, String?>)? = null,
    loginRunner: (() -> Unit)? = null,
    private val concurrentRateUpdater: (sourceKey: String, concurrentRate: String) -> Unit =
        { key, rate -> LegadoConcurrentRateLimiter.updateConcurrentRate(key, rate) },
    private val sourceTag: String = sourceId,
    sourceModel: BookSource? = null,
    headerMapProvider: ((Boolean) -> Map<String, String?>)? = null,
    sourceScriptEvaluator: ((String) -> Any?)? = null,
    sourceScriptEvaluatorWithBindings: ((String, ScriptBindings.() -> Unit) -> Any?)? = null,
    loginUiV2Evaluator: ((String, Any?, Any?) -> String?)? = null,
    loginActionV2Evaluator: ((String, String, String, Any?, Any?) -> String?)? = null,
    refreshExploreAction: (() -> Unit)? = null,
    refreshJSLibAction: (() -> Unit)? = null,
    sourceNavigationContext: CoroutineContext? = null,
    private val batchContext: BatchContentContext? = null,
    private val isMainThreadProvider: () -> Boolean = { false },
    batchContextProvider: () -> BatchContentContext? = { batchContext },
) {
    /**
     * Per-invocation callbacks must not be frozen in the retained source bridge.
     * The pinned BookSource identity is reused for an unchanged raw-JSON snapshot,
     * while these callbacks must follow the current Rhino scope and host context.
     */
    private data class EvaluationCallbacks(
        val loginInfoMapInitializer: (() -> MutableMap<String, String?>)?,
        val loginRunner: (() -> Unit)?,
        val headerMapProvider: ((Boolean) -> Map<String, String?>)?,
        val sourceScriptEvaluator: ((String) -> Any?)?,
        val sourceScriptEvaluatorWithBindings: ((String, ScriptBindings.() -> Unit) -> Any?)?,
        val loginUiV2Evaluator: ((String, Any?, Any?) -> String?)?,
        val loginActionV2Evaluator: ((String, String, String, Any?, Any?) -> String?)?,
        val refreshExploreAction: (() -> Unit)?,
        val refreshJSLibAction: (() -> Unit)?,
        val batchContextProvider: () -> BatchContentContext?,
    )

    @Volatile
    private var evaluationCallbacks = EvaluationCallbacks(
        loginInfoMapInitializer = loginInfoMapInitializer,
        loginRunner = loginRunner,
        headerMapProvider = headerMapProvider,
        sourceScriptEvaluator = sourceScriptEvaluator,
        sourceScriptEvaluatorWithBindings = sourceScriptEvaluatorWithBindings,
        loginUiV2Evaluator = loginUiV2Evaluator,
        loginActionV2Evaluator = loginActionV2Evaluator,
        refreshExploreAction = refreshExploreAction,
        refreshJSLibAction = refreshJSLibAction,
        batchContextProvider = batchContextProvider,
    )

    private val currentBatchContextProvider: () -> BatchContentContext? = {
        evaluationCallbacks.batchContextProvider()
    }

    private val runtimeNavigationState = SourceNavigationRuntimeState(
        navigationContext = sourceNavigationContext ?: EmptyCoroutineContext,
        batchContextProvider = currentBatchContextProvider,
    )
    @Volatile private var activeSourceNavigationContext: CoroutineContext? = sourceNavigationContext

    @Volatile private var activeSourceModel: BookSource? = sourceModel
    @Volatile private var activePinnedSourceRawJson: String? = sourceModel?.rawJson?.takeIf(String::isNotBlank)
    @Volatile private var activePinnedSourceModel: LegadoBookSource? = sourceModel?.let {
        materializePinnedSource(sourceId, it.rawJson)
    }
    @Volatile private var runtimeSourceJsoupRequest: SourceJsoupRequest? = null
    @Volatile private var runtimeSourceNestedAjaxRequest: SourceNestedAjaxRequest? = null
    @Volatile private var runtimeSourceNestedAjaxBatchRequest: SourceNestedAjaxBatchRequest? = null

    @Volatile private var activePinnedSourceBinding: BaseSource? = rebuildPinnedSourceBinding()

    private fun rebuildPinnedSourceBinding(): BaseSource? =
        activePinnedSourceModel?.withSourceNavigationRuntimeState(runtimeNavigationState)

    @JvmSynthetic
    @Synchronized
    internal fun updateEvaluationCallbacks(
        loginInfoMapInitializer: (() -> MutableMap<String, String?>)?,
        loginRunner: (() -> Unit)?,
        headerMapProvider: ((Boolean) -> Map<String, String?>)?,
        sourceScriptEvaluator: ((String) -> Any?)?,
        sourceScriptEvaluatorWithBindings: ((String, ScriptBindings.() -> Unit) -> Any?)?,
        loginUiV2Evaluator: ((String, Any?, Any?) -> String?)?,
        loginActionV2Evaluator: ((String, String, String, Any?, Any?) -> String?)?,
        refreshExploreAction: (() -> Unit)?,
        refreshJSLibAction: (() -> Unit)?,
        batchContextProvider: () -> BatchContentContext?,
    ) {
        evaluationCallbacks = EvaluationCallbacks(
            loginInfoMapInitializer = loginInfoMapInitializer,
            loginRunner = loginRunner,
            headerMapProvider = headerMapProvider,
            sourceScriptEvaluator = sourceScriptEvaluator,
            sourceScriptEvaluatorWithBindings = sourceScriptEvaluatorWithBindings,
            loginUiV2Evaluator = loginUiV2Evaluator,
            loginActionV2Evaluator = loginActionV2Evaluator,
            refreshExploreAction = refreshExploreAction,
            refreshJSLibAction = refreshJSLibAction,
            batchContextProvider = batchContextProvider,
        )
        runtimeNavigationState.headerMapProvider = headerMapProvider
        runtimeNavigationState.loginHeaderProvider = ::getLoginHeader
        runtimeNavigationState.loginHeaderMapProvider = ::getLoginHeaderMap
        runtimeNavigationState.loginHeaderWriter = ::putLoginHeader
        runtimeNavigationState.loginHeaderRemover = ::removeLoginHeader
        runtimeNavigationState.loginInfoProvider = ::getLoginInfo
        runtimeNavigationState.loginInfoMapProvider = ::getLoginInfoMap
        runtimeNavigationState.loginInfoWriter = ::putLoginInfo
        runtimeNavigationState.loginInfoRemover = ::removeLoginInfo
        runtimeNavigationState.refreshExploreAction = ::refreshExplore
        runtimeNavigationState.refreshJSLibAction = ::refreshJSLib
    }

    @JvmSynthetic
    @Synchronized
    internal fun updateSourceModel(model: BookSource) {
        check(model.id == sourceId) { "BookSource source ID does not match its Rhino session" }
        activeSourceModel = model
        val rawJson = model.rawJson?.takeIf(String::isNotBlank)
        if (rawJson != activePinnedSourceRawJson) {
            val nextPinnedSource = materializePinnedSource(sourceId, rawJson)
            activePinnedSourceModel = nextPinnedSource
            activePinnedSourceRawJson = rawJson
            activePinnedSourceBinding = rebuildPinnedSourceBinding()
        }
        concurrentRate = model.concurrentRate
        loginUrl = model.loginUrl
        loginUi = model.loginUi
        header = model.header
        enabledCookieJar = model.enabledCookieJar
        jsLib = model.jsLib
    }

    var concurrentRate: String? = activeSourceModel?.concurrentRate
        set(value) {
            field = value
            activeSourceModel?.concurrentRate = value
        }
    var loginUrl: String? = loginUrl ?: activeSourceModel?.loginUrl
        set(value) {
            field = value
            activeSourceModel?.loginUrl = value
        }
    var loginUi: String? = loginUi ?: activeSourceModel?.loginUi
        set(value) {
            field = value
            activeSourceModel?.loginUi = value
        }
    var header: String? = activeSourceModel?.header
        set(value) {
            field = value
            activeSourceModel?.header = value
        }
    var enabledCookieJar: Boolean? = activeSourceModel?.enabledCookieJar
        set(value) {
            field = value
            activeSourceModel?.enabledCookieJar = value
        }
    var jsLib: String? = activeSourceModel?.jsLib
        set(value) {
            field = value
            activeSourceModel?.jsLib = value
        }

    @JvmSynthetic
    @Synchronized
    internal fun updateSourceNavigationContext(context: CoroutineContext?) {
        activeSourceNavigationContext = context
        runtimeNavigationState.navigationContext = context ?: EmptyCoroutineContext
        activePinnedSourceBinding = rebuildPinnedSourceBinding()
    }

    /**
     * Retire all invocation-owned callbacks after a Rhino evaluation. Persistent JS globals may
     * still hold an older BaseSource wrapper, so its host/context must resolve through the
     * shared state and become inert rather than retaining the completed HTTP bridge and Job.
     */
    @JvmSynthetic
    @Synchronized
    internal fun clearRuntimeEvaluationState() {
        runtimeSourceJsoupRequest = null
        runtimeSourceNestedAjaxRequest = null
        runtimeSourceNestedAjaxBatchRequest = null
        activeSourceNavigationContext = null
        runtimeNavigationState.navigationContext = EmptyCoroutineContext
        runtimeNavigationState.batchContextProvider = { null }
        runtimeNavigationState.sourceJsoupRequest = null
        runtimeNavigationState.sourceNestedAjaxRequest = null
        runtimeNavigationState.sourceNestedAjaxBatchRequest = null
        runtimeNavigationState.headerMapProvider = null
        runtimeNavigationState.loginHeaderProvider = null
        runtimeNavigationState.loginHeaderMapProvider = null
        runtimeNavigationState.loginHeaderWriter = null
        runtimeNavigationState.loginHeaderRemover = null
        runtimeNavigationState.loginInfoProvider = null
        runtimeNavigationState.loginInfoMapProvider = null
        runtimeNavigationState.loginInfoWriter = null
        runtimeNavigationState.loginInfoRemover = null
        runtimeNavigationState.refreshExploreAction = null
        runtimeNavigationState.refreshJSLibAction = null
        evaluationCallbacks = EvaluationCallbacks(
            loginInfoMapInitializer = null,
            loginRunner = null,
            headerMapProvider = null,
            sourceScriptEvaluator = null,
            sourceScriptEvaluatorWithBindings = null,
            loginUiV2Evaluator = null,
            loginActionV2Evaluator = null,
            refreshExploreAction = null,
            refreshJSLibAction = null,
            batchContextProvider = { null },
        )
        activePinnedSourceBinding = rebuildPinnedSourceBinding()
    }

    /** The real pinned BookSource model retained for this source key and raw-JSON snapshot. */
    @kotlin.jvm.JvmSynthetic
    fun getPinnedBookSource(): LegadoBookSource? = activePinnedSourceModel

    /** The real pinned BaseSource snapshot for this source key and current evaluation context. */
    @kotlin.jvm.JvmSynthetic
    fun getPinnedSource(): BaseSource? = activePinnedSourceBinding

    /** Runtime-only source view that routes blocking Jsoup helpers through shared HTTP transport. */
    @JvmSynthetic
    @Synchronized
    internal fun getPinnedSourceForRuntime(
        sourceJsoupRequest: SourceJsoupRequest,
        sourceNestedAjaxRequest: SourceNestedAjaxRequest? = null,
        sourceNestedAjaxBatchRequest: SourceNestedAjaxBatchRequest? = null,
    ): BaseSource? {
        runtimeSourceJsoupRequest = sourceJsoupRequest
        runtimeSourceNestedAjaxRequest = sourceNestedAjaxRequest
        runtimeSourceNestedAjaxBatchRequest = sourceNestedAjaxBatchRequest
        runtimeNavigationState.sourceJsoupRequest = sourceJsoupRequest
        runtimeNavigationState.sourceNestedAjaxRequest = sourceNestedAjaxRequest
        runtimeNavigationState.sourceNestedAjaxBatchRequest = sourceNestedAjaxBatchRequest
        runtimeNavigationState.batchContextProvider = currentBatchContextProvider
        return rebuildPinnedSourceBinding().also { activePinnedSourceBinding = it }
    }

    /** In this engine contract, BookSource.id carries bookSourceUrl; baseUrl is only the request base. */
    /** Pinned BookSource.getKey() is bookSourceUrl, not the request baseUrl. */
    fun getKey(): String = activeSourceModel?.id ?: sourceKey
    fun getTag(): String = activeSourceModel?.name ?: sourceTag
    fun getSource(): RhinoSourceLoginExtensions = this

    fun getHeaderMap(hasLoginHeader: Boolean): HashMap<String, String?> =
        HashMap<String, String?>().apply {
            putAll(evaluationCallbacks.headerMapProvider?.invoke(hasLoginHeader).orEmpty())
        }
    fun getHeaderMap(): HashMap<String, String?> = getHeaderMap(false)

    fun evalJS(script: String): Any? {
        evaluationCallbacks.sourceScriptEvaluatorWithBindings?.let { return it(script) {} }
        return (evaluationCallbacks.sourceScriptEvaluator ?: throw UnsupportedOperationException("BaseSource evalJS runtime is not connected")).invoke(script)
    }
    fun evalJS(script: String, bindingsConfig: ScriptBindings.() -> Unit): Any? {
        evaluationCallbacks.sourceScriptEvaluatorWithBindings?.let { return it(script, bindingsConfig) }
        return (evaluationCallbacks.sourceScriptEvaluator ?: throw UnsupportedOperationException("BaseSource evalJS runtime is not connected")).invoke(script)
    }

    fun evalLoginUiV2(stateJson: String): String? = evalLoginUiV2(stateJson, null, null)
    fun evalLoginUiV2(stateJson: String, book: Any?, chapter: Any?): String? =
        (evaluationCallbacks.loginUiV2Evaluator ?: throw UnsupportedOperationException("Login UI v2 evaluator is not connected"))
            .invoke(stateJson, book, chapter)

    fun evalLoginActionV2(action: String, stateJson: String, formJson: String): String? =
        evalLoginActionV2(action, stateJson, formJson, null, null)
    fun evalLoginActionV2(
        action: String,
        stateJson: String,
        formJson: String,
        book: Any?,
        chapter: Any?,
    ): String? =
        (evaluationCallbacks.loginActionV2Evaluator ?: throw UnsupportedOperationException("Login UI v2 action evaluator is not connected"))
            .invoke(action, stateJson, formJson, book, chapter)

    fun getSourceNavigationContext(): CoroutineContext = activeSourceNavigationContext ?: EmptyCoroutineContext
    fun getBatchContext(): BatchContentContext? = evaluationCallbacks.batchContextProvider()

    fun refreshExplore() {
        if (isMainThreadProvider()) error("refreshExplore must be called on a background thread")
        (evaluationCallbacks.refreshExploreAction ?: throw UnsupportedOperationException("Explore cache refresh is not connected")).invoke()
    }
    fun refreshJSLib() {
        if (isMainThreadProvider()) error("refreshJSLib must be called on a background thread")
        (evaluationCallbacks.refreshJSLibAction ?: throw UnsupportedOperationException("jsLib invalidation is not connected")).invoke()
    }

    /** Updates the shared per-source AnalyzeUrl admission policy without mutating the source model. */
    fun putConcurrent(concurrentRate: String) = concurrentRateUpdater(getKey(), concurrentRate)

    /** Per-source variable shared by all rules of this source; null clears it. */
    fun getVariable(): String = sourceKeyValueStore.get(sourceId, "sourceVariable_${getKey()}").orEmpty()

    fun setVariable(variable: String?) {
        val key = "sourceVariable_${getKey()}"
        if (variable == null) sourceKeyValueStore.remove(sourceId, key)
        else sourceKeyValueStore.put(sourceId, key, variable)
    }
    fun putVariable(variable: String?) = setVariable(variable)

    /** Arbitrary source data is stored in the same namespace as BaseSource CacheManager keys. */
    fun put(key: String, value: String): String {
        sourceKeyValueStore.put(sourceId, "v_${getKey()}_${key}", value)
        return value
    }
    fun get(key: String): String = sourceKeyValueStore.get(sourceId, "v_${getKey()}_${key}").orEmpty()

    fun getLoginJs(): String? {
        // Pinned BookSource overrides BaseSource for pure-JS sources.
        activeSourceModel?.mainJs?.takeIf { it.isNotBlank() }?.let { return it }
        return loginUrl?.trim()?.takeIf { it.isNotBlank() }?.let { extractInlineJs(it) ?: it }
    }
    fun getLoginUiJs(): String? = extractInlineJs(loginUi)
    fun isLoginUiV2(): Boolean = LegadoLoginUiV2.isV2(loginUi)
    fun hasLoginForm(): Boolean {
        val form = loginUi?.trim().orEmpty()
        return form.isNotEmpty() && form.filterNot { it.isWhitespace() } != "[]"
    }
    fun hasLogin(): Boolean = !loginUrl.isNullOrBlank() || hasLoginForm()

    /** Execute the source's legacy login() function in its owning Rhino scope. */
    fun login() {
        if (getLoginJs().isNullOrBlank()) return
        (evaluationCallbacks.loginRunner ?: throw UnsupportedOperationException("BaseSource login runtime is not connected")).invoke()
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
        cookie?.let { cookieReplacer(sourceId, getKey(), it) }
        store.putLoginHeader(sourceId, header)
    }
    fun removeLoginHeader() {
        store.removeLoginHeader(sourceId)
        cookieRemover(sourceId, getKey())
    }
    fun getLoginInfo(): String? = store.getLoginInfo(sourceId)

    fun getLoginInfoMap(): MutableMap<String, String?> {
        // Pinned BaseSource returns an empty map when a stored JSON value exists but
        // cannot be parsed; it does not silently regenerate legacy form defaults.
        store.getLoginInfo(sourceId)?.let { raw ->
            return runCatching { parseStringMap(raw) }.getOrElse { sortedMapOf() }
        }
        if (isLoginUiV2() || loginUi.isNullOrBlank()) return sortedMapOf()
        val initializer = evaluationCallbacks.loginInfoMapInitializer ?: return sortedMapOf()
        return LoginInfoMapInitialization.run(
            sourceKey = getKey(),
            onReentry = { sortedMapOf() },
        ) {
            store.getLoginInfo(sourceId)?.let { raw ->
                runCatching { parseStringMap(raw) }.getOrNull()?.let { return@run it }
            }
            val defaults = initializer()
            if (defaults.isNotEmpty()) putLoginInfo(GSON.toJson(defaults))
            defaults
        }
    }

    /** Pinned BaseSource stores the supplied text unchanged; the persistent store encrypts it. */
    fun putLoginInfo(info: String): Boolean = runCatching {
        store.putLoginInfo(sourceId, info)
        true
    }.getOrDefault(false)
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

    private fun parseStringMap(raw: String): MutableMap<String, String?> {
        require(raw.isNotBlank()) { "Login info JSON is blank" }
        val element = JsonParser.parseString(raw)
        require(element.isJsonObject) { "Login info must be a JSON object" }
        return sortedMapOf<String, String?>().apply {
            element.asJsonObject.entrySet().forEach { (key, value) ->
                this[key] = when {
                    value.isJsonNull -> null
                    value.isJsonPrimitive -> value.asString
                    else -> value.toString()
                }
            }
        }
    }

    private fun extractInlineJs(rule: String?): String? {
        val text = rule?.trim().orEmpty()
        if (text.isBlank()) return null
        val match = INLINE_JS.matchEntire(text) ?: return null
        return (match.groupValues[1].ifEmpty { match.groupValues[2] }).trim()
    }

    private fun validHeader(name: String, value: String): Boolean =
        name.isNotBlank() && name.length <= 256 &&
            name.all { it.isLetterOrDigit() || it in "!#$%&'*+-.^_`|~" } &&
            value.none { it == '\r' || it == '\n' || it.code < 0x20 && it != '\t' || it.code == 0x7f }

    private companion object {
        val INLINE_JS = Regex("<js>([\\s\\S]*?)</js>|@js:([\\s\\S]*)", RegexOption.IGNORE_CASE)
    }
}

/** Applies saved login headers only when the initial AnalyzeUrl URL is same-site. */
class SourceLoginSessionRequestClient(
    private val delegate: SourceRequestClient,
    private val sessions: SourceLoginSessionStore,
) : SourceRequestClient {
    override suspend fun execute(request: SourceHttpRequest): EngineResult<SourceHttpResponse> =
        delegate.execute(withLoginHeaders(request))

    override suspend fun executeStreaming(
        request: SourceHttpRequest,
        consumeBody: (java.io.InputStream) -> Unit,
    ): EngineResult<SourceHttpResponse> =
        delegate.executeStreaming(withLoginHeaders(request), consumeBody)

    override suspend fun executeOwned(
        request: SourceHttpRequest,
    ): EngineResult<app.badcat.engine.SourceOwnedHttpResponse> =
        delegate.executeOwned(withLoginHeaders(request))

    private fun withLoginHeaders(request: SourceHttpRequest): SourceHttpRequest {
        if (request.bypassLoginHeaders || request.loginHeaderEligible == false) return request
        val raw = sessions.getLoginHeader(request.sourceId)
        if (raw.isNullOrBlank()) return request
        val loginHeaders = runCatching {
            RhinoSourceLoginExtensions(request.sourceId, sessions).getLoginHeaderMap()
        }.getOrNull() ?: return request
        if (loginHeaders.isEmpty()) return request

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
        return request.copy(
            headers = merged,
            injectDefaultUserAgentBeforeHeaders = injectDefaultUserAgent,
        )
    }
}
