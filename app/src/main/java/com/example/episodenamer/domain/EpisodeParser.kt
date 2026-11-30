package com.example.episodenamer.domain

/**
 * استخراج فصل و قسمت از نام فایل.
 *
 * فرمت‌های پشتیبانی‌شده (به ترتیب اولویت):
 *  1. S01E13 ، S1E13 ، s01e13 ، S01.E13 ، S01 - E13 ، S01E01E02 ، S01E01-E02
 *  2. Season 1 Episode 13 ، Season.2.Episode.05 ، Season 2, Ep 5 ، فصل 2 قسمت 5
 *  3. 1x13 ، 02x05
 *
 * الگوها طوری نوشته شده‌اند که اطلاعات فنی مثل 1080p ، x264 ، x265 ، 1920x1080
 * اشتباهاً به‌عنوان فصل/قسمت شناخته نشوند.
 */
object EpisodeParser {

    private val CODE = Regex(
        """(?<![0-9])s(\d{1,4})[\s._-]*e(\d{1,4})(?:[\s._-]?e(\d{1,4}))?(?![0-9])""",
        RegexOption.IGNORE_CASE
    )

    private val VERBOSE = Regex(
        """(?<!\p{L})(?:season|فصل)[\s._-]*(\d{1,4})[\s._,/\\-]*(?:episode|ep|قسمت|e)[\s._-]*(\d{1,4})(?![0-9])""",
        RegexOption.IGNORE_CASE
    )

    private val CROSS = Regex(
        """(?<![0-9A-Za-z])(\d{1,2})x(\d{1,3})(?![0-9])""",
        RegexOption.IGNORE_CASE
    )

    /** اگر فصل/قسمت پیدا نشود `null` برمی‌گرداند. */
    fun parse(fileName: String): EpisodeId? {
        val text = DigitNormalizer.toAscii(fileName)
        return match(CODE, text) ?: match(VERBOSE, text) ?: match(CROSS, text)
    }

    private fun match(pattern: Regex, text: String): EpisodeId? {
        val groups = pattern.find(text)?.groupValues ?: return null
        val season = groups[1].toIntOrNull() ?: return null
        val episode = groups[2].toIntOrNull() ?: return null
        val last = groups.getOrNull(3)?.toIntOrNull()
        return EpisodeId(season, episode, last?.takeIf { it > episode })
    }
}
