@file:Suppress("unused")

package io.legado.app.exception

/** Upstream source request-rate admission delay. */
class ConcurrentException(msg: String, val waitTime: Long) : NoStackTraceException(msg)
