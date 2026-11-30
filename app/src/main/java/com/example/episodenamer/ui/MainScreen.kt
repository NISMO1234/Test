package com.example.episodenamer.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.episodenamer.R
import com.example.episodenamer.domain.EpisodeId
import com.example.episodenamer.domain.RenamedFile
import com.example.episodenamer.ui.theme.EpisodeNamerTheme
import com.example.episodenamer.util.ClipboardHelper
import com.example.episodenamer.util.FileRenamer
import com.example.episodenamer.util.PickedFileNames
import com.example.episodenamer.util.toPersianDigits
import kotlinx.coroutines.launch

@Composable
fun MainScreen(viewModel: MainViewModel = viewModel()) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var isRenaming by remember { mutableStateOf(false) }

    fun showMessage(message: String, actionLabel: String? = null, onAction: () -> Unit = {}) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val outcome = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = actionLabel,
                duration = SnackbarDuration.Short
            )
            if (outcome == SnackbarResult.ActionPerformed) onAction()
        }
    }

    val pickFiles = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        val pairs = uris.mapNotNull { uri ->
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            PickedFileNames.displayName(context, uri)?.let { name -> name to uri }
        }
        if (pairs.isNotEmpty()) {
            viewModel.appendPickedFiles(pairs)
            showMessage(context.getString(R.string.files_added, pairs.size.toPersianDigits()))
        }
    }

    val pickFolder = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri: Uri? ->
        if (treeUri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            val pairs = FileRenamer.listFolderFiles(context, treeUri)
            if (pairs.isNotEmpty()) {
                viewModel.appendPickedFiles(pairs)
                showMessage(context.getString(R.string.files_added, pairs.size.toPersianDigits()))
            } else {
                showMessage("فایلی در این پوشه پیدا نشد")
            }
        }
    }

    val result = viewModel.result
    val seasons = remember(result) { result.renamed.groupBy { it.episode.season } }

    val onPaste: () -> Unit = {
        val text = ClipboardHelper.readText(context)
        val added = if (text == null) 0 else viewModel.appendFiles(text)
        showMessage(
            if (added > 0) context.getString(R.string.files_added, added.toPersianDigits())
            else context.getString(R.string.clipboard_empty)
        )
    }

    val onCopyOne: (String) -> Unit = { name ->
        ClipboardHelper.copy(context, name)
        showMessage(context.getString(R.string.copied_one))
    }

    val onCopyAll: () -> Unit = {
        ClipboardHelper.copy(context, result.joinedNames())
        showMessage(context.getString(R.string.copied_all, result.renamed.size.toPersianDigits()))
    }

    val onRenameOne: (RenamedFile) -> Unit = { file ->
        if (!isRenaming) {
            scope.launch {
                isRenaming = true
                val ok = viewModel.renameSingleFile(context, file)
                isRenaming = false
                showMessage(
                    if (ok) "نام فایل تغییر کرد"
                    else "تغییر نام انجام نشد (از «انتخاب کل پوشه» استفاده کنید)"
                )
            }
        }
    }

    val onRenameAll: () -> Unit = {
        if (!isRenaming) {
            scope.launch {
                isRenaming = true
                val (ok, fail) = viewModel.renameAllFiles(context)
                isRenaming = false
                showMessage(
                    if (fail == 0) "نام ${ok.toPersianDigits()} فایل تغییر کرد"
                    else "${ok.toPersianDigits()} موفق، ${fail.toPersianDigits()} ناموفق (از «انتخاب کل پوشه» استفاده کنید)"
                )
            }
        }
    }

    val onClear: () -> Unit = {
        focusManager.clearFocus()
        if (viewModel.clearAll()) {
            showMessage(
                message = context.getString(R.string.cleared),
                actionLabel = context.getString(R.string.undo),
                onAction = { viewModel.undoClear() }
            )
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState, modifier = Modifier.imePadding()) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "header") {
                Header(canClear = viewModel.hasAnyInput, onClear = onClear)
            }

            item(key = "inputs") {
                InputCard(
                    seriesName = viewModel.seriesName,
                    showSeriesError = viewModel.showSeriesNameError,
                    onSeriesNameChange = viewModel::onSeriesNameChange,
                    filesText = viewModel.filesText,
                    onFilesTextChange = viewModel::onFilesTextChange,
                    onPaste = onPaste,
                    onPickFiles = { pickFiles.launch(arrayOf("*/*")) },
                    onPickFolder = { pickFolder.launch(null) }
                )
            }

            item(key = "options") {
                OptionsRow(
                    removeDuplicates = viewModel.removeDuplicates,
                    keepExtension = viewModel.keepExtension,
                    onRemoveDuplicatesChange = viewModel::onRemoveDuplicatesChange,
                    onKeepExtensionChange = viewModel::onKeepExtensionChange
                )
            }

            if (result.isEmpty) {
                item(key = "empty") { EmptyState() }
            }

            if (result.renamed.isNotEmpty()) {
                item(key = "results-header") {
                    ResultsHeader(
                        count = result.renamed.size,
                        removedDu
ضcd ~/storage/downloads/EpisodeNamer

cat << 'EOF' > app/src/main/java/com/example/episodenamer/util/FileRenamer.kt
package com.example.episodenamer.util

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract

object FileRenamer {

    fun listFolderFiles(context: Context, treeUri: Uri): List<Pair<String, Uri>> {
        val result = mutableListOf<Pair<String, Uri>>()
        val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, treeDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE
        )
        runCatching {
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                while (cursor.moveToNext()) {
                    if (idIdx < 0 || nameIdx < 0) continue
                    val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx) else null
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) continue
                    val docId = cursor.getString(idIdx) ?: continue
                    val name = cursor.getString(nameIdx) ?: continue
                    val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                    result += name to docUri
                }
            }
        }
        return result
    }

    fun buildPhysicalTargetName(originalName: String, generatedNewName: String): String {
        val dot = originalName.lastIndexOf('.')
        if (dot <= 0 || dot == originalName.lastIndex) return generatedNewName
        val ext = originalName.substring(dot + 1)
        if (ext.isBlank() || ext.length > 6) return generatedNewName
        val suffix = ".$ext"
        return if (generatedNewName.endsWith(suffix, ignoreCase = true)) {
            generatedNewName
        } else {
            "$generatedNewName$suffix"
        }
    }

    fun renameUri(context: Context, uri: Uri, targetName: String): Result<Uri> = runCatching {
        DocumentsContract.renameDocument(context.contentResolver, uri, targetName)
            ?: error("Rename failed")
    }
}
