package app.badcat.client.runtime

import android.content.Context
import android.util.AtomicFile
import app.badcat.engine.CachedChapterContent
import app.badcat.engine.ChapterContent
import app.badcat.engine.ChapterContentCache
import app.badcat.engine.ChapterImageAnchor
import app.badcat.engine.EffectiveReplaceRuleSnapshot
import app.badcat.engine.ProcessedBookContent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

private val chapterCacheMutex = Mutex()

/**
 * Private, bounded on-disk chapter cache. It retains both the parsed raw body
 * and the processed BookContent snapshot. Existing entries without the newer
 * fields remain readable and continue to serve as offline fallbacks.
 *
 * All cache instances share one process-wide lock: reading, replacing and
 * pruning entries cannot race with another reader-engine instance. AtomicFile
 * keeps a previously committed chapter intact if the process dies mid-write.
 */
class FileChapterContentCache(context: Context) : ChapterContentCache {
    private val directory = File(context.applicationContext.filesDir, CACHE_DIRECTORY).apply {
        if (!exists()) mkdirs()
    }

    override suspend fun get(
        sourceId: String,
        bookUrl: String,
        chapterUrl: String,
    ): CachedChapterContent? = withContext(Dispatchers.IO) {
        chapterCacheMutex.withLock {
            val file = AtomicFile(cacheFile(sourceId, bookUrl, chapterUrl))
            if (!file.baseFile.isFile || file.baseFile.length() > MAX_ENTRY_BYTES) {
                return@withLock null
            }
            val cached = runCatching {
                val json = JSONObject(file.openRead().bufferedReader(Charsets.UTF_8).use { it.readText() })
                CachedChapterContent(
                    content = ChapterContent(
                        title = json.optString("title"),
                        text = json.getString("text"),
                        nextPageUrl = json.optionalString("nextPageUrl"),
                        previousChapterUrl = json.optionalString("previousChapterUrl"),
                        imageAnchors = json.optJSONArray("imageAnchors").readImageAnchors(),
                        imageAnchorsComplete = json.optBoolean("imageAnchorsComplete", true),
                        bookContent = json.optJSONObject("bookContent")?.toProcessedBookContent(),
                    ),
                    savedAtEpochMillis = json.getLong("savedAt"),
                    rawContent = json.optionalString("rawContent"),
                    rawImageAnchors = json.optJSONArray("rawImageAnchors").readImageAnchors(),
                    rawImageAnchorsComplete = json.optBoolean("rawImageAnchorsComplete", true),
                )
            }.getOrNull()
            if (cached != null) file.baseFile.setLastModified(System.currentTimeMillis())
            cached
        }
    }

    override suspend fun put(
        sourceId: String,
        bookUrl: String,
        chapterUrl: String,
        value: CachedChapterContent,
    ) = withContext(Dispatchers.IO) {
        chapterCacheMutex.withLock {
            val target = AtomicFile(cacheFile(sourceId, bookUrl, chapterUrl))
            val json = JSONObject().apply {
                put("title", value.content.title)
                put("text", value.content.text)
                put("nextPageUrl", value.content.nextPageUrl ?: JSONObject.NULL)
                put("previousChapterUrl", value.content.previousChapterUrl ?: JSONObject.NULL)
                put("imageAnchors", value.content.imageAnchors.toJsonArray())
                put("imageAnchorsComplete", value.content.imageAnchorsComplete)
                put("bookContent", value.content.bookContent?.toJson() ?: JSONObject.NULL)
                put("savedAt", value.savedAtEpochMillis)
                put("rawContent", value.rawContent ?: JSONObject.NULL)
                put("rawImageAnchors", value.rawImageAnchors.toJsonArray())
                put("rawImageAnchorsComplete", value.rawImageAnchorsComplete)
            }
            val encoded = json.toString().toByteArray(Charsets.UTF_8)
            if (encoded.size > MAX_ENTRY_BYTES) return@withLock
            val output = target.startWrite()
            try {
                output.write(encoded)
                output.flush()
                target.finishWrite(output)
                prune()
            } catch (error: Exception) {
                target.failWrite(output)
                throw error
            }
        }
    }

    private fun cacheFile(sourceId: String, bookUrl: String, chapterUrl: String): File {
        val raw = "$sourceId\n$bookUrl\n$chapterUrl".toByteArray(Charsets.UTF_8)
        val digest = MessageDigest.getInstance("SHA-256").digest(raw)
            .joinToString("") { byte -> "%02x".format(byte) }
        return File(directory, "$digest.json")
    }

    /** Evict least-recently-read entries until the shared cache is within budget. */
    private fun prune() {
        val files = directory.listFiles()?.filter { it.isFile && it.extension == "json" } ?: return
        var total = files.sumOf { it.length() }
        if (total <= MAX_CACHE_BYTES) return
        files.sortedBy { it.lastModified() }.forEach { file ->
            if (total <= MAX_CACHE_BYTES) return
            val size = file.length()
            if (file.delete()) total -= size
        }
    }

