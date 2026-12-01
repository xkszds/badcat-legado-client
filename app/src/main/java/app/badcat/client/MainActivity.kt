package app.badcat.client

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

/** Compact search landing page; the same search bar is reused on results. */
class MainActivity : Activity() {
    private var contentType = "小说"
    private var appliedSearchBarMode = "integrated"
    private var appliedCategoryMode = "top"
    private var appliedSearchBarTopSpacing = 24
    private var darkMode = false
    private lateinit var homeSearchBar: BadcatSearchBarView
    private val blue = Color.rgb(55, 137, 222)
    private val ink get() = if (darkMode) Color.rgb(235, 237, 240) else Color.rgb(48, 55, 66)
    private val muted get() = if (darkMode) Color.rgb(165, 172, 182) else Color.rgb(135, 145, 158)
    private val page get() = if (darkMode) Color.rgb(25, 28, 33) else Color.WHITE

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        darkMode = getSharedPreferences("badcat_appearance", MODE_PRIVATE)
            .getString("appearance_mode", "light") == "dark"
        appliedSearchBarMode = searchBarMode()
        appliedCategoryMode = categoryDisplayMode()
        appliedSearchBarTopSpacing = searchBarTopSpacing()
        window.statusBarColor = blue
        window.navigationBarColor = if (darkMode) Color.rgb(25, 28, 33) else Color.WHITE
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = if (darkMode) 0 else View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        setContentView(buildHome())
    }

    private fun buildHome(): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundColor(page)
        addView(buildHeader())
        addView(buildHomeShortcutStrip())
        addView(buildHomeEmptyState(), LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        addView(MainBottomNavigation.create(this@MainActivity, "search"))
    }

    /**
     * Keep the one home shortcut the user retained from the original screen.
     * Ranking and lottery were explicitly removed; Cat Star is not a bottom tab.
     */
    private fun buildHomeShortcutStrip(): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER
        setPadding(dp(12), dp(12), dp(12), dp(12))
        setBackgroundColor(page)

        addView(LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            contentDescription = "赚取现金"
            addView(PawShortcutMark(this@MainActivity), LinearLayout.LayoutParams(dp(64), dp(64)))
            addView(TextView(this@MainActivity).apply {
                text = "赚取现金"
                textSize = 13f
                gravity = Gravity.CENTER
                setTextColor(muted)
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(26)))
            setOnClickListener {
                android.widget.Toast.makeText(
                    this@MainActivity,
                    "原版赚取现金服务暂未接入",
                    android.widget.Toast.LENGTH_SHORT,
                ).show()
            }
        }, LinearLayout.LayoutParams(dp(104), dp(94)))
    }

    /**
     * Screenshot-backed original home empty/error state. Retry enters the real
     * source-search flow; it does not fabricate a home feed or a server request.
     */
    private fun buildHomeEmptyState(): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        setPadding(dp(24), dp(20), dp(24), dp(28))
        setBackgroundColor(page)

        val illustration = FrameLayout(this@MainActivity).apply {
            background = rounded(Color.rgb(220, 234, 255), 100)
            addView(PawShortcutMark(this@MainActivity, large = true), FrameLayout.LayoutParams(
                dp(116), dp(116), Gravity.CENTER
            ))
        }
        addView(illustration, LinearLayout.LayoutParams(dp(148), dp(148)).apply {
            bottomMargin = dp(16)
        })
        addView(TextView(this@MainActivity).apply {
            text = "服务器异常"
            textSize = 20f
            gravity = Gravity.CENTER
            setTextColor(ink)
        })
        addView(TextView(this@MainActivity).apply {
            text = "当前服务出了点问题，请稍候再试"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(muted)
            setPadding(0, dp(8), 0, dp(24))
        })
        addView(TextView(this@MainActivity).apply {
            text = "刷新重试"
            textSize = 16f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = rounded(blue, 28)
            isClickable = true
            isFocusable = true
            setOnClickListener {
                startActivity(Intent(this@MainActivity, SourceSearchActivity::class.java).apply {
                    putExtra(SourceSearchActivity.EXTRA_CONTENT_TYPE, contentType)
                })
            }
        }, LinearLayout.LayoutParams(dp(190), dp(48)))
    }

    private fun buildHeader(): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setPadding(dp(18), dp(10), dp(18), dp(12))
        background = rounded(blue, 0, 0, 0, 18, 18)

        addView(BadcatHomeLogo.create(this@MainActivity), LinearLayout.LayoutParams(
            dp(132), dp(40)
        ).apply { gravity = Gravity.CENTER_HORIZONTAL })

        // Original home hierarchy: 小说 / 漫画 / 综合 directly under the Badcat wordmark.
        val categoryMode = categoryDisplayMode()
        val typeChoices = LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(7), 0, dp(7))
        }
        val typeLabels = mutableListOf<TextView>()
        var syncSearchType: ((String) -> Unit)? = null
        fun renderTypeChoices() {
            typeLabels.forEach { label ->
                val chosen = label.tag == contentType
                label.setTextColor(if (chosen) Color.WHITE else Color.rgb(215, 230, 247))
                label.typeface = if (chosen) android.graphics.Typeface.DEFAULT_BOLD else android.graphics.Typeface.DEFAULT
                label.alpha = if (chosen) 1f else 0.78f
            }
        }
        val configuredCategories = getSharedPreferences("badcat_home_layout", MODE_PRIVATE)
            .getStringSet("home_visible_categories", setOf("小说", "漫画", "综合"))
            ?.toSet() ?: setOf("小说", "漫画", "综合")
        val availableCategories = HomeCategorySelection.visibleCategories(configuredCategories)
        if (contentType !in availableCategories) {
            contentType = HomeCategorySelection.initialSelection(contentType, availableCategories)
        }
        availableCategories.forEach { type ->
            val label = TextView(this@MainActivity).apply {
                tag = type
                text = type
                textSize = 15f
                gravity = Gravity.CENTER
                setPadding(dp(20), dp(6), dp(20), dp(6))
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    contentType = type
                    syncSearchType?.invoke(type)
                    renderTypeChoices()
                }
            }
            typeLabels += label
            typeChoices.addView(label, LinearLayout.LayoutParams(-2, dp(38)).apply { marginStart = dp(7); marginEnd = dp(7) })
        }
        if (categoryMode == "top") {
            addView(typeChoices, LinearLayout.LayoutParams(-1, dp(48)))
            renderTypeChoices()
        }

        val bar = BadcatSearchBarView(
            context = this@MainActivity,
            appearance = searchBarMode(),
            dark = darkMode,
            onSearch = { query, type ->
                contentType = type
                openSearch(query)
            },
            onTypeChanged = { contentType = it },
            homePageStyle = true,
            showHomeTypeSelector = categoryMode == "selector",
        )
        bar.setHomeTapToNavigate {
            startActivity(Intent(this@MainActivity, SourceSearchActivity::class.java).apply {
                putExtra(SourceSearchActivity.EXTRA_CONTENT_TYPE, contentType)
                putExtra(SourceSearchActivity.EXTRA_FOCUS_SEARCH, true)
            })
        }
        homeSearchBar = bar
        syncSearchType = { selected -> bar.setContentType(selected) }
        val configuredBarHeight = getSharedPreferences("badcat_home_layout", MODE_PRIVATE)
            .getInt("home_search_bar_height_dp", 40).coerceIn(34, 46)
        addView(bar, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(configuredBarHeight)
        ).apply {
            topMargin = dp(searchBarTopSpacing())
        })
    }

    private class PawShortcutMark(
        context: android.content.Context,
        private val large: Boolean = false,
    ) : View(context) {
        private val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        private val density = resources.displayMetrics.density

        override fun onDraw(canvas: android.graphics.Canvas) {
            super.onDraw(canvas)
            val cx = width / 2f
            val cy = height / 2f
            val scale = if (large) 1.22f else 1f
            val radius = 28f * density * scale
            paint.color = if (large) Color.rgb(204, 222, 250) else Color.rgb(247, 247, 250)
            canvas.drawCircle(cx, cy, radius, paint)
            paint.color = if (large) Color.rgb(164, 190, 232) else Color.rgb(226, 228, 234)
            val unit = density * scale
            canvas.drawCircle(cx - 10f * unit, cy - 10f * unit, 5.2f * unit, paint)
            canvas.drawCircle(cx, cy - 15f * unit, 5.2f * unit, paint)
            canvas.drawCircle(cx + 10f * unit, cy - 10f * unit, 5.2f * unit, paint)
            canvas.drawCircle(cx + 15f * unit, cy + 1f * unit, 4.8f * unit, paint)
            canvas.drawOval(
                cx - 12f * unit, cy - 1f * unit,
                cx + 12f * unit, cy + 17f * unit,
                paint,
            )
        }
    }

    private fun openSearch(query: String) {
        if (query.isBlank()) {
            android.widget.Toast.makeText(this, "请输入书名或作者", android.widget.Toast.LENGTH_SHORT).show()
            return
        }
        startActivity(Intent(this, SourceSearchActivity::class.java).apply {
            putExtra(SourceSearchActivity.EXTRA_INITIAL_QUERY, query)
            putExtra(SourceSearchActivity.EXTRA_CONTENT_TYPE, contentType)
        })
    }

    private fun rounded(
        color: Int, radius: Int, tl: Int = radius, tr: Int = radius, br: Int = radius, bl: Int = radius,
    ) = GradientDrawable().apply {
        setColor(color)
        cornerRadii = floatArrayOf(
            dp(tl).toFloat(), dp(tl).toFloat(), dp(tr).toFloat(), dp(tr).toFloat(),
            dp(br).toFloat(), dp(br).toFloat(), dp(bl).toFloat(), dp(bl).toFloat()
        )
    }

    private fun searchBarTopSpacing(): Int {
        val prefs = getSharedPreferences("badcat_home_layout", MODE_PRIVATE)
        val saved = prefs.getInt("home_search_top_spacing_dp", 12)
        val migrated = if (saved !in listOf(4, 12, 24)) 12 else saved
        if (migrated != saved) prefs.edit().putInt("home_search_top_spacing_dp", migrated).apply()
        return migrated
    }

    private fun searchBarMode(): String = "integrated"

    private fun categoryDisplayMode(): String =
        getSharedPreferences("badcat_home_layout", MODE_PRIVATE)
            .getString("home_category_display_mode", "top")
            ?.takeIf { it == "selector" || it == "top" } ?: "top"

    override fun onResume() {
        super.onResume()
        val selected = searchBarMode()
        val selectedSpacing = searchBarTopSpacing()
        val selectedCategoryMode = categoryDisplayMode()
        if (selectedCategoryMode != appliedCategoryMode) {
            appliedCategoryMode = selectedCategoryMode
            recreate()
            return
        }
        if (selected != appliedSearchBarMode) {
            appliedSearchBarMode = selected
            appliedSearchBarTopSpacing = selectedSpacing
            recreate()
            return
        }
        if (selectedSpacing != appliedSearchBarTopSpacing) {
            appliedSearchBarTopSpacing = selectedSpacing
            applyHomeSearchBarPosition(selectedSpacing)
        }
        val currentDark = getSharedPreferences("badcat_appearance", MODE_PRIVATE)
            .getString("appearance_mode", "light") == "dark"
        if (currentDark != darkMode) recreate()
    }

    private fun applyHomeSearchBarPosition(spacingDp: Int) {
        if (!::homeSearchBar.isInitialized) return
        val params = homeSearchBar.layoutParams as? LinearLayout.LayoutParams ?: return
        params.topMargin = dp(spacingDp)
        homeSearchBar.layoutParams = params
        homeSearchBar.requestLayout()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val mode = searchBarMode()
        val spacing = searchBarTopSpacing()
        val categoryMode = categoryDisplayMode()
        if (categoryMode != appliedCategoryMode) {
            appliedCategoryMode = categoryMode
            recreate()
            return
        }
        if (mode != appliedSearchBarMode) {
            appliedSearchBarMode = mode
            appliedSearchBarTopSpacing = spacing
            recreate()
        } else if (spacing != appliedSearchBarTopSpacing) {
            appliedSearchBarTopSpacing = spacing
            applyHomeSearchBarPosition(spacing)
        }
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
