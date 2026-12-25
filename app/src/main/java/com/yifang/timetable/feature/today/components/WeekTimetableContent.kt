package com.yifang.timetable.feature.today.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yifang.timetable.feature.today.model.CourseDetail
import com.yifang.timetable.feature.today.model.WeekCourseBlock
import com.yifang.timetable.feature.today.model.WeekViewState

private val AxisWidth = 34.dp
private val WeekRowHeight = 58.dp

@Composable
fun WeekSelectorCard(
    week: WeekViewState,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onBackToCurrent: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = onPrevious,
                    enabled = week.canGoPrevious,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text("上一周")
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = week.weekTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        WeekTag(
                            text = week.parityLabel,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        WeekTag(
                            text = if (week.isCurrentWeek) "当前周" else "非当前周",
                            containerColor = if (week.isCurrentWeek) {
                                MaterialTheme.colorScheme.tertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            contentColor = if (week.isCurrentWeek) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                    Text(
                        text = "${week.dateRangeText} · 共 ${week.totalWeeks} 周",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedButton(
                    onClick = onNext,
                    enabled = week.canGoNext,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text("下一周")
                }
            }

            if (!week.isCurrentWeek) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    TextButton(onClick = onBackToCurrent) {
                        val current = week.currentWeek
                        Text(if (current != null) "回到当前周（第${current}周）" else "回到当前周")
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekTag(
    text: String,
    containerColor: Color,
    contentColor: Color,
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
        contentColor = contentColor,
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
fun WeekTimetableContent(
    week: WeekViewState,
    onCourseClick: (CourseDetail) -> Unit,
) {
    if (week.periods.isEmpty()) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Text(
                text = "当前作息方案没有常规节次，无法渲染周视图。请到「设置 → 作息方案」检查节次配置。",
                modifier = Modifier.padding(20.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }

    val gridHeight = WeekRowHeight * week.periods.size.toFloat()

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
            ) {
                Spacer(modifier = Modifier.width(AxisWidth))
                week.dayHeaders.forEach { header ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (header.isToday) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                Color.Transparent
                            },
                            contentColor = if (header.isToday) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        ) {
                            Text(
                                text = header.dayLabel,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Text(
                            text = header.dateText,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = if (header.isToday) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .width(AxisWidth)
                        .height(gridHeight),
                ) {
                    week.periods.forEach { period ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(WeekRowHeight),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = period.periodNumber.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = period.startTimeText,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .height(gridHeight),
                ) {
                    val columnWidth = maxWidth / 7f
                    val primaryColor = MaterialTheme.colorScheme.primary
                    val lineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                    val todayColumn = week.todayColumnDayOfWeek

                    if (todayColumn != null) {
                        Box(
                            modifier = Modifier
                                .offset(x = columnWidth * (todayColumn - 1).toFloat())
                                .width(columnWidth)
                                .height(gridHeight)
                                .background(primaryColor.copy(alpha = 0.06f)),
                        )
                    }

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val columnWidthPx = size.width / 7f
                        val rowHeightPx = WeekRowHeight.toPx()
                        val stroke = 1.dp.toPx()
                        for (column in 0..7) {
                            val x = column * columnWidthPx
                            drawLine(
                                color = lineColor,
                                start = Offset(x, 0f),
                                end = Offset(x, size.height),
                                strokeWidth = stroke,
                            )
                        }
                        for (row in 0..week.periods.size) {
                            val y = row * rowHeightPx
                            drawLine(
                                color = lineColor,
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = stroke,
                            )
                        }
                    }

                    week.blocks.forEach { block ->
                        WeekCourseBlockView(
                            block = block,
                            columnWidth = columnWidth,
                            rowHeight = WeekRowHeight,
                            onCourseClick = onCourseClick,
                        )
                    }

                    if (week.blocks.isEmpty()) {
                        Text(
                            text = "本周没有课程",
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 28.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekCourseBlockView(
    block: WeekCourseBlock,
    columnWidth: Dp,
    rowHeight: Dp,
    onCourseClick: (CourseDetail) -> Unit,
) {
    val detail = block.detail
    val span = (detail.endPeriod - detail.startPeriod + 1).coerceAtLeast(1)
    val blockColor = parseCourseColor(detail.colorHex)
    val textColor = contrastTextColor(blockColor)
    val shape = RoundedCornerShape(7.dp)
    val highlightBorder = when {
        block.isOngoing -> BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        block.isNext -> BorderStroke(2.dp, MaterialTheme.colorScheme.tertiary)
        else -> null
    }

    val blockModifier = Modifier
        .offset(
            x = columnWidth * (detail.dayOfWeek - 1).toFloat(),
            y = rowHeight * (detail.startPeriod - 1).toFloat(),
        )
        .width(columnWidth)
        .height(rowHeight * span.toFloat())
        .padding(1.dp)
        .clip(shape)
        .background(blockColor)
        .then(
            if (highlightBorder != null) {
                Modifier.border(highlightBorder, shape)
            } else {
                Modifier
            },
        )
        .clickable { onCourseClick(detail) }
        .padding(horizontal = 2.dp, vertical = 3.dp)

    Box(modifier = blockModifier) {
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            if (span >= 2 && (block.isOngoing || block.isNext)) {
                Text(
                    text = if (block.isOngoing) "正在上课" else "下一节",
                    color = textColor,
                    fontSize = 8.sp,
                    lineHeight = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = detail.courseName,
                color = textColor,
                fontSize = 10.sp,
                lineHeight = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (span >= 2) {
                Text(
                    text = detail.locationText,
                    color = textColor.copy(alpha = 0.92f),
                    fontSize = 8.sp,
                    lineHeight = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "至 ${detail.endTimeText}",
                    color = textColor.copy(alpha = 0.88f),
                    fontSize = 7.sp,
                    lineHeight = 9.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}