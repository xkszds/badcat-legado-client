package app.badcat.client.runtime

import app.badcat.engine.LegadoBookSource
import app.badcat.engine.LegadoBookSourceCodec
import com.google.gson.JsonParser
import com.google.gson.JsonObject
import com.google.gson.JsonArray
import com.script.ScriptBindings
import com.script.rhino.RhinoScriptEngine
import kotlinx.coroutines.withTimeout
import org.htmlunit.corejs.javascript.Context
import org.htmlunit.corejs.javascript.Function
import org.htmlunit.corejs.javascript.Scriptable
import org.htmlunit.corejs.javascript.ScriptableObject
import org.htmlunit.corejs.javascript.VarScope
import org.htmlunit.corejs.javascript.Undefined

/**
 * Content-sniffed importer for the pinned Legado JavaScript BookSource shape.
 *
 * Top-level code is executed by the pinned Rhino engine in a fresh isolated
 * standard scope. The engine's ClassShutter remains active; no Android Context,
 * unrestricted Java bridge, WebView or app services are injected here.
 */
class LegadoJsBookSourceExtractor(
    private val maxScriptChars: Int = DEFAULT_MAX_SCRIPT_CHARS,
    private val timeoutMillis: Long = DEFAULT_TIMEOUT_MILLIS,
    private val cryptoJsScript: String? = null,
) {
    init {
        require(maxScriptChars in 1..DEFAULT_MAX_SCRIPT_CHARS)
        require(timeoutMillis in 1L..MAX_TIMEOUT_MILLIS)
    }

    suspend fun extract(text: String): LegadoBookSource {
        val script = text.trim()
        require(script.isNotEmpty()) { "JS book-source text is empty" }
        require(script.length <= maxScriptChars) { "JS book-source text exceeds the size limit" }

        return withTimeout(timeoutMillis) {
            val scope = newRestrictedScope()
            val variableScope = scope as VarScope
            cryptoJsScript?.takeIf { it.isNotBlank() }?.let {
                LegadoCryptoJsInstaller.install(scope, it)
            }
            RhinoScriptEngine.evalSuspend(script, scope)

            val configName = findConfigName(variableScope)
            val serialized = RhinoScriptEngine.evalSuspend("JSON.stringify($configName)", scope)
                as? String
                ?: throw IllegalArgumentException("$configName configuration cannot be serialized")
            val config = runCatching {
                JsonParser.parseString(serialized).asJsonObject
            }.getOrElse {
                throw IllegalArgumentException("$configName configuration must be a JSON object", it)
            }

            val sourceType = config.get("bookSourceType")
                ?.takeUnless { it.isJsonNull }
                ?.let { runCatching { it.asInt }.getOrDefault(0) }
                ?: 0
            val requiredFunctions = if (sourceType == FILE_SOURCE_TYPE) {
                FILE_REQUIRED_FUNCTIONS
            } else {
                BOOK_REQUIRED_FUNCTIONS
            }
            requiredFunctions.forEach { name ->
                require(ScriptableObject.getProperty(variableScope, name) is Function) {
                    "JS book source is missing required function: $name"
                }
            }

            val exploreUrl = config.get("exploreUrl")
            val hasExplore = exploreUrl != null && !exploreUrl.isJsonNull &&
                !(exploreUrl.isJsonArray && exploreUrl.asJsonArray.isEmpty)
            if (hasExplore) {
                require(ScriptableObject.getProperty(variableScope, "explore") is Function) {
                    "JS book source declares exploreUrl but has no explore function"
                }
            }

            val maxBatchSize = readMaxBatchSize(config)
            normalizeExploreUrl(config)
            normalizeLoginUi(config)
            validateLoginFunctions(config, variableScope)
            validateReviewFunctions(variableScope)

            // These fields are represented by executable top-level JS functions
            // in a JS source, not by JSON rule objects. Match upstream stripping.
            STRIPPED_RULE_FIELDS.forEach(config::remove)
            config.remove("maxBatchSize")
            if (maxBatchSize != null) {
                require(ScriptableObject.getProperty(variableScope, "getContentBatch") is Function) {
                    "JS source declares maxBatchSize but has no getContentBatch function"
                }
                config.add("ruleContent", JsonObject().apply {
                    addProperty("maxBatchSize", maxBatchSize)
                })
            } else {
                require(ScriptableObject.getProperty(variableScope, "getContentBatch") !is Function) {
                    "JS source declares getContentBatch but has no config.maxBatchSize"
                }
            }
            config.addProperty("mainJs", script)
            val source = LegadoBookSourceCodec.decode(config.toString()).single()
            require(source.sourceId.isNotBlank()) { "JS book source bookSourceUrl must not be blank" }
            require(source.name.isNotBlank()) { "JS book source bookSourceName must not be blank" }
            source
        }
    }

    private fun readMaxBatchSize(config: com.google.gson.JsonObject): Int? {
        val element = config.get("maxBatchSize") ?: return null
        val size = runCatching {
            require(element.isJsonPrimitive && element.asJsonPrimitive.isNumber)
            element.asBigDecimal.intValueExact()
        }.getOrNull() ?: throw IllegalArgumentException("config.maxBatchSize must be an integer")
        require(size > 1) { "config.maxBatchSize must be greater than 1" }
        return size.coerceAtMost(MAX_CONTENT_BATCH_SIZE)
    }

    private fun normalizeExploreUrl(config: JsonObject) {
        val element = config.get("exploreUrl") ?: return
        if (!element.isJsonArray) return
        val array = element.asJsonArray
        if (array.size() == 0) {
            config.remove("exploreUrl")
            return
        }
        array.forEachIndexed { index, item ->
            val title = runCatching { item.asJsonObject.get("title")?.asString }.getOrNull()
            require(!title.isNullOrBlank()) { "exploreUrl item " + (index + 1) + " is missing title" }
        }
        config.addProperty("exploreUrl", array.toString())
    }

    private fun normalizeLoginUi(config: JsonObject) {
        val element = config.get("loginUi") ?: return
        if (element.isJsonPrimitive && element.asJsonPrimitive.isString) {
            if (element.asString.filterNot { it.isWhitespace() } == "[]") config.remove("loginUi")
            return
        }
        if (!element.isJsonArray) return
        val array = element.asJsonArray
        if (array.size() == 0) {
            config.remove("loginUi")
            return
        }
        array.forEachIndexed { index, item ->
            val name = runCatching { item.asJsonObject.get("name")?.asString }.getOrNull()
            require(!name.isNullOrBlank()) { "loginUi item " + (index + 1) + " is missing name" }
        }
        config.addProperty("loginUi", array.toString())
    }

    private fun validateLoginFunctions(config: JsonObject, scope: VarScope) {
        val loginUiFunction = ScriptableObject.getProperty(scope, "loginUi")
        val loginActionFunction = ScriptableObject.getProperty(scope, "loginAction")
        val loginFunction = ScriptableObject.getProperty(scope, "login")
        val loginUiValue = config.get("loginUi")?.takeUnless { it.isJsonNull }?.let {
            if (it.isJsonPrimitive) it.asString else it.toString()
        }.orEmpty()
        if (loginUiFunction is Function) {
            require(loginUiValue.isBlank()) { "loginUi function and config.loginUi data are mutually exclusive" }
            require(loginActionFunction is Function) { "JS source loginUi function requires loginAction" }
            config.addProperty("loginUi", LOGIN_UI_V2_MARKER)
        } else if (loginUiValue.isNotBlank()) {
            require(loginFunction is Function) { "JS source config.loginUi requires login function" }
        }
    }

    private fun validateReviewFunctions(scope: VarScope) {
        val summary = ScriptableObject.getProperty(scope, "getReviewSummary")
        val detail = ScriptableObject.getProperty(scope, "getReviewDetail")
        val replies = ScriptableObject.getProperty(scope, "getReviewReplies")
        val hasSummary = summary !== Scriptable.NOT_FOUND
        val hasDetail = detail !== Scriptable.NOT_FOUND
        val hasReplies = replies !== Scriptable.NOT_FOUND
        require(!hasSummary || summary is Function) { "getReviewSummary must be a function" }
        require(!hasDetail || detail is Function) { "getReviewDetail must be a function" }
        require(!hasReplies || replies is Function) { "getReviewReplies must be a function" }
        require(hasSummary == hasDetail) {
            "getReviewSummary and getReviewDetail must be declared together"
        }
        require(!hasReplies || (hasSummary && hasDetail)) {
            "getReviewReplies requires getReviewSummary and getReviewDetail"
        }
    }

    private fun newRestrictedScope(): ScriptBindings {
        val scope = RhinoScriptEngine.getRuntimeScope(ScriptBindings())
        // Rhino's general Legado scope exposes Java package globals. JS-source
        // extraction only needs ECMAScript built-ins, so shadow every package
        // alias and Java interop constructor with JavaScript undefined before
        // the untrusted script runs.
        listOf(
            "Packages", "java", "javax", "org", "com", "edu", "net",
            "Java", "JavaAdapter", "JavaImporter", "importPackage", "importClass",
        ).forEach { name ->
            scope[name] = Undefined.instance
        }
        return scope
    }

    private fun findConfigName(scope: VarScope): String {
        val config = ScriptableObject.getProperty(scope, CONFIG_PROPERTY)
        val legacy = ScriptableObject.getProperty(scope, LEGACY_CONFIG_PROPERTY)
        val hasConfig = config != null && config !== Scriptable.NOT_FOUND
        val hasLegacy = legacy != null && legacy !== Scriptable.NOT_FOUND

        if (hasConfig && (!hasLegacy || isCompleteConfig(config))) return CONFIG_PROPERTY
        if (hasLegacy) return LEGACY_CONFIG_PROPERTY
        throw IllegalArgumentException("JS book source is missing top-level config (legacy source is also supported)")
    }

    private fun isCompleteConfig(value: Any?): Boolean {
        val objectValue = value as? Scriptable ?: return false
        val url = ScriptableObject.getProperty(objectValue, "bookSourceUrl")
        val name = ScriptableObject.getProperty(objectValue, "bookSourceName")
        return url != null && url !== Scriptable.NOT_FOUND && Context.toString(url).isNotBlank() &&
            name != null && name !== Scriptable.NOT_FOUND && Context.toString(name).isNotBlank()
    }

    private companion object {
        const val CONFIG_PROPERTY = "config"
        const val LEGACY_CONFIG_PROPERTY = "source"
        const val FILE_SOURCE_TYPE = 3
        const val MAX_CONTENT_BATCH_SIZE = 50
        const val LOGIN_UI_V2_MARKER = """{"version":2}"""
        const val DEFAULT_MAX_SCRIPT_CHARS = 1024 * 1024
        const val DEFAULT_TIMEOUT_MILLIS = 8_000L
        const val MAX_TIMEOUT_MILLIS = 30_000L
        val BOOK_REQUIRED_FUNCTIONS = listOf("search", "getChapters", "getContent")
        val FILE_REQUIRED_FUNCTIONS = listOf("search", "getBookInfo")
        val STRIPPED_RULE_FIELDS = listOf(
            "mainJs", "ruleSearch", "ruleExplore", "ruleBookInfo",
            "ruleToc", "ruleContent", "ruleReview",
        )
    }
}