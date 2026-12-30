package io.legado.app.help

import android.content.Context
import android.graphics.drawable.PictureDrawable
import android.widget.TextView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Base64

@RunWith(AndroidJUnit4::class)
class GlideImageGetterIntegrationTest {

    @Test
    fun inlineSvgDataUriProducesBoundedPictureDrawableWithoutDatabaseSourceLookup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val owner = TestLifecycleOwner()
        val textView = TextView(context)
        val svg = """<svg xmlns="http://www.w3.org/2000/svg" width="12" height="18"><rect width="12" height="18" fill="#000000"/></svg>"""
        val dataUrl = "data:image/svg+xml;base64," +
            Base64.getEncoder().encodeToString(svg.toByteArray(Charsets.UTF_8))
        val getter = GlideImageGetter(context, textView, owner.lifecycle, availableWidth = 100)

        try {
            val drawable = getter.getDrawable(dataUrl)
            assertTrue(drawable is PictureDrawable)
            assertEquals(12, drawable.bounds.width())
            assertEquals(18, drawable.bounds.height())
        } finally {
            getter.clear()
        }
    }

    private class TestLifecycleOwner : LifecycleOwner {
        override val lifecycle: LifecycleRegistry = LifecycleRegistry(this)
    }
}
