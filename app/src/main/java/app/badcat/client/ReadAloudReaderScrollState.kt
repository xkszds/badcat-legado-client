package app.badcat.client

/** Coordinates manual navigation, programmatic restoration and speech-follow requests. */
internal class ReadAloudReaderScrollState {
    private var scrollGeneration = 0L
    private var speechGeneration = 0L
    var isProgrammatic = false
        private set

    fun invalidate() {
        scrollGeneration++
        speechGeneration++
        isProgrammatic = false
    }

    fun beginUserScroll() {
        invalidate()
    }

    fun beginProgrammaticScroll(): Long {
        speechGeneration++
        isProgrammatic = true
        return ++scrollGeneration
    }

    fun completeProgrammaticScroll(generation: Long): Boolean {
        if (generation != scrollGeneration || !isProgrammatic) return false
        isProgrammatic = false
        return true
    }

    fun requestSpeechFollow(): Long = ++speechGeneration

    fun isSpeechRequestCurrent(generation: Long): Boolean = generation == speechGeneration
}
