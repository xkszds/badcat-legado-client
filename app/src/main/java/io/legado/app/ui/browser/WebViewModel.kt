package io.legado.app.ui.browser

import android.app.Application
import android.content.Intent
import android.util.Base64
import android.webkit.URLUtil
import android.webkit.WebView
import io.legado.app.base.BaseViewModel
import io.legado.app.constant.AppConst
import io.legado.app.constant.AppConst.imagePathKey
import io.legado.app.constant.SourceType
import io.legado.app.data.appDb
import io.legado.app.exception.NoStackTraceException
import io.legado.app.help.http.newCallResponseBody
import io.legado.app.help.http.okHttpClient
import io.legado.app.help.source.SourceHelp
import io.legado.app.help.source.SourceVerificationHelp
import io.legado.app.model.analyzeRule.AnalyzeUrl
import io.legado.app.utils.ACache
import io.legado.app.utils.FileDoc
import io.legado.app.utils.createFileIfNotExist
import io.legado.app.utils.openOutputStream
import io.legado.app.utils.printOnDebug
import io.legado.app.utils.toastOnUi
import org.apache.commons.text.StringEscapeUtils
import java.util.Date
import io.legado.app.data.entities.BaseSource
import io.legado.app.help.webView.WebJsExtensions.Companion.JS_INJECTION2
import app.badcat.engine.BadcatWapBridgeProtocol
import app.badcat.engine.BadcatWapNavigationContext
import app.badcat.engine.BadcatWapNavigationContextTracker
import app.badcat.engine.EngineResult
import app.badcat.client.runtime.BadcatWapSearchBundleStore
import app.badcat.client.runtime.BadcatPpRuleCatalogStore
import app.badcat.client.runtime.BadcatWapGeneratedRuleStore
import app.badcat.client.runtime.BadcatWapPageSessionRegistry
import app.badcat.client.runtime.BadcatWapChapterUrlPolicy
import app.badcat.engine.BadcatPpRuleEvaluator
import app.badcat.engine.BadcatWapPageParser
import app.badcat.engine.BadcatWapDynamicContent
import app.badcat.engine.BadcatWapRuleCandidateAnalyzer
import app.badcat.engine.SourceDocument
import app.badcat.engine.CssChapterContentParser
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

class WebViewModel(application: Application) : BaseViewModel(application) {
    var source: BaseSource? = null
    var intent: Intent? = null
    var baseUrl: String = ""
    var html: String? = null
    var localHtml: Boolean = false
    val headerMap: HashMap<String, String> = hashMapOf()
    var sourceVerificationEnable: Boolean = false
    var refetchAfterSuccess: Boolean = true
    var verificationResultKey: String? = null
    var sourceName: String = ""
    var sourceOrigin: String = ""
    var sourceType = SourceType.book

    private var badcatWapNavigationTracker: BadcatWapNavigationContextTracker? = null
    var badcatWapSearchScript: String? = null
        private set

