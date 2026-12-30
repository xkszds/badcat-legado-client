package io.legado.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.telephony.PhoneStateListener
import android.telephony.TelephonyManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.media.AudioFocusRequestCompat
import androidx.media.AudioManagerCompat
import androidx.media.app.NotificationCompat.MediaStyle
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import app.badcat.client.runtime.ReadAloudReaderHost
import app.badcat.client.runtime.ReadAloudReaderHostRegistry
import app.badcat.client.runtime.ReadAloudReaderSession
import app.badcat.client.runtime.ReadAloudReaderSnapshot
import app.badcat.engine.EngineResult
import io.legado.app.data.appDb
import io.legado.app.data.entities.HttpTTS
import io.legado.app.lib.dialogs.SelectItem
import io.legado.app.model.resolveReadAloudEventStartPosition
import io.legado.app.base.BaseService
import io.legado.app.constant.AppConst
import io.legado.app.constant.NotificationId
import io.legado.app.constant.EventBus
import io.legado.app.constant.PreferKey
import io.legado.app.constant.Status
import io.legado.app.help.MediaHelp
import io.legado.app.lib.permission.Permissions
import io.legado.app.lib.permission.PermissionsCompat
import io.legado.app.utils.GSON
import io.legado.app.utils.defaultSharedPreferences
import io.legado.app.utils.fromJsonObject
import io.legado.app.utils.getPrefBoolean
import io.legado.app.utils.getPrefInt
import io.legado.app.utils.getPrefString
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

internal fun shouldAcceptParagraphChapterResult(paragraphMode: Boolean, waitingForChapter: Boolean, requestedGeneration: Long, activeGeneration: Long): Boolean =
    requestedGeneration == activeGeneration && (!paragraphMode || waitingForChapter)

internal enum class ReadAloudMediaKey { PLAY, PAUSE, TOGGLE, PREVIOUS, NEXT, STOP }

/**
 * Foreground Android TTS playback over the existing Badcat reader session.
 *
 * The service owns playback/media lifecycle only. Chapter content remains owned by the
 * existing ReadingEngine and ReadAloudReaderSession; it never retains an Activity.
 */
class ReadAloudPlaybackService : BaseService(), AudioManager.OnAudioFocusChangeListener {

    private data class ResolvedReadAloudEngine(val httpTts: HttpTTS?, val systemEngineName: String?)

