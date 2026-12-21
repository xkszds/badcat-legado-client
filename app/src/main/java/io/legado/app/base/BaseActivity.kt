package io.legado.app.base

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.os.Looper
import android.util.AttributeSet
import android.view.Menu
import android.view.MenuItem
import android.view.MotionEvent
import android.view.View
import android.view.Window
import android.widget.FrameLayout
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.lifecycle.lifecycleScope
import androidx.viewbinding.ViewBinding
import io.legado.app.R
import io.legado.app.constant.AppConst
import io.legado.app.constant.AppLog
import io.legado.app.constant.Theme
import io.legado.app.help.config.AppConfig
import io.legado.app.data.entities.BaseSource
import io.legado.app.exception.NoStackTraceException
import io.legado.app.help.source.getSourceType
import io.legado.app.help.source.SourceVerificationUiHost
import io.legado.app.help.source.SourceVerificationUiHostRegistry
import io.legado.app.ui.association.VerificationCodeActivity
import io.legado.app.ui.browser.WebViewActivity
import io.legado.app.ui.widget.dialog.BottomWebViewDialog
import io.legado.app.help.config.ThemeConfig
import io.legado.app.lib.theme.ThemeStore
import io.legado.app.lib.theme.backgroundColor
import io.legado.app.lib.theme.primaryColor
import io.legado.app.ui.widget.TitleBar
import io.legado.app.utils.ColorUtils
import io.legado.app.utils.applyBackgroundTint
import io.legado.app.utils.applyOpenTint
import io.legado.app.utils.applyTint
import io.legado.app.utils.disableAutoFill
import io.legado.app.utils.fullScreen
import io.legado.app.utils.hideSoftInput
import io.legado.app.utils.installMd3OverflowMenu
import io.legado.app.utils.setLightStatusBar
import io.legado.app.utils.setNavigationBarColorAuto
import io.legado.app.utils.setStatusBarColorAuto
import io.legado.app.utils.toastOnUi
import io.legado.app.utils.windowSize
import kotlinx.coroutines.Dispatchers
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

