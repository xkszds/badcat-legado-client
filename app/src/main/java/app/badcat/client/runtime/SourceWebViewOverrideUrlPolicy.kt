package app.badcat.client.runtime

/** Full-match URL interception used by Legado's webViewGetOverrideUrl helper. */
internal object SourceWebViewOverrideUrlPolicy {
    const val MAX_PATTERN_CHARS = 2_048

    fun compile(pattern: String): Regex {
        require(pattern.isNotBlank() && pattern.length <= MAX_PATTERN_CHARS) {
            "overrideUrlRegex is blank or exceeds the size limit"
        }
        return Regex(pattern)
    }

    fun matches(pattern: Regex, url: String): Boolean = pattern.matches(url)
}