    fun parseBadcatWapPage(
        url: String,
        html: String,
        fallbackBookName: String,
        onParsed: (app.badcat.engine.BadcatWapPageSnapshot) -> Unit,
        onFailure: () -> Unit = {},
        fallbackAuthor: String? = null,
        cancellationJob: Job? = null,
        jsonPayloads: List<String> = emptyList(),
    ) {
        execute {
            val parseContext = currentCoroutineContext().let { activeContext ->
                cancellationJob?.let { activeContext + it } ?: activeContext
            }
            parseContext.ensureActive()
            if (html.length > BadcatWapPageParser.MAX_DOCUMENT_CHARS) {
                throw NoStackTraceException("Badcat WAP page exceeds the parser size limit")
            }
            val catalog = when (val result = BadcatPpRuleCatalogStore.load(context)) {
                is EngineResult.Failure -> throw NoStackTraceException(result.message)
                is EngineResult.Success -> result.value
            }
            val document = SourceDocument(url, html)
            val pageJsonPayloads = (jsonPayloads + listOfNotNull(
                BadcatWapDynamicContent.extractJsonPayloadFromDocument(url, html),
            )).takeLast(BadcatWapDynamicContent.MAX_JSON_PAYLOADS)
            val staticConfig = when (val result = catalog.selectForUrl(url, parseContext)) {
                is EngineResult.Failure -> throw NoStackTraceException(result.message)
                is EngineResult.Success -> result.value
            }
            if (staticConfig != null && staticConfig.dataTypeValue != 0) {
                throw NoStackTraceException("The selected Host rule is not a novel PPRule")
            }
            val host = app.badcat.engine.BadcatWapRuleCandidateAnalyzer.normalizedHost(url)
                ?: throw NoStackTraceException("Detail URL has no safe HTTP(S) Host")
            val baseConfig = staticConfig ?: app.badcat.engine.BadcatPpConfigItem(host = host)
            var identityConfig = baseConfig
            val identityFields = app.badcat.engine.BadcatWapRuleCandidateAnalyzer.IdentityField.values()
            for (field in identityFields) {
                parseContext.ensureActive()
                val configuredRule = if (field == app.badcat.engine.BadcatWapRuleCandidateAnalyzer.IdentityField.BOOK_NAME) {
                    baseConfig.bookNameRule
                } else baseConfig.authorRule
                if (configuredRule != null) {
                    val configuredValue = BadcatPpRuleEvaluator.extractScalar(
                        document, configuredRule, parseContext,
                    )
                    if (configuredValue is EngineResult.Success && !configuredValue.value.isNullOrBlank()) continue
                }
                var generatedRule = when (val result = BadcatWapGeneratedRuleStore.loadVerifiedIdentityRule(
                    context, url, field,
                )) {
                    is EngineResult.Failure -> throw NoStackTraceException(result.message)
                    is EngineResult.Success -> result.value
                }
                if (generatedRule == null) {
                    generatedRule = when (val result = BadcatWapGeneratedRuleStore.observeIdentitySample(
                        context, document, field, parseContext,
                    )) {
                        is EngineResult.Failure -> throw NoStackTraceException(result.message)
                        is EngineResult.Success -> result.value
                    }
                } else {
                    val generatedValue = BadcatPpRuleEvaluator.extractScalar(
                        document, generatedRule, parseContext,
                    )
                    if (generatedValue !is EngineResult.Success ||
                        !app.badcat.engine.BadcatWapRuleCandidateAnalyzer.isPlausibleIdentityValue(
                            field, generatedValue.value,
                        )
                    ) {
                        BadcatWapGeneratedRuleStore.invalidateVerifiedIdentityRule(context, url, field)
                        generatedRule = null
                    }
                }
                if (generatedRule != null) {
                    identityConfig = if (field == app.badcat.engine.BadcatWapRuleCandidateAnalyzer.IdentityField.BOOK_NAME) {
                        identityConfig.copy(bookNameRule = generatedRule)
                    } else identityConfig.copy(authorRule = generatedRule)
                }
            }
            val initial = when (val parsed = BadcatWapPageParser.parsePage(
                document, identityConfig, fallbackBookName, parseContext, fallbackAuthor,
            )) {
                is EngineResult.Failure -> throw NoStackTraceException(parsed.message)
                is EngineResult.Success -> parsed.value
            }
            if (initial.chapters.isNotEmpty()) {
                initial
            } else {
                val jsonSnapshot = if (pageJsonPayloads.isNotEmpty()) {
                    (BadcatWapDynamicContent.extractJsonNovelToc(url, pageJsonPayloads, fallbackBookName) as? EngineResult.Success)?.value
                } else null
                if (jsonSnapshot != null) {
                    jsonSnapshot
                } else {
                var generatedTocRule = when (val result = BadcatWapGeneratedRuleStore.loadVerifiedTocRule(context, url)) {
                    is EngineResult.Failure -> throw NoStackTraceException(result.message)
                    is EngineResult.Success -> result.value
                }
                var generatedSnapshot: app.badcat.engine.BadcatWapPageSnapshot? = null
                if (generatedTocRule != null) {
                    generatedSnapshot = when (val parsed = BadcatWapPageParser.parsePage(
                        document,
                        identityConfig.copy(listRule = generatedTocRule),
                        fallbackBookName,
                        parseContext,
                        fallbackAuthor,
                    )) {
                        is EngineResult.Failure -> null
                        is EngineResult.Success -> parsed.value.takeIf { it.chapters.isNotEmpty() }
                    }
                    if (generatedSnapshot == null) {
                        BadcatWapGeneratedRuleStore.invalidateVerifiedTocRule(context, url)
                        generatedTocRule = null
                    }
                }
                if (generatedTocRule == null) {
                    generatedTocRule = when (val result = BadcatWapGeneratedRuleStore.observeDetailSample(
                        context, document, parseContext,
                    )) {
                        is EngineResult.Failure -> throw NoStackTraceException(result.message)
                        is EngineResult.Success -> result.value
                    }
                }
                if (generatedSnapshot != null) {
                    generatedSnapshot
                } else if (generatedTocRule == null || generatedTocRule.pageRule == baseConfig.listRule?.pageRule) {
                    initial
                } else {
                    when (val parsed = BadcatWapPageParser.parsePage(
                        document,
                        identityConfig.copy(listRule = generatedTocRule),
                        fallbackBookName,
                        parseContext,
                        fallbackAuthor,
                    )) {
                        is EngineResult.Failure -> throw NoStackTraceException(parsed.message)
                        is EngineResult.Success -> parsed.value
                    }
                }
                }
            }
        }.onSuccess { snapshot ->
            if (cancellationJob?.isActive == false) return@onSuccess
            BadcatWapPageSessionRegistry.put(snapshot)
            if (cancellationJob?.isActive != false) onParsed(snapshot)
        }.onError {
            if (cancellationJob?.isActive != false) onFailure()
            it.printOnDebug()
        }
    }


