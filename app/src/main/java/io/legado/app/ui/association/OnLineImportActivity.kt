package io.legado.app.ui.association

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.FrameLayout
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import app.badcat.client.FileBookSourceCatalog
import app.badcat.client.FileReplaceRuleCatalog
import app.badcat.client.ReplaceRuleActivity
import app.badcat.client.SourceCatalogActivity
import io.legado.app.data.appDb
import io.legado.app.data.entities.RssSource
import app.badcat.engine.EngineResult
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Transparent entry point for legado://import/{type}?src={url}.
 * It dispatches only to import flows backed by real local owners; unsupported
 * categories fail visibly rather than opening an empty dialog or dropping data.
 */
class OnLineImportActivity : AppCompatActivity() {

    private val viewModel by viewModels<OnLineImportViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        setContentView(FrameLayout(this).apply { id = View.generateViewId() })

        viewModel.successLive.observe(this) { (type, source) ->
            when (type) {
                "bookSource", "replaceRule" -> importCatalog(type, source)
                "highlightRule" -> showHighlightRule(source)
                "rssSource" -> importRssSources(source)
                "theme" -> showTheme(source)
                "bookshelf" -> importBookshelf(source)
                "readConfig" -> showMessage("导入成功", source)
                else -> showUnsupported(type)
            }
        }
        viewModel.readConfigLive.observe(this) { bytes ->
            if (bytes != null && !isFinishing) confirmReadConfigImport()
        }
        viewModel.errorLive.observe(this) { message ->
            if (!isFinishing) showMessage("导入失败", message)
        }

