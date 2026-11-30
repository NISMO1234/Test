package com.example.episodenamer.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RenameEngineTest {

    private fun names(result: RenameResult) = result.renamed.map { it.newName }

    @Test
    fun exampleFromSpecification() {
        val input = """
            Vikings.S01E13.1080p.WEB-DL.x265.mkv
            Vikings.S01E14.720p.BluRay.x264.mp4
            Vikings.Season.2.Episode.05.HEVC.mkv
        """.trimIndent()

        val result = RenameEngine.process("Vikings", input)

        assertEquals(
            listOf("Vikings S01E13", "Vikings S01E14", "Vikings S02E05"),
            names(result)
        )
        assertTrue(result.unrecognized.isEmpty())
    }

    @Test
    fun sortsBySeasonThenEpisode() {
        val input = listOf(
            "Vikings.S02E01.mkv",
            "Vikings.S01E14.mkv",
            "Vikings.S01E02.mkv",
            "Vikings.S01E13.mkv"
        ).joinToString("\n")

        assertEquals(
            listOf("Vikings S01E02", "Vikings S01E13", "Vikings S01E14", "Vikings S02E01"),
            names(RenameEngine.process("Vikings", input))
        )
    }

    @Test
    fun reportsUnrecognizedLines() {
        val result = RenameEngine.process("Show", "random.file.mkv\nShow.S01E01.mkv")

        assertEquals(listOf("Show S01E01"), names(result))
        assertEquals(listOf("random.file.mkv"), result.unrecognized)
    }

    @Test
    fun ignoresBlankLinesAndWindowsLineEndings() {
        val result = RenameEngine.process("Show", "\r\n  Show.S01E02.mkv  \r\n\r\nShow.S01E01.mkv\r\n")

        assertEquals(listOf("Show S01E01", "Show S01E02"), names(result))
    }

    @Test
    fun flagsDuplicates() {
        val input = "Show.S01E01.720p.mkv\nShow.S01E01.1080p.mkv"

        val result = RenameEngine.process("Show", input)

        assertEquals(2, result.renamed.size)
        assertFalse(result.renamed[0].isDuplicate)
        assertTrue(result.renamed[1].isDuplicate)
    }

    @Test
    fun removesDuplicatesWhenRequested() {
        val input = "Show.S01E01.720p.mkv\nShow.S01E01.1080p.mkv\nShow.S01E02.mkv"

        val result = RenameEngine.process("Show", input, RenameOptions(removeDuplicates = true))

        assertEquals(listOf("Show S01E01", "Show S01E02"), names(result))
        assertEquals(1, result.removedDuplicates)
    }

    @Test
    fun keepsKnownExtensionOnlyWhenRequested() {
        val input = "Show.S01E01.1080p.MKV\nShow.S01E02.1080p"

        val withExt = RenameEngine.process("Show", input, RenameOptions(keepExtension = true))
        assertEquals(listOf("Show S01E01.mkv", "Show S01E02"), names(withExt))

        val withoutExt = RenameEngine.process("Show", input)
        assertEquals(listOf("Show S01E01", "Show S01E02"), names(withoutExt))
    }

    @Test
    fun removesIllegalCharactersFromSeriesName() {
        val result = RenameEngine.process("  Star Trek:   Discovery ", "x.S01E01.mkv")

        assertEquals(listOf("Star Trek Discovery S01E01"), names(result))
    }

    @Test
    fun multiEpisodeFileKeepsBothNumbers() {
        val result = RenameEngine.process("Show", "Show.S01E01E02.mkv")

        assertEquals(listOf("Show S01E01-E02"), names(result))
    }

    @Test
    fun emptyInputGivesEmptyResult() {
        assertTrue(RenameEngine.process("Show", "  \n \n").isEmpty)
    }

    @Test
    fun joinedNamesAreOnePerLine() {
        val result = RenameEngine.process("Show", "a.S01E02.mkv\na.S01E01.mkv")

        assertEquals("Show S01E01\nShow S01E02", result.joinedNames())
    }
}
