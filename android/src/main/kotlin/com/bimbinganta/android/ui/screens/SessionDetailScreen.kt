package com.bimbinganta.android.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.HowToReg
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bimbinganta.android.ui.components.BimbinganTopBar
import com.bimbinganta.android.ui.components.ConfirmDeleteDialog
import com.bimbinganta.android.ui.components.DisclaimerBanner
import com.bimbinganta.android.ui.components.EmptyStateCard
import com.bimbinganta.android.ui.components.SectionHeader
import com.bimbinganta.android.ui.components.StatusDotLabel
import com.bimbinganta.android.ui.components.TonalSectionCard
import com.bimbinganta.android.ui.components.approvalDotColor
import com.bimbinganta.android.ui.components.priorityDotColor
import com.bimbinganta.android.ui.theme.BimbinganThemeTokens
import com.bimbinganta.android.ui.theme.tabularNumbers
import com.bimbinganta.android.util.FormatUtils
import com.bimbinganta.android.viewmodel.WorkspaceUiState
import com.bimbinganta.shared.model.ApprovalStatus
import com.bimbinganta.shared.model.ReviewDecision
import com.bimbinganta.shared.model.RevisionItemDto
import com.bimbinganta.shared.model.RevisionPriority
import com.bimbinganta.shared.model.RevisionStatus
import com.bimbinganta.shared.model.SessionMethod
import com.bimbinganta.shared.model.StudentDto
import com.bimbinganta.shared.model.SupervisionSessionDto

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionDetailScreen(
    student: StudentDto,
    session: SupervisionSessionDto?,
    workspaceState: WorkspaceUiState,
    onNavigateBack: () -> Unit,
    onUpdateSession: (
        sessionId: String,
        advisorId: String,
        sessionDate: String,
        method: SessionMethod,
        chapterFocus: String,
        summaryNotes: String,
    ) -> Unit,
    onDeleteSession: (String) -> Unit,
    onRecordDecision: (sessionId: String, status: ApprovalStatus, advisorNote: String?) -> Unit,
    onCreateRevision: (
        sessionId: String,
        chapter: String,
        description: String,
        priority: RevisionPriority,
        status: RevisionStatus,
        studentProgressNote: String?,
    ) -> Unit,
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
    onOpenJournalsTab: () -> Unit,
    onShowSnackbar: (String) -> Unit,
) {
    if (session == null) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                BimbinganTopBar(
                    title = "Detail Sesi",
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Kembali")
                        }
                    },
                )
            },
        ) { padding ->
            Column(modifier = Modifier.padding(padding).padding(16.dp)) {
                EmptyStateCard(
                    title = "Sesi Tidak Ditemukan",
                    description = "",
                    actionLabel = "Kembali",
                    onActionClick = onNavigateBack,
                )
            }
        }
        return
    }

    var showEditSessionDialog by remember { mutableStateOf(false) }
    var showDeleteSessionDialog by remember { mutableStateOf(false) }
    var showRevisionDialog by remember { mutableStateOf(false) }
    var editingRevision by remember { mutableStateOf<RevisionItemDto?>(null) }
    var revisionToDelete by remember { mutableStateOf<RevisionItemDto?>(null) }
    var revisionForRefPicker by remember { mutableStateOf<RevisionItemDto?>(null) }
    var showConfirmationSheet by remember { mutableStateOf(false) }

    if (showEditSessionDialog) {
        SessionFormDialog(
            advisors = workspaceState.advisors,
            chapters = workspaceState.chapters,
            initialSession = session,
            onSave = { advisorId, date, method, chapter, summary ->
                onUpdateSession(session.id, advisorId, date, method, chapter, summary)
                showEditSessionDialog = false
            },
            onDismiss = { showEditSessionDialog = false },
        )
    }

    if (showDeleteSessionDialog) {
        ConfirmDeleteDialog(
            title = "Hapus Sesi Bimbingan?",
            message = "Semua item revisi pada sesi ini juga akan terhapus.",
            onConfirm = {
                showDeleteSessionDialog = false
                onDeleteSession(session.id)
            },
            onDismiss = { showDeleteSessionDialog = false },
        )
    }

    if (showRevisionDialog) {
        RevisionFormDialog(
            chapters = workspaceState.chapters,
            defaultChapter = session.chapterFocus,
            initialRevision = editingRevision,
            onSave = { chapter, desc, priority, status, note ->
                val target = editingRevision
                if (target == null) {
                    onCreateRevision(session.id, chapter, desc, priority, status, note)
                } else {
                    onUpdateRevision(target.id, chapter, desc, priority, status, note)
                }
                showRevisionDialog = false
                editingRevision = null
            },
            onDismiss = {
                showRevisionDialog = false
                editingRevision = null
            },
        )
    }

    revisionToDelete?.let { rev ->
        ConfirmDeleteDialog(
            title = "Hapus Item Revisi?",
            message = "Item revisi \"${rev.description.take(80)}\" akan dihapus.",
            onConfirm = {
                onDeleteRevision(rev.id)
                revisionToDelete = null
            },
            onDismiss = { revisionToDelete = null },
        )
    }

    revisionForRefPicker?.let { rev ->
        val freshRev = session.revisions.firstOrNull { it.id == rev.id } ?: rev
        ReferencePickerDialog(
            references = workspaceState.references,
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

    if (showConfirmationSheet) {
        AdvisorConfirmationSheet(
            student = student,
            project = workspaceState.project,
            session = session,
            isMutating = workspaceState.isMutating,
            onRecordDecision = { status, note -> onRecordDecision(session.id, status, note) },
            onShowSnackbar = onShowSnackbar,
            onDismiss = { showConfirmationSheet = false },
        )
    }

    val statusDotColor = approvalDotColor(session.approvalStatus)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            BimbinganTopBar(
                title = "Detail Sesi",
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    IconButton(onClick = { showEditSessionDialog = true }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit sesi")
                    }
                    IconButton(onClick = { showDeleteSessionDialog = true }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Hapus sesi")
                    }
                    IconButton(onClick = { showConfirmationSheet = true }) {
                        Icon(
                            imageVector = Icons.Outlined.HowToReg,
                            contentDescription = "Konfirmasi Dosen",
                            tint = MaterialTheme.colorScheme.primary,
                        )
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
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Session Editorial Header
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StatusDotLabel(
                            label = session.approvalStatus.label,
                            dotColor = statusDotColor,
                            textColor = statusDotColor,
                        )
                        Text(
                            text = "· ${FormatUtils.formatDateId(session.sessionDate, shortMonth = true)}",
                            style = MaterialTheme.typography.labelMedium.tabularNumbers(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Text(
                        text = session.advisorName,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )

                    Text(
                        text = "${session.advisorRole.ifBlank { "Pembimbing" }} · ${session.chapterFocus} · ${session.method.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = session.summaryNotes,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )

                    session.latestApproval?.let { log ->
                        Spacer(modifier = Modifier.height(6.dp))
                        val decisionColor = if (log.decision == ReviewDecision.ACC) {
                            BimbinganThemeTokens.colors.success
                        } else {
                            MaterialTheme.colorScheme.error
                        }
                        TonalSectionCard(contentPadding = PaddingValues(12.dp)) {
                            Text(
                                text = "Keputusan Dosen: ${log.decision.label}",
                                style = MaterialTheme.typography.labelLarge,
                                color = decisionColor,
                            )
                            if (!log.advisorNote.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "\"${log.advisorNote}\"",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            if (log.decidedAt.isNotBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = FormatUtils.formatDateTimeId(log.decidedAt),
                                    style = MaterialTheme.typography.labelSmall.tabularNumbers(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Button(
                        onClick = { showConfirmationSheet = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Send,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("Bagikan & Konfirmasi Dosen")
                    }
                }
            }

            item { HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant) }

            // Revision Items Section Header
            item {
                SectionHeader(
                    title = "Item Revisi (${session.revisions.size})",
                    actionLabel = "+ Tambah",
                    onActionClick = {
                        editingRevision = null
                        showRevisionDialog = true
                    },
                )
            }

            if (session.revisions.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.TaskAlt,
                        title = "Belum ada item revisi",
                        description = "",
                        actionLabel = "Tambah Item Revisi",
                        onActionClick = {
                            editingRevision = null
                            showRevisionDialog = true
                        },
                    )
                }
            } else {
                items(session.revisions, key = { it.id }) { rev ->
                    RevisionItemCard(
                        revision = rev,
                        onEdit = {
                            editingRevision = rev
                            showRevisionDialog = true
                        },
                        onDelete = { revisionToDelete = rev },
                        onQuickStatusChange = { nextStatus ->
                            onUpdateRevision(rev.id, null, null, null, nextStatus, null)
                        },
                        onOpenReferencePicker = { revisionForRefPicker = rev },
                        onUnlinkReference = { refId -> onUnlinkReference(rev.id, refId) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }

            item { DisclaimerBanner() }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RevisionItemCard(
    revision: RevisionItemDto,
    sessionSubtitle: String? = null,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onQuickStatusChange: (RevisionStatus) -> Unit,
    onOpenReferencePicker: () -> Unit,
    onUnlinkReference: (String) -> Unit,
    onOpenSession: (() -> Unit)? = null,
) {
    var statusMenuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StatusDotLabel(
                label = "${revision.priority.label} · ${revision.status.label} · ${revision.chapter}",
                dotColor = priorityDotColor(revision.priority),
                modifier = Modifier.weight(1f),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "Edit revisi",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Hapus revisi",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        Text(
            text = revision.description,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onBackground,
        )

        if (!sessionSubtitle.isNullOrBlank()) {
            Text(
                text = sessionSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        val metaFragments = buildList {
            if (!revision.studentProgressNote.isNullOrBlank()) {
                add("Progres: ${revision.studentProgressNote}")
            }
            if (revision.references.isNotEmpty()) {
                add("${revision.references.size} jurnal tertaut")
            }
        }
        if (metaFragments.isNotEmpty()) {
            Text(
                text = metaFragments.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (revision.references.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                revision.references.forEach { ref ->
                    InputChip(
                        selected = false,
                        onClick = {},
                        shape = MaterialTheme.shapes.small,
                        leadingIcon = {
                            Icon(
                                Icons.AutoMirrored.Outlined.MenuBook,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                            )
                        },
                        label = {
                            Text(
                                text = "${ref.title.take(32)}${if (ref.title.length > 32) "…" else ""}${ref.publishedYear?.let {
                                    " ($it)"
                                } ?: ""}",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelSmall.tabularNumbers(),
                            )
                        },
                        trailingIcon = {
                            IconButton(
                                onClick = { onUnlinkReference(ref.id) },
                                modifier = Modifier.size(18.dp),
                            ) {
                                Icon(
                                    Icons.Outlined.Close,
                                    contentDescription = "Lepas tautan jurnal",
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        },
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box {
                TextButton(
                    onClick = { statusMenuExpanded = true },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 40.dp),
                ) {
                    Text(
                        text = "Ubah Status",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                DropdownMenu(
                    expanded = statusMenuExpanded,
                    onDismissRequest = { statusMenuExpanded = false },
                ) {
                    listOf(
                        RevisionStatus.NOT_STARTED,
                        RevisionStatus.IN_PROGRESS,
                        RevisionStatus.COMPLETED,
                    ).forEach { st ->
                        DropdownMenuItem(
                            text = { Text(st.label) },
                            onClick = {
                                if (revision.status != st) {
                                    onQuickStatusChange(st)
                                }
                                statusMenuExpanded = false
                            },
                        )
                    }
                }
            }

            TextButton(
                onClick = onOpenReferencePicker,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier.defaultMinSize(minHeight = 40.dp),
            ) {
                Text(
                    text = "Referensi",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (onOpenSession != null) {
                Spacer(modifier = Modifier.weight(1f))
                TextButton(
                    onClick = onOpenSession,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 40.dp),
                ) {
                    Text(
                        text = "Buka Sesi",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RevisionFormDialog(
    chapters: List<String>,
    defaultChapter: String,
    initialRevision: RevisionItemDto?,
    onSave: (
        chapter: String,
        description: String,
        priority: RevisionPriority,
        status: RevisionStatus,
        studentProgressNote: String?,
    ) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedChapter by remember { mutableStateOf(initialRevision?.chapter ?: defaultChapter) }
    var description by remember { mutableStateOf(initialRevision?.description ?: "") }
    var priority by remember { mutableStateOf(initialRevision?.priority ?: RevisionPriority.MEDIUM) }
    var status by remember { mutableStateOf(initialRevision?.status ?: RevisionStatus.NOT_STARTED) }
    var progressNote by remember { mutableStateOf(initialRevision?.studentProgressNote ?: "") }
    var chapterExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialRevision == null) "Tambah Item Revisi" else "Edit Item Revisi") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ExposedDropdownMenuBox(
                    expanded = chapterExpanded,
                    onExpandedChange = { chapterExpanded = !chapterExpanded },
                ) {
                    OutlinedTextField(
                        value = selectedChapter,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Bab Terkait") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = chapterExpanded)
                        },
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth(),
                    )
                    ExposedDropdownMenu(
                        expanded = chapterExpanded,
                        onDismissRequest = { chapterExpanded = false },
                    ) {
                        chapters.forEach { ch ->
                            DropdownMenuItem(
                                text = { Text(ch) },
                                onClick = {
                                    selectedChapter = ch
                                    chapterExpanded = false
                                },
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Deskripsi Revisi") },
                    placeholder = { Text("Butir revisi dari arahan dosen...") },
                    minLines = 2,
                    maxLines = 5,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                )

                Text("Prioritas", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RevisionPriority.entries.forEach { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = { Text(p.label) },
                        )
                    }
                }

                Text("Status Pengerjaan", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    RevisionStatus.entries.forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st.label) },
                        )
                    }
                }

                OutlinedTextField(
                    value = progressNote,
                    onValueChange = { progressNote = it },
                    label = { Text("Catatan Progres (Opsional)") },
                    placeholder = { Text("Bagian naskah yang sudah diperbaiki...") },
                    minLines = 2,
                    maxLines = 4,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (description.trim().isNotEmpty()) {
                        onSave(
                            selectedChapter,
                            description.trim(),
                            priority,
                            status,
                            progressNote.trim().takeIf { it.isNotEmpty() },
                        )
                    }
                },
                enabled = description.trim().isNotEmpty(),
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
