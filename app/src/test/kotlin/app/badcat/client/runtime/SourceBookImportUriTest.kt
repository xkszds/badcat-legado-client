package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SourceBookImportUriTest {
    @Test
    fun acceptsPinnedLegadoAndYueduBookSourceRoutes() {
        val source = "https://example.org/sources.json?channel=mobile"
        val encoded = java.net.URLEncoder.encode(source, Charsets.UTF_8.name())
        assertEquals(source, sourceBookImportUrl("legado://import/bookSource?src=$encoded"))
        assertEquals(source, sourceBookImportUrl("yuedu://import/bookSource?src=$encoded"))
        assertEquals(source, sourceBookImportUrl("legado://booksource/importonline?src=$encoded"))
    }

    @Test
    fun rejectsUnsupportedRoutesAndSchemes() {
        val encoded = java.net.URLEncoder.encode("https://example.org/sources.json", Charsets.UTF_8.name())
        assertNull(sourceBookImportUrl("legado://import/rssSource?src=$encoded"))
        assertNull(sourceBookImportUrl("legado://import/auto?src=$encoded"))
        assertNull(sourceBookImportUrl("https://example.org/import?src=$encoded"))
        assertNull(sourceBookImportUrl("file://import/bookSource?src=$encoded"))
    }

    @Test
    fun rejectsMissingDuplicateOrUnsafeSourceUrls() {
        assertNull(sourceBookImportUrl("legado://import/bookSource"))
        assertNull(sourceBookImportUrl("legado://import/bookSource?src=https%3A%2F%2Fa.example&src=https%3A%2F%2Fb.example"))
        assertNull(sourceBookImportUrl("legado://import/bookSource?src=file%3A%2F%2F%2Fetc%2Fpasswd"))
        assertNull(sourceBookImportUrl("legado://import/bookSource?src=https%3A%2F%2Fuser%3Apass%40example.org%2Fsource.json"))
        assertNull(sourceBookImportUrl("legado://import/bookSource?src=https%3A%2F%2Fexample.org%2Fsources.json#fragment"))
    }
}
