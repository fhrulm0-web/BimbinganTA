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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.bimbinganta.android.ui.components.DisclaimerBanner
import com.bimbinganta.android.ui.components.ErrorBanner
import com.bimbinganta.android.ui.components.StatusPill
import com.bimbinganta.android.ui.theme.AcademicEmerald
import com.bimbinganta.android.ui.theme.AcademicEmeraldContainer
import com.bimbinganta.android.ui.theme.AcademicOnEmeraldContainer
import com.bimbinganta.android.ui.theme.AcademicOnRoseContainer
import com.bimbinganta.android.ui.theme.AcademicOnSlateContainer
import com.bimbinganta.android.ui.theme.AcademicRose
import com.bimbinganta.android.ui.theme.AcademicRoseContainer
import com.bimbinganta.android.ui.theme.AcademicSlateContainer
import com.bimbinganta.android.util.FormatUtils
import com.bimbinganta.android.viewmodel.MagicLinkUiState
import com.bimbinganta.shared.model.StudentDto
import com.bimbinganta.shared.model.SupervisionSessionDto

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MagicLinkSheet(
    student: StudentDto,
    session: SupervisionSessionDto,
    uiState: MagicLinkUiState,
    onSelectExpiryDays: (Int) -> Unit,
    onUpdatePin: (String) -> Unit,
    onCreateLink: () -> Unit,
    onRevokeLink: (String) -> Unit,
    onDismissMessages: () -> Unit,
    onShowSnackbar: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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
                text = "Magic Link Konfirmasi Dosen",
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = "Buat tautan aman untuk ${session.advisorName} meninjau sesi ${FormatUtils.formatDateId(
                    session.sessionDate,
                )} (${session.chapterFocus}) tanpa perlu login.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            DisclaimerBanner()

            if (!uiState.errorMessage.isNullOrBlank()) {
                ErrorBanner(message = uiState.errorMessage, onDismiss = onDismissMessages)
            }

            // Form Generate Magic Link
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                ),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Masa Berlaku Tautan", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(3, 7, 14).forEach { days ->
                            FilterChip(
                                selected = uiState.selectedExpiryDays == days,
                                onClick = { onSelectExpiryDays(days) },
                                label = { Text("$days Hari${if (days == 7) " (Default)" else ""}") },
                            )
                        }
                    }

                    OutlinedTextField(
                        value = uiState.pinInput,
                        onValueChange = onUpdatePin,
                        label = { Text("PIN Keamanan Opsional (4–6 angka)") },
                        placeholder = { Text("Kosongkan jika tanpa PIN") },
                        leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                        isError = uiState.pinError != null,
                        supportingText = uiState.pinError?.let { err -> { Text(err) } },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Button(
                        onClick = onCreateLink,
                        enabled = !uiState.isCreating,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        if (uiState.isCreating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        } else {
                            Icon(Icons.Outlined.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(8.dp))
                            Text("Buat Magic Link Review")
                        }
                    }
                }
            }

            // Hasil Tautan & Template Pesan WhatsApp Sopan
            uiState.generatedLink?.let { gen ->
                val templateText = gen.whatsappTemplate.ifBlank {
                    FormatUtils.buildFallbackWhatsappTemplate(
                        advisorName = session.advisorName,
                        studentName = student.fullName,
                        studentNim = student.nim,
                        chapterFocus = session.chapterFocus,
                        sessionDate = session.sessionDate,
                        reviewUrl = gen.reviewUrl,
                    )
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = AcademicEmeraldContainer.copy(alpha = 0.45f)),
                    border = BorderStroke(1.dp, AcademicEmerald.copy(alpha = 0.4f)),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Magic Link Siap Dikirim",
                            style = MaterialTheme.typography.titleSmall,
                            color = AcademicOnEmeraldContainer,
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = gen.reviewUrl,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                FormatUtils.copyToClipboard(context, "Magic Link BimbinganTA", gen.reviewUrl)
                                onShowSnackbar("Tautan Magic Link disalin ke papan klip.")
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Salin Tautan Saja")
                        }

                        HorizontalDivider()

                        Text(
                            text = "Template Pesan WhatsApp Sopan",
                            style = MaterialTheme.typography.labelLarge,
                            color = AcademicOnEmeraldContainer,
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = templateText,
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
                                    FormatUtils.copyToClipboard(context, "Pesan WhatsApp BimbinganTA", templateText)
                                    onShowSnackbar("Template pesan WhatsApp disalin.")
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    Icons.Outlined.ContentCopy,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.size(4.dp))
                                Text("Salin Pesan")
                            }
                            Button(
                                onClick = {
                                    FormatUtils.shareToWhatsAppOrChooser(context, templateText)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = AcademicEmerald),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(4.dp))
                                Text("Kirim WA / Share")
                            }
                        }
                    }
                }
            }

            // Riwayat Tautan Aktif / Digunakan / Dicabut
            Text(
                text = "Riwayat Tautan Sesi Ini (${uiState.links.size})",
                style = MaterialTheme.typography.titleSmall,
            )

            if (uiState.isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
            } else if (uiState.links.isEmpty()) {
                Text(
                    text = "Belum ada Magic Link yang dibuat untuk sesi ini.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                uiState.links.forEach { link ->
                    val isActive = !link.isRevoked && link.usedAt.isNullOrBlank()
                    val (statusLabel, bg, fg) = when {
                        link.isRevoked -> Triple("Dicabut", AcademicRoseContainer, AcademicOnRoseContainer)
                        !link.usedAt.isNullOrBlank() -> Triple(
                            "Sudah Digunakan",
                            AcademicSlateContainer,
                            AcademicOnSlateContainer,
                        )
                        else -> Triple("Aktif", AcademicEmeraldContainer, AcademicOnEmeraldContainer)
                    }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    StatusPill(text = statusLabel, containerColor = bg, contentColor = fg)
                                    if (link.hasPin) {
                                        StatusPill(
                                            text = "Ber-PIN",
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        )
                                    }
                                }
                                Text(
                                    text = "Berlaku s.d. ${FormatUtils.formatDateTimeId(link.expiresAt)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                )
                                if (!link.usedAt.isNullOrBlank()) {
                                    Text(
                                        text = "Direspon pada ${FormatUtils.formatDateTimeId(link.usedAt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            if (isActive) {
                                OutlinedButton(
                                    onClick = { onRevokeLink(link.id) },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AcademicRose),
                                    border = BorderStroke(1.dp, AcademicRose.copy(alpha = 0.5f)),
                                ) {
                                    Icon(
                                        Icons.Outlined.Block,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.size(4.dp))
                                    Text("Cabut")
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
