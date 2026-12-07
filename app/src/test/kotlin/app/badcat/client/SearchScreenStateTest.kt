package app.badcat.client

import app.badcat.engine.BookCandidate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchScreenStateTest {

    @Test
    fun completedSearchStateRoundTripsAllVisibleNavigationState() {
        val expected = SearchScreenState(
            query = "三体",
            contentType = "小说",
            page = 3,
            selectedSourcePosition = 2,
            results = listOf(
                BookCandidate(
                    sourceId = "source-a",
                    name = "三体",
                    author = "刘慈欣",
                    bookUrl = "https://example.test/book/1",
                    coverUrl = "https://example.test/cover.jpg",
                    latestChapter = "终章",
                    intro = "科幻小说",
                    status = "完结",
                ),
            ),
            failures = listOf("source-b：请求超时"),
            hasCompletedSnapshot = true,
            scrollY = 428,
        )
        val actual = SearchScreenStateCodec.decode(SearchScreenStateCodec.encode(expected))
        assertEquals(expected, actual)
        assertFalse(actual!!.shouldRetrySearchAfterRestore)
    }

    @Test
    fun incompleteSearchRetainsQueryAndPartialRowsAndRemainsRetryable() {
        val expected = SearchScreenState(
            query = "流浪地球",
            contentType = "综合",
            page = 2,
            results = listOf(
                BookCandidate(
                    sourceId = "source-a",
                    name = "流浪地球",
                    bookUrl = "https://example.test/book/2",
                ),
            ),
            hasCompletedSnapshot = false,
            scrollY = 96,
        )
        val actual = SearchScreenStateCodec.decode(SearchScreenStateCodec.encode(expected))
        assertEquals(expected, actual)
        assertTrue(actual!!.shouldRetrySearchAfterRestore)
    }

    @Test
    fun emptyIncompleteSearchSnapshotStillRetainsQueryAndCanBeRetried() {
        val expected = SearchScreenState(
            query = "三体",
            contentType = "小说",
            page = 1,
            results = emptyList(),
            failures = emptyList(),
            hasCompletedSnapshot = false,
            scrollY = 0,
        )
        val actual = SearchScreenStateCodec.decode(SearchScreenStateCodec.encode(expected))
        assertEquals(expected, actual)
        assertTrue(actual!!.shouldRetrySearchAfterRestore)
    }

    @Test
    fun emptyQueryInIncompleteSnapshotDoesNotScheduleKeywordSearchRetry() {
        val expected = SearchScreenState(
            query = "",
            contentType = "综合",
            page = 1,
            results = emptyList(),
            failures = emptyList(),
            hasCompletedSnapshot = false,
            scrollY = 0,
        )
        val actual = SearchScreenStateCodec.decode(SearchScreenStateCodec.encode(expected))
        assertEquals(expected, actual)
        assertFalse(actual!!.shouldRetrySearchAfterRestore)
    }

    @Test
    fun malformedOrUnsupportedSavedStateIsIgnoredSafely() {
        assertNull(SearchScreenStateCodec.decode("{not-json"))
        assertNull(
            SearchScreenStateCodec.decode(
                """{"query":"x","contentType":"unknown","page":1,"selectedSourcePosition":0,"results":[],"failures":[],"hasCompletedSnapshot":false,"scrollY":0}""",
            ),
        )
    }
}
