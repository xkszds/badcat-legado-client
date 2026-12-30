package app.badcat.client.runtime

import app.badcat.engine.ProcessedBookContent
import io.legado.app.data.entities.ReplaceRule
import io.legado.app.help.book.BookContent

/**
 * Restores the pinned Android BookContent value from the platform-neutral cache
 * snapshot. The content processor is deliberately called with includeTitle=false:
 * [ProcessedBookContent.displayTitle] is the separately resolved chapter heading,
 * not BookContent.displayTitle, so the latter remains null exactly as upstream
 * ContentProcessor.getContent(includeTitle = false) returns it.
 *
 * Every persisted ReplaceRule field is copied. The editor-only previewText is
 * transient and the regex property is derived from pattern, so neither is part
 * of the content-processing result contract.
 */
internal fun ProcessedBookContent.toPinnedBookContentWithoutEmbeddedTitle(): BookContent =
    BookContent(
        sameTitleRemoved = sameTitleRemoved,
        textList = textList.toList(),
        effectiveReplaceRules = effectiveReplaceRules?.map { rule ->
            ReplaceRule(
                id = rule.id,
                name = rule.name,
                group = rule.group,
                pattern = rule.pattern,
                replacement = rule.replacement,
                scope = rule.scope,
                scopeTitle = rule.scopeTitle,
                scopeSource = rule.scopeSource,
                scopeContent = rule.scopeContent,
                excludeScope = rule.excludeScope,
                isEnabled = rule.isEnabled,
                isRegex = rule.isRegex,
                timeoutMillisecond = rule.timeoutMillisecond,
                order = rule.order,
            )
        },
        titleLength = titleLength,
        displayTitle = null,
    )
