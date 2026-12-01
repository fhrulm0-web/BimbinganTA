package com.bimbinganta.android.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.EditCalendar
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bimbinganta.android.ui.components.BimbinganTopBar
import com.bimbinganta.android.ui.components.ChapterProgressRow
import com.bimbinganta.android.ui.components.EmptyStateCard
import com.bimbinganta.android.ui.components.ErrorBanner
import com.bimbinganta.android.ui.components.ScholarCard
import com.bimbinganta.android.ui.components.SectionHeader
import com.bimbinganta.android.ui.components.StatusDotLabel
import com.bimbinganta.android.ui.components.TonalSectionCard
import com.bimbinganta.android.ui.components.approvalDotColor
import com.bimbinganta.android.ui.components.compactLabel
import com.bimbinganta.android.ui.theme.BimbinganThemeTokens
import com.bimbinganta.android.ui.theme.tabularNumbers
import com.bimbinganta.android.util.FormatUtils
import com.bimbinganta.android.viewmodel.WorkspaceUiState
import com.bimbinganta.shared.model.ChapterProgressDto
import com.bimbinganta.shared.model.StudentDto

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
    val recentSessions = uiState.sessions.sortedByDescending { it.sessionDate }.take(3)
    val highPriority = uiState.highPriorityPendingRevisions.take(3)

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

    val animatedProgress by animateFloatAsState(
        targetValue = (overallPercent / 100f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 250),
        label = "overallProgress",
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            BimbinganTopBar(
                title = "Beranda",
                subtitle = "${student.fullName} · ${student.nim}",
                actions = {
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
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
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

            // Hero Tugas Akhir (Tonal Warm Paper Card)
            item {
                TonalSectionCard(contentPadding = PaddingValues(18.dp)) {
                    val advisorsSummary = if (uiState.advisors.isEmpty()) {
                        "Belum ada pembimbing"
                    } else {
                        uiState.advisors.joinToString(" · ") { adv ->
                            val shortRole = if (adv.role.contains("1")) {
                                "P1"
                            } else if (adv.role.contains("2")) {
                                "P2"
                            } else {
                                adv.role
                            }
                            "$shortRole ${adv.name}"
                        }
                    }
                    Text(
                        text = "${project?.academicYear ?: "-"} · $advisorsSummary",
                        style = MaterialTheme.typography.bodySmall.tabularNumbers(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = project?.title ?: "Belum ada judul proyek TA",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = onQuickAddSession,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            shape = MaterialTheme.shapes.small,
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Catat Sesi", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = onOpenExportPdf,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            shape = MaterialTheme.shapes.small,
                        ) {
                            Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Kartu PDF", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            // Ringkasan Progres + 3 Metrik + Progres per Bab (Unified Card)
            item {
                ScholarCard(contentPadding = PaddingValues(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Progres Revisi",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "${stats.completedRevisions}/${stats.totalRevisions} selesai",
                                style = MaterialTheme.typography.bodySmall.tabularNumbers(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = "$overallPercent%",
                            style = MaterialTheme.typography.displaySmall.tabularNumbers(),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(MaterialTheme.shapes.extraSmall),
                        color = if (overallPercent == 100 && stats.totalRevisions > 0) {
                            BimbinganThemeTokens.colors.success
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        trackColor = BimbinganThemeTokens.colors.tonalSurfaceHigh,
                        strokeCap = StrokeCap.Round,
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        DashboardMetricColumn(
                            value = "${stats.totalSessions} Sesi",
                            label = "(${stats.accSessions} ACC)",
                            modifier = Modifier.weight(1f),
                        )
                        DashboardMetricColumn(
                            value = "${uiState.highPriorityPendingRevisions.size}",
                            label = "Prioritas Tinggi",
                            valueColor = if (uiState.highPriorityPendingRevisions.isNotEmpty()) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.weight(1f),
                        )
                        DashboardMetricColumn(
                            value = "${uiState.references.size}",
                            label = "Pustaka",
                            modifier = Modifier.weight(1f),
                        )
                    }

                    if (chapterProgressList.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(14.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            chapterProgressList.forEach { chapterProg ->
                                ChapterProgressRow(chapterProgress = chapterProg)
                            }
                        }
                    }
                }
            }

            // Revisi Mendesak
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(
                        title = "Revisi Mendesak",
                        actionLabel = "Semua",
                        onActionClick = onOpenRevisions,
                    )
                    if (highPriority.isEmpty()) {
                        ScholarCard(contentPadding = PaddingValues(16.dp)) {
                            Text(
                                text = "Tidak ada revisi prioritas tinggi tertunda.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        ScholarCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                            highPriority.forEachIndexed { index, item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSessionClick(item.session.id) }
                                        .padding(vertical = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 6.dp)
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.error),
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Text(
                                            text = item.revision.description,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${item.revision.chapter} · ${item.session.advisorName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                if (index < highPriority.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                            }
                        }
                    }
                }
            }

            // Sesi Terbaru
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(
                        title = "Sesi Terbaru",
                        actionLabel = "Semua",
                        onActionClick = onOpenSessions,
                    )
                    if (recentSessions.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Outlined.EditCalendar,
                            title = "Belum Ada Sesi Bimbingan",
                            description = "",
                            actionLabel = "Catat Sesi",
                            onActionClick = onQuickAddSession,
                        )
                    } else {
                        ScholarCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                            recentSessions.forEachIndexed { index, session ->
                                val statusColor = approvalDotColor(session.approvalStatus)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSessionClick(session.id) }
                                        .padding(vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        StatusDotLabel(
                                            label = "${FormatUtils.formatDateId(
                                                session.sessionDate,
                                                shortMonth = true,
                                            )} · ${session.chapterFocus} · ${session.method.label}",
                                            dotColor = statusColor,
                                            textColor = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Spacer(modifier = Modifier.size(8.dp))
                                        Text(
                                            text = session.approvalStatus.compactLabel(),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = statusColor,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                        )
                                    }
                                    Text(
                                        text = session.summaryNotes,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (index < recentSessions.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun DashboardMetricColumn(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.tabularNumbers(),
            fontWeight = FontWeight.SemiBold,
            color = valueColor,
            maxLines = 1,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.tabularNumbers(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
