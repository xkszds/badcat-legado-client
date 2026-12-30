package app.badcat.client

/**
 * Keeps pathological text away from Sora's native editor layout pipeline.
 * Large or combining-mark-heavy content stays on the existing EditText path.
 */
internal object ReplaceRuleEditorSafety {
    const val MAX_TEXT_LENGTH = 256 * 1024

    fun requiresFallback(text: CharSequence): Boolean {
        if (text.length > MAX_TEXT_LENGTH) return true
        var index = 0
        var combiningRun = 0
        var windowIndex = 0
        var windowSize = 0
        var combiningCount = 0
        val window = BooleanArray(64)
        while (index < text.length) {
            val codePoint = Character.codePointAt(text, index)
            val type = Character.getType(codePoint)
            val variationSelector = codePoint in 0xFE00..0xFE0F || codePoint in 0xE0100..0xE01EF
            val combining = !variationSelector && (
                type == Character.NON_SPACING_MARK.toInt() ||
                    type == Character.COMBINING_SPACING_MARK.toInt() ||
                    type == Character.ENCLOSING_MARK.toInt()
                )
            combiningRun = if (combining) combiningRun + 1 else 0
            if (combiningRun >= 8) return true
            if (windowSize == window.size) {
                if (window[windowIndex]) combiningCount--
            } else {
                windowSize++
            }
            window[windowIndex] = combining
            if (combining) combiningCount++
            windowIndex = (windowIndex + 1) % window.size
            if (combiningCount >= 16 && combiningCount * 10 >= windowSize * 3) return true
            index += Character.charCount(codePoint)
        }
        return false
    }
}
