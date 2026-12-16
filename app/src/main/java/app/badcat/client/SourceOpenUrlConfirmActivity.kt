package app.badcat.client

import android.app.Activity
import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast

/** Confirmation gate for external URLs requested by imported source scripts. */
class SourceOpenUrlConfirmActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val rawUrl = intent.getStringExtra(EXTRA_URL).orEmpty()
        val uri = runCatching { Uri.parse(rawUrl) }.getOrNull()
        if (uri == null || !isSupportedScheme(uri.scheme)) {
            Toast.makeText(this, "不支持打开此类链接", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        AlertDialog.Builder(this)
            .setTitle("打开外部链接")
            .setMessage(rawUrl)
            .setNegativeButton(android.R.string.cancel) { _, _ -> finish() }
            .setPositiveButton("打开") { _, _ -> openExternal(uri) }
            .setOnCancelListener { finish() }
            .show()
    }

    private fun openExternal(uri: Uri) {
        val mimeType = intent.getStringExtra(EXTRA_MIME_TYPE)?.takeIf { it.isNotBlank() }
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            if (mimeType == null) data = uri else setDataAndType(uri, mimeType)
        }
        try {
            startActivity(viewIntent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, "没有可打开此链接的应用", Toast.LENGTH_SHORT).show()
        } finally {
            finish()
        }
    }

    private fun isSupportedScheme(scheme: String?): Boolean =
        scheme.equals("http", ignoreCase = true) || scheme.equals("https", ignoreCase = true)

    companion object {
        const val EXTRA_URL = "source_open_url"
        const val EXTRA_MIME_TYPE = "source_open_mime_type"
    }
}
