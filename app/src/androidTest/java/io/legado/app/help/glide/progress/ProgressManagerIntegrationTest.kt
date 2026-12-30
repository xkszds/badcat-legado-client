package io.legado.app.help.glide.progress

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class ProgressManagerIntegrationTest {

    @Test
    fun optionSuffixIsRemovedAndLiveMangaBodyReportsCompletionOnMainLooper() {
        val url = "https://images.example/progress.png"
        val urlWithOptions = "$url, " + """{"headers":{"Referer":"https://reader.example/"}}"""
        val events = CopyOnWriteArrayList<Pair<Boolean, Int>>()
        val completed = CountDownLatch(1)
        ProgressManager.addListener(urlWithOptions) { isComplete, percentage, _, _ ->
            events += isComplete to percentage
            if (isComplete) completed.countDown()
        }
        val payload = ByteArray(4096) { (it % 251).toByte() }
        val body = ProgressResponseBody(
            url,
            ProgressManager.LISTENER,
            payload.toResponseBody("image/png".toMediaType()),
        )

        try {
            body.byteStream().use { it.readBytes() }
            assertTrue("progress callback should complete", completed.await(5, TimeUnit.SECONDS))
            InstrumentationRegistry.getInstrumentation().waitForIdleSync()
            assertEquals(false, events.first().first)
            assertEquals(1, events.first().second)
            assertEquals(true, events.last().first)
            assertEquals(100, events.last().second)
            assertNull(ProgressManager.getProgressListener(url))
        } finally {
            ProgressManager.removeListener(urlWithOptions)
        }
    }
}
