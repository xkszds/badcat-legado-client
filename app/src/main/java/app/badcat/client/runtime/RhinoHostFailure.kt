package app.badcat.client.runtime

import app.badcat.engine.EngineErrorCode
import app.badcat.engine.EngineResult
import kotlin.coroutines.cancellation.CancellationException

/** Typed failure envelope for errors crossing the synchronous Rhino Java ABI. */
internal class RhinoHostFailure(
    val code: EngineErrorCode,
    message: String,
    cause: Throwable? = null,
) : RuntimeException(message, cause)

/** Preserve typed request failures and cancellation when a synchronous Rhino helper must throw. */
internal fun EngineResult.Failure.rethrowAsRhinoHostFailure(): Nothing {
    val seen = java.util.Collections.newSetFromMap(
        java.util.IdentityHashMap<Throwable, Boolean>(),
    )
    var current = cause
    while (current != null && seen.add(current)) {
        if (current is CancellationException) throw current
        current = current.cause
    }
    if (code == EngineErrorCode.CANCELLED) {
        throw CancellationException(message).also { cancellation ->
            cause?.let(cancellation::initCause)
        }
    }
    throw RhinoHostFailure(code, message, cause)
}
