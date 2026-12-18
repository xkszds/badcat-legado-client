package app.badcat.client.storage

import app.badcat.engine.BookChapter as EngineBookChapter
import app.badcat.engine.LegadoBook
import app.badcat.engine.LegadoBookChapter
import app.badcat.engine.LegadoParagraphAnchor
import app.badcat.engine.LegadoReadConfig
import app.badcat.engine.LegadoSearchBook
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import io.legado.app.data.entities.SearchBook
import io.legado.app.data.entities.ReadRecord

fun Book.toLegadoBook(rawJson: String = ""): LegadoBook = LegadoBook(
    bookUrl = bookUrl, tocUrl = tocUrl, origin = origin, originName = originName,
    name = name, author = author, kind = kind, customTag = customTag,
    coverUrl = coverUrl, customCoverUrl = customCoverUrl, intro = intro,
    customIntro = customIntro, charset = charset, type = type, group = group,
    latestChapterTitle = latestChapterTitle, latestChapterTime = latestChapterTime,
    lastCheckTime = lastCheckTime, lastCheckCount = lastCheckCount,
    totalChapterNum = totalChapterNum, durChapterTitle = durChapterTitle,
    durChapterIndex = durChapterIndex, durVolumeIndex = durVolumeIndex,
    chapterInVolumeIndex = chapterInVolumeIndex, durChapterPos = durChapterPos,
    durChapterTime = durChapterTime, wordCount = wordCount, canUpdate = canUpdate,
    order = order, originOrder = originOrder, variable = variable,
    readConfig = readConfig?.toLegadoReadConfig(), syncTime = syncTime,
    persistedCoverUrl = persistedCoverUrl, rawJson = rawJson,
)

fun LegadoBook.toRuntimeBook(): Book = Book(
    bookUrl = bookUrl, tocUrl = tocUrl, origin = origin, originName = originName,
    name = name, author = author, kind = kind, customTag = customTag,
    coverUrl = coverUrl, customCoverUrl = customCoverUrl, intro = intro,
    customIntro = customIntro, charset = charset, type = type, group = group,
    latestChapterTitle = latestChapterTitle, latestChapterTime = latestChapterTime,
    lastCheckTime = lastCheckTime, lastCheckCount = lastCheckCount,
    totalChapterNum = totalChapterNum, durChapterTitle = durChapterTitle,
    durChapterIndex = durChapterIndex, durVolumeIndex = durVolumeIndex,
    chapterInVolumeIndex = chapterInVolumeIndex, durChapterPos = durChapterPos,
    durChapterTime = durChapterTime, wordCount = wordCount, canUpdate = canUpdate,
    order = order, originOrder = originOrder, variable = variable,
    readConfig = readConfig?.toRuntimeReadConfig(), syncTime = syncTime,
    persistedCoverUrl = persistedCoverUrl,
)

fun BookChapter.toLegadoBookChapter(rawJson: String = ""): LegadoBookChapter =
    LegadoBookChapter(
        url = url, title = title, isVolume = isVolume, baseUrl = baseUrl,
        bookUrl = bookUrl, index = index, isVip = isVip, isPay = isPay,
        resourceUrl = resourceUrl, tag = tag, wordCount = wordCount, start = start,
        end = end, startFragmentId = startFragmentId, endFragmentId = endFragmentId,
        variable = variable, imgUrl = imgUrl, rawJson = rawJson,
    )

fun BookChapter.toEngineBookChapter(): EngineBookChapter = EngineBookChapter(
    index = index,
    title = title,
    url = url,
    isVolume = isVolume,
    isVip = isVip,
    isPay = isPay,
    tag = tag,
    wordCount = wordCount,
    bookUrl = bookUrl,
    baseUrl = baseUrl,
)

fun LegadoBookChapter.toRuntimeBookChapter(): BookChapter = BookChapter(
    url = url, title = title, isVolume = isVolume, baseUrl = baseUrl,
    bookUrl = bookUrl, index = index, isVip = isVip, isPay = isPay,
    resourceUrl = resourceUrl, tag = tag, wordCount = wordCount, start = start,
    end = end, startFragmentId = startFragmentId, endFragmentId = endFragmentId,
    variable = variable, imgUrl = imgUrl,
)

