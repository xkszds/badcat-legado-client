package app.badcat.client.runtime

import app.badcat.engine.EngineErrorCode

/** Typed failure envelope for errors crossing the synchronous Rhino Java ABI. */
internal class RhinoHostFailure(
    val code: EngineErrorCode,
    message: String,
    cause: Throwable? = null,
) : RuntimeException(message, cause)
