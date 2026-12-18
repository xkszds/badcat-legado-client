package io.legado.app.utils

import io.legado.app.constant.AppLog

object UrlUtil {
    private val suffixPattern = Regex("^[a-z\\d]+$", RegexOption.IGNORE_CASE)
    fun getSuffix(value: String, default: String? = null): String {
        val url = value.replace(Regex(",\\s*\\{.*$"), "")
        val suffix = url.substringAfterLast("/").substringBefore("?").substringBefore("#").substringAfterLast(".", "")
        return if (suffix.length > 5 || !suffix.matches(suffixPattern)) {
            if (default == null) AppLog.put("Cannot find legal suffix:\\n target: $value\\n suffix: $suffix")
            default ?: "ext"
        } else suffix
    }
}
