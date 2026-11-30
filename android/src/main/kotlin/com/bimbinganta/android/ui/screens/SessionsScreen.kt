package com.bimbinganta.android.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.EditCalendar
import androidx.compose.material.icons.outlined.FilterAltOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bimbinganta.android.ui.components.ApprovalStatusBadge
import com.bimbinganta.android.ui.components.ChapterTag
import com.bimbinganta.android.ui.components.EmptyStateCard
import com.bimbinganta.android.ui.components.ErrorBanner
import com.bimbinganta.android.ui.components.MethodBadge
import com.bimbinganta.android.util.FormatUtils
import com.bimbinganta.android.viewmodel.WorkspaceUiState
import com.bimbinganta.shared.model.AdvisorDto
import com.bimbinganta.shared.model.ApprovalStatus
import com.bimbinganta.shared.model.SessionMethod
import com.bimbinganta.shared.model.SupervisionSessionDto

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SessionsScreen(
    uiState: WorkspaceUiState,
    openCreateDialogImmediately: Boolean = false,
    onCreateDialogHandled: () -> Unit = {},
    onSessionClick: (String) -> Unit,
    onFilterAdvisor: (String?) -> Unit,
    onFilterChapter: (String?) -> Unit,
    onFilterStatus: (ApprovalStatus?) -> Unit,
    onClearFilters: () -> Unit,
    onCreateSession: (
        advisorId: String,
        sessionDate: String,
        method: SessionMethod,
        chapterFocus: String,
        summaryNotes: String,
    ) -> Unit,
    onOpenProjectSettings: () -> Unit,
    onDismissError: () -> Unit,
) {
    var showCreateDialog by remember { mutableStateOf(false) }

    if (openCreateDialogImmediately && !showCreateDialog) {
        showCreateDialog = true
        onCreateDialogHandled()
    }

    if (showCreateDialog) {
        SessionFormDialog(
            advisors = uiState.advisors,
            chapters = uiState.chapters,
            initialSession = null,
            onSave = { advisorId, date, method, chapter, summary ->
                onCreateSession(advisorId, date, method, chapter, summary)
                showCreateDialog = false
            },
            onDismiss = { showCreateDialog = false },
            onAddAdvisorFirst = {
                showCreateDialog = false
                onOpenProjectSettings()
            },
        )
    }

    val hasActiveFilter = uiState.sessionFilterAdvisorId != null ||
        uiState.sessionFilterChapter != null ||
        uiState.sessionFilterStatus != null

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Sesi Bimbingan") },
                actions = {
                    if (hasActiveFilter) {
                        IconButton(onClick = onClearFilters) {
                            Icon(Icons.Outlined.FilterAltOff, contentDescription = "Reset filter")
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreateDialog = true },
                icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                text = { Text("Catat Sesi") },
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

            // Filter Pembimbing
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Filter Pembimbing",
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
                            selected = uiState.sessionFilterAdvisorId == null,
                            onClick = { onFilterAdvisor(null) },
                            label = { Text("Semua") },
                        )
                        uiState.advisors.forEach { advisor ->
                            FilterChip(
                                selected = uiState.sessionFilterAdvisorId == advisor.id,
                                onClick = {
                                    onFilterAdvisor(
                                        if (uiState.sessionFilterAdvisorId == advisor.id) null else advisor.id,
                                    )
                                },
                                label = { Text("${advisor.role} • ${advisor.name}") },
                            )
                        }
                    }

                    Text(
                        text = "Filter Status Konfirmasi",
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
                            selected = uiState.sessionFilterStatus == null,
                            onClick = { onFilterStatus(null) },
                            label = { Text("Semua Status") },
                        )
                        ApprovalStatus.entries.forEach { status ->
                            FilterChip(
                                selected = uiState.sessionFilterStatus == status,
                                onClick = {
                                    onFilterStatus(if (uiState.sessionFilterStatus == status) null else status)
                                },
                                label = { Text(status.label) },
                            )
                        }
                    }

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
                            selected = uiState.sessionFilterChapter == null,
                            onClick = { onFilterChapter(null) },
                            label = { Text("Semua Bab") },
                        )
                        uiState.chapters.forEach { ch ->
                            FilterChip(
                                selected = uiState.sessionFilterChapter == ch,
                                onClick = {
                                    onFilterChapter(if (uiState.sessionFilterChapter == ch) null else ch)
                                },
                                label = { Text(ch) },
                            )
                        }
                    }
                }
            }

            if (uiState.filteredSessions.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.EditCalendar,
                        title = if (hasActiveFilter) "Tidak Ada Sesi Sesuai Filter" else "Belum Ada Catatan Sesi",
                        description = if (hasActiveFilter) {
                            "Coba ubah atau reset filter pembimbing, bab, atau status konfirmasi."
                        } else {
                            "Catat setiap sesi bimbingan dengan Pembimbing 1 atau Pembimbing 2 agar arahan revisi tersimpan rapi."
                        },
                        actionLabel = if (hasActiveFilter) "Reset Filter" else "Catat Sesi Bimbingan",
                        onActionClick = {
                            if (hasActiveFilter) onClearFilters() else showCreateDialog = true
                        },
                    )
                }
            } else {
                items(uiState.filteredSessions, key = { it.id }) { session ->
                    val doneCount = session.revisions.count { it.status.isDone }
                    val totalCount = session.revisions.size
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSessionClick(session.id) },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = FormatUtils.formatDateId(session.sessionDate),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                ApprovalStatusBadge(session.approvalStatus)
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                ChapterTag(session.chapterFocus)
                                MethodBadge(session.method)
                            }
                            Text(
                                text = "${session.advisorRole.ifBlank { "Pembimbing" }}: ${session.advisorName}",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = session.summaryNotes,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (totalCount == 0) {
                                        "Belum ada item revisi"
                                    } else {
                                        "Revisi: $doneCount/$totalCount selesai"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    text = "Lihat Detail →",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionFormDialog(
    advisors: List<AdvisorDto>,
    chapters: List<String>,
    initialSession: SupervisionSessionDto?,
    onSave: (
        advisorId: String,
        sessionDate: String,
        method: SessionMethod,
        chapterFocus: String,
        summaryNotes: String,
    ) -> Unit,
    onDismiss: () -> Unit,
    onAddAdvisorFirst: (() -> Unit)? = null,
) {
    if (advisors.isEmpty()) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Tambahkan Pembimbing Terlebih Dahulu") },
            text = {
                Text(
                    "Anda perlu menambahkan minimal satu Dosen Pembimbing (Pembimbing 1 atau 2) di Profil Proyek TA sebelum mencatat sesi bimbingan.",
                )
            },
            confirmButton = {
                Button(onClick = { onAddAdvisorFirst?.invoke() ?: onDismiss() }) {
                    Text("Buka Pengaturan TA")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) { Text("Batal") }
            },
        )
        return
    }

    var selectedAdvisorId by remember {
        mutableStateOf(initialSession?.advisorId ?: advisors.first().id)
    }
    var sessionDate by remember {
        mutableStateOf(initialSession?.sessionDate?.take(10) ?: FormatUtils.todayIsoDate())
    }
    var selectedMethod by remember {
        mutableStateOf(initialSession?.method ?: SessionMethod.OFFLINE)
    }
    var selectedChapter by remember {
        mutableStateOf(initialSession?.chapterFocus ?: chapters.first())
    }
    var summaryNotes by remember {
        mutableStateOf(initialSession?.summaryNotes ?: "")
    }
    var chapterDropdownExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (initialSession == null) "Catat Sesi Bimbingan" else "Edit Sesi Bimbingan")
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Dosen Pembimbing", style = MaterialTheme.typography.labelMedium)
                advisors.forEach { adv ->
                    FilterChip(
                        selected = selectedAdvisorId == adv.id,
                        onClick = { selectedAdvisorId = adv.id },
                        label = { Text("${adv.role}: ${adv.name}") },
                    )
                }

                OutlinedTextField(
                    value = sessionDate,
                    onValueChange = { sessionDate = it },
                    label = { Text("Tanggal Sesi (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Text("Metode Bimbingan", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SessionMethod.entries.forEach { m ->
                        FilterChip(
                            selected = selectedMethod == m,
                            onClick = { selectedMethod = m },
                            label = { Text(m.label) },
                        )
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = chapterDropdownExpanded,
                    onExpandedChange = { chapterDropdownExpanded = !chapterDropdownExpanded },
                ) {
                    OutlinedTextField(
                        value = selectedChapter,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Bab Utama yang Dibahas") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = chapterDropdownExpanded)
                        },
                        modifier = Modifier
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth(),
                    )
                    ExposedDropdownMenu(
                        expanded = chapterDropdownExpanded,
                        onDismissRequest = { chapterDropdownExpanded = false },
                    ) {
                        chapters.forEach { ch ->
                            DropdownMenuItem(
                                text = { Text(ch) },
                                onClick = {
                                    selectedChapter = ch
                                    chapterDropdownExpanded = false
                                },
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = summaryNotes,
                    onValueChange = { summaryNotes = it },
                    label = { Text("Ringkasan Arahan / Catatan Umum") },
                    placeholder = { Text("Tuliskan arahan utama dosen pada pertemuan ini...") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (summaryNotes.trim().isNotEmpty() && FormatUtils.isValidIsoDate(sessionDate)) {
                        onSave(
                            selectedAdvisorId,
                            sessionDate.trim(),
                            selectedMethod,
                            selectedChapter,
                            summaryNotes.trim(),
                        )
                    }
                },
                enabled = summaryNotes.trim().isNotEmpty() && FormatUtils.isValidIsoDate(sessionDate),
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        },
    )
}
