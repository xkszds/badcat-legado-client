package app.badcat.client

import android.content.Context
import app.badcat.client.storage.LegadoRoomBookSourceCatalog
import app.badcat.engine.BookSourceCatalog
import app.badcat.engine.EngineResult

/** Compatibility facade. Room is the only live BookSource writer; the old AtomicFile is migration input only. */
class FileBookSourceCatalog(context: Context) : BookSourceCatalog {
 private val room=LegadoRoomBookSourceCatalog(context.applicationContext)
 override suspend fun all()=room.all()
 suspend fun rawJson(sourceId:String):EngineResult<String?> = room.rawJson(sourceId)
 suspend fun importJson(json:String):EngineResult<Int> = room.importJson(json)
 suspend fun setEnabled(sourceId:String,enabled:Boolean):EngineResult<Unit> = room.setEnabled(sourceId,enabled)
 suspend fun remove(sourceId:String):EngineResult<Boolean> = room.remove(sourceId)
 suspend fun removeAll(sourceIds:Collection<String>):EngineResult<Int> = room.removeAll(sourceIds)
 suspend fun adjustSortNumber():EngineResult<Unit> = room.adjustSortNumber()
 suspend fun exportJson():EngineResult<String> = room.exportJson()
}
