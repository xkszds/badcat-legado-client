package app.badcat.client

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SourceBrowserAwaitResultPolicyTest {
    @Test
    fun fallsBackToRequestedUrlWhenBrowserReturnsNoFinalUrl() {
        val result = SourceBrowserAwaitResultPolicy.create(
            "https://reader.example.test/challenge",
            "",
            "<html>passed</html>",
        )
        assertEquals("https://reader.example.test/challenge", result.url)
        assertEquals("<html>passed</html>", result.html)
    }

    @Test
    fun acceptsWhitespaceOnlyHtmlLikePinnedLegado() {
        val result = SourceBrowserAwaitResultPolicy.create(
            "https://reader.example.test/challenge",
            "https://reader.example.test/final",
            " \n\t ",
        )
        assertEquals(" \n\t ", result.html)
    }

    @Test
    fun rejectsEmptyHtmlUnsafeUrlsAndOversizedPayloads() {
        assertFailsWith<IllegalArgumentException> {
            SourceBrowserAwaitResultPolicy.create(
                "https://reader.example.test/challenge",
                null,
                "",
            )
        }
        assertFailsWith<IllegalArgumentException> {
            SourceBrowserAwaitResultPolicy.create(
                "https://reader.example.test/challenge",
                "javascript:alert(1)",
                "<html/>",
            )
        }
        assertFailsWith<IllegalArgumentException> {
            SourceBrowserAwaitResultPolicy.create(
                "https://reader.example.test/challenge",
                null,
                "x".repeat(SourceBrowserAwaitResultPolicy.MAX_HTML_BYTES + 1),
            )
        }
    }
}
