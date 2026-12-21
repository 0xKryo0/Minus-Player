package com.minusplayer.app.playback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SubtitleFileMatcherTest {
    @Test
    fun matchesPlainSidecarAsEnglish() {
        assertEquals("en", SubtitleFileMatcher.languageForSidecar("Film.mkv", "Film.srt"))
    }

    @Test
    fun recognizesEnglishLanguageSuffixes() {
        assertEquals("en", SubtitleFileMatcher.languageForSidecar("Film.mkv", "Film.en.srt"))
        assertEquals("en", SubtitleFileMatcher.languageForSidecar("Film.mkv", "Film.eng.ass"))
        assertEquals("en", SubtitleFileMatcher.languageForSidecar("Film.mkv", "Film.English.vtt"))
    }

    @Test
    fun recognizesOtherLanguageSuffixes() {
        assertEquals("es", SubtitleFileMatcher.languageForSidecar("Film.mkv", "Film.es.srt"))
        assertEquals("pt-br", SubtitleFileMatcher.languageForSidecar("Film.mkv", "Film.pt-BR.srt"))
    }

    @Test
    fun ignoresUnrelatedFiles() {
        assertNull(SubtitleFileMatcher.languageForSidecar("Film.mkv", "Film-trailer.srt"))
        assertNull(SubtitleFileMatcher.languageForSidecar("Film.mkv", "Film.commentary.srt"))
        assertNull(SubtitleFileMatcher.languageForSidecar("Film.mkv", "Other.en.srt"))
        assertNull(SubtitleFileMatcher.languageForSidecar("Film.mkv", "Film.en.txt"))
    }

    @Test
    fun matchingIsCaseInsensitive() {
        assertEquals("en", SubtitleFileMatcher.languageForSidecar("FILM.MKV", "film.EN.SRT"))
    }
}
