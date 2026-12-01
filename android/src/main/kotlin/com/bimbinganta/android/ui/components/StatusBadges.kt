package com.bimbinganta.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bimbinganta.android.ui.theme.BimbinganSemanticColors
import com.bimbinganta.android.ui.theme.BimbinganThemeTokens
import com.bimbinganta.shared.model.ApprovalStatus
import com.bimbinganta.shared.model.RevisionPriority
import com.bimbinganta.shared.model.RevisionStatus
import com.bimbinganta.shared.model.SessionMethod

fun ApprovalStatus.compactLabel(): String = when (this) {
    ApprovalStatus.DRAFT -> "Draf"
    ApprovalStatus.WAITING -> "Menunggu"
    ApprovalStatus.NEEDS_REVISION -> "Perbaikan"
    ApprovalStatus.APPROVED -> "Diterima"
}

fun statusColorForApproval(status: ApprovalStatus, scheme: ColorScheme, semantic: BimbinganSemanticColors): Color = when (status) {
    ApprovalStatus.DRAFT -> scheme.onSurfaceVariant
    ApprovalStatus.WAITING -> semantic.warning
    ApprovalStatus.NEEDS_REVISION -> scheme.error
    ApprovalStatus.APPROVED -> semantic.success
}

fun statusColorForRevision(status: RevisionStatus, scheme: ColorScheme, semantic: BimbinganSemanticColors): Color = when (status) {
    RevisionStatus.NOT_STARTED -> scheme.onSurfaceVariant
    RevisionStatus.IN_PROGRESS -> semantic.info
    RevisionStatus.COMPLETED -> scheme.primary
    RevisionStatus.NEEDS_REWORK -> scheme.error
    RevisionStatus.ACCEPTED -> semantic.success
}

fun statusColorForPriority(priority: RevisionPriority, scheme: ColorScheme, semantic: BimbinganSemanticColors): Color = when (priority) {
    RevisionPriority.HIGH -> scheme.error
    RevisionPriority.MEDIUM -> semantic.warning
    RevisionPriority.LOW -> scheme.onSurfaceVariant
}

@Composable
fun StatusPill(text: String, containerColor: Color, contentColor: Color, icon: ImageVector? = null, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = containerColor,
        contentColor = contentColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun StatusDotLabel(
    label: String,
    dotColor: Color,
    textColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = textColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun approvalDotColor(status: ApprovalStatus): Color = statusColorForApproval(status, MaterialTheme.colorScheme, BimbinganThemeTokens.colors)

@Composable
fun revisionDotColor(status: RevisionStatus): Color = statusColorForRevision(status, MaterialTheme.colorScheme, BimbinganThemeTokens.colors)

@Composable
fun priorityDotColor(priority: RevisionPriority): Color =
    statusColorForPriority(priority, MaterialTheme.colorScheme, BimbinganThemeTokens.colors)

@Composable
fun ApprovalStatusBadge(status: ApprovalStatus, modifier: Modifier = Modifier) {
    val semantic = BimbinganThemeTokens.colors
    val scheme = MaterialTheme.colorScheme
    val (bg, fg, icon) = when (status) {
        ApprovalStatus.DRAFT -> Triple(
            scheme.secondaryContainer,
            scheme.onSecondaryContainer,
            Icons.Outlined.EditNote,
        )
        ApprovalStatus.WAITING -> Triple(
            semantic.warningContainer,
            semantic.onWarningContainer,
            Icons.Outlined.HourglassTop,
        )
        ApprovalStatus.NEEDS_REVISION -> Triple(
            scheme.errorContainer,
            scheme.onErrorContainer,
            Icons.Outlined.ErrorOutline,
        )
        ApprovalStatus.APPROVED -> Triple(
            semantic.successContainer,
            semantic.onSuccessContainer,
            Icons.Outlined.CheckCircle,
        )
    }
    StatusPill(text = status.label, containerColor = bg, contentColor = fg, icon = icon, modifier = modifier)
}

@Composable
fun RevisionStatusBadge(status: RevisionStatus, modifier: Modifier = Modifier) {
    val semantic = BimbinganThemeTokens.colors
    val scheme = MaterialTheme.colorScheme
    val (bg, fg) = when (status) {
        RevisionStatus.NOT_STARTED -> scheme.secondaryContainer to scheme.onSecondaryContainer
        RevisionStatus.IN_PROGRESS -> semantic.infoContainer to semantic.onInfoContainer
        RevisionStatus.COMPLETED -> scheme.primaryContainer to scheme.onPrimaryContainer
        RevisionStatus.NEEDS_REWORK -> scheme.errorContainer to scheme.onErrorContainer
        RevisionStatus.ACCEPTED -> semantic.successContainer to semantic.onSuccessContainer
    }
    StatusPill(text = status.label, containerColor = bg, contentColor = fg, modifier = modifier)
}

@Composable
fun PriorityBadge(priority: RevisionPriority, modifier: Modifier = Modifier) {
    val semantic = BimbinganThemeTokens.colors
    val scheme = MaterialTheme.colorScheme
    val (bg, fg) = when (priority) {
        RevisionPriority.HIGH -> scheme.errorContainer to scheme.onErrorContainer
        RevisionPriority.MEDIUM -> semantic.warningContainer to semantic.onWarningContainer
        RevisionPriority.LOW -> scheme.secondaryContainer to scheme.onSecondaryContainer
    }
    StatusPill(
        text = "Prioritas ${priority.label}",
        containerColor = bg,
        contentColor = fg,
        icon = Icons.Outlined.Flag,
        modifier = modifier,
    )
}

@Composable
fun MethodBadge(method: SessionMethod, modifier: Modifier = Modifier) {
    val semantic = BimbinganThemeTokens.colors
    StatusPill(
        text = method.label,
        containerColor = semantic.infoContainer,
        contentColor = semantic.onInfoContainer,
        modifier = modifier,
    )
}

@Composable
fun SourceBadge(source: String, isManual: Boolean = false, modifier: Modifier = Modifier) {
    val semantic = BimbinganThemeTokens.colors
    val scheme = MaterialTheme.colorScheme
    val normalized = source.lowercase()
    when {
        isManual || normalized == "manual" -> StatusPill(
            text = "Input Manual",
            containerColor = scheme.secondaryContainer,
            contentColor = scheme.onSecondaryContainer,
            icon = Icons.AutoMirrored.Outlined.MenuBook,
            modifier = modifier,
        )
        normalized == "cache" -> StatusPill(
            text = "Cache Lokal",
            containerColor = semantic.successContainer,
            contentColor = semantic.onSuccessContainer,
            icon = Icons.Outlined.CloudDone,
            modifier = modifier,
        )
        else -> StatusPill(
            text = "Crossref",
            containerColor = scheme.primaryContainer,
            contentColor = scheme.onPrimaryContainer,
            icon = Icons.Outlined.Language,
            modifier = modifier,
        )
    }
}

@Composable
fun ChapterTag(chapter: String, modifier: Modifier = Modifier) {
    StatusPill(
        text = chapter,
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        icon = Icons.Outlined.Description,
        modifier = modifier,
    )
}
