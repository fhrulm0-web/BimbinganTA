package com.bimbinganta.android.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import com.bimbinganta.android.ui.components.ConfirmDeleteDialog
import com.bimbinganta.android.ui.components.ErrorBanner
import com.bimbinganta.android.ui.components.SectionHeader
import com.bimbinganta.android.ui.components.ServerUrlDialog
import com.bimbinganta.android.viewmodel.WorkspaceUiState
import com.bimbinganta.shared.model.AdvisorDto
import com.bimbinganta.shared.model.BimbinganConstants
import com.bimbinganta.shared.model.StudentDto

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProjectSetupScreen(
    student: StudentDto,
    uiState: WorkspaceUiState,
    serverUrl: String,
    isEditMode: Boolean,
    onNavigateBack: (() -> Unit)?,
    onSaveProject: (title: String, academicYear: String, chapters: List<String>) -> Unit,
    onAddAdvisor: (role: String, name: String, nidnNip: String?) -> Unit,
    onUpdateAdvisor: (advisorId: String, role: String, name: String, nidnNip: String?) -> Unit,
    onDeleteAdvisor: (advisorId: String) -> Unit,
    onUpdateServerUrl: (String) -> Unit,
    onLogout: () -> Unit,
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

    var showAdvisorDialog by remember { mutableStateOf(false) }
    var editingAdvisor by remember { mutableStateOf<AdvisorDto?>(null) }
    var advisorToDelete by remember { mutableStateOf<AdvisorDto?>(null) }
    var showServerDialog by remember { mutableStateOf(false) }

    if (showServerDialog) {
        ServerUrlDialog(
            currentUrl = serverUrl,
            onSave = onUpdateServerUrl,
            onDismiss = { showServerDialog = false },
        )
    }

    if (showAdvisorDialog) {
        AdvisorFormDialog(
            initialAdvisor = editingAdvisor,
            existingRoles = uiState.advisors.map { it.role },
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
        ConfirmDeleteDialog(
            title = "Hapus Dosen Pembimbing?",
            message = "Apakah Anda yakin ingin menghapus ${adv.name} (${adv.role}) dari proyek TA ini?",
            onConfirm = {
                onDeleteAdvisor(adv.id)
                advisorToDelete = null
            },
            onDismiss = { advisorToDelete = null },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(if (isEditMode) "Profil Proyek TA & Pembimbing" else "Siapkan Proyek Skripsi / TA")
                },
                navigationIcon = {
                    if (onNavigateBack != null) {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Kembali")
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { showServerDialog = true }) {
                        Icon(Icons.Outlined.Settings, contentDescription = "Pengaturan Server")
                    }
                    IconButton(onClick = onLogout) {
                        Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = "Keluar")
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
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (!uiState.errorMessage.isNullOrBlank()) {
                ErrorBanner(message = uiState.errorMessage, onDismiss = onDismissError)
            }

            // Kartu Identitas Mahasiswa
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                ),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = student.fullName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        text = "NIM ${student.nim} • ${student.studyProgram}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                    )
                    Text(
                        text = student.email,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                    )
                }
            }

            // Formulir Judul & Struktur Bab
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SectionHeader(
                        title = "Detail Tugas Akhir / Skripsi",
                        subtitle = "Atur judul, tahun akademik, dan daftar bab yang akan dilacak.",
                    )

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Judul Skripsi / Tugas Akhir") },
                        placeholder = { Text("Contoh: Sistem Pendukung Keputusan Deteksi Dini...") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    OutlinedTextField(
                        value = academicYear,
                        onValueChange = { academicYear = it },
                        label = { Text("Tahun Akademik") },
                        placeholder = { Text("Contoh: 2025/2026") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Text(
                        text = "Daftar Bab Skripsi (Default Bab 1–5 + Kustom)",
                        style = MaterialTheme.typography.labelLarge,
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        chapters.forEach { chapter ->
                            InputChip(
                                selected = false,
                                onClick = {},
                                label = { Text(chapter, style = MaterialTheme.typography.labelMedium) },
                                trailingIcon = {
                                    if (chapters.size > 1) {
                                        IconButton(
                                            onClick = { chapters.remove(chapter) },
                                            modifier = Modifier.size(18.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Close,
                                                contentDescription = "Hapus bab",
                                                modifier = Modifier.size(14.dp),
                                            )
                                        }
                                    }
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
                            label = { Text("Tambah Bab Kustom") },
                            placeholder = { Text("Mis. Lampiran / Proposal") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedButton(
                            onClick = {
                                val cleaned = customChapter.trim()
                                if (cleaned.isNotEmpty() && cleaned !in chapters) {
                                    chapters.add(cleaned)
                                    customChapter = ""
                                }
                            },
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("Tambah")
                        }
                    }

                    Button(
                        onClick = { onSaveProject(title, academicYear, chapters.toList()) },
                        enabled = !uiState.isMutating,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(
                            text = if (uiState.project == null) "Simpan Proyek TA" else "Perbarui Profil Proyek TA",
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            // Manajemen Dosen Pembimbing 1 & 2
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SectionHeader(
                        title = "Dosen Pembimbing 1 & 2",
                        subtitle = if (uiState.project == null) {
                            "Simpan proyek TA di atas terlebih dahulu untuk menambahkan dosen pembimbing."
                        } else {
                            "Tambahkan Pembimbing 1 & Pembimbing 2 untuk pencatatan sesi dan Kartu Kendali PDF."
                        },
                    )

                    if (uiState.advisors.isEmpty()) {
                        Text(
                            text = "Belum ada dosen pembimbing terdaftar.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        uiState.advisors.forEach { advisor ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                ),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = advisor.role,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = advisor.name,
                                            style = MaterialTheme.typography.titleSmall,
                                        )
                                        if (!advisor.nidnNip.isNullOrBlank()) {
                                            Text(
                                                text = "NIP/NIDN: ${advisor.nidnNip}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    Row {
                                        IconButton(
                                            onClick = {
                                                editingAdvisor = advisor
                                                showAdvisorDialog = true
                                            },
                                        ) {
                                            Icon(Icons.Outlined.Edit, contentDescription = "Ubah pembimbing")
                                        }
                                        IconButton(onClick = { advisorToDelete = advisor }) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Hapus pembimbing")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            editingAdvisor = null
                            showAdvisorDialog = true
                        },
                        enabled = uiState.project != null && !uiState.isMutating,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("Tambah Dosen Pembimbing")
                    }
                }
            }

            if (isEditMode && onNavigateBack != null) {
                Button(
                    onClick = onNavigateBack,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text("Selesai & Kembali ke Beranda")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun AdvisorFormDialog(
    initialAdvisor: AdvisorDto?,
    existingRoles: List<String>,
    onSave: (role: String, name: String, nidnNip: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val defaultRole = initialAdvisor?.role ?: if (BimbinganConstants.ADVISOR_ROLE_1 in existingRoles) {
        BimbinganConstants.ADVISOR_ROLE_2
    } else {
        BimbinganConstants.ADVISOR_ROLE_1
    }
    var selectedRole by remember { mutableStateOf(defaultRole) }
    var name by remember { mutableStateOf(initialAdvisor?.name ?: "") }
    var nidnNip by remember { mutableStateOf(initialAdvisor?.nidnNip ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (initialAdvisor == null) "Tambah Dosen Pembimbing" else "Edit Dosen Pembimbing")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Peran Pembimbing", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(BimbinganConstants.ADVISOR_ROLE_1, BimbinganConstants.ADVISOR_ROLE_2).forEach { role ->
                        FilterChip(
                            selected = selectedRole == role,
                            onClick = { selectedRole = role },
                            label = { Text(role) },
                        )
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Lengkap & Gelar") },
                    placeholder = { Text("Contoh: Dr. Sari Wulandari, M.Kom.") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = nidnNip,
                    onValueChange = { nidnNip = it },
                    label = { Text("NIP / NIDN (Opsional)") },
                    placeholder = { Text("Untuk kop Kartu Kendali PDF") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().length >= 2) {
                        onSave(selectedRole, name.trim(), nidnNip.trim().takeIf { it.isNotEmpty() })
                    }
                },
                enabled = name.trim().length >= 2,
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        },
    )
}
