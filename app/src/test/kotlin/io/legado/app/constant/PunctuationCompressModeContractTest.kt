package io.legado.app.constant

import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class PunctuationCompressModeContractTest {
    @Test
    fun keyParsingAndCompressionFlagsMatchPinnedModes() {
        assertSame(PunctuationCompressMode.None, PunctuationCompressMode.fromKey(null))
        assertSame(PunctuationCompressMode.None, PunctuationCompressMode.fromKey("unknown"))
        assertSame(PunctuationCompressMode.LineEnd, PunctuationCompressMode.fromKey("lineEnd"))
        assertSame(PunctuationCompressMode.Adjacent, PunctuationCompressMode.fromKey("adjacent"))
        assertSame(PunctuationCompressMode.AdjacentLineEnd, PunctuationCompressMode.fromKey("adjacentLineEnd"))
        assertSame(PunctuationCompressMode.All, PunctuationCompressMode.fromKey("all"))

        assertFalse(PunctuationCompressMode.None.enabled)
        assertFalse(PunctuationCompressMode.None.compressAdjacent)
        assertFalse(PunctuationCompressMode.None.compressLineEnd)
        assertFalse(PunctuationCompressMode.None.compressAll)
        assertTrue(PunctuationCompressMode.LineEnd.compressLineEnd)
        assertTrue(PunctuationCompressMode.Adjacent.compressAdjacent)
        assertTrue(PunctuationCompressMode.AdjacentLineEnd.compressAdjacent)
        assertTrue(PunctuationCompressMode.AdjacentLineEnd.compressLineEnd)
        assertTrue(PunctuationCompressMode.All.compressAll)
    }
}
