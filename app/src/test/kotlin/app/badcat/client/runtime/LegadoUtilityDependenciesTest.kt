package app.badcat.client.runtime

import io.legado.app.utils.StringUtils
import io.legado.app.utils.UrlUtil
import org.junit.Assert.assertEquals
import org.junit.Test

class LegadoUtilityDependenciesTest {
    @Test fun stringToIntHandlesFullWidthAndChineseNumerals() {
        assertEquals(123, StringUtils.stringToInt("１２３"))
        assertEquals(102, StringUtils.stringToInt("一百零二"))
        assertEquals(-1, StringUtils.stringToInt(null))
    }
    @Test fun suffixParsingStripsQueryFragmentAndRuleOptions() {
        assertEquals("txt", UrlUtil.getSuffix("https://example.test/book.txt?token=1"))
        assertEquals("zip", UrlUtil.getSuffix("https://example.test/archive.zip,{\"x\":1}"))
        assertEquals("ext", UrlUtil.getSuffix("https://example.test/no-extension"))
    }
}
