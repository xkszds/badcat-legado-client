package io.legado.app.help.http

/**
 * Pinned Legado request-method selector.
 *
 * AnalyzeUrl treats POST and HEAD specially; every other value falls back to GET.
 * Keep this enum's public names and order identical to the fixed upstream model.
 */
enum class RequestMethod {
    GET, POST, HEAD
}