private fun Book.ReadConfig.toLegadoReadConfig() = LegadoReadConfig(
    reverseToc = reverseToc, reverseTocDisplay = reverseTocDisplay,
    tocExpanded = tocExpanded, pageAnim = pageAnim, reSegment = reSegment,
    imageStyle = imageStyle, useReplaceRule = useReplaceRule, delTag = delTag,
    ttsEngine = ttsEngine, splitLongChapter = splitLongChapter,
    readSimulating = readSimulating, startDate = startDate, startChapter = startChapter,
    dailyChapters = dailyChapters, openCredits = openCredits, closeCredits = closeCredits,
    playMode = playMode, playSpeed = playSpeed, useGlobalAudioSkip = useGlobalAudioSkip,
    manualReplaceRuleIds = manualReplaceRuleIds,
    paragraphAnchor = paragraphAnchor?.let {
        LegadoParagraphAnchor(it.chapterUrl, it.itemId, it.chapterPosition)
    },
)

private fun LegadoReadConfig.toRuntimeReadConfig() = Book.ReadConfig(
    reverseToc = reverseToc, reverseTocDisplay = reverseTocDisplay,
    tocExpanded = tocExpanded, pageAnim = pageAnim, reSegment = reSegment,
    imageStyle = imageStyle, useReplaceRule = useReplaceRule, delTag = delTag,
    ttsEngine = ttsEngine, splitLongChapter = splitLongChapter,
    readSimulating = readSimulating, startDate = startDate, startChapter = startChapter,
    dailyChapters = dailyChapters, openCredits = openCredits, closeCredits = closeCredits,
    playMode = playMode, playSpeed = playSpeed, useGlobalAudioSkip = useGlobalAudioSkip,
    manualReplaceRuleIds = manualReplaceRuleIds,
    paragraphAnchor = paragraphAnchor?.let {
        Book.ParagraphAnchor(it.chapterUrl, it.itemId, it.chapterPosition)
    },
)


fun SearchBook.toLegadoSearchBook(rawJson: String = ""): LegadoSearchBook = LegadoSearchBook(
    bookUrl = bookUrl,
    origin = origin,
    originName = originName,
    type = type,
    name = name,
    author = author,
    kind = kind,
    coverUrl = coverUrl,
    intro = intro,
    wordCount = wordCount,
    latestChapterTitle = latestChapterTitle,
    tocUrl = tocUrl,
    time = time,
    variable = variable,
    originOrder = originOrder,
    chapterWordCountText = chapterWordCountText,
    chapterWordCount = chapterWordCount,
    respondTime = respondTime,
    rawJson = rawJson,
)

fun LegadoSearchBook.toRuntimeSearchBook(): SearchBook = SearchBook(
    bookUrl = bookUrl,
    origin = origin,
    originName = originName,
    type = type,
    name = name,
    author = author,
    kind = kind,
    coverUrl = coverUrl,
    intro = intro,
    wordCount = wordCount,
    latestChapterTitle = latestChapterTitle,
    tocUrl = tocUrl,
    time = time,
    variable = variable,
    originOrder = originOrder,
    chapterWordCountText = chapterWordCountText,
    chapterWordCount = chapterWordCount,
    respondTime = respondTime,
)


fun ReadRecord.toLegadoReadRecordEntity(rawJson: String): LegadoReadRecordEntity =
    LegadoReadRecordEntity(
        deviceId = deviceId, bookName = bookName, author = author, readTime = readTime,
        lastRead = lastRead, lastChapterTitle = lastChapterTitle,
        lastChapterIndex = lastChapterIndex, lastChapterPos = lastChapterPos,
        coverUrl = coverUrl, resolvedAuthor = resolvedAuthor,
        displayBookName = displayBookName, displayAuthor = displayAuthor,
        metadataEditedAt = metadataEditedAt, rawJson = rawJson,
    )

fun LegadoReadRecordEntity.toRuntimeReadRecord(): ReadRecord = ReadRecord(
    deviceId = deviceId, bookName = bookName, author = author, readTime = readTime,
    lastRead = lastRead, lastChapterTitle = lastChapterTitle,
    lastChapterIndex = lastChapterIndex, lastChapterPos = lastChapterPos,
    coverUrl = coverUrl, resolvedAuthor = resolvedAuthor,
    displayBookName = displayBookName, displayAuthor = displayAuthor,
    metadataEditedAt = metadataEditedAt,
)
