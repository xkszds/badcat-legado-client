package app.badcat.client.runtime

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SourceWebViewLoginRoutePolicyTest {
    @Test
    fun blankOriginUsesCurrentSource() {
        assertEquals("https://current.example/source.json", resolveSourceLoginTargetId(
            "https://current.example/source.json",
            null,
        ))
        assertEquals("https://current.example/source.json", resolveSourceLoginTargetId(
            "https://current.example/source.json",
            "  ",
        ))
    }

    @Test
    fun nonBlankOriginSelectsExactRequestedSourceAfterTrimming() {
        assertEquals(
            "https://other.example/source.json",
            resolveSourceLoginTargetId(
                "https://current.example/source.json",
                "  https://other.example/source.json  ",
            ),
        )
    }

    @Test
    fun missingCurrentSourceCannotProduceLoginTarget() {
        assertNull(resolveSourceLoginTargetId("", "https://other.example/source.json"))
    }
}
