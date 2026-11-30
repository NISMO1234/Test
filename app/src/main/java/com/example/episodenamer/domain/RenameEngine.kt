package com.example.episodenamer.domain

/**
 * هستهٔ برنامه: نام سریال + چند نام فایل  →  نام‌های استاندارد و مرتب‌شده.
 * کاملاً مستقل از Android است و با تست واحد (JUnit) قابل بررسی است.
 */
object RenameEngine {

    private val ILLEGAL_FILE_CHARS = Regex("""[\\/:*?"<>|\u0000-\u001F]""")
    private val WHITESPACE = Regex("""\s+""")

    private val KNOWN_EXTENSIONS = setOf(
        "mkv", "mp4", "avi", "mov", "wmv", "flv", "webm", "m4v", "mpg", "mpeg",
        "ts", "m2ts", "ogm", "srt", "ass", "ssa", "sub", "idx", "vtt"
    )

    private class Parsed(val original: String, val episode: EpisodeId)

    fun process(
        seriesName: String,
        rawInput: String,
        options: RenameOptions = RenameOptions()
    ): RenameResult {
        val series = sanitizeSeriesName(seriesName)

        val lines = rawInput.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()
        if (lines.isEmpty()) return RenameResult.EMPTY

        val parsed = ArrayList<Parsed>(lines.size)
        val unrecognized = ArrayList<String>()
        for (line in lines) {
            val id = EpisodeParser.parse(line)
            if (id != null) parsed += Parsed(line, id) else unrecognized += line
        }

        // sortedBy پایدار است: اگر دو قسمت یکسان باشند ترتیب ورودی حفظ می‌شود.
        val sorted = parsed.sortedBy { it.episode }

        val seen = HashSet<EpisodeId>()
        val renamed = ArrayList<RenamedFile>(sorted.size)
        var removed = 0
        for (item in sorted) {
            val isDuplicate = !seen.add(item.episode)
            if (isDuplicate && options.removeDuplicates) {
                removed++
                continue
            }
            val extension = if (options.keepExtension) extensionOf(item.original) else null
            val name = buildString {
                if (series.isNotEmpty()) append(series).append(' ')
                append(item.episode.toCode())
                if (extension != null) append('.').append(extension)
            }
            renamed += RenamedFile(item.original, item.episode, name, isDuplicate)
        }

        return RenameResult(renamed, unrecognized, removed)
    }

    /** نویسه‌های غیرمجاز در نام فایل (مثل : و /) حذف و فاصله‌ها یکدست می‌شوند. */
    fun sanitizeSeriesName(raw: String): String =
        raw.replace(ILLEGAL_FILE_CHARS, " ")
            .replace(WHITESPACE, " ")
            .trim()

    /** فقط پسوندهای شناخته‌شدهٔ ویدیو/زیرنویس؛ تا بخشی از نام به‌اشتباه پسوند حساب نشود. */
    private fun extensionOf(fileName: String): String? {
        val dot = fileName.lastIndexOf('.')
        if (dot < 0 || dot == fileName.lastIndex) return null
        val ext = fileName.substring(dot + 1).lowercase()
        return ext.takeIf { it in KNOWN_EXTENSIONS }
    }
}
