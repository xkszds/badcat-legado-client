package io.legado.app.model.analyzeRule

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomUrlTest {
    @Test
    fun parsesAndRewritesPinnedMetadataAttributesWithoutChangingTheUrl() {
        val value = CustomUrl("https://dav.example/books/a.zip,{\"serverID\":42,\"future\":\"kept\"}")
        assertEquals("https://dav.example/books/a.zip", value.getUrl())
        assertEquals(42, (value.getAttr()["serverID"] as Number).toInt())
        assertEquals("kept", value.getAttr()["future"])
        value.putAttribute("serverID", 43L)
        val roundTrip = CustomUrl(value.toString())
        assertEquals("https://dav.example/books/a.zip", roundTrip.getUrl())
        assertEquals(43, (roundTrip.getAttr()["serverID"] as Number).toInt())
        assertTrue(roundTrip.getAttr().containsKey("future"))
    }

    @Test
    fun plainUrlHasNoSyntheticAttributes() {
        val value = CustomUrl("https://dav.example/books/a.zip")
        assertEquals("https://dav.example/books/a.zip", value.getUrl())
        assertTrue(value.getAttr().isEmpty())
        assertEquals(value.getUrl(), value.toString())
    }
}
