package app.badcat.client.runtime

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import java.util.concurrent.CancellationException
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.Job

/**
 * Runs suspend HTTP work for Rhino's synchronous Java host methods.
 *
 * Each bridge belongs to one script evaluation. Its supervisor is a child of
 * that evaluation's Job, so operation timeout/cancellation cancels every
 * outstanding request without allowing one failed request to cancel sibling
 * requests. The synchronous Rhino thread waits only for the child Deferred;
 * OkHttp's cancellable continuation then reaches Call.cancel().
 */
internal class RhinoSyncHttpBridge(parentContext: CoroutineContext) : AutoCloseable {
    private val bridgeJob = SupervisorJob(parentContext[Job])
    @Volatile private var requestScope: CoroutineScope? =
        CoroutineScope(parentContext + bridgeJob + Dispatchers.IO)

    fun <T> execute(request: suspend () -> T): T {
        val scope = requestScope ?: throw CancellationException("Rhino HTTP bridge is already closed")
        val deferred = scope.async { request() }
        try {
            return runBlocking { deferred.await() }
        } catch (interrupted: InterruptedException) {
            deferred.cancel(CancellationException("Rhino HTTP host call was interrupted"))
            Thread.currentThread().interrupt()
            throw CancellationException("Rhino HTTP host call was interrupted").also {
                it.initCause(interrupted)
            }
        } finally {
            if (!deferred.isCompleted) deferred.cancel()
        }
    }

    override fun close() {
        requestScope = null
        bridgeJob.cancel()
    }
}
