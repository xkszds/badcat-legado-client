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
import io.legado.app.data.entities.HttpTTS
import io.legado.app.data.entities.TxtTocRule
import io.legado.app.data.entities.DictRule
import io.legado.app.data.entities.AutoTaskRule
import io.legado.app.constant.AppPattern
import io.legado.app.help.config.AppConfig
import io.legado.app.utils.splitNotBlank
import io.legado.app.utils.isAbsUrl
import io.legado.app.utils.isUri
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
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

    private var rssImportGroupName: String? = null
    private var rssImportGroupAdd: Boolean = false
    private var rssImportSelectionOverride: Set<String>? = null
    private var rssImportSelectedRuleIds: Set<Long>? = null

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
                "httpTts" -> importHttpTts(source)
                "txtRule" -> importTxtTocRules(source)
                "dictRule" -> importDictRules(source)
                "autoTask" -> importAutoTasks(source)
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
            "/httpTts" -> importHttpTts(source)
            "/txtRule", "/txtTocRule" -> importTxtTocRules(source)
            "/dictRule" -> importDictRules(source)
            "/autoTask" -> importAutoTasks(source)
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
                val useReplacement = AppConfig.importReplaceSource
                val candidates = withContext(Dispatchers.IO) {
                    val sourceRules = if (useReplacement) appDb.replaceRuleDao.findEnabledBySourceScope() else emptyList()
                    val selectedRuleIds = rssImportSelectedRuleIds
                    val rules = if (selectedRuleIds == null) sourceRules
                        else sourceRules.filter { it.id in selectedRuleIds }
                    sources.map { prepareRssSourceImportCandidate(it, rules) }
                }
                val effectiveSources = candidates.map { it.source(useReplacement) }
                val comparison = withContext(Dispatchers.IO) {
                    appDb.runInTransaction {
                        compareImportedRssSources(effectiveSources) { urls ->
                            appDb.rssSourceDao.getRssSources(*urls.toTypedArray())
                        }
                    }
                }
                val selected = comparison.selectStatus.mapIndexed { index, shouldSelect ->
                    shouldSelect && candidates[index].canImport(useReplacement)
                }.toBooleanArray()
                rssImportSelectionOverride?.let { selectedOriginalUrls ->
                    candidates.forEachIndexed { index, candidate ->
                        selected[index] = candidate.original.sourceUrl in selectedOriginalUrls &&
                            candidate.canImport(useReplacement)
                    }
                    rssImportSelectionOverride = null
                }
                val labels = effectiveSources.mapIndexed { index, item ->
                    val comment = if (AppConfig.importShowComment) item.sourceComment?.takeIf(String::isNotBlank) else null
                    val replacementError = candidates[index].replacementError
                    buildString {
                        append(item.sourceName.ifBlank { item.sourceUrl })
                        if (comment != null) append(" · ").append(comment)
                        append("\n").append(item.sourceUrl)
                        if (useReplacement && replacementError != null) {
                            append("\n替换失败：").append(replacementError)
                        }
                    }
                }.toTypedArray()
                AlertDialog.Builder(this@OnLineImportActivity)
                    .setTitle("导入 RSS 订阅源（${effectiveSources.size}）")
                    .setMultiChoiceItems(labels, selected) { _, which, checked ->
                        if (checked && !candidates[which].canImport(useReplacement)) {
                            selected[which] = false
                        } else {
                            selected[which] = checked
                        }
                    }
                    .setNeutralButton("导入选项") { _, _ ->
                        rssImportSelectionOverride = candidates.indices
                            .filter { selected[it] }
                            .map { candidates[it].original.sourceUrl }
                            .toSet()
                        showRssImportOptions(sources)
                    }
                    .setPositiveButton("导入") { _, _ ->
                        val chosen = effectiveSources.mapIndexedNotNull { index, item ->
                            if (!selected[index] || !candidates[index].canImport(useReplacement)) {
                                return@mapIndexedNotNull null
                            }
                            comparison.existingSources[index]?.let { existing ->
                                if (AppConfig.importKeepName) item.sourceName = existing.sourceName
                                if (AppConfig.importKeepGroup) item.sourceGroup = existing.sourceGroup
                                if (AppConfig.importKeepEnable) item.enabled = existing.enabled
                                item.customOrder = existing.customOrder
                            }
                            rssImportGroupName?.trim()?.takeIf(String::isNotEmpty)?.let { group ->
                                if (rssImportGroupAdd) {
                                    val groups = linkedSetOf<String>()
                                    item.sourceGroup?.splitNotBlank(AppPattern.splitGroupRegex)?.let { groups.addAll(it) }
                                    groups.add(group)
                                    item.sourceGroup = groups.joinToString(",")
                                } else {
                                    item.sourceGroup = group
                                }
                            }
                            item
                        }
                        if (chosen.isEmpty()) {
                            showMessage("未导入 RSS 订阅源", "没有选择可导入的订阅源。")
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

    private fun showRssImportOptions(sources: List<RssSource>) {
        lifecycleScope.launch {
            try {
                val rules = withContext(Dispatchers.IO) {
                    appDb.replaceRuleDao.findEnabledBySourceScope()
                }
                val density = resources.displayMetrics.density
                val content = LinearLayout(this@OnLineImportActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding((20 * density).toInt(), (8 * density).toInt(), (20 * density).toInt(), 0)
                }
                fun option(label: String, checked: Boolean) = CheckBox(this@OnLineImportActivity).apply {
                    text = label
                    isChecked = checked
                    content.addView(this)
                }
                val keepName = option("保留已有订阅源名称", AppConfig.importKeepName)
                val keepGroup = option("保留已有订阅源分组", AppConfig.importKeepGroup)
                val keepEnable = option("保留已有启用状态", AppConfig.importKeepEnable)
                val showComment = option("显示订阅源备注", AppConfig.importShowComment)
                val replaceSource = option("应用所选书源替换规则", AppConfig.importReplaceSource)
                val rememberGroup = option("记住本次分组", AppConfig.importRememberGroup)
                val addGroup = option("追加分组（不覆盖原分组）", AppConfig.importLastGroupAdd)
                val group = EditText(this@OnLineImportActivity).apply {
                    hint = "导入分组（留空则不修改）"
                    setSingleLine(true)
                    setText(rssImportGroupName ?: AppConfig.importLastGroup.orEmpty())
                }
                content.addView(group)
                content.addView(TextView(this@OnLineImportActivity).apply {
                    text = if (rules.isEmpty()) "没有启用的书源替换规则" else "选择要应用的书源替换规则（按规则顺序执行）"
                    setPadding(0, (12 * density).toInt(), 0, (4 * density).toInt())
                })
                val selectedRuleIds = rssImportSelectedRuleIds
                val ruleChecks = rules.map { rule ->
                    CheckBox(this@OnLineImportActivity).apply {
                        text = rule.name.ifBlank { rule.pattern }
                        isChecked = selectedRuleIds == null || rule.id in selectedRuleIds
                        content.addView(this)
                    }
                }
                AlertDialog.Builder(this@OnLineImportActivity)
                    .setTitle("RSS 导入选项")
                    .setView(content)
                    .setPositiveButton("确定") { _, _ ->
                        AppConfig.importKeepName = keepName.isChecked
                        AppConfig.importKeepGroup = keepGroup.isChecked
                        AppConfig.importKeepEnable = keepEnable.isChecked
                        AppConfig.importShowComment = showComment.isChecked
                        AppConfig.importReplaceSource = replaceSource.isChecked
                        AppConfig.importRememberGroup = rememberGroup.isChecked
                        rssImportGroupName = group.text.toString().trim().takeIf(String::isNotEmpty)
                        rssImportGroupAdd = addGroup.isChecked
                        rssImportSelectedRuleIds = ruleChecks.mapIndexedNotNull { index, check ->
                            rules[index].id.takeIf { check.isChecked }
                        }.toSet()
                        if (AppConfig.importRememberGroup) {
                            AppConfig.importLastGroup = rssImportGroupName
                            AppConfig.importLastGroupAdd = rssImportGroupAdd
                        }
                        showRssSourceImportDialog(sources)
                    }
                    .setNegativeButton("返回") { _, _ -> showRssSourceImportDialog(sources) }
                    .setOnCancelListener { showRssSourceImportDialog(sources) }
                    .show()
            } catch (error: Exception) {
                showMessage("RSS 导入选项加载失败", error.localizedMessage ?: "无法读取书源替换规则")
            }
        }
    }

    private fun importHttpTts(source: String) {
        lifecycleScope.launch {
            try {
                val sources = withContext(Dispatchers.IO) {
                    val visited = linkedSetOf<String>()
                    suspend fun collect(location: String, depth: Int): List<HttpTTS> {
                        require(depth <= 8) { "HTTP TTS 链接嵌套层级过深" }
                        if (!visited.add(location)) return emptyList()
                        val uri = Uri.parse(location)
                        val text = if (uri.scheme.equals("http", true) || uri.scheme.equals("https", true)) {
                            fetchOnlineImportText(location)
                        } else {
                            contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                                ?: error("无法打开 HTTP TTS 文件：$location")
                        }
                        return if (text.trim().isAbsUrl() || text.trim().isUri()) {
                            collect(text.trim(), depth + 1)
                        } else {
                            parseHttpTtsImportJson(text)
                        }
                    }
                    collect(source, 0)
                }
                showHttpTtsImportDialog(sources)
            } catch (error: Exception) {
                showMessage("HTTP TTS 导入失败", error.localizedMessage ?: "无法读取 HTTP TTS 文件")
            }
        }
    }

    private fun showHttpTtsImportDialog(sources: List<HttpTTS>) {
        if (sources.isEmpty()) {
            showMessage("无法导入 HTTP TTS", "文件中没有可导入的朗读引擎。")
            return
        }
        lifecycleScope.launch {
            try {
                val comparison = withContext(Dispatchers.IO) {
                    compareHttpTtsImport(sources) { id -> appDb.httpTTSDao.get(id) }
                }
                val selected = comparison.selectStatus.toBooleanArray()
                val labels = sources.mapIndexed { index, item ->
                    val existing = comparison.existingSources[index]
                    val state = when {
                        existing == null -> "新增"
                        item.lastUpdateTime > existing.lastUpdateTime -> "更新"
                        else -> "已存在"
                    }
                    "${item.name} · $state\n${item.url}"
                }.toTypedArray()
                AlertDialog.Builder(this@OnLineImportActivity)
                    .setTitle("导入 HTTP TTS（${sources.size}）")
                    .setMultiChoiceItems(labels, selected) { _, which, checked ->
                        selected[which] = checked
                    }
                    .setPositiveButton("导入") { _, _ ->
                        val chosen = sources.filterIndexed { index, _ -> selected[index] }
                        if (chosen.isEmpty()) {
                            showMessage("未导入 HTTP TTS", "没有选择任何朗读引擎。")
                            return@setPositiveButton
                        }
                        lifecycleScope.launch {
                            try {
                                withContext(Dispatchers.IO) {
                                    appDb.runInTransaction {
                                        appDb.httpTTSDao.insert(*chosen.toTypedArray())
                                    }
                                }
                                showMessage("HTTP TTS 导入完成", "已导入 ${chosen.size} 个朗读引擎配置。当前阅读器尚未接入 HTTP TTS 播放。")
                            } catch (error: Exception) {
                                showMessage("HTTP TTS 导入失败", error.localizedMessage ?: "数据库写入失败")
                            }
                        }
                    }
                    .setNegativeButton("取消") { _, _ -> finish() }
                    .setOnCancelListener { finish() }
                    .show()
            } catch (error: Exception) {
                showMessage("HTTP TTS 导入失败", error.localizedMessage ?: "无法读取已有朗读引擎")
            }
        }
    }

    private fun importTxtTocRules(source: String) {
        lifecycleScope.launch {
            try {
                val rules = withContext(Dispatchers.IO) {
                    val visited = linkedSetOf<String>()
                    suspend fun collect(location: String, depth: Int): List<TxtTocRule> {
                        require(depth <= 8) { "TXT 目录规则链接嵌套层级过深" }
                        if (!visited.add(location)) return emptyList()
                        val uri = Uri.parse(location)
                        val text = if (uri.scheme.equals("http", true) || uri.scheme.equals("https", true)) {
                            fetchOnlineImportText(location)
                        } else {
                            contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                                ?: error("无法打开 TXT 目录规则文件：$location")
                        }
                        return if (text.trim().isAbsUrl() || text.trim().isUri()) {
                            collect(text.trim(), depth + 1)
                        } else {
                            parseTxtTocRuleImportJson(text)
                        }
                    }
                    collect(source, 0)
                }
                showTxtTocRuleImportDialog(rules)
            } catch (error: Exception) {
                showMessage("TXT 目录规则导入失败", error.localizedMessage ?: "无法读取规则文件")
            }
        }
    }

    private fun showTxtTocRuleImportDialog(rules: List<TxtTocRule>) {
        if (rules.isEmpty()) {
            showMessage("无法导入 TXT 目录规则", "文件中没有可导入的目录规则。")
            return
        }
        lifecycleScope.launch {
            try {
                val existing = withContext(Dispatchers.IO) {
                    rules.map { appDb.txtTocRuleDao.get(it.id) }
                }
                val selected = rules.mapIndexed { index, rule ->
                    !rule.hasSameImportContent(existing[index])
                }.toBooleanArray()
                val labels = rules.mapIndexed { index, rule ->
                    val state = when {
                        existing[index] == null -> "新增"
                        !rule.hasSameImportContent(existing[index]) -> "更新"
                        else -> "已存在"
                    }
                    buildString {
                        append(rule.name).append(" · ").append(state)
                        rule.example?.takeIf(String::isNotBlank)?.let { append("\n").append(it) }
                    }
                }.toTypedArray()
                AlertDialog.Builder(this@OnLineImportActivity)
                    .setTitle("导入 TXT 目录规则（${rules.size}）")
                    .setMultiChoiceItems(labels, selected) { _, which, checked ->
                        selected[which] = checked
                    }
                    .setPositiveButton("导入") { _, _ ->
                        val chosen = rules.filterIndexed { index, _ -> selected[index] }
                        if (chosen.isEmpty()) {
                            showMessage("未导入 TXT 目录规则", "没有选择任何目录规则。")
                            return@setPositiveButton
                        }
                        lifecycleScope.launch {
                            try {
                                withContext(Dispatchers.IO) {
                                    appDb.runInTransaction {
                                        appDb.txtTocRuleDao.insert(*chosen.toTypedArray())
                                    }
                                }
                                showMessage("TXT 目录规则导入完成", "已导入 ${chosen.size} 条目录规则。")
                            } catch (error: Exception) {
                                showMessage("TXT 目录规则导入失败", error.localizedMessage ?: "数据库写入失败")
                            }
                        }
                    }
                    .setNegativeButton("取消") { _, _ -> finish() }
                    .setOnCancelListener { finish() }
                    .show()
            } catch (error: Exception) {
                showMessage("TXT 目录规则导入失败", error.localizedMessage ?: "无法读取已有目录规则")
            }
        }
    }

    private fun importDictRules(source: String) {
        lifecycleScope.launch {
            try {
                val rules = withContext(Dispatchers.IO) {
                    val visited = linkedSetOf<String>()
                    suspend fun collect(location: String, depth: Int): List<DictRule> {
                        require(depth <= 8) { "字典规则链接嵌套层级过深" }
                        if (!visited.add(location)) return emptyList()
                        val uri = Uri.parse(location)
                        val text = if (uri.scheme.equals("http", true) || uri.scheme.equals("https", true)) {
                            fetchOnlineImportText(location)
                        } else {
                            contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                                ?: error("无法打开字典规则文件：$location")
                        }
                        return if (text.trim().isAbsUrl() || text.trim().isUri()) {
                            collect(text.trim(), depth + 1)
                        } else {
                            parseDictRuleImportJson(text)
                        }
                    }
                    collect(source, 0)
                }
                showDictRuleImportDialog(rules)
            } catch (error: Exception) {
                showMessage("字典规则导入失败", error.localizedMessage ?: "无法读取字典规则文件")
            }
        }
    }

    private fun showDictRuleImportDialog(rules: List<DictRule>) {
        if (rules.isEmpty()) {
            showMessage("无法导入字典规则", "文件中没有可导入的字典规则。")
            return
        }
        lifecycleScope.launch {
            try {
                val comparison = withContext(Dispatchers.IO) {
                    compareDictRuleImport(rules) { name -> appDb.dictRuleDao.getByName(name) }
                }
                val selected = comparison.selectStatus.toBooleanArray()
                val labels = rules.mapIndexed { index, rule ->
                    val state = if (comparison.existingRules[index] == null) "新增" else "已存在"
                    "${rule.name} · $state\n${rule.urlRule}"
                }.toTypedArray()
                AlertDialog.Builder(this@OnLineImportActivity)
                    .setTitle("导入字典规则（${rules.size}）")
                    .setMultiChoiceItems(labels, selected) { _, which, checked ->
                        selected[which] = checked
                    }
                    .setPositiveButton("导入") { _, _ ->
                        val chosen = rules.filterIndexed { index, _ -> selected[index] }
                        if (chosen.isEmpty()) {
                            showMessage("未导入字典规则", "没有选择任何字典规则。")
                            return@setPositiveButton
                        }
                        lifecycleScope.launch {
                            try {
                                withContext(Dispatchers.IO) {
                                    appDb.runInTransaction {
                                        appDb.dictRuleDao.insert(*chosen.toTypedArray())
                                    }
                                }
                                showMessage("字典规则导入完成", "已导入 ${chosen.size} 条字典规则。字典查询界面尚未接入。")
                            } catch (error: Exception) {
                                showMessage("字典规则导入失败", error.localizedMessage ?: "数据库写入失败")
                            }
                        }
                    }
                    .setNegativeButton("取消") { _, _ -> finish() }
                    .setOnCancelListener { finish() }
                    .show()
            } catch (error: Exception) {
                showMessage("字典规则导入失败", error.localizedMessage ?: "无法读取已有字典规则")
            }
        }
    }

    private fun importAutoTasks(source: String) {
        lifecycleScope.launch {
            try {
                val tasks = withContext(Dispatchers.IO) {
                    val visited = linkedSetOf<String>()
                    suspend fun collect(location: String, depth: Int): List<AutoTaskRule> {
                        require(depth <= 8) { "自动任务链接嵌套层级过深" }
                        if (!visited.add(location)) return emptyList()
                        val uri = Uri.parse(location)
                        val text = if (uri.scheme.equals("http", true) || uri.scheme.equals("https", true)) {
                            fetchOnlineImportText(location)
                        } else {
                            contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                                ?: error("无法打开自动任务文件：$location")
                        }
                        return if (text.trim().isAbsUrl() || text.trim().isUri()) {
                            collect(text.trim(), depth + 1)
                        } else {
                            parseAutoTaskImportJson(text)
                        }
                    }
                    collect(source, 0)
                }
                showAutoTaskImportDialog(tasks)
            } catch (error: Exception) {
                showMessage("自动任务导入失败", error.localizedMessage ?: "无法读取自动任务文件")
            }
        }
    }

    private fun showAutoTaskImportDialog(tasks: List<AutoTaskRule>) {
        if (tasks.isEmpty()) {
            showMessage("无法导入自动任务", "文件中没有可导入的自动任务。")
            return
        }
        lifecycleScope.launch {
            try {
                val comparison = withContext(Dispatchers.IO) {
                    compareAutoTaskImport(tasks) { id -> appDb.autoTaskRuleDao.getById(id) }
                }
                val selected = comparison.selectStatus.toBooleanArray()
                val labels = tasks.mapIndexed { index, task ->
                    val state = when {
                        comparison.existingTasks[index] == null -> "新增"
                        !sameAutoTaskForImport(task, comparison.existingTasks[index]!!) -> "更新"
                        else -> "已存在"
                    }
                    buildString {
                        append(task.name).append(" · ").append(state)
                        task.cron?.takeIf(String::isNotBlank)?.let { append("\n").append(it) }
                        task.comment?.takeIf(String::isNotBlank)?.let { append("\n").append(it) }
                    }
                }.toTypedArray()
                AlertDialog.Builder(this@OnLineImportActivity)
                    .setTitle("导入自动任务（${tasks.size}）")
                    .setMultiChoiceItems(labels, selected) { _, which, checked ->
                        selected[which] = checked
                    }
                    .setPositiveButton("导入") { _, _ ->
                        val chosen = tasks.filterIndexed { index, _ -> selected[index] }
                        if (chosen.isEmpty()) {
                            showMessage("未导入自动任务", "没有选择任何自动任务。")
                            return@setPositiveButton
                        }
                        lifecycleScope.launch {
                            try {
                                withContext(Dispatchers.IO) {
                                    val validated = chosen.map(::validateImportedAutoTask)
                                    val local = appDb.autoTaskRuleDao.all()
                                    val prepared = prepareImportedAutoTasks(local, validated)
                                    appDb.runInTransaction {
                                        appDb.autoTaskRuleDao.upsert(*prepared.toTypedArray())
                                    }
                                }
                                showMessage("自动任务导入完成", "已保存 ${chosen.size} 条任务配置；当前自动任务调度/执行服务尚未接入。")
                            } catch (error: Exception) {
                                showMessage("自动任务导入失败", error.localizedMessage ?: "数据库写入失败")
                            }
                        }
                    }
                    .setNegativeButton("取消") { _, _ -> finish() }
                    .setOnCancelListener { finish() }
                    .show()
            } catch (error: Exception) {
                showMessage("自动任务导入失败", error.localizedMessage ?: "无法读取已有自动任务")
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
