package io.legado.app.data.entities.rule

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Test

class ExploreKindTest {
    @Test
    fun equalityUsesPinnedExploreIdentityFieldsOnly() {
        val first = ExploreKind(
            title = "分类",
            url = "https://example.com/list",
            type = ExploreKind.Type.url,
            action = "open",
            default = "all",
            chars = arrayOf("a"),
        )
        val presentationOnlyChange = first.copy(
            chars = arrayOf("b"),
            viewName = "different",
            style = FlexChildStyle(layout_flexGrow = 2F),
        )

        assertEquals(first, presentationOnlyChange)
        assertEquals(first.hashCode(), presentationOnlyChange.hashCode())
        assertNotEquals(first, first.copy(title = "其他"))
        assertNotEquals(first, first.copy(type = ExploreKind.Type.text))
        assertNotEquals(first, first.copy(url = "https://example.com/other"))
        assertNotEquals(first, first.copy(action = "close"))
        assertNotEquals(first, first.copy(default = "none"))
    }

    @Test
    fun styleUsesPinnedDefaultWhenNoStyleWasSupplied() {
        assertSame(FlexChildStyle.defaultStyle, ExploreKind().style())
        val custom = FlexChildStyle(layout_flexGrow = 2F)
        assertSame(custom, ExploreKind(style = custom).style())
    }
}
