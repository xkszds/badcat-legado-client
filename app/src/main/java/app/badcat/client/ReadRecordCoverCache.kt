package app.badcat.client

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import app.badcat.client.runtime.BadcatReadingEngineFactory
import app.badcat.client.runtime.SharedPreferencesSourceHttpSettings
import com.bumptech.glide.Glide
import com.bumptech.glide.request.FutureTarget
import com.bumptech.glide.request.RequestOptions
import io.legado.app.data.appDb
import io.legado.app.data.entities.ReadRecord
import io.legado.app.utils.externalFiles
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import splitties.init.appCtx
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/** Persistent history-owned cover copies using the app's source-aware ReadingEngine path. */
object ReadRecordCoverCache {
    const val DIRECTORY = "readRecordCovers"
    private val root get() = File(appCtx.externalFiles, DIRECTORY)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val pending = ConcurrentHashMap.newKeySet<List<String>>()
    private val engine by lazy(LazyThreadSafetyMode.SYNCHRONIZED) { BadcatReadingEngineFactory(appCtx).create() }

    fun request(record: ReadRecord, sourceOrigin: String? = null): Job? {
        val path = record.coverUrl?.takeIf { it.isNotBlank() } ?: return null
        if (ownedFile(path)?.isFile == true) return null
        val local = File(path)
        if (local.isAbsolute && local.isFile) return null
        val sourceId = sourceOrigin?.takeIf { it.isNotBlank() } ?: return null
        val key = listOf(record.deviceId, record.bookName, record.author, path)
        if (!pending.add(key)) return null
        return scope.launch {
            var validation: FutureTarget<*>? = null
            var target: FutureTarget<File>? = null
            try {
                root.mkdirs()
                val settings = SharedPreferencesSourceHttpSettings(appCtx)
                val model = SourceCoverModel(sourceId, path, engine, appCtx.cacheDir) { isWifiConnected(appCtx) }
                val options = RequestOptions().set(SourceCoverModelLoader.loadOnlyWifiOption, settings.loadCoverOnlyWifi())
                val requestTarget = Glide.with(appCtx).asFile().load(model).apply(options).submit()
                target = requestTarget
                val downloaded = requestTarget.get(10, TimeUnit.SECONDS)
                val validationTarget = Glide.with(appCtx).load(downloaded).submit(1, 1)
                validation = validationTarget
                validationTarget.get(10, TimeUnit.SECONDS)
                appDb.runInTransaction {
                    val current = appDb.readRecordDao.getRecord(record.deviceId, record.bookName, record.author)
                    if (current?.coverUrl == path) {
                        val persistent = installPersistentCover(downloaded, root)
                        appDb.readRecordDao.updateCoverIfUnchanged(record.deviceId, record.bookName, record.author, path, persistent.absolutePath)
                    }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                // Keep the original URL; a later reading session can retry the copy.
            } finally {
                validation?.let { Glide.with(appCtx).clear(it) }
                target?.let { Glide.with(appCtx).clear(it) }
                pending.remove(key)
            }
        }
    }

    fun retainLocal(path: String?): String? {
        if (path.isNullOrBlank()) return path
        if (ownedFile(path)?.isFile == true) return path
        val source = File(path)
        if (!source.isAbsolute || !source.isFile) return path
        return runCatching { root.mkdirs(); installPersistentCover(source, root).absolutePath }.getOrDefault(path)
    }

    fun prune() = appDb.runInTransaction {
        val referenced = appDb.readRecordDao.all().mapNotNull { ownedFile(it.coverUrl)?.name }.toSet()
        root.listFiles()?.filter { it.isFile && it.name !in referenced }?.forEach(File::delete)
        Unit
    }

    private fun ownedFile(path: String?): File? {
        val file = path?.let(::File) ?: return null
        return file.takeIf { runCatching { it.canonicalFile.parentFile == root.canonicalFile }.getOrDefault(false) }
    }

    private fun installPersistentCover(source: File, directory: File): File {
        check(source.isFile && source.length() > 0L) { "ReadRecord cover source is empty" }
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(source.canonicalPath.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        val target = File(directory, "$digest.img")
        if (target.isFile && target.length() > 0L) return target
        val temporary = File(directory, "." + digest + "-" + System.nanoTime() + ".tmp")
        try {
            source.inputStream().buffered().use { input ->
                FileOutputStream(temporary).use { output -> input.copyTo(output); output.fd.sync() }
            }
            if (!temporary.renameTo(target) && (!target.isFile || target.length() == 0L)) error("Unable to install persistent ReadRecord cover")
        } finally { temporary.delete() }
        return target
    }

    private fun isWifiConnected(context: Context): Boolean {
        val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = manager.activeNetwork ?: return false
        val capabilities = manager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }
}
