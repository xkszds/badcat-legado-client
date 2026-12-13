package app.badcat.engine

/**
 * Source-link resolution delegates to the pinned Legado NetworkUtils URL
 * reference semantics. It intentionally does not add a credential-free or
 * HTTP-only policy that the upstream URL resolver does not impose.
 */
object WebUrlResolver {
    fun resolve(baseUrl: String, value: String): String {
        require(value.isNotBlank()) { "URL reference must not be blank" }
        val trimmedValue = value.trim()
        val optionsSeparator = Regex(",\\s*(?=\\{)").findAll(trimmedValue).lastOrNull()
        val referenceText = optionsSeparator?.let {
            trimmedValue.substring(0, it.range.first).trim()
        } ?: trimmedValue
        val optionsSuffix = optionsSeparator?.let {
            trimmedValue.substring(it.range.first)
        }.orEmpty()
        return LegadoAnalyzeUrlAddressResolver.getAbsoluteUrl(baseUrl, referenceText) + optionsSuffix
    }
}
