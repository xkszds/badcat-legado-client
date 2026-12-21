package io.legado.app.constant

import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

object EventBus {
    const val MEDIA_BUTTON = "mediaButton"
    const val RECREATE = "RECREATE"
    const val UP_BOOKSHELF = "upBookToc"
    const val UP_BOOKS_TOC = "upBooksToc"
    const val BOOKSHELF_REFRESH = "bookshelfRefresh"
    const val ALOUD_STATE = "aloud_state"
    const val TTS_PROGRESS = "ttsStart"
    const val PARAGRAPH_TTS_START = "paragraphTtsStart"
    const val PARAGRAPH_TTS_STOP = "paragraphTtsStop"
    const val TEXT_CHAPTER_READY = "textChapterReady"
    const val READ_ALOUD_FOLLOW = "readAloudFollow"
    const val AUDIO_DS = "audioDs"
    const val READ_ALOUD_DS = "readAloudDs"
    const val AUDIO_CHAPTER_STOP = "audioChapterStop"
    const val READ_ALOUD_CHAPTER_STOP = "readAloudChapterStop"
    const val BATTERY_CHANGED = "batteryChanged"
    const val TIME_CHANGED = "timeChanged"
    const val UP_CONFIG = "upConfig"
    const val VIDEO_SUB_TITLE = "VideoSubTitle"
    const val AUDIO_SUB_TITLE = "audioSubTitle"
    const val AUDIO_STATE = "audioState"
    const val AUDIO_PROGRESS = "audioProgress"
    const val AUDIO_BUFFER_PROGRESS = "audioBufferProgress"
    const val AUDIO_SIZE = "audioSize"
    const val AUDIO_SPEED = "audioSpeed"
    const val AUDIO_CACHE_CHANGED = "audioCacheChanged"
    const val NOTIFY_MAIN = "notifyMain"
    const val WEB_SERVICE = "webService"
    const val MCP_SERVICE = "mcpService"
    const val UP_DOWNLOAD = "upDownload"
    const val UP_DOWNLOAD_STATE = "upDownloadState"
    const val SAVE_CONTENT = "saveContent"
    const val CHECK_SOURCE = "checkSource"
    const val CHECK_SOURCE_DONE = "checkSourceDone"
    const val TIP_COLOR = "tipColor"
    const val SOURCE_CHANGED = "sourceChanged"
    const val SEARCH_RESULT = "searchResult"
    const val UPDATE_READ_ACTION_BAR = "updateReadActionBar"
    const val UP_SEEK_BAR = "upSeekBar"
    const val READ_ALOUD_PLAY = "readAloudPlay"
    const val EXPORT_BOOK = "exportBook"
    const val UP_MANGA_CONFIG = "upMangaConfig"
    const val PLAY_MODE_CHANGED = "playModeChanged"
    const val REFRESH_BOOK_INFO = "refreshBookInfo"
    const val REFRESH_BOOK_CONTENT = "refreshBookContent"
    const val REFRESH_BOOK_TOC = "refreshBookToc"
    const val UP_VIDEO_INFO = "upVideoInfo"
    const val BOTTOM_BAR_SKIN = "bottomBarSkin"
    const val APP_LOG_UPDATED = "appLogUpdated"

    private val listeners = ConcurrentHashMap<String, CopyOnWriteArrayList<(Any?) -> Unit>>()

    fun register(event: String, listener: (Any?) -> Unit): AutoCloseable {
        val eventListeners = listeners.computeIfAbsent(event) { CopyOnWriteArrayList() }
        eventListeners.add(listener)
        return AutoCloseable {
            eventListeners.remove(listener)
            if (eventListeners.isEmpty()) listeners.remove(event, eventListeners)
        }
    }

    fun post(event: String, data: Any?) {
        listeners[event]?.forEach { listener -> listener(data) }
    }

    /**
     * Deliver an event to every current observer without allowing one observer failure
     * to suppress later observers. The caller owns reporting the returned failures.
     */
    fun postSafely(event: String, data: Any?): List<Exception> {
        val failures = mutableListOf<Exception>()
        listeners[event]?.forEach { listener ->
            try {
                listener(data)
            } catch (error: Exception) {
                failures += error
            }
        }
        return failures
    }
}
