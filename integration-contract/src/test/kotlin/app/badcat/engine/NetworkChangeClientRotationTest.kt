package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertTrue

class NetworkChangeClientRotationTest {
    @Test
    fun networkChangeRotatesClientPoolsSoLateReturningSocketsCannotBeReused() {
        val transport = OkHttpSourceRequestClient()
        val request = SourceHttpRequest(
            sourceId = "network-rotation-fixture",
            url = "https://reader.example/",
        )

        val beforeChange = transport.clientFor(request)
        transport.evictIdleConnectionsForNetworkChange()
        val afterChange = transport.clientFor(request)

        assertTrue(beforeChange !== afterChange)
        assertTrue(beforeChange.connectionPool !== afterChange.connectionPool)
    }
}
