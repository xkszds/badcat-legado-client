package app.badcat.engine

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonDeserializer
import com.google.gson.JsonElement
import com.google.gson.internal.LinkedTreeMap
import com.google.gson.Strictness
import com.google.gson.reflect.TypeToken
import java.lang.reflect.Type
import kotlin.math.ceil

/**
 * The WebJS result decoders used by AnalyzeRule call the application's default GSON,
 * not JsonParser.parseString(). Keep its LEGACY_STRICT syntax and the relevant
 * StringJsonDeserializer / MapDeserializerDoubleAsIntFix behavior at this boundary.
 */
internal object LegadoGsonCompatibility {
    private val mapType: Type = object : TypeToken<Map<String?, Any?>?>() {}.type
    private val rawMapArrayType: Type =
        TypeToken.getParameterized(List::class.java, Map::class.java).type
    private val stringArrayType: Type =
        TypeToken.getParameterized(List::class.java, String::class.java).type
    private val sourceHeaderMapType: Type =
        TypeToken.getParameterized(Map::class.java, String::class.java, String::class.java).type

    private val gson: Gson = GsonBuilder()
        .registerTypeAdapter(
            String::class.java,
            JsonDeserializer<String?> { json, _, _ ->
                when {
                    json.isJsonNull -> null
                    json.isJsonPrimitive -> json.asString
                    else -> json.toString()
                }
            },
        )
        .registerTypeAdapter(
            mapType,
            JsonDeserializer<Map<String, Any?>?> { json, _, _ ->
                @Suppress("UNCHECKED_CAST")
                readMapValue(json) as? Map<String, Any?>
            },
        )
        .setObjectToNumberStrategy(com.google.gson.ToNumberPolicy.LONG_OR_DOUBLE)
        .setStrictness(Strictness.LEGACY_STRICT)
        .create()

    /** GSON.fromJsonObject<Map<String, Any?>>() counterpart; invalid/non-object JSON yields null. */
    fun parseWebJsObject(json: String): Map<String, Any?>? =
        runCatching {
            gson.fromJson<Any?>(json, mapType) as? Map<String, Any?>
        }.getOrNull()

    /**
     * GSON.fromJsonArray<Map<String, Any?>>() counterpart. Upstream's helper rejects
     * the entire array when any element is null; it does not filter null rows.
     */
    fun parseWebJsObjectArray(json: String): List<Map<String, Any?>>? =
        runCatching {
            val values = gson.fromJson<List<Map<String, Any?>?>>(json, rawMapArrayType)
                ?: return@runCatching null
            if (values.any { it == null }) null else values.filterNotNull()
        }.getOrNull()

    /**
     * GSON.fromJsonArray<String>() counterpart, including StringJsonDeserializer:
     * primitives stringify, object/array values retain compact JSON, and any null
     * item invalidates the whole array.
     */
    fun parseWebJsStringArray(json: String): List<String>? =
        runCatching {
            val values = gson.fromJson<List<String?>>(json, stringArrayType)
                ?: return@runCatching null
            if (values.any { it == null }) null else values.filterNotNull()
        }.getOrNull()

    /**
     * BaseSource.getHeaderMap() uses GSON.fromJsonObject<Map<String, String>>().
     * Keep its LEGACY_STRICT syntax and StringJsonDeserializer semantics here;
     * callers stringify nullable values only after AnalyzeUrl.init() reads them.
     */
    fun parseSourceHeaderMap(json: String): Map<String, String?>? =
        runCatching {
            gson.fromJson<Map<String, String?>>(json, sourceHeaderMapType)
        }.getOrNull()

    /**
     * Pinned MapDeserializerDoubleAsIntFix recursively converts integral doubles to
     * Long using ceil(number) == number.toLong(), including its negative-fraction edge.
     */
    private fun readMapValue(json: JsonElement): Any? = when {
        json.isJsonNull -> null
        json.isJsonArray -> json.asJsonArray.map(::readMapValue)
        json.isJsonObject -> LinkedTreeMap<String, Any?>().apply {
            json.asJsonObject.entrySet().forEach { (key, value) ->
                put(key, readMapValue(value))
            }
        }
        json.isJsonPrimitive -> {
            val primitive = json.asJsonPrimitive
            when {
                primitive.isBoolean -> primitive.asBoolean
                primitive.isString -> primitive.asString
                primitive.isNumber -> {
                    val number = primitive.asNumber
                    if (ceil(number.toDouble()) == number.toLong().toDouble()) {
                        number.toLong()
                    } else {
                        number.toDouble()
                    }
                }
                else -> null
            }
        }
        else -> null
    }
}
