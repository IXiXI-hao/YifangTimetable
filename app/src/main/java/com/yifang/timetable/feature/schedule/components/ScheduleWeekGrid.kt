package com.yifang.timetable.feature.schedule.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yifang.timetable.feature.today.components.parseCourseColor
import com.yifang.timetable.feature.today.components.contrastTextColor
import com.yifang.timetable.feature.today.model.CourseDetail
import com.yifang.timetable.feature.today.model.WeekCourseBlock
import com.yifang.timetable.feature.today.model.WeekViewState
import com.yifang.timetable.ui.theme.EventNeutralBorder
import com.yifang.timetable.ui.theme.EventNeutralContainer
import com.yifang.timetable.ui.theme.EventNeutralContent

private val AxisWidth = 34.dp

@Composable
fun ScheduleWeekGrid(
    week: WeekViewState,
    onBlockClick: (CourseDetail) -> Unit = {},
    onCellTap: (dayOfWeek: Int, period: Int) -> Unit = { _, _ -> },
    onSelectionEnd: (dayOfWeek: Int, startPeriod: Int, endPeriod: Int) -> Unit = { _, _, _ -> },
    readOnly: Boolean = false,
) {
    if (week.periods.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "还没有节次时间，请先到「设置 → 作息方案」配置。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }

    val rowHeight = rowHeightFor(week.periods.size)
    val gridHeight = rowHeight * week.periods.size.toFloat()

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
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
                        color = if (header.isToday) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent,
                        contentColor = if (header.isToday) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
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
                        color = if (header.isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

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
                            .height(rowHeight),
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

            val density = LocalDensity.current
            val rowHeightPx = with(density) { rowHeight.toPx() }
            val haptics = LocalHapticFeedback.current
            var selection by remember { mutableStateOf<CellSelection?>(null) }

            val gridGestureModifier = if (readOnly) {
                Modifier
            } else {
                Modifier
                    .pointerInput(week.periods.size) {
                        detectTapGestures(onTap = { offset ->
                            val colW = size.width / 7f
                            val (day, period) = cellAt(offset, colW, rowHeightPx, week.periods.size)
                            onCellTap(day, period)
                        })
                    }
                    .pointerInput(week.periods.size) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = { offset ->
                                val colW = size.width / 7f
                                val (day, period) = cellAt(offset, colW, rowHeightPx, week.periods.size)
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                selection = CellSelection(day, period, period)
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                val sel = selection ?: return@detectDragGesturesAfterLongPress
                                val period = (change.position.y / rowHeightPx).toInt()
                                    .coerceIn(0, week.periods.size - 1) + 1
                                selection = sel.copy(current = period)
                            },
                            onDragEnd = {
                                val sel = selection ?: return@detectDragGesturesAfterLongPress
                                onSelectionEnd(
                                    sel.day,
                                    minOf(sel.anchor, sel.current),
                                    maxOf(sel.anchor, sel.current),
                                )
                                selection = null
                            },
                            onDragCancel = {
                                selection = null
                            },
                        )
                    }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .height(gridHeight)
                    .then(gridGestureModifier),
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
                    val rowHeightPx = rowHeight.toPx()
                    val stroke = 1.dp.toPx()
                    for (column in 0..7) {
                        val x = column * columnWidthPx
                        drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = stroke)
                    }
                    for (row in 0..week.periods.size) {
                        val y = row * rowHeightPx
                        drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = stroke)
                    }
                    selection?.let { sel ->
                        val start = minOf(sel.anchor, sel.current)
                        val end = maxOf(sel.anchor, sel.current)
                        val left = (sel.day - 1) * columnWidthPx
                        val top = (start - 1) * rowHeightPx
                        val rect = Rect(
                            left,
                            top,
                            left + columnWidthPx,
                            top + (end - start + 1) * rowHeightPx,
                        )
                        drawRoundRect(
                            color = primaryColor.copy(alpha = 0.18f),
                            topLeft = rect.topLeft,
                            size = rect.size,
                            cornerRadius = CornerRadius(10.dp.toPx()),
                        )
                        drawRoundRect(
                            color = primaryColor,
                            topLeft = rect.topLeft,
                            size = rect.size,
                            cornerRadius = CornerRadius(10.dp.toPx()),
                            style = Stroke(width = 1.5.dp.toPx()),
                        )
                    }
                }

                week.blocks.forEach { block ->
                    ScheduleBlockView(
                        block = block,
                        columnWidth = columnWidth,
                        rowHeight = rowHeight,
                        onBlockClick = onBlockClick,
                        readOnly = readOnly,
                    )
                }

                if (week.blocks.isEmpty()) {
                    Text(
                        text = "本周没有安排",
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

@Composable
private fun rowHeightFor(periodCount: Int): Dp = when {
    periodCount <= 12 -> (560f / periodCount).toDp().coerceIn(40.dp, 56.dp)
    else -> 48.dp
}

private fun Float.toDp(): Dp = Dp(this)

private data class CellSelection(val day: Int, val anchor: Int, val current: Int)

private fun cellAt(
    offset: Offset,
    columnWidthPx: Float,
    rowHeightPx: Float,
    periodCount: Int,
): Pair<Int, Int> {
    val day = (offset.x / columnWidthPx).toInt().coerceIn(0, 6) + 1
    val period = (offset.y / rowHeightPx).toInt().coerceIn(0, periodCount - 1) + 1
    return day to period
}

@Composable
private fun ScheduleBlockView(
    block: WeekCourseBlock,
    columnWidth: Dp,
    rowHeight: Dp,
    onBlockClick: (CourseDetail) -> Unit,
    readOnly: Boolean,
) {
    val detail = block.detail
    val span = (detail.endPeriod - detail.startPeriod + 1).coerceAtLeast(1)
    val isEvent = detail.isCustom
    val shape = RoundedCornerShape(7.dp)

    val (bgColor, textColor) = if (isEvent) {
        EventNeutralContainer to EventNeutralContent
    } else {
        val blockColor = parseCourseColor(detail.colorHex)
        blockColor to contrastTextColor(blockColor)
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
        .background(bgColor)
        .then(
            if (isEvent) {
                Modifier.drawBehind {
                    drawRoundRect(
                        color = EventNeutralBorder,
                        style = Stroke(
                            width = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f), 0f),
                        ),
                    )
                }
            } else {
                Modifier
            },
        )
        .then(
            if (readOnly) {
                Modifier
            } else {
                Modifier.clickable { onBlockClick(detail) }
            },
        )
        .padding(horizontal = 2.dp, vertical = 3.dp)

    Box(modifier = blockModifier) {
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            if (isEvent) {
                Text(
                    text = "日程",
                    color = EventNeutralContent,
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
            if (span >= 2 && !isEvent) {
                Text(
                    text = detail.locationText,
                    color = textColor.copy(alpha = 0.92f),
                    fontSize = 8.sp,
                    lineHeight = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
