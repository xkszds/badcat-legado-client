package app.badcat.client

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.text.TextWatcher
import android.text.Editable
import android.view.Gravity
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import io.legado.app.data.appDb
import io.legado.app.data.entities.HighlightRule
import io.legado.app.data.entities.HighlightRuleFile
import io.legado.app.ui.association.parseHighlightRuleFile
import io.legado.app.utils.GSON
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.UUID
import java.util.concurrent.Executors

/** Reads a UTF-8 rule file with a strict byte cap before JSON parsing allocates its object graph. */
internal fun readBoundedHighlightRuleFile(input: InputStream, maxBytes: Int): String {
    require(maxBytes > 0)
    val output = ByteArrayOutputStream(minOf(maxBytes, 8 * 1024))
    val buffer = ByteArray(8 * 1024)
    var total = 0
    while (true) {
        val count = input.read(buffer)
        if (count < 0) break
        if (count == 0) continue
        require(count <= maxBytes - total) { "规则文件超过大小限制" }
        total += count
        output.write(buffer, 0, count)
    }
    return String(output.toByteArray(), Charsets.UTF_8)
}

/** Serializes a rule file without allowing Gson to grow an unbounded export buffer. */
internal fun encodeBoundedHighlightRuleFile(file: HighlightRuleFile, maxBytes: Int): ByteArray {
    require(maxBytes > 0)
    val output = object : ByteArrayOutputStream() {
        override fun write(value: Int) {
            require(count < maxBytes) { "规则文件超过大小限制" }
            super.write(value)
        }

        override fun write(buffer: ByteArray, offset: Int, length: Int) {
            require(length <= maxBytes - count) { "规则文件超过大小限制" }
            super.write(buffer, offset, length)
        }
    }
    java.io.OutputStreamWriter(output, Charsets.UTF_8).use { writer ->
        GSON.toJson(file, writer)
    }
    return output.toByteArray()
}

