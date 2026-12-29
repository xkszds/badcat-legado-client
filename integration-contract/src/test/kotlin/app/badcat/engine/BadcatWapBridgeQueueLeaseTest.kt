package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BadcatWapBridgeQueueLeaseTest {
    private val searchUrl = "https://m.baidu.com/s?word=novel"

    @Test
    fun acceptsQueueReturnOnTheSameSearchDocument() {
        val lease = BadcatWapBridgeQueueLease()
        lease.begin(searchUrl, 4, 100)
        assertTrue(lease.canAcceptReturn(searchUrl, 4, 200))
    }

    @Test
    fun acceptsQueueReturnAfterTheSelectedTargetNavigationStarts() {
        val lease = BadcatWapBridgeQueueLease()
        lease.begin(searchUrl, 4, 100)
        val target = "https://book.example/detail/1"
        lease.observeMainFrameNavigation(searchUrl, 4, target, 110)
        assertTrue(lease.canAcceptReturn(target, 5, 120))
    }

    @Test
    fun acceptsReturnWhilePageStartedHasAdvancedButWebViewUrlHasNot() {
        val lease = BadcatWapBridgeQueueLease()
        lease.begin(searchUrl, 4, 100)
        lease.observeMainFrameNavigation(searchUrl, 4, "https://book.example/detail/1", 110)
        assertTrue(lease.canAcceptReturn(searchUrl, 5, 120))
    }

    @Test
    fun rejectsQueueReturnFromAnUnrelatedPage() {
        val lease = BadcatWapBridgeQueueLease()
        lease.begin(searchUrl, 4, 100)
        lease.observeMainFrameNavigation(searchUrl, 4, "https://book.example/detail/1", 110)
        assertFalse(lease.canAcceptReturn("https://other.example/", 5, 120))
    }

    @Test
    fun rejectsExpiredQueueReturnAndConsumesExpiredLease() {
        val lease = BadcatWapBridgeQueueLease(lifetimeMs = 100)
        lease.begin(searchUrl, 4, 100)
        assertFalse(lease.canAcceptReturn(searchUrl, 4, 201))
        assertFalse(lease.canAcceptReturn(searchUrl, 4, 202))
    }

    @Test
    fun clearsLeaseWhenANewSearchDocumentStarts() {
        val lease = BadcatWapBridgeQueueLease()
        lease.begin(searchUrl, 4, 100)
        lease.onMainFramePageStarted("https://m.baidu.com/s?word=another", 5)
        assertFalse(lease.canAcceptReturn(searchUrl, 4, 120))
    }

    @Test
    fun oneQueueReturnCannotBeReplayed() {
        val lease = BadcatWapBridgeQueueLease()
        lease.begin(searchUrl, 4, 100)
        assertTrue(lease.canAcceptReturn(searchUrl, 4, 110))
        lease.consume()
        assertFalse(lease.canAcceptReturn(searchUrl, 4, 120))
    }
}
