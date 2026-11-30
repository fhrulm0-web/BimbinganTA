package com.bimbinganta.android.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.bimbinganta.android.ui.components.ConfirmDeleteDialog
import com.bimbinganta.android.ui.components.EmptyStateCard
import com.bimbinganta.android.ui.components.ErrorBanner
import com.bimbinganta.android.ui.components.SourceBadge
import com.bimbinganta.android.ui.components.StatusPill
import com.bimbinganta.android.ui.theme.AcademicEmerald
import com.bimbinganta.android.ui.theme.AcademicEmeraldContainer
import com.bimbinganta.android.ui.theme.AcademicOnEmeraldContainer
import com.bimbinganta.android.util.FormatUtils
import com.bimbinganta.android.viewmodel.JournalTab
import com.bimbinganta.android.viewmodel.JournalsUiState
import com.bimbinganta.shared.model.CrossrefWorkItemDto
import com.bimbinganta.shared.model.JournalReferenceDto
import com.bimbinganta.shared.util.DoiNormalizer

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
            title = "Hapus Referensi dari Pustaka?",
            message = "Referensi \"${ref.title.take(80)}\" akan dihapus dari Pustaka TA Anda.",
            onConfirm = {
                onDeleteReference(ref.id)
                referenceToDelete = null
            },
            onDismiss = { referenceToDelete = null },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Jurnal DOI Crossref & Pustaka") },
                actions = {
                    TextButton(onClick = { onToggleManualDialog(true) }) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("Manual")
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
            PrimaryTabRow(selectedTabIndex = uiState.activeTab.ordinal) {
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
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (!uiState.errorMessage.isNullOrBlank()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ErrorBanner(message = uiState.errorMessage, onDismiss = onDismissError)
                            if (uiState.activeTab != JournalTab.LIBRARY) {
                                OutlinedButton(
                                    onClick = { onToggleManualDialog(true) },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text("Input Referensi Secara Manual (Fallback)")
                                }
                            }
                        }
                    }
                }

                when (uiState.activeTab) {
                    JournalTab.DOI -> {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = "Pencarian Metadata Jurnal via Nomor DOI",
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    Text(
                                        text = "Tempel nomor DOI (10.xxxx/...) atau tautan penuh " +
                                            "https://doi.org/10.xxxx/... — awalan akan dibersihkan otomatis.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    OutlinedTextField(
                                        value = uiState.doiQuery,
                                        onValueChange = onDoiQueryChange,
                                        label = { Text("Nomor DOI atau URL DOI") },
                                        placeholder = { Text("10.1038/s41586-021-03292-x") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                        keyboardActions = KeyboardActions(onSearch = { onSearchDoi() }),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    if (uiState.doiQuery.isNotBlank() &&
                                        uiState.normalizedDoiPreview != uiState.doiQuery.trim()
                                    ) {
                                        Text(
                                            text = "DOI ternormalisasi: ${uiState.normalizedDoiPreview}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    Button(
                                        onClick = onSearchDoi,
                                        enabled = !uiState.isSearching && uiState.doiQuery.isNotBlank(),
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                    ) {
                                        if (uiState.isSearching) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp,
                                                color = MaterialTheme.colorScheme.onPrimary,
                                            )
                                        } else {
                                            Icon(
                                                Icons.Outlined.Search,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(modifier = Modifier.size(6.dp))
                                            Text("Cari di Crossref")
                                        }
                                    }
                                }
                            }
                        }

                        if (uiState.lookupItems.isNotEmpty()) {
                            item {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text("Hasil Pencarian", style = MaterialTheme.typography.titleSmall)
                                    uiState.lookupSource?.let { SourceBadge(source = it) }
                                }
                            }
                            items(uiState.lookupItems, key = { it.doi }) { work ->
                                val alreadySaved = DoiNormalizer.canonicalKey(work.doi) in uiState.savedDoiKeys
                                CrossrefWorkCard(
                                    work = work,
                                    source = uiState.lookupSource ?: "crossref",
                                    alreadySaved = alreadySaved,
                                    isSaving = uiState.isSaving,
                                    onSave = { if (projectId != null) onSaveCrossrefWork(work) },
                                    onOpenDoi = { FormatUtils.openExternalUrl(context, work.url) },
                                )
                            }
                        }
                    }

                    JournalTab.KEYWORD -> {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = "Cari Jurnal Crossref via Kata Kunci",
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    Text(
                                        text = "Masukkan judul artikel, nama penulis, atau topik penelitian " +
                                            "untuk menampilkan hingga 10 hasil relevan.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    OutlinedTextField(
                                        value = uiState.keywordQuery,
                                        onValueChange = onKeywordQueryChange,
                                        label = { Text("Judul / Penulis / Topik") },
                                        placeholder = { Text("Contoh: transformer Indonesian sentiment analysis") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                        keyboardActions = KeyboardActions(onSearch = { onSearchKeyword() }),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    Button(
                                        onClick = onSearchKeyword,
                                        enabled = !uiState.isSearching && uiState.keywordQuery.trim().length >= 3,
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                    ) {
                                        if (uiState.isSearching) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp,
                                                color = MaterialTheme.colorScheme.onPrimary,
                                            )
                                        } else {
                                            Icon(
                                                Icons.Outlined.Search,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(modifier = Modifier.size(6.dp))
                                            Text("Cari Kata Kunci (Maks. 10)")
                                        }
                                    }
                                }
                            }
                        }

                        if (uiState.lookupItems.isNotEmpty()) {
                            item {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = "Hasil Crossref (${uiState.lookupItems.size})",
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    uiState.lookupSource?.let { SourceBadge(source = it) }
                                }
                            }
                            items(uiState.lookupItems, key = { it.doi }) { work ->
                                val alreadySaved = DoiNormalizer.canonicalKey(work.doi) in uiState.savedDoiKeys
                                CrossrefWorkCard(
                                    work = work,
                                    source = uiState.lookupSource ?: "crossref",
                                    alreadySaved = alreadySaved,
                                    isSaving = uiState.isSaving,
                                    onSave = { if (projectId != null) onSaveCrossrefWork(work) },
                                    onOpenDoi = { FormatUtils.openExternalUrl(context, work.url) },
                                )
                            }
                        }
                    }

                    JournalTab.LIBRARY -> {
                        item {
                            OutlinedTextField(
                                value = uiState.libraryFilter,
                                onValueChange = onLibraryFilterChange,
                                label = { Text("Filter Pustaka TA (judul, penulis, jurnal, DOI)") },
                                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        if (uiState.filteredReferences.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.AutoMirrored.Outlined.MenuBook,
                                    title = if (uiState.references.isEmpty()) {
                                        "Pustaka Referensi Masih Kosong"
                                    } else {
                                        "Tidak Ada Referensi yang Cocok"
                                    },
                                    description = if (uiState.references.isEmpty()) {
                                        "Cari jurnal ilmiah via DOI/Kata Kunci Crossref atau tambahkan buku/dokumen cetak secara manual."
                                    } else {
                                        "Ubah kata kunci pencarian di atas untuk menampilkan referensi tersimpan."
                                    },
                                    actionLabel = if (uiState.references.isEmpty()) "Input Referensi Manual" else null,
                                    onActionClick = if (uiState.references.isEmpty()) {
                                        { onToggleManualDialog(true) }
                                    } else {
                                        null
                                    },
                                )
                            }
                        } else {
                            items(uiState.filteredReferences, key = { it.id }) { ref ->
                                SavedReferenceCard(
                                    reference = ref,
                                    onCopyApa7 = {
                                        val apa = onFormatApa7(ref)
                                        FormatUtils.copyToClipboard(context, "Sitasi APA 7th", apa)
                                        onShowSnackbar("Sitasi APA 7th disalin ke papan klip.")
                                    },
                                    onCopyIeee = {
                                        val ieee = onFormatIeee(ref)
                                        FormatUtils.copyToClipboard(context, "Sitasi IEEE", ieee)
                                        onShowSnackbar("Sitasi IEEE disalin ke papan klip.")
                                    },
                                    onOpenDoi = {
                                        val targetUrl = ref.url ?: ref.doi?.let(DoiNormalizer::toUrl)
                                        if (!targetUrl.isNullOrBlank()) {
                                            FormatUtils.openExternalUrl(context, targetUrl)
                                        }
                                    },
                                    onDelete = { referenceToDelete = ref },
                                )
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CrossrefWorkCard(
    work: CrossrefWorkItemDto,
    source: String,
    alreadySaved: Boolean,
    isSaving: Boolean,
    onSave: () -> Unit,
    onOpenDoi: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                SourceBadge(source = source)
                work.publishedYear?.let { year ->
                    StatusPill(
                        text = year.toString(),
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(
                text = work.title,
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = FormatUtils.formatAuthorsShort(work.authors),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!work.containerTitle.isNullOrBlank()) {
                Text(
                    text = work.containerTitle!!,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                text = "DOI: ${work.doi}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onOpenDoi,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        Icons.AutoMirrored.Outlined.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.size(4.dp))
                    Text("Buka DOI")
                }
                Button(
                    onClick = onSave,
                    enabled = !alreadySaved && !isSaving,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = if (alreadySaved) Icons.Outlined.BookmarkAdded else Icons.Outlined.BookmarkAdd,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.size(4.dp))
                    Text(if (alreadySaved) "Tersimpan" else "Simpan ke TA")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SavedReferenceCard(
    reference: JournalReferenceDto,
    onCopyApa7: () -> Unit,
    onCopyIeee: () -> Unit,
    onOpenDoi: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    SourceBadge(
                        source = if (reference.isManual) "manual" else "crossref",
                        isManual = reference.isManual,
                    )
                    reference.publishedYear?.let { year ->
                        StatusPill(
                            text = year.toString(),
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (reference.linkedRevisionIds.isNotEmpty()) {
                        StatusPill(
                            text = "${reference.linkedRevisionIds.size} revisi tertaut",
                            containerColor = AcademicEmeraldContainer,
                            contentColor = AcademicOnEmeraldContainer,
                            icon = Icons.Outlined.Link,
                        )
                    }
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = "Hapus referensi",
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Text(
                text = reference.title,
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = FormatUtils.formatAuthorsShort(reference.authors),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!reference.containerTitle.isNullOrBlank()) {
                Text(
                    text = reference.containerTitle!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium,
                )
            }
            if (!reference.doi.isNullOrBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "DOI: ${reference.doi}",
                        style = MaterialTheme.typography.labelSmall,
                        color = AcademicEmerald,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onOpenDoi) {
                        Icon(
                            Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("Buka")
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalButton(
                    onClick = onCopyApa7,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.size(4.dp))
                    Text("Salin APA 7th", style = MaterialTheme.typography.labelMedium)
                }
                FilledTonalButton(
                    onClick = onCopyIeee,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.size(4.dp))
                    Text("Salin IEEE", style = MaterialTheme.typography.labelMedium)
                }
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
                Text(
                    text = "Gunakan formulir ini untuk buku cetak, peraturan, atau jurnal lokal yang belum terdaftar DOI Crossref.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Judul Artikel / Buku *") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = authors,
                    onValueChange = { authors = it },
                    label = { Text("Penulis (pisahkan dengan ;)") },
                    placeholder = { Text("Contoh: Budi Santoso; Sari Wulandari") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = containerTitle,
                    onValueChange = { containerTitle = it },
                    label = { Text("Nama Jurnal / Penerbit") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = year,
                    onValueChange = { year = it.filter { c -> c.isDigit() }.take(4) },
                    label = { Text("Tahun Terbit") },
                    placeholder = { Text("2025") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = doi,
                    onValueChange = { doi = it },
                    label = { Text("DOI (Opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, authors, containerTitle, year, doi) },
                enabled = !isSaving && title.trim().length >= 3,
            ) {
                Text("Simpan ke Pustaka")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        },
    )
}
