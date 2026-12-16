package app.badcat.client.runtime

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SharedPreferencesSourceCookieJarAndroidTest {
    @Test
    fun removeForUrlAlsoRemovesTheWebViewCookieForThatUrl() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val url = "https://reader.example/book"
        var removedUrl: String? = null
        val jar = SharedPreferencesSourceCookieJar(
            context = context,
            sourceId = "cookie-removal-test",
            webViewCookieRemover = { removedUrl = it },
        )

        jar.removeForUrl(url)

        assertEquals(url, removedUrl)
    }

    @Test
    fun blankUrlDoesNotInvokeWebViewCookieRemoval() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        var invoked = false
        val jar = SharedPreferencesSourceCookieJar(
            context = context,
            webViewCookieRemover = { invoked = true },
        )

        jar.removeForUrl("")

        assertEquals(false, invoked)
    }
}
