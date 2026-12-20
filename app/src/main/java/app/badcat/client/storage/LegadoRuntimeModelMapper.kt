package app.badcat.client.storage

import app.badcat.engine.BookChapter as EngineBookChapter
import app.badcat.engine.LegadoBook
import app.badcat.engine.LegadoBookChapter
import app.badcat.engine.LegadoParagraphAnchor
import app.badcat.engine.LegadoReadConfig
import app.badcat.engine.LegadoSearchBook
import app.badcat.engine.LegadoUpstreamBookSource
import app.badcat.engine.LegadoUpstreamModelJson
import app.badcat.engine.LegadoExploreRule
import app.badcat.engine.LegadoSearchRule
import app.badcat.engine.LegadoBookInfoRule
import app.badcat.engine.LegadoTocRule
import app.badcat.engine.LegadoContentRule
import app.badcat.engine.LegadoReviewRule
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookSource as RuntimeBookSource
import io.legado.app.data.entities.rule.ExploreRule
import io.legado.app.data.entities.rule.SearchRule
import io.legado.app.data.entities.rule.BookInfoRule
import io.legado.app.data.entities.rule.TocRule
import io.legado.app.data.entities.rule.ContentRule
import io.legado.app.data.entities.rule.ReviewRule
import io.legado.app.utils.GSON
import io.legado.app.data.entities.BookChapter
import io.legado.app.data.entities.SearchBook
import io.legado.app.data.entities.ReadRecord

fun Book.toLegadoBook(rawJson: String = ""): LegadoBook =
    LegadoUpstreamModelJson.withBookProjectionSnapshot(
        LegadoBook(
            bookUrl = bookUrl,
            tocUrl = tocUrl,
            origin = origin,
            originName = originName,
            name = name,
            author = author,
            kind = kind,
            customTag = customTag,
            coverUrl = coverUrl,
            customCoverUrl = customCoverUrl,
            intro = intro,
            customIntro = customIntro,
            charset = charset,
            type = type,
            group = group,
            latestChapterTitle = latestChapterTitle,
            latestChapterTime = latestChapterTime,
            lastCheckTime = lastCheckTime,
            lastCheckCount = lastCheckCount,
            totalChapterNum = totalChapterNum,
            durChapterTitle = durChapterTitle,
            durChapterIndex = durChapterIndex,
            durVolumeIndex = durVolumeIndex,
            chapterInVolumeIndex = chapterInVolumeIndex,
            durChapterPos = durChapterPos,
            durChapterTime = durChapterTime,
            wordCount = wordCount,
            canUpdate = canUpdate,
            order = order,
            originOrder = originOrder,
            variable = variable,
            readConfig = readConfig?.toLegadoReadConfig(),
            syncTime = syncTime,
            persistedCoverUrl = persistedCoverUrl,
            rawJson = rawJson,
        ),
        rawJson,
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


fun SearchBook.toLegadoSearchBook(rawJson: String = ""): LegadoSearchBook =
    LegadoUpstreamModelJson.withSearchBookProjectionSnapshot(
        LegadoSearchBook(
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
        ),
        rawJson,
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


/**
 * Converts the real pinned app-runtime BookSource to the lossless model projection.
 *
 * Runtime BookSource intentionally does not own raw JSON. Persisted edits must pass
 * the exact companion-row snapshot so unknown top-level and nested rule fields can
 * be merged back by LegadoUpstreamModelJson.
 */
fun RuntimeBookSource.toLegadoUpstreamBookSource(rawJson: String = ""): LegadoUpstreamBookSource =
    LegadoUpstreamBookSource(
        bookSourceUrl = bookSourceUrl,
        bookSourceName = bookSourceName,
        bookSourceGroup = bookSourceGroup,
        bookSourceType = bookSourceType,
        bookUrlPattern = bookUrlPattern,
        customOrder = customOrder,
        enabled = enabled,
        enabledExplore = enabledExplore,
        jsLib = jsLib,
        enabledCookieJar = enabledCookieJar,
        concurrentRate = concurrentRate,
        header = header,
        loginUrl = loginUrl,
        loginUi = loginUi,
        loginCheckJs = loginCheckJs,
        coverDecodeJs = coverDecodeJs,
        bookSourceComment = bookSourceComment,
        variableComment = variableComment,
        lastUpdateTime = lastUpdateTime,
        respondTime = respondTime,
        weight = weight,
        exploreUrl = exploreUrl,
        exploreScreen = exploreScreen,
        ruleExplore = ruleExplore?.let { GSON.fromJson(GSON.toJson(it), LegadoExploreRule::class.java) },
        searchUrl = searchUrl,
        ruleSearch = ruleSearch?.let { GSON.fromJson(GSON.toJson(it), LegadoSearchRule::class.java) },
        ruleBookInfo = ruleBookInfo?.let { GSON.fromJson(GSON.toJson(it), LegadoBookInfoRule::class.java) },
        ruleToc = ruleToc?.let { GSON.fromJson(GSON.toJson(it), LegadoTocRule::class.java) },
        ruleContent = ruleContent?.let { GSON.fromJson(GSON.toJson(it), LegadoContentRule::class.java) },
        ruleReview = ruleReview?.let { GSON.fromJson(GSON.toJson(it), LegadoReviewRule::class.java) },
        mainJs = mainJs,
        eventListener = eventListener,
        customButton = customButton,
        rawJson = rawJson,
    )

/** Materializes the pinned runtime BookSource from its typed lossless projection. */
fun LegadoUpstreamBookSource.toRuntimeBookSource(): RuntimeBookSource = RuntimeBookSource(
    bookSourceUrl = bookSourceUrl,
    bookSourceName = bookSourceName,
    bookSourceGroup = bookSourceGroup,
    bookSourceType = bookSourceType,
    bookUrlPattern = bookUrlPattern,
    customOrder = customOrder,
    enabled = enabled,
    enabledExplore = enabledExplore,
    jsLib = jsLib,
    enabledCookieJar = enabledCookieJar,
    concurrentRate = concurrentRate,
    header = header,
    loginUrl = loginUrl,
    loginUi = loginUi,
    loginCheckJs = loginCheckJs,
    coverDecodeJs = coverDecodeJs,
    bookSourceComment = bookSourceComment,
    variableComment = variableComment,
    lastUpdateTime = lastUpdateTime,
    respondTime = respondTime,
    weight = weight,
    exploreUrl = exploreUrl,
    exploreScreen = exploreScreen,
    ruleExplore = ruleExplore?.let { GSON.fromJson(GSON.toJson(it), ExploreRule::class.java) },
    searchUrl = searchUrl,
    ruleSearch = ruleSearch?.let { GSON.fromJson(GSON.toJson(it), SearchRule::class.java) },
    ruleBookInfo = ruleBookInfo?.let { GSON.fromJson(GSON.toJson(it), BookInfoRule::class.java) },
    ruleToc = ruleToc?.let { GSON.fromJson(GSON.toJson(it), TocRule::class.java) },
    ruleContent = ruleContent?.let { GSON.fromJson(GSON.toJson(it), ContentRule::class.java) },
    ruleReview = ruleReview?.let { GSON.fromJson(GSON.toJson(it), ReviewRule::class.java) },
    mainJs = mainJs,
    eventListener = eventListener,
    customButton = customButton,
)
