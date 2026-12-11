package app.badcat.engine

import org.jsoup.select.Elements
import org.seimicrawler.xpath.JXNode

/**
 * Type-preserving intermediate values for the pinned AnalyzeRule.getElements pipeline.
 *
 * Each SourceRule stage returns its native collection shape. The next stage receives
 * [valueForNextStage] unchanged; callers must not stringify these values as a generic
 * normalization step. This is deliberately separate from scalar getString/makeUpRule.
 */
sealed interface LegadoCollectionStageValue {
    /** AnalyzeByJSoup.getElements returns Jsoup Elements, not serialized HTML strings. */
    data class CssElements(val value: Elements) : LegadoCollectionStageValue

    /** AnalyzeByXPath.getElements returns JXNode values (Element/String/Number/Boolean/Date). */
    data class XPathNodes(val value: List<JXNode>) : LegadoCollectionStageValue

    /** AnalyzeByJSonPath.getList returns its selected List<Any?> values. */
    data class JsonValues(val value: List<Any?>) : LegadoCollectionStageValue

    /** AnalyzeByRegex.getElements preserves each match as [group0, group1, ...]. */
    data class RegexCaptureRows(val value: List<List<String>>) : LegadoCollectionStageValue

    /** AnalyzeRule.getWebJsResult parses the WebView result as List<Map<String, Any?>>. */
    data class WebJavaScriptObjects(
        val value: List<Map<String, Any?>>,
    ) : LegadoCollectionStageValue

    /**
     * Raw evalJS result. It may be a List, Array, Rhino NativeArray, or a scalar/object.
     * A Rhino adapter should preserve the original object and map NativeArray to
     * [NativeArrayValues] only when the runtime confirms that exact Rhino type.
     */
    data class JavaScriptValue(val value: Any?) : LegadoCollectionStageValue

    /**
     * Explicit bridge for a Rhino NativeArray after host-side type recognition.
     * Keep the original host object for the next stage; use the extracted values
     * only for the final List/Array/NativeArray unwrap.
     */
    data class NativeArrayValues(
        val value: List<Any?>,
        val nativeArray: Any? = null,
    ) : LegadoCollectionStageValue

    /**
     * Return the exact typed payload that the next AnalyzeRule stage must consume.
     * No HTML/JSON/node/script value is converted to String here.
     */
    fun valueForNextStage(): Any? = when (val stage = this) {
        is CssElements -> stage.value
        is XPathNodes -> stage.value
        is JsonValues -> stage.value
        is RegexCaptureRows -> stage.value
        is WebJavaScriptObjects -> stage.value
        is JavaScriptValue -> stage.value
        is NativeArrayValues -> stage.nativeArray ?: stage.value
    }

    /**
     * Mirror the final getElements unwrap: List, Array and NativeArray become a list;
     * scalar/object values become empty. Null and Scriptable.NOT_FOUND (represented by
     * [MissingScriptValue] at the Rhino boundary) are removed without stringification.
     */
    fun unwrapFinalValues(): List<Any> {
        val values: List<*> = when (val stage = this) {
            is CssElements -> stage.value.toList()
            is XPathNodes -> stage.value
            is JsonValues -> stage.value
            is RegexCaptureRows -> stage.value
            is WebJavaScriptObjects -> stage.value
            is JavaScriptValue -> when (val raw = stage.value) {
                is List<*> -> raw
                is Array<*> -> raw.toList()
                else -> emptyList<Any?>()
            }
            is NativeArrayValues -> stage.value
        }
        return values.filterNotNull()
            .filterNot { it === MissingScriptValue }
            .map { it }
    }
}

/** Adapter sentinel for Rhino Scriptable.NOT_FOUND; never stringify this value. */
object MissingScriptValue
