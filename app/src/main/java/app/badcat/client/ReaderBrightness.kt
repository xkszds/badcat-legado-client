package app.badcat.client

/** Converts reader brightness preferences to the per-window Android brightness range. */
internal object ReaderBrightness {
    fun normalize(value: Float): Float = when {
        !value.isFinite() || value < 0f -> -1f
        else -> value.coerceIn(0.05f, 1f)
    }

    fun fromPercent(percent: Int): Float = percent.coerceIn(5, 100) / 100f

    fun toPercent(value: Float): Int {
        val normalized = normalize(value)
        return if (normalized < 0f) 50 else (normalized * 100f).toInt().coerceIn(5, 100)
    }
}
