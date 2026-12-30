package app.badcat.client.runtime

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.badcat.client.BadcatRuntimeBootstrap
import io.legado.app.help.http.CookieStore
import kotlinx.coroutines.runBlocking
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runners.model.Statement

/**
 * Keeps instrumentation tests that construct a temporary CookieStore jar from
 * replacing the process-wide backend used by the real application host.
 *
 * The application starts its runtime asynchronously, so wait for the real
 * bootstrap before taking the snapshot. Always restore the initialized owner,
 * including when the test body fails.
 */
internal class CookieStoreBackendIsolationRule : TestRule {
    override fun apply(base: Statement, description: Description): Statement =
        object : Statement() {
            override fun evaluate() {
                val context = ApplicationProvider.getApplicationContext<Context>()
                runBlocking { BadcatRuntimeBootstrap.ensure(context) }
                val previousBackend = checkNotNull(CookieStore.currentBackend()) {
                    "The application host must install CookieStore before test isolation"
                }
                try {
                    base.evaluate()
                } finally {
                    CookieStore.install(previousBackend)
                }
            }
        }
}
