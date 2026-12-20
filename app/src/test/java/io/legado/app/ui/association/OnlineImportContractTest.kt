package io.legado.app.ui.association

import io.legado.app.constant.AppConst
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OnlineImportContractTest {
    @Test fun requestWithoutUaMarkerIsRemovedAndSendsNullUserAgent() {
        val request = buildOnlineImportRequest("https://example.test/import#requestWithoutUA")
        assertEquals("https://example.test/import", request.url)
        assertEquals("null", request.headers[AppConst.UA_NAME])
        assertTrue(request.useCookieJar)
    }
    @Test fun ordinaryRequestPreservesUrlAndUsesSharedCookiePolicy() {
        val request = buildOnlineImportRequest("https://example.test/import")
        assertEquals("https://example.test/import", request.url)
        assertTrue(request.headers.isEmpty())
        assertTrue(request.useCookieJar)
    }
}
