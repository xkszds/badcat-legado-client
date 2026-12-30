package io.legado.app.ui.file

import android.content.Intent
import org.junit.Assert.assertEquals
import org.junit.Test

class HandleFileActivityPermissionFlagsTest {

    @Test
    fun persistsOnlyRequestedGrantFlagsAndIgnoresSecurityFailures() {
        val requested = Intent.FLAG_GRANT_READ_URI_PERMISSION or
            Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        val attempted = mutableListOf<Int>()

        val persisted = takePersistableUriPermissions(requested) { flag ->
            attempted += flag
            if (flag == Intent.FLAG_GRANT_WRITE_URI_PERMISSION) {
                throw SecurityException("provider rejected write grant")
            }
        }

        assertEquals(
            listOf(
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            ),
            attempted
        )
        assertEquals(Intent.FLAG_GRANT_READ_URI_PERMISSION, persisted)
    }

    @Test
    fun ignoresFlagsOutsideReadAndWriteGrantSet() {
        val attempted = mutableListOf<Int>()
        val persisted = takePersistableUriPermissions(Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION) {
            attempted += it
        }
        assertEquals(emptyList<Int>(), attempted)
        assertEquals(0, persisted)
    }
}
