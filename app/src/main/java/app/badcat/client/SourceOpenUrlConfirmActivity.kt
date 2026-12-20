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
        val sourceOrigin = (intent.getStringExtra(EXTRA_SOURCE_ORIGIN) ?: intent.getStringExtra("sourceOrigin")).orEmpty()
        val sourceName = (intent.getStringExtra(EXTRA_SOURCE_NAME) ?: intent.getStringExtra("sourceName")).orEmpty()
        val sourceType = intent.getIntExtra(
            EXTRA_SOURCE_TYPE,
            intent.getIntExtra("sourceType", io.legado.app.constant.SourceType.book),
        )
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
                    else -> sourceName.takeIf(String::isNotBlank)?.let { "打开外部链接 · $it" } ?: "打开外部链接"
                },
            )
            .setMessage(
                buildString {
                    append(if (isImport) "将从以下地址下载并导入内容：\n$importUrl" else rawUrl)
                    if (sourceName.isNotBlank()) append("\n来源：").append(sourceName)
                },
            )
            .setNegativeButton(android.R.string.cancel) { _, _ -> finish() }
            .apply {
                if (sourceOrigin.isNotBlank()) {
                    setNeutralButton("书源管理") { _, _ -> showSourceActions(sourceOrigin, sourceName, sourceType) }
                }
            }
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

    private fun showSourceActions(sourceOrigin: String, sourceName: String, sourceType: Int) {
        AlertDialog.Builder(this)
            .setTitle(sourceName.ifBlank { "书源管理" })
            .setItems(arrayOf("禁用此书源", "删除此书源")) { _, which ->
                if (which == 0) {
                    performSourceMutation("已禁用书源") {
                        io.legado.app.help.source.SourceHelp.enableSource(sourceOrigin, sourceType, false)
                    }
                } else {
                    AlertDialog.Builder(this)
                        .setMessage("确定删除书源：$sourceName？")
                        .setNegativeButton(android.R.string.cancel, null)
                        .setPositiveButton("删除") { _, _ ->
                            performSourceMutation("已删除书源") {
                                io.legado.app.help.source.SourceHelp.deleteSource(sourceOrigin, sourceType)
                            }
                        }
                        .show()
                }
            }
            .show()
    }

    private fun performSourceMutation(successMessage: String, mutation: () -> Unit) {
        Thread {
            val result = runCatching(mutation)
            runOnUiThread {
                if (isFinishing) return@runOnUiThread
                if (result.isSuccess) {
                    Toast.makeText(this, successMessage, Toast.LENGTH_SHORT).show()
                    finish()
                } else {
                    Toast.makeText(this, result.exceptionOrNull()?.localizedMessage ?: "书源操作失败", Toast.LENGTH_LONG).show()
                }
            }
        }.start()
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
        const val EXTRA_SOURCE_ORIGIN = "source_origin"
        const val EXTRA_SOURCE_NAME = "source_name"
        const val EXTRA_SOURCE_TYPE = "source_type"
    }
}
