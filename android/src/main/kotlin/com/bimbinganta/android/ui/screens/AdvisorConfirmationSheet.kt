package com.bimbinganta.android.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.bimbinganta.android.ui.components.ApprovalStatusBadge
import com.bimbinganta.android.ui.components.DisclaimerBanner
import com.bimbinganta.android.ui.theme.AcademicAmber
import com.bimbinganta.android.ui.theme.AcademicEmerald
import com.bimbinganta.android.ui.theme.AcademicEmeraldContainer
import com.bimbinganta.android.ui.theme.AcademicOnEmeraldContainer
import com.bimbinganta.android.ui.theme.AcademicRose
import com.bimbinganta.android.util.FormatUtils
import com.bimbinganta.shared.model.ApprovalStatus
import com.bimbinganta.shared.model.StudentDto
import com.bimbinganta.shared.model.SupervisionSessionDto
import com.bimbinganta.shared.model.ThesisProjectDto

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdvisorConfirmationSheet(
    student: StudentDto,
    project: ThesisProjectDto?,
    session: SupervisionSessionDto,
    isMutating: Boolean,
    onRecordDecision: (status: ApprovalStatus, advisorNote: String?) -> Unit,
    onShowSnackbar: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val whatsappSummary = remember(student, project, session) {
        FormatUtils.buildSessionSummaryWhatsappMessage(student, project, session)
    }

    var advisorNote by remember(session.id, session.latestApproval?.advisorNote) {
        mutableStateOf(session.latestApproval?.advisorNote ?: "")
    }
    var noteError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "Bagikan & Konfirmasi Dosen",
                style = MaterialTheme.typography.titleLarge,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Status saat ini:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ApprovalStatusBadge(session.approvalStatus)
            }

            DisclaimerBanner()

            // Bagian 1: Bagikan Ringkasan via WhatsApp / Share
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = AcademicEmeraldContainer.copy(alpha = 0.4f)),
                border = BorderStroke(1.dp, AcademicEmerald.copy(alpha = 0.35f)),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "1. Kirim Ringkasan Progres ke ${session.advisorName}",
                        style = MaterialTheme.typography.titleSmall,
                        color = AcademicOnEmeraldContainer,
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = whatsappSummary,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                FormatUtils.copyToClipboard(context, "Ringkasan BimbinganTA", whatsappSummary)
                                onShowSnackbar("Ringkasan progres disalin ke papan klip.")
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(4.dp))
                            Text("Salin Pesan")
                        }
                        Button(
                            onClick = {
                                if (session.approvalStatus == ApprovalStatus.DRAFT) {
                                    onRecordDecision(ApprovalStatus.WAITING, null)
                                }
                                FormatUtils.shareToWhatsAppOrChooser(context, whatsappSummary)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AcademicEmerald),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(4.dp))
                            Text("Kirim WhatsApp")
                        }
                    }
                }
            }

            HorizontalDivider()

            // Bagian 2: Catat Keputusan Dosen Langsung
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "2. Catat Keputusan Dosen Pembimbing",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = "Setelah dosen memberi balasan melalui WhatsApp atau tatap muka, catat status konfirmasi " +
                            "di sini. Item revisi berstatus 'Selesai' akan otomatis disinkronkan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    OutlinedTextField(
                        value = advisorNote,
                        onValueChange = {
                            advisorNote = it
                            noteError = null
                        },
                        label = { Text("Catatan / Arahan Balasan Dosen") },
                        placeholder = { Text("Wajib diisi jika memilih Perlu Perbaikan; opsional untuk ACC.") },
                        isError = noteError != null,
                        supportingText = noteError?.let { err -> { Text(err) } },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Button(
                        onClick = {
                            onRecordDecision(ApprovalStatus.APPROVED, advisorNote.trim().takeIf { it.isNotEmpty() })
                            onDismiss()
                        },
                        enabled = !isMutating,
                        colors = ButtonDefaults.buttonColors(containerColor = AcademicEmerald),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Tandai Diterima (ACC)")
                    }

                    Button(
                        onClick = {
                            if (advisorNote.trim().isEmpty()) {
                                noteError = "Tuliskan catatan singkat perbaikan yang diminta dosen."
                            } else {
                                onRecordDecision(ApprovalStatus.NEEDS_REVISION, advisorNote.trim())
                                onDismiss()
                            }
                        },
                        enabled = !isMutating,
                        colors = ButtonDefaults.buttonColors(containerColor = AcademicRose),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Outlined.ErrorOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Tandai Perlu Perbaikan")
                    }

                    OutlinedButton(
                        onClick = {
                            onRecordDecision(ApprovalStatus.WAITING, null)
                            onDismiss()
                        },
                        enabled = !isMutating,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AcademicAmber),
                        border = BorderStroke(1.dp, AcademicAmber.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Outlined.HourglassTop, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Tandai Menunggu Konfirmasi Dosen")
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
