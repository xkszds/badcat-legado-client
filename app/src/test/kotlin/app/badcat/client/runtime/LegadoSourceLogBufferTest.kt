package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Test

@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [35], application = android.app.Application::class)
class LegadoSourceLogBufferTest {
    @Test
    fun replacementRuleLogUsesPinnedPayloadAndReturnsOriginalValue() {
        LegadoSourceLogBuffer.clear()
        val original = "replacement output"
        val returned = LegadoRegexJsExtensions("rule-1").log(original)
        assertEquals(original, returned)
        assertEquals(
            listOf("替换净化规则 rule-1 输出: replacement output"),
            LegadoSourceLogBuffer.snapshot(),
        )
        LegadoSourceLogBuffer.clear()
    }

    @Test
    fun retainsLatestHundredMessagesInInsertionOrder() {
        LegadoSourceLogBuffer.clear()
        repeat(105) { LegadoSourceLogBuffer.put("entry-$it") }
        val entries = LegadoSourceLogBuffer.snapshot()
        assertEquals(100, entries.size)
        assertEquals("entry-5", entries.first())
        assertEquals("entry-104", entries.last())
        LegadoSourceLogBuffer.clear()
        assertEquals(emptyList<String>(), LegadoSourceLogBuffer.snapshot())
    }
}
