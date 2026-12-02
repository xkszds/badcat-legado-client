package app.badcat.client

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.CheckBox
import android.widget.EditText
import android.widget.Toast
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
            SourceCompatibilityMode.MANUAL to "手动配置（按书源设置网络参数）",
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

        val sourceList = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(8), 0, 0)
        }
        content.addView(TextView(this).apply {
            text = "各书源诊断与独立配置"
            textSize = 15f; typeface = Typeface.DEFAULT_BOLD; setTextColor(ink)
            setPadding(0, dp(22), 0, dp(4))
        })
        content.addView(sourceList)
        sourceList.addView(TextView(this).apply {
            text = "正在读取启用书源…"
            textSize = 13f; setTextColor(muted)
        })
        Thread {
            val loaded = runCatching {
                runBlocking(Dispatchers.IO) { FileBookSourceCatalog(applicationContext).all() }
            }.getOrNull()
            runOnUiThread {
                sourceList.removeAllViews()
                when (loaded) {
                    is EngineResult.Success -> {
                        val sources = loaded.value.filter { it.enabled }.take(100)
                        if (sources.isEmpty()) {
                            sourceList.addView(TextView(this).apply {
                                text = "尚无已启用书源。导入并搜索后会显示诊断记录。"
                                textSize = 13f; setTextColor(muted)
                            })
                        }
                        sources.forEach { source ->
                            val network = store.lastDiagnosis(source.id) ?: "尚无网络记录"
                            val search = store.lastSearchOutcome(source.id) ?: "尚无搜索记录"
                            val adjustment = store.lastAdjustment(source.id)?.let { "\n最近调整：$it" }.orEmpty()
                            val manual = store.manualProfile(source.id)?.let { "已设置" } ?: "未设置"
                            val item = LinearLayout(this).apply {
                                orientation = LinearLayout.VERTICAL
                                setPadding(dp(12), dp(10), dp(12), dp(10))
                                setBackgroundColor(card)
                            }
                            item.addView(TextView(this).apply {
                                text = source.name + "\n网络：$network · 搜索：$search" +
                                    adjustment + "\n手动参数：$manual"
                                textSize = 13f; setTextColor(ink)
                            })
                            item.addView(TextView(this).apply {
                                text = "配置此书源网络参数"
                                textSize = 13f; setTextColor(0xff3978c6.toInt())
                                setPadding(0, dp(8), 0, 0)
                                setOnClickListener { showManualProfileDialog(source.id, source.name) }
                            })
                            sourceList.addView(item, LinearLayout.LayoutParams(-1, -2).apply {
                                bottomMargin = dp(8)
                            })
                        }
                    }
                    is EngineResult.Failure, null -> sourceList.addView(TextView(this).apply {
                        text = "暂时无法读取书源列表。"
                        textSize = 13f; setTextColor(muted)
                    })
                }
            }
        }.start()

        content.addView(TextView(this).apply {
            text = "手动配置说明"
            textSize = 15f; typeface = Typeface.DEFAULT_BOLD; setTextColor(ink)
            setPadding(0, dp(22), 0, dp(8))
        })
        content.addView(TextView(this).apply {
            text = "切换到“手动配置”后，每个书源可独立指定 HTTP/1.1、连接超时（20–30 秒）和读取超时（45–60 秒）。单个书源可重置配置；重置不会删除诊断记录。"
            textSize = 13f; setTextColor(muted)
        })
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

    private fun showManualProfileDialog(sourceId: String, sourceName: String) {
        val existing = store.manualProfile(sourceId)
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
        }
        val http1 = CheckBox(this).apply {
            text = "此书源强制使用 HTTP/1.1"
            isChecked = existing?.forceHttp1 ?: false
        }
        fun numberField(label: String, value: Long, min: Int, max: Int): EditText {
            panel.addView(TextView(this).apply {
                text = "$label（$min–$max 秒）"
                textSize = 13f; setTextColor(ink); setPadding(0, dp(8), 0, dp(4))
            })
            return EditText(this).apply {
                inputType = android.text.InputType.TYPE_CLASS_NUMBER
                setText(value.toString())
                selectAll()
            }.also { panel.addView(it) }
        }
        panel.addView(http1)
        val connect = numberField("连接超时", existing?.connectTimeoutSeconds ?: 20L, 20, 30)
        val read = numberField("读取超时", existing?.readTimeoutSeconds ?: 45L, 45, 60)
        val dialog = AlertDialog.Builder(this)
            .setTitle(sourceName)
            .setView(panel)
            .setPositiveButton("保存", null)
            .setNegativeButton("取消", null)
            .setNeutralButton("重置此书源", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val connectValue = connect.text.toString().toIntOrNull()
                val readValue = read.text.toString().toIntOrNull()
                if (connectValue == null || connectValue !in 20..30 ||
                    readValue == null || readValue !in 45..60
                ) {
                    Toast.makeText(this, "连接超时需为 20–30 秒，读取超时需为 45–60 秒", Toast.LENGTH_LONG).show()
                    return@setOnClickListener
                }
                store.setManualProfile(sourceId, http1.isChecked, connectValue, readValue)
                Toast.makeText(this, "已保存该书源的手动网络参数", Toast.LENGTH_SHORT).show()
                dialog.dismiss()
                recreate()
            }
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
                store.resetSourceProfile(sourceId)
                Toast.makeText(this, "已重置该书源网络适配参数", Toast.LENGTH_SHORT).show()
                dialog.dismiss()
                recreate()
            }
        }
        dialog.show()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
