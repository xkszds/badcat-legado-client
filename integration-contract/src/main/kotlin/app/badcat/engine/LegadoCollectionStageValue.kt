package app.badcat.engine

import java.util.concurrent.CancellationException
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

    /** AnalyzeRule.getWebJsResult parses JSON arrays; malformed JSON yields null and null entries survive until final unwrap. */
    data class WebJavaScriptObjects(
        val value: List<Map<String, Any?>?>?,
    ) : LegadoCollectionStageValue

    /**
     * Raw evalJS result. It may be a List, Array, Rhino NativeArray, or a scalar/object.
     * A Rhino adapter should preserve the original object and map NativeArray to
     * [NativeArrayValues] only when the runtime confirms that exact Rhino type.
     */
    data class JavaScriptValue(
        val value: Any?,
        /** Exact host Scriptable.NOT_FOUND singleton; compared by identity at final unwrap. */
        val scriptableNotFound: Any? = null,
    ) : LegadoCollectionStageValue

    /**
     * Explicit bridge for a Rhino NativeArray after host-side type recognition.
     * Keep the original host object for the next stage; use the extracted values
     * only for the final List/Array/NativeArray unwrap.
     */
    data class NativeArrayValues internal constructor(
        val value: List<Any?> = emptyList(),
        val nativeArray: Any? = null,
        /** Exact host Scriptable.NOT_FOUND singleton; compared by identity at final unwrap. */
        val scriptableNotFound: Any? = null,
        /** Read lazily after all SourceRule stages so later JS mutations remain visible. */
        internal val readValues: ((Any) -> List<Any?>)? = null,
    ) : LegadoCollectionStageValue

    companion object {
        /**
         * Convert a raw Rhino result for getElements without linking this JVM
         * contract module to the Android Rhino artifact. The host supplies the
         * exact Scriptable.NOT_FOUND singleton and a NativeArray reader.
         *
         * NativeArray is recognized only by the pinned runtime's exact class name.
         * Its raw identity is retained for the next stage; values are read only for
         * final collection unwrapping. Ordinary Lists/Arrays remain unchanged.
         */
        fun fromRhinoResult(
            value: Any?,
            scriptableNotFound: Any,
            readNativeArray: (Any) -> List<Any?>,
        ): EngineResult<LegadoCollectionStageValue> {
            if (value != null && value.javaClass.name == PINNED_NATIVE_ARRAY_CLASS) {
                // Defer reading until final unwrap: subsequent JS stages may mutate
                // the original NativeArray, and upstream reads its final contents.
                return EngineResult.Success(
                    NativeArrayValues(
                        nativeArray = value,
                        scriptableNotFound = scriptableNotFound,
                        readValues = readNativeArray,
                    ),
                )
            }
            return EngineResult.Success(JavaScriptValue(value, scriptableNotFound))
        }

        private const val PINNED_NATIVE_ARRAY_CLASS =
            "org.htmlunit.corejs.javascript.NativeArray"
    }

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
    fun unwrapFinalValues(): EngineResult<List<Any>> {
        val values: List<*> = try {
            when (val stage = this) {
                is CssElements -> stage.value
                is XPathNodes -> stage.value
                is JsonValues -> stage.value
                is RegexCaptureRows -> stage.value
                is WebJavaScriptObjects -> stage.value ?: emptyList<Any?>()
                is JavaScriptValue -> when (val raw = stage.value) {
                    is List<*> -> raw
                    is Array<*> -> raw.toList()
                    else -> emptyList<Any?>()
                }
                is NativeArrayValues -> {
                    val raw = stage.nativeArray
                    val reader = stage.readValues
                    if (raw != null && reader != null) reader(raw) else stage.value
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            return EngineResult.Failure(
                EngineErrorCode.UNKNOWN,
                "Legado collection final unwrap failed: " + (error.message ?: error.javaClass.simpleName),
                error,
            )
        }
        val notFound = when (this) {
            is JavaScriptValue -> scriptableNotFound
            is NativeArrayValues -> scriptableNotFound
            else -> null
        }
        val alreadyListResult = when (this) {
            is CssElements, is XPathNodes, is JsonValues, is RegexCaptureRows -> true
            is WebJavaScriptObjects -> this.value != null
            is JavaScriptValue -> this.value is List<*>
            // Upstream Array and NativeArray branches always allocate a new ArrayList.
            is NativeArrayValues -> false
        }
        if (alreadyListResult && values.none {
                it == null || it === MissingScriptValue || (notFound != null && it === notFound)
            }
        ) {
            // Upstream returns the original List instance when no null/NOT_FOUND
            // item needs filtering (Jsoup Elements is itself a List).
            @Suppress("UNCHECKED_CAST")
            return EngineResult.Success(values as List<Any>)
        }
        return EngineResult.Success(
            values.filterNotNull()
                .filterNot { it === MissingScriptValue || (notFound != null && it === notFound) }
                .map { it },
        )
    }
}

/** Adapter sentinel for Rhino Scriptable.NOT_FOUND; never stringify this value. */
object MissingScriptValue
