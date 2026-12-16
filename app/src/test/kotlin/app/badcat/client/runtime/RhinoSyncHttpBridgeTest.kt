package app.badcat.client.runtime

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.CancellationException

class RhinoSyncHttpBridgeTest {
    @Test
    fun parentOperationCancellationUnblocksHostAndCancelsRequest() = runBlocking {
        val operationJob = Job(coroutineContext[Job])
        val bridge = RhinoSyncHttpBridge(coroutineContext + operationJob)
        val requestStarted = CompletableDeferred<Unit>()
        val requestCancelled = CompletableDeferred<Unit>()

        val hostCall = async(Dispatchers.IO) {
            runCatching {
                bridge.execute {
                    requestStarted.complete(Unit)
                    try {
                        awaitCancellation()
                    } finally {
                        requestCancelled.complete(Unit)
                    }
                }
            }.exceptionOrNull()
        }

        withTimeout(2_000) { requestStarted.await() }
        operationJob.cancel()
        withTimeout(2_000) { requestCancelled.await() }
        assertTrue(withTimeout(2_000) { hostCall.await() } is CancellationException)
        bridge.close()
    }

    @Test
    fun interruptingSynchronousHostWaitCancelsRequestAndRestoresInterruptFlag() {
        val operationJob = Job()
        val bridge = RhinoSyncHttpBridge(operationJob + Dispatchers.IO)
        val requestStarted = CountDownLatch(1)
        val requestCancelled = CountDownLatch(1)
        val hostFinished = CountDownLatch(1)
        val interruptRestored = AtomicBoolean(false)

        val hostThread = Thread {
            try {
                bridge.execute {
                    requestStarted.countDown()
                    try {
                        awaitCancellation()
                    } finally {
                        requestCancelled.countDown()
                    }
                }
            } catch (_: CancellationException) {
                interruptRestored.set(Thread.currentThread().isInterrupted)
            } finally {
                bridge.close()
                hostFinished.countDown()
            }
        }
        hostThread.start()

        assertTrue(requestStarted.await(2, TimeUnit.SECONDS))
        hostThread.interrupt()
        assertTrue(hostFinished.await(2, TimeUnit.SECONDS))
        assertTrue(requestCancelled.await(2, TimeUnit.SECONDS))
        assertTrue(interruptRestored.get())
    }
}
