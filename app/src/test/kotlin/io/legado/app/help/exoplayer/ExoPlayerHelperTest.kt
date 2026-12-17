package io.legado.app.help.exoplayer

import androidx.media3.common.MediaItem
import org.junit.Assert.assertEquals
import org.junit.Test

class ExoPlayerHelperTest {
    @Test
    fun createMediaItemPreservesPinnedUrlAndJsonHeadersEncoding() {
        val item: MediaItem = ExoPlayerHelper.createMediaItem(
            "https://media.example/audio.m3u8",
            linkedMapOf("Referer" to "https://reader.example/", "User-Agent" to "Badcat"),
        )

        assertEquals(
            "https://media.example/audio.m3u8🚧{\"Referer\":\"https://reader.example/\",\"User-Agent\":\"Badcat\"}",
            item.localConfiguration?.uri?.toString(),
        )
    }

    @Test
    fun createMediaItemEncodesAnEmptyHeaderMap() {
        val item = ExoPlayerHelper.createMediaItem("https://media.example/audio", emptyMap())
        assertEquals("https://media.example/audio🚧{}", item.localConfiguration?.uri?.toString())
    }
}
