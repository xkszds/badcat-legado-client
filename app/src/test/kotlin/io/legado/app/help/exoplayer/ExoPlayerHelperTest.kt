package io.legado.app.help.exoplayer

import android.net.Uri
import androidx.media3.datasource.DataSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import java.io.File
import org.junit.Test
import org.robolectric.annotation.Config
import org.robolectric.RobolectricTestRunner
import org.junit.runner.RunWith

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class ExoPlayerHelperTest {
    @Test
    fun createMediaItemPreservesPinnedUrlAndJsonHeadersEncoding() {
        val item = ExoPlayerHelper.createMediaItem(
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

    @Test
    fun resolvingDataSpecStripsDelimiterAndAppliesHeadersWithoutDroppingMetadata() {
        val spec = DataSpec.Builder()
            .setUri(Uri.parse("https://media.example/audio🚧{\"Referer\":\"https://reader.example/\",\"User-Agent\":\"Badcat\"}"))
            .setHttpRequestHeaders(mapOf("X-Existing" to "kept", "Referer" to "old"))
            .setPosition(12)
            .setLength(256)
            .setKey("audio-cache-key")
            .setFlags(DataSpec.FLAG_ALLOW_GZIP)
            .setCustomData("opaque")
            .build()
        val resolved = ExoPlayerHelper.resolveDataSpec(spec)
        assertEquals(Uri.parse("https://media.example/audio"), resolved.uri)
        assertEquals("https://reader.example/", resolved.httpRequestHeaders["Referer"])
        assertEquals("Badcat", resolved.httpRequestHeaders["User-Agent"])
        assertEquals("kept", resolved.httpRequestHeaders["X-Existing"])
        assertEquals(12L, resolved.position)
        assertEquals(256L, resolved.length)
        assertEquals("audio-cache-key", resolved.key)
        assertEquals(DataSpec.FLAG_ALLOW_GZIP, resolved.flags)
        assertEquals("opaque", resolved.customData)
    }

    @Test
    fun resolvingUnencodedDataSpecReturnsOriginalInstance() {
        val spec = DataSpec(Uri.parse("https://media.example/plain"))
        assertSame(spec, ExoPlayerHelper.resolveDataSpec(spec))
    }

    @Test
    fun playlistMediaSourceUsesTheSameHeaderResolvingTransportAsSingleItems() {
        val source = projectFile("src/main/java/io/legado/app/help/exoplayer/ExoPlayerHelper.kt").readText()
        val playlistMethod = source.substringAfter("fun getMediaSource(").substringBefore("\n    }\n}")

        assertTrue(playlistMethod.contains("resolvingDataSourceFactory(context.applicationContext)"))
        assertTrue(playlistMethod.contains("createMediaSource(createMediaItem(uri, headers))"))
    }

    @Test
    fun malformedHeaderJsonStillStripsDelimiter() {
        val spec = DataSpec(Uri.parse("https://media.example/audio🚧not-json"))
        val resolved = ExoPlayerHelper.resolveDataSpec(spec)
        assertEquals(Uri.parse("https://media.example/audio"), resolved.uri)
        assertEquals(emptyMap<String, String>(), resolved.httpRequestHeaders)
    }

    private fun projectFile(path: String): File =
        listOf(File("app/$path"), File(path)).firstOrNull { it.isFile }
            ?: error("Missing project file: $path")
}
