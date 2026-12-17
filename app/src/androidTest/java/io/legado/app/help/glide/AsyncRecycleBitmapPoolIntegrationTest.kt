package io.legado.app.help.glide

import android.graphics.Bitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bumptech.glide.load.engine.bitmap_recycle.BitmapPoolAdapter
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

@RunWith(AndroidJUnit4::class)
class AsyncRecycleBitmapPoolIntegrationTest {

    @Test
    fun putDelegatesOnThePinnedGlobalSingleThreadExecutor() {
        val callingThread = Thread.currentThread()
        val workerThread = AtomicReference<Thread?>()
        val entered = CountDownLatch(1)
        val release = CountDownLatch(1)
        val delegate = object : BitmapPoolAdapter() {
            override fun put(bitmap: Bitmap) {
                workerThread.set(Thread.currentThread())
                entered.countDown()
                release.await(5, TimeUnit.SECONDS)
            }
        }
        val pool = AsyncRecycleBitmapPool(delegate)
        val bitmap = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)

        try {
            pool.put(bitmap)
            assertTrue("bitmap recycle must be dispatched", entered.await(5, TimeUnit.SECONDS))
            assertTrue("delegate.put must not run on the caller thread", workerThread.get() !== callingThread)
        } finally {
            release.countDown()
            bitmap.recycle()
        }
    }
}
