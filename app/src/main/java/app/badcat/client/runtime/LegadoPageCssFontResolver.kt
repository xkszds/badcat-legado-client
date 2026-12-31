package app.badcat.client.runtime

import android.graphics.Typeface
import io.legado.app.model.analyzeRule.AnalyzeUrl
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer

/**
 * Resolves chapter CSS @font-face declarations before native pagination measures text.
 * Downloads use the chapter's actual Legado BookSource/Book/BookChapter context.
 */
internal object LegadoPageCssFontResolver {
    private const val MAX_FACES = 16
    private const val MAX_FONT_BYTES = 4 * 1024 * 1024
    private const val MAX_TOTAL_FONT_BYTES = 8 * 1024 * 1024
    private const val REQUEST_TIMEOUT_MILLIS = 15_000L
    private const val CACHE_TTL_MILLIS = 10 * 60 * 1000L
    private const val CACHE_CAPACITY = 32
    private val SUPPORTED_FONT_FACE_DESCRIPTORS = setOf(
        "font-family", "src", "font-weight", "font-style", "font-display",
    )
    private val SUPPORTED_FONT_DISPLAY_VALUES = setOf("auto", "block", "swap", "fallback", "optional")

    internal data class FontFace(
        val family: String,
        val weight: Int,
        val italic: Boolean,
        val urls: List<String>,
        /** Non-null only for a CSS oblique face; matched by angle, not as an italic face. */
        val obliqueAngleDegrees: Float? = null,
    )

    internal data class ResolvedTypeface(
        val typeface: Typeface,
        /** True when the selected @font-face supplies an authored oblique face. */
        val matchedObliqueFace: Boolean,
        /** Additional TextPaint shear needed when the nearest authored face angle differs. */
        val obliqueResidualSkewX: Float = 0f,
    )

    private data class CachedTypeface(val expiresAt: Long, val typeface: Typeface)

