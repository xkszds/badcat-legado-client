package io.legado.app.service

import android.app.DownloadManager
import android.app.NotificationManager
import io.legado.app.utils.isPromotableNotificationChannel
import io.legado.app.utils.progressPercent
import io.legado.app.utils.shouldPromoteProgressNotification
import io.legado.app.utils.supportsPromotedNotifications
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadNotificationHelpersTest {
    @Test
    fun promotedProgressRequiresEveryEligibilityGate() {
        assertFalse(supportsPromotedNotifications(35))
        assertTrue(supportsPromotedNotifications(36))
        assertTrue(shouldPromoteProgressNotification(true, true, true, true))
        assertFalse(shouldPromoteProgressNotification(false, true, true, true))
        assertFalse(shouldPromoteProgressNotification(true, false, true, true))
        assertFalse(shouldPromoteProgressNotification(true, true, false, true))
        assertFalse(shouldPromoteProgressNotification(true, true, true, false))
    }

    @Test
    fun progressAndDownloadStatusAreBounded() {
        assertNull(progressPercent(1, 0))
        assertEquals(0, progressPercent(-1, 100))
        assertEquals(50, progressPercent(50, 100))
        assertEquals(100, progressPercent(101, 100))
        assertTrue(isActiveDownloadStatus(DownloadManager.STATUS_PENDING))
        assertTrue(isActiveDownloadStatus(DownloadManager.STATUS_RUNNING))
        assertFalse(isActiveDownloadStatus(DownloadManager.STATUS_SUCCESSFUL))
        assertFalse(isPromotableNotificationChannel(NotificationManager.IMPORTANCE_MIN))
        assertTrue(isPromotableNotificationChannel(NotificationManager.IMPORTANCE_LOW))
    }
}
