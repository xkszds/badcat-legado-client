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
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import app.badcat.client.runtime.ReadAloudReaderHostRegistry
import app.badcat.client.runtime.ReadAloudReaderSession
import app.badcat.client.runtime.ReadAloudReaderSnapshot
import app.badcat.engine.EngineResult
import io.legado.app.base.BaseService
import io.legado.app.constant.AppConst
import io.legado.app.constant.NotificationId
import io.legado.app.constant.PreferKey
import io.legado.app.help.MediaHelp
import io.legado.app.lib.permission.Permissions
import io.legado.app.lib.permission.PermissionsCompat
import io.legado.app.utils.defaultSharedPreferences
import io.legado.app.utils.getPrefBoolean
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

internal enum class ReadAloudMediaKey { PLAY, PAUSE, TOGGLE, PREVIOUS, NEXT, STOP }

/**
 * Foreground Android TTS playback over the existing Badcat reader session.
 *
 * The service owns playback/media lifecycle only. Chapter content remains owned by the
 * existing ReadingEngine and ReadAloudReaderSession; it never retains an Activity.
 */
class ReadAloudPlaybackService : BaseService(), AudioManager.OnAudioFocusChangeListener {

    companion object {
        @Volatile private var activeService: ReadAloudPlaybackService? = null

        internal fun dispatchMediaKey(command: ReadAloudMediaKey): Boolean {
            val service = activeService ?: return false
            service.mainHandler.post {
                if (activeService === service) service.handleMediaKey(command)
            }
            return true
        }

        const val ACTION_START = "io.legado.app.read_aloud.START"
        private const val ACTION_PAUSE = "io.legado.app.read_aloud.PAUSE"
        private const val ACTION_RESUME = "io.legado.app.read_aloud.RESUME"
        private const val ACTION_PREVIOUS = "io.legado.app.read_aloud.PREVIOUS"
        private const val ACTION_NEXT = "io.legado.app.read_aloud.NEXT"
        private const val ACTION_STOP = "io.legado.app.read_aloud.STOP"
        private const val EXTRA_SESSION_ID = "read_aloud_session_id"
        private const val EXTRA_POSITION = "read_aloud_position"

        fun start(context: Context, sessionId: Long, positionUtf16: Int = 0) {
            val intent = Intent(context, ReadAloudPlaybackService::class.java)
                .setAction(ACTION_START)
                .putExtra(EXTRA_SESSION_ID, sessionId)
                .putExtra(EXTRA_POSITION, positionUtf16)
            ContextCompat.startForegroundService(context, intent)
        }
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val playbackGeneration = AtomicLong()
    private var retainedSessionId: Long? = null
    private var readerSession: ReadAloudReaderSession? = null
    private var snapshot: ReadAloudReaderSnapshot? = null
    private var speechItems = emptyList<ParagraphSpeechItem>()
    private var speechIndex = 0
    private var speechTextOffset = 0
    private var utteranceTextStart = 0
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var playing = false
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

    private val noisyReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) pausePlayback()
        }
    }

    override fun onCreate() {
        super.onCreate()
        activeService = this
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
        tts = TextToSpeech(this) { status ->
            mainHandler.post {
                if (status == TextToSpeech.SUCCESS && tts != null) {
                    ttsReady = true
                    tts?.setLanguage(Locale.getDefault())
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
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
                    if (snapshot != null) resumePlayback()
                } else {
                    showStatus("系统语音引擎初始化失败")
                    stopSelf()
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        when (intent?.action) {
            ACTION_START -> startSession(
                intent.getLongExtra(EXTRA_SESSION_ID, -1L),
                intent.getIntExtra(EXTRA_POSITION, 0),
            )
            ACTION_PAUSE -> pausePlayback()
            ACTION_RESUME -> resumePlayback()
            ACTION_PREVIOUS -> loadAdjacentChapter(next = false)
            ACTION_NEXT -> loadAdjacentChapter(next = true)
            ACTION_STOP -> stopSelf()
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

    private fun startSession(sessionId: Long, positionUtf16: Int) {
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
        val startPosition = positionUtf16.coerceIn(0, current.text.length)
        ReadAloudReaderHostRegistry.updateProgress(sessionId, startPosition)
        prepareSnapshot(current.copy(progressUtf16 = startPosition))
        resumePlayback()
    }

    private fun prepareSnapshot(value: ReadAloudReaderSnapshot) {
        playbackGeneration.incrementAndGet()
        tts?.stop()
        snapshot = value
        val displayItems = ReadAloudParagraphMapper.map(value)
        speechItems = ParagraphSpeechQueue.build(
            displayItems,
            TextToSpeech.getMaxSpeechInputLength(),
        )
        speechIndex = speechItems.indexOfFirst { item ->
            item.item.canonicalPositionAt(item.textStart + item.text.length) > value.progressUtf16
        }.let { if (it >= 0) it else speechItems.size }
        speechTextOffset = speechItems.getOrNull(speechIndex)?.let { item ->
            (value.progressUtf16 - item.item.canonicalPositionAt(item.textStart))
                .coerceIn(0, item.text.length)
        } ?: 0
        updateMediaMetadata()
        updateNotification()
    }

    private fun resumePlayback() {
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
        resumeOnFocusGain = false
        runCatching { wakeLock?.acquire() }
        updatePlaybackState(PlaybackStateCompat.STATE_PLAYING)
        if (ttsReady) speakCurrent()
    }

    private fun pausePlayback(abandonFocus: Boolean = true) {
        playing = false
        resumeOnFocusGain = false
        playbackGeneration.incrementAndGet()
        tts?.stop()
        runCatching { wakeLock?.takeIf { it.isHeld }?.release() }
        if (abandonFocus) {
            abandonAudioFocus()
        }
        updatePlaybackState(PlaybackStateCompat.STATE_PAUSED)
    }

    private fun speakCurrent() {
        if (!playing || !ttsReady) return
        val item = speechItems.getOrNull(speechIndex)
        if (item == null) {
            loadAdjacentChapter(next = true)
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
        val id = retainedSessionId ?: return
        ReadAloudReaderHostRegistry.updateProgress(id, position)
        snapshot = snapshot?.copy(progressUtf16 = position.coerceIn(0, snapshot?.text?.length ?: 0))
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
        tts?.stop()
        speechIndex = target
        speechTextOffset = 0
        if (continuePlayback) resumePlayback()
        else updatePlaybackState(PlaybackStateCompat.STATE_PAUSED)
    }

    private fun loadAdjacentChapter(next: Boolean) {
        val id = retainedSessionId ?: return
        val continuePlayback = playing
        playing = false
        playbackGeneration.incrementAndGet()
        tts?.stop()
        val requestGeneration = playbackGeneration.get()
        val host = ReadAloudReaderHostRegistry.current()?.takeIf {
            it.readAloudSnapshot()?.sessionId == id
        }
        val callback: (ReadAloudReaderSnapshot?) -> Unit = { loaded ->
            mainHandler.post {
                if (requestGeneration != playbackGeneration.get()) return@post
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
        val accepted = host?.let {
            if (next) it.requestNextReadAloudChapter(callback)
            else it.requestPreviousReadAloudChapter(callback)
        } ?: false
        if (accepted) return

        val session = readerSession ?: ReadAloudReaderHostRegistry.session(id) ?: run {
            stopSelf()
            return
        }
        lifecycleScope.launch(Dispatchers.IO) {
            val result = try {
                if (next) session.loadNext() else session.loadPrevious()
            } catch (cancelled: CancellationException) {
                throw cancelled
            }
            when (result) {
                is EngineResult.Success -> callback(result.value)
                is EngineResult.Failure -> callback(null)
            }
        }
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
        playing = false
        if (activeService === this) activeService = null
        runCatching { tts?.stop(); tts?.shutdown() }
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
