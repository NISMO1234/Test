package com.example.episodenamer.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EpisodeParserTest {

    private fun id(season: Int, episode: Int, last: Int? = null) = EpisodeId(season, episode, last)

    @Test
    fun standardReleaseNames() {
        assertEquals(id(1, 13), EpisodeParser.parse("Vikings.S01E13.1080p.WEB-DL.x265.mkv"))
        assertEquals(id(1, 14), EpisodeParser.parse("Vikings.S01E14.720p.BluRay.x264.mp4"))
        assertEquals(id(2, 10), EpisodeParser.parse("Show.s2e10.720p.x265"))
    }

    @Test
    fun codeWithSeparators() {
        assertEquals(id(1, 3), EpisodeParser.parse("Show.S1E3.mkv"))
        assertEquals(id(1, 13), EpisodeParser.parse("Show.S01.E13.mkv"))
        assertEquals(id(1, 13), EpisodeParser.parse("Show S01 - E13"))
    }

    @Test
    fun verboseFormats() {
        assertEquals(id(2, 5), EpisodeParser.parse("Vikings.Season.2.Episode.05.HEVC.mkv"))
        assertEquals(id(1, 13), EpisodeParser.parse("Show Season 1 Episode 13"))
        assertEquals(id(2, 5), EpisodeParser.parse("Show - Season 2, Episode 5 - Title"))
        assertEquals(id(3, 7), EpisodeParser.parse("Show Season 03 Ep. 07"))
        assertEquals(id(1, 13), EpisodeParser.parse("Show.Season1.Episode13"))
    }

    @Test
    fun crossFormat() {
        assertEquals(id(1, 13), EpisodeParser.parse("Show.1x13.720p.mkv"))
        assertEquals(id(2, 5), EpisodeParser.parse("Show 02x05 HDTV"))
        assertEquals(id(10, 1), EpisodeParser.parse("Show 10x01"))
    }

    @Test
    fun multiEpisodeFiles() {
        assertEquals(id(1, 1, 2), EpisodeParser.parse("Show.S01E01E02.mkv"))
        assertEquals(id(1, 1, 2), EpisodeParser.parse("Show.S01E01-E02.mkv"))
    }

    @Test
    fun technicalInfoIsNotMistakenForEpisode() {
        assertNull(EpisodeParser.parse("Show.1920x1080.mkv"))
        assertNull(EpisodeParser.parse("Show.1280x720.x264.mkv"))
        assertNull(EpisodeParser.parse("Show.1080p.x265-GRP"))
        assertEquals(id(1, 5), EpisodeParser.parse("Show 720x480 1x05"))
        assertEquals(id(1, 5), EpisodeParser.parse("Show.WEB-DL.DD5.1.H.264.1x05"))
    }

    @Test
    fun titlesContainingNumbers() {
        assertEquals(id(2, 3), EpisodeParser.parse("9-1-1.S02E03.1080p"))
        assertEquals(id(2, 3), EpisodeParser.parse("The.100.S02E03.720p"))
        assertEquals(id(1, 5), EpisodeParser.parse("24.S01E05.720p"))
    }

    @Test
    fun persianDigitsAndKeywords() {
        assertEquals(id(2, 5), EpisodeParser.parse("فصل ۲ قسمت ۵"))
        assertEquals(id(1, 13), EpisodeParser.parse("Show.S۰۱E۱۳.mkv"))
    }

    @Test
    fun unrecognizedNames() {
        assertNull(EpisodeParser.parse("Show.Ep05.mkv"))
        assertNull(EpisodeParser.parse("Show.S01.Complete.1080p"))
        assertNull(EpisodeParser.parse("random file name.mkv"))
    }

    @Test
    fun episodeCodeFormatting() {
        assertEquals("S01E13", id(1, 13).toCode())
        assertEquals("S10E105", id(10, 105).toCode())
        assertEquals("S01E01-E02", id(1, 1, 2).toCode())
    }
}
