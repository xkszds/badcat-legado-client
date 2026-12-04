package app.badcat.client

import app.badcat.engine.BookSource
import org.junit.Assert.assertEquals
import org.junit.Test

class SourceSearchScopeFilterTest {
    private val sources = listOf(
        BookSource(id = "https://one.example/", name = "One", baseUrl = "https://one.example/", group = "男频；玄幻"),
        BookSource(id = "https://two.example/", name = "Two", baseUrl = "https://two.example/", group = "女频;言情"),
        BookSource(id = "https://three.example/", name = "Three", baseUrl = "https://three.example/", group = "玄幻"),
    )

    @Test
    fun blankScopeKeepsAllSources() {
        assertEquals(sources, SourceSearchScopeFilter.apply(sources, null))
        assertEquals(sources, SourceSearchScopeFilter.apply(sources, "  "))
    }

    @Test
    fun sourceScopeMatchesExactSourceUrlAfterDisplayNameSeparator() {
        assertEquals(
            listOf(sources[1]),
            SourceSearchScopeFilter.apply(sources, "Two::https://two.example/"),
        )
    }

    @Test
    fun groupScopeMatchesAnyExactCommaSeparatedGroup() {
        assertEquals(
            listOf(sources[0], sources[2]),
            SourceSearchScopeFilter.apply(sources, "玄幻,男频"),
        )
    }

    @Test
    fun sourceGroupsAcceptAllPinnedLegadoGroupSeparators() {
        val mixed = listOf(
            BookSource(id = "a", name = "A", baseUrl = "https://a.example/", group = "男频,玄幻"),
            BookSource(id = "b", name = "B", baseUrl = "https://b.example/", group = "女频；言情"),
            BookSource(id = "c", name = "C", baseUrl = "https://c.example/", group = "都市;现实"),
            BookSource(id = "d", name = "D", baseUrl = "https://d.example/", group = "科幻，奇幻"),
        )
        assertEquals(listOf(mixed[0]), SourceSearchScopeFilter.apply(mixed, "男频"))
        assertEquals(listOf(mixed[1]), SourceSearchScopeFilter.apply(mixed, "言情"))
        assertEquals(listOf(mixed[2]), SourceSearchScopeFilter.apply(mixed, "现实"))
        assertEquals(listOf(mixed[3]), SourceSearchScopeFilter.apply(mixed, "奇幻"))
    }

    @Test
    fun unknownScopeFallsBackToAllSourcesLikePinnedLegado() {
        assertEquals(sources, SourceSearchScopeFilter.apply(sources, "不存在的分组"))
        assertEquals(sources, SourceSearchScopeFilter.apply(sources, "Unknown::https://missing.example/"))
    }
}
