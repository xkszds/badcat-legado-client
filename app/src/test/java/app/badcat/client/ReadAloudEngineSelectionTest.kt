package app.badcat.client

import io.legado.app.service.parseReadAloudEngineSelection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReadAloudEngineSelectionTest {
    @Test
    fun blankSelectionUsesDefaultSystemEngine() {
        assertNull(parseReadAloudEngineSelection(null) { "parsed" }.httpTtsId)
        assertNull(parseReadAloudEngineSelection("  ") { "parsed" }.systemEngineName)
    }

    @Test
    fun numericSelectionChoosesHttpTtsAndDoesNotParseAsSystemEngine() {
        var parsed = false
        val selection = parseReadAloudEngineSelection("42") {
            parsed = true
            it
        }
        assertEquals(42L, selection.httpTtsId)
        assertNull(selection.systemEngineName)
        assertEquals(false, parsed)
    }

    @Test
    fun jsonSelectionUsesTheSelectedSystemEngineValue() {
        val selection = parseReadAloudEngineSelection("""{"title":"Vendor voice","value":"vendor.engine"}""") {
            if (it.contains("vendor.engine")) "vendor.engine" else null
        }
        assertNull(selection.httpTtsId)
        assertEquals("vendor.engine", selection.systemEngineName)
    }

    @Test
    fun invalidJsonSelectionFallsBackToDefaultSystemEngine() {
        val selection = parseReadAloudEngineSelection("not-json") { null }
        assertNull(selection.httpTtsId)
        assertNull(selection.systemEngineName)
    }
}
