package app.badcat.client

import android.util.Base64
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction

internal data class ImportedReaderBookmark(
    val key: String,
    val sourceId: String,
    val bookUrl: String,
    val chapterUrl: String,
    val chapterIndex: Int?,
    val bookName: String,
    val bookAuthor: String,
    val chapterTitle: String,
    val selectedText: String,
    val note: String,
    val scrollY: Int,
    val savedAt: Long,
    val positionUtf16: Int?,
    val nativePage: Int?,
    val viewportItem: String?,
    val viewportOffset: Int,
)

internal object BookmarkBackupCodec {
    private const val MAX_IMPORT_BYTES = 5 * 1024 * 1024
    private const val MAX_IMPORT_BOOKMARKS = 10_000
    private const val BOOKMARK_BACKUP_SCHEMA = "badcat-bookmarks-v1"

    fun parse(input: InputStream): List<ImportedReaderBookmark> {
        val bytes = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            if (bytes.size() + count > MAX_IMPORT_BYTES) error("书签文件超过5 MiB限制")
            bytes.write(buffer, 0, count)
        }
        val decoder = Charsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
        val source = decoder.decode(ByteBuffer.wrap(bytes.toByteArray())).toString().removePrefix("\uFEFF")
        val root = JSONObject(source)
        if (root.optString("schema") != BOOKMARK_BACKUP_SCHEMA) error("不支持的书签备份版本")
        val records = root.optJSONArray("bookmarks") ?: error("书签列表缺失")
        if (records.length() > MAX_IMPORT_BOOKMARKS) error("书签数量超过限制")
        val seen = HashSet<String>(records.length())
        return (0 until records.length()).map { index ->
            val json = records.optJSONObject(index) ?: error("第 ${index + 1} 条书签不是对象")
            fun requiredString(name: String, allowBlank: Boolean = false): String {
                val value = json.opt(name)
                if (value !is String || (!allowBlank && value.isBlank())) error("第 ${index + 1} 条书签字段 $name 无效")
                return value
            }
            fun optionalString(name: String): String? {
                if (!json.has(name) || json.isNull(name)) return null
                return json.opt(name) as? String ?: error("第 ${index + 1} 条书签字段 $name 无效")
            }
            fun optionalNonNegativeInt(name: String): Int? {
                if (!json.has(name) || json.isNull(name)) return null
                val value = json.opt(name) as? Number ?: error("第 ${index + 1} 条书签字段 $name 无效")
                val longValue = value.toLong()
                if (longValue < 0 || longValue > Int.MAX_VALUE || value.toDouble() != longValue.toDouble()) {
                    error("第 ${index + 1} 条书签字段 $name 越界")
                }
                return longValue.toInt()
            }
            val key = requiredString("bookmarkKey")
            if (!key.startsWith("chapter_bookmark_")) error("第 ${index + 1} 条书签身份键无效")
            if (!seen.add(key)) error("书签备份包含重复身份键")
            val raw = key.removePrefix("chapter_bookmark_")
            val identityBytes = runCatching {
                Base64.decode(raw, Base64.URL_SAFE or Base64.NO_WRAP)
            }.getOrElse { error("第 ${index + 1} 条书签身份键编码无效") }
            val identity = Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(identityBytes)).toString().split("\n")
            if (Base64.encodeToString(identityBytes, Base64.URL_SAFE or Base64.NO_WRAP) != raw ||
                identity.size !in setOf(3, 4, 7) || identity.take(3).any { it.isBlank() }
            ) error("第 ${index + 1} 条书签身份结构无效")
            val sourceId = requiredString("sourceId")
            val bookUrl = requiredString("bookUrl")
            val chapterUrl = requiredString("chapterUrl")
            if (identity[0] != sourceId || identity[1] != bookUrl || identity[2] != chapterUrl) {
                error("第 ${index + 1} 条书签身份与来源信息不一致")
            }
            val chapterIndex = optionalNonNegativeInt("chapterIndex") ?: identity.getOrNull(3)?.toIntOrNull()
            if (identity.size >= 4) {
                val identityIndex = identity[3].toIntOrNull()
                    ?.takeIf { it >= 0 }
                    ?: error("第 ${index + 1} 条书签章节索引无效")
                if (chapterIndex != null && identityIndex != chapterIndex) error("第 ${index + 1} 条书签章节索引不一致")
            }
            val positionUtf16 = optionalNonNegativeInt("positionUtf16")
            if (identity.size == 7) {
                val selectionPosition = identity[5].toIntOrNull()
                val selectionDigest = runCatching {
                    Base64.decode(identity[6], Base64.URL_SAFE or Base64.NO_WRAP)
                }.getOrNull()
                if (identity[4] != "selection" || selectionPosition == null || selectionPosition < 0 ||
                    (positionUtf16 != null && positionUtf16 != selectionPosition) ||
                    selectionDigest == null || selectionDigest.size != 32 ||
                    Base64.encodeToString(selectionDigest, Base64.URL_SAFE or Base64.NO_WRAP) != identity[6]
                ) error("第 ${index + 1} 条选区书签身份无效")
            }
            val scrollY = optionalNonNegativeInt("scrollY") ?: error("第 ${index + 1} 条书签阅读位置缺失")
            val savedAtValue = json.opt("time") as? Number ?: error("第 ${index + 1} 条书签时间无效")
            val savedAt = savedAtValue.toLong()
            if (savedAt < 0 || savedAtValue.toDouble() != savedAt.toDouble()) error("第 ${index + 1} 条书签时间越界")
            val viewportOffset = optionalNonNegativeInt("viewportOffset") ?: 0
            ImportedReaderBookmark(
                key = key,
                sourceId = sourceId,
                bookUrl = bookUrl,
                chapterUrl = chapterUrl,
                chapterIndex = chapterIndex,
                bookName = requiredString("bookName"),
                bookAuthor = optionalString("bookAuthor").orEmpty(),
                chapterTitle = requiredString("chapterName"),
                selectedText = requiredString("bookText", allowBlank = true),
                note = requiredString("content", allowBlank = true),
                scrollY = scrollY,
                savedAt = savedAt,
                positionUtf16 = positionUtf16,
                nativePage = optionalNonNegativeInt("nativePage"),
                viewportItem = optionalString("viewportItem"),
                viewportOffset = viewportOffset,
            )
        }
    }


}
