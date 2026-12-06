package app.badcat.client.runtime

import com.script.ScriptBindings
import com.script.rhino.RhinoScriptEngine
import org.htmlunit.corejs.javascript.BaseFunction
import org.htmlunit.corejs.javascript.Context
import org.htmlunit.corejs.javascript.Scriptable
import org.htmlunit.corejs.javascript.ScriptableObject
import org.htmlunit.corejs.javascript.VarScope
import java.security.SecureRandom

/** Installs the exact pinned CryptoJS asset and Legado's SecureRandom-backed WordArray.random patch. */
internal object LegadoCryptoJsInstaller {
    suspend fun install(scope: ScriptBindings, cryptoJsScript: String) {
        if (cryptoJsScript.isBlank()) return
        require(cryptoJsScript.length <= MAX_CRYPTO_JS_CHARS) {
            "Pinned CryptoJS asset exceeds the allowed size"
        }
        RhinoScriptEngine.evalSuspend(cryptoJsScript, scope)
        val secureRandom = SecureRandom()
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
            RhinoScriptEngine.evalSuspend(SECURE_RANDOM_PATCH, scope)
        } finally {
            scope.delete(SECURE_RANDOM_BINDING)
        }
    }

    private const val MAX_CRYPTO_JS_CHARS = 256 * 1024
    private const val SECURE_RANDOM_BINDING = "__legadoSecureRandomInt"
    private const val SECURE_RANDOM_PATCH = """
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