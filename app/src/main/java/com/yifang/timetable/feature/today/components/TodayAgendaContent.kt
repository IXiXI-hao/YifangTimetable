package com.yifang.timetable.feature.today.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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

@Composable
fun TodayStatusBanner(state: TodayUiState) {
    val next = state.nextCourse
    val ongoing = state.ongoingCourse

    val containerColor: Color
    val contentColor: Color
    val title: String
    val subtitle: String
    when {
        next != null -> {
            containerColor = MaterialTheme.colorScheme.primaryContainer
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            title = "距离下节课还有 ${state.minutesUntilNext ?: 0} 分钟"
            subtitle = "${next.detail.courseName} · ${next.detail.periodText} · " +
                "${next.detail.timeRangeText} · ${next.detail.locationText}"
        }

        ongoing != null -> {
            containerColor = MaterialTheme.colorScheme.tertiaryContainer
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
            title = "正在上课"
            subtitle = "${ongoing.detail.courseName} · ${ongoing.detail.timeRangeText} · " +
                "${ongoing.detail.endTimeText} 下课"
        }

        else -> {
            containerColor = MaterialTheme.colorScheme.surfaceVariant
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            title = "今日课程已结束"
            subtitle = "今天共 ${state.todayCourses.size} 节课，已全部结束"
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        contentColor = contentColor,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = contentColor.copy(alpha = 0.9f),
            )
        }
    }
}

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
                text = "今天没有课",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = state.todayCoursesSummary.ifBlank { "今天没有课程安排" },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "切换到「周视图」可以查看本周其他日期的安排。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun TodayCourseCard(
    item: TodayCourseItem,
    onClick: () -> Unit,
) {
    val detail = item.detail
    val isFinished = item.status == TodayCourseStatus.FINISHED

    val containerColor = when (item.status) {
        TodayCourseStatus.ONGOING -> MaterialTheme.colorScheme.primaryContainer
        TodayCourseStatus.NEXT -> MaterialTheme.colorScheme.secondaryContainer
        TodayCourseStatus.UPCOMING -> MaterialTheme.colorScheme.surface
        TodayCourseStatus.FINISHED -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    }
    val border = when (item.status) {
        TodayCourseStatus.ONGOING -> BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        TodayCourseStatus.NEXT -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary)
        TodayCourseStatus.UPCOMING -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        TodayCourseStatus.FINISHED -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    }
    val tagContainer = when (item.status) {
        TodayCourseStatus.ONGOING -> MaterialTheme.colorScheme.primary
        TodayCourseStatus.NEXT -> MaterialTheme.colorScheme.secondary
        TodayCourseStatus.UPCOMING -> MaterialTheme.colorScheme.surfaceVariant
        TodayCourseStatus.FINISHED -> MaterialTheme.colorScheme.surfaceVariant
    }
    val tagContent = when (item.status) {
        TodayCourseStatus.ONGOING -> MaterialTheme.colorScheme.onPrimary
        TodayCourseStatus.NEXT -> MaterialTheme.colorScheme.onSecondary
        TodayCourseStatus.UPCOMING -> MaterialTheme.colorScheme.onSurfaceVariant
        TodayCourseStatus.FINISHED -> MaterialTheme.colorScheme.onSurfaceVariant
    }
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
                        color = parseCourseColor(detail.colorHex),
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
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = tagContainer,
                        contentColor = tagContent,
                    ) {
                        Text(
                            text = item.status.label,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                Text(
                    text = detail.courseName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                )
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
            }
        }
    }
}