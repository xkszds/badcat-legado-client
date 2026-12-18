package io.legado.app.exception

/** Pinned Legado exception used when a source returns no chapters. */
class TocEmptyException(msg: String) : NoStackTraceException(msg)
