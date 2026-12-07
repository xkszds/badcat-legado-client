package app.badcat.client

import java.io.ByteArrayInputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BookSourceNetworkImporterBoundedResponseTest {

    @Test
    fun boundedResponseStreamAcceptsExactLimitAndRejectsTheFirstOversizedRead() {
        val exact = BookSourceNetworkImporter.BoundedBookSourceResponseInputStream(
            ByteArrayInputStream(ByteArray(8) { it.toByte() }),
            8,
        )
        val exactBuffer = ByteArray(8)
        assertEquals(8, exact.read(exactBuffer))
        assertEquals(-1, exact.read())

        val oversized = BookSourceNetworkImporter.BoundedBookSourceResponseInputStream(
            ByteArrayInputStream(ByteArray(9) { it.toByte() }),
            8,
        )
        val failure = runCatching { oversized.read(ByteArray(16)) }.exceptionOrNull()

        assertTrue(failure is BookSourceNetworkImporter.ResponseTooLargeException)
    }
}
