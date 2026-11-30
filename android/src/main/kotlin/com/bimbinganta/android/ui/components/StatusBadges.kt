package com.bimbinganta.android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bimbinganta.android.ui.theme.AcademicAmber
import com.bimbinganta.android.ui.theme.AcademicAmberContainer
import com.bimbinganta.android.ui.theme.AcademicEmerald
import com.bimbinganta.android.ui.theme.AcademicEmeraldContainer
import com.bimbinganta.android.ui.theme.AcademicIndigo
import com.bimbinganta.android.ui.theme.AcademicIndigoContainer
import com.bimbinganta.android.ui.theme.AcademicOnAmberContainer
import com.bimbinganta.android.ui.theme.AcademicOnEmeraldContainer
import com.bimbinganta.android.ui.theme.AcademicOnIndigoContainer
import com.bimbinganta.android.ui.theme.AcademicOnRoseContainer
import com.bimbinganta.android.ui.theme.AcademicOnSkyContainer
import com.bimbinganta.android.ui.theme.AcademicOnSlateContainer
import com.bimbinganta.android.ui.theme.AcademicRose
import com.bimbinganta.android.ui.theme.AcademicRoseContainer
import com.bimbinganta.android.ui.theme.AcademicSky
import com.bimbinganta.android.ui.theme.AcademicSkyContainer
import com.bimbinganta.android.ui.theme.AcademicSlate
import com.bimbinganta.android.ui.theme.AcademicSlateContainer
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
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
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
            )
        }
    }
}

@Composable
fun ApprovalStatusBadge(status: ApprovalStatus, modifier: Modifier = Modifier) {
    val (bg, fg, icon) = when (status) {
        ApprovalStatus.DRAFT -> Triple(AcademicSlateContainer, AcademicOnSlateContainer, Icons.Outlined.EditNote)
        ApprovalStatus.WAITING -> Triple(AcademicAmberContainer, AcademicOnAmberContainer, Icons.Outlined.HourglassTop)
        ApprovalStatus.NEEDS_REVISION -> Triple(
            AcademicRoseContainer,
            AcademicOnRoseContainer,
            Icons.Outlined.ErrorOutline,
        )
        ApprovalStatus.APPROVED -> Triple(
            AcademicEmeraldContainer,
            AcademicOnEmeraldContainer,
            Icons.Outlined.CheckCircle,
        )
    }
    StatusPill(text = status.label, containerColor = bg, contentColor = fg, icon = icon, modifier = modifier)
}

@Composable
fun RevisionStatusBadge(status: RevisionStatus, modifier: Modifier = Modifier) {
    val (bg, fg) = when (status) {
        RevisionStatus.NOT_STARTED -> AcademicSlateContainer to AcademicOnSlateContainer
        RevisionStatus.IN_PROGRESS -> AcademicSkyContainer to AcademicOnSkyContainer
        RevisionStatus.COMPLETED -> AcademicIndigoContainer to AcademicOnIndigoContainer
        RevisionStatus.NEEDS_REWORK -> AcademicRoseContainer to AcademicOnRoseContainer
        RevisionStatus.ACCEPTED -> AcademicEmeraldContainer to AcademicOnEmeraldContainer
    }
    StatusPill(text = status.label, containerColor = bg, contentColor = fg, modifier = modifier)
}

@Composable
fun PriorityBadge(priority: RevisionPriority, modifier: Modifier = Modifier) {
    val (bg, fg) = when (priority) {
        RevisionPriority.HIGH -> AcademicRoseContainer to AcademicRose
        RevisionPriority.MEDIUM -> AcademicAmberContainer to AcademicAmber
        RevisionPriority.LOW -> AcademicSlateContainer to AcademicSlate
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
    StatusPill(
        text = method.label,
        containerColor = AcademicSkyContainer,
        contentColor = AcademicSky,
        modifier = modifier,
    )
}

@Composable
fun SourceBadge(source: String, isManual: Boolean = false, modifier: Modifier = Modifier) {
    val normalized = source.lowercase()
    when {
        isManual || normalized == "manual" -> StatusPill(
            text = "Input Manual",
            containerColor = AcademicSlateContainer,
            contentColor = AcademicOnSlateContainer,
            icon = Icons.AutoMirrored.Outlined.MenuBook,
            modifier = modifier,
        )
        normalized == "cache" -> StatusPill(
            text = "Cache Lokal",
            containerColor = AcademicEmeraldContainer,
            contentColor = AcademicEmerald,
            icon = Icons.Outlined.CloudDone,
            modifier = modifier,
        )
        else -> StatusPill(
            text = "Crossref API",
            containerColor = AcademicIndigoContainer,
            contentColor = AcademicIndigo,
            icon = Icons.Outlined.Language,
            modifier = modifier,
        )
    }
}

@Composable
fun ChapterTag(chapter: String, modifier: Modifier = Modifier) {
    StatusPill(
        text = chapter,
        containerColor = AcademicIndigoContainer.copy(alpha = 0.7f),
        contentColor = AcademicOnIndigoContainer,
        icon = Icons.Outlined.Description,
        modifier = modifier,
    )
}
