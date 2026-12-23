package app.badcat.client.runtime

/**
 * Source-compatible names used by the reader view while its layout model
 * exposes explicit layout-coordinate names. These aliases preserve one source
 * of truth and avoid copying selection offsets.
 */
internal typealias ViewConfiguration = android.view.ViewConfiguration

internal val LegadoPageTextSelection.startUtf16: Int
    get() = startLayoutUtf16

internal val LegadoPageTextSelection.endUtf16: Int
    get() = endLayoutUtf16
