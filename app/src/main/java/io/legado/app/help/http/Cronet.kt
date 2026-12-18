package io.legado.app.help.http

/**
 * Lifecycle facade for the pinned Cronet native loader.
 * It intentionally does not own or construct an HTTP client; transport integration
 * is added through the existing per-proxy source client in the next migration slice.
 */
object Cronet {
    val loader: LoaderInterface by lazy { io.legado.app.lib.cronet.CronetLoader }

    fun preDownload() {
        loader.preDownload()
    }

    interface LoaderInterface {
        fun install(): Boolean
        fun preDownload()
    }
}
