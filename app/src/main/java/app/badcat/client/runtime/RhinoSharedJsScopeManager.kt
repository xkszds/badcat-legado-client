package app.badcat.client.runtime

import com.script.CompiledScript
import com.script.ScriptBindings
import com.script.rhino.RhinoScriptEngine
import com.google.gson.JsonParser
import app.badcat.engine.LegadoSharedJsLibHttpFetcher
import org.htmlunit.corejs.javascript.BaseFunction
import org.htmlunit.corejs.javascript.Context
import org.htmlunit.corejs.javascript.Scriptable
import org.htmlunit.corejs.javascript.ScriptableObject
import org.htmlunit.corejs.javascript.VarScope
import java.lang.ref.WeakReference
import java.security.SecureRandom
import java.util.LinkedHashMap
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.CoroutineContext

/**
 * Pinned Legado SharedJsScope behavior: weak LRU scopes keyed by jsLib hash,
 * CryptoJS scopes keyed by owner/thread identity, and reference-counted creation locks.
 */
internal class RhinoSharedJsScopeManager(
    private val cryptoJsTextProvider: () -> String?,
    private val remoteJsLibCacheStore: SourceScriptFileCacheStore,
    private val compatibilityScript: String,
    private val remoteJsLibFetcher: (String) -> String = LegadoSharedJsLibHttpFetcher.default,
) {
    fun getCryptoScope(owner: Any, coroutineContext: CoroutineContext?): ScriptBindings? {
        val cryptoJs = getCompiledCryptoJs() ?: return null
        val key = CryptoScopeKey(owner, Thread.currentThread())
        getCachedCryptoScope(key)?.let { return it }
        val creationLock = acquireScopeCreationLock(cryptoScopeCreationLocks, key)
        try {
            return synchronized(creationLock.monitor) {
                getCachedCryptoScope(key) ?: createScope().also { scope ->
                    evaluateCryptoJs(cryptoJs, scope, coroutineContext)
                    evaluateCompatibilityScript(scope, coroutineContext)
                    preventExtensions(scope)
                    synchronized(cryptoScopeLock) {
                        cryptoScopeMap[key] = WeakReference(scope)
                    }
                }
            }
        } finally {
            releaseScopeCreationLock(cryptoScopeCreationLocks, key, creationLock)
        }
    }

    fun getScope(jsLib: String?, coroutineContext: CoroutineContext?): ScriptBindings? {
        if (jsLib.isNullOrBlank()) return null
        val key = remoteJsLibCacheKey(jsLib)
        getCachedScope(key)?.let { return it }
        val creationLock = acquireScopeCreationLock(scopeCreationLocks, key)
        try {
            return synchronized(creationLock.monitor) {
                getCachedScope(key) ?: createScope().also { scope ->
                    installCryptoJs(scope, coroutineContext)
                    evaluateCompatibilityScript(scope, coroutineContext)
                    evaluateJsLib(jsLib, scope, coroutineContext)
                    preventExtensions(scope)
                    synchronized(scopeLock) {
                        scopeMap[key] = WeakReference(scope)
                    }
                }
            }
        } finally {
            releaseScopeCreationLock(scopeCreationLocks, key, creationLock)
        }
    }

    fun createFallbackScope(coroutineContext: CoroutineContext?): ScriptBindings =
        createScope().also { evaluateCompatibilityScript(it, coroutineContext) }

    fun remove(jsLib: String?) {
        if (jsLib.isNullOrBlank()) return
        val key = remoteJsLibCacheKey(jsLib)
        val creationLock = acquireScopeCreationLock(scopeCreationLocks, key)
        try {
            synchronized(creationLock.monitor) {
                parseJsLibMap(jsLib)?.values?.forEach { value ->
                    if (value.isAbsoluteHttpUrl()) {
                        remoteJsLibCacheStore.remove(
                            REMOTE_JS_LIB_CACHE_NAMESPACE,
                            remoteJsLibCacheKey(value),
                        )
                    }
                }
                synchronized(scopeLock) {
                    scopeMap.remove(key)
                }
                ScriptBindings.removeSharedGlobalStates("$key:")
            }
        } finally {
            releaseScopeCreationLock(scopeCreationLocks, key, creationLock)
        }
    }

    private fun getCachedScope(key: String): ScriptBindings? = synchronized(scopeLock) {
        val reference = scopeMap[key] ?: return@synchronized null
        reference.get() ?: run {
            scopeMap.remove(key)
            null
        }
    }

    private fun getCachedCryptoScope(key: CryptoScopeKey): ScriptBindings? =
        synchronized(cryptoScopeLock) {
            val reference = cryptoScopeMap[key] ?: return@synchronized null
            reference.get() ?: run {
                cryptoScopeMap.remove(key)
                null
            }
        }

    private fun getCompiledCryptoJs(): CompiledScript? {
        cryptoJsScript?.let { return it }
        val cryptoJs = loadCryptoJs() ?: return null
        synchronized(cryptoCompileLock) {
            cryptoJsScript?.let { return it }
            return RhinoScriptEngine.compile(cryptoJs).also { cryptoJsScript = it }
        }
    }

    private fun loadCryptoJs(): String? {
        cryptoJsText?.let { return it }
        synchronized(cryptoTextLock) {
            cryptoJsText?.let { return it }
            return try {
                cryptoJsTextProvider()?.also { cryptoJsText = it }
            } catch (error: Exception) {
                java.util.logging.Logger.getLogger("LegadoSource")
                    .warning("Unable to load pinned CryptoJS asset: ${error.message}")
                null
            }
        }
    }

    private fun createScope(): ScriptBindings =
        RhinoScriptEngine.getRuntimeScope(ScriptBindings())

    private fun installCryptoJs(scope: ScriptBindings, coroutineContext: CoroutineContext?) {
        getCompiledCryptoJs()?.let { evaluateCryptoJs(it, scope, coroutineContext) }
    }

    private fun evaluateCryptoJs(
        cryptoJs: CompiledScript,
        scope: ScriptBindings,
        coroutineContext: CoroutineContext?,
    ) {
        cryptoJs.eval(scope, coroutineContext)
        val secureRandomFunction = object : BaseFunction() {
            override fun call(
                cx: Context,
                callScope: VarScope,
                thisObj: Scriptable,
                args: Array<Any>,
            ): Any = secureRandom.nextInt().toDouble()
        }.apply {
            parentScope = scope
            prototype = ScriptableObject.getFunctionPrototype(scope)
        }
        ScriptableObject.putProperty(scope, SECURE_RANDOM_BINDING, secureRandomFunction)
        try {
            RhinoScriptEngine.eval(SECURE_RANDOM_PATCH, scope, coroutineContext)
        } finally {
            scope.delete(SECURE_RANDOM_BINDING)
        }
    }

    private fun evaluateCompatibilityScript(scope: ScriptBindings, coroutineContext: CoroutineContext?) {
        if (compatibilityScript.isNotBlank()) {
            RhinoScriptEngine.eval(compatibilityScript, scope, coroutineContext)
        }
    }

    private fun evaluateJsLib(
        jsLib: String,
        scope: ScriptBindings,
        coroutineContext: CoroutineContext?,
    ) {
        val jsMap = parseJsLibMap(jsLib)
        if (jsMap != null) {
            jsMap.values.forEach { value ->
                if (value.isAbsoluteHttpUrl()) {
                    val cacheKey = remoteJsLibCacheKey(value)
                    val js = remoteJsLibCacheStore.get(REMOTE_JS_LIB_CACHE_NAMESPACE, cacheKey)
                        ?: remoteJsLibFetcher(value).also {
                            remoteJsLibCacheStore.put(REMOTE_JS_LIB_CACHE_NAMESPACE, cacheKey, it)
                        }
                    RhinoScriptEngine.eval(js, scope, coroutineContext)
                }
            }
        } else {
            RhinoScriptEngine.eval(jsLib, scope, coroutineContext)
        }
    }

    private fun parseJsLibMap(jsLib: String): Map<String, String?>? {
        val root = runCatching { JsonParser.parseString(jsLib) }
            .getOrNull()
            ?.takeIf { it.isJsonObject }
            ?: return null
        return runCatching {
            // Pinned GSON uses LinkedTreeMap for Map<String, String>, so remote
            // jsLib entries execute in key order rather than source JSON order.
            sortedMapOf<String, String?>().apply {
                root.asJsonObject.entrySet().forEach { entry ->
                    val value = entry.value
                    put(
                        entry.key,
                        when {
                            value.isJsonNull -> null
                            value.isJsonPrimitive -> value.asString
                            else -> value.toString()
                        },
                    )
                }
            }
        }.getOrNull()
    }

    private fun preventExtensions(scope: ScriptBindings) {
        scope.globalThis.preventExtensions()
    }

    private fun <K : Any> acquireScopeCreationLock(
        locks: ConcurrentHashMap<K, ScopeCreationLock>,
        key: K,
    ): ScopeCreationLock = synchronized(locks) {
        locks.getOrPut(key) { ScopeCreationLock() }.also { it.users++ }
    }

    private fun <K : Any> releaseScopeCreationLock(
        locks: ConcurrentHashMap<K, ScopeCreationLock>,
        key: K,
        creationLock: ScopeCreationLock,
    ) {
        synchronized(locks) {
            creationLock.users--
            if (creationLock.users == 0 && locks[key] === creationLock) {
                locks.remove(key)
            }
        }
    }

    private class CryptoScopeKey(
        private val owner: Any,
        private val thread: Thread,
    ) {
        private val identityHash = 31 * System.identityHashCode(owner) + System.identityHashCode(thread)

        override fun hashCode(): Int = identityHash

        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            return other is CryptoScopeKey &&
                identityHash == other.identityHash &&
                owner === other.owner &&
                thread === other.thread
        }
    }

    private class ScopeCreationLock {
        val monitor = Any()
        var users = 0
    }

    private fun String.isAbsoluteHttpUrl(): Boolean =
        startsWith("http://", ignoreCase = true) || startsWith("https://", ignoreCase = true)

    private fun String?.isAbsoluteHttpUrl(): Boolean = this?.isAbsoluteHttpUrl() ?: false

    private companion object {
        // Pinned upstream SharedJsScope is a process-global object. Keep the weak LRU
        // scopes, CryptoJS compilation and creation locks shared across runtime instances.
        private val scopeMap = object : LinkedHashMap<String, WeakReference<ScriptBindings>>(16, 0.75f, true) {
            override fun removeEldestEntry(
                eldest: MutableMap.MutableEntry<String, WeakReference<ScriptBindings>>?,
            ): Boolean = size > 16
        }
        private val scopeLock = Any()
        private val scopeCreationLocks = ConcurrentHashMap<String, ScopeCreationLock>()

        private val cryptoScopeMap =
            object : LinkedHashMap<CryptoScopeKey, WeakReference<ScriptBindings>>(16, 0.75f, true) {
                override fun removeEldestEntry(
                    eldest: MutableMap.MutableEntry<CryptoScopeKey, WeakReference<ScriptBindings>>?,
                ): Boolean = size > 16
            }
        private val cryptoScopeLock = Any()
        private val cryptoScopeCreationLocks = ConcurrentHashMap<CryptoScopeKey, ScopeCreationLock>()
        private val secureRandom by lazy { SecureRandom() }

        @Volatile
        private var cryptoJsText: String? = null
        private val cryptoTextLock = Any()

        @Volatile
        private var cryptoJsScript: CompiledScript? = null
        private val cryptoCompileLock = Any()

        const val SECURE_RANDOM_BINDING = "__legadoSecureRandomInt"
        const val SECURE_RANDOM_PATCH = """
            CryptoJS.lib.WordArray.random = (function(nextInt) {
                return function(nBytes) {
                    var words = [];
                    for (var i = 0; i < nBytes; i += 4) {
                        words.push(nextInt());
                    }
                    return CryptoJS.lib.WordArray.create(words, nBytes);
                };
            })(__legadoSecureRandomInt);
        """
    }
}