        if (viewModel.intentHandled) return
        viewModel.intentHandled = true
        val data = intent.data
        val source = data?.getQueryParameter("src")
        if (data == null || source.isNullOrBlank()) {
            showMessage("无法导入", "导入链接缺少 src 参数")
            return
        }
        when (data.path) {
            "/bookSource" -> importCatalog("bookSource", source)
            "/replaceRule" -> importCatalog("replaceRule", source)
            "/highlightRule" -> showHighlightRule(source)
            "/rssSource" -> importRssSources(source)
            "/theme" -> showTheme(source)
            "/addToBookshelf" -> showAddToBookshelf(source)
            "/readConfig" -> viewModel.getReadConfig(source)
            "/auto" -> viewModel.determineType(source)
            "/importonline" -> when (data.host?.lowercase()) {
                "booksource" -> importCatalog("bookSource", source)
                "replace" -> importCatalog("replaceRule", source)
                else -> viewModel.determineType(source)
            }
            else -> viewModel.determineType(source)
        }
    }

    private fun showHighlightRule(source: String) {
        if (supportFragmentManager.findFragmentByTag("ImportHighlightRuleDialog") == null) {
            ImportHighlightRuleDialog(source, true)
                .show(supportFragmentManager, "ImportHighlightRuleDialog")
        }
    }

    private fun showTheme(source: String) {
        if (supportFragmentManager.findFragmentByTag("ImportThemeDialog") == null) {
            ImportThemeDialog(source, true)
                .show(supportFragmentManager, "ImportThemeDialog")
        }
    }

    private fun importRssSources(source: String) {
        lifecycleScope.launch {
            try {
                val sources = withContext(Dispatchers.IO) {
                    val visited = linkedSetOf<String>()
                    suspend fun collect(location: String, depth: Int): List<RssSource> {
                        require(depth <= 8) { "订阅源链接嵌套层级过深" }
                        if (!visited.add(location)) return emptyList()
                        val uri = Uri.parse(location)
                        val text = if (uri.scheme.equals("http", true) || uri.scheme.equals("https", true)) {
                            fetchOnlineImportText(location)
                        } else {
                            contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                                ?: error("无法打开订阅源文件：$location")
                        }
                        return when (val parsed = parseRssSourceJson(text)) {
                            is RssSourceImportJson.Sources -> parsed.items
                            is RssSourceImportJson.SourceUrls -> parsed.items.flatMap { collect(it, depth + 1) }
                        }
                    }
                    collect(source, 0)
                }
                showRssSourceImportDialog(sources)
            } catch (error: Exception) {
                showMessage("RSS 订阅源导入失败", error.localizedMessage ?: "无法读取订阅源文件")
            }
        }
    }

    private fun showRssSourceImportDialog(sources: List<RssSource>) {
        if (sources.isEmpty()) {
            showMessage("无法导入 RSS 订阅源", "文件中没有可导入的订阅源。")
            return
        }
        lifecycleScope.launch {
            try {
                val comparison = withContext(Dispatchers.IO) {
                    appDb.runInTransaction {
                        compareImportedRssSources(sources) { urls ->
                            appDb.rssSourceDao.getRssSources(*urls.toTypedArray())
                        }
                    }
                }
                val selected = comparison.selectStatus.toBooleanArray()
                val labels = sources.map { item ->
                    item.sourceName.ifBlank { item.sourceUrl } + "\n" + item.sourceUrl
                }.toTypedArray()
                AlertDialog.Builder(this@OnLineImportActivity)
                    .setTitle("导入 RSS 订阅源（${sources.size}）")
                    .setMultiChoiceItems(labels, selected) { _, which, checked ->
                        selected[which] = checked
                    }
                    .setPositiveButton("导入") { _, _ ->
                        val chosen = sources.mapIndexedNotNull { index, item ->
                            if (!selected[index]) return@mapIndexedNotNull null
                            comparison.existingSources[index]?.let { existing ->
                                item.customOrder = existing.customOrder
                            }
                            item
                        }
                        if (chosen.isEmpty()) {
                            showMessage("未导入 RSS 订阅源", "没有选择任何订阅源。")
                            return@setPositiveButton
                        }
                        lifecycleScope.launch {
                            try {
                                withContext(Dispatchers.IO) {
                                    appDb.runInTransaction {
                                        appDb.rssSourceDao.insert(*chosen.toTypedArray())
                                    }
                                }
                                showMessage("RSS 订阅源导入完成", "已导入 ${chosen.size} 个订阅源。")
                            } catch (error: Exception) {
                                showMessage("RSS 订阅源导入失败", error.localizedMessage ?: "数据库写入失败")
                            }
                        }
                    }
                    .setNegativeButton("取消") { _, _ -> finish() }
                    .setOnCancelListener { finish() }
                    .show()
            } catch (error: Exception) {
                showMessage("RSS 订阅源导入失败", error.localizedMessage ?: "无法读取现有订阅源")
            }
        }
    }

    private fun importBookshelf(source: String) {
        readSourceText(source) { json ->
            val bookUrl = runCatching {
                val root = JsonParser.parseString(json)
                val item = if (root.isJsonArray) {
                    require(root.asJsonArray.size() == 1) {
                        "多本书籍文件尚未接入批量导入流程"
                    }
                    root.asJsonArray[0]
                } else {
                    root
                }
                item.asJsonObject.get("bookUrl")?.takeUnless { it.isJsonNull }?.asString
            }.getOrNull()
            if (bookUrl.isNullOrBlank()) {
                showMessage("无法导入书籍", "书籍文件缺少有效 bookUrl，未写入任何数据。")
            } else {
                showAddToBookshelf(bookUrl)
            }
        }
    }

    private fun showAddToBookshelf(source: String) {
        if (supportFragmentManager.findFragmentByTag("AddToBookshelfDialog") == null) {
            AddToBookshelfDialog(source, true)
                .show(supportFragmentManager, "AddToBookshelfDialog")
        }
    }

    private fun importCatalog(type: String, source: String) {
        readSourceText(source) { json ->
            val isBookSource = type == "bookSource"
            AlertDialog.Builder(this)
                .setTitle(if (isBookSource) "导入书源" else "导入替换规则")
                .setMessage(if (isBookSource) "确认将此文件中的书源导入当前书源库？" else "确认将此文件中的替换规则导入当前规则库？")
                .setPositiveButton("导入") { _, _ ->
                    lifecycleScope.launch {
                        if (isBookSource) {
                            when (val result = withContext(Dispatchers.IO) {
                                FileBookSourceCatalog(applicationContext).importJson(json)
                            }) {
                                is EngineResult.Success -> {
                                    startActivity(Intent(this@OnLineImportActivity, SourceCatalogActivity::class.java))
                                    finish()
                                }
                                is EngineResult.Failure -> showMessage("书源导入失败", result.message)
                            }
                        } else {
                            when (val result = withContext(Dispatchers.IO) {
                                FileReplaceRuleCatalog(applicationContext).importJson(json)
                            }) {
                                is EngineResult.Success -> {
                                    startActivity(Intent(this@OnLineImportActivity, ReplaceRuleActivity::class.java))
                                    finish()
                                }
                                is EngineResult.Failure -> showMessage("替换规则导入失败", result.message)
                            }
                        }
                    }
                }
                .setNegativeButton("取消") { _, _ -> finish() }
                .setOnCancelListener { finish() }
                .show()
        }
    }

    private fun readSourceText(source: String, success: (String) -> Unit) {
        val uri = Uri.parse(source)
        if (uri.scheme.equals("http", true) || uri.scheme.equals("https", true)) {
            viewModel.getText(source, success)
            return
        }
        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                        it.readText()
                    } ?: error("无法打开导入文件")
                }
            }
            result.onSuccess(success).onFailure {
                showMessage("读取导入文件失败", it.localizedMessage ?: "未知错误")
            }
        }
    }

    private fun confirmReadConfigImport() {
        AlertDialog.Builder(this)
            .setTitle("导入阅读配置")
            .setMessage("是否导入链接中的阅读配置？同名配置将被替换。")
            .setPositiveButton("导入") { _, _ -> viewModel.importReadConfig() }
            .setNegativeButton("取消") { _, _ ->
                viewModel.cancelReadConfigImport()
                finish()
            }
            .setOnCancelListener {
                viewModel.cancelReadConfigImport()
                finish()
            }
            .show()
    }

    private fun showUnsupported(type: String) {
        showMessage("暂不支持此导入类型", "类型：$type。该类型的数据存储和导入流程尚未迁入，因此没有执行写入。")
    }

    private fun showMessage(title: String, message: String) {
        if (isFinishing || isDestroyed) return
        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("确定") { _, _ -> finish() }
            .setOnCancelListener { finish() }
            .show()
    }
}
