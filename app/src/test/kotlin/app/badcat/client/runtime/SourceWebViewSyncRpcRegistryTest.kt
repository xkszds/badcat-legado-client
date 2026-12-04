package app.badcat.client.runtime

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SourceWebViewSyncRpcRegistryTest {
    @Test fun completionRequiresBothCallbackAndRequestIdentity() {
        val registry = SourceWebViewSyncRpcRegistry(64)
        val pending = registry.register("callback-a", "request-a")
        assertFalse(registry.complete("callback-a", "request-b", true, "wrong request"))
        assertNull(pending.await(1))
        assertTrue(registry.complete("callback-a", "request-a", true, "rhino value"))
        assertEquals(SourceWebViewSyncRpcRegistry.Outcome(true, "rhino value"), pending.await(1))
    }

    @Test fun callbackIdsAreUniqueWhilePendingAndMayBeReusedAfterRemoval() {
        val registry = SourceWebViewSyncRpcRegistry(64)
        val pending = registry.register("callback-a", "request-a")
        assertFalse(runCatching { registry.register("callback-a", "request-b") }.isSuccess)
        assertTrue(registry.remove("callback-a", pending))
        assertEquals("request-b", registry.register("callback-a", "request-b").requestId)
    }

    @Test fun completionIsSingleShotAndRejectsLateOrDuplicateResponses() {
        val registry = SourceWebViewSyncRpcRegistry(64)
        val pending = registry.register("callback-a", "request-a")
        assertTrue(registry.complete("callback-a", "request-a", true, "first"))
        assertFalse(registry.complete("callback-a", "request-a", true, "late"))
        assertEquals("first", pending.await(1)?.value)
    }

    @Test fun cancellationWakesWaiterAndRejectsLateResponse() {
        val registry = SourceWebViewSyncRpcRegistry(64)
        val pending = registry.register("callback-a", "request-a")
        assertEquals(1, registry.cancelRequest("request-a", "request cancelled"))
        val outcome = pending.await(1_000)
        assertNotNull(outcome)
        assertFalse(outcome.success)
        assertEquals("request cancelled", outcome.value)
        assertFalse(registry.complete("callback-a", "request-a", true, "late"))
        assertEquals(0, registry.size())
    }

    @Test fun cancellationIsScopedToItsRequestAndLeavesOtherWaitersActive() {
        val registry = SourceWebViewSyncRpcRegistry(64)
        val first = registry.register("callback-a", "request-a")
        val second = registry.register("callback-b", "request-b")
        assertEquals(1, registry.cancelRequest("request-a", "first cancelled"))
        assertFalse(first.await(1_000)!!.success)
        assertNull(second.await(1))
        assertTrue(registry.complete("callback-b", "request-b", true, "second survives"))
        assertEquals("second survives", second.await(1)?.value)
    }

    @Test fun oversizedResultsFailClosedAndDoNotLeakOriginalPayload() {
        val registry = SourceWebViewSyncRpcRegistry(4)
        val pending = registry.register("callback-a", "request-a")
        assertTrue(registry.complete("callback-a", "request-a", true, "12345"))
        val outcome = pending.await(1)
        assertNotNull(outcome)
        assertFalse(outcome.success)
        assertEquals("AnalyzeRule Rhino result exceeds the size limit", outcome.value)
    }

    @Test fun timeoutDoesNotCompleteEntryAndRemovalMakesLateResponseHarmless() {
        val registry = SourceWebViewSyncRpcRegistry(64)
        val pending = registry.register("callback-a", "request-a")
        assertNull(pending.await(1))
        assertTrue(registry.remove("callback-a", pending))
        assertFalse(registry.complete("callback-a", "request-a", true, "too late"))
    }

    @Test fun serviceShutdownCancelsEveryOutstandingWaiter() {
        val registry = SourceWebViewSyncRpcRegistry(64)
        val first = registry.register("callback-a", "request-a")
        val second = registry.register("callback-b", "request-b")
        assertEquals(2, registry.cancelAll("service stopped"))
        assertEquals("service stopped", first.await(1_000)?.value)
        assertEquals("service stopped", second.await(1_000)?.value)
        assertEquals(0, registry.size())
    }
}
