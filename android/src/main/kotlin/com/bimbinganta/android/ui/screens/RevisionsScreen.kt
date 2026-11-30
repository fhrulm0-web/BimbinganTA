package com.bimbinganta.android.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FilterAltOff
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bimbinganta.android.ui.components.ConfirmDeleteDialog
import com.bimbinganta.android.ui.components.EmptyStateCard
import com.bimbinganta.android.ui.components.ErrorBanner
import com.bimbinganta.android.util.FormatUtils
import com.bimbinganta.android.viewmodel.WorkspaceUiState
import com.bimbinganta.shared.model.RevisionItemDto
import com.bimbinganta.shared.model.RevisionPriority
import com.bimbinganta.shared.model.RevisionStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RevisionsScreen(
    uiState: WorkspaceUiState,
    onFilterChapter: (String?) -> Unit,
    onFilterPriority: (RevisionPriority?) -> Unit,
    onFilterStatus: (RevisionStatus?) -> Unit,
    onClearFilters: () -> Unit,
    onUpdateRevision: (
        revisionId: String,
        chapter: String?,
        description: String?,
        priority: RevisionPriority?,
        status: RevisionStatus?,
        studentProgressNote: String?,
    ) -> Unit,
    onDeleteRevision: (String) -> Unit,
    onLinkReference: (revisionId: String, referenceId: String) -> Unit,
    onUnlinkReference: (revisionId: String, referenceId: String) -> Unit,
    onOpenSession: (String) -> Unit,
    onOpenJournalsTab: () -> Unit,
    onDismissError: () -> Unit,
) {
    var editingRevision by remember { mutableStateOf<RevisionItemDto?>(null) }
    var revisionToDelete by remember { mutableStateOf<RevisionItemDto?>(null) }
    var revisionForRefPicker by remember { mutableStateOf<RevisionItemDto?>(null) }

    editingRevision?.let { rev ->
        RevisionFormDialog(
            chapters = uiState.chapters,
            defaultChapter = rev.chapter,
            initialRevision = rev,
            onSave = { ch, desc, prio, st, note ->
                onUpdateRevision(rev.id, ch, desc, prio, st, note)
                editingRevision = null
            },
            onDismiss = { editingRevision = null },
        )
    }

    revisionToDelete?.let { rev ->
        ConfirmDeleteDialog(
            title = "Hapus Item Revisi?",
            message = "Item revisi \"${rev.description.take(80)}\" akan dihapus permanen.",
            onConfirm = {
                onDeleteRevision(rev.id)
                revisionToDelete = null
            },
            onDismiss = { revisionToDelete = null },
        )
    }

    revisionForRefPicker?.let { rev ->
        val freshRev = uiState.allRevisions.firstOrNull { it.revision.id == rev.id }?.revision ?: rev
        ReferencePickerDialog(
            references = uiState.references,
            linkedReferenceIds = freshRev.references.map { it.id }.toSet(),
            onLink = { refId -> onLinkReference(freshRev.id, refId) },
            onUnlink = { refId -> onUnlinkReference(freshRev.id, refId) },
            onOpenJournalsLibrary = {
                revisionForRefPicker = null
                onOpenJournalsTab()
            },
            onDismiss = { revisionForRefPicker = null },
        )
    }

    val hasActiveFilter = uiState.revisionFilterChapter != null ||
        uiState.revisionFilterPriority != null ||
        uiState.revisionFilterStatus != null

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Tracker Revisi (${uiState.filteredRevisions.size})") },
                actions = {
                    if (hasActiveFilter) {
                        IconButton(onClick = onClearFilters) {
                            Icon(Icons.Outlined.FilterAltOff, contentDescription = "Reset filter")
                        }
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!uiState.errorMessage.isNullOrBlank()) {
                item { ErrorBanner(message = uiState.errorMessage, onDismiss = onDismissError) }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Filter Bab",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = uiState.revisionFilterChapter == null,
                            onClick = { onFilterChapter(null) },
                            label = { Text("Semua Bab") },
                        )
                        uiState.chapters.forEach { ch ->
                            FilterChip(
                                selected = uiState.revisionFilterChapter == ch,
                                onClick = {
                                    onFilterChapter(if (uiState.revisionFilterChapter == ch) null else ch)
                                },
                                label = { Text(ch) },
                            )
                        }
                    }

                    Text(
                        text = "Filter Prioritas & Status",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        RevisionPriority.entries.forEach { prio ->
                            FilterChip(
                                selected = uiState.revisionFilterPriority == prio,
                                onClick = {
                                    onFilterPriority(if (uiState.revisionFilterPriority == prio) null else prio)
                                },
                                label = { Text("Prioritas ${prio.label}") },
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = uiState.revisionFilterStatus == null,
                            onClick = { onFilterStatus(null) },
                            label = { Text("Semua Status") },
                        )
                        RevisionStatus.entries.forEach { st ->
                            FilterChip(
                                selected = uiState.revisionFilterStatus == st,
                                onClick = {
                                    onFilterStatus(if (uiState.revisionFilterStatus == st) null else st)
                                },
                                label = { Text(st.label) },
                            )
                        }
                    }
                }
            }

            if (uiState.filteredRevisions.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.TaskAlt,
                        title = if (hasActiveFilter) "Tidak Ada Revisi Sesuai Filter" else "Belum Ada Item Revisi",
                        description = if (hasActiveFilter) {
                            "Ubah atau reset filter untuk melihat seluruh item revisi Anda."
                        } else {
                            "Buka salah satu sesi bimbingan pada tab Bimbingan untuk menambahkan poin-poin revisi."
                        },
                        actionLabel = if (hasActiveFilter) "Reset Filter" else null,
                        onActionClick = if (hasActiveFilter) onClearFilters else null,
                    )
                }
            } else {
                items(uiState.filteredRevisions, key = { it.revision.id }) { item ->
                    RevisionItemCard(
                        revision = item.revision,
                        sessionSubtitle = "${item.session.advisorName} • ${FormatUtils.formatDateId(
                            item.session.sessionDate,
                            shortMonth = true,
                        )}",
                        onEdit = { editingRevision = item.revision },
                        onDelete = { revisionToDelete = item.revision },
                        onQuickStatusChange = { nextStatus ->
                            onUpdateRevision(item.revision.id, null, null, null, nextStatus, null)
                        },
                        onOpenReferencePicker = { revisionForRefPicker = item.revision },
                        onUnlinkReference = { refId -> onUnlinkReference(item.revision.id, refId) },
                        onOpenSession = { onOpenSession(item.session.id) },
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
