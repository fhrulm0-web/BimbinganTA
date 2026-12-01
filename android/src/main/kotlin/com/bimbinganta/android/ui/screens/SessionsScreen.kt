package com.bimbinganta.android.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.EditCalendar
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FilterAltOff
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bimbinganta.android.ui.components.BimbinganTopBar
import com.bimbinganta.android.ui.components.CompactDropdownFilter
import com.bimbinganta.android.ui.components.EmptyStateCard
import com.bimbinganta.android.ui.components.ErrorBanner
import com.bimbinganta.android.ui.components.FilterChipStrip
import com.bimbinganta.android.ui.components.StatusDotLabel
import com.bimbinganta.android.ui.components.approvalDotColor
import com.bimbinganta.android.ui.components.compactLabel
import com.bimbinganta.android.ui.theme.tabularNumbers
import com.bimbinganta.android.util.FormatUtils
import com.bimbinganta.android.viewmodel.WorkspaceUiState
import com.bimbinganta.shared.model.AdvisorDto
import com.bimbinganta.shared.model.ApprovalStatus
import com.bimbinganta.shared.model.SessionMethod
import com.bimbinganta.shared.model.SupervisionSessionDto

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
    var advisorMenuExpanded by remember { mutableStateOf(false) }
    var statusMenuExpanded by remember { mutableStateOf(false) }
    var chapterMenuExpanded by remember { mutableStateOf(false) }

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

    val selectedAdvisorName = uiState.advisors
        .firstOrNull { it.id == uiState.sessionFilterAdvisorId }
        ?.name ?: "Pembimbing"
    val selectedStatusLabel = uiState.sessionFilterStatus?.label ?: "Status"
    val selectedChapterLabel = uiState.sessionFilterChapter ?: "Bab"

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            BimbinganTopBar(
                title = "Sesi Bimbingan",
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
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = MaterialTheme.shapes.extraLarge,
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
        ) {
            if (!uiState.errorMessage.isNullOrBlank()) {
                item {
                    ErrorBanner(message = uiState.errorMessage, onDismiss = onDismissError)
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }

            // 1-Row Compact Filter Bar
            item {
                FilterChipStrip(modifier = Modifier.padding(bottom = 8.dp)) {
                    Box {
                        CompactDropdownFilter(
                            selectedLabel = selectedAdvisorName,
                            isActive = uiState.sessionFilterAdvisorId != null,
                            onClick = { advisorMenuExpanded = true },
                        )
                        DropdownMenu(
                            expanded = advisorMenuExpanded,
                            onDismissRequest = { advisorMenuExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("Semua Pembimbing") },
                                onClick = {
                                    onFilterAdvisor(null)
                                    advisorMenuExpanded = false
                                },
                            )
                            uiState.advisors.forEach { advisor ->
                                DropdownMenuItem(
                                    text = { Text("${advisor.role} · ${advisor.name}") },
                                    onClick = {
                                        onFilterAdvisor(advisor.id)
                                        advisorMenuExpanded = false
                                    },
                                )
                            }
                        }
                    }

                    Box {
                        CompactDropdownFilter(
                            selectedLabel = selectedStatusLabel,
                            isActive = uiState.sessionFilterStatus != null,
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
                            ApprovalStatus.entries.forEach { status ->
                                DropdownMenuItem(
                                    text = { Text(status.label) },
                                    onClick = {
                                        onFilterStatus(status)
                                        statusMenuExpanded = false
                                    },
                                )
                            }
                        }
                    }

                    Box {
                        CompactDropdownFilter(
                            selectedLabel = selectedChapterLabel,
                            isActive = uiState.sessionFilterChapter != null,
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
                            uiState.chapters.forEach { chapter ->
                                DropdownMenuItem(
                                    text = { Text(chapter) },
                                    onClick = {
                                        onFilterChapter(chapter)
                                        chapterMenuExpanded = false
                                    },
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }

            if (uiState.filteredSessions.isEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(16.dp))
                    EmptyStateCard(
                        icon = Icons.Outlined.EditCalendar,
                        title = if (hasActiveFilter) "Tidak ada sesi sesuai filter" else "Belum ada catatan sesi",
                        description = "",
                        actionLabel = if (hasActiveFilter) "Reset Filter" else "Catat Sesi",
                        onActionClick = {
                            if (hasActiveFilter) onClearFilters() else showCreateDialog = true
                        },
                    )
                }
            } else {
                items(uiState.filteredSessions, key = { it.id }) { session ->
                    val doneCount = session.revisions.count { it.status.isDone }
                    val totalCount = session.revisions.size
                    val dotColor = approvalDotColor(session.approvalStatus)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSessionClick(session.id) }
                            .padding(vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${FormatUtils.formatDateId(
                                    session.sessionDate,
                                    shortMonth = true,
                                )} · ${session.chapterFocus} · ${session.method.label}",
                                style = MaterialTheme.typography.bodySmall.tabularNumbers(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            StatusDotLabel(
                                label = session.approvalStatus.compactLabel(),
                                dotColor = dotColor,
                                textColor = dotColor,
                            )
                        }

                        Text(
                            text = session.advisorName,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )

                        Text(
                            text = session.summaryNotes,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            val progressIcon = when {
                                totalCount > 0 && doneCount == totalCount -> Icons.Outlined.CheckCircleOutline
                                session.approvalStatus == ApprovalStatus.NEEDS_REVISION -> Icons.Outlined.ErrorOutline
                                else -> Icons.Outlined.Schedule
                            }
                            Icon(
                                imageVector = progressIcon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = if (totalCount == 0) {
                                    "Belum ada item revisi"
                                } else {
                                    "$doneCount/$totalCount revisi selesai"
                                },
                                style = MaterialTheme.typography.labelMedium.tabularNumbers(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }

            item { Spacer(modifier = Modifier.height(84.dp)) }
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
                Text("Minimal satu Dosen Pembimbing perlu ditambahkan di Profil Proyek TA.")
            },
            confirmButton = {
                Button(
                    onClick = { onAddAdvisorFirst?.invoke() ?: onDismiss() },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                    Text("Buka Profil TA")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) { Text("Batal") }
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
                        label = { Text("${adv.role} · ${adv.name}") },
                    )
                }

                OutlinedTextField(
                    value = sessionDate,
                    onValueChange = { sessionDate = it },
                    label = { Text("Tanggal Sesi (YYYY-MM-DD)") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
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
                        label = { Text("Bab Utama") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = chapterDropdownExpanded)
                        },
                        shape = MaterialTheme.shapes.small,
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
                    label = { Text("Ringkasan Arahan") },
                    placeholder = { Text("Arahan utama dosen pada pertemuan ini...") },
                    minLines = 3,
                    maxLines = 6,
                    shape = MaterialTheme.shapes.small,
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
