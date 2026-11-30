package com.bimbinganta.android.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import com.bimbinganta.android.ui.components.ConfirmDeleteDialog
import com.bimbinganta.android.ui.components.DisclaimerBanner
import com.bimbinganta.android.ui.components.EmptyStateCard
import com.bimbinganta.android.ui.components.MethodBadge
import com.bimbinganta.android.ui.components.PriorityBadge
import com.bimbinganta.android.ui.components.RevisionStatusBadge
import com.bimbinganta.android.ui.components.SectionHeader
import com.bimbinganta.android.ui.theme.AcademicEmerald
import com.bimbinganta.android.ui.theme.AcademicEmeraldContainer
import com.bimbinganta.android.ui.theme.AcademicRose
import com.bimbinganta.android.ui.theme.AcademicRoseContainer
import com.bimbinganta.android.util.FormatUtils
import com.bimbinganta.android.viewmodel.MagicLinkUiState
import com.bimbinganta.android.viewmodel.WorkspaceUiState
import com.bimbinganta.shared.model.ReviewDecision
import com.bimbinganta.shared.model.RevisionItemDto
import com.bimbinganta.shared.model.RevisionPriority
import com.bimbinganta.shared.model.RevisionStatus
import com.bimbinganta.shared.model.SessionMethod
import com.bimbinganta.shared.model.StudentDto
import com.bimbinganta.shared.model.SupervisionSessionDto

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SessionDetailScreen(
    student: StudentDto,
    session: SupervisionSessionDto?,
    workspaceState: WorkspaceUiState,
    magicLinkState: MagicLinkUiState,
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
    onLoadMagicLinks: (String) -> Unit,
    onSelectExpiryDays: (Int) -> Unit,
    onUpdatePin: (String) -> Unit,
    onCreateMagicLink: (String) -> Unit,
    onRevokeMagicLink: (sessionId: String, tokenId: String) -> Unit,
    onDismissMagicLinkMessages: () -> Unit,
    onShowSnackbar: (String) -> Unit,
) {
    if (session == null) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Detail Sesi") },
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
                    description = "Data sesi bimbingan mungkin sudah dihapus.",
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
    var showMagicLinkSheet by remember { mutableStateOf(false) }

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
            message = "Semua item revisi dan tautan Magic Link pada sesi ini juga akan terhapus.",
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
            message = "Item revisi \"${rev.description.take(80)}\" akan dihapus dari sesi ini.",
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

    if (showMagicLinkSheet) {
        MagicLinkSheet(
            student = student,
            session = session,
            uiState = magicLinkState,
            onSelectExpiryDays = onSelectExpiryDays,
            onUpdatePin = onUpdatePin,
            onCreateLink = { onCreateMagicLink(session.id) },
            onRevokeLink = { tokenId -> onRevokeMagicLink(session.id, tokenId) },
            onDismissMessages = onDismissMagicLinkMessages,
            onShowSnackbar = onShowSnackbar,
            onDismiss = { showMagicLinkSheet = false },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detail Sesi Bimbingan") },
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
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Ringkasan Sesi
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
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
                        Text(
                            text = "${session.advisorRole.ifBlank { "Pembimbing" }}: ${session.advisorName}",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            ChapterTag(session.chapterFocus)
                            MethodBadge(session.method)
                        }
                        Text(
                            text = "Ringkasan Arahan Dosen",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = session.summaryNotes,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }

            // Keputusan Dosen Terbaru (jika ada)
            session.latestApproval?.let { log ->
                item {
                    val isAcc = log.decision == ReviewDecision.ACC
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = if (isAcc) {
                            AcademicEmeraldContainer.copy(
                                alpha = 0.7f,
                            )
                        } else {
                            AcademicRoseContainer.copy(alpha = 0.7f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isAcc) AcademicEmerald.copy(alpha = 0.4f) else AcademicRose.copy(alpha = 0.4f),
                        ),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "Respon Dosen Terbaru: ${log.decision.label}",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isAcc) AcademicEmerald else AcademicRose,
                            )
                            if (!log.advisorNote.isNullOrBlank()) {
                                Text(
                                    text = "\"${log.advisorNote}\"",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            Text(
                                text = "Tercatat pada ${FormatUtils.formatDateTimeId(log.decidedAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // CTA Magic Link Konfirmasi Dosen
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "Magic Link Konfirmasi Dosen",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                        Text(
                            text = "Bagikan tautan review singkat tanpa login kepada ${session.advisorName} " +
                                "untuk meminta ACC progres atau catatan perbaikan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                        )
                        Button(
                            onClick = {
                                onLoadMagicLinks(session.id)
                                showMagicLinkSheet = true
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Outlined.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(8.dp))
                            Text("Kelola & Bagikan Magic Link")
                        }
                    }
                }
            }

            item { DisclaimerBanner() }

            // Header Daftar Revisi
            item {
                SectionHeader(
                    title = "Daftar Item Revisi (${session.revisions.size})",
                    subtitle = "Pecah arahan dosen menjadi butir tindakan dan tautkan rujukan jurnal.",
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
                        title = "Belum Ada Item Revisi",
                        description = "Tambahkan poin revisi spesifik dari sesi ini agar progres pengerjaan " +
                            "mudah dipantau dan direview dosen.",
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
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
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
                    PriorityBadge(revision.priority)
                    RevisionStatusBadge(revision.status)
                    ChapterTag(revision.chapter)
                }
                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit revisi", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = "Hapus revisi",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            Text(
                text = revision.description,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
            )

            if (!sessionSubtitle.isNullOrBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = sessionSubtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (onOpenSession != null) {
                        TextButton(onClick = onOpenSession) {
                            Text("Buka Sesi")
                        }
                    }
                }
            }

            if (!revision.studentProgressNote.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "Catatan Progres Mahasiswa:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = revision.studentProgressNote!!,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }

            // Quick status progression chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(
                    RevisionStatus.NOT_STARTED,
                    RevisionStatus.IN_PROGRESS,
                    RevisionStatus.COMPLETED,
                ).forEach { st ->
                    FilterChip(
                        selected = revision.status == st,
                        onClick = { if (revision.status != st) onQuickStatusChange(st) },
                        label = { Text(st.label, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }

            // Referensi Jurnal Tertaut
            if (revision.references.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Jurnal Referensi Tertaut (${revision.references.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        revision.references.forEach { ref ->
                            InputChip(
                                selected = true,
                                onClick = {},
                                leadingIcon = {
                                    Icon(
                                        Icons.AutoMirrored.Outlined.MenuBook,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                    )
                                },
                                label = {
                                    Text(
                                        text = "${ref.title.take(
                                            36,
                                        )}${if (ref.title.length > 36) "…" else ""}${ref.publishedYear?.let {
                                            " ($it)"
                                        } ?: ""}",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelSmall,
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
            }

            OutlinedButton(
                onClick = onOpenReferencePicker,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
            ) {
                Icon(Icons.AutoMirrored.Outlined.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.size(6.dp))
                Text("Tautkan Jurnal Referensi DOI")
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
                    placeholder = { Text("Mis. Tambahkan 3 referensi jurnal 5 tahun terakhir pada Bab 2") },
                    minLines = 2,
                    maxLines = 5,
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
                    label = { Text("Catatan Progres Mahasiswa (Opsional)") },
                    placeholder = { Text("Jelaskan bagian naskah yang sudah diperbaiki...") },
                    minLines = 2,
                    maxLines = 4,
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
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        },
    )
}
