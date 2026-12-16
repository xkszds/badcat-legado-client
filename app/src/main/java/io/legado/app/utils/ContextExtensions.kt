package io.legado.app.utils

import android.app.Activity
import android.content.Context
import android.content.Intent
import java.io.File

val Context.externalCache: File
    get() = externalCacheDir ?: cacheDir

inline fun <reified A : Activity> Context.startActivity(
    configIntent: Intent.() -> Unit = {}
) {
    val intent = Intent(this, A::class.java).apply(configIntent)
    if (this !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    startActivity(intent)
}
