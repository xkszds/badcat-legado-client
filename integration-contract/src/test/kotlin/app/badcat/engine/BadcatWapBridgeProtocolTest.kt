package app.badcat.engine

import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class BadcatWapBridgeProtocolTest {
    @Test
    fun recognizesOriginalQueueSignal() {
        assertIs<BadcatWapBridgeProtocol.InterceptResult.QueueSignal>(
            BadcatWapBridgeProtocol.inspectUrl("yy://__QUEUE_MESSAGE__/")
        )
    }

    @Test
    fun decodesOriginalOnBookInfoMessageAndPreservesPlusCharacters() {
        val payload = """[{"handlerName":"onBookInfo","data":"{\"bookName\":\"A+B\",\"author\":\"C+D\"}"}]"""
        val encoded = URLEncoder.encode(payload, StandardCharsets.UTF_8).replace("+", "%20")
        val result = assertIs<BadcatWapBridgeProtocol.InterceptResult.QueueMessages>(
            BadcatWapBridgeProtocol.inspectUrl("yy://return/_fetchQueue/$encoded")
        )
        assertEquals(listOf(BadcatWapBridgeProtocol.BookInfo("A+B", "C+D")), result.bookInfos)
    }

    @Test
    fun ignoresOtherHandlersWithoutDispatchingThem() {
        val payload = """[{"handlerName":"otherHandler","data":"untrusted"}]"""
        val encoded = URLEncoder.encode(payload, StandardCharsets.UTF_8)
        val result = assertIs<BadcatWapBridgeProtocol.InterceptResult.QueueMessages>(
            BadcatWapBridgeProtocol.inspectUrl("yy://return/_fetchQueue/$encoded")
        )
        assertEquals(emptyList(), result.bookInfos)
    }


    @Test
    fun answersOnlyTheBoundedAnonymousGetUserInfoRequest() {
        val payload = """[{"handlerName":"getUserInfo","data":{},"callbackId":"cb_1_1735440000000"}]"""
        val encoded = URLEncoder.encode(payload, StandardCharsets.UTF_8)
        val result = assertIs<BadcatWapBridgeProtocol.InterceptResult.QueueMessages>(
            BadcatWapBridgeProtocol.inspectUrl("yy://return/_fetchQueue/$encoded")
        )
        assertEquals(emptyList(), result.bookInfos)
        assertEquals(listOf("cb_1_1735440000000"), result.anonymousProfileCallbackIds)
    }

    @Test
    fun rejectsMalformedGetUserInfoCallbackAndUnexpectedPayload() {
        val badCallback = """[{"handlerName":"getUserInfo","data":{},"callbackId":"javascript:alert(1)"}]"""
        val badPayload = """[{"handlerName":"getUserInfo","data":{"token":"secret"},"callbackId":"cb_1_1735440000000"}]"""
        for (payload in listOf(badCallback, badPayload)) {
            val encoded = URLEncoder.encode(payload, StandardCharsets.UTF_8)
            assertIs<BadcatWapBridgeProtocol.InterceptResult.Rejected>(
                BadcatWapBridgeProtocol.inspectUrl("yy://return/_fetchQueue/$encoded")
            )
        }
    }

    @Test
    fun rejectsMalformedOrOversizedQueues() {
        assertIs<BadcatWapBridgeProtocol.InterceptResult.Rejected>(
            BadcatWapBridgeProtocol.inspectUrl("yy://return/_fetchQueue/%7Bbad")
        )
        val oversized = "x".repeat(BadcatWapBridgeProtocol.MAX_ENCODED_QUEUE_CHARS + 1)
        assertIs<BadcatWapBridgeProtocol.InterceptResult.Rejected>(
            BadcatWapBridgeProtocol.inspectUrl("yy://return/_fetchQueue/$oversized")
        )
    }

    @Test
    fun rejectsInvalidBookNameAndDropsOversizedOptionalAuthor() {
        val emptyName = """[{"handlerName":"onBookInfo","data":"{\"bookName\":\"  \"}"}]"""
        val emptyNameEncoded = URLEncoder.encode(emptyName, StandardCharsets.UTF_8).replace("+", "%20")
        assertIs<BadcatWapBridgeProtocol.InterceptResult.Rejected>(
            BadcatWapBridgeProtocol.inspectUrl("yy://return/_fetchQueue/$emptyNameEncoded")
        )

        val tooLongAuthor = """[{"handlerName":"onBookInfo","data":"{\"bookName\":\"ok\",\"author\":\"AUTHOR\"}"}]"""
            .replace("AUTHOR", "a".repeat(513))
        val tooLongEncoded = URLEncoder.encode(tooLongAuthor, StandardCharsets.UTF_8)
        val oversizedAuthorResult = assertIs<BadcatWapBridgeProtocol.InterceptResult.QueueMessages>(
            BadcatWapBridgeProtocol.inspectUrl("yy://return/_fetchQueue/$tooLongEncoded")
        )
        assertEquals(listOf(BadcatWapBridgeProtocol.BookInfo("ok", "")), oversizedAuthorResult.bookInfos)
    }

    @Test
    fun leavesOrdinaryUrlsUntouchedAndConsumesUnknownYySchemes() {
        assertNull(BadcatWapBridgeProtocol.inspectUrl("https://example.com/book"))
        assertIs<BadcatWapBridgeProtocol.InterceptResult.Rejected>(
            BadcatWapBridgeProtocol.inspectUrl("yy://external/open")
        )
    }
}