    private val cacheLock = Any()
    private val typefaceCache = object : LinkedHashMap<String, CachedTypeface>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, CachedTypeface>?): Boolean =
            size > CACHE_CAPACITY
    }

    internal fun fontFaceKey(family: String, weight: Int, italic: Boolean): String =
        family.trim().lowercase() + "|" + weight + "|" + (if (italic) "italic" else "normal")

    internal fun obliqueFontFaceKey(family: String, weight: Int, angleDegrees: Float): String {
        require(angleDegrees.isFinite() && angleDegrees in -30f..30f)
        return family.trim().lowercase() + "|" + weight + "|oblique:" + angleDegrees
    }

    private data class TypefaceCandidate(
        val key: String,
        val weight: Int,
        val italic: Boolean,
        val obliqueAngleDegrees: Float?,
    )

    internal fun selectFontFaceKey(
        keys: Iterable<String>,
        family: String,
        weight: Int,
        italic: Boolean,
    ): String? = selectFontFaceKey(keys, family, weight, italic, null)

    internal fun selectFontFaceKey(
        keys: Iterable<String>,
        family: String,
        weight: Int,
        italic: Boolean,
        obliqueAngleDegrees: Float?,
    ): String? {
        val prefix = family.trim().lowercase() + "|"
        val candidates = keys.mapNotNull { key ->
            if (!key.startsWith(prefix)) return@mapNotNull null
            val fields = key.removePrefix(prefix).split("|")
            val candidateWeight = fields.getOrNull(0)?.toIntOrNull()?.takeIf { it in 100..900 } ?: return@mapNotNull null
            val candidateStyle = fields.getOrNull(1) ?: return@mapNotNull null
            val candidateAngle = when {
                candidateStyle == "normal" || candidateStyle == "italic" -> null
                candidateStyle.startsWith("oblique:") -> candidateStyle.removePrefix("oblique:")
                    .toFloatOrNull()?.takeIf { it.isFinite() && it in -30f..30f } ?: return@mapNotNull null
                else -> return@mapNotNull null
            }
            TypefaceCandidate(key, candidateWeight, candidateStyle == "italic", candidateAngle)
        }
        val targetWeight = weight.coerceIn(100, 900)
        val styleComparator: Comparator<TypefaceCandidate> = when {
            obliqueAngleDegrees != null -> compareBy<TypefaceCandidate> {
                obliqueMatchRank(it, obliqueAngleDegrees).first
            }.thenBy {
                obliqueMatchRank(it, obliqueAngleDegrees).second
            }
            italic -> compareBy<TypefaceCandidate> {
                italicMatchRank(it).first
            }.thenBy {
                italicMatchRank(it).second
            }
            else -> compareBy<TypefaceCandidate> {
                normalMatchRank(it).first
            }.thenBy {
                normalMatchRank(it).second
            }
        }
        // CSS Fonts 4 resolves style before weight. A closer weight must never
        // outrank a face in an earlier style-matching stage.
        return candidates.minWithOrNull(
            styleComparator.thenBy { cssWeightMatchRank(it.weight, targetWeight) },
        )?.key
    }

    /**
     * CSS Fonts 4 §5.2 searches oblique faces directionally. At >= 11deg,
     * larger same-direction angles win before smaller ones; below 11deg,
     * smaller same-direction angles win before larger ones. Negative requests
     * mirror that order. If no same-direction face exists, use a normal face
     * for synthetic slant, then an italic face, and only then the opposite
     * direction. Weight matching is deliberately applied after this rank.
     */
    private fun obliqueMatchRank(candidate: TypefaceCandidate, targetAngle: Float): Pair<Int, Float> {
        val faceAngle = candidate.obliqueAngleDegrees
        if (targetAngle == 0f) {
            // 0deg belongs to the non-negative, below-11deg search branch:
            // positive oblique faces are tried from the smallest angle before
            // the synthetic normal face, then italic and negative oblique faces.
            return when {
                !candidate.italic && faceAngle == 0f -> 0 to 0f
                faceAngle != null && faceAngle > 0f -> 0 to faceAngle
                !candidate.italic && faceAngle == null -> 1 to 0f
                candidate.italic -> 2 to 0f
                else -> 3 to -(faceAngle ?: 0f)
            }
        }

        val direction = if (targetAngle > 0f) 1f else -1f
        val directedAngle = faceAngle?.times(direction)
        if (directedAngle != null && directedAngle > 0f) {
            val targetMagnitude = kotlin.math.abs(targetAngle)
            val angleRank = if (targetMagnitude >= 11f) {
                if (directedAngle >= targetMagnitude) {
                    directedAngle - targetMagnitude
                } else {
                    100f + targetMagnitude - directedAngle
                }
            } else {
                if (directedAngle <= targetMagnitude) {
                    targetMagnitude - directedAngle
                } else {
                    100f + directedAngle - targetMagnitude
                }
            }
            return 0 to angleRank
        }
        // Only the actual normal face supplies synthetic oblique. An authored
        // oblique:0deg face remains an oblique face and belongs to the
        // non-positive/opposite-direction fallback stage for nonzero requests.
        if (!candidate.italic && faceAngle == null) return 1 to 0f
        if (candidate.italic) return 2 to 0f
        return 3 to -(directedAngle ?: 0f)
    }

    /**
     * CSS Fonts 4 §5.2, font-style: normal:
     * non-negative oblique faces (ascending), normal then italic faces,
     * and finally negative oblique faces (closest to zero first).
     */
    private fun normalMatchRank(candidate: TypefaceCandidate): Pair<Int, Float> {
        val angle = candidate.obliqueAngleDegrees
        return when {
            angle != null && angle >= 0f -> 0 to angle
            !candidate.italic && angle == null -> 1 to 0f
            candidate.italic -> 2 to 0f
            angle != null -> 3 to -angle
            else -> 4 to 0f
        }
    }

    /**
     * CSS Fonts 4 §5.2, font-style: italic:
     * authored italic, oblique >=11deg ascending, oblique below 11deg
     * descending, normal, then non-positive oblique faces.
     */
    private fun italicMatchRank(candidate: TypefaceCandidate): Pair<Int, Float> {
        val angle = candidate.obliqueAngleDegrees
        return when {
            candidate.italic && angle == null -> 0 to 0f
            angle != null && angle >= 11f -> 1 to angle
            angle != null && angle > 0f -> 2 to -angle
            !candidate.italic && angle == null -> 3 to 0f
            angle != null -> 4 to -angle
            else -> 5 to 0f
        }
    }

    private fun cssWeightMatchRank(candidate: Int, target: Int): Int = when {
        target in 400..500 -> when {
            candidate in target..500 -> candidate - target
            candidate < target -> 1_000 + target - candidate
            else -> 2_000 + candidate - 500
        }
        target < 400 -> if (candidate <= target) target - candidate else 1_000 + candidate - target
        else -> if (candidate >= target) candidate - target else 1_000 + target - candidate
    }

    internal fun resolveTypeface(
        family: String,
        weight: Int,
        italic: Boolean,
        typefaces: Map<String, Typeface>,
    ): Typeface? = resolveTypefaceMatch(family, weight, italic, null, typefaces)?.typeface

    internal fun resolveTypefaceMatch(
        family: String,
        weight: Int,
        italic: Boolean,
        obliqueAngleDegrees: Float?,
        typefaces: Map<String, Typeface>,
    ): ResolvedTypeface? {
        val selectedKey = selectFontFaceKey(
            typefaces.keys, family, weight, italic, obliqueAngleDegrees,
        ) ?: return null
        val selected = typefaces[selectedKey] ?: return null
        val selectedObliqueAngle = selectedKey.substringAfterLast('|')
            .takeIf { it.startsWith("oblique:") }
            ?.removePrefix("oblique:")?.toFloatOrNull()
            ?.takeIf { it.isFinite() && it in -30f..30f }
        // Keep an authored oblique face intact even when it is selected as
        // the style fallback for normal/italic. Rebuilding it as normal/italic
        // can discard the face's own slant before Canvas draws it.
        val matchedOblique = selectedObliqueAngle != null
        val selectedIsItalic = selectedKey.substringAfterLast('|') == "italic"
        val selectedFaceWeight = selectedKey.removePrefix(family.trim().lowercase() + "|")
            .substringBefore('|').toIntOrNull()
        val resolved = if (matchedOblique) {
            // Preserve the font file's authored slant. If CSS selected the nearest
            // available face rather than an exact-angle face, apply only the remaining
            // shear so the final TextPaint transform reaches the requested angle.
            Typeface.create(
                selected,
                weight.coerceIn(100, 900),
                (selected.style and Typeface.ITALIC) != 0,
            )
        } else if (
            obliqueAngleDegrees != null && selectedIsItalic &&
            selectedFaceWeight == weight.coerceIn(100, 900)
        ) {
            // Keep an exact-weight authored italic face intact as the oblique fallback.
            selected
        } else {
            Typeface.create(
                selected,
                weight.coerceIn(100, 900),
                if (obliqueAngleDegrees != null) selectedIsItalic else italic,
            )
        }
        val residualSkew = if (obliqueAngleDegrees != null && selectedObliqueAngle != null) {
            obliqueResidualSkewX(obliqueAngleDegrees, selectedObliqueAngle)
        } else {
            0f
        }
        return ResolvedTypeface(resolved, matchedOblique, residualSkew)
    }

    internal fun obliqueResidualSkewX(requestedAngleDegrees: Float, faceAngleDegrees: Float): Float {
        require(requestedAngleDegrees.isFinite() && requestedAngleDegrees in -30f..30f)
        require(faceAngleDegrees.isFinite() && faceAngleDegrees in -30f..30f)
        val requestedSkew = -kotlin.math.tan(Math.toRadians(requestedAngleDegrees.toDouble()))
        val faceSkew = -kotlin.math.tan(Math.toRadians(faceAngleDegrees.toDouble()))
        return (requestedSkew - faceSkew).toFloat()
    }

    internal fun parseFontFaceRules(stylesheets: Iterable<String>): List<FontFace>? {
        val faces = ArrayList<FontFace>()
        for (source in stylesheets) {
            val blocks = LegadoPageExternalStylesheetResolver.findFontFaceBlocks(source) ?: return null
            for (block in blocks) {
                if (faces.size >= MAX_FACES) return null
                val (cleanBody, commentsComplete) = LegadoPageHtmlSpannedParser.stripCssComments(block.body)
                if (!commentsComplete) return null
                val declarations = parseDeclarations(cleanBody) ?: return null
                // The native Typeface bridge models only family/source/weight/style.
                // Ignoring other valid descriptors (notably unicode-range or font-stretch)
                // would apply a face outside its CSS matching conditions and corrupt metrics.
                if (declarations.keys.any { it !in SUPPORTED_FONT_FACE_DESCRIPTORS }) return null
                val fontDisplay = declarations["font-display"]?.trim()?.lowercase()
                if (fontDisplay != null && fontDisplay !in SUPPORTED_FONT_DISPLAY_VALUES) return null
                val familyValue = declarations["font-family"] ?: return null
                val family = familyValue.trim().trim('"', '\'').lowercase()
                if (family.isBlank()) return null
                val sourceValue = declarations["src"] ?: return null
                val urls = extractUrls(sourceValue)
                if (urls.isEmpty()) return null
                val weight = when (declarations["font-weight"]?.trim()?.lowercase()) {
                    null, "normal", "400" -> 400
                    "bold", "700" -> 700
                    "100" -> 100
                    "200" -> 200
                    "300" -> 300
                    "500" -> 500
                    "600" -> 600
                    "800" -> 800
                    "900" -> 900
                    else -> return null
                }
                val fontStyle = declarations["font-style"]?.trim()?.lowercase()
                val italic = fontStyle == "italic"
                val obliqueAngle = when {
                    fontStyle == null || fontStyle == "normal" || fontStyle == "italic" -> null
                    fontStyle == "oblique" -> 14f
                    fontStyle.startsWith("oblique") -> {
                        val match = Regex("""^oblique\s+([+-]?(?:[0-9]+(?:\.[0-9]+)?|\.[0-9]+)deg)$""")
                            .matchEntire(fontStyle) ?: return null
                        match.groupValues[1].removeSuffix("deg").toFloatOrNull()?.takeIf {
                            it.isFinite() && it in -30f..30f
                        } ?: return null
                    }
                    else -> return null
                }
                faces += FontFace(family, weight, italic, urls, obliqueAngle)
            }
        }
        return faces
    }

    suspend fun resolve(
        models: LegadoPageLayoutModels,
        stylesheetContents: Iterable<String>,
        isRequestCurrent: () -> Boolean,
    ): Map<String, Typeface>? {
        val faces = parseFontFaceRules(stylesheetContents) ?: return null
        if (faces.isEmpty()) return emptyMap()
        val baseUrl = models.chapter.baseUrl.ifBlank { models.chapter.url }
        if (baseUrl.isBlank()) return null
        val result = LinkedHashMap<String, Typeface>()
        var totalBytes = 0
        for (face in faces) {
            if (!isRequestCurrent()) return null
            val key = face.obliqueAngleDegrees?.let {
                obliqueFontFaceKey(face.family, face.weight, it)
            } ?: fontFaceKey(face.family, face.weight, face.italic)
            var resolved: Typeface? = null
            for (href in face.urls) {
                if (!isRequestCurrent()) return null
                val request = try {
                    AnalyzeUrl(
                        mUrl = href,
                        baseUrl = baseUrl,
                        source = models.source,
                        ruleData = models.book,
                        chapter = models.chapter,
                        readTimeout = REQUEST_TIMEOUT_MILLIS,
                        callTimeout = REQUEST_TIMEOUT_MILLIS,
                    )
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    continue
                }
                val cacheKey = models.source.bookSourceUrl + "|" + models.book.bookUrl + "|" + request.url + "|" + key
                val cached = cached(cacheKey)
                if (cached != null) {
                    resolved = cached
                    break
                }
                val bytes = try {
                    withContext(Dispatchers.IO) {
                        withTimeout(REQUEST_TIMEOUT_MILLIS) {
                            request.getResponseAwait().use { response ->
                                val body = response.body
                                if (!response.isSuccessful || body == null) {
                                    null
                                } else {
                                    val declaredLength = body.contentLength()
                                    if (declaredLength > MAX_FONT_BYTES) {
                                        null
                                    } else {
                                        body.byteStream().use { stream ->
                                            val initialCapacity = if (declaredLength in 0..MAX_FONT_BYTES) {
                                                declaredLength.toInt()
                                            } else {
                                                8 * 1024
                                            }
                                            val output = ByteArrayOutputStream(initialCapacity)
                                            val buffer = ByteArray(8 * 1024)
                                            var received = 0
                                            var tooLarge = false
                                            while (true) {
                                                val count = stream.read(buffer)
                                                if (count < 0) break
                                                received += count
                                                if (received > MAX_FONT_BYTES) {
                                                    tooLarge = true
                                                    break
                                                }
                                                output.write(buffer, 0, count)
                                            }
                                            if (tooLarge) null else output.toByteArray()
                                        }
                                    }
                                }
                            }
                        }
                    }
                } catch (_: TimeoutCancellationException) {
                    continue
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    continue
                } ?: continue
                if (!isRequestCurrent() || bytes.isEmpty()) continue
                totalBytes += bytes.size
                if (totalBytes > MAX_TOTAL_FONT_BYTES) return null
                val builtTypeface = runCatching {
                    val temporaryFont = File.createTempFile("badcat-reader-font-", ".tmp")
                    try {
                        temporaryFont.writeBytes(bytes)
                        Typeface.createFromFile(temporaryFont)
                    } finally {
                        temporaryFont.delete()
                    }
                }.getOrNull()
                    ?: continue
                resolved = builtTypeface
                store(cacheKey, builtTypeface)
                break
            }
            if (!isRequestCurrent() || resolved == null) return null
            result[key] = resolved
        }
        if (!isRequestCurrent()) return null
        return java.util.Collections.unmodifiableMap(LinkedHashMap(result))
    }

    private fun cached(key: String): Typeface? = synchronized(cacheLock) {
        val entry = typefaceCache[key] ?: return@synchronized null
        if (entry.expiresAt <= System.currentTimeMillis()) {
            typefaceCache.remove(key)
            null
        } else {
            entry.typeface
        }
    }

    private fun store(key: String, typeface: Typeface) = synchronized(cacheLock) {
        typefaceCache[key] = CachedTypeface(
            expiresAt = System.currentTimeMillis() + CACHE_TTL_MILLIS,
            typeface = typeface,
        )
    }

    private fun parseDeclarations(source: String): Map<String, String>? {
        val parts = ArrayList<String>()
        var start = 0
        var quote: Char? = null
        var escaped = false
        var depth = 0
        for (index in source.indices) {
            val char = source[index]
            if (quote != null) {
                if (escaped) escaped = false
                else when (char) {
                    '\\' -> escaped = true
                    quote -> quote = null
                }
                continue
            }
            if (char == '"' || char == '\'') quote = char
            else if (char == '(') depth++
            else if (char == ')') {
                if (depth == 0) return null
                depth--
            } else if (char == ';' && depth == 0) {
                parts += source.substring(start, index)
                start = index + 1
            }
        }
        if (quote != null || depth != 0) return null
        if (source.substring(start).isNotBlank()) parts += source.substring(start)
        val result = LinkedHashMap<String, String>()
        for (part in parts) {
            val separator = part.indexOf(':')
            if (separator <= 0) return null
            val name = part.substring(0, separator).trim().lowercase()
            val value = part.substring(separator + 1).trim()
            if (name.isBlank() || value.isBlank()) return null
            result[name] = value
        }
        return result
    }

    private fun extractUrls(source: String): List<String> {
        val pattern = Regex("""(?is)url\(\s*(?:"([^"]+)"|'([^']+)'|([^)]+?))\s*\)""")
        return pattern.findAll(source).mapNotNull { match ->
            (1..3).firstNotNullOfOrNull { match.groups[it]?.value?.trim() }
                ?.takeIf(String::isNotBlank)
        }.distinct().toList()
    }
}
