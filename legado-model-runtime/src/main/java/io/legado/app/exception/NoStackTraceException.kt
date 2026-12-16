package io.legado.app.exception

/** Pinned Legado exception that intentionally suppresses stack-trace allocation. */
open class NoStackTraceException(msg: String) : Exception(msg) {
    override fun fillInStackTrace(): Throwable {
        stackTrace = emptyStackTrace
        return this
    }

    companion object {
        private val emptyStackTrace = emptyArray<StackTraceElement>()
    }
}
