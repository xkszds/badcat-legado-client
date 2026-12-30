package app.badcat.client.runtime

import io.legado.app.constant.AppLog
import io.legado.app.constant.EventBus
import org.junit.Assert.assertEquals
import org.junit.Test

class LegadoAppServicesTest {
    @Test fun eventBusDispatchesNamedEventsAndAllowsUnsubscription() {
        var received: Any? = null
        val subscription = EventBus.register(EventBus.REFRESH_BOOK_INFO) { received = it }
        try {
            EventBus.post(EventBus.REFRESH_BOOK_INFO, true)
            assertEquals(true, received)
        } finally { subscription.close() }
        EventBus.post(EventBus.REFRESH_BOOK_INFO, false)
        assertEquals(true, received)
    }

    @Test fun appLogRetainsNewestHundredEntriesAndExportsThem() {
        AppLog.clear()
        repeat(105) { AppLog.put("entry-$it") }
        val logs = AppLog.logs
        assertEquals(100, logs.size)
        assertEquals("entry-104", logs.first().second)
        assertEquals("entry-5", logs.last().second)
        assertEquals(true, AppLog.exportText(logs).contains("entry-104"))
        AppLog.clear()
    }
}
