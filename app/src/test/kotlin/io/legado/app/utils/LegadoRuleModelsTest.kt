package io.legado.app.utils

import io.legado.app.data.entities.rule.BookInfoRule
import io.legado.app.data.entities.rule.ContentRule
import io.legado.app.data.entities.rule.ExploreRule
import io.legado.app.data.entities.rule.ReviewRule
import io.legado.app.data.entities.rule.SearchRule
import io.legado.app.data.entities.rule.TocRule
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LegadoRuleModelsTest {

    @Test
    fun allPinnedRuleModelsDecodeEmptyObjectsAndSerialize() {
        assertNotNull(INITIAL_GSON.fromJsonObject<BookInfoRule>("{}").getOrNull())
        assertNotNull(INITIAL_GSON.fromJsonObject<ContentRule>("{}").getOrNull())
        assertNotNull(INITIAL_GSON.fromJsonObject<ExploreRule>("{}").getOrNull())
        assertNotNull(INITIAL_GSON.fromJsonObject<ReviewRule>("{}").getOrNull())
        assertNotNull(INITIAL_GSON.fromJsonObject<SearchRule>("{}").getOrNull())
        assertNotNull(INITIAL_GSON.fromJsonObject<TocRule>("{}").getOrNull())
    }

    @Test
    fun ruleModelsAreRegisteredInThePinnedGsonInstance() {
        val json = GSON.toJson(SearchRule())
        assertTrue(json.startsWith("{"))
        assertNotNull(GSON.fromJsonObject<SearchRule>(json).getOrNull())
    }

    @Test
    fun splitNotBlankUsesPinnedTrimAndEmptyFiltering() {
        assertTrue("a, ,b".splitNotBlank(",").contentEquals(arrayOf("a", "b")))
        assertTrue("a;;b".splitNotBlank(Regex(";")).contentEquals(arrayOf("a", "b")))
    }
}
