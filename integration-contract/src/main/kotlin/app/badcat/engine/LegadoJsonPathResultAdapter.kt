package app.badcat.engine

import com.jayway.jsonpath.JsonPath
import com.jayway.jsonpath.ReadContext

/**
 * Narrow result-shape adapter for the pinned AnalyzeByJSonPath APIs.
 *
 * It deliberately does not parse SourceRule syntax, interpolate embedded rules,
 * combine branches, or connect a production Rhino host. It only preserves the
 * distinction between getString(), getStringList(), and getList() after a
 * JSONPath read has produced its raw value.
 */
object LegadoJsonPathResultAdapter {

    /** Mirrors AnalyzeByJSonPath.parse: reuse ReadContext, parse String, parse other objects directly. */
    fun parse(payload: Any): ReadContext = when (payload) {
        is ReadContext -> payload
        is String -> JsonPath.parse(payload)
        else -> JsonPath.parse(payload)
    }

    /** Exposes the uncoerced JSONPath result for host adapters and contract tests. */
    fun readRaw(payload: Any, expression: String): EngineResult<Any?> {
        val path = expression.trim()
        if (path.isEmpty()) {
            return EngineResult.Failure(
                EngineErrorCode.UNSUPPORTED_RULE,
                "JSONPath result path is blank",
            )
        }
        return try {
            EngineResult.Success(parse(payload).read<Any?>(path))
        } catch (error: Exception) {
            EngineResult.Failure(
                EngineErrorCode.PARSE,
                "JSONPath raw result read failed: ${error.message ?: error::class.java.simpleName}",
                error,
            )
        }
    }

    /**
     * Mirrors AnalyzeByJSonPath.getString's single-path value conversion:
     * List values join with newline; every other value uses toString(), including null.
     */
    fun getString(payload: Any, expression: String): EngineResult<String> =
        when (val raw = readRaw(payload, expression)) {
            is EngineResult.Failure -> EngineResult.Success("")
            is EngineResult.Success -> EngineResult.Success(
                if (raw.value is List<*>) {
                    raw.value.joinToString("\n") { it.toString() }
                } else {
                    raw.value.toString()
                },
            )
        }

    /**
     * Mirrors AnalyzeByJSonPath.getStringList's single-path conversion:
     * List items are individually stringified; a scalar (including null) becomes
     * one string item. This is intentionally different from getList(). Read errors\n     * return an empty list, matching the upstream catch-and-default behavior.
     */
    fun getStringList(payload: Any, expression: String): EngineResult<List<String>> =
        when (val raw = readRaw(payload, expression)) {
            is EngineResult.Failure -> EngineResult.Success(emptyList())
            is EngineResult.Success -> EngineResult.Success(
                if (raw.value is List<*>) {
                    raw.value.map { it.toString() }
                } else {
                    listOf(raw.value.toString())
                },
            )
        }

    /**
     * Mirrors AnalyzeByJSonPath.getObject: return the raw selected object without coercion.
     * Unlike getList, this API does not convert read failures into an empty collection.
     */
    fun getObject(payload: Any, expression: String): EngineResult<Any?> =
        readRaw(payload, expression)

    /**
     * Mirrors AnalyzeByJSonPath.getList's collection boundary:
     * only a List is copied into an ArrayList; scalar, array, or other values
     * do not get coerced into a collection.
     */
    fun getList(payload: Any, expression: String): EngineResult<List<Any?>> =
        when (val raw = readRaw(payload, expression)) {
            is EngineResult.Failure -> EngineResult.Success(emptyList())
            is EngineResult.Success -> EngineResult.Success(
                if (raw.value is List<*>) ArrayList<Any?>(raw.value.map { it }) else emptyList(),
            )
        }
}
