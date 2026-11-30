package com.example.episodenamer.ui

import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.example.episodenamer.domain.RenameEngine
import com.example.episodenamer.domain.RenameOptions
import com.example.episodenamer.domain.RenameResult

/**
 * وضعیت صفحه. ورودی‌ها در [SavedStateHandle] هم ذخیره می‌شوند تا با چرخش صفحه
 * یا بسته‌شدن پردازش توسط سیستم از دست نروند. نتیجه همیشه از روی ورودی‌ها
 * محاسبه می‌شود (derived)، پس هیچ‌وقت با ورودی ناهماهنگ نیست.
 */
class MainViewModel(private val savedStateHandle: SavedStateHandle) : ViewModel() {

    var seriesName by mutableStateOf(savedStateHandle.get<String>(KEY_SERIES).orEmpty())
        private set

    var filesText by mutableStateOf(savedStateHandle.get<String>(KEY_FILES).orEmpty())
        private set

    var removeDuplicates by mutableStateOf(savedStateHandle.get<Boolean>(KEY_DEDUP) ?: false)
        private set

    var keepExtension by mutableStateOf(savedStateHandle.get<Boolean>(KEY_EXT) ?: false)
        private set

    val showSeriesNameError: Boolean by derivedStateOf {
        filesText.isNotBlank() && seriesName.isBlank()
    }

    val hasAnyInput: Boolean by derivedStateOf {
        seriesName.isNotEmpty() || filesText.isNotEmpty()
    }

    val result: RenameResult by derivedStateOf {
        if (seriesName.isBlank()) {
            RenameResult.EMPTY
        } else {
            RenameEngine.process(
                seriesName = seriesName,
                rawInput = filesText,
                options = RenameOptions(
                    removeDuplicates = removeDuplicates,
                    keepExtension = keepExtension
                )
            )
        }
    }

    private var lastCleared: Pair<String, String>? = null

    fun onSeriesNameChange(value: String) {
        seriesName = value
        savedStateHandle[KEY_SERIES] = value
    }

    fun onFilesTextChange(value: String) {
        filesText = value
        savedStateHandle[KEY_FILES] = value
    }

    fun onRemoveDuplicatesChange(value: Boolean) {
        removeDuplicates = value
        savedStateHandle[KEY_DEDUP] = value
    }

    fun onKeepExtensionChange(value: Boolean) {
        keepExtension = value
        savedStateHandle[KEY_EXT] = value
    }

    /** متن (یک یا چند خط) را به انتهای فهرست فایل‌ها اضافه می‌کند. تعداد خط‌های اضافه‌شده را برمی‌گرداند. */
    fun appendFiles(text: String): Int {
        val added = text.lineSequence().count { it.isNotBlank() }
        if (added == 0) return 0
        val separator = if (filesText.isEmpty() || filesText.endsWith("\n")) "" else "\n"
        onFilesTextChange(filesText + separator + text.trim('\r', '\n'))
        return added
    }

    /** همهٔ ورودی‌ها را پاک می‌کند؛ اگر چیزی برای پاک‌کردن نبود false برمی‌گرداند. */
    fun clearAll(): Boolean {
        if (!hasAnyInput) return false
        lastCleared = seriesName to filesText
        onSeriesNameChange("")
        onFilesTextChange("")
        return true
    }

    fun undoClear() {
        val previous = lastCleared ?: return
        onSeriesNameChange(previous.first)
        onFilesTextChange(previous.second)
        lastCleared = null
    }

    private companion object {
        const val KEY_SERIES = "series_name"
        const val KEY_FILES = "files_text"
        const val KEY_DEDUP = "remove_duplicates"
        const val KEY_EXT = "keep_extension"
    }
}
