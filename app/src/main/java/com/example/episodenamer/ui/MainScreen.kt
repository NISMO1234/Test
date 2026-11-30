package com.example.episodenamer.ui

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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.example.episodenamer.util.PickedFileNames
import com.example.episodenamer.util.toPersianDigits
import kotlinx.coroutines.launch

@Composable
fun MainScreen(viewModel: MainViewModel = viewModel()) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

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
        val names = uris.mapNotNull { PickedFileNames.displayName(context, it) }
        if (names.isNotEmpty()) {
            viewModel.appendFiles(names.joinToString("\n"))
            showMessage(context.getString(R.string.files_added, names.size.toPersianDigits()))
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
                    onPickFiles = { pickFiles.launch(arrayOf("*/*")) }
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
                        removedDuplicates = result.removedDuplicates,
                        onCopyAll = onCopyAll
                    )
                }
                seasons.forEach { (season, files) ->
                    item(key = "season-$season") {
                        SeasonHeader(season = season, count = files.size)
                    }
                    items(files) { file ->
                        ResultItem(file = file, onCopy = { onCopyOne(file.newName) })
                    }
                }
            }

            if (result.unrecognized.isNotEmpty()) {
                item(key = "unrecognized-header") { UnrecognizedHeader() }
                items(result.unrecognized) { name -> UnrecognizedItem(name) }
            }
        }
    }
}

@Composable
private fun Header(canClear: Boolean, onClear: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        FilledTonalIconButton(onClick = onClear, enabled = canClear) {
            Icon(
                imageVector = Icons.Rounded.DeleteSweep,
                contentDescription = stringResource(R.string.clear_all)
            )
        }
    }
}

@Composable
private fun InputCard(
    seriesName: String,
    showSeriesError: Boolean,
    onSeriesNameChange: (String) -> Unit,
    filesText: String,
    onFilesTextChange: (String) -> Unit,
    onPaste: () -> Unit,
    onPickFiles: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = seriesName,
                onValueChange = onSeriesNameChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.series_label)) },
                placeholder = { Text(stringResource(R.string.series_placeholder)) },
                leadingIcon = { Icon(Icons.Rounded.Movie, contentDescription = null) },
                supportingText = if (showSeriesError) {
                    { Text(stringResource(R.string.series_required)) }
                } else null,
                isError = showSeriesError,
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next
                ),
                shape = RoundedCornerShape(16.dp)
            )

            OutlinedTextField(
                value = filesText,
                onValueChange = onFilesTextChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.files_label)) },
                placeholder = {
                    Text(
                        text = stringResource(R.string.files_placeholder),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            textDirection = TextDirection.Ltr
                        )
                    )
                },
                supportingText = { Text(stringResource(R.string.files_supporting)) },
                minLines = 5,
                maxLines = 9,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None),
                shape = RoundedCornerShape(16.dp)
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = onPaste, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Rounded.ContentPaste,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.paste))
                }
                OutlinedButton(onClick = onPickFiles, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.pick_files))
                }
            }
        }
    }
}

@Composable
private fun OptionsRow(
    removeDuplicates: Boolean,
    keepExtension: Boolean,
    onRemoveDuplicatesChange: (Boolean) -> Unit,
    onKeepExtensionChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OptionChip(
            label = stringResource(R.string.option_remove_duplicates),
            selected = removeDuplicates,
            onClick = { onRemoveDuplicatesChange(!removeDuplicates) }
        )
        OptionChip(
            label = stringResource(R.string.option_keep_extension),
            selected = keepExtension,
            onClick = { onKeepExtensionChange(!keepExtension) }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OptionChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        leadingIcon = if (selected) {
            {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(FilterChipDefaults.IconSize)
                )
            }
        } else null
    )
}

@Composable
private fun ResultsHeader(count: Int, removedDuplicates: Int, onCopyAll: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.results_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = stringResource(R.string.results_count, count.toPersianDigits()),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (removedDuplicates > 0) {
                Text(
                    text = stringResource(
                        R.string.duplicates_removed,
                        removedDuplicates.toPersianDigits()
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Button(onClick = onCopyAll) {
            Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.copy_all))
        }
    }
}

@Composable
private fun SeasonHeader(season: Int, count: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.season_header, season.toPersianDigits()),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.season_header_count, count.toPersianDigits()),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ResultItem(file: RenamedFile, onCopy: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = file.newName,
                    style = MaterialTheme.typography.titleMedium.copy(
                        textDirection = TextDirection.Ltr
                    ),
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Right,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = file.original,
                    style = MaterialTheme.typography.bodySmall.copy(
                        textDirection = TextDirection.Ltr
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Right,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
                if (file.isDuplicate) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(top = 6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.duplicate_badge),
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            IconButton(onClick = onCopy) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = stringResource(R.string.copy)
                )
            }
        }
    }
}

@Composable
private fun UnrecognizedHeader() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.unrecognized_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.error
            )
        }
        Text(
            text = stringResource(R.string.unrecognized_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun UnrecognizedItem(name: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer
        )
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Ltr),
            textAlign = TextAlign.Right,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        )
    }
}

@Composable
private fun EmptyState() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Movie,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(Modifier.size(4.dp))
        Text(
            text = stringResource(R.string.empty_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        Text(
            text = stringResource(R.string.empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ResultItemPreview() {
    EpisodeNamerTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            ResultItem(
                file = RenamedFile(
                    original = "Vikings.S01E13.1080p.WEB-DL.x265.mkv",
                    episode = EpisodeId(season = 1, episode = 13),
                    newName = "Vikings S01E13",
                    isDuplicate = true
                ),
                onCopy = {}
            )
        }
    }
}
