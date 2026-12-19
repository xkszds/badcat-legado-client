package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LegadoPageExternalStylesheetResolverTest {

    @Test
    fun extractsActiveStylesheetsInDocumentOrderAndDecodesHrefEntities() {
        val links = LegadoPageExternalStylesheetResolver.extractStylesheetHrefs(
            listOf(
                """
                <link rel="stylesheet" href="theme&amp;dark.css">
                <link rel="alternate stylesheet" href="alternate.css">
                <link rel="stylesheet" media="print" href="print.css">
                <link rel="stylesheet" media="screen" href="screen.css">
                <link rel="stylesheet" href="disabled.css" disabled>
                """.trimIndent(),
            ),
        )
        assertEquals(listOf("theme&dark.css", "screen.css"), links)
    }

    @Test
    fun unsupportedMediaAndMissingHrefFailClosed() {
        assertNull(
            LegadoPageExternalStylesheetResolver.extractStylesheetHrefs(
                listOf("""<link rel="stylesheet" media="screen and (min-width: 500px)" href="wide.css">"""),
            ),
        )
        assertNull(
            LegadoPageExternalStylesheetResolver.extractStylesheetHrefs(
                listOf("""<link rel="stylesheet">"""),
            ),
        )
    }

    @Test
    fun stylesheetCountIsBounded() {
        val html = (1..9).joinToString("") { """<link rel="stylesheet" href="s$it.css">""" }
        assertNull(LegadoPageExternalStylesheetResolver.extractStylesheetHrefs(listOf(html)))
    }
}
