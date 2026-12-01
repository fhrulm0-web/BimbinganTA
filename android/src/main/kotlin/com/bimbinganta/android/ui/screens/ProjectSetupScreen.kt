package com.bimbinganta.android.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bimbinganta.android.ui.components.BimbinganTopBar
import com.bimbinganta.android.ui.components.ConfirmDeleteDialog
import com.bimbinganta.android.ui.components.ErrorBanner
import com.bimbinganta.android.ui.components.StudentProfileFormDialog
import com.bimbinganta.android.ui.theme.tabularNumbers
import com.bimbinganta.android.viewmodel.WorkspaceUiState
import com.bimbinganta.shared.model.AdvisorDto
import com.bimbinganta.shared.model.BimbinganConstants
import com.bimbinganta.shared.model.StudentDto

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProjectSetupScreen(
    student: StudentDto,
    uiState: WorkspaceUiState,
    isEditMode: Boolean,
    onNavigateBack: (() -> Unit)?,
    onUpdateStudent: (fullName: String, nim: String, studyProgram: String, email: String) -> Unit,
    onSaveProject: (title: String, academicYear: String, chapters: List<String>) -> Unit,
    onAddAdvisor: (role: String, name: String, nidnNip: String?) -> Unit,
    onUpdateAdvisor: (advisorId: String, role: String, name: String, nidnNip: String?) -> Unit,
    onDeleteAdvisor: (advisorId: String) -> Unit,
    onSwitchProfile: () -> Unit,
    onDismissError: () -> Unit,
) {
    var title by remember(uiState.project?.id) { mutableStateOf(uiState.project?.title ?: "") }
    var academicYear by remember(uiState.project?.id) {
        mutableStateOf(uiState.project?.academicYear ?: "2025/2026")
    }
    val chapters = remember(uiState.project?.id) {
        mutableStateListOf<String>().apply {
            addAll(uiState.project?.chaptersConfig?.takeIf { it.isNotEmpty() } ?: BimbinganConstants.DEFAULT_CHAPTERS)
        }
    }
    var customChapter by remember { mutableStateOf("") }

    var showStudentDialog by remember { mutableStateOf(false) }
    var showAdvisorDialog by remember { mutableStateOf(false) }
    var editingAdvisor by remember { mutableStateOf<AdvisorDto?>(null) }
    var advisorToDelete by remember { mutableStateOf<AdvisorDto?>(null) }

    if (showStudentDialog) {
        StudentProfileFormDialog(
            initialStudent = student,
            onSave = { nextName, nextNim, nextProdi, nextEmail ->
                onUpdateStudent(nextName, nextNim, nextProdi, nextEmail)
                showStudentDialog = false
            },
            onDismiss = { showStudentDialog = false },
        )
    }

    if (showAdvisorDialog) {
        AdvisorFormDialog(
            initialAdvisor = editingAdvisor,
            existingAdvisors = uiState.advisors,
            onSave = { role, name, nip ->
                val target = editingAdvisor
                if (target == null) {
                    onAddAdvisor(role, name, nip)
                } else {
                    onUpdateAdvisor(target.id, role, name, nip)
                }
                showAdvisorDialog = false
                editingAdvisor = null
            },
            onDismiss = {
                showAdvisorDialog = false
                editingAdvisor = null
            },
        )
    }

    advisorToDelete?.let { adv ->
        val affectedSessionCount = uiState.sessions.count { it.advisorId == adv.id }
        val deleteMessage = if (affectedSessionCount > 0) {
            "${adv.name} (${adv.role}) memiliki $affectedSessionCount sesi bimbingan. Menghapus dosen ini akan ikut menghapus seluruh sesi dan item revisi terkait. Jika hanya salah ketik nama atau NIP, gunakan tombol Edit."
        } else {
            "Apakah Anda yakin ingin menghapus ${adv.name} (${adv.role})?"
        }
        ConfirmDeleteDialog(
            title = "Hapus Dosen Pembimbing?",
            message = deleteMessage,
            onConfirm = {
                onDeleteAdvisor(adv.id)
                advisorToDelete = null
            },
            onDismiss = { advisorToDelete = null },
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            BimbinganTopBar(
                title = "Profil Proyek TA",
                navigationIcon = if (isEditMode && onNavigateBack != null) {
                    {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Kembali",
                            )
                        }
                    }
                } else {
                    null
                },
                actions = {
                    IconButton(onClick = onSwitchProfile) {
                        Icon(
                            imageVector = Icons.Outlined.ManageAccounts,
                            contentDescription = "Ganti Profil",
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            if (!uiState.errorMessage.isNullOrBlank()) {
                ErrorBanner(message = uiState.errorMessage, onDismiss = onDismissError)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = student.fullName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    val metaParts = buildList {
                        add(student.nim)
                        add(student.studyProgram)
                        if (student.email.isNotBlank() && !student.email.endsWith("@mahasiswa.local")) {
                            add(student.email)
                        }
                    }
                    Text(
                        text = metaParts.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall.tabularNumbers(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = { showStudentDialog = true }) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "Ubah profil mahasiswa",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Tugas Akhir",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )

                Text(
                    text = "Judul skripsi",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = { Text("Judul skripsi / tugas akhir") },
                    minLines = 2,
                    maxLines = 4,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                )

                Text(
                    text = "Tahun akademik",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                OutlinedTextField(
                    value = academicYear,
                    onValueChange = { academicYear = it },
                    placeholder = { Text("2025/2026") },
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.DateRange,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                )

                Text(
                    text = "Daftar bab",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    chapters.forEach { chapter ->
                        val canRemove = chapters.size > 1
                        InputChip(
                            selected = false,
                            onClick = { if (canRemove) chapters.remove(chapter) },
                            shape = MaterialTheme.shapes.small,
                            label = { Text(chapter, style = MaterialTheme.typography.labelMedium) },
                            trailingIcon = if (canRemove) {
                                {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Hapus $chapter",
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            } else {
                                null
                            },
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = customChapter,
                        onValueChange = { customChapter = it },
                        placeholder = { Text("Tambah bab") },
                        singleLine = true,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = {
                            val cleaned = customChapter.trim()
                            if (cleaned.isNotEmpty() && cleaned !in chapters) {
                                chapters.add(cleaned)
                                customChapter = ""
                            }
                        },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    ) {
                        Text("+ Tambah", fontWeight = FontWeight.SemiBold)
                    }
                }

                Button(
                    onClick = { onSaveProject(title, academicYear, chapters.toList()) },
                    enabled = !uiState.isMutating,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = MaterialTheme.shapes.small,
                ) {
                    Text(
                        text = if (uiState.project == null) "Simpan Proyek & Lanjut" else "Simpan Proyek",
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val canAddAdvisor = uiState.advisors.size < BimbinganConstants.MAX_ADVISORS_PER_PROJECT
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Dosen Pembimbing",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    if (canAddAdvisor) {
                        TextButton(
                            onClick = {
                                editingAdvisor = null
                                showAdvisorDialog = true
                            },
                            enabled = uiState.project != null && !uiState.isMutating,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        ) {
                            Text("+ Tambah", fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        Text(
                            text = "Maks. ${BimbinganConstants.MAX_ADVISORS_PER_PROJECT} pembimbing",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (uiState.advisors.isEmpty()) {
                    Text(
                        text = "Belum ada dosen pembimbing.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        uiState.advisors.forEachIndexed { index, advisor ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = advisor.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                    val meta = buildString {
                                        append(advisor.role)
                                        if (!advisor.nidnNip.isNullOrBlank()) {
                                            append(" · NIP ${advisor.nidnNip}")
                                        }
                                    }
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.bodySmall.tabularNumbers(),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Row {
                                    IconButton(
                                        onClick = {
                                            editingAdvisor = advisor
                                            showAdvisorDialog = true
                                        },
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Edit,
                                            contentDescription = "Ubah pembimbing",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    IconButton(onClick = { advisorToDelete = advisor }) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Hapus pembimbing",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                            if (index < uiState.advisors.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun AdvisorFormDialog(
    initialAdvisor: AdvisorDto?,
    existingAdvisors: List<AdvisorDto>,
    onSave: (role: String, name: String, nidnNip: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val takenRoles = existingAdvisors
        .filter { it.id != initialAdvisor?.id }
        .map { it.role }
        .toSet()
    val defaultRole = initialAdvisor?.role ?: if (BimbinganConstants.ADVISOR_ROLE_1 in takenRoles) {
        BimbinganConstants.ADVISOR_ROLE_2
    } else {
        BimbinganConstants.ADVISOR_ROLE_1
    }
    var selectedRole by remember { mutableStateOf(defaultRole) }
    var name by remember { mutableStateOf(initialAdvisor?.name ?: "") }
    var nidnNip by remember { mutableStateOf(initialAdvisor?.nidnNip ?: "") }
    val isRoleAvailable = selectedRole !in takenRoles

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (initialAdvisor == null) "Tambah Pembimbing" else "Edit Pembimbing")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Peran", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(BimbinganConstants.ADVISOR_ROLE_1, BimbinganConstants.ADVISOR_ROLE_2).forEach { role ->
                        FilterChip(
                            selected = selectedRole == role,
                            onClick = { selectedRole = role },
                            enabled = role !in takenRoles,
                            label = { Text(role) },
                        )
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama lengkap & gelar") },
                    placeholder = { Text("Contoh: Dr. Sari Wulandari, M.Kom.") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = nidnNip,
                    onValueChange = { nidnNip = it },
                    label = { Text("NIP / NIDN (opsional)") },
                    placeholder = { Text("Nomor induk dosen") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().length >= 2 && isRoleAvailable) {
                        onSave(selectedRole, name.trim(), nidnNip.trim().takeIf { it.isNotEmpty() })
                    }
                },
                enabled = name.trim().length >= 2 && isRoleAvailable,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
            ) {
                Text("Batal")
            }
        },
    )
}
