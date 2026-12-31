package app.badcat.client.runtime

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BadcatWapChapterUrlPolicyTest {
    @Test
    fun chapterDocumentMustRemainOnTheSameHttpOrigin() {
        val chapter = "https://example.test/read/1.html"
        assertTrue(BadcatWapChapterUrlPolicy.isSameOriginPage("https://example.test/read/1.html", chapter))
        assertTrue(BadcatWapChapterUrlPolicy.isSameOriginPage("https://example.test:443/read/1_2.html", chapter))
        assertFalse(BadcatWapChapterUrlPolicy.isSameOriginPage("http://example.test/read/1.html", chapter))
        assertFalse(BadcatWapChapterUrlPolicy.isSameOriginPage("https://other.test/read/1.html", chapter))
        assertFalse(BadcatWapChapterUrlPolicy.isSameOriginPage("https://example.test:8443/read/1.html", chapter))
        assertFalse(BadcatWapChapterUrlPolicy.isSameOriginPage("https://user@example.test/read/1.html", chapter))
        assertFalse(BadcatWapChapterUrlPolicy.isSameOriginPage("javascript:alert(1)", chapter))
        assertFalse(BadcatWapChapterUrlPolicy.isSameOriginPage("https://example.test/read/1.html#part", chapter))
    }
}