/**
 * Process-wide entry point for the fixed-package SharedJsScope facade.
 * The first runtime manager owns the process-global cache backend, matching the
 * pinned singleton's one-store lifecycle across source runtime instances.
 */
internal object RhinoSharedJsScopeRegistry {
    private val installLock = Any()

    @Volatile
    private var installedManager: RhinoSharedJsScopeManager? = null

    fun install(manager: RhinoSharedJsScopeManager) {
        if (installedManager != null) return
        synchronized(installLock) {
            if (installedManager == null) installedManager = manager
        }
    }

    fun getScope(jsLib: String?, coroutineContext: CoroutineContext?): ScriptBindings? {
        if (jsLib.isNullOrBlank()) return null
        return requireManager().getScope(jsLib, coroutineContext)
    }

    fun getCryptoScope(owner: Any, coroutineContext: CoroutineContext?): ScriptBindings? =
        requireManager().getCryptoScope(owner, coroutineContext)

    fun remove(jsLib: String?) {
        if (jsLib.isNullOrBlank()) return
        installedManager?.remove(jsLib)
    }

    internal fun resetForTests() {
        synchronized(installLock) { installedManager = null }
    }

    private fun requireManager(): RhinoSharedJsScopeManager =
        installedManager ?: throw IllegalStateException(
            "SharedJsScope runtime has not been installed by an active source runtime",
        )
}
