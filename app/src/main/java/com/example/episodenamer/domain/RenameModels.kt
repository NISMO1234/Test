package com.example.episodenamer.domain

/** تنظیمات پردازش. */
data class RenameOptions(
    /** اگر true باشد، قسمت‌های تکراری از خروجی حذف می‌شوند. */
    val removeDuplicates: Boolean = false,
    /** اگر true باشد، پسوند فایل (مثل .mkv) در خروجی حفظ می‌شود. */
    val keepExtension: Boolean = false
)

/** یک فایل شناسایی‌شده. */
data class RenamedFile(
    val original: String,
    val episode: EpisodeId,
    val newName: String,
    val isDuplicate: Boolean
)

data class RenameResult(
    /** مرتب‌شده بر اساس فصل و قسمت */
    val renamed: List<RenamedFile> = emptyList(),
    /** نام‌هایی که فصل/قسمت آن‌ها پیدا نشد (به همان ترتیب ورودی) */
    val unrecognized: List<String> = emptyList(),
    val removedDuplicates: Int = 0
) {
    val isEmpty: Boolean get() = renamed.isEmpty() && unrecognized.isEmpty()

    /** همهٔ نام‌های نهایی، هر کدام در یک خط (برای «کپی همه»). */
    fun joinedNames(): String = renamed.joinToString("\n") { it.newName }

    companion object {
        val EMPTY = RenameResult()
    }
}
