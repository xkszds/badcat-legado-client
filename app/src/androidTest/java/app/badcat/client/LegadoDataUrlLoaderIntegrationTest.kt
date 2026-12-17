package app.badcat.client

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bumptech.glide.Glide
import com.bumptech.glide.request.RequestOptions
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class LegadoDataUrlLoaderIntegrationTest {

    @Test
    fun mangaDataUriIsDecodedThroughPinnedAnalyzeUrlAndImageUtilsPath() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        MangaImageContext.clear()
        val dataUrl = "data:image/png;base64," +
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+j2ioAAAAASUVORK5CYII="
        val target = Glide.with(context)
            .asBitmap()
            .load(dataUrl)
            .apply(RequestOptions().set(SharedGlideUrlModelLoader.mangaOption, true))
            .submit()

        try {
            val bitmap = target.get(15, TimeUnit.SECONDS)
            assertEquals(1, bitmap.width)
            assertEquals(1, bitmap.height)
        } finally {
            Glide.with(context).clear(target)
        }
    }
}
