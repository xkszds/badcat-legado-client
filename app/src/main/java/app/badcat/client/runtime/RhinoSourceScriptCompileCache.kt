package app.badcat.client.runtime

import com.script.CompiledScript
import com.script.rhino.RhinoScriptEngine
import org.htmlunit.corejs.javascript.VarScope
import java.util.LinkedHashMap

/**
 * Legado JsSourceEngine's bounded compiled-script cache (64 entries), shared across sources.
 * ScriptBindings remain fresh per invocation; only immutable compiled programs are reused.
 */
internal object RhinoSourceScriptCompileCache {
    private val scripts = object : LinkedHashMap<String, CompiledScript>(64, 0.75f, true) {
        override fun removeEldestEntry(
            eldest: MutableMap.MutableEntry<String, CompiledScript>?,
        ): Boolean = size > 64
    }

    suspend fun evalSuspend(script: String, scope: VarScope): Any? {
        val compiled = synchronized(scripts) {
            scripts[script] ?: RhinoScriptEngine.compile(script).also { scripts[script] = it }
        }
        return compiled.evalSuspend(scope)
    }

    fun clear() {
        synchronized(scripts) { scripts.clear() }
    }
}
