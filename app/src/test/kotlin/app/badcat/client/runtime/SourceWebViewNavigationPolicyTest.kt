package app.badcat.client.runtime

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SourceWebViewNavigationPolicyTest {
    @Test
    fun crossOriginTargetIsReissuedOnlyOnceAfterCredentialFiltering() {
        val guard = CrossOriginNavigationReissueGuard()

        assertTrue(guard.shouldReissue("https://accounts.example.test/login"))
        assertFalse(guard.shouldReissue("https://accounts.example.test/login"))
    }

    @Test
    fun distinctRedirectTargetsCanEachBeReissuedOnce() {
        val guard = CrossOriginNavigationReissueGuard()

        assertTrue(guard.shouldReissue("https://accounts.example.test/login"))
        assertTrue(guard.shouldReissue("https://cdn.example.test/continue"))
        assertFalse(guard.shouldReissue("https://accounts.example.test/login"))
        assertFalse(guard.shouldReissue("https://cdn.example.test/continue"))
    }
}
