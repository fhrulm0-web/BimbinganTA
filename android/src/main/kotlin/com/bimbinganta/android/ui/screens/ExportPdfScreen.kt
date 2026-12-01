package com.bimbinganta.android.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.FilterAltOff
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bimbinganta.android.data.PdfFileExporter
import com.bimbinganta.android.ui.components.BimbinganTopBar
import com.bimbinganta.android.ui.components.CompactDropdownFilter
import com.bimbinganta.android.ui.components.DisclaimerBanner
import com.bimbinganta.android.ui.components.EmptyStateCard
import com.bimbinganta.android.ui.components.ErrorBanner
import com.bimbinganta.android.ui.components.ScholarCard
import com.bimbinganta.android.ui.components.StatusDotLabel
import com.bimbinganta.android.ui.components.TonalSectionCard
import com.bimbinganta.android.ui.components.approvalDotColor
import com.bimbinganta.android.ui.components.compactLabel
import com.bimbinganta.android.ui.theme.BimbinganThemeTokens
import com.bimbinganta.android.ui.theme.tabularNumbers
import com.bimbinganta.android.util.FormatUtils
import com.bimbinganta.android.viewmodel.ExportPdfResult
import com.bimbinganta.android.viewmodel.ExportPdfUiState
import com.bimbinganta.android.viewmodel.WorkspaceUiState
import com.bimbinganta.shared.model.StudentDto
import com.bimbinganta.shared.model.SupervisionSessionDto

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

    var advisorMenuExpanded by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            BimbinganTopBar(
                title = "Kartu PDF",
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
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (!exportState.errorMessage.isNullOrBlank()) {
                item { ErrorBanner(message = exportState.errorMessage, onDismiss = onDismissError) }
            }

            // Compact Filter Controls + Primary Actions
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            CompactDropdownFilter(
                                selectedLabel = selectedAdvisor?.name ?: "Semua Pembimbing",
                                isActive = exportState.selectedAdvisorId != null,
                                onClick = { advisorMenuExpanded = true },
                            )
                            DropdownMenu(
                                expanded = advisorMenuExpanded,
                                onDismissRequest = { advisorMenuExpanded = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Semua Pembimbing") },
                                    onClick = {
                                        onSelectAdvisor(null)
                                        advisorMenuExpanded = false
                                    },
                                )
                                workspaceState.advisors.forEach { adv ->
                                    DropdownMenuItem(
                                        text = { Text("${adv.role} · ${adv.name}") },
                                        onClick = {
                                            onSelectAdvisor(adv.id)
                                            advisorMenuExpanded = false
                                        },
                                    )
                                }
                            }
                        }
                        Text(
                            text = "${previewSessions.size} sesi",
                            style = MaterialTheme.typography.labelMedium.tabularNumbers(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = exportState.fromDate,
                            onValueChange = onFromDateChange,
                            label = { Text("Dari") },
                            placeholder = { Text("YYYY-MM-DD") },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall.tabularNumbers(),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = exportState.toDate,
                            onValueChange = onToDateChange,
                            label = { Text("Sampai") },
                            placeholder = { Text("YYYY-MM-DD") },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall.tabularNumbers(),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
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
                                    onShowSnackbar("PDF siap dibagikan (${result.fileName}).")
                                }
                            },
                            enabled = !exportState.isExporting && workspaceState.project != null,
                            shape = MaterialTheme.shapes.small,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                        ) {
                            if (exportState.isExporting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                            } else {
                                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("Bagikan PDF", maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                                    onShowSnackbar("Membuka ${result.fileName}...")
                                }
                            },
                            enabled = !exportState.isExporting && workspaceState.project != null,
                            shape = MaterialTheme.shapes.small,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Buka PDF", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            // A4 Paper Preview Moment
            item {
                ScholarCard(contentPadding = PaddingValues(18.dp)) {
                    Text(
                        text = "PRATINJAU KARTU KENDALI",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Kartu Kendali Bimbingan Tugas Akhir",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = student.studyProgram.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    TonalSectionCard(contentPadding = PaddingValues(12.dp)) {
                        Text(
                            text = "${student.fullName} · ${student.nim} · TA ${workspaceState.project?.academicYear ?: "-"}",
                            style = MaterialTheme.typography.labelMedium.tabularNumbers(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = workspaceState.project?.title ?: "-",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "SESI / TANGGAL / FOKUS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "STATUS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (previewSessions.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Outlined.PictureAsPdf,
                            title = "Tidak ada sesi pada filter ini",
                            description = "",
                            actionLabel = if (hasFilter) "Reset Filter" else null,
                            onActionClick = if (hasFilter) onResetFilters else null,
                        )
                    } else {
                        previewSessions.forEachIndexed { index, session ->
                            val dotColor = approvalDotColor(session.approvalStatus)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = "#${(index + 1).toString().padStart(2, '0')} · ${
                                            FormatUtils.formatDateId(session.sessionDate, shortMonth = true)
                                        } · ${session.chapterFocus}",
                                        style = MaterialTheme.typography.labelLarge.tabularNumbers(),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "${session.advisorName} · ${session.summaryNotes}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Spacer(modifier = Modifier.size(8.dp))
                                Surface(
                                    shape = MaterialTheme.shapes.extraLarge,
                                    color = BimbinganThemeTokens.colors.tonalSurface,
                                ) {
                                    StatusDotLabel(
                                        label = session.approvalStatus.compactLabel(),
                                        dotColor = dotColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            if (index < previewSessions.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }

                    if (workspaceState.advisors.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            workspaceState.advisors.take(2).forEach { advisor ->
                                TonalSectionCard(
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(10.dp),
                                ) {
                                    Text(
                                        text = advisor.role.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = advisor.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (!advisor.nidnNip.isNullOrBlank()) {
                                        Text(
                                            text = "NIP ${advisor.nidnNip}",
                                            style = MaterialTheme.typography.labelSmall.tabularNumbers(),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                DisclaimerBanner(
                    text = "PDF Kartu Kendali mencakup kolom tanda tangan fisik di setiap baris sesi untuk pengesahan dosen.",
                )
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
