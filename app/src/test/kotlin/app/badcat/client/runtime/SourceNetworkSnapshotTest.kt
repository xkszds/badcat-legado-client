package app.badcat.client.runtime

import kotlin.test.Test
import kotlin.test.assertEquals

class SourceNetworkSnapshotTest {
    @Test
    fun reportsVpnAndValidatedInternetWithoutSensitiveNetworkDetails() {
        val snapshot = SourceNetworkSnapshot(
            vpnActive = true,
            internetAvailable = true,
            validated = true,
            metered = false,
        )
        assertEquals(
            "vpn=active internet=yes validated=yes metered=no",
            snapshot.toDiagnosticString(),
        )
    }

    @Test
    fun representsUnavailableCapabilitiesAsUnknown() {
        val snapshot = SourceNetworkSnapshot(
            vpnActive = null,
            internetAvailable = null,
            validated = null,
            metered = null,
        )
        assertEquals(
            "vpn=unknown internet=unknown validated=unknown metered=unknown",
            snapshot.toDiagnosticString(),
        )
    }
}
