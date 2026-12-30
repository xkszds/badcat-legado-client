package app.badcat.engine

import java.io.ByteArrayOutputStream
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs

class BadcatPpRuleCatalogTest {

    @Test
    fun selectsOnlyExactNormalizedHostAndRetainsOriginalWireBytes() {
        val bytes = response(config("reader.example"), config("xn--fsqu00a.xn--0zwm56d"))
        val catalog = assertIs<EngineResult.Success<BadcatPpRuleCatalog>>(
            BadcatPpRuleCatalog.decode(bytes),
        ).value

        assertEquals("reader.example", assertIs<EngineResult.Success<BadcatPpConfigItem?>>(
            catalog.selectForUrl("HTTPS://READER.EXAMPLE:8443/book/1"),
        ).value?.host)
        assertEquals(
            null,
            assertIs<EngineResult.Success<BadcatPpConfigItem?>>(
                catalog.selectForUrl("https://sub.reader.example/book/1"),
            ).value,
        )
        assertEquals(
            "xn--fsqu00a.xn--0zwm56d",
            assertIs<EngineResult.Success<BadcatPpConfigItem?>>(
                catalog.selectForUrl("https://例子.测试/book"),
            ).value?.host,
        )

        val snapshot = catalog.originalWireBytes()
        assertContentEquals(bytes, snapshot)
        snapshot[0] = (snapshot[0].toInt() xor 0x7f).toByte()
        assertContentEquals(bytes, catalog.originalWireBytes())
    }

    @Test
    fun exposesCatalogItemsAsAnImmutableSnapshotWithoutDesynchronizingHostIndex() {
        val catalog = assertIs<EngineResult.Success<BadcatPpRuleCatalog>>(
            BadcatPpRuleCatalog.decode(response(config("reader.example"))),
        ).value

        val exposedItems = catalog.items
        assertEquals("reader.example", exposedItems.single().host)
        val mutation = runCatching {
            @Suppress("UNCHECKED_CAST")
            (exposedItems as MutableList<BadcatPpConfigItem>).clear()
        }
        assertIs<UnsupportedOperationException>(mutation.exceptionOrNull())
        assertEquals(1, catalog.items.size)
        assertEquals(
            "reader.example",
            assertIs<EngineResult.Success<BadcatPpConfigItem?>>(
                catalog.selectForUrl("https://reader.example/chapter"),
            ).value?.host,
        )
    }

    @Test
    fun rejectsMalformedUrlsAndAmbiguousDuplicateHosts() {
        val catalog = assertIs<EngineResult.Success<BadcatPpRuleCatalog>>(
            BadcatPpRuleCatalog.decode(response(config("reader.example"), config("READER.EXAMPLE"))),
        ).value

        assertEquals(
            EngineErrorCode.INVALID_SOURCE,
            assertIs<EngineResult.Failure>(catalog.selectForUrl("javascript:alert(1)")).code,
        )
        assertEquals(
            EngineErrorCode.INVALID_SOURCE,
            assertIs<EngineResult.Failure>(catalog.selectForUrl("https://user:pass@reader.example/")).code,
        )
        assertEquals(
            EngineErrorCode.PARSE,
            assertIs<EngineResult.Failure>(catalog.selectForUrl("https://reader.example/")).code,
        )
    }

    private fun response(vararg configs: ByteArray): ByteArray =
        varintField(1, 0) + stringField(2, "OK") + varintField(3, 1) +
            configs.fold(ByteArray(0)) { accumulated, config ->
                accumulated + bytesField(4, config)
            } + varintField(7, 1)

    private fun config(host: String): ByteArray = stringField(1, host)

    private fun stringField(number: Int, value: String): ByteArray =
        bytesField(number, value.toByteArray(Charsets.UTF_8))

    private fun varintField(number: Int, value: Int): ByteArray =
        varint((number shl 3).toLong()) + varint(value.toLong())

    private fun bytesField(number: Int, value: ByteArray): ByteArray =
        varint(((number shl 3) or 2).toLong()) + varint(value.size.toLong()) + value

    private fun varint(value: Long): ByteArray {
        var remaining = value
        val output = ByteArrayOutputStream()
        while ((remaining and -128L) != 0L) {
            output.write(((remaining and 0x7fL) or 0x80L).toInt())
            remaining = remaining ushr 7
        }
        output.write(remaining.toInt())
        return output.toByteArray()
    }
}
