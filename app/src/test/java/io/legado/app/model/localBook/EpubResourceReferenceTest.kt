package io.legado.app.model.localBook

import org.junit.Assert.assertEquals
import org.junit.Test

class EpubResourceReferenceTest {
    @Test
    fun preservesLiteralPlusInResourceNames() {
        assertEquals(
            "OEBPS/images/hero+cover.png",
            decodeEpubResourceReference("OEBPS/images/hero+cover.png"),
        )
    }

    @Test
    fun decodesPercentEncodedPlusWithoutTreatingItAsFormWhitespace() {
        assertEquals(
            "OEBPS/images/hero+cover.png",
            decodeEpubResourceReference("OEBPS/images/hero%2Bcover.png"),
        )
    }

    @Test
    fun stillDecodesPercentEncodedSpaces() {
        assertEquals(
            "OEBPS/images/hero cover.png",
            decodeEpubResourceReference("OEBPS/images/hero%20cover.png"),
        )
    }
}