abstract class BaseActivity<VB : ViewBinding>(
    val fullScreen: Boolean = true,
    private val theme: Theme = Theme.Auto,
    private val toolBarTheme: Theme = Theme.Auto,
    private val transparent: Boolean = false,
    private val imageBg: Boolean = true,
    private val showOpenMenuIcon: Boolean = true
) : AppCompatActivity() {

    protected abstract val binding: VB

    protected val titleBar: TitleBar?
        get() = findViewById(R.id.title_bar) ?: findViewById(R.id.titleBar)

    val isInMultiWindow: Boolean
        @SuppressLint("ObsoleteSdkInt")
        get() {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                isInMultiWindowMode
            } else {
                false
            }
        }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppContextWrapper.wrap(newBase))
    }

    override fun onCreateView(
        parent: View?,
        name: String,
        context: Context,
        attrs: AttributeSet
    ): View? {
        if (AppConst.menuViewNames.contains(name) && parent?.parent is FrameLayout) {
            (parent.parent as View).setBackgroundColor(backgroundColor)
        }
        return super.onCreateView(parent, name, context, attrs)?.also { view ->
            if (view is Toolbar) view.installMd3OverflowMenu()
        }
    }

    @SuppressLint("ObsoleteSdkInt")
    override fun onCreate(savedInstanceState: Bundle?) {
        window.decorView.disableAutoFill()
        initTheme()
        super.onCreate(savedInstanceState)
        if (!shouldCreateContentView()) return
        setupSystemBar()
        setupPredictiveBack()
        setContentView(binding.root)
        upBackgroundImage()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            findViewById<TitleBar>(R.id.title_bar)
                ?.onMultiWindowModeChanged(isInMultiWindowMode, fullScreen)
        }
        observeLiveBus()
        onActivityCreated(savedInstanceState)
    }

    /**
     * 注册返回回调接管返回操作,系统不再播放预测性返回动画
     */
    private fun setupPredictiveBack() {
        if (!AppConfig.disablePredictiveBack
            || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
        ) {
            return
        }
        onBackInvokedDispatcher.registerOnBackInvokedCallback(
            OnBackInvokedDispatcher.PRIORITY_DEFAULT,
            OnBackInvokedCallback { onBackPressedDispatcher.onBackPressed() }
        )
    }

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onMultiWindowModeChanged(isInMultiWindowMode: Boolean, newConfig: Configuration) {
        super.onMultiWindowModeChanged(isInMultiWindowMode, newConfig)
        findViewById<TitleBar>(R.id.title_bar)
            ?.onMultiWindowModeChanged(isInMultiWindowMode, fullScreen)
        setupSystemBar()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        findViewById<TitleBar>(R.id.title_bar)
            ?.onMultiWindowModeChanged(isInMultiWindow, fullScreen)
        setupSystemBar()
    }

    private val sourceVerificationUiHost by lazy(LazyThreadSafetyMode.NONE) {
        ActivitySourceVerificationUiHost(this)
    }

    override fun onResume() {
        super.onResume()
        SourceVerificationUiHostRegistry.install(sourceVerificationUiHost)
    }

    override fun onPause() {
        SourceVerificationUiHostRegistry.clear(sourceVerificationUiHost)
        super.onPause()
    }

    abstract fun onActivityCreated(savedInstanceState: Bundle?)

    protected open fun shouldCreateContentView(): Boolean = true

    protected open fun shouldShowWindowBackground(): Boolean = true

    final override fun onCreateOptionsMenu(menu: Menu): Boolean {
        val bool = onCompatCreateOptionsMenu(menu)
        val titleBar: TitleBar? = findViewById<TitleBar>(R.id.title_bar)
            ?: findViewById(R.id.titleBar)
        menu.applyTint(
            this,
            toolBarTheme,
            transparentBar = titleBar?.usesTransparentForeground == true
        )
        titleBar?.applyForegroundColor()
        titleBar?.toolbar?.installActivityOverflowMenu()
        return bool
    }

    override fun onMenuOpened(featureId: Int, menu: Menu): Boolean {
        menu.applyOpenTint(this, showOpenMenuIcon)
        return super.onMenuOpened(featureId, menu)
    }

    open fun onCompatCreateOptionsMenu(menu: Menu) = super.onCreateOptionsMenu(menu)

    private fun Toolbar.installActivityOverflowMenu() {
        installMd3OverflowMenu(
            showIcons = showOpenMenuIcon,
            onPrepareMenu = { toolbarMenu -> onPrepareOptionsMenu(toolbarMenu) },
            onOpenCustomMenu = { toolbarMenu ->
                onMenuOpened(Window.FEATURE_OPTIONS_PANEL, toolbarMenu)
            },
            onShowCustomMenu = { anchor, toolbarMenu ->
                onShowActivityOverflowMenu(anchor, toolbarMenu)
            }
        )
    }

    /**
     * Gives an activity a chance to render its own overflow menu.
     *
     * Returning true means the shared popup has already been shown.
     */
    open fun onShowActivityOverflowMenu(anchor: View, menu: Menu): Boolean = false

    final override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            supportFinishAfterTransition()
            return true
        }
        return onCompatOptionsItemSelected(item)
    }

    open fun onCompatOptionsItemSelected(item: MenuItem) = super.onOptionsItemSelected(item)

    open fun initTheme() {
        when (theme) {
            Theme.Transparent -> setTheme(R.style.AppTheme_Transparent)
            Theme.Dark -> {
                setTheme(R.style.AppTheme_Dark)
                applyWindowBackground()
            }

            Theme.Light -> {
                setTheme(R.style.AppTheme_Light)
                applyWindowBackground()
            }

            else -> {
                if (ColorUtils.isColorLight(primaryColor)) {
                    setTheme(R.style.AppTheme_Light)
                } else {
                    setTheme(R.style.AppTheme_Dark)
                }
                applyWindowBackground()
            }
        }
    }

    private fun applyWindowBackground() {
        if (shouldShowWindowBackground()) {
            window.decorView.applyBackgroundTint(backgroundColor)
        } else {
            window.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        }
    }

    open fun upBackgroundImage() {
        if (!imageBg) return
        val metrics = windowManager.windowSize
        lifecycleScope.launch(Dispatchers.IO) {
            val drawable = try {
                ThemeConfig.getBgImage(this@BaseActivity, metrics)
            } catch (_: OutOfMemoryError) {
                toastOnUi("背景图片太大,内存溢出")
                null
            } catch (e: Exception) {
                AppLog.put("加载背景出错\n${e.localizedMessage}", e)
                null
            } ?: return@launch
            withContext(Dispatchers.Main) {
                if (!isFinishing && !isDestroyed) {
                    window.decorView.background = drawable
                }
            }
        }
    }

    open fun setupSystemBar() {
        if (fullScreen && !isInMultiWindow) {
            fullScreen()
        }
        val isTransparentStatusBar = AppConfig.isTransparentStatusBar
        val statusBarColor = ThemeStore.statusBarColor(this, isTransparentStatusBar)
        setStatusBarColorAuto(statusBarColor, isTransparentStatusBar, fullScreen)
        if (toolBarTheme == Theme.Dark) {
            setLightStatusBar(false)
        } else if (toolBarTheme == Theme.Light) {
            setLightStatusBar(true)
        }
        upNavigationBarColor()
    }

    open fun upNavigationBarColor() {
        if (AppConfig.immNavigationBar) {
            setNavigationBarColorAuto(ThemeStore.navigationBarColor(this))
        } else {
            val nbColor = ColorUtils.darkenColor(ThemeStore.navigationBarColor(this))
            setNavigationBarColorAuto(nbColor)
        }
    }

    open fun observeLiveBus() {
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        return try {
            super.dispatchTouchEvent(ev)
        } catch (e: IllegalArgumentException) {
            e.printStackTrace()
            false
        }
    }

    override fun finish() {
        currentFocus?.hideSoftInput()
        super.finish()
    }
}


