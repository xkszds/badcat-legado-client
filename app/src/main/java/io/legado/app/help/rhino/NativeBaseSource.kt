package io.legado.app.help.rhino

import com.script.rhino.CatchableNativeJavaObject
import com.script.rhino.JavaObjectWrapFactory
import org.htmlunit.corejs.javascript.Scriptable
import org.htmlunit.corejs.javascript.VarScope

/**
 * Pinned Legado wrapper for the BaseSource JavaScript object.
 *
 * Source configuration is read through its properties, but JavaScript may only
 * assign the special `variable` property. The generated setX methods for other
 * properties are hidden so rules cannot mutate the source configuration object.
 */
class NativeBaseSource(scope: VarScope?, javaObject: Any, staticType: Class<*>?) :
    CatchableNativeJavaObject(scope, javaObject, staticType) {

    override fun has(name: String, start: Scriptable): Boolean {
        if (name != "setVariable" && name.length > 3 && name.startsWith("set")) {
            val propertyName = name.substring(3).replaceFirstChar { it.lowercase() }
            if (super.has(propertyName, start)) return false
        }
        return super.has(name, start)
    }

    override fun get(name: String, start: Scriptable): Any? {
        if (name != "setVariable" && name.length > 3 && name.startsWith("set")) {
            val propertyName = name.substring(3).replaceFirstChar { it.lowercase() }
            if (super.has(propertyName, start)) return NOT_FOUND
        }
        return super.get(name, start)
    }

    override fun put(name: String, start: Scriptable, value: Any?) {
        if (name == "variable") {
            super.put(name, start, value)
        }
    }

    companion object {
        val factory = JavaObjectWrapFactory { scope, javaObject, staticType ->
            NativeBaseSource(scope, javaObject, staticType)
        }
    }
}
