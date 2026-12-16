package app.badcat.client

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast

/** Confirmation gate for external URLs and supported online imports requested by source scripts. */
class SourceOpenUrlConfirmActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Accept both Badcat's current extras and the pinned Legado OpenUrlConfirmActivity keys.
        val rawUrl = intent.getStringExtra(EXTRA_URL)
            ?: intent.getStringExtra("uri")
            ?: intent.dataString.orEmpty()
        val bookSourceUrl = SourceExternalUrlPolicy.bookSourceImportUrl(rawUrl)
        val replaceRuleUrl = SourceExternalUrlPolicy.replaceRuleImportUrl(rawUrl)
        val importUrl = bookSourceUrl ?: replaceRuleUrl
        val uri = runCatching { Uri.parse(rawUrl) }.getOrNull()
        if (importUrl == null && (uri == null || !SourceExternalUrlPolicy.isSupported(rawUrl))) {
            Toast.makeText(this, "不支持打开此类链接", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        val isImport = importUrl != null
        AlertDialog.Builder(this)
            .setTitle(
                when {
                    bookSourceUrl != null -> "导入在线书源"
                    replaceRuleUrl != null -> "导入在线替换规则"
                    else -> "打开外部链接"
                },
            )
            .setMessage(
                if (isImport) "将从以下地址下载并导入内容：\n$importUrl"
                else rawUrl,
            )
            .setNegativeButton(android.R.string.cancel) { _, _ -> finish() }
            .setPositiveButton(if (isImport) "导入" else "打开") { _, _ ->
                when {
                    bookSourceUrl != null -> {
                        startActivity(
                            Intent(this, SourceCatalogActivity::class.java)
                                .putExtra(SourceCatalogActivity.EXTRA_NETWORK_IMPORT_URL, bookSourceUrl),
                        )
                        finish()
                    }
                    replaceRuleUrl != null -> {
                        startActivity(
                            Intent(this, ReplaceRuleActivity::class.java)
                                .putExtra(ReplaceRuleActivity.EXTRA_NETWORK_IMPORT_URL, replaceRuleUrl),
                        )
                        finish()
                    }
                    uri != null -> openExternal(uri)
                }
            }
            .setOnCancelListener { finish() }
            .show()
    }

    private fun openExternal(uri: Uri) {
        val mimeType = (intent.getStringExtra(EXTRA_MIME_TYPE) ?: intent.getStringExtra("mimeType"))
            ?.takeIf { it.isNotBlank() }
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            if (mimeType == null) data = uri else setDataAndType(uri, mimeType)
        }
        try {
            startActivity(viewIntent)
        } catch (_: Exception) {
            // Pinned OpenUrlConfirmDialog catches any Intent/handler failure.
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
