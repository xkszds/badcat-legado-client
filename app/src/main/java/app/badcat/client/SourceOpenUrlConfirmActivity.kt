package app.badcat.client

import android.app.Activity
import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast

/** Confirmation gate for external URLs and supported online-import links requested by source scripts. */
class SourceOpenUrlConfirmActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val rawUrl = intent.getStringExtra(EXTRA_URL).orEmpty()
        val uri = runCatching { Uri.parse(rawUrl) }.getOrNull()
        val sourceImportUrl = SourceExternalUrlPolicy.bookSourceImportUrl(rawUrl)
        if (sourceImportUrl != null) {
            confirmBookSourceImport(sourceImportUrl)
            return
        }
        if (uri == null || !SourceExternalUrlPolicy.isSupported(rawUrl)) {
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

    private fun confirmBookSourceImport(sourceUrl: String) {
        AlertDialog.Builder(this)
            .setTitle("导入书源")
            .setMessage("书源数据地址：\n$sourceUrl\n\n是否打开书源管理并导入？")
            .setNegativeButton(android.R.string.cancel) { _, _ -> finish() }
            .setPositiveButton("继续") { _, _ ->
                startActivity(
                    Intent(this, SourceCatalogActivity::class.java)
                        .putExtra(SourceCatalogActivity.EXTRA_NETWORK_IMPORT_URL, sourceUrl),
                )
                finish()
            }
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

    companion object {
        const val EXTRA_URL = "source_open_url"
        const val EXTRA_MIME_TYPE = "source_open_mime_type"
    }
}
