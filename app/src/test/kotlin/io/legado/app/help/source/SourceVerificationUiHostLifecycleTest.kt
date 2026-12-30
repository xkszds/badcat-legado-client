package io.legado.app.help.source

import io.legado.app.data.entities.BaseSource
import io.legado.app.exception.NoStackTraceException
import org.junit.Assert.assertSame
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SourceVerificationUiHostLifecycleTest {

    private class TestHost : SourceVerificationUiHost {
        override fun openVerificationCode(
            source: BaseSource,
            imageUrl: String,
            verificationResultKey: String,
        ) = Unit

        override fun openBrowser(
            source: BaseSource,
            url: String,
            title: String,
            saveResult: Boolean,
            refetchAfterSuccess: Boolean,
            html: String?,
            verificationResultKey: String?,
        ) = Unit
    }

    @Test
    fun registryRestoresPreviousResumedHostWhenTopHostPauses() {
        val underlying = TestHost()
        val overlay = TestHost()
        try {
            SourceVerificationUiHostRegistry.install(underlying)
            assertSame(underlying, SourceVerificationUiHostRegistry.requireHost())

            SourceVerificationUiHostRegistry.install(overlay)
            assertSame(overlay, SourceVerificationUiHostRegistry.requireHost())

            SourceVerificationUiHostRegistry.clear(overlay)
            assertSame(underlying, SourceVerificationUiHostRegistry.requireHost())

            SourceVerificationUiHostRegistry.clear(underlying)
            assertThrows(NoStackTraceException::class.java) {
                SourceVerificationUiHostRegistry.requireHost()
            }
        } finally {
            SourceVerificationUiHostRegistry.clear(overlay)
            SourceVerificationUiHostRegistry.clear(underlying)
        }
    }

    @Test
    fun reinstallingAResumedHostMovesItToTheTopWithoutDuplicatingIt() {
        val underlying = TestHost()
        val overlay = TestHost()
        try {
            SourceVerificationUiHostRegistry.install(underlying)
            SourceVerificationUiHostRegistry.install(overlay)
            SourceVerificationUiHostRegistry.install(underlying)
            assertSame(underlying, SourceVerificationUiHostRegistry.requireHost())

            SourceVerificationUiHostRegistry.clear(underlying)
            assertSame(overlay, SourceVerificationUiHostRegistry.requireHost())
        } finally {
            SourceVerificationUiHostRegistry.clear(overlay)
            SourceVerificationUiHostRegistry.clear(underlying)
        }
    }

    @Test
    fun baseActivityOwnsTheVerificationHostOnlyWhileResumed() {
        val source = File("src/main/java/io/legado/app/base/BaseActivity.kt").readText()
        assertTrue(source.contains("override fun onResume()"))
        assertTrue(source.contains("SourceVerificationUiHostRegistry.install(sourceVerificationUiHost)"))
        assertTrue(source.contains("override fun onPause()"))
        assertTrue(source.contains("SourceVerificationUiHostRegistry.clear(sourceVerificationUiHost)"))
    }

    @Test
    fun applicationLifecycleDoesNotReplaceBaseActivityPinnedHost() {
        val lifecycle = File("src/main/java/io/legado/app/help/source/SourceVerificationUiHostLifecycle.kt").readText()
        val manifest = File("src/main/AndroidManifest.xml").readText()

        assertTrue(lifecycle.contains("if (activity is BaseActivity<*>) return"))
        assertTrue(lifecycle.contains("activity as? AppCompatActivity ?: return"))
        assertTrue(lifecycle.contains("ActivitySourceVerificationUiHost(appCompatActivity)"))
        assertTrue(lifecycle.contains("SourceVerificationUiHostRegistry.install(host)"))
        assertFalse(lifecycle.contains("SourceVerificationActivity"))
        assertFalse(manifest.contains("SourceVerificationActivity"))
        assertFalse(File("src/main/java/io/legado/app/help/source/SourceVerificationActivity.kt").exists())
    }

    @Test
    fun captchaIntentCarriesTheAttemptIdentityAndSourceContext() {
        val source = File("src/main/java/io/legado/app/base/BaseActivity.kt").readText()
        listOf(
            "Intent(activity, VerificationCodeActivity::class.java)",
            "putExtra(\"imageUrl\", imageUrl)",
            "putExtra(\"sourceOrigin\", source.getKey())",
            "putExtra(\"sourceName\", source.getTag())",
            "putExtra(\"sourceType\", source.getSourceType())",
            "putExtra(\"verificationResultKey\", verificationResultKey)",
        ).forEach { assertTrue("Missing captcha host contract: $it", source.contains(it)) }
        assertTrue(source.contains("BottomWebViewDialog("))
        assertTrue(source.contains(".show(activity.supportFragmentManager, null)"))
        assertTrue(source.contains("Intent(activity, WebViewActivity::class.java)"))
        listOf(
            "putExtra(\"url\", url)",
            "putExtra(\"title\", title)",
            "putExtra(\"sourceOrigin\", source.getKey())",
            "putExtra(\"sourceName\", source.getTag())",
            "putExtra(\"sourceType\", source.getSourceType())",
            "putExtra(\"sourceVerificationEnable\", saveResult)",
            "putExtra(\"refetchAfterSuccess\", refetchAfterSuccess)",
            "putExtra(\"html\", html)",
            "putExtra(\"verificationResultKey\", verificationResultKey)",
        ).forEach { assertTrue("Missing browser host contract: $it", source.contains(it)) }
    }
    @Test
    fun browserActivityOwnsAndReturnsTheVerificationAttempt() {
        val activity = File("src/main/java/io/legado/app/ui/browser/WebViewActivity.kt").readText()
        val model = File("src/main/java/io/legado/app/ui/browser/WebViewModel.kt").readText()
        val manifest = File("src/main/AndroidManifest.xml").readText()

        assertTrue(activity.contains("SourceVerificationHelp.attachVerificationUi"))
        assertTrue(activity.contains("SourceVerificationHelp.checkResult"))
        assertTrue(model.contains("SourceVerificationHelp.setResult(verificationResultKey, html ?: \"\", baseUrl)"))
        assertTrue(
            Regex(
                """SourceVerificationHelp\.setResult\(\s*verificationResultKey,\s*html \?: "",\s*webView\.url \?: "",\s*\)""",
            ).containsMatchIn(model),
        )
        assertTrue(manifest.contains("io.legado.app.ui.browser.WebViewActivity"))
    }

}
