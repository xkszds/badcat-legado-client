package io.legado.app.utils

val Throwable.stackTraceStr: String
    get() {
        val trace = stackTraceToString()
        return if (trace.isNotEmpty()) trace else localizedMessage ?: "noErrorMsg"
    }
