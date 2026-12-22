package io.legado.app.constant

import android.content.Context
import android.provider.Settings
import io.legado.app.BuildConfig
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

fun interface LegadoDateFormatter { fun format(date: Date): String }

object AppConst {
    /** Menu item view classes whose parent popup frame uses the active theme background. */
    val menuViewNames = arrayOf(
        "com.android.internal.view.menu.ListMenuItemView",
        "androidx.appcompat.view.menu.ListMenuItemView"
    )
    const val UA_NAME = "User-Agent"
    const val imagePathKey = "imagePath"
    val fileNameFormat = org.apache.commons.lang3.time.FastDateFormat.getInstance("yy-MM-dd-HH-mm-ss")
    const val channelIdDownload = "channel_download"
    const val channelIdWeb = "channel_web"
    const val channelIdReadAloud = "channel_read_aloud"
    const val authority = BuildConfig.APPLICATION_ID + ".fileProvider"
    @Volatile private var appContext: Context? = null
    @Volatile private var cachedAndroidId: String? = null

    internal fun install(context: Context) {
        appContext = context.applicationContext
        cachedAndroidId = null
    }

    val androidId: String
        get() = cachedAndroidId ?: synchronized(this) {
            cachedAndroidId ?: run {
                val context = checkNotNull(appContext) { "Legado AppConst host is not initialized" }
                (Settings.System.getString(context.contentResolver, Settings.Secure.ANDROID_ID) ?: "null")
                    .also { cachedAndroidId = it }
            }
        }

    val dateFormat: LegadoDateFormatter = LegadoDateFormatter { date ->
        DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm", Locale.getDefault())
            .withZone(ZoneId.systemDefault()).format(date.toInstant())
    }
}
