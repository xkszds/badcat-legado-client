package io.legado.app.ui.rss.read

import android.content.Intent
import android.webkit.JavascriptInterface
import androidx.fragment.app.FragmentActivity
import io.legado.app.data.entities.BaseSource
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import io.legado.app.data.entities.BookSource
import io.legado.app.constant.SourceType
import io.legado.app.help.source.SourceHelp
import app.badcat.client.SourceLoginUiV2Activity
import app.badcat.client.SourceSearchActivity
import io.legado.app.help.JsExtensions
import io.legado.app.model.analyzeRule.AnalyzeRule
import io.legado.app.model.analyzeRule.AnalyzeRule.Companion.setChapter
import io.legado.app.ui.association.AddToBookshelfDialog
import io.legado.app.ui.widget.dialog.PhotoDialog
import io.legado.app.utils.isJsonObject
import io.legado.app.utils.openUrl
import io.legado.app.utils.showDialogFragment
import io.legado.app.utils.toastOnUi
import java.lang.ref.WeakReference
import java.net.URL


@Suppress("unused")
open class RssJsExtensions(
    activity: FragmentActivity?,
    source: BaseSource?,
    val bookType: Int = 0,
    private val readerContextProvider: (() -> Pair<Book?, BookChapter?>)? = null,
) : JsExtensions {

    val activityRef: WeakReference<FragmentActivity> = WeakReference(activity)
    val sourceRef: WeakReference<BaseSource?> = WeakReference(source)

    override fun getSource(): BaseSource? {
        return sourceRef.get()
    }

    override fun getTag(): String? {
        return getSource()?.getTag()
    }

    @JavascriptInterface
    fun put(key: String, value: String): String {
        getSource()?.put(key, value)
        return value
    }

    @JavascriptInterface
    fun get(key: String): String {
        return getSource()?.get(key) ?: ""
    }

    @JavascriptInterface
    @JvmOverloads
    fun searchBook(key: String, searchScope: String? = null) {
        activityRef.get()?.let {
            it.startActivity(Intent(it, SourceSearchActivity::class.java).apply {
                putExtra(SourceSearchActivity.EXTRA_INITIAL_QUERY, key)
                putExtra(SourceSearchActivity.EXTRA_FOCUS_SEARCH, true)
                putExtra(SourceSearchActivity.EXTRA_CONTENT_TYPE, searchScope ?: "小说")
            })
        }
    }

    fun searchBook(key: String, source: BookSource) {
        activityRef.get()?.let { host ->
            host.startActivity(Intent(host, SourceSearchActivity::class.java).apply {
                putExtra(SourceSearchActivity.EXTRA_INITIAL_QUERY, key)
                putExtra(SourceSearchActivity.EXTRA_FOCUS_SEARCH, true)
                putExtra(SourceSearchActivity.EXTRA_SOURCE_ID, source.bookSourceUrl)
            })
        }
    }

    @JavascriptInterface
    fun addBook(bookUrl: String) {
        activityRef.get()?.showDialogFragment(AddToBookshelfDialog(bookUrl))
    }

    @JavascriptInterface
    fun showPhoto(src: String) {
        activityRef.get()?.showDialogFragment(PhotoDialog(src, getSource()?.getKey()))
    }


    @JavascriptInterface
    @JvmOverloads
    fun open(name: String, url: String? = null, title: String? = null, origin: String? = null) {
        val host = activityRef.get() ?: return
        when (name) {
            "login" -> {
                val target = (origin?.let { SourceHelp.getSource(it, SourceType.book) } ?: getSource()) as? BookSource
                if (target == null) {
                    host.toastOnUi("当前源类型暂不支持登录界面")
                    return
                }
                host.startActivity(Intent(host, SourceLoginUiV2Activity::class.java).apply {
                    putExtra(SourceLoginUiV2Activity.EXTRA_SOURCE_ID, target.bookSourceUrl)
                })
            }
            "search" -> title?.let { searchBook(it) }
            "explore" -> {
                if (url.isNullOrBlank()) return
                host.startActivity(Intent(host, io.legado.app.ui.browser.WebViewActivity::class.java).apply {
                    putExtra("url", url)
                    putExtra("title", title.orEmpty())
                    putExtra("sourceOrigin", origin ?: getSource()?.getKey().orEmpty())
                    putExtra("sourceType", SourceType.book)
                })
            }
            "sort", "rss" -> host.toastOnUi("当前版本尚未接入 RSS 阅读页面")
        }
    }

    private val bookAndChapter: Pair<Book?, BookChapter?> by lazy {
        readerContextProvider?.invoke() ?: (null to null)
    }
    private val book: Book? get() = bookAndChapter.first
    private val chapter: BookChapter? get() = bookAndChapter.second

    /** AnalyzeRule实现 **/
    val analyzeRule by lazy {
        AnalyzeRule(book, source = getSource()).setChapter(chapter)
    }

    @JavascriptInterface
    @JvmOverloads
    fun setContent(content: Any?, baseUrl: String? = null): AnalyzeRule {
        return analyzeRule.setContent(content, baseUrl)
    }

    @JavascriptInterface
    fun setBaseUrl(baseUrl: String?): AnalyzeRule {
        return analyzeRule.setBaseUrl(baseUrl)
    }

    @JavascriptInterface
    fun setRedirectUrl(url: String): URL? {
        return analyzeRule.setRedirectUrl(url)
    }

    @JvmOverloads
    fun getStringList(rule: String?, mContent: Any? = null, isUrl: Boolean = false): List<String>? {
        return analyzeRule.getStringList(rule, mContent, isUrl)
    }

    @JvmOverloads
    fun getString(ruleStr: String?, mContent: Any? = null, isUrl: Boolean = false): String {
        return analyzeRule.getString(ruleStr, mContent, isUrl)
    }

    @JavascriptInterface
    fun getString(ruleStr: String?, unescape: Boolean): String {
        return analyzeRule.getString(ruleStr, unescape)
    }

    fun getElement(ruleStr: String): Any? {
        return analyzeRule.getElement(ruleStr)
    }

    fun getElements(ruleStr: String): List<Any> {
        return analyzeRule.getElements(ruleStr)
    }

}
