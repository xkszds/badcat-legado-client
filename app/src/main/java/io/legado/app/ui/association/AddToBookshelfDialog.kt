package io.legado.app.ui.association

import android.app.Application
import android.content.Intent
import android.content.DialogInterface
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.viewModels
import androidx.lifecycle.MutableLiveData
import app.badcat.client.SourceBookActivity
import app.badcat.client.runtime.BadcatReadingEngineFactory
import app.badcat.engine.EngineResult
import io.legado.app.R
import io.legado.app.base.BaseDialogFragment
import io.legado.app.base.BaseViewModel
import io.legado.app.data.appDb
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookSource
import io.legado.app.databinding.DialogRecyclerViewBinding
import io.legado.app.exception.NoStackTraceException
import io.legado.app.utils.GSON
import io.legado.app.utils.NetworkUtils
import io.legado.app.utils.gone
import io.legado.app.utils.setLayout
import io.legado.app.utils.viewbindingdelegate.viewBinding
import io.legado.app.utils.visible

/** Resolve an external book URL against the installed catalog and persist via the sole Book DAO. */
class AddToBookshelfDialog() : BaseDialogFragment(R.layout.dialog_recycler_view) {

    constructor(bookUrl: String, finishOnDismiss: Boolean = false) : this() {
        arguments = Bundle().apply {
            putString(ARG_BOOK_URL, bookUrl)
            putBoolean(ARG_FINISH_ON_DISMISS, finishOnDismiss)
        }
    }

    private val binding by viewBinding(DialogRecyclerViewBinding::bind)
    private val viewModel by viewModels<ViewModel>()

    override fun onDismiss(dialog: DialogInterface) {
        super.onDismiss(dialog)
        if (arguments?.getBoolean(ARG_FINISH_ON_DISMISS) == true) activity?.finish()
    }

    override fun onStart() {
        super.onStart()
        setLayout(0.9f, ViewGroup.LayoutParams.WRAP_CONTENT)
    }

    override fun onFragmentCreated(view: View, savedInstanceState: Bundle?) {
        binding.toolBar.title = "添加到书架"
        binding.rotateLoading.visible()
        binding.recyclerView.gone()
        binding.tvOk.gone()
        binding.tvFooterLeft.gone()
        binding.tvMsg.visible()
        binding.tvMsg.text = "正在匹配书源并读取书籍信息…"
        binding.tvCancel.visible()
        binding.tvCancel.setOnClickListener { dismissAllowingStateLoss() }

        viewModel.errorLiveData.observe(viewLifecycleOwner) { message ->
            binding.rotateLoading.gone()
            binding.tvMsg.text = message
            binding.tvMsg.visible()
        }
        viewModel.loadSuccess.observe(viewLifecycleOwner) { book ->
            binding.rotateLoading.gone()
            startActivity(Intent(requireContext(), SourceBookActivity::class.java).apply {
                putExtra(SourceBookActivity.EXTRA_SOURCE_ID, book.origin)
                putExtra(SourceBookActivity.EXTRA_BOOK_URL, book.bookUrl)
                putExtra(SourceBookActivity.EXTRA_BOOK_NAME, book.name)
                putExtra(SourceBookActivity.EXTRA_BOOK_COVER_URL, book.coverUrl)
                putExtra(SourceBookActivity.EXTRA_BOOK_AUTHOR, book.author)
                putExtra(SourceBookActivity.EXTRA_BOOK_LATEST_CHAPTER, book.latestChapterTitle)
                putExtra(SourceBookActivity.EXTRA_BOOK_INTRO, book.intro)
            })
            dismissAllowingStateLoss()
        }

        val bookUrl = arguments?.getString(ARG_BOOK_URL)
        if (bookUrl.isNullOrBlank()) {
            binding.rotateLoading.gone()
            binding.tvMsg.text = "书籍地址为空"
            return
        }
        viewModel.load(bookUrl)
    }

    class ViewModel(application: Application) : BaseViewModel(application) {
        val errorLiveData = MutableLiveData<String>()
        val loadSuccess = MutableLiveData<Book>()

        fun load(bookUrl: String) {
            execute {
                appDb.bookDao.getBook(bookUrl)?.let { return@execute it }
                val baseUrl = NetworkUtils.getBaseUrl(bookUrl)
                    ?: throw NoStackTraceException("书籍地址格式不正确")
                val engine = BadcatReadingEngineFactory(context).create()
                val sources = when (val result = engine.sources()) {
                    is EngineResult.Success -> result.value.filter { it.enabled }
                    is EngineResult.Failure -> throw NoStackTraceException(result.message)
                }
                val direct = sources.filter {
                    it.id.trimEnd('/') == baseUrl.trimEnd('/') ||
                        it.baseUrl.trimEnd('/') == baseUrl.trimEnd('/')
                }
                val patterned = sources.filterNot { it in direct }.filter { source ->
                    val pattern = source.rawJson?.let { raw ->
                        runCatching { GSON.fromJson(raw, BookSource::class.java)?.bookUrlPattern }
                            .getOrNull()
                    }
                    pattern?.let { expression ->
                        runCatching { Regex(expression).matches(bookUrl) }.getOrDefault(false)
                    } == true
                }
                val candidates = (direct + patterned).distinctBy { it.id }
                if (candidates.isEmpty()) throw NoStackTraceException("未找到匹配的已启用书源")

                var lastFailure: String? = null
                for (source in candidates) {
                    when (val result = engine.bookDetailWithFallback(source.id, bookUrl, null)) {
                        is EngineResult.Success -> {
                            val detail = result.value
                            val book = Book(
                                bookUrl = detail.bookUrl,
                                origin = source.id,
                                originName = source.name,
                                name = detail.name,
                                author = detail.author.orEmpty(),
                                coverUrl = detail.coverUrl,
                                intro = detail.intro,
                                latestChapterTitle = detail.latestChapter,
                                tocUrl = detail.tocUrl.orEmpty(),
                            )
                            book.save()
                            return@execute book
                        }
                        is EngineResult.Failure -> lastFailure = result.message
                    }
                }
                throw NoStackTraceException(lastFailure ?: "无法从匹配书源读取书籍详情")
            }.onError {
                errorLiveData.postValue(it.localizedMessage ?: "添加书籍失败")
            }.onSuccess {
                loadSuccess.postValue(it)
            }
        }
    }

    private companion object {
        const val ARG_BOOK_URL = "bookUrl"
        const val ARG_FINISH_ON_DISMISS = "finishOnDismiss"
    }
}
