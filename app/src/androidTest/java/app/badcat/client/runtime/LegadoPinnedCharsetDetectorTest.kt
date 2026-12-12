package app.badcat.client.runtime

import io.legado.app.lib.icu4j.CharsetDetector
import java.nio.charset.Charset
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LegadoPinnedCharsetDetectorTest {
    @Test
    fun pinnedUpstreamDetectorIdentifiesAndDecodesGb18030Html() {
        val original = "<html><head></head><body>这是用于检测简体中文编码的测试文本。</body></html>"
        val bytes = original.toByteArray(Charset.forName("GB18030"))
        val detected = CharsetDetector().setText(bytes).detect()
        assertNotNull(detected)
        assertEquals(original, String(bytes, Charset.forName(detected!!.name)))
    }
}
