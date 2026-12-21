package io.legado.app.exception

/** Raised when a local text book contains no readable bytes. */
class EmptyFileException(message: String) : NoStackTraceException(message)
