package io.legado.app.data.entities.rule

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Test

class RowUiTest {
    @Test
    fun rowEqualityUsesOnlyPinnedIdentityFields() {
        val first = RowUi(
            name = "账号",
            type = RowUi.Type.text,
            action = "submit",
            default = "guest",
            key = "username",
            hint = "输入账号",
        )
        val sameIdentity = first.copy(
            key = "account",
            hint = "different hint",
            value = "other",
            options = listOf("a", "b"),
            countdown = 10,
            style = FlexChildStyle(layout_flexGrow = 2F),
        )
        assertEquals(first, sameIdentity)
        assertEquals(first.hashCode(), sameIdentity.hashCode())
        assertNotEquals(first, first.copy(action = "cancel"))
        assertNotEquals(first, first.copy(default = "admin"))
    }

    @Test
    fun styleUsesPinnedDefaultAndAlignSelfMapping() {
        val row = RowUi(name = "标题")
        assertSame(FlexChildStyle.defaultStyle, row.style())
        assertEquals(-1, FlexChildStyle().alignSelf())
        assertEquals(0, FlexChildStyle(layout_alignSelf = "flex_start").alignSelf())
        assertEquals(1, FlexChildStyle(layout_alignSelf = "flex_end").alignSelf())
        assertEquals(2, FlexChildStyle(layout_alignSelf = "center").alignSelf())
        assertEquals(3, FlexChildStyle(layout_alignSelf = "baseline").alignSelf())
        assertEquals(4, FlexChildStyle(layout_alignSelf = "stretch").alignSelf())
        assertEquals(-1, FlexChildStyle(layout_alignSelf = "unknown").alignSelf())
    }
}
