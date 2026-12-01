package com.bimbinganta.android.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bimbinganta.android.ui.components.BimbinganTopBar
import com.bimbinganta.android.ui.components.ConfirmDeleteDialog
import com.bimbinganta.android.ui.components.EmptyStateCard
import com.bimbinganta.android.ui.components.ErrorBanner
import com.bimbinganta.android.ui.components.SourceBadge
import com.bimbinganta.android.ui.theme.BimbinganThemeTokens
import com.bimbinganta.android.ui.theme.tabularNumbers
import com.bimbinganta.android.util.FormatUtils
import com.bimbinganta.android.viewmodel.JournalTab
import com.bimbinganta.android.viewmodel.JournalsUiState
import com.bimbinganta.shared.model.CrossrefWorkItemDto
import com.bimbinganta.shared.model.JournalReferenceDto
import com.bimbinganta.shared.util.DoiNormalizer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JournalsScreen(
    projectId: String?,
    uiState: JournalsUiState,
    onSelectTab: (JournalTab) -> Unit,
    onDoiQueryChange: (String) -> Unit,
    onKeywordQueryChange: (String) -> Unit,
    onLibraryFilterChange: (String) -> Unit,
    onSearchDoi: () -> Unit,
    onSearchKeyword: () -> Unit,
    onSaveCrossrefWork: (CrossrefWorkItemDto) -> Unit,
    onSaveManualReference: (
        title: String,
        authorsRaw: String,
        containerTitle: String,
        yearRaw: String,
        doiRaw: String,
    ) -> Unit,
    onDeleteReference: (String) -> Unit,
    onToggleManualDialog: (Boolean) -> Unit,
    onFormatApa7: (JournalReferenceDto) -> String,
    onFormatIeee: (JournalReferenceDto) -> String,
    onShowSnackbar: (String) -> Unit,
    onDismissError: () -> Unit,
) {
    val context = LocalContext.current
    var referenceToDelete by remember { mutableStateOf<JournalReferenceDto?>(null) }

    if (uiState.showManualDialog) {
        ManualReferenceDialog(
            initialDoi = uiState.normalizedDoiPreview,
            isSaving = uiState.isSaving,
            onSave = onSaveManualReference,
            onDismiss = { onToggleManualDialog(false) },
        )
    }

    referenceToDelete?.let { ref ->
        ConfirmDeleteDialog(
            title = "Hapus Referensi?",
            message = "Referensi \"${ref.title.take(80)}\" akan dihapus dari Pustaka TA.",
            onConfirm = {
                onDeleteReference(ref.id)
                referenceToDelete = null
            },
            onDismiss = { referenceToDelete = null },
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            BimbinganTopBar(
                title = "Jurnal",
                showDivider = false,
                actions = {
                    TextButton(
                        onClick = { onToggleManualDialog(true) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    ) {
                        Text("+ Manual", fontWeight = FontWeight.SemiBold)
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            PrimaryTabRow(
                selectedTabIndex = uiState.activeTab.ordinal,
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.primary,
            ) {
                JournalTab.entries.forEach { tab ->
                    val label = if (tab == JournalTab.LIBRARY) {
                        "${tab.label} (${uiState.references.size})"
                    } else {
                        tab.label
                    }
                    Tab(
                        selected = uiState.activeTab == tab,
                        onClick = { onSelectTab(tab) },
                        text = { Text(label, maxLines = 1) },
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (!uiState.errorMessage.isNullOrBlank()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ErrorBanner(message = uiState.errorMessage, onDismiss = onDismissError)
                            if (uiState.activeTab != JournalTab.LIBRARY) {
                                OutlinedButton(
                                    onClick = { onToggleManualDialog(true) },
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp),
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text("Input Referensi Manual")
                                }
                            }
                        }
                    }
                }

                when (uiState.activeTab) {
                    JournalTab.DOI -> {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Nomor atau URL DOI",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    OutlinedTextField(
                                        value = uiState.doiQuery,
                                        onValueChange = onDoiQueryChange,
                                        placeholder = { Text("10.1038/s41586-021-03292-x") },
                                        leadingIcon = {
                                            Icon(Icons.Outlined.Search, contentDescription = null)
                                        },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                        keyboardActions = KeyboardActions(onSearch = { onSearchDoi() }),
                                        shape = MaterialTheme.shapes.small,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Button(
                                        onClick = onSearchDoi,
                                        enabled = !uiState.isSearching && uiState.doiQuery.isNotBlank(),
                                        shape = MaterialTheme.shapes.small,
                                        modifier = Modifier.height(52.dp),
                                    ) {
                                        if (uiState.isSearching) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp,
                                                color = MaterialTheme.colorScheme.onPrimary,
                                            )
                                        } else {
                                            Text("Cari")
                                        }
                                    }
                                }
                                if (uiState.doiQuery.isNotBlank() &&
                                    uiState.normalizedDoiPreview != uiState.doiQuery.trim()
                                ) {
                                    Text(
                                        text = "DOI: ${uiState.normalizedDoiPreview}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }

                        if (uiState.lookupItems.isNotEmpty()) {
                            item {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "HASIL",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    uiState.lookupSource?.let { SourceBadge(source = it) }
                                }
                            }
                            items(uiState.lookupItems, key = { it.doi }) { work ->
                                val alreadySaved = DoiNormalizer.canonicalKey(work.doi) in uiState.savedDoiKeys
                                CrossrefWorkRow(
                                    work = work,
                                    alreadySaved = alreadySaved,
                                    isSaving = uiState.isSaving,
                                    onSave = { if (projectId != null) onSaveCrossrefWork(work) },
                                    onOpenDoi = { FormatUtils.openExternalUrl(context, work.url) },
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }

                    JournalTab.KEYWORD -> {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Judul, penulis, atau topik",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    OutlinedTextField(
                                        value = uiState.keywordQuery,
                                        onValueChange = onKeywordQueryChange,
                                        placeholder = { Text("transformer sentiment analysis") },
                                        leadingIcon = {
                                            Icon(Icons.Outlined.Search, contentDescription = null)
                                        },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                        keyboardActions = KeyboardActions(onSearch = { onSearchKeyword() }),
                                        shape = MaterialTheme.shapes.small,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Button(
                                        onClick = onSearchKeyword,
                                        enabled = !uiState.isSearching && uiState.keywordQuery.trim().length >= 3,
                                        shape = MaterialTheme.shapes.small,
                                        modifier = Modifier.height(52.dp),
                                    ) {
                                        if (uiState.isSearching) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp,
                                                color = MaterialTheme.colorScheme.onPrimary,
                                            )
                                        } else {
                                            Text("Cari")
                                        }
                                    }
                                }
                            }
                        }

                        if (uiState.lookupItems.isNotEmpty()) {
                            item {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "HASIL (${uiState.lookupItems.size})",
                                        style = MaterialTheme.typography.labelMedium.tabularNumbers(),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    uiState.lookupSource?.let { SourceBadge(source = it) }
                                }
                            }
                            items(uiState.lookupItems, key = { it.doi }) { work ->
                                val alreadySaved = DoiNormalizer.canonicalKey(work.doi) in uiState.savedDoiKeys
                                CrossrefWorkRow(
                                    work = work,
                                    alreadySaved = alreadySaved,
                                    isSaving = uiState.isSaving,
                                    onSave = { if (projectId != null) onSaveCrossrefWork(work) },
                                    onOpenDoi = { FormatUtils.openExternalUrl(context, work.url) },
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }

                    JournalTab.LIBRARY -> {
                        item {
                            OutlinedTextField(
                                value = uiState.libraryFilter,
                                onValueChange = onLibraryFilterChange,
                                placeholder = { Text("Cari pustaka (judul, penulis, DOI)...") },
                                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                                trailingIcon = if (uiState.libraryFilter.isNotEmpty()) {
                                    {
                                        IconButton(onClick = { onLibraryFilterChange("") }) {
                                            Icon(Icons.Outlined.Close, contentDescription = "Reset filter pustaka")
                                        }
                                    }
                                } else {
                                    null
                                },
                                singleLine = true,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        if (uiState.filteredReferences.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.AutoMirrored.Outlined.MenuBook,
                                    title = if (uiState.references.isEmpty()) {
                                        "Pustaka masih kosong"
                                    } else {
                                        "Tidak ada referensi cocok"
                                    },
                                    description = "",
                                    actionLabel = if (uiState.references.isEmpty()) "+ Manual" else "Reset Filter",
                                    onActionClick = if (uiState.references.isEmpty()) {
                                        { onToggleManualDialog(true) }
                                    } else {
                                        { onLibraryFilterChange("") }
                                    },
                                )
                            }
                        } else {
                            items(uiState.filteredReferences, key = { it.id }) { ref ->
                                SavedReferenceRow(
                                    reference = ref,
                                    onCopyApa7 = {
                                        val apa = onFormatApa7(ref)
                                        FormatUtils.copyToClipboard(context, "Sitasi APA 7th", apa)
                                        onShowSnackbar("Sitasi APA 7th disalin.")
                                    },
                                    onCopyIeee = {
                                        val ieee = onFormatIeee(ref)
                                        FormatUtils.copyToClipboard(context, "Sitasi IEEE", ieee)
                                        onShowSnackbar("Sitasi IEEE disalin.")
                                    },
                                    onOpenDoi = {
                                        val targetUrl = ref.url ?: ref.doi?.let(DoiNormalizer::toUrl)
                                        if (!targetUrl.isNullOrBlank()) {
                                            FormatUtils.openExternalUrl(context, targetUrl)
                                        }
                                    },
                                    onDelete = { referenceToDelete = ref },
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun CrossrefWorkRow(
    work: CrossrefWorkItemDto,
    alreadySaved: Boolean,
    isSaving: Boolean,
    onSave: () -> Unit,
    onOpenDoi: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = work.title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )

        val metaParts = buildList {
            add(FormatUtils.formatAuthorsShort(work.authors))
            if (!work.containerTitle.isNullOrBlank()) add(work.containerTitle!!)
            work.publishedYear?.let { add(it.toString()) }
        }
        Text(
            text = metaParts.joinToString(" · "),
            style = MaterialTheme.typography.bodySmall.tabularNumbers(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Surface(
            shape = MaterialTheme.shapes.extraSmall,
            color = BimbinganThemeTokens.colors.tonalSurface,
        ) {
            Text(
                text = work.doi,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(
                onClick = onSave,
                enabled = !alreadySaved && !isSaving,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.defaultMinSize(minHeight = 44.dp),
            ) {
                Icon(
                    imageVector = if (alreadySaved) Icons.Outlined.BookmarkAdded else Icons.Outlined.BookmarkAdd,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text(if (alreadySaved) "Tersimpan" else "Simpan ke Pustaka")
            }
            TextButton(
                onClick = onOpenDoi,
                modifier = Modifier.defaultMinSize(minHeight = 44.dp),
            ) {
                Text("Buka DOI")
                Spacer(modifier = Modifier.size(4.dp))
                Icon(
                    Icons.AutoMirrored.Outlined.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
    }
}

@Composable
private fun SavedReferenceRow(
    reference: JournalReferenceDto,
    onCopyApa7: () -> Unit,
    onCopyIeee: () -> Unit,
    onOpenDoi: () -> Unit,
    onDelete: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = reference.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                val metaParts = buildList {
                    add(FormatUtils.formatAuthorsShort(reference.authors))
                    if (!reference.containerTitle.isNullOrBlank()) add(reference.containerTitle!!)
                    reference.publishedYear?.let { add(it.toString()) }
                    if (reference.linkedRevisionIds.isNotEmpty()) {
                        add("${reference.linkedRevisionIds.size} revisi")
                    }
                }
                Text(
                    text = metaParts.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall.tabularNumbers(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Outlined.DeleteOutline,
                    contentDescription = "Hapus referensi",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (!reference.doi.isNullOrBlank()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = MaterialTheme.shapes.extraSmall,
                    color = BimbinganThemeTokens.colors.tonalSurface,
                    modifier = Modifier.weight(1f, fill = false),
                ) {
                    Text(
                        text = reference.doi!!,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = BimbinganThemeTokens.colors.success,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.size(8.dp))
                TextButton(
                    onClick = onOpenDoi,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                    Text("Buka")
                    Spacer(modifier = Modifier.size(4.dp))
                    Icon(
                        Icons.AutoMirrored.Outlined.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilledTonalButton(
                onClick = onCopyApa7,
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 42.dp),
                shape = MaterialTheme.shapes.small,
            ) {
                Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.size(4.dp))
                Text("Salin APA 7th", style = MaterialTheme.typography.labelMedium)
            }
            FilledTonalButton(
                onClick = onCopyIeee,
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 42.dp),
                shape = MaterialTheme.shapes.small,
            ) {
                Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.size(4.dp))
                Text("Salin IEEE", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun ManualReferenceDialog(
    initialDoi: String,
    isSaving: Boolean,
    onSave: (
        title: String,
        authorsRaw: String,
        containerTitle: String,
        yearRaw: String,
        doiRaw: String,
    ) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var authors by remember { mutableStateOf("") }
    var containerTitle by remember { mutableStateOf("") }
    var year by remember { mutableStateOf("") }
    var doi by remember { mutableStateOf(initialDoi) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Input Referensi Manual") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Judul Artikel / Buku *") },
                    minLines = 2,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = authors,
                    onValueChange = { authors = it },
                    label = { Text("Penulis (pisahkan dengan ;)") },
                    placeholder = { Text("Contoh: Budi Santoso; Sari Wulandari") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = containerTitle,
                    onValueChange = { containerTitle = it },
                    label = { Text("Nama Jurnal / Penerbit") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = year,
                    onValueChange = { year = it.filter { c -> c.isDigit() }.take(4) },
                    label = { Text("Tahun Terbit") },
                    placeholder = { Text("2025") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = doi,
                    onValueChange = { doi = it },
                    label = { Text("DOI (Opsional)") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, authors, containerTitle, year, doi) },
                enabled = !isSaving && title.trim().length >= 3,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
            ) { Text("Batal") }
        },
    )
}
