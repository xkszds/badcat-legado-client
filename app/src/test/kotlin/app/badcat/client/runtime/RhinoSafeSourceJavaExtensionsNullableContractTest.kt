package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
    @Test
    fun nonNullableHelperArgumentsMatchPinnedKotlinContracts() {
        val ajax = RhinoSafeSourceJavaExtensions::class.java.getMethod("ajax", Any::class.java)
        val ajaxFailure = runCatching { ajax.invoke(extensions, null) }.exceptionOrNull()
        assertTrue(ajaxFailure is java.lang.reflect.InvocationTargetException)
        assertTrue((ajaxFailure as java.lang.reflect.InvocationTargetException).targetException is NullPointerException)

        val htmlFormat = RhinoSafeSourceJavaExtensions::class.java.getMethod("htmlFormat", String::class.java)
        val htmlFailure = runCatching { htmlFormat.invoke(extensions, null) }.exceptionOrNull()
        assertTrue(htmlFailure is java.lang.reflect.InvocationTargetException)
        assertTrue((htmlFailure as java.lang.reflect.InvocationTargetException).targetException is NullPointerException)
    }

}
