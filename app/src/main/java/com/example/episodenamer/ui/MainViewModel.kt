package com.example.episodenamer.ui

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.example.episodenamer.domain.RenameEngine
import com.example.episodenamer.domain.RenameOptions
import com.example.episodenamer.domain.RenameResult
import com.example.episodenamer.domain.RenamedFile
import com.example.episodenamer.util.FileRenamer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainViewModel(private val savedStateHandle: SavedStateHandle) : ViewModel() {

    var seriesName by mutableStateOf(savedStateHandle.get<String>(KEY_SERIES).orEmpty())
        private set

    var filesText by mutableStateOf(savedStateHandle.get<String>(KEY_FILES).orEmpty())
        private set

    var removeDuplicates by mutableStateOf(savedStateHandle.get<Boolean>(KEY_DEDUP) ?: false)
        private set

    var keepExtension by mutableStateOf(savedStateHandle.get<Boolean>(KEY_EXT) ?: false)
        private set

    private val fileUris = mutableStateMapOf<String, Uri>()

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

    val renamableCount: Int by derivedStateOf {
        result.renamed.count { fileUris.containsKey(it.original) }
    }

    private var lastCleared: Pair<String, String>? = null

    fun canRenameFile(originalName: String): Boolean = fileUris.containsKey(originalName)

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

    fun appendFiles(text: String): Int {
        val added = text.lineSequence().count { it.isNotBlank() }
        if (added == 0) return 0
        val separator = if (filesText.isEmpty() || filesText.endsWith("\n")) "" else "\n"
        onFilesTextChange(filesText + separator + text.trim('\r', '\n'))
        return added
    }

    fun appendPickedFiles(pairs: List<Pair<String, Uri>>): Int {
        if (pairs.isEmpty()) return 0
        for ((name, uri) in pairs) {
            fileUris[name] = uri
        }
        return appendFiles(pairs.joinToString("\n") { it.first })
    }

    private fun replaceFileNameInText(oldName: String, newName: String) {
        val updatedLines = filesText.lines().map { line ->
            if (line.trim() == oldName) newName else line
        }
        onFilesTextChange(updatedLines.joinToString("\n"))
    }

    suspend fun renameSingleFile(context: Context, file: RenamedFile): Boolean {
        val uri = fileUris[file.original] ?: return false
        val targetName = FileRenamer.buildPhysicalTargetName(file.original, file.newName)
        if (targetName == file.original) return true

        val res = withContext(Dispatchers.IO) {
            FileRenamer.renameUri(context, uri, targetName)
        }
        val newUri = res.getOrNull() ?: return false
        fileUris.remove(file.original)
        fileUris[targetName] = newUri
        replaceFileNameInText(file.original, targetName)
        return true
    }

    suspend fun renameAllFiles(context: Context): Pair<Int, Int> {
        val items = result.renamed.filter { fileUris.containsKey(it.original) }
        var success = 0
        var failed = 0
        val usedTargets = HashSet<String>()

        for (file in items) {
            val uri = fileUris[file.original] ?: continue
            val baseTarget = FileRenamer.buildPhysicalTargetName(file.original, file.newName)
            var finalTarget = baseTarget
            if (finalTarget != file.original && !usedTargets.add(finalTarget)) {
                val dot = baseTarget.lastIndexOf('.')
                val stem = if (dot > 0) baseTarget.substring(0, dot) else baseTarget
                val ext = if (dot > 0) baseTarget.substring(dot) else ""
                var counter = 2
                while (true) {
                    val candidate = "$stem ($counter)$ext"
                    if (usedTargets.add(candidate)) {
                        finalTarget = candidate
                        break
                    }
                    counter++
                }
            }

            if (finalTarget == file.original) {
                success++
                continue
            }

            val res = withContext(Dispatchers.IO) {
                FileRenamer.renameUri(context, uri, finalTarget)
            }
            val newUri = res.getOrNull()
            if (newUri != null) {
                fileUris.remove(file.original)
                fileUris[finalTarget] = newUri
                replaceFileNameInText(file.original, finalTarget)
                success++
            } else {
                failed++
            }
        }
        return success to failed
    }

    fun clearAll(): Boolean {
        if (!hasAnyInput) return false
        lastCleared = seriesName to filesText
        fileUris.clear()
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
