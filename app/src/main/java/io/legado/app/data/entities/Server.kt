package io.legado.app.data.entities

import android.os.Parcelable
import androidx.room.Entity
import androidx.room.PrimaryKey
import io.legado.app.utils.GSON
import io.legado.app.utils.fromJsonObject
import kotlinx.parcelize.Parcelize
import org.json.JSONObject

/** Pinned Legado server configuration model. */
@Parcelize
@Entity(tableName = "servers")
data class Server(
    @PrimaryKey
    var id: Long = System.currentTimeMillis(),
    var name: String = "",
    var type: TYPE = TYPE.WEBDAV,
    var config: String? = null,
    var sortNumber: Int = 0,
) : Parcelable {
    enum class TYPE { WEBDAV }

    override fun hashCode(): Int = id.hashCode()
    override fun equals(other: Any?): Boolean = other is Server && id == other.id

    fun getConfigJsonObject(): JSONObject? = config?.let(::JSONObject)

    fun getWebDavConfig(): WebDavConfig? =
        if (type == TYPE.WEBDAV) GSON.fromJsonObject<WebDavConfig>(config).getOrNull() else null

    @Parcelize
    data class WebDavConfig(
        var url: String,
        var username: String,
        var password: String,
    ) : Parcelable
}