    companion object {
        @Volatile private var activeService: ReadAloudPlaybackService? = null
        @Volatile private var readAloudChapterIndexValue: Int = -1
        @Volatile private var readAloudChapterStartValue: Int = -1

        val readAloudChapterIndex: Int
            get() = readAloudChapterIndexValue

        val readAloudChapterStart: Int
            get() = readAloudChapterStartValue

        internal fun dispatchMediaKey(command: ReadAloudMediaKey): Boolean {
            val service = activeService ?: return false
            service.mainHandler.post {
                if (activeService === service) service.handleMediaKey(command)
            }
            return true
        }

        val isRunning: Boolean
            get() = activeService != null

        val isPlaying: Boolean
            get() = activeService?.playing == true

        val followReadAloudPosition: Boolean
            get() = activeService?.speechFollowState?.followReadAloudPosition ?: true

        fun dispatchDetachFollow(): Boolean = dispatchActiveService { it.setFollowReadAloudPosition(false) }
        fun dispatchRestoreFollow(): Boolean = dispatchActiveService { it.setFollowReadAloudPosition(true) }

        fun dispatchPause(): Boolean = dispatchActiveService { it.pausePlayback() }
        fun dispatchResume(): Boolean = dispatchActiveService { it.resumePlayback() }
        fun dispatchStop(): Boolean = dispatchActiveService { it.stopSelf() }
        fun dispatchPreviousChapter(): Boolean = dispatchActiveService { it.loadAdjacentChapter(next = false) }
        fun dispatchNextChapter(): Boolean = dispatchActiveService { it.loadAdjacentChapter(next = true) }
        fun dispatchPreviousParagraph(): Boolean = dispatchActiveService { it.seekSpeechItem(next = false) }
        fun dispatchNextParagraph(): Boolean = dispatchActiveService { it.seekSpeechItem(next = true) }
        fun dispatchCancelParagraphChapterPlayback(): Boolean = dispatchActiveService {
            it.cancelParagraphChapterPlaybackInternal()
        }

        private inline fun dispatchActiveService(crossinline command: (ReadAloudPlaybackService) -> Unit): Boolean {
            val service = activeService ?: return false
            service.mainHandler.post {
                if (activeService === service) command(service)
            }
            return true
        }

        const val ACTION_START = "io.legado.app.read_aloud.START"
        private const val ACTION_PAUSE = "io.legado.app.read_aloud.PAUSE"
        private const val ACTION_RESUME = "io.legado.app.read_aloud.RESUME"
        private const val ACTION_PREVIOUS = "io.legado.app.read_aloud.PREVIOUS"
        private const val ACTION_NEXT = "io.legado.app.read_aloud.NEXT"
        private const val ACTION_STOP = "io.legado.app.read_aloud.STOP"
        private const val ACTION_ADD_TIMER = "io.legado.app.read_aloud.ADD_TIMER"
        private const val ACTION_SET_TIMER = "io.legado.app.read_aloud.SET_TIMER"
        private const val ACTION_SET_CHAPTER_STOP = "io.legado.app.read_aloud.SET_CHAPTER_STOP"
        private const val ACTION_PARAGRAPH_PLAY = "io.legado.app.read_aloud.PARAGRAPH_PLAY"
        private const val ACTION_PARAGRAPH_CHAPTER = "io.legado.app.read_aloud.PARAGRAPH_CHAPTER"
        private const val EXTRA_SESSION_ID = "read_aloud_session_id"
        private const val EXTRA_POSITION = "read_aloud_position"
        private const val EXTRA_PARAGRAPH_ITEM_ID = "read_aloud_paragraph_item_id"

        fun start(context: Context, sessionId: Long, positionUtf16: Int = 0) {
            val intent = Intent(context, ReadAloudPlaybackService::class.java)
                .setAction(ACTION_START)
                .putExtra(EXTRA_SESSION_ID, sessionId)
                .putExtra(EXTRA_POSITION, positionUtf16)
            ContextCompat.startForegroundService(context, intent)
        }

        fun startParagraph(context: Context, sessionId: Long, positionUtf16: Int, itemId: String? = null, play: Boolean = true, preservePlaybackState: Boolean = false) {
            val intent = Intent(context, ReadAloudPlaybackService::class.java)
                .setAction(ACTION_PARAGRAPH_PLAY)
                .putExtra(EXTRA_SESSION_ID, sessionId)
                .putExtra(EXTRA_POSITION, positionUtf16)
                .putExtra(EXTRA_PARAGRAPH_ITEM_ID, itemId)
                .putExtra("play", play)
                .putExtra("preservePlaybackState", preservePlaybackState)
            ContextCompat.startForegroundService(context, intent)
        }

        fun dispatchParagraphChapter(next: Boolean): Boolean {
            val service = activeService
            if (service != null && service.paragraphMode && service.speechFollowState.followReadAloudPosition) {
                service.mainHandler.post {
                    if (activeService === service && service.paragraphMode && service.speechFollowState.followReadAloudPosition) {
                        service.loadAdjacentChapter(next)
                    }
                }
                return true
            }
            return ReadAloudReaderHostRegistry.current()?.requestVisibleChapter(next) ?: false
        }

        fun dispatchAddTimer(): Boolean = dispatchTimerCommand { it.addTimerInternal() }
        fun dispatchSetTimer(minute: Int): Boolean = dispatchTimerCommand { it.setTimerInternal(minute) }
        fun dispatchSetChapterStop(count: Int): Boolean = dispatchTimerCommand { it.setChapterStopInternal(count) }

        private inline fun dispatchTimerCommand(crossinline command: (ReadAloudPlaybackService) -> Unit): Boolean {
            val service = activeService ?: return false
            service.mainHandler.post {
                if (activeService === service) command(service)
            }
            return true
        }

    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private var readAloudPlaySubscription: AutoCloseable? = null
    private val playbackGeneration = AtomicLong()
    private val ttsInitGeneration = AtomicLong()
    private val engineConfigGeneration = AtomicLong()
    private var retainedSessionId: Long? = null
    private var readerSession: ReadAloudReaderSession? = null
    private var snapshot: ReadAloudReaderSnapshot? = null
    private var speechItems = emptyList<ParagraphSpeechItem>()
    private var speechIndex = 0
    private var speechTextOffset = 0
    private var utteranceTextStart = 0
    private var announcedParagraphId: String? = null
    private var paragraphMode = false
    private var paragraphWaitingForChapter = false
    private var paragraphChapterLoadJob: Job? = null
    private var pendingHostChapterLoad: ReadAloudReaderHost? = null
    private var tts: TextToSpeech? = null
    private var httpTts: HttpTTS? = null
    private var exoPlayer: ExoPlayer? = null
    private val httpTtsSpeechEngine by lazy { HttpTtsSpeechEngine(File(cacheDir, "httpTTS")) }
    private var httpAudioJob: Job? = null
    private var httpPrefetchJob: Job? = null
    private val httpStreamingGeneration = AtomicLong()
    private var httpStreamingFactory: HttpTtsStreamingMediaSourceFactory? = null
    private var httpStreamingJob: Job? = null
    private var httpStreamingDownloaderJob: Job? = null
    private var httpStreamingDownloaderChannel: Channel<androidx.media3.exoplayer.offline.Downloader>? = null
    private var httpStreamingProducerDone = false
    private var httpStreamingEndedWhileProducing = false
    private val activeHttpStreamingDownloader = java.util.concurrent.atomic.AtomicReference<androidx.media3.exoplayer.offline.Downloader?>()
    private var httpPrefetchGeneration = -1L
    @Volatile private var httpPrefetchThroughIndex = -1
    private var httpMediaPrepared = false
    private var httpPlayingPause = false
    private var engineConfigReady = false
    private var pendingPlaybackStart = false
    private var ttsReady = false
    @Volatile private var playing = false
    private var timerShouldRun = false
    private var timeMinute = 0
    private var timerInitialized = false
    private var chapterToStop = 0
    private val chapterStopTimer = ChapterStopTimer()
    private val speechFollowState = SpeechFollowState()
    private var httpNextChapterPrefetchJob: Job? = null
    private var httpNextChapterPrefetchGeneration = -1L
    private var sleepTimerJob: Job? = null
    private var resumeOnFocusGain = false
    private var mediaSession: MediaSessionCompat? = null
    private var focusRequest: AudioFocusRequestCompat? = null
    private var wakeLock: PowerManager.WakeLock? = null

    private var phoneStateListenerRegistered = false
    private var phonePermissionRequestPending = false
    private val callPausePolicy = ReadAloudCallPausePolicy()
    private val phoneStateListener = @Suppress("OVERRIDE_DEPRECATION") object : PhoneStateListener() {
        override fun onCallStateChanged(state: Int, phoneNumber: String?) {
            super.onCallStateChanged(state, phoneNumber)
            when (callPausePolicy.onCallState(state, playing)) {
                ReadAloudCallAction.PAUSE -> pausePlayback()
                ReadAloudCallAction.RESUME -> resumePlayback()
                ReadAloudCallAction.NONE -> Unit
            }
        }
    }
    private val phonePreferenceListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == PreferKey.ignoreAudioFocus || key == PreferKey.pauseReadAloudWhilePhoneCalls) {
            mainHandler.post { updatePhoneStateListener() }
        }
    }


    private val httpPlayerListener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_ENDED && playing && httpTts != null) {
                if (httpStreamingFactory != null) onHttpStreamingQueueEnded()
                else onHttpAudioEnded()
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (reason != Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED && httpStreamingFactory != null) {
                onHttpStreamingMediaTransition(mediaItem)
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            if (httpTts == null) return
            if (httpStreamingFactory != null) cancelHttpStreamingQueue(clearPlayer = true)
            httpMediaPrepared = false
            pausePlayback()
            showStatus("在线语音引擎播放失败：${error.localizedMessage ?: "未知错误"}")
        }
    }

    private val noisyReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) pausePlayback()
        }
    }

    override fun onCreate() {
        super.onCreate()
        activeService = this
        readAloudPlaySubscription = EventBus.register(EventBus.READ_ALOUD_PLAY) { payload ->
            val bundle = payload as? Bundle
            if (bundle != null) {
                mainHandler.post {
                    if (activeService !== this) return@post
                    val sessionId = retainedSessionId
                        ?: ReadAloudReaderHostRegistry.currentSession()?.sessionId
                        ?: return@post
                    val current = ReadAloudReaderHostRegistry.session(sessionId)?.currentSnapshot()
                        ?: ReadAloudReaderHostRegistry.currentSnapshot()
                    if (current == null || current.sessionId != sessionId) return@post
                    val pageIndex = bundle.getInt("pageIndex", 0)
                    val position = resolveReadAloudEventStartPosition(
                        pageIndex,
                        bundle.getInt("startPos", 0),
                        current.text.length,
                        current.pageOffsetTable,
                    )
                    if (position == null) {
                        showStatus("当前阅读器尚未提供分页坐标，暂不支持从第 ${pageIndex + 1} 页定位朗读")
                    } else {
                        startSession(sessionId, position, bundle.getBoolean("play", false))
                    }
                }
            }
        }
        defaultSharedPreferences.registerOnSharedPreferenceChangeListener(phonePreferenceListener)
        updatePhoneStateListener()
        mediaSession = MediaSessionCompat(this, "BadcatReadAloud").apply {
            setFlags(
                MediaSessionCompat.FLAG_HANDLES_MEDIA_BUTTONS or
                    MediaSessionCompat.FLAG_HANDLES_TRANSPORT_CONTROLS,
            )
            val mediaButtonIntent = Intent(Intent.ACTION_MEDIA_BUTTON)
                .setClass(this@ReadAloudPlaybackService, ReadAloudMediaButtonReceiver::class.java)
            setMediaButtonReceiver(
                PendingIntent.getBroadcast(
                    this@ReadAloudPlaybackService,
                    0,
                    mediaButtonIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
                ),
            )
            setCallback(object : MediaSessionCompat.Callback() {
                override fun onPlay() = resumePlayback()
                override fun onPause() = pausePlayback()
                override fun onSkipToNext() = navigateMediaButton(next = true)
                override fun onSkipToPrevious() = navigateMediaButton(next = false)
                override fun onStop() = stopSelf()
            })
            isActive = true
        }
        focusRequest = MediaHelp.buildAudioFocusRequestCompat(this)
        wakeLock = getSystemService(PowerManager::class.java)
            ?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "badcat:ReadAloud")
            ?.apply { setReferenceCounted(false) }
        ContextCompat.registerReceiver(
            this,
            noisyReceiver,
            IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )

    }


    private fun initializeSystemTts(engineName: String?, allowDefaultFallback: Boolean = true) {
        val generation = ttsInitGeneration.incrementAndGet()
        ttsReady = false
        runCatching { tts?.stop(); tts?.shutdown() }
        tts = null
        val listener = TextToSpeech.OnInitListener { status ->
            mainHandler.post {
                if (generation != ttsInitGeneration.get() || httpTts != null) return@post
                val engine = tts ?: return@post
                if (status == TextToSpeech.SUCCESS) {
                    ttsReady = true
                    engine.setLanguage(Locale.getDefault())
                    engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            dispatchUtterance(utteranceId) { item ->
                                updateProgress(item.item.canonicalPositionAt(item.textStart + utteranceTextStart))
                            }
                        }

                        override fun onRangeStart(
                            utteranceId: String?,
                            start: Int,
                            end: Int,
                            frame: Int,
                        ) {
                            dispatchUtterance(utteranceId) { item ->
                                speechTextOffset = (utteranceTextStart + start).coerceIn(0, item.text.length)
                                updateProgress(item.item.canonicalPositionAt(item.textStart + speechTextOffset))
                            }
                        }

                        override fun onDone(utteranceId: String?) {
                            dispatchUtterance(utteranceId) {
                                speechIndex++
                                speechTextOffset = 0
                                speakCurrent()
                            }
                        }

                        override fun onError(utteranceId: String?) {
                            mainHandler.post {
                                if (isCurrentUtterance(utteranceId)) {
                                    pausePlayback()
                                    showStatus("系统语音引擎朗读失败")
                                }
                            }
                        }
                    })
                    if (snapshot != null && engineConfigReady && playing) resumePlayback()
                } else if (!engineName.isNullOrBlank() && allowDefaultFallback) {
                    showStatus("指定系统语音引擎不可用，已切换默认引擎")
                    initializeSystemTts(null, allowDefaultFallback = false)
                } else {
                    showStatus("系统语音引擎初始化失败")
                    pausePlayback()
                }
            }
        }
        tts = try {
            if (engineName.isNullOrBlank()) TextToSpeech(this, listener)
            else TextToSpeech(this, listener, engineName)
        } catch (error: Exception) {
            if (!engineName.isNullOrBlank() && allowDefaultFallback) {
                initializeSystemTts(null, allowDefaultFallback = false)
                return
            }
            showStatus("系统语音引擎初始化失败：${error.localizedMessage ?: "未知错误"}")
            stopSelf()
            return
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        if (!timerInitialized) {
            timerInitialized = true
            setTimerInternal(getPrefInt(PreferKey.ttsTimer, 0))
        }
        when (intent?.action) {
            ACTION_START -> startSession(
                intent.getLongExtra(EXTRA_SESSION_ID, -1L),
                intent.getIntExtra(EXTRA_POSITION, 0),
                play = true,
            )
            ACTION_PARAGRAPH_PLAY -> {
                val sessionId = intent.getLongExtra(EXTRA_SESSION_ID, -1L)
                val current = ReadAloudReaderHostRegistry.session(sessionId)?.currentSnapshot() ?: return START_NOT_STICKY
                if (current.sessionId != sessionId) return START_NOT_STICKY
                val preserve = intent.getBooleanExtra("preservePlaybackState", false) && paragraphMode
                if (preserve && !speechFollowState.followReadAloudPosition) return START_NOT_STICKY
                val requestedPlay = intent.getBooleanExtra("play", true)
                startSession(sessionId, intent.getIntExtra(EXTRA_POSITION, 0),
                    play = requestedPlay && (!preserve || playing),
                    paragraphItemId = intent.getStringExtra(EXTRA_PARAGRAPH_ITEM_ID), paragraph = true)
            }
            ACTION_PARAGRAPH_CHAPTER -> {
                val next = intent.getBooleanExtra("next", true)
                if (paragraphMode && speechFollowState.followReadAloudPosition) loadAdjacentChapter(next)
            }
            ACTION_PAUSE -> pausePlayback()
            ACTION_RESUME -> resumePlayback()
            ACTION_PREVIOUS -> loadAdjacentChapter(next = false)
            ACTION_NEXT -> loadAdjacentChapter(next = true)
            ACTION_STOP -> stopSelf()
            ACTION_ADD_TIMER -> addTimerInternal()
            ACTION_SET_TIMER -> setTimerInternal(intent.getIntExtra("minute", 0))
            ACTION_SET_CHAPTER_STOP -> setChapterStopInternal(intent.getIntExtra("count", 0))
            else -> if (intent == null) stopSelfResult(startId)
        }
        return START_NOT_STICKY
    }

    private fun handleMediaKey(command: ReadAloudMediaKey) {
        when (command) {
            ReadAloudMediaKey.PLAY -> resumePlayback()
            ReadAloudMediaKey.PAUSE -> pausePlayback()
            ReadAloudMediaKey.TOGGLE -> if (playing) pausePlayback() else resumePlayback()
            ReadAloudMediaKey.PREVIOUS -> navigateMediaButton(next = false)
            ReadAloudMediaKey.NEXT -> navigateMediaButton(next = true)
            ReadAloudMediaKey.STOP -> stopSelf()
        }
    }


    private fun updatePhoneStateListener() {
        val enabled = getPrefBoolean(PreferKey.ignoreAudioFocus, false) &&
            getPrefBoolean(PreferKey.pauseReadAloudWhilePhoneCalls, false)
        if (!enabled) {
            unregisterPhoneStateListener()
            callPausePolicy.reset()
            return
        }
        if (phoneStateListenerRegistered || phonePermissionRequestPending) return
        if (ContextCompat.checkSelfPermission(this, Permissions.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED) {
            registerPhoneStateListener()
            return
        }
        phonePermissionRequestPending = true
        PermissionsCompat.Builder()
            .addPermissions(Permissions.READ_PHONE_STATE)
            .rationale("允许读取电话状态后，可在来电响铃时自动暂停朗读并在通话结束后恢复。")
            .onGranted {
                mainHandler.post {
                    phonePermissionRequestPending = false
                    updatePhoneStateListener()
                }
            }
            .onDenied { mainHandler.post { phonePermissionRequestPending = false } }
            .onError { mainHandler.post { phonePermissionRequestPending = false } }
            .request()
    }

    @Suppress("OVERRIDE_DEPRECATION")
    private fun registerPhoneStateListener() {
        val manager = getSystemService(TelephonyManager::class.java) ?: return
        try {
            manager.listen(phoneStateListener, PhoneStateListener.LISTEN_CALL_STATE)
            phoneStateListenerRegistered = true
        } catch (_: SecurityException) {
            phoneStateListenerRegistered = false
        }
    }

    @Suppress("OVERRIDE_DEPRECATION")
    private fun unregisterPhoneStateListener() {
        if (!phoneStateListenerRegistered) return
        try {
            getSystemService(TelephonyManager::class.java)
                ?.listen(phoneStateListener, PhoneStateListener.LISTEN_NONE)
        } catch (_: SecurityException) {
            // Permission may have been revoked while playback was active.
        }
        phoneStateListenerRegistered = false
    }

    private fun startSession(sessionId: Long, positionUtf16: Int, play: Boolean = true, paragraphItemId: String? = null, paragraph: Boolean = false) {
        cancelPendingHostChapterLoad()
        paragraphChapterLoadJob?.cancel()
        paragraphChapterLoadJob = null
        paragraphWaitingForChapter = false
        paragraphMode = paragraph
        engineConfigReady = false
        pendingPlaybackStart = play
        playing = false
        timerShouldRun = false
        httpAudioJob?.cancel()
        httpAudioJob = null
        cancelHttpPrefetch()
        tts?.stop()
        exoPlayer?.stop()
        exoPlayer?.clearMediaItems()
        if (sessionId == -1L) {
            showStatus("朗读会话无效")
            stopSelf()
            return
        }
        if (retainedSessionId != sessionId) {
            releaseRetainedSession()
            readerSession = ReadAloudReaderHostRegistry.retainSession(sessionId)
            if (readerSession == null) {
                showStatus("阅读会话已结束，请重新打开章节")
                stopSelf()
                return
            }
            retainedSessionId = sessionId
        }
        val current = readerSession?.currentSnapshot()
            ?: ReadAloudReaderHostRegistry.currentSnapshot()
        if (current == null || current.sessionId != sessionId) {
            showStatus("当前章节尚未加载完成")
            stopSelf()
            return
        }
        setFollowReadAloudPosition(true)
        val startPosition = positionUtf16.coerceIn(0, current.text.length)
        ReadAloudReaderHostRegistry.updateProgress(sessionId, startPosition, syncVisibleReader = true)
        val requestGeneration = engineConfigGeneration.incrementAndGet()
        lifecycleScope.launch(Dispatchers.IO) {
            val selectedEngine = runCatching { resolveSpeechEngine(current.bookUrl) }
                .getOrDefault(ResolvedReadAloudEngine(null, null))
            mainHandler.post {
                if (requestGeneration != engineConfigGeneration.get() || retainedSessionId != sessionId) return@post
                configureSpeechEngine(selectedEngine)
                engineConfigReady = true
                prepareSnapshot(current.copy(progressUtf16 = startPosition), paragraphItemId)
                if (pendingPlaybackStart) resumePlayback()
                else updatePlaybackState(PlaybackStateCompat.STATE_PAUSED)
            }
        }
    }

    private fun resolveSpeechEngine(bookUrl: String): ResolvedReadAloudEngine {
        val bookSetting = runCatching { appDb.bookDao.getBook(bookUrl)?.getTtsEngine() }
            .getOrNull()?.takeIf { it.isNotBlank() }
        val configured = bookSetting ?: getPrefString(PreferKey.ttsEngine)
        val selection = parseReadAloudEngineSelection(configured) { json ->
            GSON.fromJsonObject<SelectItem<String>>(json).getOrNull()?.value
        }
        val http = selection.httpTtsId?.let { id ->
            runCatching { appDb.httpTTSDao.get(id) }.getOrNull()
        }
        return if (http != null) ResolvedReadAloudEngine(http, null)
        else ResolvedReadAloudEngine(null, selection.systemEngineName)
    }

    private fun configureSpeechEngine(selection: ResolvedReadAloudEngine) {
        cancelHttpStreamingQueue(clearPlayer = false)
        httpAudioJob?.cancel()
        httpAudioJob = null
        cancelHttpPrefetch()
        httpMediaPrepared = false
        httpPlayingPause = false
        httpTts = selection.httpTts
        if (selection.httpTts == null) {
            exoPlayer?.release()
            exoPlayer = null
            ttsInitGeneration.incrementAndGet()
            initializeSystemTts(selection.systemEngineName)
            return
        }
        ttsInitGeneration.incrementAndGet()
        runCatching { tts?.stop(); tts?.shutdown() }
        tts = null
        ttsReady = false
        if (exoPlayer == null) {
            exoPlayer = ExoPlayer.Builder(this).build().also { it.addListener(httpPlayerListener) }
        } else {
            exoPlayer?.stop()
            exoPlayer?.clearMediaItems()
        }
    }

    private fun prepareSnapshot(value: ReadAloudReaderSnapshot, paragraphItemId: String? = null) {
        paragraphWaitingForChapter = false
        paragraphChapterLoadJob = null
        playbackGeneration.incrementAndGet()
        cancelHttpStreamingQueue(clearPlayer = false)
        httpAudioJob?.cancel()
        httpAudioJob = null
        cancelHttpPrefetch()
        httpMediaPrepared = false
        httpPlayingPause = false
        exoPlayer?.stop()
        exoPlayer?.clearMediaItems()
        tts?.stop()
        snapshot = value
        announcedParagraphId = null
        readAloudChapterIndexValue = value.chapterIndex
        readAloudChapterStartValue = value.progressUtf16
        val displayItems = ReadAloudParagraphMapper.map(value)
        speechItems = ParagraphSpeechQueue.build(
            displayItems,
            TextToSpeech.getMaxSpeechInputLength(),
        )
        speechIndex = ParagraphSpeechQueue.resolveStartIndex(speechItems, value.progressUtf16, paragraphItemId)
        speechTextOffset = if (!paragraphItemId.isNullOrBlank() && speechItems.getOrNull(speechIndex)?.item?.id == paragraphItemId) 0 else speechItems.getOrNull(speechIndex)?.let { item ->
            (value.progressUtf16 - item.item.canonicalPositionAt(item.textStart))
                .coerceIn(0, item.text.length)
        } ?: 0
        updateMediaMetadata()
        updateNotification()
    }

    private fun resumePlayback() {
        if (!engineConfigReady) {
            pendingPlaybackStart = true
            return
        }
        pendingPlaybackStart = false
        val current = snapshot ?: readerSession?.currentSnapshot()
        if (current == null) {
            showStatus("没有可朗读的章节")
            return
        }
        if (!MediaHelp.requestFocus(checkNotNull(focusRequest))) {
            showStatus("未获取到音频焦点")
            return
        }
        playing = true
        timerShouldRun = true
        resumeOnFocusGain = false
        EventBus.post(EventBus.ALOUD_STATE, Status.PLAY)
        runCatching { wakeLock?.acquire() }
        updatePlaybackState(PlaybackStateCompat.STATE_PLAYING)
        if (httpTts != null) {
            if (httpStreamingFactory != null) {
                exoPlayer?.play()
            } else if (httpMediaPrepared) {
                exoPlayer?.play()
                snapshot?.let { current -> httpTts?.let { startHttpPrefetch(playbackGeneration.get(), current, it, speechIndex + 1) } }
            } else playHttpSpeechCurrent()
        } else if (ttsReady) {
            speakCurrent()
        }
    }

    private fun pausePlayback(abandonFocus: Boolean = true) {
        pendingPlaybackStart = false
        playing = false
        timerShouldRun = false
        EventBus.post(EventBus.ALOUD_STATE, Status.PAUSE)
        resumeOnFocusGain = false
        playbackGeneration.incrementAndGet()
        if (httpAudioJob?.isActive == true) {
            httpAudioJob?.cancel()
            httpAudioJob = null
        }
        cancelHttpPrefetch()
        exoPlayer?.pause()
        tts?.stop()
        runCatching { wakeLock?.takeIf { it.isHeld }?.release() }
        if (abandonFocus) {
            abandonAudioFocus()
        }
        updatePlaybackState(PlaybackStateCompat.STATE_PAUSED)
    }

    private fun speakCurrent() {
        if (!playing) return
        if (httpTts != null) {
            playHttpSpeechCurrent()
            return
        }
        if (!ttsReady) return
        val item = speechItems.getOrNull(speechIndex)
        if (item == null) {
            loadAdjacentChapter(next = true, auto = true)
            return
        }
        val generation = playbackGeneration.get()
        val utteranceId = "$generation:$speechIndex"
        utteranceTextStart = speechTextOffset.coerceIn(0, item.text.length)
        if (utteranceTextStart >= item.text.length) {
            speechIndex++
            speechTextOffset = 0
            speakCurrent()
            return
        }
        updateProgress(item.item.canonicalPositionAt(item.textStart + utteranceTextStart))
        val result = tts?.speak(
            item.text.substring(utteranceTextStart),
            TextToSpeech.QUEUE_FLUSH,
            Bundle(),
            utteranceId,
        )
        if (result == TextToSpeech.ERROR) {
            pausePlayback()
            showStatus("系统语音引擎无法开始朗读")
        }
    }


    private fun playHttpSpeechCurrent() {
        if (!playing || httpTts == null) return
        snapshot?.let { current ->
            httpTts?.let { engine ->
                startHttpNextChapterPrefetch(playbackGeneration.get(), current, engine)
            }
        }
        if (getPrefBoolean(PreferKey.streamReadAloudAudio, false)) {
            if (httpStreamingFactory == null) startHttpStreamingQueue()
            else exoPlayer?.play()
            return
        }
        if (httpStreamingFactory != null) cancelHttpStreamingQueue(clearPlayer = true)
        val player = exoPlayer ?: return
        if (httpMediaPrepared) {
            player.play()
            return
        }
        if (httpAudioJob?.isActive == true) return
        val item = speechItems.getOrNull(speechIndex)
        if (item == null) {
            loadAdjacentChapter(next = true, auto = true)
            return
        }
        val current = snapshot ?: return
        val engine = httpTts ?: return
        val startOffset = speechTextOffset.coerceIn(0, item.text.length)
        val text = item.text.substring(startOffset)
        if (text.isEmpty()) {
            speechIndex++
            speechTextOffset = 0
            playHttpSpeechCurrent()
            return
        }
        val generation = playbackGeneration.get()
        val rate = httpSpeechRate()
        httpAudioJob = lifecycleScope.launch(Dispatchers.IO) {
            try {
                val file = httpTtsSpeechEngine.prepareAudio(
                    httpTts = engine,
                    chapterTitle = current.chapterTitle,
                    speechText = text,
                    speechRate = rate,
                )
                mainHandler.post {
                    if (!playing || generation != playbackGeneration.get() || httpTts?.id != engine.id) return@post
                    updateProgress(item.item.canonicalPositionAt(item.textStart + startOffset))
                    player.setMediaItem(MediaItem.fromUri(Uri.fromFile(file)))
                    player.prepare()
                    httpMediaPrepared = true
                    player.playWhenReady = true
                    startHttpPrefetch(generation, current, engine, speechIndex + 1)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                mainHandler.post {
                    if (generation == playbackGeneration.get() && httpTts?.id == engine.id) {
                        httpMediaPrepared = false
                        pausePlayback()
                        showStatus("在线语音引擎请求失败：${error.localizedMessage ?: "未知错误"}")
                    }
                }
            }
        }
    }



    /**
     * Streams the pinned HTTP TTS source into a bounded Media3 playlist.
     * The player queue (including inserted pause items) never exceeds twelve items.
     */
    private fun startHttpStreamingQueue() {
        val engine = httpTts ?: return
        val chapter = snapshot ?: return
        val sessionId = retainedSessionId ?: return
        val player = exoPlayer ?: return
        cancelHttpStreamingQueue(clearPlayer = false)
        val generation = httpStreamingGeneration.incrementAndGet()
        val factory = HttpTtsStreamingMediaSourceFactory(this, httpTtsSpeechEngine)
        val channel = Channel<androidx.media3.exoplayer.offline.Downloader>(capacity = MAX_HTTP_TTS_PLAYER_QUEUE_SIZE)
        httpStreamingFactory = factory
        httpStreamingDownloaderChannel = channel
        httpStreamingProducerDone = false
        httpStreamingEndedWhileProducing = false
        httpMediaPrepared = false
        httpStreamingDownloaderJob = lifecycleScope.launch(Dispatchers.IO) {
            for (downloader in channel) {
                if (generation != httpStreamingGeneration.get()) {
                    downloader.cancel()
                    break
                }
                activeHttpStreamingDownloader.set(downloader)
                try {
                    runInterruptible { downloader.download(null) }
                } finally {
                    activeHttpStreamingDownloader.compareAndSet(downloader, null)
                }
            }
        }
        val startIndex = speechIndex
        val rate = httpSpeechRate()
        var enqueuedAnyMediaItem = false
        httpStreamingJob = lifecycleScope.launch(Dispatchers.IO) {
            try {
                for (index in startIndex until speechItems.size) {
                    currentCoroutineContext().ensureActive()
                    if (generation != httpStreamingGeneration.get()) break
                    val speech = speechItems[index]
                    val text = speech.text.substring(
                        if (index == startIndex) speechTextOffset.coerceIn(0, speech.text.length) else 0
                    )
                    if (text.isBlank()) continue
                    val item = factory.createItem(
                        engine, chapter.chapterTitle, text, rate, sessionId, generation, index,
                    )
                    val next = speechItems.getOrNull(index + 1)
                    val pauseDuration = normalizeHttpTtsPauseDuration(engine.pauseDuration)
                    val addPause = shouldInsertParagraphPause(speech.item.id, next?.item?.id, pauseDuration)
                    val pauseSource = if (addPause) {
                        factory.createPauseMediaSource(
                            pauseDuration, sessionId, generation, index,
                            httpTtsSpeechEngine.pauseFile(pauseDuration),
                        )
                    } else null
                    val required = if (pauseSource == null) 1 else 2
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        if (generation != httpStreamingGeneration.get()) return@launch
                        val hasSlots = withContext(Dispatchers.Main) {
                            val activePlayer = exoPlayer
                            if (!playing || activePlayer == null || generation != httpStreamingGeneration.get()) {
                                false
                            } else {
                                trimHttpStreamingQueue(activePlayer)
                                hasHttpTtsQueueCapacity(activePlayer.mediaItemCount, required)
                            }
                        }
                        if (hasSlots) break
                        delay(80L)
                    }
                    channel.send(item.downloader)
                    withContext(Dispatchers.Main) {
                        val activePlayer = exoPlayer ?: return@withContext
                        if (!playing || generation != httpStreamingGeneration.get()) return@withContext
                        val restartEndedQueue = activePlayer.playbackState == Player.STATE_ENDED
                        if (restartEndedQueue) {
                            activePlayer.clearMediaItems()
                            httpStreamingEndedWhileProducing = false
                        }
                        activePlayer.addMediaSource(item.mediaSource)
                        if (pauseSource != null) activePlayer.addMediaSource(pauseSource)
                        enqueuedAnyMediaItem = true
                        if (!httpMediaPrepared || restartEndedQueue) {
                            activePlayer.prepare()
                            httpMediaPrepared = true
                            activePlayer.playWhenReady = true
                        }
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                withContext(Dispatchers.Main) {
                    if (generation == httpStreamingGeneration.get()) {
                        showStatus("在线语音引擎请求失败：${error.localizedMessage ?: "未知错误"}")
                        pausePlayback()
                    }
                }
            } finally {
                channel.close()
                withContext(Dispatchers.Main) {
                    if (generation == httpStreamingGeneration.get()) {
                        httpStreamingProducerDone = true
                        if (!enqueuedAnyMediaItem ||
                            httpStreamingEndedWhileProducing ||
                            exoPlayer?.playbackState == Player.STATE_ENDED
                        ) {
                            finishHttpStreamingQueue()
                        }
                    }
                }
            }
        }
    }

    private fun trimHttpStreamingQueue(player: ExoPlayer) {
        val currentIndex = player.currentMediaItemIndex
        if (currentIndex > 0) player.removeMediaItems(0, currentIndex)
    }

    private fun onHttpStreamingMediaTransition(mediaItem: MediaItem?) {
        val mediaId = mediaItem?.mediaId ?: return
        val isPause = mediaId.startsWith("read-aloud-pause:")
        val prefix = if (isPause) "read-aloud-pause:" else "read-aloud:"
        if (!mediaId.startsWith(prefix)) return
        val parts = mediaId.removePrefix(prefix).split(':')
        if (parts.size != 3) return
        val session = parts[0].toLongOrNull() ?: return
        val generation = parts[1].toLongOrNull() ?: return
        val index = parts[2].toIntOrNull() ?: return
        if (session != retainedSessionId || generation != httpStreamingGeneration.get()) return
        if (isPause) {
            httpPlayingPause = true
        } else {
            httpPlayingPause = false
            speechIndex = index
            speechTextOffset = 0
            speechItems.getOrNull(index)?.let { item ->
                updateProgress(item.item.canonicalPositionAt(item.textStart))
            }
        }
        exoPlayer?.let(::trimHttpStreamingQueue)
    }

    private fun onHttpStreamingQueueEnded() {
        if (!playing || httpStreamingFactory == null) return
        if (!httpStreamingProducerDone) {
            httpStreamingEndedWhileProducing = true
            return
        }
        finishHttpStreamingQueue()
    }

    private fun finishHttpStreamingQueue() {
        if (!playing || httpStreamingFactory == null) return
        speechIndex = speechItems.size
        speechTextOffset = 0
        cancelHttpStreamingQueue(clearPlayer = true)
        loadAdjacentChapter(next = true, auto = true)
    }

    private fun cancelHttpStreamingQueue(clearPlayer: Boolean) {
        httpStreamingGeneration.incrementAndGet()
        val hadStreamingPlayerItems = httpStreamingFactory != null
        if (clearPlayer || hadStreamingPlayerItems) {
            exoPlayer?.stop()
            exoPlayer?.clearMediaItems()
        }
        activeHttpStreamingDownloader.getAndSet(null)?.cancel()
        httpStreamingDownloaderChannel?.let { channel ->
            channel.close()
            while (true) {
                val pending = channel.tryReceive().getOrNull() ?: break
                pending.cancel()
            }
        }
        httpStreamingDownloaderChannel = null
        httpStreamingJob?.cancel()
        httpStreamingJob = null
        httpStreamingDownloaderJob?.cancel()
        httpStreamingDownloaderJob = null
        httpStreamingFactory?.close()
        httpStreamingFactory = null
        httpStreamingProducerDone = false
        httpStreamingEndedWhileProducing = false
        httpMediaPrepared = false
    }

    private fun httpSpeechRate(): Int =
        (if (getPrefBoolean(PreferKey.ttsFollowSys, true)) 5 else
            getPrefInt(PreferKey.ttsSpeechRate, 5)) + 5

    private fun cancelHttpParagraphPrefetch() {
        httpPrefetchJob?.cancel()
        httpPrefetchJob = null
        httpPrefetchGeneration = -1L
        httpPrefetchThroughIndex = -1
    }

    private fun cancelHttpPrefetch() {
        cancelHttpParagraphPrefetch()
        httpNextChapterPrefetchJob?.cancel()
        httpNextChapterPrefetchJob = null
        httpNextChapterPrefetchGeneration = -1L
    }

    /** Prefetches the first ten readable items of the next chapter into the existing audio cache. */
    private fun startHttpNextChapterPrefetch(
        generation: Long,
        chapter: ReadAloudReaderSnapshot,
        engine: HttpTTS,
    ) {
        if (httpNextChapterPrefetchGeneration == generation) return
        val session = readerSession ?: return
        val nextIndex = chapter.chapterIndex + 1
        if (nextIndex !in 0 until chapter.chapterCount) return
        httpNextChapterPrefetchJob?.cancel()
        httpNextChapterPrefetchGeneration = generation
        val rate = httpSpeechRate()
        httpNextChapterPrefetchJob = lifecycleScope.launch(Dispatchers.IO) {
            try {
                val result = session.prefetchChapter(nextIndex)
                currentCoroutineContext().ensureActive()
                if (generation != playbackGeneration.get()) return@launch
                val nextChapter = (result as? EngineResult.Success)?.value ?: return@launch
                val pending = ParagraphSpeechQueue.buildPrefetch(
                    ReadAloudParagraphMapper.map(nextChapter),
                    TextToSpeech.getMaxSpeechInputLength(),
                    NEXT_CHAPTER_TTS_PREFETCH_ITEM_LIMIT,
                )
                for (item in pending) {
                    currentCoroutineContext().ensureActive()
                    if (generation != playbackGeneration.get()) return@launch
                    try {
                        httpTtsSpeechEngine.prepareAudio(
                            httpTts = engine,
                            chapterTitle = nextChapter.chapterTitle,
                            speechText = item.text,
                            speechRate = rate,
                            prefetch = true,
                        )
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        return@launch
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // Speculative prefetch never interrupts foreground speech.
            }
        }
    }

    /** Bounded file prefetch for the next eleven paragraph items while the current item plays. */
    private fun startHttpPrefetch(
        generation: Long,
        chapter: ReadAloudReaderSnapshot,
        engine: HttpTTS,
        startIndex: Int,
    ) {
        if (startIndex >= speechItems.size) return
        if (httpPrefetchGeneration == generation && httpPrefetchThroughIndex >= startIndex) return
        cancelHttpParagraphPrefetch()
        val endIndex = httpTtsPrefetchEndIndex(speechItems.size, startIndex)
        val pending = speechItems.subList(startIndex, endIndex).toList()
        if (pending.isEmpty()) return
        httpPrefetchGeneration = generation
        httpPrefetchThroughIndex = startIndex - 1
        val rate = httpSpeechRate()
        httpPrefetchJob = lifecycleScope.launch(Dispatchers.IO) {
            pending.forEachIndexed { offset, item ->
                if (generation != playbackGeneration.get()) return@launch
                try {
                    httpTtsSpeechEngine.prepareAudio(
                        httpTts = engine,
                        chapterTitle = chapter.chapterTitle,
                        speechText = item.text,
                        speechRate = rate,
                        prefetch = true,
                    )
                    if (generation == playbackGeneration.get()) {
                        httpPrefetchThroughIndex = startIndex + offset
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    // Prefetch is opportunistic; foreground playback retries this item on demand.
                    return@launch
                }
            }
        }
    }

    private fun onHttpAudioEnded() {
        if (!playing || httpTts == null) return
        httpMediaPrepared = false
        if (httpPlayingPause) {
            httpPlayingPause = false
            speechIndex++
            speechTextOffset = 0
            playHttpSpeechCurrent()
            return
        }
        val current = speechItems.getOrNull(speechIndex)
        val next = speechItems.getOrNull(speechIndex + 1)
        val duration = normalizeHttpTtsPauseDuration(httpTts?.pauseDuration ?: 0)
        if (current != null && shouldInsertParagraphPause(current.item.id, next?.item?.id, duration)) {
            val pauseFile = httpTtsSpeechEngine.pauseFile(duration)
            httpPlayingPause = true
            exoPlayer?.setMediaItem(MediaItem.fromUri(Uri.fromFile(pauseFile)))
            exoPlayer?.prepare()
            httpMediaPrepared = true
            exoPlayer?.playWhenReady = true
        } else {
            speechIndex++
            speechTextOffset = 0
            playHttpSpeechCurrent()
        }
    }

    private fun dispatchUtterance(utteranceId: String?, block: (ParagraphSpeechItem) -> Unit) {
        val parts = utteranceId?.split(':') ?: return
        val generation = parts.getOrNull(0)?.toLongOrNull() ?: return
        val index = parts.getOrNull(1)?.toIntOrNull() ?: return
        mainHandler.post {
            if (!playing || generation != playbackGeneration.get() || index != speechIndex) return@post
            speechItems.getOrNull(index)?.let(block)
        }
    }

    private fun isCurrentUtterance(utteranceId: String?): Boolean {
        val parts = utteranceId?.split(':') ?: return false
        return parts.getOrNull(0)?.toLongOrNull() == playbackGeneration.get() &&
            parts.getOrNull(1)?.toIntOrNull() == speechIndex
    }

    private fun updateProgress(position: Int) {
        val current = snapshot
        val bounded = position.coerceIn(0, current?.text?.length ?: 0)
        readAloudChapterIndexValue = current?.chapterIndex ?: -1
        readAloudChapterStartValue = bounded
        EventBus.post(EventBus.TTS_PROGRESS, bounded)
        announceParagraphStart()
        val id = retainedSessionId
        if (id != null && speechFollowState.followReadAloudPosition) {
            ReadAloudReaderHostRegistry.updateProgress(id, bounded, syncVisibleReader = true)
        }
        snapshot = current?.copy(progressUtf16 = bounded)
    }

    private fun announceParagraphStart() {
        if (!playing) return
        val current = snapshot ?: return
        val item = speechItems.getOrNull(speechIndex) ?: return
        if (announcedParagraphId == item.item.id) return
        announcedParagraphId = item.item.id
        EventBus.post(
            EventBus.PARAGRAPH_TTS_START,
            io.legado.app.model.ParagraphTtsStart(
                current.bookUrl,
                current.chapterIndex,
                item.item.id,
                item.item.chapterPosition,
            ),
        )
    }

    private fun setFollowReadAloudPosition(following: Boolean) {
        if (following) speechFollowState.restoreForNewSpeechSession()
        else speechFollowState.detachForManualNavigation()
        EventBus.post(EventBus.READ_ALOUD_FOLLOW, speechFollowState.followReadAloudPosition)
    }

    private fun navigateMediaButton(next: Boolean) {
        if (getPrefBoolean("mediaButtonPerNext", false)) {
            loadAdjacentChapter(next)
        } else {
            seekSpeechItem(next)
        }
    }

    private fun seekSpeechItem(next: Boolean) {
        val target = ParagraphSpeechQueue.adjacentItemStart(speechItems, speechIndex, next)
        if (target == null) {
            loadAdjacentChapter(next)
            return
        }
        val continuePlayback = playing
        playbackGeneration.incrementAndGet()
        cancelHttpStreamingQueue(clearPlayer = false)
        httpAudioJob?.cancel()
        httpAudioJob = null
        cancelHttpPrefetch()
        httpMediaPrepared = false
        httpPlayingPause = false
        exoPlayer?.stop()
        exoPlayer?.clearMediaItems()
        tts?.stop()
        speechIndex = target
        speechTextOffset = 0
        if (continuePlayback) resumePlayback()
        else updatePlaybackState(PlaybackStateCompat.STATE_PAUSED)
    }

    private fun loadAdjacentChapter(next: Boolean, auto: Boolean = false) {
        cancelPendingHostChapterLoad()
        paragraphChapterLoadJob?.cancel()
        paragraphChapterLoadJob = null
        if (paragraphMode) {
            paragraphWaitingForChapter = true
            announcedParagraphId = null
        }
        if (next && auto) {
            chapterStopTimer.onChapterCompleted()?.let { result ->
                chapterToStop = result.remaining
                EventBus.post(EventBus.READ_ALOUD_CHAPTER_STOP, chapterToStop)
                if (result.shouldStop) {
                    updateNotification()
                    stopSelf()
                    return
                }
                updateNotification()
            }
        }
        val id = retainedSessionId ?: return
        val speechChapterIndex = snapshot?.chapterIndex ?: run {
            stopSelf()
            return
        }
        val targetChapterIndex = speechChapterIndex + if (next) 1 else -1
        val continuePlayback = playing
        playing = false
        playbackGeneration.incrementAndGet()
        httpAudioJob?.cancel()
        httpAudioJob = null
        cancelHttpPrefetch()
        httpMediaPrepared = false
        httpPlayingPause = false
        exoPlayer?.stop()
        exoPlayer?.clearMediaItems()
        tts?.stop()
        cancelHttpStreamingQueue(clearPlayer = false)
        val requestGeneration = playbackGeneration.get()
        val host = if (speechFollowState.followReadAloudPosition) {
            ReadAloudReaderHostRegistry.current()?.takeIf {
                it.readAloudSnapshot()?.sessionId == id
            }
        } else null
        val callback: (ReadAloudReaderSnapshot?) -> Unit = { loaded ->
            mainHandler.post {
                if (!shouldAcceptParagraphChapterResult(paragraphMode, paragraphWaitingForChapter, requestGeneration, playbackGeneration.get())) return@post
                if (pendingHostChapterLoad === host) pendingHostChapterLoad = null
                if (paragraphMode) paragraphChapterLoadJob = null
                if (loaded == null) {
                    if (next) {
                        showStatus("已到最后一章")
                        stopSelf()
                    } else {
                        showStatus("已到第一章")
                        pausePlayback()
                    }
                } else {
                    prepareSnapshot(loaded)
                    if (continuePlayback) resumePlayback() else updatePlaybackState(PlaybackStateCompat.STATE_PAUSED)
                }
            }
        }
        val accepted = host?.requestReadAloudChapter(targetChapterIndex, callback) ?: false
        if (accepted) {
            pendingHostChapterLoad = host
            return
        }

        val session = readerSession ?: ReadAloudReaderHostRegistry.session(id) ?: run {
            stopSelf()
            return
        }
        val chapterLoad = lifecycleScope.launch(Dispatchers.IO) {
            val result = try {
                session.loadChapter(targetChapterIndex)
            } catch (cancelled: CancellationException) {
                throw cancelled
            }
            when (result) {
                is EngineResult.Success -> callback(result.value)
                is EngineResult.Failure -> callback(null)
            }
        }
        if (paragraphMode) paragraphChapterLoadJob = chapterLoad
    }

    private fun cancelParagraphChapterPlaybackInternal() {
        if (!paragraphMode) return
        playbackGeneration.incrementAndGet()
        cancelPendingHostChapterLoad()
        paragraphChapterLoadJob?.cancel()
        paragraphChapterLoadJob = null
        paragraphWaitingForChapter = true
        announcedParagraphId = null
        pendingPlaybackStart = false
        playing = false
        timerShouldRun = false
        httpAudioJob?.cancel()
        httpAudioJob = null
        cancelHttpPrefetch()
        cancelHttpStreamingQueue(clearPlayer = false)
        httpMediaPrepared = false
        httpPlayingPause = false
        exoPlayer?.pause()
        tts?.stop()
        snapshot?.let { current ->
            EventBus.post(EventBus.PARAGRAPH_TTS_STOP, io.legado.app.model.ParagraphTtsStopped(current.bookUrl, current.chapterIndex, current.sessionId))
        }
        EventBus.post(EventBus.ALOUD_STATE, Status.PAUSE)
        runCatching { wakeLock?.takeIf { it.isHeld }?.release() }
        abandonAudioFocus()
        updatePlaybackState(PlaybackStateCompat.STATE_PAUSED)
    }

    private fun cancelPendingHostChapterLoad() {
        pendingHostChapterLoad?.cancelReadAloudChapterRequest()
        pendingHostChapterLoad = null
    }

    private fun setTimerInternal(minute: Int) {
        timeMinute = minute.coerceIn(0, 180)
        chapterStopTimer.clear()
        chapterToStop = 0
        sleepTimerJob?.cancel()
        EventBus.post(EventBus.READ_ALOUD_CHAPTER_STOP, 0)
        runSleepTimer()
    }

    private fun setChapterStopInternal(count: Int) {
        chapterToStop = chapterStopTimer.set(count)
        timeMinute = 0
        sleepTimerJob?.cancel()
        EventBus.post(EventBus.READ_ALOUD_DS, 0)
        EventBus.post(EventBus.READ_ALOUD_CHAPTER_STOP, chapterToStop)
        updateNotification()
    }

    private fun addTimerInternal() {
        val next = nextSleepTimerIncrement(
            timeMinute,
            chapterToStop,
            getPrefBoolean(PreferKey.sleepTimerPreferChapter, false),
        )
        if (next.chapter > 0) setChapterStopInternal(next.chapter)
        else setTimerInternal(next.minute)
    }

    @Synchronized
    private fun runSleepTimer() {
        EventBus.post(EventBus.READ_ALOUD_DS, timeMinute)
        updateNotification()
        sleepTimerJob?.cancel()
        if (timeMinute <= 0) return
        sleepTimerJob = lifecycleScope.launch {
            while (isActive && timeMinute > 0) {
                delay(60_000)
                if (!timerShouldRun) continue
                timeMinute = (timeMinute - 1).coerceAtLeast(0)
                EventBus.post(EventBus.READ_ALOUD_DS, timeMinute)
                updateNotification()
                if (timeMinute == 0) {
                    stopSelf()
                    break
                }
            }
        }
    }

    private fun timerStatusText(): String = when {
        chapterToStop > 0 -> "剩余 $chapterToStop 章后停止"
        timeMinute > 0 -> "剩余 $timeMinute 分钟"
        else -> "未设置定时"
    }

    private fun updateMediaMetadata() {
        val value = snapshot ?: return
        mediaSession?.setMetadata(
            MediaMetadataCompat.Builder()
                .putString(MediaMetadataCompat.METADATA_KEY_TITLE, value.chapterTitle)
                .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, value.bookName)
                .putString(MediaMetadataCompat.METADATA_KEY_ALBUM, value.sourceId)
                .build(),
        )
    }

    private fun updatePlaybackState(state: Int) {
        mediaSession?.setPlaybackState(
            PlaybackStateCompat.Builder()
                .setActions(
                    PlaybackStateCompat.ACTION_PLAY or
                        PlaybackStateCompat.ACTION_PAUSE or
                        PlaybackStateCompat.ACTION_PLAY_PAUSE or
                        PlaybackStateCompat.ACTION_SKIP_TO_NEXT or
                        PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS or
                        PlaybackStateCompat.ACTION_STOP,
                )
                .setState(state, speechIndex.toLong(), 1f)
                .build(),
        )
        updateNotification()
    }

    private fun buildNotification(): Notification {
        val value = snapshot
        val builder = NotificationCompat.Builder(this, AppConst.channelIdReadAloud)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentTitle(value?.bookName ?: "坏坏猫朗读")
            .setContentText(value?.chapterTitle ?: "正在准备朗读")
            .setSubText(timerStatusText())
            .addAction(
                android.R.drawable.ic_media_previous,
                "上一章",
                servicePendingIntent(ACTION_PREVIOUS, 1),
            )
            .addAction(
                if (playing) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                if (playing) "暂停" else "继续",
                servicePendingIntent(if (playing) ACTION_PAUSE else ACTION_RESUME, 2),
            )
            .addAction(
                android.R.drawable.ic_media_next,
                "下一章",
                servicePendingIntent(ACTION_NEXT, 3),
            )
            .addAction(
                android.R.drawable.ic_menu_recent_history,
                "延长定时",
                servicePendingIntent(ACTION_ADD_TIMER, 5),
            )
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "停止",
                servicePendingIntent(ACTION_STOP, 4),
            )
        mediaSession?.sessionToken?.let { token ->
            builder.setStyle(
                MediaStyle()
                    .setMediaSession(token)
                    .setShowActionsInCompactView(0, 1, 2),
            )
        }
        return builder.build()
    }

    private fun servicePendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, ReadAloudPlaybackService::class.java).setAction(action)
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun updateNotification() {
        getSystemService(NotificationManager::class.java)?.notify(
            NotificationId.ReadAloudService,
            buildNotification(),
        )
    }

    private fun abandonAudioFocus() {
        val manager = getSystemService(AudioManager::class.java) ?: return
        focusRequest?.let { AudioManagerCompat.abandonAudioFocusRequest(manager, it) }
    }

    override fun startForegroundNotification() {
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            manager?.getNotificationChannel(AppConst.channelIdReadAloud) == null
        ) {
            manager?.createNotificationChannel(
                NotificationChannel(
                    AppConst.channelIdReadAloud,
                    "朗读播放",
                    NotificationManager.IMPORTANCE_LOW,
                ).apply {
                    setSound(null, null)
                    enableVibration(false)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                },
            )
        }
        startForeground(NotificationId.ReadAloudService, buildNotification())
    }

    private fun showStatus(message: String) {
        val id = retainedSessionId ?: return
        ReadAloudReaderHostRegistry.current()
            ?.takeIf { it.readAloudSnapshot()?.sessionId == id }
            ?.showReadAloudStatus(message)
    }

    private fun releaseRetainedSession() {
        retainedSessionId?.let(ReadAloudReaderHostRegistry::releaseSession)
        retainedSessionId = null
        readerSession = null
    }

    override fun onAudioFocusChange(focusChange: Int) {
        when (focusChange) {
            AudioManager.AUDIOFOCUS_GAIN -> if (resumeOnFocusGain) resumePlayback()
            AudioManager.AUDIOFOCUS_LOSS -> pausePlayback()
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                val shouldResume = playing
                pausePlayback(abandonFocus = false)
                resumeOnFocusGain = shouldResume
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> Unit
        }
    }

    override fun onDestroy() {
        playbackGeneration.incrementAndGet()
        cancelPendingHostChapterLoad()
        paragraphChapterLoadJob?.cancel()
        paragraphChapterLoadJob = null
        paragraphWaitingForChapter = true
        cancelHttpStreamingQueue(clearPlayer = false)
        engineConfigGeneration.incrementAndGet()
        pendingPlaybackStart = false
        playing = false
        timerShouldRun = false
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        chapterStopTimer.clear()
        timeMinute = 0
        chapterToStop = 0
        val wasCurrentService = activeService === this
        if (wasCurrentService) {
            setFollowReadAloudPosition(true)
            readAloudChapterIndexValue = -1
            readAloudChapterStartValue = -1
            EventBus.post(EventBus.ALOUD_STATE, Status.STOP)
            snapshot?.let { current ->
                EventBus.post(
                    EventBus.PARAGRAPH_TTS_STOP,
                    io.legado.app.model.ParagraphTtsStopped(
                        current.bookUrl,
                        current.chapterIndex,
                        current.sessionId,
                    ),
                )
            }
        }
        EventBus.post(EventBus.READ_ALOUD_DS, 0)
        EventBus.post(EventBus.READ_ALOUD_CHAPTER_STOP, 0)
        if (wasCurrentService) activeService = null
        runCatching { readAloudPlaySubscription?.close() }
        readAloudPlaySubscription = null
        httpAudioJob?.cancel()
        httpAudioJob = null
        cancelHttpPrefetch()
        runCatching { exoPlayer?.stop(); exoPlayer?.release() }
        exoPlayer = null
        httpTts = null
        engineConfigReady = false
        httpMediaPrepared = false
        httpPlayingPause = false
        runCatching { tts?.stop(); tts?.shutdown() }
        ttsInitGeneration.incrementAndGet()
        tts = null
        ttsReady = false
        runCatching { wakeLock?.takeIf { it.isHeld }?.release() }
        runCatching { abandonAudioFocus() }
        runCatching { unregisterReceiver(noisyReceiver) }
        defaultSharedPreferences.unregisterOnSharedPreferenceChangeListener(phonePreferenceListener)
        unregisterPhoneStateListener()
        callPausePolicy.reset()
        stopForeground(true)
        mediaSession?.isActive = false
        mediaSession?.release()
        mediaSession = null
        releaseRetainedSession()
        getSystemService(NotificationManager::class.java)?.cancel(NotificationId.ReadAloudService)
        super.onDestroy()
    }
}
