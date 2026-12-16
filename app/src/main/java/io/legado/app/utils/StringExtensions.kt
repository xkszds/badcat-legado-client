package io.legado.app.utils

import io.legado.app.constant.AppPattern

fun CharSequence.toStringArray(): Array<String> {
    var codePointIndex = 0
    return try {
        Array(Character.codePointCount(this, 0, length)) {
            val start = codePointIndex
            codePointIndex = Character.offsetByCodePoints(this, start, 1)
            substring(start, codePointIndex)
        }
    } catch (_: Exception) {
        split("").toTypedArray()
    }
}

/** Pinned URL classification used by NetworkUtils and AnalyzeUrl. */
fun String?.isAbsUrl(): Boolean = this?.let {
    it.startsWith("http://", true) || it.startsWith("https://", true)
} ?: false

fun String?.isDataUrl(): Boolean = this?.let { AppPattern.dataUriRegex.matches(it) } ?: false

fun String?.isJson(): Boolean = this?.run {
    val str = trim()
    when {
        str.startsWith("{") && str.endsWith("}") -> true
        str.startsWith("[") && str.endsWith("]") -> true
        else -> false
    }
} ?: false

fun String?.isJsonObject(): Boolean = this?.run {
    val str = trim()
    str.startsWith("{") && str.endsWith("}")
} ?: false

fun String?.isJsonArray(): Boolean = this?.run {
    val str = trim()
    str.startsWith("[") && str.endsWith("]")
} ?: false

fun String?.isXml(): Boolean = this?.run {
    val str = trim()
    str.startsWith("<") && str.endsWith(">")
} ?: false
