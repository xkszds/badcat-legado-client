package app.badcat.client

import app.badcat.engine.ReadingEngine

/**
 * The app installs its already-created engine here so Glide's legacy GlideUrl
 * loader can resolve sourceOrigin without constructing a second transport graph.
 */
internal object BadcatReadingEngineRegistry {
    @Volatile
    private var currentEngine: ReadingEngine? = null

    fun install(engine: ReadingEngine) {
        currentEngine = engine
    }

    fun current(): ReadingEngine? = currentEngine
}
