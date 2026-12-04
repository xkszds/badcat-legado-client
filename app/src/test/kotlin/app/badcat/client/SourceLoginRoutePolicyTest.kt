package app.badcat.client

import app.badcat.engine.BookSource
import okhttp3.Cookie
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SourceLoginRoutePolicyTest {
    private fun source(url: String? = "/login", ui: String? = null) = BookSource(
        id = "https://reader.example/source.json", name = "reader",
        baseUrl = "https://reader.example/", loginUrl = url, loginUi = ui,
    )

    @Test fun cookieSessionOwnerBindsAndReleasesTheActiveSource() {
        val owner = SourceLoginCookieSessionOwner()
        assertNull(owner.sourceId)
        owner.activate("source-a")
        assertEquals("source-a", owner.sourceId)
        assertEquals("source-a", owner.deactivate())
        assertNull(owner.sourceId)
        owner.activate("source-b")
        assertEquals("source-b", owner.sourceId)
        assertEquals("source-b", owner.deactivate())
        assertNull(owner.sourceId)
    }

    @Test fun cookieSessionOwnerSwitchNeverRetainsThePreviousSource() {
        val owner = SourceLoginCookieSessionOwner()
        owner.activate("source-a")
        val outgoing = owner.deactivate()
        assertEquals("source-a", outgoing)
        assertNull(owner.sourceId)
        owner.activate("source-b")
        assertEquals("source-b", owner.sourceId)
    }

    @Test fun noLoginFormUsesPinnedLegacyWebViewBranch() {
        assertEquals(SourceLoginRoute.LegacyWebView("https://reader.example/login"), SourceLoginRoutePolicy.resolve(source()))
        assertEquals(SourceLoginRoute.LegacyWebView("https://auth.example/sign-in"), SourceLoginRoutePolicy.resolve(source("https://auth.example/sign-in")))
        assertTrue(!SourceLoginRoutePolicy.hasLoginForm(null))
        assertTrue(!SourceLoginRoutePolicy.hasLoginForm(" [] "))
    }

    @Test fun loginUiV2RemainsNative() {
        assertIs<SourceLoginRoute.LoginUiV2>(SourceLoginRoutePolicy.resolve(source(
            "<js>function loginUi(){} function loginAction(){}</js>", """{"version":2}""",
        )))
    }

    @Test fun legacyRowUiDoesNotFallThroughToWebView() {
        val route = SourceLoginRoutePolicy.resolve(source(ui = """[{"name":"账号","type":"text"}]"""))
        assertIs<SourceLoginRoute.Unsupported>(route)
        assertTrue(route.message.contains("RowUi"))
        assertTrue(SourceLoginRoutePolicy.hasLoginForm("<js>function render(){}</js>"))
    }

    @Test fun scriptAndUnsafeUrlsAreRejected() {
        assertIs<SourceLoginRoute.Unsupported>(SourceLoginRoutePolicy.resolve(source("<js>function login(){}</js>")))
        assertIs<SourceLoginRoute.Unsupported>(SourceLoginRoutePolicy.resolve(source("@js:login()")))
        assertNull(SourceLoginRoutePolicy.resolveHttpUrl("https://reader.example/", "javascript:alert(1)"))
        assertNull(SourceLoginRoutePolicy.resolveHttpUrl("https://reader.example/", "https://user:pass@auth.example/login"))
        assertNull(SourceLoginRoutePolicy.resolveHttpUrl("https://reader.example/", "file:///tmp/login.html"))
    }

    @Test fun crossOriginDropsSourceCredentials() {
        val headers = mapOf("Authorization" to "Bearer secret", "X-Source-Token" to "private",
            "Accept" to "text/html", "Accept-Language" to "zh-CN", "User-Agent" to "reader")
        assertEquals(headers, SourceLoginRoutePolicy.headersForNavigation("https://reader.example/login", "https://reader.example/callback", headers))
        assertEquals(mapOf("Accept" to "text/html", "Accept-Language" to "zh-CN"),
            SourceLoginRoutePolicy.headersForNavigation("https://reader.example/login", "https://auth.example/callback", headers))
    }

    @Test fun cookieSeedPreservesHostDomainAndSecurityAttributes() {
        val host = Cookie.Builder().name("sid").value("one").hostOnlyDomain("reader.example")
            .path("/account").secure().httpOnly().build()
        val seed = SourceLoginRoutePolicy.cookieSeed(host)
        assertTrue(seed != null)
        assertEquals("https://reader.example/account", seed!!.first)
        assertTrue(seed.second.contains("Secure") && seed.second.contains("HttpOnly"))
        assertTrue(!seed.second.contains("Domain="))
        val domain = Cookie.Builder().name("sid").value("two").domain("reader.example").path("/").build()
        assertTrue(SourceLoginRoutePolicy.cookieSeed(domain)!!.second.contains("Domain=reader.example"))
    }
    @Test fun headerTokensAcceptUnderscoreAndCookieNamesDoNotRejectOrdinaryLetters() {
        assertEquals(
            mapOf("X_Source_1" to "ok"),
            SourceLoginRoutePolicy.validateHeaders(mapOf("X_Source_1" to "ok")),
        )
        val cookie = Cookie.Builder().name("corn").value("fresh").hostOnlyDomain("reader.example").path("/").build()
        assertTrue(SourceLoginRoutePolicy.cookieSeed(cookie) != null)
    }

}
