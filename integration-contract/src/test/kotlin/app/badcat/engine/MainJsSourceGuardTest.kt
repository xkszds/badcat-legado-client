package app.badcat.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MainJsSourceGuardTest {
    @Test
    fun mainJsRemainsBlockedEvenWhenGenericScriptRuntimeExists() {
        val source = BookSource(
            id = "main-js-source",
            name = "mainJs source",
            baseUrl = "https://example.invalid/",
        ).copy(mainJs = "function helper() { return 'ok'; }")

        val withoutRuntime = MainJsSourceGuard.failure(source, "search")
        assertEquals(EngineErrorCode.UNSUPPORTED_RULE, withoutRuntime?.code)

        val withGenericRuntime = MainJsSourceGuard.failure(source, "search")
        assertEquals(EngineErrorCode.UNSUPPORTED_RULE, withGenericRuntime?.code)
        assertEquals(
            "Book source 'main-js-source' uses mainJs, but pure JavaScript source execution is not implemented for search",
            withGenericRuntime?.message,
        )
    }

    @Test
    fun sourceWithoutMainJsDoesNotRequireRuntime() {
        val source = BookSource(
            id = "plain-source",
            name = "plain source",
            baseUrl = "https://example.invalid/",
        )

        assertNull(MainJsSourceGuard.failure(source, "search"))
    }
}
