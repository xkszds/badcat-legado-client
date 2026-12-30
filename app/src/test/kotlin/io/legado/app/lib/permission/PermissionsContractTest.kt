package io.legado.app.lib.permission

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class PermissionsContractTest {

    @Test
    fun pinnedPermissionNamesRemainExact() {
        assertEquals("android.permission.POST_NOTIFICATIONS", Permissions.POST_NOTIFICATIONS)
        assertEquals("android.permission.READ_EXTERNAL_STORAGE", Permissions.READ_EXTERNAL_STORAGE)
        assertEquals("android.permission.WRITE_EXTERNAL_STORAGE", Permissions.WRITE_EXTERNAL_STORAGE)
        assertEquals("android.permission.MANAGE_EXTERNAL_STORAGE", Permissions.MANAGE_EXTERNAL_STORAGE)
        assertEquals("android.permission.SYSTEM_ALERT_WINDOW", Permissions.SYSTEM_ALERT_WINDOW)
        assertEquals("android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS", Permissions.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
    }

    @Test
    fun permissionGroupsPreservePinnedMembershipAndOrder() {
        assertArrayEquals(arrayOf(Permissions.READ_CALENDAR, Permissions.WRITE_CALENDAR), Permissions.Group.CALENDAR)
        assertArrayEquals(arrayOf(Permissions.READ_CONTACTS, Permissions.WRITE_CONTACTS, Permissions.GET_ACCOUNTS), Permissions.Group.CONTACTS)
        assertArrayEquals(arrayOf(Permissions.ACCESS_FINE_LOCATION, Permissions.ACCESS_COARSE_LOCATION), Permissions.Group.LOCATION)
        assertArrayEquals(arrayOf(Permissions.SEND_SMS, Permissions.RECEIVE_SMS, Permissions.READ_SMS, Permissions.RECEIVE_WAP_PUSH, Permissions.RECEIVE_MMS), Permissions.Group.SMS)
    }
}
