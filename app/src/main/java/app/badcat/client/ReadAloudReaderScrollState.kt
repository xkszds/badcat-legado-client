package app.badcat.client

/** Invalidates stale speech-follow requests when the reader is manually navigated. */
internal class ReadAloudReaderScrollState {
    private var speechGeneration = 0L

    fun invalidate() {
        speechGeneration++
    }

    fun beginUserScroll() {
        invalidate()
    }

    fun requestSpeechFollow(): Long = ++speechGeneration

    fun isSpeechRequestCurrent(generation: Long): Boolean = generation == speechGeneration
}
