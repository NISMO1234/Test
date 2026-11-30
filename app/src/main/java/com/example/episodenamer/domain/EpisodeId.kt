package com.example.episodenamer.domain

/**
 * شناسهٔ یک قسمت: فصل + شماره قسمت.
 * [lastEpisode] فقط برای فایل‌های چندقسمتی مثل S01E01-E02 مقدار دارد.
 */
data class EpisodeId(
    val season: Int,
    val episode: Int,
    val lastEpisode: Int? = null
) : Comparable<EpisodeId> {

    /** مثال: S01E13  یا  S01E01-E02 (بدون وابستگی به Locale دستگاه) */
    fun toCode(): String = buildString {
        append('S').append(season.pad2())
        append('E').append(episode.pad2())
        if (lastEpisode != null && lastEpisode > episode) {
            append("-E").append(lastEpisode.pad2())
        }
    }

    override fun compareTo(other: EpisodeId): Int {
        val bySeason = season.compareTo(other.season)
        if (bySeason != 0) return bySeason
        val byEpisode = episode.compareTo(other.episode)
        if (byEpisode != 0) return byEpisode
        return (lastEpisode ?: episode).compareTo(other.lastEpisode ?: other.episode)
    }

    private fun Int.pad2(): String = toString().padStart(2, '0')
}
