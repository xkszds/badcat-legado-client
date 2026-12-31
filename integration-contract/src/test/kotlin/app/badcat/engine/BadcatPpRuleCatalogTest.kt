package app.badcat.engine

import java.io.ByteArrayOutputStream
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Job
import kotlin.coroutines.CoroutineContext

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
    fun nestedUnknownFieldByteArraysCannotMutateTheCatalogSnapshot() {
        val itemUnknown = bytesField(99, byteArrayOf(1, 2, 3))
        val ruleUnknown = bytesField(99, byteArrayOf(4, 5, 6))
        val encodedRule = stringField(2, "//div") + ruleUnknown
        val encodedItem = stringField(1, "reader.example") +
            bytesField(2, encodedRule) +
            itemUnknown
        val catalog = assertIs<EngineResult.Success<BadcatPpRuleCatalog>>(
            BadcatPpRuleCatalog.decode(response(encodedItem)),
        ).value

        val exposed = catalog.items.single()
        exposed.unknownFields.single()[0] = 99
        exposed.listRule!!.unknownFields.single()[0] = 98
        val listMutation = runCatching {
            @Suppress("UNCHECKED_CAST")
            (exposed.unknownFields as MutableList<ByteArray>).clear()
        }
        assertIs<UnsupportedOperationException>(listMutation.exceptionOrNull())

        val selected = assertIs<EngineResult.Success<BadcatPpConfigItem?>>(
            catalog.selectForUrl("https://reader.example/chapter"),
        ).value!!
        selected.unknownFields.single()[1] = 97
        selected.listRule!!.unknownFields.single()[1] = 96

        val fresh = catalog.items.single()
        assertContentEquals(itemUnknown, fresh.unknownFields.single())
        assertContentEquals(ruleUnknown, fresh.listRule!!.unknownFields.single())
        val selectedAgain = assertIs<EngineResult.Success<BadcatPpConfigItem?>>(
            catalog.selectForUrl("https://reader.example/chapter"),
        ).value!!
        assertContentEquals(itemUnknown, selectedAgain.unknownFields.single())
        assertContentEquals(ruleUnknown, selectedAgain.listRule!!.unknownFields.single())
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

    @Test
    fun acceptsExactlyOneDnsRootDotAndRejectsEmptyTrailingLabels() {
        val catalog = assertIs<EngineResult.Success<BadcatPpRuleCatalog>>(
            BadcatPpRuleCatalog.decode(response(config("reader.example."))),
        ).value

        assertEquals(
            "reader.example.",
            assertIs<EngineResult.Success<BadcatPpConfigItem?>>(
                catalog.selectForUrl("https://reader.example./chapter"),
            ).value?.host,
        )
        for (malformed in listOf(
            "https://reader.example../chapter",
            "https://reader..example/chapter",
        )) {
            assertEquals(
                EngineErrorCode.INVALID_SOURCE,
                assertIs<EngineResult.Failure>(catalog.selectForUrl(malformed)).code,
            )
        }

        val malformedCatalog = assertIs<EngineResult.Success<BadcatPpRuleCatalog>>(
            BadcatPpRuleCatalog.decode(response(config("reader.example.."))),
        ).value
        assertEquals(
            null,
            assertIs<EngineResult.Success<BadcatPpConfigItem?>>(
                malformedCatalog.selectForUrl("https://reader.example/chapter"),
            ).value,
        )
    }

    @Test
    fun hostSelectionRejectsOversizedLookupBeforeUriParsing() {
        val catalog = assertIs<EngineResult.Success<BadcatPpRuleCatalog>>(
            BadcatPpRuleCatalog.decode(response(config("reader.example"))),
        ).value
        val oversized = "https://" + "a".repeat(BadcatPpRuleCatalog.MAX_LOOKUP_URL_CHARS)

        assertEquals(
            EngineErrorCode.INVALID_SOURCE,
            assertIs<EngineResult.Failure>(catalog.selectForUrl(oversized)).code,
        )
    }

    @Test
    fun hostSelectionPropagatesCancellationDuringDefensiveRuleCopy() {
        val unknownRuleFields = ByteArrayOutputStream().apply {
            repeat(32) { write(stringField(99, "unknown-rule-$it")) }
        }.toByteArray()
        val encodedRule = stringField(2, "//div") + unknownRuleFields
        val encodedItem = stringField(1, "reader.example") + bytesField(2, encodedRule)
        val catalog = assertIs<EngineResult.Success<BadcatPpRuleCatalog>>(
            BadcatPpRuleCatalog.decode(response(encodedItem)),
        ).value
        val job = CancellingJob(Job(), cancelOnCheck = 14)

        assertFailsWith<CancellationException> {
            catalog.selectForUrl("https://reader.example/chapter", job)
        }
        assertTrue(job.checks >= 14, "Cancellation should interrupt the defensive rule copy")
    }

    private class CancellingJob(
        private val delegate: Job,
        private val cancelOnCheck: Int,
    ) : Job by delegate {
        var checks: Int = 0
            private set

        override val isActive: Boolean
            get() {
                checks++
                if (checks == cancelOnCheck) delegate.cancel()
                return delegate.isActive
            }

        override fun <E : CoroutineContext.Element> get(key: CoroutineContext.Key<E>): E? {
            if (key == Job) {
                @Suppress("UNCHECKED_CAST")
                return this as E
            }
            return delegate[key]
        }
    }

    @Test
    fun exposesItemCountWithoutCreatingPublicRuleSnapshots() {
        val catalog = assertIs<EngineResult.Success<BadcatPpRuleCatalog>>(
            BadcatPpRuleCatalog.decode(response(config("reader.example"), config("second.example"))),
        ).value

        assertEquals(2, catalog.itemCount)
        assertEquals(2, catalog.items.size)
    }

    @Test
    fun hostSelectionAcceptsBracketedIpv6AndRejectsInvalidAuthorityPorts() {
        val catalog = assertIs<EngineResult.Success<BadcatPpRuleCatalog>>(
            BadcatPpRuleCatalog.decode(response(config("[2001:DB8::1]"))),
        ).value

        for (url in listOf(
            "https://[2001:db8::1]/chapter",
            "HTTPS://[2001:DB8::1]:8443/chapter",
        )) {
            assertEquals(
                "[2001:DB8::1]",
                assertIs<EngineResult.Success<BadcatPpConfigItem?>>(
                    catalog.selectForUrl(url),
                ).value?.host,
            )
        }

        for (invalid in listOf(
            "https://[fe80::1%25eth0]/chapter",
            "https://2001:db8::1/chapter",
            "https://[2001:db8::1]:0/chapter",
            "https://[2001:db8::1]:65536/chapter",
            "https://[2001:db8::1]:/chapter",
            "https://[2001:db8::1]:abc/chapter",
            "https://reader.example:0/chapter",
            "https://reader.example:65536/chapter",
            "https://reader.example:/chapter",
            "https://reader.example:abc/chapter",
            "file://reader.example/chapter",
        )) {
            assertEquals(
                "Expected invalid authority to be rejected: $invalid",
                EngineErrorCode.INVALID_SOURCE,
                assertIs<EngineResult.Failure>(catalog.selectForUrl(invalid)).code,
            )
        }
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
