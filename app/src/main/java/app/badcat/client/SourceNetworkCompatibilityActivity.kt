package app.badcat.client

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import app.badcat.client.runtime.SourceCompatibilityMode
import app.badcat.client.runtime.SourceNetworkCompatibilityStore
import app.badcat.engine.EngineResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

/** User controls for one-search source network diagnosis and safe adaptation. */
class SourceNetworkCompatibilityActivity : Activity() {
    private var dark = false
    private val ink get() = if (dark) Color.rgb(235, 237, 240) else Color.rgb(48, 55, 66)
    private val muted get() = if (dark) Color.rgb(165, 172, 182) else Color.rgb(115, 125, 138)
    private val page get() = if (dark) Color.rgb(25, 28, 33) else Color.rgb(247, 249, 252)
    private val card get() = if (dark) Color.rgb(38, 42, 49) else Color.WHITE
    private lateinit var store: SourceNetworkCompatibilityStore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        dark = getSharedPreferences("badcat_appearance", MODE_PRIVATE)
            .getString("appearance_mode", "light") == "dark"
        store = SourceNetworkCompatibilityStore(applicationContext)
        window.statusBarColor = page
        window.navigationBarColor = page
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = if (dark) 0 else
            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(page)
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(8), dp(18), dp(8))
            setBackgroundColor(card)
            addView(TextView(this@SourceNetworkCompatibilityActivity).apply {
                text = "‹"; textSize = 32f; gravity = Gravity.CENTER; setTextColor(ink)
                setOnClickListener { finish() }
            }, LinearLayout.LayoutParams(dp(42), dp(46)))
            addView(TextView(this@SourceNetworkCompatibilityActivity).apply {
                text = "书源网络自动适配"; textSize = 18f
                typeface = Typeface.DEFAULT_BOLD; setTextColor(ink)
            })
        }
        root.addView(header)

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(18), dp(16), dp(24))
        }
        val title = TextView(this).apply {
            text = "搜索时自动判断网络与解析阶段"
            textSize = 16f; typeface = Typeface.DEFAULT_BOLD; setTextColor(ink)
        }
        content.addView(title)
        content.addView(TextView(this).apply {
            text = "正常搜索一次即可采集该书源的 DNS、TCP、TLS、HTTP、重定向和结果解析阶段信息。诊断按书源分别保存，不记录搜索词、请求头、Cookie、Token 或响应正文。"
            textSize = 13f; setTextColor(muted); setPadding(0, dp(8), 0, dp(16))
        })

        val modes = RadioGroup(this).apply {
            orientation = RadioGroup.VERTICAL
            setPadding(dp(14), dp(8), dp(14), dp(8))
            setBackgroundColor(card)
        }
        val choices = listOf(
            SourceCompatibilityMode.SMART to "智能自动适配",
            SourceCompatibilityMode.DIAGNOSE_ONLY to "只诊断不修改",
            SourceCompatibilityMode.MANUAL to "手动配置（保留书源现有网络设置）",
        )
        val ids = mutableMapOf<Int, SourceCompatibilityMode>()
        choices.forEach { (mode, label) ->
            val radio = RadioButton(this).apply {
                id = View.generateViewId()
                text = label
                textSize = 14f
                setTextColor(ink)
                setPadding(0, dp(8), 0, dp(8))
            }
            ids[radio.id] = mode
            modes.addView(radio)
        }
        val selected = choices.firstOrNull { it.first == store.mode() }?.first ?: SourceCompatibilityMode.SMART
        for (index in 0 until modes.childCount) {
            val radio = modes.getChildAt(index) as? RadioButton ?: continue
            if (ids[radio.id] == selected) modes.check(radio.id)
        }
        modes.setOnCheckedChangeListener { _, checkedId ->
            ids[checkedId]?.let(store::setMode)
        }
        content.addView(modes)

        val sourceStatus = TextView(this).apply {
            text = "正在读取各书源的最近诊断记录…"
            textSize = 13f
            setTextColor(muted)
            setPadding(dp(2), dp(16), dp(2), dp(4))
        }
        content.addView(TextView(this).apply {
            text = "各书源最近诊断"
            textSize = 15f; typeface = Typeface.DEFAULT_BOLD; setTextColor(ink)
            setPadding(0, dp(22), 0, dp(4))
        })
        content.addView(sourceStatus)
        Thread {
            val loaded = runCatching {
                runBlocking(Dispatchers.IO) { FileBookSourceCatalog(applicationContext).all() }
            }.getOrNull()
            val summary = when (loaded) {
                is EngineResult.Success -> loaded.value
                    .filter { it.enabled }
                    .take(100)
                    .joinToString("\\n") { source ->
                        val network = store.lastDiagnosis(source.id) ?: "尚无网络记录"
                        val search = store.lastSearchOutcome(source.id) ?: "尚无搜索记录"
                        val adjustment = store.lastAdjustment(source.id)?.let { " · 适配：$it" }.orEmpty()
                        source.name + "：网络 " + network + " · 搜索 " + search + adjustment
                    }.ifBlank { "尚无已启用书源。导入并搜索后会在这里显示诊断结果。" }
                is EngineResult.Failure -> "暂时无法读取书源列表。"
                else -> "暂时无法读取书源列表。"
            }
            runOnUiThread { sourceStatus.text = summary }
        }.start()

        content.addView(TextView(this).apply {
            text = "智能适配范围"
            textSize = 15f; typeface = Typeface.DEFAULT_BOLD; setTextColor(ink)
            setPadding(0, dp(22), 0, dp(8))
        })
        content.addView(TextView(this).apply {
            text = "• TCP 连接超时：对该书源后续连接将超时上限从 20 秒提高到 30 秒。\n" +
                "• HTTP/2 PROTOCOL_ERROR：将该书源后续请求切换为 HTTP/1.1；当前失败请求不会重放。\n" +
                "• DNS、TLS 证书错误、服务器 4xx/5xx、空搜索结果：只记录诊断，不擅自换 DNS、关闭证书校验、修改书源规则或使用未知代理。\n" +
                "• POST/PUT 不会因失败自动重放。"
            textSize = 13f; setTextColor(muted); setLineSpacing(dp(4).toFloat(), 1f)
        })
        content.addView(TextView(this).apply {
            text = "VPN 兼容说明"
            textSize = 15f; typeface = Typeface.DEFAULT_BOLD; setTextColor(ink)
            setPadding(0, dp(22), 0, dp(8))
        })
        content.addView(TextView(this).apply {
            text = "客户端始终遵循 Android 当前默认网络和 VPN 路由，不会要求关闭 VPN，也不会绕过 VPN。若 VPN 应用启用了分应用规则，请将坏坏猫加入 VPN 允许列表。"
            textSize = 13f; setTextColor(muted)
        })
        root.addView(android.widget.ScrollView(this).apply { addView(content) },
            LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        BadcatTheme.applyTree(this, root)
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
