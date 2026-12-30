package io.legado.app.model.localBook

import java.io.FileNotFoundException
import java.util.concurrent.CancellationException
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalBookMissingFileRecoveryTest {
    @Test
    fun securityAndCancellationErrorsAreNotTreatedAsMissingFiles() {
        assertFalse(isMissingLocalBookFile(false, false, SecurityException("denied")))
        assertFalse(isMissingLocalBookFile(false, false, CancellationException("cancelled")))
    }

    @Test
    fun contentUriRecoveryRequiresARecognizedMissingFileError() {
        assertTrue(isMissingLocalBookFile(true, false, FileNotFoundException("missing")))
        assertTrue(isMissingLocalBookFile(true, false, IllegalArgumentException("java.io.FileNotFoundException: missing")))
        assertFalse(isMissingLocalBookFile(true, false, SecurityException("permission denied")))
        assertFalse(isMissingLocalBookFile(true, false, IllegalStateException("provider failure")))
    }

    @Test
    fun fileUriRecoveryOnlyRunsWhenTheFileIsAbsent() {
        assertTrue(isMissingLocalBookFile(false, false, IllegalStateException("open failed")))
        assertFalse(isMissingLocalBookFile(false, true, IllegalStateException("open failed")))
    }
}
