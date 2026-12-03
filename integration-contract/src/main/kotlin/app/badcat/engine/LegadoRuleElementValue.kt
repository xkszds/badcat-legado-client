package app.badcat.engine

import com.google.gson.Gson

/** Typed Legado getElement/getElements result; parser values remain intact until host conversion. */
sealed interface LegadoRuleElementValue {
    fun legacyValue(): String
    data class JsonValue(val value: Any?) : LegadoRuleElementValue {
        override fun legacyValue(): String = Gson().toJson(value)
    }
    /** Retains the original JsoupXpath node, including text and attribute node kinds. */
    data class XPathNode(
        val node: Any,
        val isElement: Boolean,
        val isText: Boolean,
        val isString: Boolean,
        val isNumber: Boolean,
        val isBoolean: Boolean,
        val isDate: Boolean,
        val scalarValue: Any?,
        private val legacy: String,
    ) : LegadoRuleElementValue {
        override fun legacyValue(): String = legacy
    }
    data class CssElement(val html: String) : LegadoRuleElementValue {
        override fun legacyValue(): String = html
    }
    data class RegexCapture(val value: String, val groups: List<String>) : LegadoRuleElementValue {
        override fun legacyValue(): String = value
    }
}
