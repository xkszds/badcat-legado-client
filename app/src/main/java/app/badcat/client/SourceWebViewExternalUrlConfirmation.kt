package app.badcat.client

import android.app.Activity
import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast

/** Confirms source-requested external navigation before handing the URL to another app. */
internal object SourceWebViewExternalUrlConfirmation {
    fun show(activity: Activity, sourceName: String, url: String, mimeType: String?) {
        if (activity.isFinishing || activity.isDestroyed) return
        val displayName = sourceName.ifBlank { "当前书源" }
        AlertDialog.Builder(activity)
            .setTitle("打开外部链接")
            .setMessage("$displayName 请求打开以下链接：\n$url\n\n是否继续？")
            .setNegativeButton("取消", null)
            .setPositiveButton("继续打开") { _, _ ->
                if (activity.isFinishing || activity.isDestroyed) return@setPositiveButton
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    if (mimeType.isNullOrBlank()) data = Uri.parse(url)
                    else setDataAndType(Uri.parse(url), mimeType)
                }
                try {
                    activity.startActivity(intent)
                } catch (_: ActivityNotFoundException) {
                    Toast.makeText(activity, "没有可打开该链接的应用", Toast.LENGTH_LONG).show()
                } catch (_: SecurityException) {
                    Toast.makeText(activity, "系统拒绝打开该链接", Toast.LENGTH_LONG).show()
                }
            }
            .show()
    }
}
