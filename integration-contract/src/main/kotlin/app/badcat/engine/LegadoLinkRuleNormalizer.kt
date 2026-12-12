package app.badcat.engine

/**
 * Shared normalization for chapter and TOC link selectors.
 * Keep this behavior in one place so both stages interpret link attributes identically.
 */
internal fun normalizeLegadoLinkExpression(expression: String): String =
    LegadoRuleReplacement.transformExpression(expression) { raw ->
        val rule = raw.trim()
        val explicitPath = rule.startsWith("@regex:", true) || rule.startsWith("@xpath:", true) ||
            rule.startsWith("@jsonpath:", true) || rule.startsWith("@json:", true) ||
            rule.startsWith("/") || rule.startsWith("$")
        if (explicitPath) rule else {
            val normalized = rule
                .replace(Regex("@href$", RegexOption.IGNORE_CASE), "@attr(href)")
                .replace(Regex("@src$", RegexOption.IGNORE_CASE), "@attr(src)")
            val suffix = normalized.substringAfterLast("@", "").lowercase()
            if (suffix in setOf("text", "owntext", "html", "attr(href)", "attr(src)") ||
                normalized.contains("@attr(", true)
            ) normalized else "$normalized@attr(href)"
        }
    }
