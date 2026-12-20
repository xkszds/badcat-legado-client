package app.badcat.client.runtime

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertNotSame
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LegadoPageReviewIconBitmapCacheTest {

    @Test
    fun rendersAndCachesCountSpecificSvgBitmapsFromTheCapturedTemplate() {
        val cache = LegadoPageReviewIconBitmapCache()
        val template = """<svg xmlns="http://www.w3.org/2000/svg" width="100" height="40" viewBox="0 0 100 40"><rect x="1" y="1" width="98" height="38" rx="8" fill="#eeeeee"/><text x="50" y="27" text-anchor="middle" font-size="20">{{count}}</text></svg>"""
        cache.setTemplate(template, 2.5f)

        val first = cache.get(count = 7, widthPx = 100, heightPx = 40)
        val same = cache.get(count = 7, widthPx = 100, heightPx = 40)
        val otherCount = cache.get(count = 8, widthPx = 100, heightPx = 40)

        assertNotNull(first)
        assertSame(first, same)
        assertNotNull(otherCount)
        assertNotSame(first, otherCount)
    }

    @Test
    fun rejectsUnsupportedSvgAspectRatiosAndClearsOnTemplateChange() {
        val cache = LegadoPageReviewIconBitmapCache()
        val template = """<svg xmlns="http://www.w3.org/2000/svg" width="100" height="20" viewBox="0 0 100 20"><text x="0" y="15">{{count}}</text></svg>"""
        cache.setTemplate(template, 5f)
        assertNull(cache.get(1, 100, 20))

        cache.setTemplate(template, 2f)
        assertNotNull(cache.get(1, 100, 20))
        cache.clear()
        assertNull(cache.get(1, 100, 20))
    }
}
