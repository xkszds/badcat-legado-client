package app.badcat.client.runtime

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class SourceWebViewRpcCancellationTest {
    @Test
    fun cancelledForegroundRpcStillCompletesTheBlockedSynchronousWaiter() = runBlocking {
        val registry = SourceWebViewSyncRpcRegistry(128)
        val pending = registry.register("callback-cancel", "request-cancel")
        val started = CompletableDeferred<Unit>()
        val worker = launch {
            try {
                started.complete(Unit)
                awaitCancellation()
            } catch (cancelled: CancellationException) {
                deliverRpcCancellationResult {
                    yield()
                    registry.complete(
                        "callback-cancel",
                        "request-cancel",
                        false,
                        "WebView JavaScript RPC was cancelled",
                    )
                }
                throw cancelled
            }
        }

        started.await()
        worker.cancelAndJoin()

        val outcome = pending.await(100)
        assertFalse(outcome?.success ?: true)
        assertEquals("WebView JavaScript RPC was cancelled", outcome?.value)
    }
}
