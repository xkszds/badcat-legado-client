package io.legado.app.service

internal data class ReadAloudEngineSelection(
    val httpTtsId: Long?,
    val systemEngineName: String?,
)

/** Mirrors pinned ReadAloud engine selection: numeric values identify HttpTTS; JSON values select system TTS. */
internal fun parseReadAloudEngineSelection(
    configured: String?,
    parseSystemEngine: (String) -> String?,
): ReadAloudEngineSelection {
    val value = configured?.takeIf { it.isNotBlank() }
        ?: return ReadAloudEngineSelection(null, null)
    val httpId = value.toLongOrNull()
    if (httpId != null) return ReadAloudEngineSelection(httpId, null)
    return ReadAloudEngineSelection(null, parseSystemEngine(value)?.takeIf { it.isNotBlank() })
}
