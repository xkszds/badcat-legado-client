package app.badcat.client.runtime

import app.badcat.engine.EffectiveReplaceRuleSnapshot
import app.badcat.engine.ProcessedBookContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotSame
import org.junit.Test

class LegadoPageBookContentAdapterTest {
    @Test
    fun restoresEveryPersistedReplaceRuleFieldAndKeepsChapterTitleSeparate() {
        val sourceText = mutableListOf("paragraph one", "paragraph two")
        val sourceRules = listOf(
            EffectiveReplaceRuleSnapshot(
                id = 42L,
                name = "content cleanup",
                group = "group-a",
                pattern = "old",
                replacement = "new",
                scope = "book-name",
                scopeTitle = true,
                scopeSource = true,
                scopeContent = false,
                excludeScope = "excluded-book",
                isEnabled = false,
                isRegex = false,
                timeoutMillisecond = 7654L,
                order = 17,
            ),
        )
        val processed = ProcessedBookContent(
            sameTitleRemoved = true,
            textList = sourceText,
            effectiveReplaceRules = sourceRules,
            titleLength = 23,
            displayTitle = "Separate chapter heading",
        )

        val restored = processed.toPinnedBookContentWithoutEmbeddedTitle()

        assertEquals(true, restored.sameTitleRemoved)
        assertEquals(sourceText, restored.textList)
        assertNotSame(sourceText, restored.textList)
        assertEquals(23, restored.titleLength)
        assertNull(restored.displayTitle)
        val rule = restored.effectiveReplaceRules!!.single()
        assertEquals(42L, rule.id)
        assertEquals("content cleanup", rule.name)
        assertEquals("group-a", rule.group)
        assertEquals("old", rule.pattern)
        assertEquals("new", rule.replacement)
        assertEquals("book-name", rule.scope)
        assertEquals(true, rule.scopeTitle)
        assertEquals(true, rule.scopeSource)
        assertEquals(false, rule.scopeContent)
        assertEquals("excluded-book", rule.excludeScope)
        assertEquals(false, rule.isEnabled)
        assertEquals(false, rule.isRegex)
        assertEquals(7654L, rule.timeoutMillisecond)
        assertEquals(17, rule.order)
    }

    @Test
    fun preservesNullAndEmptyEffectiveRuleCollections() {
        val base = ProcessedBookContent(
            sameTitleRemoved = false,
            textList = listOf("body"),
            effectiveReplaceRules = null,
        )
        assertNull(base.toPinnedBookContentWithoutEmbeddedTitle().effectiveReplaceRules)

        val empty = base.copy(effectiveReplaceRules = emptyList())
            .toPinnedBookContentWithoutEmbeddedTitle()
        assertNotNull(empty.effectiveReplaceRules)
        assertEquals(emptyList<Any>(), empty.effectiveReplaceRules)
    }
}
