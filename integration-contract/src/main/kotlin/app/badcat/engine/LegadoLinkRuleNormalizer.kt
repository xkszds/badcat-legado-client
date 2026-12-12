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
            val suffix = rule.substringAfterLast("@", "").lowercase()
            if (suffix in setOf("text", "owntext", "html", "href", "src")) {
                rule
            } else {
                "$rule@href"
            }
        }
    }
