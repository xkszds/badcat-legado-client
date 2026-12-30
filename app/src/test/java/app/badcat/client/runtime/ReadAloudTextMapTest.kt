package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadAloudTextMapTest {

    @Test
    fun normalizesLineEndingsAndMapsParagraphsInUtf16Coordinates() {
        val text = "A😀\r\n\r\n  第二段  "
        val normalized = ReadAloudTextMap.normalizeText(text)
        val paragraphs = ReadAloudTextMap.paragraphs(text)

        assertEquals("A😀\n\n  第二段  ", normalized)
        assertEquals(2, paragraphs.size)
        assertEquals(0, paragraphs[0].startUtf16)
        assertEquals(3, paragraphs[0].endUtf16)
        assertEquals("A😀", paragraphs[0].text)
        assertEquals(7, paragraphs[1].startUtf16)
        assertEquals(10, paragraphs[1].endUtf16)
        assertEquals("第二段", paragraphs[1].text)
        assertEquals("p:7:10", paragraphs[1].id)
    }

    @Test
    fun offsetsRemainStableForSupplementaryCharactersAndBlankLines() {
        val first = ReadAloudTextMap.paragraphs("😀\n\nB")
        val second = ReadAloudTextMap.paragraphs("😀\n\nB")

        assertEquals(first, second)
        assertEquals(0, first[0].startUtf16)
        assertEquals(2, first[0].endUtf16)
        assertEquals(4, first[1].startUtf16)
        assertEquals(5, first[1].endUtf16)
        assertNotEquals(first[0].id, first[1].id)
        assertTrue(first.all { it.endUtf16 > it.startUtf16 })
    }
}
