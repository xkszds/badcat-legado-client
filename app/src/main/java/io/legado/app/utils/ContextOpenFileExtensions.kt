package io.legado.app.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import io.legado.app.constant.AppConst
import java.io.File

fun Context.openFileUri(uri: Uri, type: String? = null) {
    val contentUri = if (uri.scheme == "content") uri else {
        FileProvider.getUriForFile(this, AppConst.authority, File(uri.path!!))
    }
    val intent = Intent(Intent.ACTION_VIEW).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        setDataAndType(contentUri, type ?: IntentType.from(contentUri))
    }
    runCatching { startActivity(intent) }
        .onFailure { toastOnUi(it.localizedMessage ?: it.stackTraceToString()) }
}