/**
 * Activity-owned verification UI adapter. Captcha entry uses VerificationCodeActivity;
 * browser verification uses WebViewActivity, and the in-app browser uses BottomWebViewDialog.
 * The host is available only while its owning Activity is resumed.
 */
internal class ActivitySourceVerificationUiHost(
    private val activity: AppCompatActivity,
) : SourceVerificationUiHost {

    override fun openVerificationCode(
        source: BaseSource,
        imageUrl: String,
        verificationResultKey: String,
    ) {
        runOnUiThreadAndWait {
            if (activity.isFinishing || activity.isDestroyed) {
                throw NoStackTraceException("Source verification Activity is no longer active")
            }
            activity.startActivity(
                Intent(activity, VerificationCodeActivity::class.java).apply {
                    putExtra("imageUrl", imageUrl)
                    putExtra("sourceOrigin", source.getKey())
                    putExtra("sourceName", source.getTag())
                    putExtra("sourceType", source.getSourceType())
                    putExtra("verificationResultKey", verificationResultKey)
                }
            )
        }
    }

    override fun openBrowser(
        source: BaseSource,
        url: String,
        title: String,
        saveResult: Boolean,
        refetchAfterSuccess: Boolean,
        html: String?,
        verificationResultKey: String?,
    ) {
        runOnUiThreadAndWait {
            if (activity.isFinishing || activity.isDestroyed) {
                throw NoStackTraceException("Source verification Activity is no longer active")
            }
            activity.startActivity(
                Intent(activity, WebViewActivity::class.java).apply {
                    putExtra("url", url)
                    putExtra("title", title)
                    putExtra("sourceOrigin", source.getKey())
                    putExtra("sourceName", source.getTag())
                    putExtra("sourceType", source.getSourceType())
                    putExtra("sourceVerificationEnable", saveResult)
                    putExtra("refetchAfterSuccess", refetchAfterSuccess)
                    putExtra("html", html)
                    putExtra("verificationResultKey", verificationResultKey)
                }
            )
        }
    }

    override fun showBrowser(
        source: BaseSource,
        url: String,
        html: String?,
        preloadJs: String?,
        config: String?,
    ) {
        runOnUiThreadAndWait {
            if (activity.isFinishing || activity.isDestroyed) {
                throw NoStackTraceException("Source browser Activity is no longer active")
            }
            BottomWebViewDialog(
                source.getKey(),
                0,
                url,
                html,
                preloadJs,
                config,
            ).show(activity.supportFragmentManager, null)
        }
    }

    private fun runOnUiThreadAndWait(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
            return
        }
        val completed = CountDownLatch(1)
        val failure = AtomicReference<Throwable?>()
        activity.runOnUiThread {
            try {
                block()
            } catch (error: Throwable) {
                failure.set(error)
            } finally {
                completed.countDown()
            }
        }
        if (!completed.await(10, TimeUnit.SECONDS)) {
            throw NoStackTraceException("Timed out dispatching source verification UI")
        }
        failure.get()?.let { throw it }
    }
}
