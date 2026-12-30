package io.legado.app.help.glide

import com.bumptech.glide.load.Options
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [35], application = android.app.Application::class)
class LegadoDataUrlLoaderTest {

    private val loader = LegadoDataUrlLoader()
    private val dataUrl = "data:image/png;base64,AA=="

    @Test
    fun dataUriLoadsWhenMangaOptionIsUnspecified() {
        assertNotNull(loader.buildLoadData(dataUrl, 1, 1, Options()))
    }

    @Test
    fun explicitFalseMangaOptionLeavesTheDataUriToOtherLoaders() {
        val options = Options().set(OkHttpModelLoader.mangaOption, false)
        assertNull(loader.buildLoadData(dataUrl, 1, 1, options))
    }
}
