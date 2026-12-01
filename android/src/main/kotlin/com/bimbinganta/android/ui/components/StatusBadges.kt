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
import com.bimbinganta.android.ui.theme.BimbinganThemeTokens
import com.bimbinganta.shared.model.ApprovalStatus
import com.bimbinganta.shared.model.RevisionPriority
import com.bimbinganta.shared.model.RevisionStatus
import com.bimbinganta.shared.model.SessionMethod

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
fun approvalDotColor(status: ApprovalStatus): Color = when (status) {
    ApprovalStatus.DRAFT -> MaterialTheme.colorScheme.outline
    ApprovalStatus.WAITING -> BimbinganThemeTokens.colors.warning
    ApprovalStatus.NEEDS_REVISION -> MaterialTheme.colorScheme.error
    ApprovalStatus.APPROVED -> BimbinganThemeTokens.colors.success
}

@Composable
fun revisionDotColor(status: RevisionStatus): Color = when (status) {
    RevisionStatus.NOT_STARTED -> MaterialTheme.colorScheme.outline
    RevisionStatus.IN_PROGRESS -> BimbinganThemeTokens.colors.info
    RevisionStatus.COMPLETED -> MaterialTheme.colorScheme.primary
    RevisionStatus.NEEDS_REWORK -> MaterialTheme.colorScheme.error
    RevisionStatus.ACCEPTED -> BimbinganThemeTokens.colors.success
}

@Composable
fun priorityDotColor(priority: RevisionPriority): Color = when (priority) {
    RevisionPriority.HIGH -> MaterialTheme.colorScheme.error
    RevisionPriority.MEDIUM -> BimbinganThemeTokens.colors.warning
    RevisionPriority.LOW -> MaterialTheme.colorScheme.outline
}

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
