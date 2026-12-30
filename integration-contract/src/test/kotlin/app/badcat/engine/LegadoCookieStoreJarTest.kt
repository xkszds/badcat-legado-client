package app.badcat.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LegadoCookieStoreJarTest {
    @Test
    fun storedCookieValuesOverrideExplicitRequestValues() {
        assertEquals(
            "sid=stored; theme=dark; token=a=b",
            mergeLegadoCookieHeaders(
                requestCookie = "sid=explicit; theme=dark",
                storedCookie = "sid=stored; token=a=b",
            ),
        )
    }

    @Test
    fun preservesExplicitCookieWhenStoreIsEmpty() {
        assertEquals(
            "sid=explicit",
            mergeLegadoCookieHeaders("sid=explicit", null),
        )
    }

    @Test
    fun returnsNullWhenBothCookieSourcesAreEmpty() {
        assertNull(mergeLegadoCookieHeaders("", " ; malformed"))
    }

    @Test
    fun preservesUpstreamEmptyCookieNameAndDropsEmptyValue() {
        assertEquals(
            "=value",
            mergeLegadoCookieHeaders("=value; ignored=", null),
        )
    }

    @Test
    fun nullLiteralIsRetainedLikeUpstreamCookieStore() {
        assertEquals(
            "sid=null",
            mergeLegadoCookieHeaders(null, "sid=null; ignored="),
        )
    }
}
