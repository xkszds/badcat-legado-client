package app.badcat.engine

import org.junit.Assert.assertTrue
import org.junit.Test

class LegadoUnsafeTlsTest {
    @Test
    fun acceptsMismatchedHostnamesLikePinnedUpstream() {
        assertTrue(
            LegadoUnsafeTls.hostnameVerifier.verify(
                "reader.example",
                null,
            ),
        )
    }

    @Test
    fun trustManagerAcceptsAnyServerCertificateChainLikePinnedUpstream() {
        LegadoUnsafeTls.trustManager.checkServerTrusted(emptyArray(), "RSA")
        assertTrue(LegadoUnsafeTls.trustManager.acceptedIssuers.isEmpty())
    }
}
