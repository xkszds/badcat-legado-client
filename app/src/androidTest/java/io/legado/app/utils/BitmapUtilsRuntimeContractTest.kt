package io.legado.app.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.util.Size
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BitmapUtilsRuntimeContractTest {
    @Test
    fun pngDetectionAndImageSizeUseRealBitmapData() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val source = Bitmap.createBitmap(12, 8, Bitmap.Config.ARGB_8888)
        val output = ByteArrayOutputStream()
        val file = File(context.cacheDir, "bitmap-" + UUID.randomUUID() + ".png")
        try {
            assertTrue(source.compress(Bitmap.CompressFormat.PNG, 100, output))
            val bytes = output.toByteArray()
            assertTrue(BitmapUtils.isImage(bytes))
            file.writeBytes(bytes)
            assertEquals(Size(12, 8), BitmapUtils.getImageSize(file.absolutePath))
        } finally {
            BitmapUtils.removeImageSizeCache(file.absolutePath)
            file.delete()
            source.recycle()
        }
    }

    @Test
    fun resizeAndStackBlurPreserveExpectedImageDimensions() {
        val source = Bitmap.createBitmap(16, 12, Bitmap.Config.ARGB_8888)
        source.eraseColor(Color.BLUE)
        val resized = source.resizeAndRecycle(8, 6)
        try {
            assertTrue(source.isRecycled)
            assertEquals(8, resized.width)
            assertEquals(6, resized.height)
            val blurred = resized.stackBlur(radius = 1)
            try {
                assertEquals(8, blurred.width)
                assertEquals(6, blurred.height)
            } finally {
                if (blurred !== resized) blurred.recycle()
            }
        } finally {
            if (!resized.isRecycled) resized.recycle()
        }
    }
}
