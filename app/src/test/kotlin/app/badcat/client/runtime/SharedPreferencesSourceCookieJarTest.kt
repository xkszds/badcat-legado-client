package app.badcat.client.runtime

import okhttp3.Cookie
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class SharedPreferencesSourceCookieJarTest {
    private fun cookie(
        name: String,
        value: String,
        domain: String = "reader.example",
        path: String = "/",
        hostOnly: Boolean = true,
        secure: Boolean = false,
    ): Cookie {
        val builder = Cookie.Builder()
            .name(name)
            .value(value)
            .path(path)
            .expiresAt(System.currentTimeMillis() + 60_000)
        if (hostOnly) builder.hostOnlyDomain(domain) else builder.domain(domain)
        if (secure) builder.secure()
        return builder.build()
    }

    @Test
    fun cookieLookupHonorsHostPathAndSecureScope() {
        val candidates = listOf(
            cookie("root", "one"),
            cookie("book", "two", path = "/book"),
            cookie("secure", "three", secure = true),
            cookie("other", "four", domain = "other.example"),
        )

        assertEquals(
            "root=one; book=two; secure=three",
            applicableSourceCookieHeader("https://reader.example/book/12".toHttpUrl(), candidates),
        )
        assertEquals(
            "root=one; book=two",
            applicableSourceCookieHeader("http://reader.example/book/12".toHttpUrl(), candidates),
        )
        assertEquals(
            "root=one; secure=three",
            applicableSourceCookieHeader("https://reader.example/other".toHttpUrl(), candidates),
        )
    }

    @Test
    fun domainCookiesMayMatchSubdomainsButHostOnlyCookiesMayNot() {
        val candidates = listOf(
            cookie("host", "only", hostOnly = true),
            cookie("domain", "wide", hostOnly = false),
        )

        assertEquals(
            "domain=wide",
            applicableSourceCookieHeader("https://cdn.reader.example/book".toHttpUrl(), candidates),
        )
        assertEquals(
            "host=only; domain=wide",
            applicableSourceCookieHeader("https://reader.example/book".toHttpUrl(), candidates),
        )
    }

    @Test
    fun webViewCookieMergePreservesKnownCookieAttributesAndUpdatesValue() {
        val original = Cookie.Builder()
            .name("session")
            .value("old")
            .domain("reader.example")
            .path("/book")
            .expiresAt(System.currentTimeMillis() + 60_000)
            .secure()
            .httpOnly()
            .build()

        val merged = mergeWebViewCookieHeader(
            "https://reader.example/book/chapter".toHttpUrl(),
            listOf(original),
            "session=new",
        ).single()

        assertEquals("new", merged.value)
        assertEquals(original.domain, merged.domain)
        assertEquals(original.path, merged.path)
        assertEquals(original.hostOnly, merged.hostOnly)
        assertEquals(original.secure, merged.secure)
        assertEquals(original.httpOnly, merged.httpOnly)
        assertEquals(original.expiresAt, merged.expiresAt)
    }

    @Test
    fun webViewCookieMergeRemovesAbsentApplicableCookiesAndNarrowsNewCookies() {
        val root = cookie("root", "old")
        val removed = cookie("removed", "gone", path = "/book")
        val unrelated = cookie("other", "kept", path = "/elsewhere")

        val merged = mergeWebViewCookieHeader(
            "https://reader.example/book/chapter".toHttpUrl(),
            listOf(root, removed, unrelated),
            "root=updated; fresh=value",
        )

        assertEquals("updated", merged.single { it.name == "root" }.value)
        assertEquals(false, merged.any { it.name == "removed" })
        assertEquals("kept", merged.single { it.name == "other" }.value)
        val fresh = merged.single { it.name == "fresh" }
        assertEquals("reader.example", fresh.domain)
        assertEquals("/book/chapter", fresh.path)
        assertEquals(true, fresh.hostOnly)
        assertEquals(true, fresh.secure)
        assertEquals(false, fresh.persistent)
    }

    @Test
    fun hostOnlyAndDomainCookiesWithSameNameHaveDifferentStorageKeys() {
        val hostOnly = cookie("session", "host", hostOnly = true)
        val domain = cookie("session", "domain", hostOnly = false)
        assertNotEquals(sourceCookieStorageKey(hostOnly), sourceCookieStorageKey(domain))
        assertEquals(
            listOf("domain"),
            listOf(hostOnly, domain).filter { it.matches("https://sub.reader.example".toHttpUrl()) }
                .map { it.value },
        )
    }


}
