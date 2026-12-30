package io.legado.app.help.source

import androidx.collection.LruCache
import io.legado.app.utils.InfoMap

/** Shared explore-filter state cache formerly owned by the ExploreAdapter UI class. */
object ExploreInfoMapStore {
    val exploreInfoMapList = LruCache<String, InfoMap>(99)
}
