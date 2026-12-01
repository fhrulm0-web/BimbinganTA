package com.bimbinganta.android.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FilterAltOff
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bimbinganta.android.ui.components.BimbinganTopBar
import com.bimbinganta.android.ui.components.CompactDropdownFilter
import com.bimbinganta.android.ui.components.ConfirmDeleteDialog
import com.bimbinganta.android.ui.components.EmptyStateCard
import com.bimbinganta.android.ui.components.ErrorBanner
import com.bimbinganta.android.ui.components.FilterChipStrip
import com.bimbinganta.android.ui.components.StatusDotLabel
import com.bimbinganta.android.ui.theme.BimbinganThemeTokens
import com.bimbinganta.android.ui.theme.tabularNumbers
import com.bimbinganta.android.util.FormatUtils
import com.bimbinganta.android.viewmodel.WorkspaceUiState
import com.bimbinganta.shared.model.RevisionItemDto
import com.bimbinganta.shared.model.RevisionPriority
import com.bimbinganta.shared.model.RevisionStatus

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

    var chapterMenuExpanded by remember { mutableStateOf(false) }
    var priorityMenuExpanded by remember { mutableStateOf(false) }
    var statusMenuExpanded by remember { mutableStateOf(false) }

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

    val pendingCount = uiState.filteredRevisions.count { !it.revision.status.isDone }
    val doneCount = uiState.filteredRevisions.count { it.revision.status.isDone }

    val selectedChapterLabel = uiState.revisionFilterChapter ?: "Bab"
    val selectedPriorityLabel = uiState.revisionFilterPriority?.label ?: "Prioritas"
    val selectedStatusLabel = uiState.revisionFilterStatus?.label ?: "Status"

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            BimbinganTopBar(
                title = "Revisi",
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
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        ) {
            if (!uiState.errorMessage.isNullOrBlank()) {
                item {
                    ErrorBanner(message = uiState.errorMessage, onDismiss = onDismissError)
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }

            // Editorial Title + Compact Status Tallies
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${uiState.filteredRevisions.size} butir",
                        style = MaterialTheme.typography.titleMedium.tabularNumbers(),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatusDotLabel(
                            label = "$pendingCount Tertunda",
                            dotColor = MaterialTheme.colorScheme.error,
                        )
                        StatusDotLabel(
                            label = "$doneCount Tuntas",
                            dotColor = BimbinganThemeTokens.colors.success,
                        )
                    }
                }
            }

            // 1-Row Compact Filter Bar
            item {
                FilterChipStrip(modifier = Modifier.padding(bottom = 8.dp)) {
                    Box {
                        CompactDropdownFilter(
                            selectedLabel = selectedChapterLabel,
                            isActive = uiState.revisionFilterChapter != null,
                            onClick = { chapterMenuExpanded = true },
                        )
                        DropdownMenu(
                            expanded = chapterMenuExpanded,
                            onDismissRequest = { chapterMenuExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("Semua Bab") },
                                onClick = {
                                    onFilterChapter(null)
                                    chapterMenuExpanded = false
                                },
                            )
                            uiState.chapters.forEach { ch ->
                                DropdownMenuItem(
                                    text = { Text(ch) },
                                    onClick = {
                                        onFilterChapter(ch)
                                        chapterMenuExpanded = false
                                    },
                                )
                            }
                        }
                    }

                    Box {
                        CompactDropdownFilter(
                            selectedLabel = selectedPriorityLabel,
                            isActive = uiState.revisionFilterPriority != null,
                            onClick = { priorityMenuExpanded = true },
                        )
                        DropdownMenu(
                            expanded = priorityMenuExpanded,
                            onDismissRequest = { priorityMenuExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("Semua Prioritas") },
                                onClick = {
                                    onFilterPriority(null)
                                    priorityMenuExpanded = false
                                },
                            )
                            RevisionPriority.entries.forEach { prio ->
                                DropdownMenuItem(
                                    text = { Text(prio.label) },
                                    onClick = {
                                        onFilterPriority(prio)
                                        priorityMenuExpanded = false
                                    },
                                )
                            }
                        }
                    }

                    Box {
                        CompactDropdownFilter(
                            selectedLabel = selectedStatusLabel,
                            isActive = uiState.revisionFilterStatus != null,
                            onClick = { statusMenuExpanded = true },
                        )
                        DropdownMenu(
                            expanded = statusMenuExpanded,
                            onDismissRequest = { statusMenuExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("Semua Status") },
                                onClick = {
                                    onFilterStatus(null)
                                    statusMenuExpanded = false
                                },
                            )
                            RevisionStatus.entries.forEach { st ->
                                DropdownMenuItem(
                                    text = { Text(st.label) },
                                    onClick = {
                                        onFilterStatus(st)
                                        statusMenuExpanded = false
                                    },
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }

            if (uiState.filteredRevisions.isEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(16.dp))
                    EmptyStateCard(
                        icon = Icons.Outlined.TaskAlt,
                        title = if (hasActiveFilter) "Tidak ada revisi sesuai filter" else "Belum ada item revisi",
                        description = "",
                        actionLabel = if (hasActiveFilter) "Reset Filter" else null,
                        onActionClick = if (hasActiveFilter) onClearFilters else null,
                    )
                }
            } else {
                items(uiState.filteredRevisions, key = { it.revision.id }) { item ->
                    RevisionItemCard(
                        revision = item.revision,
                        sessionSubtitle = "${item.session.advisorName} · ${FormatUtils.formatDateId(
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
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }

            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }
}
