package com.minusplayer.app.playback

/**
 * Matches only a subtitle whose filename belongs to the selected media file.
 *
 * Supported examples:
 *   Film.mkv + Film.srt       -> English default
 *   Film.mkv + Film.en.srt    -> English
 *   Film.mkv + Film.eng.ass   -> English
 *   Film.mkv + Film.es.srt    -> Spanish
 *
 * Unrelated files such as Film-trailer.srt or Film.commentary.srt are ignored.
 */
internal object SubtitleFileMatcher {
    private val supportedExtensions = setOf("srt", "ass", "ssa", "vtt", "ttml", "xml")
    private val englishAliases = setOf("en", "eng", "english")

    fun languageForSidecar(mediaName: String, subtitleName: String): String? {
        val mediaStem = mediaName.substringBeforeLast('.', mediaName)
        val subtitleExtension = subtitleName.substringAfterLast('.', "").lowercase()
        if (subtitleExtension !in supportedExtensions) return null

        val subtitleStem = subtitleName.substringBeforeLast('.', subtitleName)
        if (subtitleStem.equals(mediaStem, ignoreCase = true)) return "en"

        val prefix = "$mediaStem."
        if (!subtitleStem.startsWith(prefix, ignoreCase = true)) return null

        val suffix = subtitleStem.substring(prefix.length)
        if (suffix.isBlank() || suffix.contains('.')) return null
        val normalized = suffix.lowercase()
        if (normalized in englishAliases) return "en"

        // Accept standard two/three-letter language codes and BCP-47 tags.
        if (!normalized.matches(Regex("[a-z]{2,3}(-[a-z0-9]{2,8})*"))) return null
        return normalized
    }
}
