package app.badcat.client

import java.io.ByteArrayInputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ReaderHighlightRuleFileBoundsTest {
    @Test
    fun acceptsUtf8FilesAtTheExactByteLimit() {
        val bytes = "猫".toByteArray(Charsets.UTF_8)
        assertEquals("猫", readBoundedHighlightRuleFile(ByteArrayInputStream(bytes), bytes.size))
    }

    @Test
    fun rejectsFilesThatExceedTheByteLimitIncludingMultibyteText() {
        val bytes = "猫a".toByteArray(Charsets.UTF_8)
        assertThrows(IllegalArgumentException::class.java) {
            readBoundedHighlightRuleFile(ByteArrayInputStream(bytes), 3)
        }
    }

    @Test
    fun rejectsNonPositiveLimits() {
        assertThrows(IllegalArgumentException::class.java) {
            readBoundedHighlightRuleFile(ByteArrayInputStream(byteArrayOf()), 0)
        }
    }
}
