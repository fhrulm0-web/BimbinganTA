package com.bimbinganta.android.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.FilterAltOff
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bimbinganta.android.data.PdfFileExporter
import com.bimbinganta.android.ui.components.ApprovalStatusBadge
import com.bimbinganta.android.ui.components.DisclaimerBanner
import com.bimbinganta.android.ui.components.EmptyStateCard
import com.bimbinganta.android.ui.components.ErrorBanner
import com.bimbinganta.android.ui.components.SectionHeader
import com.bimbinganta.android.util.FormatUtils
import com.bimbinganta.android.viewmodel.ExportPdfResult
import com.bimbinganta.android.viewmodel.ExportPdfUiState
import com.bimbinganta.android.viewmodel.WorkspaceUiState
import com.bimbinganta.shared.model.StudentDto
import com.bimbinganta.shared.model.SupervisionSessionDto

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportPdfScreen(
    student: StudentDto,
    workspaceState: WorkspaceUiState,
    exportState: ExportPdfUiState,
    previewSessions: List<SupervisionSessionDto>,
    onSelectAdvisor: (String?) -> Unit,
    onFromDateChange: (String) -> Unit,
    onToDateChange: (String) -> Unit,
    onResetFilters: () -> Unit,
    onExportPdf: (onReady: (ExportPdfResult) -> Unit) -> Unit,
    onShowSnackbar: (String) -> Unit,
    onDismissError: () -> Unit,
) {
    val context = LocalContext.current
    val selectedAdvisor = workspaceState.advisors.firstOrNull { it.id == exportState.selectedAdvisorId }
    val hasFilter = exportState.selectedAdvisorId != null ||
        exportState.fromDate.isNotBlank() ||
        exportState.toDate.isNotBlank()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Kartu Kendali Bimbingan PDF") },
                actions = {
                    if (hasFilter) {
                        IconButton(onClick = onResetFilters) {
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
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (!exportState.errorMessage.isNullOrBlank()) {
                item { ErrorBanner(message = exportState.errorMessage, onDismiss = onDismissError) }
            }

            item {
                DisclaimerBanner(
                    text = "PDF Kartu Kendali Bimbingan mencakup kolom tanda tangan fisik (basah) " +
                        "di setiap baris sesi dan blok pengesahan bawah halaman untuk disahkan langsung " +
                        "oleh dosen pembimbing sesuai ketentuan kampus.",
                )
            }

            // Filter Pembimbing & Rentang Tanggal
            item {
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
                            title = "Pengaturan Cetak Kartu Kendali",
                            subtitle = "Filter berdasarkan Pembimbing 1 / Pembimbing 2 dan rentang tanggal.",
                        )

                        Text("Pilih Dosen Pembimbing", style = MaterialTheme.typography.labelMedium)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterChip(
                                selected = exportState.selectedAdvisorId == null,
                                onClick = { onSelectAdvisor(null) },
                                label = { Text("Semua Pembimbing") },
                            )
                            workspaceState.advisors.forEach { adv ->
                                FilterChip(
                                    selected = exportState.selectedAdvisorId == adv.id,
                                    onClick = { onSelectAdvisor(adv.id) },
                                    label = { Text("${adv.role}: ${adv.name}") },
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedTextField(
                                value = exportState.fromDate,
                                onValueChange = onFromDateChange,
                                label = { Text("Dari Tanggal") },
                                placeholder = { Text("YYYY-MM-DD") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = exportState.toDate,
                                onValueChange = onToDateChange,
                                label = { Text("Sampai Tanggal") },
                                placeholder = { Text("YYYY-MM-DD") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = {
                                    onExportPdf { result ->
                                        val file = PdfFileExporter.savePdfToCache(
                                            context,
                                            result.fileName,
                                            result.bytes,
                                        )
                                        PdfFileExporter.sharePdf(context, file)
                                        onShowSnackbar(
                                            if (result.usedLocalFallback) {
                                                "PDF dibuat lokal & siap dibagikan (${result.fileName})."
                                            } else {
                                                "PDF berhasil diunduh & siap dibagikan (${result.fileName})."
                                            },
                                        )
                                    }
                                },
                                enabled = !exportState.isExporting && workspaceState.project != null,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                if (exportState.isExporting) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                    )
                                } else {
                                    Icon(
                                        Icons.Outlined.Share,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text("Ekspor & Bagikan")
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    onExportPdf { result ->
                                        val file = PdfFileExporter.savePdfToCache(
                                            context,
                                            result.fileName,
                                            result.bytes,
                                        )
                                        PdfFileExporter.openPdf(context, file)
                                        onShowSnackbar("Membuka pratinjau ${result.fileName}...")
                                    }
                                },
                                enabled = !exportState.isExporting && workspaceState.project != null,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Outlined.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("Buka PDF")
                            }
                        }
                    }
                }
            }

            // Ringkasan Kop Dokumen
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "PRATINJAU KOP KARTU KENDALI",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${student.fullName} (NIM: ${student.nim})",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = "${student.studyProgram} • TA ${workspaceState.project?.academicYear ?: "-"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "Judul: ${workspaceState.project?.title ?: "-"}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text(
                            text = if (selectedAdvisor != null) {
                                "Pembimbing: ${selectedAdvisor.name} (${selectedAdvisor.role})${selectedAdvisor.nidnNip?.let {
                                    " • NIP/NIDN: $it"
                                } ?: ""}"
                            } else {
                                "Pembimbing: Semua Dosen Pembimbing"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            // Pratinjau Baris Sesi yang Akan Dicetak
            item {
                SectionHeader(
                    title = "Pratinjau Sesi yang Dicetak (${previewSessions.size})",
                    subtitle = "Setiap baris pada PDF dilengkapi kolom Paraf / TTD Fisik (Basah).",
                )
            }

            if (previewSessions.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.PictureAsPdf,
                        title = "Tidak Ada Sesi pada Filter Ini",
                        description = "Belum ada sesi bimbingan yang cocok dengan pembimbing dan rentang tanggal " +
                            "yang dipilih. Anda tetap dapat mencetak formulir kosong atau ubah filter.",
                        actionLabel = if (hasFilter) "Reset Filter" else null,
                        onActionClick = if (hasFilter) onResetFilters else null,
                    )
                }
            } else {
                itemsIndexed(previewSessions, key = { _, s -> s.id }) { index, session ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "#${index + 1} • ${FormatUtils.formatDateId(
                                        session.sessionDate,
                                        shortMonth = true,
                                    )}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                ApprovalStatusBadge(session.approvalStatus)
                            }
                            Text(
                                text = "${session.chapterFocus} (${session.method.label})",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = session.advisorName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = session.summaryNotes,
                                style = MaterialTheme.typography.bodySmall,
                            )
                            if (session.revisions.isNotEmpty()) {
                                Text(
                                    text = "${session.revisions.size} item revisi termasuk dalam ringkasan baris ini.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
