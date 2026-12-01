package com.bimbinganta.android.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bimbinganta.android.ui.components.StatusDotLabel
import com.bimbinganta.android.ui.components.approvalDotColor
import com.bimbinganta.android.ui.components.compactLabel
import com.bimbinganta.android.ui.theme.BimbinganThemeTokens
import com.bimbinganta.shared.model.ApprovalStatus
import com.bimbinganta.shared.model.SupervisionSessionDto

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdvisorConfirmationSheet(
    session: SupervisionSessionDto,
    isMutating: Boolean,
    onRecordDecision: (status: ApprovalStatus, advisorNote: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val initialDecision = when (session.approvalStatus) {
        ApprovalStatus.APPROVED -> ApprovalStatus.APPROVED
        ApprovalStatus.NEEDS_REVISION -> ApprovalStatus.NEEDS_REVISION
        ApprovalStatus.WAITING, ApprovalStatus.DRAFT -> ApprovalStatus.WAITING
    }
    var selectedDecision by remember(session.id, session.approvalStatus) {
        mutableStateOf(initialDecision)
    }
    var advisorNote by remember(session.id, session.latestApproval?.advisorNote) {
        mutableStateOf(session.latestApproval?.advisorNote ?: "")
    }
    var noteError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "Catat Hasil Dosen",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${session.advisorName} · ${session.chapterFocus}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = BimbinganThemeTokens.colors.tonalSurface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    StatusDotLabel(
                        label = session.approvalStatus.compactLabel(),
                        dotColor = approvalDotColor(session.approvalStatus),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Keputusan Dosen",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = BimbinganThemeTokens.colors.tonalSurface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        listOf(
                            ApprovalStatus.APPROVED to "Diterima",
                            ApprovalStatus.NEEDS_REVISION to "Perbaikan",
                            ApprovalStatus.WAITING to "Menunggu",
                        ).forEach { (status, shortLabel) ->
                            val isSelected = selectedDecision == status
                            Surface(
                                onClick = {
                                    selectedDecision = status
                                    if (status != ApprovalStatus.NEEDS_REVISION) {
                                        noteError = null
                                    }
                                },
                                shape = MaterialTheme.shapes.extraSmall,
                                color = if (isSelected) MaterialTheme.colorScheme.surface else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(approvalDotColor(status)),
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text(
                                        text = shortLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val noteLabel = if (selectedDecision == ApprovalStatus.NEEDS_REVISION) {
                    "Catatan dosen"
                } else {
                    "Catatan dosen (opsional)"
                }
                Text(
                    text = noteLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                OutlinedTextField(
                    value = advisorNote,
                    onValueChange = {
                        advisorNote = it
                        noteError = null
                    },
                    placeholder = { Text("Tulis ringkasan arahan pembimbing jika ada...") },
                    isError = noteError != null,
                    supportingText = noteError?.let { err -> { Text(err) } },
                    minLines = 2,
                    maxLines = 4,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Button(
                onClick = {
                    val trimmed = advisorNote.trim()
                    if (selectedDecision == ApprovalStatus.NEEDS_REVISION && trimmed.isEmpty()) {
                        noteError = "Tuliskan catatan singkat perbaikan yang diminta dosen."
                    } else {
                        onRecordDecision(
                            selectedDecision,
                            trimmed.takeIf { it.isNotEmpty() },
                        )
                        onDismiss()
                    }
                },
                enabled = !isMutating,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp),
            ) {
                Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(6.dp))
                Text("Simpan Keputusan", fontWeight = FontWeight.SemiBold)
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
