package io.legado.app.utils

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
