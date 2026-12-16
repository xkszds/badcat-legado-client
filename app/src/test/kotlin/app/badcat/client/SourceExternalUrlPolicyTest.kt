package app.badcat.client

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SourceExternalUrlPolicyTest {
    @Test
    fun allowsOnlyHttpAndHttpsSchemes() {
        assertTrue(SourceExternalUrlPolicy.isSupported("https://example.com/book"))
        assertTrue(SourceExternalUrlPolicy.isSupported("http://example.com/book"))
        assertFalse(SourceExternalUrlPolicy.isSupported("javascript:alert(1)"))
        assertFalse(SourceExternalUrlPolicy.isSupported("file:///data/local/tmp/book"))
        assertFalse(SourceExternalUrlPolicy.isSupported("mailto:user@example.com"))
        assertFalse(SourceExternalUrlPolicy.isSupported("not a url"))
    }
}
