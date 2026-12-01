package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ProxyConfigTest {
    @Test fun parsesSchemesCredentialsAndEncodedUserInfo() {
        val http = parseProxyConfig("http://user:p%40ss@proxy.example:8080")
        assertEquals(ProxyProtocol.HTTP, http.protocol)
        assertEquals("p@ss", http.credentials?.password)
        assertEquals(ProxyProtocol.SOCKS4, parseProxyConfig("socks4://proxy.example:1080").protocol)
        assertEquals(ProxyProtocol.SOCKS5, parseProxyConfig("socks5://proxy.example:1080").protocol)
    }
    @Test fun parsesLegacySyntaxAndIpv6() {
        val legacy = parseProxyConfig("http://proxy.example:8080@user@pass")
        assertEquals("user", legacy.credentials?.username)
        assertEquals("pass", legacy.credentials?.password)
        assertEquals("2001:db8::1", parseProxyConfig("socks5://[2001:db8::1]:1080").host)
    }
    @Test fun rejectsInvalidSchemesPortsAndSocks4Credentials() {
        listOf("ftp://proxy.example:21","http://proxy.example:0","http://proxy.example:65536",
            "http://proxy.example","socks4://user:pass@proxy.example:1080").forEach {
            assertFailsWith<IllegalArgumentException> { parseProxyConfig(it) }
        }
    }
    @Test fun supportsInternationalizedHostsAndProtocolSpecificAuthentication() {
        assertEquals("xn--bcher-kva.example", parseProxyConfig("http://bücher.example:8080").host)
        assertEquals("", parseProxyConfig("http://user:@proxy.example:8080").credentials?.password)
        assertFailsWith<IllegalArgumentException> {
            parseProxyConfig("socks5://user:@proxy.example:1080")
        }
        assertFailsWith<IllegalArgumentException> {
            parseProxyConfig("socks4://user:pass@proxy.example:1080")
        }
    }

    @Test fun redactsCredentialValues() {
        val config = parseProxyConfig("http://user:very-secret@proxy.example:8080")
        assertFalse(config.toString().contains("very-secret"))
        assertFalse(config.credentials.toString().contains("very-secret"))
    }
    @Test fun dnsIpAndProxyAreMutuallyExclusive() {
        assertFailsWith<IllegalArgumentException> {
            validateDnsIpProxyCompatibility(parseProxyConfig("http://proxy.example:8080"), "192.0.2.10")
        }
    }

    @Test fun proxyCredentialsArePartOfTransportClientCacheIdentity() {
        val transport = OkHttpSourceRequestClient()
        val base = SourceHttpRequest(
            sourceId = "same-source",
            url = "https://reader.example/chapter",
            proxyConfig = parseProxyConfig("http://first-user:first-pass@proxy.example:8080"),
        )
        val firstClient = transport.clientFor(base)
        val sameConfigClient = transport.clientFor(base.copy(
            proxyConfig = parseProxyConfig("http://first-user:first-pass@proxy.example:8080"),
        ))
        val differentCredentialsClient = transport.clientFor(base.copy(
            proxyConfig = parseProxyConfig("http://second-user:second-pass@proxy.example:8080"),
        ))
        assertTrue(firstClient === sameConfigClient)
        assertFalse(firstClient === differentCredentialsClient)
    }

    @Test fun retriesOnlyOneUnauthenticatedHttpProxyChallenge() {
        assertTrue(shouldRetryProxyAuthentication(407, hasAuthorizationHeader = false, consecutiveChallenges = 1))
        assertFalse(shouldRetryProxyAuthentication(407, hasAuthorizationHeader = true, consecutiveChallenges = 1))
        assertFalse(shouldRetryProxyAuthentication(407, hasAuthorizationHeader = false, consecutiveChallenges = 2))
        assertFalse(shouldRetryProxyAuthentication(403, hasAuthorizationHeader = false, consecutiveChallenges = 1))
    }

}
