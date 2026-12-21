package app.badcat.client.runtime

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.fail
import org.junit.Test

class SourceMutexRegistryTest {
    @Test
    fun sameSourceSerializesAndCancelledWaiterReleasesItsLease() = runBlocking {
        val registry = SourceMutexRegistry()
        val ownerEntered = CompletableDeferred<Unit>()
        val releaseOwner = CompletableDeferred<Unit>()
        val waiterEntered = CompletableDeferred<Unit>()

        val owner = launch {
            registry.withLock("same-source") {
                ownerEntered.complete(Unit)
                releaseOwner.await()
            }
        }
        ownerEntered.await()

        val waiter = launch(start = CoroutineStart.UNDISPATCHED) {
            registry.withLock("same-source") { waiterEntered.complete(Unit) }
        }
        assertEquals(2, registry.retainedReferenceCount("same-source"))
        yield()
        assertFalse("Waiter must not enter while owner holds the source lock", waiterEntered.isCompleted)

        waiter.cancelAndJoin()
        assertEquals(1, registry.retainedReferenceCount("same-source"))
        releaseOwner.complete(Unit)
        owner.join()
        assertEquals(0, registry.retainedKeyCount())
    }

    @Test
    fun differentSourcesCanEnterConcurrently() = runBlocking {
        val registry = SourceMutexRegistry()
        val release = CompletableDeferred<Unit>()
        val firstEntered = CompletableDeferred<Unit>()
        val secondEntered = CompletableDeferred<Unit>()
        val first = launch {
            registry.withLock("source-one") { firstEntered.complete(Unit); release.await() }
        }
        firstEntered.await()
        val second = launch(start = CoroutineStart.UNDISPATCHED) {
            registry.withLock("source-two") { secondEntered.complete(Unit); release.await() }
        }
        secondEntered.await()
        assertEquals(2, registry.retainedKeyCount())
        release.complete(Unit)
        first.join()
        second.join()
        assertEquals(0, registry.retainedKeyCount())
    }

    @Test
    fun releasesEntriesAfterSuccessAndFailure() = runBlocking {
        val registry = SourceMutexRegistry()
        assertEquals("ok", registry.withLock("success") { "ok" })
        assertEquals(0, registry.retainedKeyCount())
        try {
            registry.withLock("failure") { throw IllegalStateException("expected") }
            fail("Expected operation failure")
        } catch (expected: IllegalStateException) {
            assertEquals("expected", expected.message)
        }
        assertEquals(0, registry.retainedKeyCount())
    }
}
