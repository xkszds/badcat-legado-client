package app.badcat.client

import com.google.gson.Gson

/** Persisted bar/more selection-menu contract aligned with pinned Legado. */
internal data class ReaderTextSelectMenuConfig(
    val bar: List<String> = emptyList(),
    val more: List<String> = emptyList(),
) {
    fun normalized(knownKeys: List<String> = ALL_KEYS): ReaderTextSelectMenuConfig {
        val known = knownKeys.toHashSet()
        val seen = LinkedHashSet<String>()
        val normalizedBar = bar.filterTo(ArrayList()) { it in known && seen.add(it) }
        val normalizedMore = more.filterTo(ArrayList()) { it in known && seen.add(it) }
        knownKeys.filterTo(normalizedMore) { seen.add(it) }
        return ReaderTextSelectMenuConfig(normalizedBar, normalizedMore)
    }

    fun <T> partitionItems(
        builtInItems: Map<String, T>,
        processTextItems: List<T>,
        allItems: List<T>,
    ): ReaderTextSelectMenuPartition<T> {
        val normalized = normalized()
        val placed = LinkedHashSet<T>()
        val barItems = ArrayList<T>()
        val moreItems = ArrayList<T>()
        fun addItems(key: String, target: MutableList<T>) {
            val items = if (key == KEY_PROCESS_TEXT) processTextItems else listOfNotNull(builtInItems[key])
            items.filterTo(target) { placed.add(it) }
        }
        normalized.bar.forEach { addItems(it, barItems) }
        normalized.more.forEach { addItems(it, moreItems) }
        allItems.filterTo(moreItems) { placed.add(it) }
        return ReaderTextSelectMenuPartition(barItems, moreItems)
    }

    fun toJson(): String = GSON.toJson(this)

    companion object {
        const val KEY_REPLACE = "replace"
        const val KEY_COPY = "copy"
        const val KEY_BOOKMARK = "bookmark"
        const val KEY_HIGHLIGHT = "highlight"
        const val KEY_ALOUD = "aloud"
        const val KEY_ALOUD_FROM_HERE = "aloudFromHere"
        const val KEY_DICT = "dict"
        const val KEY_SEARCH = "search"
        const val KEY_BROWSER = "browser"
        const val KEY_SHARE = "share"
        const val KEY_PROCESS_TEXT = "processText"

        val ALL_KEYS = listOf(
            KEY_REPLACE, KEY_COPY, KEY_BOOKMARK, KEY_HIGHLIGHT, KEY_ALOUD,
            KEY_ALOUD_FROM_HERE, KEY_DICT, KEY_SEARCH, KEY_BROWSER, KEY_SHARE, KEY_PROCESS_TEXT,
        )
        val DEFAULT_BAR = listOf(
            KEY_REPLACE, KEY_COPY, KEY_BOOKMARK, KEY_HIGHLIGHT, KEY_ALOUD, KEY_ALOUD_FROM_HERE,
        )
        val DEFAULT_MORE = listOf(KEY_DICT, KEY_SEARCH, KEY_BROWSER, KEY_SHARE, KEY_PROCESS_TEXT)

        private val GSON = Gson()

        fun default() = ReaderTextSelectMenuConfig(DEFAULT_BAR, DEFAULT_MORE)

        fun fromJson(json: String?): ReaderTextSelectMenuConfig {
            if (json.isNullOrBlank()) return default()
            val parsed = runCatching {
                GSON.fromJson(json, ReaderTextSelectMenuConfig::class.java)
            }.getOrNull() ?: return default()
            return ReaderTextSelectMenuConfig(parsed.bar.orEmpty(), parsed.more.orEmpty())
        }

        fun migrateFrom(expandTextMenu: Boolean): ReaderTextSelectMenuConfig {
            return if (expandTextMenu) ReaderTextSelectMenuConfig(ALL_KEYS, emptyList()) else default()
        }

        fun titleFor(key: String): String = when (key) {
            KEY_REPLACE -> "创建替换规则"
            KEY_COPY -> "复制"
            KEY_BOOKMARK -> "保存选中文字书签"
            KEY_HIGHLIGHT -> "高亮/取消高亮"
            KEY_ALOUD -> "朗读选中文字"
            KEY_ALOUD_FROM_HERE -> "从此处开始朗读"
            KEY_DICT -> "词典查询"
            KEY_SEARCH -> "本书内搜索"
            KEY_BROWSER -> "浏览器搜索"
            KEY_SHARE -> "分享"
            KEY_PROCESS_TEXT -> "其他应用处理"
            else -> key
        }
    }
}

internal data class ReaderTextSelectMenuPartition<T>(
    val bar: List<T>,
    val more: List<T>,
)
