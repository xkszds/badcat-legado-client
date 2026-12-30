package io.legado.app.ui.login

import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import io.legado.app.R
import io.legado.app.data.entities.BaseSource
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import io.legado.app.data.entities.HttpTTS
import io.legado.app.model.ReadAloud
import io.legado.app.ui.rss.read.RssJsExtensions
import io.legado.app.ui.widget.dialog.BottomWebViewDialog
import io.legado.app.utils.FileUtils
import android.content.ClipData
import android.content.ClipboardManager
import io.legado.app.utils.showDialogFragment
import io.legado.app.utils.toastOnUi
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.launch
import java.io.File
import java.lang.ref.WeakReference

/**
 * Pinned Legado image-click/login Java host. The reader may supply its current
 * persisted Book/BookChapter pair instead of borrowing the global ReadBook cursor.
 */
@Suppress("unused")
class SourceLoginJsExtensions(
    activity: FragmentActivity?,
    source: BaseSource?,
    bookType: Int = 0,
    callback: Callback? = null,
    readerContextProvider: (() -> Pair<Book?, BookChapter?>)? = null,
) : RssJsExtensions(activity, source, bookType, readerContextProvider) {
    internal var customButtonKey: String? = null
    private val callbackRef: WeakReference<Callback> = WeakReference(callback)

    interface Callback {
        fun upUiData(data: Map<String, Any?>?)
        fun reUiView(deltaUp: Boolean = false)
    }

    fun upLoginData(data: Map<String, Any?>?) {
        callbackRef.get()?.upUiData(data)
    }

    @JvmOverloads
    fun reLoginView(deltaUp: Boolean = false) {
        callbackRef.get()?.reUiView(deltaUp)
    }

    fun refreshExplore() {
        callbackRef.get()?.reUiView()
    }

    fun copyText(text: String) {
        val activity = activityRef.get() ?: return
        val clipboard = activity.getSystemService(ClipboardManager::class.java) ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText("text", text))
    }

    fun clearTtsCache() {
        if (getSource() !is HttpTTS) return
        val activity = activityRef.get() ?: return
        activity.lifecycleScope.launch(IO) {
            // The Badcat playback service owns HTTP TTS resources; stop it before
            // deleting the same app-cache directory used by HttpTtsSpeechEngine.
            ReadAloud.stop(activity)
            val ttsFolderPath = "${activity.cacheDir.absolutePath}${File.separator}httpTTS${File.separator}"
            FileUtils.listDirsAndFiles(ttsFolderPath)?.forEach {
                FileUtils.delete(it.absolutePath)
            }
            activity.toastOnUi(R.string.clear_cache_success)
        }
    }

    override fun showBrowser(
        url: String,
        html: String?,
        preloadJs: String?,
        config: String?,
    ) {
        val activity = activityRef.get() ?: return
        val source = getSource() ?: return
        activity.showDialogFragment(
            BottomWebViewDialog(
                source.getKey(),
                bookType,
                url,
                html,
                preloadJs,
                config,
            ).apply { customButtonKey = this@SourceLoginJsExtensions.customButtonKey }
        )
    }
}
