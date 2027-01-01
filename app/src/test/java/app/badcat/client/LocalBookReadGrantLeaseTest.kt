package app.badcat.client

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalBookReadGrantLeaseTest {

    @Test
    fun failedAttemptReleasesOnlyGrantAcquiredByThatAttempt() {
        var releases = 0
        val lease = LocalBookReadGrantLease(acquiredByThisAttempt = true) { releases++ }

        lease.close()
        lease.close()

        assertEquals(1, releases)
    }

    @Test
    fun preexistingGrantIsNeverReleasedByFailedAttempt() {
        var releases = 0
        val lease = LocalBookReadGrantLease(acquiredByThisAttempt = false) { releases++ }

        lease.close()

        assertEquals(0, releases)
    }

    @Test
    fun committedGrantIsRetained() {
        var releases = 0
        val lease = LocalBookReadGrantLease(acquiredByThisAttempt = true) { releases++ }

        lease.retain()
        lease.close()

        assertEquals(0, releases)
    }
}
