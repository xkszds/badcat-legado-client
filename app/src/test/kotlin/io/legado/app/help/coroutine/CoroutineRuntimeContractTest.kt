package io.legado.app.help.coroutine

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CoroutineRuntimeContractTest {
    @Test
    fun successCallbackReceivesTheCompletedValue() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val result = CompletableDeferred<String>()
            val task = Coroutine.async(
                scope = scope,
                context = Dispatchers.Unconfined,
                start = CoroutineStart.LAZY,
                executeContext = Dispatchers.Unconfined,
            ) { "legado-result" }.onSuccess {
                result.complete(it)
            }

            task.start()
            assertEquals("legado-result", withTimeout(1_000) { result.await() })
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun errorCallbackReceivesTheOriginalFailure() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val expected = IllegalStateException("source-runtime-failure")
        try {
            val result = CompletableDeferred<Throwable>()
            val task = Coroutine.async(
                scope = scope,
                context = Dispatchers.Unconfined,
                start = CoroutineStart.LAZY,
                executeContext = Dispatchers.Unconfined,
            ) { throw expected }.onError {
                result.complete(it)
            }

            task.start()
            val actual = withTimeout(1_000) { result.await() }
            assertEquals(expected.javaClass, actual.javaClass)
            assertEquals(expected.message, actual.message)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun compositeRemovalCancelsAndForgetsTheTask() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val task = Coroutine.async(
                scope = scope,
                context = Dispatchers.Unconfined,
                start = CoroutineStart.LAZY,
                executeContext = Dispatchers.Unconfined,
            ) { awaitCancellation() }
            val composite = CompositeCoroutine(task)

            assertEquals(1, composite.size)
            assertTrue(composite.remove(task))
            assertTrue(task.isCancelled)
            assertTrue(composite.isEmpty)
        } finally {
            scope.cancel()
        }
    }
}
