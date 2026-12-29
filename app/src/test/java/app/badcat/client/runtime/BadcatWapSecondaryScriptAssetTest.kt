package app.badcat.client.runtime

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.security.MessageDigest
import java.util.Properties

@RunWith(RobolectricTestRunner::class)
class BadcatWapSecondaryScriptAssetTest {

    @Test
    fun helperAssetIsCataloguedAsJsLibScriptFieldNineNotPpRuleVersion() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val metadata = Properties().apply {
            context.assets.open("badcat/wap/search-bundle.properties").use(::load)
        }

        assertEquals("8", metadata.getProperty("book_detail_script_field"))
        assertEquals("not-packaged", metadata.getProperty("book_detail_script_asset"))
        assertEquals("9", metadata.getProperty("js_lib_script_field"))
        assertEquals("badcat/wap/secondary-script.js", metadata.getProperty("js_lib_script_asset"))
        assertFalse(metadata.containsKey("secondary_script_field"))
        assertFalse(metadata.containsKey("js_lib_script_field", "7"))

        val bytes = context.assets.open("badcat/wap/secondary-script.js").use { it.readBytes() }
        assertEquals(2_379, bytes.size)
        val sha256 = MessageDigest.getInstance("SHA-256")
            .digest(bytes)
            .joinToString("") { "%02x".format(it) }
        assertEquals(
            "cab485b199e8d00ebde4c2c44aec6bf91fd7b11a8bb59649126be9507bcf53bf",
            sha256,
        )

        val script = bytes.toString(Charsets.UTF_8)
        listOf("btoa", "atob", "globalmatch", "utf8_decode", "base64_decode").forEach {
            assertTrue("Missing helper function: $it", script.contains("$it:"))
        }
        assertNotNull(metadata.getProperty("script_field"))
    }
}
