package io.legado.app.utils

import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Test

@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [35], application = android.app.Application::class)
class IntentTypeContractTest {

    @Test
    fun mapsPinnedFileExtensionsToMimeFamilies() {
        assertEquals("image/*", IntentType.from(Uri.parse("content://provider/photo.png")))
        assertEquals("text/plain", IntentType.from("chapter.txt"))
        assertEquals("application/vnd.android.package-archive", IntentType.from("app.apk"))
        assertEquals("*/*", IntentType.from("archive.7z"))
    }
}
