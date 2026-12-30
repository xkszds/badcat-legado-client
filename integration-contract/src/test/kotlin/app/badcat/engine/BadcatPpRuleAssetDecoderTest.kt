package app.badcat.engine

import java.io.ByteArrayInputStream
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Job
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue

class BadcatPpRuleAssetDecoderTest {
    @Test
    fun decodesBrotliAndVerifiesExpectedDigest() {
        // Brotli's canonical empty stream; no encoder dependency is needed.
        val result = BadcatPpRuleAssetDecoder.decodeBrotliAsset(
            ByteArrayInputStream(byteArrayOf(0x3b)),
            expectedSha256 = EMPTY_SHA256,
        )
        assertContentEquals(byteArrayOf(), assertIs<EngineResult.Success<ByteArray>>(result).value)
    }

    @Test
    fun rejectsDigestMismatchAndInvalidDigestInput() {
        val mismatch = BadcatPpRuleAssetDecoder.decodeBrotliAsset(
            ByteArrayInputStream(byteArrayOf(0x3b)), expectedSha256 = "0".repeat(64),
        )
        assertEquals(EngineErrorCode.PARSE, assertIs<EngineResult.Failure>(mismatch).code)
        val invalid = BadcatPpRuleAssetDecoder.decodeBrotliAsset(
            ByteArrayInputStream(byteArrayOf(0x3b)), expectedSha256 = "not-a-digest",
        )
        assertEquals(EngineErrorCode.INVALID_SOURCE, assertIs<EngineResult.Failure>(invalid).code)
    }

    @Test
    fun closesInputAfterSuccessfulDecode() {
        val input = TrackingInputStream(byteArrayOf(0x3b))

        val result = BadcatPpRuleAssetDecoder.decodeBrotliAsset(
            input,
            expectedSha256 = EMPTY_SHA256,
        )

        assertIs<EngineResult.Success<ByteArray>>(result)
        assertTrue(input.closed)
    }

    @Test
    fun closesInputWhenDigestIsInvalidOrDecodingFails() {
        val invalidDigestInput = TrackingInputStream(byteArrayOf(0x3b))
        val invalidDigest = BadcatPpRuleAssetDecoder.decodeBrotliAsset(
            invalidDigestInput,
            expectedSha256 = "not-a-digest",
        )
        assertEquals(EngineErrorCode.INVALID_SOURCE, assertIs<EngineResult.Failure>(invalidDigest).code)
        assertTrue(invalidDigestInput.closed)

        val malformedInput = TrackingInputStream(byteArrayOf(0x00))
        val malformed = BadcatPpRuleAssetDecoder.decodeBrotliAsset(malformedInput)
        assertIs<EngineResult.Failure>(malformed)
        assertTrue(malformedInput.closed)
    }

    @Test
    fun rejectsBrotliExpansionBeyondDecodedLimit() {
        // 19-byte Brotli stream expands to MAX_DECODED_BYTES + 1 zero bytes.
        val expansionBomb = byteArrayOf(
            0xcb.toByte(), 0xff.toByte(), 0xff.toByte(), 0x3f, 0xf8.toByte(),
            0x25, 0x60, 0xe2.toByte(), 0xb1.toByte(), 0x40, 0x20, 0xf7.toByte(),
            0xfe.toByte(), 0x0f, 0x00, 0x00, 0x01, 0x30, 0x03,
        )
        val result = BadcatPpRuleAssetDecoder.decodeBrotliAsset(ByteArrayInputStream(expansionBomb))
        assertEquals(EngineErrorCode.UNSUPPORTED_RULE, assertIs<EngineResult.Failure>(result).code)
    }

    @Test
    fun rejectsCompressedInputBeyondLimitBeforeDecompression() {
        val oversized = ByteArray(BadcatPpRuleAssetDecoder.MAX_COMPRESSED_BYTES + 1)
        val result = BadcatPpRuleAssetDecoder.decodeBrotliAsset(ByteArrayInputStream(oversized))
        assertEquals(EngineErrorCode.UNSUPPORTED_RULE, assertIs<EngineResult.Failure>(result).code)
    }


    @Test
    fun propagatesCancellationAndClosesInputBeforeReading() {
        val job = Job().apply { cancel() }
        val input = TrackingInputStream(byteArrayOf(0x3b))

        assertFailsWith<CancellationException> {
            BadcatPpRuleAssetDecoder.decodeBrotliAsset(
                input,
                expectedSha256 = EMPTY_SHA256,
                coroutineContext = job,
            )
        }

        assertTrue(input.closed)
    }

    @Test
    fun propagatesCancellationDuringCompressedInputReadAndClosesInput() {
        val job = Job()
        val input = CancellingInputStream(byteArrayOf(0x3b)) { job.cancel() }

        assertFailsWith<CancellationException> {
            BadcatPpRuleAssetDecoder.decodeBrotliAsset(
                input,
                expectedSha256 = EMPTY_SHA256,
                coroutineContext = job,
            )
        }

        assertTrue(input.closed)
    }

    private class CancellingInputStream(
        bytes: ByteArray,
        private val onRead: () -> Unit,
    ) : ByteArrayInputStream(bytes) {
        var closed = false
            private set

        override fun read(buffer: ByteArray, offset: Int, length: Int): Int =
            super.read(buffer, offset, length).also { onRead() }

        override fun close() {
            closed = true
            super.close()
        }
    }

    private class TrackingInputStream(bytes: ByteArray) : ByteArrayInputStream(bytes) {
        var closed = false
            private set

        override fun close() {
            closed = true
            super.close()
        }
    }

    private companion object {
        const val EMPTY_SHA256 = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855"
    }
}
