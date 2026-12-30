package io.legado.app.ui.video

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.SharedPreferences
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.view.WindowManager
import android.widget.Toast
import androidx.media3.common.PlaybackException
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import java.security.MessageDigest
import io.legado.app.help.exoplayer.ExoPlayerHelper
import io.legado.app.utils.GSON
import io.legado.app.utils.fromJsonObject

/**
 * Source video playback, including JSON URL playlists, on the shared Media3/SourceRequestClient stack.
 * Float mode uses Android PiP; it never creates a second HTTP client or cookie owner.
 */
@UnstableApi
class SourceVideoPlayerActivity : Activity() {
    private var player: androidx.media3.exoplayer.ExoPlayer? = null
    private lateinit var playerView: PlayerView
    private var mediaSession: MediaSessionCompat? = null
    private var progressPreferences: SharedPreferences? = null
    private var progressKey: String? = null
    private var titleText: String = ""
    private var floatMode = false

    private val playerListener = object : Player.Listener {
        override fun onPlayerError(error: PlaybackException) {
            Toast.makeText(
                this@SourceVideoPlayerActivity,
                error.localizedMessage ?: "视频播放失败",
                Toast.LENGTH_LONG,
            ).show()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_ENDED) clearProgress()
            updateMediaSession()
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            updateMediaSession()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            updateMediaSession()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val url = intent.getStringExtra(EXTRA_URL)?.takeIf(String::isNotBlank)
        if (url == null) {
            finish()
            return
        }
        titleText = intent.getStringExtra(EXTRA_TITLE).orEmpty()
        val sourceKey = intent.getStringExtra(EXTRA_SOURCE_KEY)
        val headers = GSON.fromJsonObject<Map<String, String>>(
            intent.getStringExtra(EXTRA_HEADERS).orEmpty(),
        ).getOrNull().orEmpty()
        floatMode = intent.getBooleanExtra(EXTRA_FLOAT, false)
        title = titleText
        progressPreferences = getSharedPreferences("source_video_progress", MODE_PRIVATE)
        progressKey = createProgressKey(sourceKey, url)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        playerView = PlayerView(this).apply {
            useController = true
            setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
            contentDescription = titleText
        }
        setContentView(playerView)

        val activePlayer = try {
            ExoPlayerHelper.createHttpExoPlayer(this)
        } catch (error: Exception) {
            Toast.makeText(this, error.localizedMessage ?: "视频播放器初始化失败", Toast.LENGTH_LONG).show()
            finish()
            return
        }
        player = activePlayer
        playerView.player = activePlayer
        activePlayer.addListener(playerListener)
        val playlist = ExoPlayerHelper.getMediaSource(this, url, headers)
        if (playlist != null) {
            activePlayer.setMediaSource(playlist)
        } else {
            activePlayer.setMediaItem(ExoPlayerHelper.createMediaItem(url, headers))
        }
        restoreProgress(activePlayer)
        attachMediaSession(activePlayer)
        activePlayer.prepare()
        activePlayer.playWhenReady = true
        updatePictureInPictureParams()
        updateMediaSession()
    }

