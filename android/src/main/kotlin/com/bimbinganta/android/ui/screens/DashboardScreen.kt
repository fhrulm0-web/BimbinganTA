package com.bimbinganta.android.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.EditCalendar
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bimbinganta.android.ui.components.ApprovalStatusBadge
import com.bimbinganta.android.ui.components.ChapterProgressRow
import com.bimbinganta.android.ui.components.ChapterTag
import com.bimbinganta.android.ui.components.EmptyStateCard
import com.bimbinganta.android.ui.components.ErrorBanner
import com.bimbinganta.android.ui.components.MethodBadge
import com.bimbinganta.android.ui.components.PriorityBadge
import com.bimbinganta.android.ui.components.RevisionStatusBadge
import com.bimbinganta.android.ui.components.SectionHeader
import com.bimbinganta.android.ui.components.StatMetricCard
import com.bimbinganta.android.ui.theme.AcademicEmerald
import com.bimbinganta.android.ui.theme.AcademicIndigo
import com.bimbinganta.android.ui.theme.AcademicRose
import com.bimbinganta.android.util.FormatUtils
import com.bimbinganta.android.viewmodel.WorkspaceUiState
import com.bimbinganta.shared.model.ChapterProgressDto
import com.bimbinganta.shared.model.StudentDto

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    student: StudentDto,
    uiState: WorkspaceUiState,
    onRefresh: () -> Unit,
    onOpenProjectSettings: () -> Unit,
    onQuickAddSession: () -> Unit,
    onOpenExportPdf: () -> Unit,
    onOpenSessions: () -> Unit,
    onOpenRevisions: () -> Unit,
    onSessionClick: (String) -> Unit,
    onDismissError: () -> Unit,
) {
    val project = uiState.project
    val stats = uiState.stats
    val overallPercent = FormatUtils.formatPercent(stats.completedRevisions, stats.totalRevisions)
    val recentSessions = uiState.sessions.sortedByDescending { it.sessionDate }.take(4)
    val highPriority = uiState.highPriorityPendingRevisions.take(5)

    val chapterProgressList: List<ChapterProgressDto> = if (stats.byChapter.isNotEmpty()) {
        stats.byChapter
    } else {
        uiState.chapters.map { chapter ->
            val itemsInChapter = uiState.allRevisions.filter { it.revision.chapter == chapter }
            val completed = itemsInChapter.count { it.revision.status.isDone }
            ChapterProgressDto(
                chapter = chapter,
                total = itemsInChapter.size,
                completed = completed,
                percentage = FormatUtils.formatPercent(completed, itemsInChapter.size),
            )
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Beranda BimbinganTA", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "${student.fullName} • ${student.nim}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Muat ulang")
                    }
                    IconButton(onClick = onOpenProjectSettings) {
                        Icon(Icons.Outlined.Tune, contentDescription = "Pengaturan Proyek TA")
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
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (!uiState.errorMessage.isNullOrBlank()) {
                item {
                    ErrorBanner(
                        message = uiState.errorMessage,
                        onRetry = onRefresh,
                        onDismiss = onDismissError,
                    )
                }
            }

            // Header Proyek TA
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "PROYEK TUGAS AKHIR • ${project?.academicYear ?: "-"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
                        )
                        Text(
                            text = project?.title ?: "Belum ada judul proyek TA",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        if (uiState.advisors.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                uiState.advisors.forEach { adv ->
                                    AssistChip(
                                        onClick = onOpenProjectSettings,
                                        label = {
                                            Text(
                                                text = "${adv.role}: ${adv.name}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.35f),
                                        ),
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "Belum ada Pembimbing 1/2. Ketuk ikon pengaturan di kanan atas untuk menambahkan.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                            )
                        }
                    }
                }
            }

            // CTA Cepat
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = onQuickAddSession,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(
                            Icons.Outlined.AddCircleOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Catat Sesi")
                    }
                    OutlinedButton(
                        onClick = onOpenExportPdf,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Kartu PDF")
                    }
                }
            }

            // Kartu Ringkasan Progres Keseluruhan
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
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
                                    text = "Progres Penyelesaian Revisi",
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text(
                                    text = "$overallPercent%",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = AcademicEmerald,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            LinearProgressIndicator(
                                progress = { overallPercent / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                                color = AcademicEmerald,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                strokeCap = StrokeCap.Round,
                            )
                            Text(
                                text = "${stats.completedRevisions} dari ${stats.totalRevisions} item revisi selesai atau diterima dosen.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StatMetricCard(
                            label = "Sesi Bimbingan",
                            value = "${stats.totalSessions}",
                            sublabel = "${stats.accSessions} sesi ACC",
                            accentColor = AcademicIndigo,
                            modifier = Modifier.weight(1f),
                        )
                        StatMetricCard(
                            label = "Prioritas Tinggi",
                            value = "${uiState.highPriorityPendingRevisions.size}",
                            sublabel = "Belum selesai",
                            accentColor = if (uiState.highPriorityPendingRevisions.isEmpty()) AcademicEmerald else AcademicRose,
                            modifier = Modifier.weight(1f),
                        )
                        StatMetricCard(
                            label = "Pustaka Jurnal",
                            value = "${uiState.references.size}",
                            sublabel = "Tersimpan",
                            accentColor = AcademicEmerald,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Progress Bar per Bab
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
                            title = "Progres per Bab",
                            subtitle = "Persentase penyelesaian revisi di setiap bab skripsi.",
                        )
                        chapterProgressList.forEach { chapterProg ->
                            ChapterProgressRow(chapterProgress = chapterProg)
                        }
                    }
                }
            }

            // Item Revisi Prioritas Tinggi
            item {
                SectionHeader(
                    title = "Revisi Prioritas Tinggi",
                    subtitle = "Butir revisi mendesak yang perlu segera ditindaklanjuti.",
                    actionLabel = "Lihat Semua",
                    onActionClick = onOpenRevisions,
                )
            }

            if (highPriority.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Text(
                            text = "Tidak ada item revisi prioritas tinggi yang tertunda. Pertahankan ritme pengerjaan Anda!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            } else {
                items(highPriority, key = { it.revision.id }) { item ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSessionClick(item.session.id) },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                PriorityBadge(item.revision.priority)
                                RevisionStatusBadge(item.revision.status)
                                ChapterTag(item.revision.chapter)
                            }
                            Text(
                                text = item.revision.description,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = "${item.session.advisorName} • ${FormatUtils.formatDateId(
                                    item.session.sessionDate,
                                    shortMonth = true,
                                )}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Daftar Sesi Terbaru
            item {
                SectionHeader(
                    title = "Sesi Bimbingan Terbaru",
                    subtitle = "Pantau status konfirmasi ACC dari dosen pembimbing.",
                    actionLabel = "Semua Sesi",
                    onActionClick = onOpenSessions,
                )
            }

            if (recentSessions.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.EditCalendar,
                        title = "Belum Ada Sesi Bimbingan",
                        description = "Catat pertemuan bimbingan pertama Anda untuk memecah arahan dosen menjadi item revisi.",
                        actionLabel = "Catat Sesi Pertama",
                        onActionClick = onQuickAddSession,
                    )
                }
            } else {
                items(recentSessions, key = { it.id }) { session ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSessionClick(session.id) },
                        shape = RoundedCornerShape(14.dp),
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
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = FormatUtils.formatDateId(session.sessionDate, shortMonth = true),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                ApprovalStatusBadge(session.approvalStatus)
                            }
                            Text(
                                text = session.chapterFocus,
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = session.summaryNotes,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${session.advisorRole.ifBlank { "Pembimbing" }}: ${session.advisorName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f),
                                )
                                MethodBadge(session.method)
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}
