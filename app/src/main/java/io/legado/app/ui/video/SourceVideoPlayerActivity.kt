package io.legado.app.ui.video

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.view.WindowManager
import android.widget.Toast
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import io.legado.app.help.exoplayer.ExoPlayerHelper
import io.legado.app.utils.GSON
import io.legado.app.utils.fromJsonObject

/**
 * Single-URL source video playback on the shared Media3/SourceRequestClient stack.
 * Float mode uses Android PiP; it never creates a second HTTP client or cookie owner.
 */
@UnstableApi
class SourceVideoPlayerActivity : Activity() {
    private var player: androidx.media3.exoplayer.ExoPlayer? = null
    private lateinit var playerView: PlayerView
    private var floatMode = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val url = intent.getStringExtra(EXTRA_URL)?.takeIf(String::isNotBlank)
        if (url == null) {
            finish()
            return
        }
        val titleText = intent.getStringExtra(EXTRA_TITLE).orEmpty()
        val headers = GSON.fromJsonObject<Map<String, String>>(
            intent.getStringExtra(EXTRA_HEADERS).orEmpty(),
        ).getOrNull().orEmpty()
        floatMode = intent.getBooleanExtra(EXTRA_FLOAT, false)
        title = titleText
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
        activePlayer.addListener(object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                Toast.makeText(
                    this@SourceVideoPlayerActivity,
                    error.localizedMessage ?: "视频播放失败",
                    Toast.LENGTH_LONG,
                ).show()
            }
        })
        activePlayer.setMediaItem(ExoPlayerHelper.createMediaItem(url, headers))
        activePlayer.prepare()
        activePlayer.playWhenReady = true
        updatePictureInPictureParams()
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
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N || !isInPictureInPictureMode) {
            player?.pause()
        }
        super.onStop()
    }

    override fun onDestroy() {
        if (::playerView.isInitialized) playerView.player = null
        player?.release()
        player = null
        super.onDestroy()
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
