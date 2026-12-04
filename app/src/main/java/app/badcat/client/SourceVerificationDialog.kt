package app.badcat.client

import android.app.Activity
import android.app.AlertDialog
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.text.InputType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Foreground, cancellable UI endpoint for Legado's synchronous getVerificationCode() helper. */
internal suspend fun Activity.awaitSourceVerificationCode(sourceId: String, imageUrl: String): String =
    suspendCancellableCoroutine { continuation ->
        val main = Handler(Looper.getMainLooper())
        var dialog: AlertDialog? = null
        val show = Runnable {
            if (!continuation.isActive) return@Runnable
            if (isFinishing || isDestroyed) {
                continuation.resumeWithException(CancellationException("验证码页面已关闭"))
                return@Runnable
            }
            val safeUrl = CoverUrlPolicy.resolveAbsoluteHttpUrl(imageUrl)
            if (safeUrl == null) {
                continuation.resumeWithException(IllegalArgumentException("验证码图片地址必须是安全的绝对 HTTP(S) 地址"))
                return@Runnable
            }
            val image = ImageView(this).apply {
                contentDescription = "书源图片验证码"
                adjustViewBounds = true
                scaleType = ImageView.ScaleType.FIT_CENTER
            }
            val input = EditText(this).apply {
                hint = "请输入验证码"
                inputType = InputType.TYPE_CLASS_TEXT
                isSingleLine = true
            }
            val content = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dpVerification(20), dpVerification(12), dpVerification(20), dpVerification(4))
                addView(image, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dpVerification(180)))
                addView(TextView(this@awaitSourceVerificationCode).apply {
                    text = "验证码由当前书源页面请求，请核对图片后提交"
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(0, dpVerification(8), 0, dpVerification(4))
                })
                addView(input, LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            }
            val current = AlertDialog.Builder(this).setTitle("图片验证码").setView(content)
                .setPositiveButton("提交", null).setNegativeButton("取消", null).create()
            dialog = current
            current.setOnCancelListener {
                if (continuation.isActive) continuation.resumeWithException(CancellationException("用户取消验证码输入"))
            }
            current.setOnDismissListener {
                if (continuation.isActive) continuation.resumeWithException(CancellationException("验证码输入界面已关闭"))
            }
            current.setOnShowListener {
                current.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                    val answer = input.text?.toString()?.trim().orEmpty()
                    if (answer.isBlank()) input.error = "请输入验证码"
                    else if (continuation.isActive) {
                        continuation.resume(answer)
                        current.dismiss()
                    }
                }
            }
            current.setCanceledOnTouchOutside(false)
            current.show()
            current.window?.setLayout(
                (resources.displayMetrics.widthPixels * 0.90f).toInt(),
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
            BookCoverLoader.load(image, safeUrl.toExternalForm(), sourceId, showPlaceholder = false)
            input.requestFocus()
        }
        continuation.invokeOnCancellation { main.post { dialog?.dismiss() } }
        if (Looper.myLooper() == Looper.getMainLooper()) show.run() else main.post(show)
    }

private fun Activity.dpVerification(value: Int): Int =
    (value * resources.displayMetrics.density).toInt()
