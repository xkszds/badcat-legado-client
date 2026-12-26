package app.badcat.client.runtime

import java.util.Collections
import java.util.IdentityHashMap

/** Tracks independent owners that temporarily suspend automatic page turning. */
internal class LegadoPageAutoPauseOwners {
    private val owners = Collections.newSetFromMap(IdentityHashMap<Any, Boolean>())
    val isPaused: Boolean get() = owners.isNotEmpty()
    fun acquire(owner: Any): Boolean = owners.add(owner)
    fun release(owner: Any): Boolean = owners.remove(owner)
    fun clear() = owners.clear()
}
