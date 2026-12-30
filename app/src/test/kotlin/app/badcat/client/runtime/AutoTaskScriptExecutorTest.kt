package app.badcat.client.runtime

import io.legado.app.data.entities.AutoTaskRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoTaskScriptExecutorTest {

    @Test
    fun buildsPinnedBaseSourceWithTheTaskIdentityAndAllScriptSettings() {
        val task = AutoTaskRule(
            id = "daily-check",
            name = "Daily check",
            loginUrl = "https://example.test/login",
            loginUi = """{"fields":[]}""",
            loginCheckJs = "return true",
            header = """{"User-Agent":"fixture"}""",
            jsLib = "function helper() {}",
            concurrentRate = "2",
            enabledCookieJar = false,
            script = "return 'ok'",
        )

        val source = AutoTaskScriptExecutor.buildSource(task)

        assertEquals("auto_task:daily-check", source.bookSourceUrl)
        assertEquals("Daily check", source.bookSourceName)
        assertEquals(task.loginUrl, source.loginUrl)
        assertEquals(task.loginUi, source.loginUi)
        assertEquals(task.loginCheckJs, source.loginCheckJs)
        assertEquals(task.header, source.header)
        assertEquals(task.jsLib, source.jsLib)
        assertEquals(task.concurrentRate, source.concurrentRate)
        assertEquals(task.enabledCookieJar, source.enabledCookieJar)
    }

    @Test
    fun normalizesPinnedTaskScriptWrappersWithoutChangingPlainScripts() {
        assertEquals("return 1", AutoTaskScriptExecutor.normalizeScript("  @js: return 1  "))
        assertEquals("return 2", AutoTaskScriptExecutor.normalizeScript(" <js> return 2 </js> "))
        assertEquals("return 3", AutoTaskScriptExecutor.normalizeScript("return 3"))
        assertTrue(AutoTaskScriptExecutor.normalizeScript(" <js> </js> ").isEmpty())
    }
}