    private fun updatePictureInPictureParams() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val builder = PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setAutoEnterEnabled(floatMode)
        }
        setPictureInPictureParams(builder.build())
    }

    @Suppress("DEPRECATION")
    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (floatMode && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !isInPictureInPictureMode) {
            enterPictureInPictureMode(
                PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9)).build(),
            )
        }
    }

    override fun onStop() {
        persistProgress()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N || !isInPictureInPictureMode) {
            player?.pause()
            updateMediaSession()
        }
        super.onStop()
    }

    override fun onDestroy() {
        persistProgress()
        player?.removeListener(playerListener)
        mediaSession?.isActive = false
        mediaSession?.release()
        mediaSession = null
        if (::playerView.isInitialized) playerView.player = null
        player?.release()
        player = null
        super.onDestroy()
    }

    private fun attachMediaSession(activePlayer: androidx.media3.exoplayer.ExoPlayer) {
        mediaSession = MediaSessionCompat(this, "SourceVideoPlayer").apply {
            setFlags(
                MediaSessionCompat.FLAG_HANDLES_MEDIA_BUTTONS or
                    MediaSessionCompat.FLAG_HANDLES_TRANSPORT_CONTROLS,
            )
            setCallback(object : MediaSessionCompat.Callback() {
                override fun onPlay() {
                    activePlayer.play()
                }

                override fun onPause() {
                    activePlayer.pause()
                }

                override fun onSeekTo(pos: Long) {
                    activePlayer.seekTo(pos)
                }

                override fun onSkipToNext() {
                    if (activePlayer.hasNextMediaItem()) activePlayer.seekToNext()
                }

                override fun onSkipToPrevious() {
                    if (activePlayer.hasPreviousMediaItem()) activePlayer.seekToPrevious()
                }
            })
            isActive = true
        }
    }

    private fun updateMediaSession() {
        val activePlayer = player ?: return
        val state = when {
            activePlayer.playbackState == Player.STATE_BUFFERING -> PlaybackStateCompat.STATE_BUFFERING
            activePlayer.isPlaying -> PlaybackStateCompat.STATE_PLAYING
            activePlayer.playbackState == Player.STATE_ENDED -> PlaybackStateCompat.STATE_STOPPED
            else -> PlaybackStateCompat.STATE_PAUSED
        }
        val actions = PlaybackStateCompat.ACTION_PLAY or
            PlaybackStateCompat.ACTION_PAUSE or
            PlaybackStateCompat.ACTION_PLAY_PAUSE or
            PlaybackStateCompat.ACTION_SEEK_TO or
            PlaybackStateCompat.ACTION_SKIP_TO_NEXT or
            PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS
        mediaSession?.setPlaybackState(
            PlaybackStateCompat.Builder()
                .setActions(actions)
                .setState(state, activePlayer.currentPosition, if (activePlayer.isPlaying) 1f else 0f)
                .build(),
        )
        val duration = activePlayer.duration.takeIf { it > 0L } ?: 0L
        mediaSession?.setMetadata(
            MediaMetadataCompat.Builder()
                .putString(MediaMetadataCompat.METADATA_KEY_TITLE, titleText)
                .putLong(MediaMetadataCompat.METADATA_KEY_DURATION, duration)
                .build(),
        )
    }

    private fun restoreProgress(activePlayer: androidx.media3.exoplayer.ExoPlayer) {
        val key = progressKey ?: return
        val preferences = progressPreferences ?: return
        val windowIndex = preferences.getInt("$key.window", 0)
        val positionMs = preferences.getLong("$key.position", 0L)
        if (positionMs > 0L && windowIndex >= 0) activePlayer.seekTo(windowIndex, positionMs)
    }

    private fun persistProgress() {
        val activePlayer = player ?: return
        val key = progressKey ?: return
        val preferences = progressPreferences ?: return
        if (activePlayer.playbackState == Player.STATE_ENDED) {
            clearProgress()
        } else if (activePlayer.mediaItemCount > 0) {
            preferences.edit()
                .putInt("$key.window", activePlayer.currentMediaItemIndex.coerceAtLeast(0))
                .putLong("$key.position", activePlayer.currentPosition.coerceAtLeast(0L))
                .apply()
        }
    }

    private fun clearProgress() {
        val key = progressKey ?: return
        progressPreferences?.edit()
            ?.remove("$key.window")
            ?.remove("$key.position")
            ?.apply()
    }

    private fun createProgressKey(sourceKey: String?, url: String): String {
        val bytes = MessageDigest.getInstance("SHA-256")
            .digest("${sourceKey.orEmpty()}\n$url".toByteArray(Charsets.UTF_8))
        return "video_" + bytes.joinToString("") { byte -> "%02x".format(byte.toInt() and 0xff) }
    }

    companion object {
        private const val EXTRA_URL = "sourceVideo.url"
        private const val EXTRA_TITLE = "sourceVideo.title"
        private const val EXTRA_SOURCE_KEY = "sourceVideo.sourceKey"
        private const val EXTRA_HEADERS = "sourceVideo.headers"
        private const val EXTRA_FLOAT = "sourceVideo.float"

        fun launch(context: Context, request: SourceVideoPlayerRequest) {
            val intent = Intent(context, SourceVideoPlayerActivity::class.java).apply {
                putExtra(EXTRA_URL, request.url)
                putExtra(EXTRA_TITLE, request.title)
                putExtra(EXTRA_SOURCE_KEY, request.sourceKey)
                putExtra(EXTRA_HEADERS, GSON.toJson(request.headers))
                putExtra(EXTRA_FLOAT, request.isFloat)
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}