/** Global manager for the single Room-owned automatic highlight-rule catalog. */
class ReaderHighlightRuleManagementActivity : Activity() {
    private val worker = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private lateinit var list: LinearLayout
    private lateinit var search: EditText
    private lateinit var groupFilter: Spinner
    private lateinit var count: TextView
    private var allRules: List<HighlightRule> = emptyList()
    private var groups: List<String> = emptyList()
    private val selected = linkedSetOf<String>()
    private var activeGroup: String? = null
    private var pendingExport: ByteArray? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(10), dp(14), dp(10))
            setBackgroundColor(0xFFF7F7F7.toInt())
        }
        setContentView(root)
        root.addView(TextView(this).apply {
            text = "自动高亮规则管理"
            textSize = 20f
            setTextColor(0xFF202020.toInt())
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(-1, dp(48)))
        search = EditText(this).apply {
            hint = "搜索规则名称、内容、作用范围或分组"
            setSingleLine(true)
            textSize = 14f
        }
        root.addView(search, LinearLayout.LayoutParams(-1, dp(48)))
        val filterRow = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        filterRow.addView(TextView(this).apply { text = "分组"; setTextColor(0xFF444444.toInt()) })
        groupFilter = Spinner(this)
        filterRow.addView(groupFilter, LinearLayout.LayoutParams(0, dp(44), 1f))
        count = TextView(this).apply { textSize = 12f; setTextColor(0xFF666666.toInt()) }
        filterRow.addView(count)
        root.addView(filterRow)

        val topActions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        action(topActions, "新增规则") { editRule(null) }
        action(topActions, "导入") { chooseImport() }
        action(topActions, "导出全部") { exportRules(allRules) }
        action(topActions, "分组管理") { manageGroups() }
        root.addView(topActions)

        val batchActions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        action(batchActions, "全选/反选") {
            val visible = visibleRules()
            if (visible.isNotEmpty() && visible.all { it.uuid in selected }) {
                visible.forEach { selected.remove(it.uuid) }
            } else visible.forEach { selected.add(it.uuid) }
            render()
        }
        action(batchActions, "启用") { updateSelected(true) }
        action(batchActions, "禁用") { updateSelected(false) }
        action(batchActions, "置顶") { moveSelected(true) }
        action(batchActions, "置底") { moveSelected(false) }
        root.addView(batchActions)
        val batchActions2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        action(batchActions2, "移入分组") { moveSelectedToGroup() }
        action(batchActions2, "导出所选") { exportRules(selectedRules()) }
        action(batchActions2, "删除所选") { deleteSelected() }
        root.addView(batchActions2)

        val scroll = ScrollView(this)
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = render()
            override fun afterTextChanged(s: Editable?) = Unit
        })
        groupFilter.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                activeGroup = groupValue(position)
                render()
            }
        }
    }

    private fun action(parent: LinearLayout, label: String, click: () -> Unit) {
        parent.addView(Button(this).apply {
            text = label
            textSize = 11f
            setOnClickListener { click() }
        }, LinearLayout.LayoutParams(0, dp(42), 1f))
    }

    override fun onResume() {
        super.onResume()
        reload()
    }

    private fun reload() {
        worker.execute {
            val result = runCatching {
                val rules = appDb.highlightRuleDao.all
                rules to rules.mapNotNull { it.group?.trim()?.takeIf(String::isNotEmpty) }.distinct().sortedBy { it.lowercase() }
            }
            main.post {
                if (isFinishing || isDestroyed) return@post
                result.onSuccess { (rules, names) ->
                    allRules = rules
                    groups = names
                    if (activeGroup != null && activeGroup != UNGROUPED && activeGroup !in groups) activeGroup = null
                    selected.retainAll(rules.mapTo(hashSetOf()) { it.uuid })
                    rebuildGroupFilter()
                    render()
                }.onFailure { toast("读取规则失败：${it.message.orEmpty()}") }
            }
        }
    }

    private fun rebuildGroupFilter() {
        val labels = listOf("全部分组", "未分组") + groups.map { "[$it]" }
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, labels).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        groupFilter.adapter = adapter
        val index = when (activeGroup) {
            null -> 0
            UNGROUPED -> 1
            else -> groups.indexOf(activeGroup).let { if (it < 0) 0 else it + 2 }
        }
        groupFilter.setSelection(index, false)
    }

    private fun groupValue(position: Int): String? = when {
        position <= 0 -> null
        position == 1 -> UNGROUPED
        else -> groups.getOrNull(position - 2)
    }

    private fun visibleRules(): List<HighlightRule> {
        val query = search.text?.toString()?.trim().orEmpty()
        return allRules.filter { rule ->
            val groupMatch = when (activeGroup) {
                null -> true
                UNGROUPED -> rule.group.isNullOrBlank()
                else -> rule.group == activeGroup
            }
            val queryMatch = query.isBlank() ||
                listOf(rule.name, rule.pattern, rule.scope.orEmpty(), rule.group.orEmpty())
                    .any { it.contains(query, ignoreCase = true) }
            groupMatch && queryMatch
        }
    }

    private fun render() {
        if (!::list.isInitialized) return
        list.removeAllViews()
        val visible = visibleRules()
        count.text = "${visible.size} 条 / 已选 ${selected.size}"
        if (visible.isEmpty()) {
            list.addView(TextView(this).apply {
                text = if (allRules.isEmpty()) "还没有自动高亮规则" else "没有符合筛选条件的规则"
                gravity = Gravity.CENTER
                setPadding(0, dp(36), 0, dp(36))
                setTextColor(0xFF777777.toInt())
            })
            return
        }
        visible.forEach { rule ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(10), dp(8), dp(10), dp(8))
                setBackgroundColor(ColorCompat.card)
            }
            val head = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
            val check = CheckBox(this).apply {
                isChecked = rule.uuid in selected
                setOnCheckedChangeListener { _, checked ->
                    if (checked) selected.add(rule.uuid) else selected.remove(rule.uuid)
                    count.text = "${visible.size} 条 / 已选 ${selected.size}"
                }
            }
            head.addView(check)
            head.addView(TextView(this).apply {
                text = rule.name.ifBlank { rule.pattern }
                textSize = 16f
                setTextColor(if (rule.isEnabled) 0xFF202020.toInt() else 0xFF888888.toInt())
                maxLines = 2
            }, LinearLayout.LayoutParams(0, -2, 1f))
            head.addView(TextView(this).apply {
                text = if (rule.isEnabled) "已启用" else "已禁用"
                textSize = 11f
                setTextColor(if (rule.isEnabled) 0xFF2E7D32.toInt() else 0xFF888888.toInt())
            })
            card.addView(head)
            card.addView(TextView(this).apply {
                text = rule.pattern + if (rule.isRegex) "  · 正则" else "  · 普通文本"
                textSize = 12f
                setTextColor(0xFF666666.toInt())
                maxLines = 3
                setPadding(dp(38), dp(2), 0, dp(4))
            })
            card.addView(TextView(this).apply {
                text = "分组：${rule.group?.takeIf(String::isNotBlank) ?: "未分组"}    作用范围：${rule.scope?.takeIf(String::isNotBlank) ?: "全部书籍"}"
                textSize = 11f
                setTextColor(0xFF777777.toInt())
                setPadding(dp(38), 0, 0, dp(4))
            })
            val buttons = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            action(buttons, "编辑") { editRule(rule) }
            action(buttons, "样式") {
                ReaderHighlightRuleStyleDialog.show(this@ReaderHighlightRuleManagementActivity, rule.styleObj()) { style ->
                    mutate("保存规则样式") {
                        val latest = appDb.highlightRuleDao.findById(rule.id) ?: error("规则已不存在")
                        latest.applyStyle(style)
                        appDb.highlightRuleDao.update(latest)
                    }
                }
            }
            action(buttons, if (rule.isEnabled) "禁用" else "启用") {
                mutate("更新规则状态") {
                    val latest = appDb.highlightRuleDao.findById(rule.id) ?: error("规则已不存在")
                    appDb.highlightRuleDao.update(latest.copy(isEnabled = !latest.isEnabled))
                }
            }
            action(buttons, "置顶") { mutate("调整规则顺序") { appDb.highlightRuleDao.move(setOf(rule.uuid), true) } }
            action(buttons, "置底") { mutate("调整规则顺序") { appDb.highlightRuleDao.move(setOf(rule.uuid), false) } }
            action(buttons, "复制") {
                mutate("复制规则") {
                    val latest = appDb.highlightRuleDao.findById(rule.id) ?: error("规则已不存在")
                    val nextOrder = appDb.highlightRuleDao.maxOrder
                        .let { if (it == Int.MAX_VALUE) it else it + 1 }
                    val duplicate = latest.copy(
                        id = 0L,
                        uuid = UUID.randomUUID().toString(),
                        name = latest.name.ifBlank { latest.pattern } + "（副本）",
                        order = nextOrder,
                    )
                    appDb.highlightRuleDao.insert(duplicate)
                }
            }
            action(buttons, "删除") { confirmDelete(listOf(rule)) }
            card.addView(buttons)
            list.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
        }
    }

    private fun selectedRules(): List<HighlightRule> = visibleRules().filter { it.uuid in selected }

    private fun mutate(label: String, operation: () -> Unit) {
        worker.execute {
            val result = runCatching(operation)
            main.post {
                if (isFinishing || isDestroyed) return@post
                result.onSuccess { toast("${label}成功"); reload() }
                    .onFailure { toast("${label}失败：${it.message.orEmpty()}") }
            }
        }
    }

    private fun updateSelected(enabled: Boolean) {
        val rules = selectedRules()
        if (rules.isEmpty()) return toast("请先选择规则")
        mutate(if (enabled) "批量启用" else "批量禁用") {
            val latest = rules.mapNotNull { appDb.highlightRuleDao.findById(it.id) }
            if (latest.isNotEmpty()) appDb.highlightRuleDao.update(*latest.map { it.copy(isEnabled = enabled) }.toTypedArray())
        }
    }

    private fun moveSelected(toTop: Boolean) {
        val rules = selectedRules()
        if (rules.isEmpty()) return toast("请先选择规则")
        mutate("批量排序") { appDb.highlightRuleDao.move(rules.mapTo(linkedSetOf()) { it.uuid }, toTop) }
    }

    private fun deleteSelected() {
        val rules = selectedRules()
        if (rules.isEmpty()) return toast("请先选择规则")
        confirmDelete(rules)
    }

    private fun confirmDelete(rules: List<HighlightRule>) {
        BadcatTheme.alertBuilder(this)
            .setTitle("删除高亮规则")
            .setMessage("确定删除选中的 ${rules.size} 条规则？已保存的手动高亮不会受影响。")
            .setNegativeButton("取消", null)
            .setPositiveButton("删除") { _, _ ->
                selected.removeAll(rules.map { it.uuid }.toSet())
                render()
                mutate("删除规则") {
                    val latest = rules.mapNotNull { appDb.highlightRuleDao.findById(it.id) }
                    if (latest.isNotEmpty()) appDb.highlightRuleDao.delete(*latest.toTypedArray())
                }
            }.show()
    }

    private fun editRule(existing: HighlightRule?) {
        val name = EditText(this).apply { hint = "规则名称"; setText(existing?.name.orEmpty()) }
        val pattern = EditText(this).apply {
            hint = "匹配内容"
            setText(existing?.pattern.orEmpty())
            minLines = 2
        }
        val scope = EditText(this).apply { hint = "作用范围（留空表示全部）"; setText(existing?.scope.orEmpty()) }
        val group = EditText(this).apply { hint = "分组（留空表示未分组）"; setText(existing?.group.orEmpty()) }
        val timeout = EditText(this).apply {
            hint = "正则超时毫秒"
            inputType = InputType.TYPE_CLASS_NUMBER
            setText((existing?.timeoutMillisecond ?: HighlightRule.DEFAULT_TIMEOUT_MILLISECONDS).toString())
        }
        val regex = CheckBox(this).apply { text = "正则表达式"; isChecked = existing?.isRegex ?: false }
        val enabled = CheckBox(this).apply { text = "启用规则"; isChecked = existing?.isEnabled ?: true }
        val title = CheckBox(this).apply { text = "匹配章节标题"; isChecked = existing?.applyToTitle ?: false }
        val body = CheckBox(this).apply { text = "匹配正文"; isChecked = existing?.applyToBody ?: true }
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(8), dp(18), dp(8))
            listOf(name, pattern, scope, group, timeout, regex, enabled, title, body).forEach { addView(it) }
        }
        val scroll = ScrollView(this).apply { addView(form) }
        BadcatTheme.alertBuilder(this)
            .setTitle(if (existing == null) "新增高亮规则" else "编辑高亮规则")
            .setView(scroll)
            .setNegativeButton("取消", null)
            .setPositiveButton("保存") { _, _ ->
                val parsedTimeout = timeout.text.toString().toLongOrNull()
                val candidate = (existing ?: HighlightRule()).copy(
                    name = name.text.toString().trim(),
                    pattern = pattern.text.toString(),
                    scope = scope.text.toString().trim().ifBlank { null },
                    group = group.text.toString().trim().ifBlank { null },
                    timeoutMillisecond = parsedTimeout ?: 0L,
                    isRegex = regex.isChecked,
                    isEnabled = enabled.isChecked,
                    applyToTitle = title.isChecked,
                    applyToBody = body.isChecked,
                )
                if (candidate.pattern.isBlank() || !candidate.isValid() ||
                    (!candidate.applyToTitle && !candidate.applyToBody) ||
                    candidate.timeoutMillisecond <= 0L
                ) {
                    toast("匹配内容、正则表达式、超时或标题/正文范围无效")
                } else mutate("保存规则") {
                    if (candidate.id == 0L) {
                        val nextOrder = appDb.highlightRuleDao.maxOrder
                            .let { if (it == Int.MAX_VALUE) it else it + 1 }
                        appDb.highlightRuleDao.insert(candidate.copy(order = nextOrder))
                    } else {
                        val latest = appDb.highlightRuleDao.findById(candidate.id) ?: error("规则已不存在")
                        appDb.highlightRuleDao.update(
                            latest.copy(
                                name = candidate.name,
                                pattern = candidate.pattern,
                                scope = candidate.scope,
                                group = candidate.group,
                                timeoutMillisecond = candidate.timeoutMillisecond,
                                isRegex = candidate.isRegex,
                                isEnabled = candidate.isEnabled,
                                applyToTitle = candidate.applyToTitle,
                                applyToBody = candidate.applyToBody,
                            )
                        )
                    }
                }
            }.show()
    }

    private fun manageGroups() {
        val choices = arrayOf("新建分组并移动所选规则", "重命名分组", "取消分组（保留规则）")
        BadcatTheme.alertBuilder(this).setTitle("分组管理").setItems(choices) { _, which ->
            when (which) {
                0 -> prompt("新分组名称") { target ->
                    val rules = selectedRules()
                    if (rules.isEmpty()) toast("请先选择要移动的规则")
                    else mutate("创建分组") {
                        val latest = rules.mapNotNull { appDb.highlightRuleDao.findById(it.id) }
                        if (latest.isNotEmpty()) appDb.highlightRuleDao.update(*latest.map { it.copy(group = target) }.toTypedArray())
                    }
                }
                1 -> chooseGroup { source ->
                    prompt("分组新名称") { target ->
                        mutate("重命名分组") { appDb.highlightRuleDao.moveGroup(source, target) }
                    }
                }
                2 -> chooseGroup { source ->
                    BadcatTheme.alertBuilder(this)
                        .setTitle("取消分组")
                        .setMessage("将“$source”中的规则移到未分组，规则本身不会删除。")
                        .setNegativeButton("取消", null)
                        .setPositiveButton("确定") { _, _ ->
                            mutate("取消分组") { appDb.highlightRuleDao.moveGroup(source, null) }
                        }.show()
                }
            }
        }.setNegativeButton("关闭", null).show()
    }

    private fun moveSelectedToGroup() {
        val rules = selectedRules()
        if (rules.isEmpty()) return toast("请先选择规则")
        val choices = listOf("未分组") + groups
        BadcatTheme.alertBuilder(this).setTitle("移动到分组").setItems(choices.toTypedArray()) { _, which ->
            val target = choices[which].takeUnless { which == 0 }
            mutate("移动分组") {
                val latest = rules.mapNotNull { appDb.highlightRuleDao.findById(it.id) }
                if (latest.isNotEmpty()) appDb.highlightRuleDao.update(*latest.map { it.copy(group = target) }.toTypedArray())
            }
        }.setNegativeButton("取消", null).show()
    }

    private fun chooseGroup(onChosen: (String) -> Unit) {
        if (groups.isEmpty()) return toast("当前没有已命名分组")
        BadcatTheme.alertBuilder(this).setTitle("选择分组").setItems(groups.toTypedArray()) { _, which ->
            groups.getOrNull(which)?.let(onChosen)
        }.setNegativeButton("取消", null).show()
    }

    private fun prompt(title: String, onValue: (String) -> Unit) {
        val input = EditText(this).apply { hint = title }
        BadcatTheme.alertBuilder(this).setTitle(title).setView(input)
            .setNegativeButton("取消", null)
            .setPositiveButton("确定") { _, _ ->
                val value = input.text.toString().trim()
                if (value.isBlank()) toast("名称不能为空") else onValue(value)
            }.show()
    }

    private fun chooseImport() {
        startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/json"
        }, REQUEST_IMPORT)
    }

    private fun exportRules(rules: List<HighlightRule>) {
        if (rules.isEmpty()) return toast("没有可导出的规则")
        val bytes = runCatching {
            encodeBoundedHighlightRuleFile(HighlightRuleFile(HighlightRuleFile.TYPE, rules), MAX_RULE_FILE_BYTES)
        }.getOrElse { return toast("导出失败：${it.message.orEmpty()}") }
        pendingExport = bytes
        startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/json"
            putExtra(Intent.EXTRA_TITLE, "HighlightRules.json")
        }, REQUEST_EXPORT)
    }

    @Deprecated("Legacy activity result API is retained for API 28 compatibility.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        when (requestCode) {
            REQUEST_IMPORT -> worker.execute {
                val result = runCatching {
                    val text = contentResolver.openInputStream(uri)?.use { readBoundedHighlightRuleFile(it, MAX_RULE_FILE_BYTES) }
                        ?: error("无法读取导入文件")
                    val parsed = parseHighlightRuleFile(text)
                    appDb.highlightRuleDao.importRules(parsed)
                    parsed.size
                }
                main.post {
                    if (isFinishing || isDestroyed) return@post
                    result.onSuccess { toast("已导入并合并 $it 条规则"); reload() }
                        .onFailure { toast("导入失败：${it.message.orEmpty()}") }
                }
            }
            REQUEST_EXPORT -> {
                val bytes = pendingExport ?: return
                pendingExport = null
                worker.execute {
                    val result = runCatching {
                        contentResolver.openOutputStream(uri)?.use { it.write(bytes) } ?: error("无法写入导出文件")
                    }
                    main.post {
                        if (isFinishing || isDestroyed) return@post
                        result.onSuccess { toast("规则导出成功") }
                            .onFailure { toast("导出失败：${it.message.orEmpty()}") }
                    }
                }
            }
        }
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        worker.shutdownNow()
        super.onDestroy()
    }

    private object ColorCompat {
        val card = 0xFFFFFFFF.toInt()
    }

    private companion object {
        const val UNGROUPED = "\u0000"
        const val REQUEST_IMPORT = 7381
        const val REQUEST_EXPORT = 7382
        const val MAX_RULE_FILE_BYTES = 8 * 1024 * 1024
    }
}