    private companion object {
        const val CACHE_DIRECTORY = "legado_chapter_cache"
        const val MAX_ENTRY_BYTES = 4L * 1024 * 1024
        const val MAX_CACHE_BYTES = 64L * 1024 * 1024
    }
}

private fun JSONObject.optionalString(key: String): String? =
    if (!has(key) || isNull(key)) null else optString(key)

private fun List<ChapterImageAnchor>.toJsonArray(): JSONArray = JSONArray().apply {
    forEach { anchor ->
        put(JSONObject().apply {
            put("id", anchor.id)
            put("sourceUrl", anchor.sourceUrl ?: JSONObject.NULL)
            put("altText", anchor.altText ?: JSONObject.NULL)
            put("textOffsetUtf16", anchor.textOffsetUtf16)
            put("sourceExpression", anchor.sourceExpression ?: JSONObject.NULL)
            put("imageClickScript", anchor.imageClickScript ?: JSONObject.NULL)
        })
    }
}

private fun JSONArray?.readImageAnchors(): List<ChapterImageAnchor> {
    if (this == null) return emptyList()
    return buildList(length()) {
        for (index in 0 until length()) {
            val item = optJSONObject(index) ?: continue
            add(
                ChapterImageAnchor(
                    id = item.optString("id"),
                    sourceUrl = item.optionalString("sourceUrl"),
                    altText = item.optionalString("altText"),
                    textOffsetUtf16 = item.optInt("textOffsetUtf16", 0),
                    sourceExpression = item.optionalString("sourceExpression"),
                    imageClickScript = item.optionalString("imageClickScript"),
                ),
            )
        }
    }
}

private fun ProcessedBookContent.toJson(): JSONObject = JSONObject().apply {
    put("sameTitleRemoved", sameTitleRemoved)
    put("textList", JSONArray().apply { textList.forEach { put(it) } })
    put(
        "effectiveReplaceRules",
        effectiveReplaceRules?.let { rules ->
            JSONArray().apply {
                rules.forEach { rule ->
                    put(JSONObject().apply {
                        put("id", rule.id)
                        put("name", rule.name)
                        put("group", rule.group ?: JSONObject.NULL)
                        put("pattern", rule.pattern)
                        put("replacement", rule.replacement)
                        put("scope", rule.scope ?: JSONObject.NULL)
                        put("scopeTitle", rule.scopeTitle)
                        put("scopeSource", rule.scopeSource)
                        put("scopeContent", rule.scopeContent)
                        put("excludeScope", rule.excludeScope ?: JSONObject.NULL)
                        put("isEnabled", rule.isEnabled)
                        put("isRegex", rule.isRegex)
                        put("timeoutMillisecond", rule.timeoutMillisecond)
                        put("order", rule.order)
                    })
                }
            }
        } ?: JSONObject.NULL,
    )
    put("titleLength", titleLength)
    put("displayTitle", displayTitle ?: JSONObject.NULL)
}

private fun JSONObject.toProcessedBookContent(): ProcessedBookContent {
    val text = optJSONArray("textList")
    val rulesArray = optJSONArray("effectiveReplaceRules")
    val rules = if (rulesArray == null) {
        null
    } else {
        buildList<EffectiveReplaceRuleSnapshot>(rulesArray.length()) {
            for (index in 0 until rulesArray.length()) {
                val rule = rulesArray.optJSONObject(index) ?: continue
                add(
                    EffectiveReplaceRuleSnapshot(
                        id = rule.optLong("id"),
                        name = rule.optString("name"),
                        group = rule.optionalString("group"),
                        pattern = rule.optString("pattern"),
                        replacement = rule.optString("replacement"),
                        scope = rule.optionalString("scope"),
                        scopeTitle = rule.optBoolean("scopeTitle", false),
                        scopeSource = rule.optBoolean("scopeSource", false),
                        scopeContent = rule.optBoolean("scopeContent", true),
                        excludeScope = rule.optionalString("excludeScope"),
                        isEnabled = rule.optBoolean("isEnabled", true),
                        isRegex = rule.optBoolean("isRegex", true),
                        timeoutMillisecond = rule.optLong("timeoutMillisecond", 3000L),
                        order = rule.optInt("order", Int.MIN_VALUE),
                    ),
                )
            }
        }
    }
    return ProcessedBookContent(
        sameTitleRemoved = optBoolean("sameTitleRemoved", false),
        textList = if (text == null) emptyList() else buildList(text.length()) {
            for (index in 0 until text.length()) add(text.optString(index))
        },
        effectiveReplaceRules = rules,
        titleLength = optInt("titleLength", 0),
        displayTitle = optionalString("displayTitle"),
    )
}
