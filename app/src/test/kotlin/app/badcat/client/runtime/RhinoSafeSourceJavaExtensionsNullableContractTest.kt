package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Test

class RhinoSafeSourceJavaExtensionsNullableContractTest {
    private val extensions = RhinoSafeSourceJavaExtensions(
        sourceId = "nullable-contract",
        store = InMemorySourceScriptKeyValueStore,
    )

    @Test
    fun base64DecodeAcceptsNullableInputLikePinnedUpstream() {
        assertEquals("", extensions.base64Decode(null))
        assertEquals("hello", extensions.base64Decode("aGVsbG8="))
    }

    @Test
    fun hexHelpersKeepPinnedNullableReturnContract() {
        assertEquals("", extensions.hexDecodeToString(""))
        assertEquals("hello", extensions.hexDecodeToString("68656c6c6f"))
        assertEquals("68656c6c6f", extensions.hexEncodeToString("hello"))
    }

    @Test
    fun utcFormatterKeepsPinnedNullableReturnContract() {
        assertEquals("1970", extensions.timeFormatUTC(0L, "yyyy", 0))
    }
}
