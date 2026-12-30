package app.badcat.engine

import java.net.IDN
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.assertFailsWith

class LegadoProxyConfigTest {

    @Test
    fun parsesSupportedProxyProtocolsAndNormalizesSchemes() {
        assertEquals(
            LegadoProxyConfig(LegadoProxyProtocol.HTTP, "proxy.example", 8080),
            parseLegadoProxyConfig("http://proxy.example:8080"),
        )
        assertEquals(
            LegadoProxyConfig(LegadoProxyProtocol.SOCKS4, "127.0.0.1", 1080),
            parseLegadoProxyConfig("socks4://127.0.0.1:1080"),
        )
        assertEquals(
            LegadoProxyConfig(LegadoProxyProtocol.SOCKS5, "localhost", 1080),
            parseLegadoProxyConfig("SOCKS5://localhost:1080"),
        )
    }

    @Test
    fun parsesStandardAndLegacyAuthenticationForms() {
        assertEquals(
            LegadoProxyCredentials("user", "p@ss:word"),
            parseLegadoProxyConfig("http://user:p%40ss%3Aword@proxy.example:3128").credentials,
        )
        assertEquals(
            LegadoProxyCredentials("用户名", "密@码"),
            parseLegadoProxyConfig("http://127.0.0.1:8080@用户名@密@码").credentials,
        )
        assertEquals(
            LegadoProxyCredentials("user", "p@ss"),
            parseLegadoProxyConfig("socks5://user:p%40ss@proxy.example:1080").credentials,
        )
    }

    @Test
    fun parsesIpv6AndInternationalizedProxyHosts() {
        val bracketed = parseLegadoProxyConfig("http://[2001:db8::1]:8080")
        val unbracketed = parseLegadoProxyConfig("http://2001:db8::1:8080")
        assertEquals("2001:db8::1", bracketed.host)
        assertEquals(bracketed, unbracketed)
        assertEquals(
            IDN.toASCII("代理.local"),
            parseLegadoProxyConfig("http://代理.local:8080").host,
        )
    }

    @Test
    fun acceptsInclusivePortBounds() {
        assertEquals(1, parseLegadoProxyConfig("http://proxy.example:1").port)
        assertEquals(65535, parseLegadoProxyConfig("http://proxy.example:65535").port)
    }

    @Test
    fun rejectsMalformedProxyUrisWithoutEchoingCredentials() {
        val invalid = listOf(
            "proxy.example:8080",
            "https://proxy.example:8080",
            "http://proxy.example",
            "http://proxy.example:0",
            "http://proxy.example:65536",
            "http://proxy.example:abc",
            "http://proxy.example:8080/path",
            "http://proxy.example:8080?query=1",
            "http://proxy.example:8080#fragment",
            "http://:password@proxy.example:8080",
            "http://[fe80::1%25eth0]:8080",
        )
        invalid.forEach { raw ->
            val error = assertFailsWith<IllegalArgumentException> { parseLegadoProxyConfig(raw) }
            assertFalse(error.message.orEmpty().contains(raw))
        }
        val credentialError = assertFailsWith<IllegalArgumentException> {
            parseLegadoProxyConfig("http://user:secret@proxy.example:8080/path")
        }
        assertFalse(credentialError.message.orEmpty().contains("secret"))
    }

    @Test
    fun rejectsUnsupportedSocksAuthenticationAndInvalidCredentialLengths() {
        assertFailsWith<IllegalArgumentException> {
            parseLegadoProxyConfig("socks4://user:pass@proxy.example:1080")
        }
        assertFailsWith<IllegalArgumentException> {
            parseLegadoProxyConfig("socks5://user:@proxy.example:1080")
        }
        assertFailsWith<IllegalArgumentException> {
            parseLegadoProxyConfig("socks5://${"u".repeat(256)}:password@proxy.example:1080")
        }
    }

    @Test
    fun credentialsAreNeverIncludedInTheirStringRepresentation() {
        val credentials = LegadoProxyCredentials("user", "secret")
        val proxy = parseLegadoProxyConfig("http://user:secret@proxy.example:8080")
        val request = SourceHttpRequest(
            sourceId = "redacted-proxy-fixture",
            url = "https://reader.example/",
            proxy = proxy,
        )
        assertFalse(credentials.toString().contains("secret"))
        assertFalse(proxy.toString().contains("secret"))
        assertFalse(request.toString().contains("secret"))
        assertNull(parseLegadoProxyConfig("http://proxy.example:8080").credentials)
    }

    @Test
    fun retriesOnlyTheFirstUnauthenticatedProxyChallenge() {
        assertTrue(shouldRetryLegadoProxyAuthentication(407, false, 1))
        assertFalse(shouldRetryLegadoProxyAuthentication(407, true, 1))
        assertFalse(shouldRetryLegadoProxyAuthentication(407, false, 2))
        assertFalse(shouldRetryLegadoProxyAuthentication(401, false, 1))
    }
}
