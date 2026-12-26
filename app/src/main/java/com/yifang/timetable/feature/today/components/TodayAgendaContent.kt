package com.yifang.timetable.feature.today.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.yifang.timetable.feature.today.model.TodayCourseItem
import com.yifang.timetable.feature.today.model.TodayCourseStatus
import com.yifang.timetable.feature.today.model.TodayUiState
import com.yifang.timetable.ui.theme.EventNeutralBorder
import com.yifang.timetable.ui.theme.EventNeutralContainer
import com.yifang.timetable.ui.theme.EventNeutralContent
import com.yifang.timetable.ui.components.PillTonalButton

@Composable
fun TodayEmptyCard(state: TodayUiState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "今天没有安排",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = state.todayCoursesSummary.ifBlank { "今天没有课程或日程安排" },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun TodayCourseCard(
    item: TodayCourseItem,
    onClick: () -> Unit,
    noteClick: (() -> Unit)? = null,
) {
    val detail = item.detail
    val isCustom = detail.isCustom
    val isFinished = item.status == TodayCourseStatus.FINISHED

    val containerColor = when {
        isCustom -> EventNeutralContainer
        item.status == TodayCourseStatus.ONGOING -> MaterialTheme.colorScheme.primaryContainer
        item.status == TodayCourseStatus.NEXT -> MaterialTheme.colorScheme.secondaryContainer
        item.status == TodayCourseStatus.UPCOMING -> MaterialTheme.colorScheme.surface
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    }
    val border = when {
        isCustom -> BorderStroke(1.dp, EventNeutralBorder)
        item.status == TodayCourseStatus.ONGOING -> BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        item.status == TodayCourseStatus.NEXT -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary)
        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    }
    val barColor = if (isCustom) EventNeutralBorder else parseCourseColor(detail.colorHex)
    val contentColor = if (isFinished) {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f)
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val secondaryColor = if (isFinished) {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        border = border,
        colors = CardDefaults.cardColors(containerColor = containerColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(72.dp)
                    .background(
                        color = barColor,
                        shape = RoundedCornerShape(999.dp),
                    ),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .alpha(if (isFinished) 0.8f else 1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "${detail.periodText} · ${detail.timeRangeText}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = secondaryColor,
                    )
                    if (isCustom) {
                        EventTag()
                    } else if (noteClick != null) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusTag(item.status)
                            NoteEntryTag(onClick = noteClick)
                        }
                    } else {
                        StatusTag(item.status)
                    }
                }
                Text(
                    text = detail.courseName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                )
                if (!isCustom) {
                    Text(
                        text = "教室：${detail.locationText}",
                        style = MaterialTheme.typography.bodySmall,
                        color = secondaryColor,
                    )
                    Text(
                        text = "教师：${detail.teacherText}",
                        style = MaterialTheme.typography.bodySmall,
                        color = secondaryColor,
                    )
                } else if (!detail.location.isNullOrBlank()) {
                    Text(
                        text = "地点：${detail.location!!.trim()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = secondaryColor,
                    )
                }
            }
        }
    }
}

@Composable
private fun NoteEntryTag(onClick: () -> Unit) {
    PillTonalButton(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 3.dp),
    ) {
        Text(
            text = "记一笔",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun EventTag() {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = EventNeutralBorder.copy(alpha = 0.25f),
        contentColor = EventNeutralContent,
    ) {
        Text(
            text = "日程",
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun StatusTag(status: TodayCourseStatus) {
    val tagContainer = when (status) {
        TodayCourseStatus.ONGOING -> MaterialTheme.colorScheme.primary
        TodayCourseStatus.NEXT -> MaterialTheme.colorScheme.secondary
        TodayCourseStatus.UPCOMING -> MaterialTheme.colorScheme.surfaceVariant
        TodayCourseStatus.FINISHED -> MaterialTheme.colorScheme.surfaceVariant
    }
    val tagContent = when (status) {
        TodayCourseStatus.ONGOING -> MaterialTheme.colorScheme.onPrimary
        TodayCourseStatus.NEXT -> MaterialTheme.colorScheme.onSecondary
        TodayCourseStatus.UPCOMING -> MaterialTheme.colorScheme.onSurfaceVariant
        TodayCourseStatus.FINISHED -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = tagContainer,
        contentColor = tagContent,
    ) {
        Text(
            text = status.label,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
