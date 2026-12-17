package io.legado.app.help.glide

import com.bumptech.glide.load.model.Headers

/** Exposes AnalyzeUrl's live header map to Glide, matching the pinned Legado contract. */
class GlideHeaders(private val headers: MutableMap<String, String>) : Headers {
    override fun getHeaders(): MutableMap<String, String> = headers
}