    fun inspectBadcatWapStandaloneChapter(url: String, html: String, onResult: (Boolean) -> Unit) {
        execute {
            html.length <= BadcatWapPageParser.MAX_DOCUMENT_CHARS &&
                BadcatWapRuleCandidateAnalyzer.isStandaloneChapterDocument(SourceDocument(url, html))
        }.onSuccess { recognized ->
            // execute { } runs on Dispatchers.IO; UI-facing WebView callbacks belong on Main.
            onResult(recognized)
        }.onError {
            onResult(false)
            it.printOnDebug()
        }
    }

    fun parseBadcatWapChapter(
        detailUrl: String,
        chapterUrl: String,
        html: String,
        onParsed: (app.badcat.engine.ChapterContent) -> Unit,
        onFailure: () -> Unit = {},
        pageUrl: String = chapterUrl,
        cancellationJob: Job? = null,
        allowStandaloneChapter: Boolean = false,
        fallbackChapterTitle: String? = null,
        fallbackBookName: String? = null,
        fallbackAuthor: String? = null,
        standaloneDocumentRecognized: Boolean = false,
        jsonPayloads: List<String> = emptyList(),
        dynamicSnapshots: List<String> = emptyList(),
    ) {
        execute {
            val parseContext = currentCoroutineContext().let { activeContext ->
                cancellationJob?.let { activeContext + it } ?: activeContext
            }
            parseContext.ensureActive()
            if (html.length > BadcatWapPageParser.MAX_DOCUMENT_CHARS) throw NoStackTraceException("Badcat WAP chapter document exceeds the parser size limit")
            if (!BadcatWapChapterUrlPolicy.isSameOriginPage(pageUrl, chapterUrl)) {
                throw NoStackTraceException("WAP chapter document must remain on the selected chapter origin")
            }
            val document = SourceDocument(pageUrl, html)
            val pageJsonPayloads = (jsonPayloads + listOfNotNull(
                BadcatWapDynamicContent.extractJsonPayloadFromDocument(pageUrl, html),
            )).takeLast(BadcatWapDynamicContent.MAX_JSON_PAYLOADS)
            val snapshot = BadcatWapPageSessionRegistry.get(detailUrl)
            val chapterFromToc = snapshot?.chapters?.singleOrNull { it.url == chapterUrl }
            if (pageUrl != chapterUrl && chapterFromToc != null) {
                val actualTitle = BadcatWapDynamicContent.normalizePageTitle(
                    BadcatWapPageParser.inferStandaloneChapterTitle(document, fallbackChapterTitle),
                )
                val expectedTitle = BadcatWapDynamicContent.normalizePageTitle(chapterFromToc.title)
                if (actualTitle != "网页章节" && actualTitle != expectedTitle) {
                    throw NoStackTraceException("Same-chapter pagination changed chapter identity")
                }
            }
            val standalone = chapterFromToc == null && allowStandaloneChapter &&
                detailUrl == chapterUrl &&
                (BadcatWapRuleCandidateAnalyzer.isExplicitChapterUrl(chapterUrl) || standaloneDocumentRecognized)
            if (chapterFromToc == null && !standalone) {
                throw NoStackTraceException(
                    if (snapshot == null) "Badcat WAP detail session expired"
                    else "Chapter URL is not present in the selected Badcat TOC"
                )
            }
            val catalog = when (val result = BadcatPpRuleCatalogStore.load(context)) {
                is EngineResult.Failure -> throw NoStackTraceException(result.message)
                is EngineResult.Success -> result.value
            }
            val staticConfig = when (val result = catalog.selectForUrl(pageUrl, parseContext)) {
                is EngineResult.Failure -> throw NoStackTraceException(result.message)
                is EngineResult.Success -> result.value
            }
            if (staticConfig != null && staticConfig.dataTypeValue != 0) {
                throw NoStackTraceException("The selected Host rule is not a novel PPRule")
            }
            val host = app.badcat.engine.BadcatWapRuleCandidateAnalyzer.normalizedHost(pageUrl)
                ?: throw NoStackTraceException("Chapter URL has no safe HTTP(S) Host")
            val baseConfig = staticConfig ?: app.badcat.engine.BadcatPpConfigItem(host = host)
            val staticRule = staticConfig?.contentRule
            val staticFragment = staticRule?.let { rule ->
                BadcatWapPageParser.extractSafeNovelContentHtml(
                    document, baseConfig.copy(contentRule = rule), parseContext,
                )
            }
            val dynamicRule = staticConfig?.contentRule ?: when (
                val result = BadcatWapGeneratedRuleStore.loadVerifiedContentRule(context, pageUrl)
            ) {
                is EngineResult.Failure -> throw NoStackTraceException(result.message)
                is EngineResult.Success -> result.value
            }
            val dynamicFragments = if (dynamicRule != null) {
                dynamicSnapshots.take(8).mapNotNull { snapshot ->
                    if (snapshot.length > BadcatWapPageParser.MAX_DOCUMENT_CHARS) null
                    else (BadcatWapPageParser.extractSafeNovelContentHtml(
                        SourceDocument(pageUrl, snapshot), baseConfig.copy(contentRule = dynamicRule), parseContext,
                    ) as? EngineResult.Success)?.value
                }
            } else emptyList()
            val dynamicFragment = if (dynamicFragments.isNotEmpty()) {
                BadcatWapDynamicContent.mergeSafeNovelFragments(pageUrl, dynamicFragments)
            } else null
            if (dynamicFragment is EngineResult.Failure && dynamicFragment.code == app.badcat.engine.EngineErrorCode.UNSUPPORTED_RULE) {
                throw NoStackTraceException(dynamicFragment.message)
            }
            val jsonFragment = if (staticFragment !is EngineResult.Success && dynamicFragment !is EngineResult.Success && pageJsonPayloads.isNotEmpty()) {
                BadcatWapDynamicContent.extractJsonNovelContentHtml(pageUrl, pageJsonPayloads)
            } else null
            val fragment = when {
                dynamicFragment is EngineResult.Success -> dynamicFragment.value
                staticFragment is EngineResult.Success -> staticFragment.value
                jsonFragment is EngineResult.Success -> jsonFragment.value
                else -> {
                var storedRule = dynamicRule
                var storedRuleValidationAccepted: Boolean? = null
                var storedFragment = storedRule?.let { rule ->
                    val stillSafe = when (val validation = BadcatWapRuleCandidateAnalyzer.validateCurrentContentCandidate(
                        document, rule, parseContext,
                    )) {
                        is EngineResult.Failure -> throw NoStackTraceException(validation.message)
                        is EngineResult.Success -> validation.value
                    }
                    storedRuleValidationAccepted = stillSafe
                    if (stillSafe) {
                        BadcatWapPageParser.extractSafeNovelContentHtml(
                            document, baseConfig.copy(contentRule = rule), parseContext,
                        )
                    } else {
                        null
                    }
                }
                if (storedFragment !is EngineResult.Success && storedRule != null) {
                    val extractionFailure = storedFragment as? EngineResult.Failure
                    val candidates = (BadcatWapRuleCandidateAnalyzer.discoverContentCandidates(
                        document, 5, parseContext,
                    ) as? EngineResult.Success)?.value.orEmpty()
                    val fragmentState = when (storedFragment) {
                        null -> "not-extracted"
                        is EngineResult.Success -> if (storedFragment.value == null) "empty" else "success"
                        is EngineResult.Failure -> "failure"
                    }
                    android.util.Log.w(
                        "BadcatWapRuleDiag",
                        "stored-rule-not-used url=$pageUrl xpath=${storedRule.pageRule} " +
                            "validationAccepted=$storedRuleValidationAccepted fragmentState=$fragmentState " +
                            "failureCode=${extractionFailure?.code} failureMessage=${extractionFailure?.message.orEmpty()} " +
                            "candidates=${candidates.joinToString(";") { candidate ->
                                "${candidate.xpath},text=${candidate.textLength},p=${candidate.paragraphCount},linkRatio=${candidate.linkTextRatio}"
                            }}",
                    )
                    // A missing/empty match can be a transient WebView DOM snapshot, not proof
                    // that a previously verified XPath is unsafe. Retain it until an explicit
                    // safety rejection is observed; later complete chapters may replace it
                    // only after the normal two-page verification succeeds.
                    if (extractionFailure?.code == app.badcat.engine.EngineErrorCode.UNSUPPORTED_RULE) {
                        BadcatWapGeneratedRuleStore.invalidateVerifiedContentRule(context, pageUrl)
                    }
                    storedRule = null
                    storedFragment = null
                }
                if (storedFragment is EngineResult.Success) {
                    storedFragment.value
                } else {
                    val learnedRule = when (val result = BadcatWapGeneratedRuleStore.observeChapterSample(context, document, parseContext)) {
                        is EngineResult.Failure -> throw NoStackTraceException(result.message)
                        is EngineResult.Success -> result.value
                    }
                    val fallbackRule = learnedRule
                        ?: throw NoStackTraceException(
                            (staticFragment as? EngineResult.Failure)?.message
                                ?: "No static or cross-page-verified WAP novel content rule is available for this Host",
                        )
                    when (val validation = BadcatWapRuleCandidateAnalyzer.validateCurrentContentCandidate(
                        document, fallbackRule, parseContext,
                    )) {
                        is EngineResult.Failure -> throw NoStackTraceException(validation.message)
                        is EngineResult.Success -> if (!validation.value) throw NoStackTraceException(
                            "Generated WAP novel content rule no longer matches a clean current-page body",
                        )
                    }
                    when (val result = BadcatWapPageParser.extractSafeNovelContentHtml(
                        document, baseConfig.copy(contentRule = fallbackRule), parseContext,
                    )) {
                        is EngineResult.Failure -> throw NoStackTraceException(result.message)
                        is EngineResult.Success -> result.value
                    }
                }
                }
            }
            val chapter = chapterFromToc ?: app.badcat.engine.BadcatWapChapterLink(
                index = 0,
                title = BadcatWapPageParser.inferStandaloneChapterTitle(document, fallbackChapterTitle),
                url = chapterUrl,
            )
            val parsedContent = when (val result = CssChapterContentParser().parseRenderedContent(fragment, pageUrl, chapter.title)) {
                is EngineResult.Failure -> throw NoStackTraceException(result.message)
                is EngineResult.Success -> result.value
            }
            val ruleNextPages = when (val result = BadcatWapPageParser.extractNovelNextPageUrls(document, baseConfig.copy(contentRule = dynamicRule), parseContext)) {
                is EngineResult.Failure -> emptyList()
                is EngineResult.Success -> result.value
            }
            val jsonNextPages = when (val result = BadcatWapDynamicContent.extractJsonNextPageUrls(pageUrl, pageJsonPayloads)) {
                is EngineResult.Failure -> emptyList()
                is EngineResult.Success -> result.value
            }
            val nextPageUrls = (ruleNextPages + jsonNextPages).distinct()
            val content = parsedContent.copy(
                nextPageUrl = nextPageUrls.firstOrNull(),
                nextPageUrls = nextPageUrls,
            )
            content to if (standalone) {
                app.badcat.engine.BadcatWapPageSnapshot(
                    detailUrl = detailUrl,
                    bookName = fallbackBookName?.trim()?.takeIf(String::isNotEmpty)
                        ?: BadcatWapRuleCandidateAnalyzer.inferStandaloneBookName(document)
                        ?: chapter.title,
                    author = fallbackAuthor?.trim()?.takeIf(String::isNotEmpty),
                    chapters = listOf(chapter),
                )
            } else null
        }.onSuccess { (content, standaloneSnapshot) ->
            if (cancellationJob?.isActive == false) return@onSuccess
            if (standaloneSnapshot != null) BadcatWapPageSessionRegistry.put(standaloneSnapshot)
            BadcatWapPageSessionRegistry.putChapterContent(detailUrl, chapterUrl, content)
            if (cancellationJob?.isActive != false) onParsed(content)
        }.onError {
            if (cancellationJob?.isActive != false) onFailure()
            it.printOnDebug()
        }
    }

    fun acceptBadcatWapChapterNavigation(url: String): Boolean {
        val current = badcatWapNavigationTracker?.pageContext ?: return false
        val snapshot = BadcatWapPageSessionRegistry.get(current.detailUrl) ?: return false
        if (snapshot.chapters.none { it.url == url }) return false
        return wapNavigationTracker().observeChapter(url) != null
    }

    val pendingBadcatWapBookInfo: BadcatWapBridgeProtocol.BookInfo?
        get() = badcatWapNavigationTracker?.pendingBookInfo

    val badcatWapPageContext: BadcatWapNavigationContext?
        get() = badcatWapNavigationTracker?.pageContext

    fun acceptBadcatWapBookInfo(info: BadcatWapBridgeProtocol.BookInfo) {
        wapNavigationTracker().accept(info)
    }

    fun observeBadcatWapNavigation(url: String, isRedirect: Boolean = false) {
        wapNavigationTracker().observe(url, isRedirect)
    }

    private fun wapNavigationTracker(): BadcatWapNavigationContextTracker {
        return badcatWapNavigationTracker
            ?: BadcatWapNavigationContextTracker(baseUrl).also {
                badcatWapNavigationTracker = it
            }
    }

    fun initData(
        intent: Intent,
        success: () -> Unit
    ) {
        execute {
            this@WebViewModel.intent = intent
            val url = intent.getStringExtra("url")
                ?: throw NoStackTraceException("url不能为空")
            sourceName = intent.getStringExtra("sourceName") ?: ""
            sourceOrigin = intent.getStringExtra("sourceOrigin") ?: ""
            sourceType = intent.getIntExtra("sourceType", SourceType.book)
            sourceVerificationEnable = intent.getBooleanExtra("sourceVerificationEnable", false)
            refetchAfterSuccess = intent.getBooleanExtra("refetchAfterSuccess", true)
            verificationResultKey = intent.getStringExtra("verificationResultKey")
            html = intent.getStringExtra("html")?.let{
                localHtml = true
                val headIndex = it.indexOf("<head", ignoreCase = true)
                if (headIndex >= 0) {
                    val closingHeadIndex = it.indexOf('>', startIndex = headIndex)
                    if (closingHeadIndex >= 0) {
                        val insertPos = closingHeadIndex + 1
                        StringBuilder(it).insert(insertPos, "<script>$JS_INJECTION2</script>").toString()
                    } else {
                        "<head><script>$JS_INJECTION2</script></head>$it"
                    }
                } else {
                    "<head><script>$JS_INJECTION2</script></head>$it"
                }
            }
            source = SourceHelp.getSource(sourceOrigin, sourceType)
            val analyzeUrl = AnalyzeUrl(url, source = source, coroutineContext = coroutineContext)
            baseUrl = analyzeUrl.url
            if (intent.getBooleanExtra(WebViewActivity.EXTRA_BADCAT_WAP_SEARCH, false)) {
                when (val bundle = BadcatWapSearchBundleStore.load(context)) {
                    is EngineResult.Success -> badcatWapSearchScript = bundle.value
                    is EngineResult.Failure -> throw NoStackTraceException(
                        "Badcat WAP search bundle could not be loaded: ${bundle.message}",
                    )
                }
            } else {
                badcatWapSearchScript = null
            }
            headerMap.putAll(analyzeUrl.headerMap)
            if (analyzeUrl.isPost()) {
                html = analyzeUrl.getStrResponseAwait(useWebView = false).body
            }
        }.onSuccess {
            success.invoke()
        }.onError {
            context.toastOnUi("error\n${it.localizedMessage}")
            it.printOnDebug()
        }
    }

    fun saveImage(webPic: String?, path: String) {
        webPic ?: return
        execute {
            val fileName = "${AppConst.fileNameFormat.format(Date(System.currentTimeMillis()))}.jpg"
            webData2bitmap(webPic)?.let { byteArray ->
                val fileDoc = FileDoc.fromDir(path)
                val picFile = fileDoc.createFileIfNotExist(fileName)
                picFile.openOutputStream().getOrThrow().use {
                    it.write(byteArray)
                }
            } ?: throw Throwable("NULL")
        }.onError {
            ACache.get().remove(imagePathKey)
            context.toastOnUi("保存图片失败:${it.localizedMessage}")
        }.onSuccess {
            context.toastOnUi("保存成功")
        }
    }

    private suspend fun webData2bitmap(data: String): ByteArray? {
        return if (URLUtil.isValidUrl(data)) {
            okHttpClient.newCallResponseBody {
                url(data)
            }.bytes()
        } else {
            Base64.decode(data.split(",").toTypedArray()[1], Base64.DEFAULT)
        }
    }

    fun saveVerificationResult(webView: WebView, success: () -> Unit) {
        if (!sourceVerificationEnable) {
            return success.invoke()
        }
        if (refetchAfterSuccess) {
            execute {
                val url = intent!!.getStringExtra("url")!!
                val source = SourceHelp.getSource(sourceOrigin, SourceType.book)
                if (html == null) {
                    html = AnalyzeUrl(
                        url,
                        headerMapF = headerMap,
                        source = source,
                        coroutineContext = coroutineContext
                    ).getStrResponseAwait(useWebView = false).body
                }
                SourceVerificationHelp.setResult(verificationResultKey, html ?: "", baseUrl)
            }.onSuccess {
                success.invoke()
            }
        } else {
            webView.evaluateJavascript("document.documentElement.outerHTML") {
                execute {
                    html = StringEscapeUtils.unescapeJson(it).trim('"')
                }.onSuccess {
                    SourceVerificationHelp.setResult(
                        verificationResultKey,
                        html ?: "",
                        webView.url ?: "",
                    )
                    success.invoke()
                }
            }
        }
    }

    fun disableSource(block: () -> Unit) {
        execute {
            SourceHelp.enableSource(sourceOrigin, sourceType, false)
        }.onSuccess {
            block.invoke()
        }
    }

    fun deleteSource(block: () -> Unit) {
        execute {
            SourceHelp.deleteSource(sourceOrigin, sourceType)
        }.onSuccess {
            block.invoke()
        }
    }

}
