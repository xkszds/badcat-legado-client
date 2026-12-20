package app.badcat.client

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SourceExternalUrlPolicyTest {
    @Test
    fun matchesPinnedOpenUrlUriAcceptanceAfterConfirmation() {
        assertTrue(SourceExternalUrlPolicy.isSupported("https://example.com/book"))
        assertTrue(SourceExternalUrlPolicy.isSupported("http://example.com/book"))
        assertTrue(SourceExternalUrlPolicy.isSupported("javascript:alert(1)"))
        assertTrue(SourceExternalUrlPolicy.isSupported("file:///data/local/tmp/book"))
        assertTrue(SourceExternalUrlPolicy.isSupported("mailto:user@example.com"))
        assertTrue(SourceExternalUrlPolicy.isSupported("https://user:pass@example.com/book"))
        assertTrue(SourceExternalUrlPolicy.isSupported("https:///missing-host"))
        assertTrue(SourceExternalUrlPolicy.isSupported("not a url"))
        assertTrue(SourceExternalUrlPolicy.isSupported("relative/path"))
        assertFalse(SourceExternalUrlPolicy.isSupported("legado://import/rssSource?src=https://example.com/rss.json"))
        assertFalse(SourceExternalUrlPolicy.isSupported("yuedu://import/theme?src=https://example.com/theme.json"))
        assertTrue(SourceExternalUrlPolicy.isSupported("LEGADO://import/rssSource?src=https://example.com/rss.json"))
        assertTrue(SourceExternalUrlPolicy.isSupported("YueDu://import/theme?src=https://example.com/theme.json"))
        assertFalse(SourceExternalUrlPolicy.isSupported("x".repeat(64 * 1024)))
    }

    @Test
    fun matchesPinnedOpenUrlOnlineImportSchemeDispatchExactly() {
        assertTrue(SourceExternalUrlPolicy.isPinnedOnlineImportUri("legado://import/rssSource?src=https://example.com/rss.json"))
        assertTrue(SourceExternalUrlPolicy.isPinnedOnlineImportUri("yuedu://import/theme?src=https://example.com/theme.json"))
        assertFalse(SourceExternalUrlPolicy.isPinnedOnlineImportUri("LEGADO://import/rssSource?src=https://example.com/rss.json"))
        assertFalse(SourceExternalUrlPolicy.isPinnedOnlineImportUri("YueDu://import/theme?src=https://example.com/theme.json"))
        assertFalse(SourceExternalUrlPolicy.isPinnedOnlineImportUri("https://example.com/book"))
    }

    @Test
    fun parsesPinnedBookSourceOnlineImportLinks() {
        val encoded = "https%3A%2F%2Fexample.com%2Fsources.json"
        assertEquals("https://example.com/sources.json",
            SourceExternalUrlPolicy.bookSourceImportUrl("legado://import/bookSource?src=$encoded"))
        assertEquals("https://example.com/sources.json",
            SourceExternalUrlPolicy.bookSourceImportUrl("yuedu://import/bookSource?src=$encoded"))
        assertEquals("https://example.com/sources.json",
            SourceExternalUrlPolicy.bookSourceImportUrl("legado://booksource/importonline?src=$encoded"))
        assertNull(SourceExternalUrlPolicy.bookSourceImportUrl("LEGADO://import/bookSource?src=$encoded"))
    }

    @Test
    fun parsesPinnedReplacementRuleOnlineImportLinks() {
        val encoded = "https%3A%2F%2Fexample.com%2Frules.json"
        assertEquals(
            "https://example.com/rules.json",
            SourceExternalUrlPolicy.replaceRuleImportUrl("legado://import/replaceRule?src=$encoded"),
        )
        assertEquals(
            "https://example.com/rules.json",
            SourceExternalUrlPolicy.replaceRuleImportUrl("yuedu://replace/importonline?src=$encoded"),
        )
        assertNull(
            SourceExternalUrlPolicy.replaceRuleImportUrl("legado://import/bookSource?src=$encoded"),
        )
    }

    @Test
    fun preservesPlusCharactersWhenDecodingAndroidUriQueryParameters() {
        assertEquals(
            "https://example.com/sources.json?token=a+b",
            SourceExternalUrlPolicy.bookSourceImportUrl(
                "legado://import/bookSource?src=https%3A%2F%2Fexample.com%2Fsources.json%3Ftoken%3Da+b",
            ),
        )
    }

    @Test
    fun rejectsUnsupportedOrUnsafeOnlineImportLinks() {
        assertNull(SourceExternalUrlPolicy.bookSourceImportUrl("legado://import/rssSource?src=https%3A%2F%2Fexample.com%2Frss.json"))
        assertNull(SourceExternalUrlPolicy.bookSourceImportUrl("legado://import/bookSource?src=file%3A%2F%2F%2Fetc%2Fpasswd"))
        assertNull(SourceExternalUrlPolicy.bookSourceImportUrl("legado://import/bookSource?src=https%3A%2F%2Fuser%3Apass%40example.com%2Fsources.json"))
        assertNull(SourceExternalUrlPolicy.bookSourceImportUrl("legado://import/bookSource"))
        assertNull(SourceExternalUrlPolicy.bookSourceImportUrl("https://example.com/sources.json"))
    }
}
