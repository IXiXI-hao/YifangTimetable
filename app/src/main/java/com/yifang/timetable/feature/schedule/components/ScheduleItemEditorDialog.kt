package com.yifang.timetable.feature.schedule.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yifang.timetable.data.model.WeekType
import com.yifang.timetable.feature.schedule.model.EditorItemType
import com.yifang.timetable.feature.schedule.model.ScheduleEditorDraft
import com.yifang.timetable.feature.today.model.CourseDetail
import com.yifang.timetable.ui.theme.WarningContainer
import com.yifang.timetable.ui.theme.WarningContent

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScheduleItemEditorDialog(
    draft: ScheduleEditorDraft,
    totalPeriods: Int,
    existingBlocks: List<CourseDetail>,
    onDraftChange: (ScheduleEditorDraft) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
) {
    val isEdit = draft.editingCourseId != null
    val overlapName = overlapName(draft, existingBlocks)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = if (isEdit) "编辑${if (draft.isEvent) "日程" else "课程"}" else "添加${if (draft.isEvent) "日程" else "课程"}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )

                TypeSegment(
                    selected = draft.itemType,
                    onChange = { type ->
                        val resetColor = when (type) {
                            EditorItemType.COURSE ->
                                if (draft.colorHex == ScheduleEditorDraft.EVENT_COLOR_HEX)
                                    ScheduleEditorDraft.DEFAULT_COLORS[0] else draft.colorHex
                            EditorItemType.EVENT -> ScheduleEditorDraft.EVENT_COLOR_HEX
                        }
                        onDraftChange(draft.copy(itemType = type, colorHex = resetColor, error = null))
                    },
                )

                if (draft.existingSlotCount > 1) {
                    Text(
                        text = "这门课共有 ${draft.existingSlotCount} 个时间段；此处修改的是当前时间段",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                OutlinedTextField(
                    value = draft.name,
                    onValueChange = { onDraftChange(draft.copy(name = it, error = null)) },
                    label = { Text("名称") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )

                if (!draft.isEvent) {
                    OutlinedTextField(
                        value = draft.teacher,
                        onValueChange = { onDraftChange(draft.copy(teacher = it, error = null)) },
                        label = { Text("教师（选填）") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                }

                OutlinedTextField(
                    value = draft.location,
                    onValueChange = { onDraftChange(draft.copy(location = it, error = null)) },
                    label = { Text("地点（选填）") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )

                WeekdaySelector(
                    selected = draft.dayOfWeek,
                    onChange = { day -> onDraftChange(draft.copy(dayOfWeek = day, error = null)) },
                )

                PeriodSelector(
                    label = "开始节",
                    selected = draft.startPeriod,
                    maxPeriod = totalPeriods,
                    onChange = { period ->
                        onDraftChange(draft.copy(startPeriod = period, endPeriod = maxOf(period, draft.endPeriod), error = null))
                    },
                )
                PeriodSelector(
                    label = "结束节",
                    selected = draft.endPeriod,
                    maxPeriod = totalPeriods,
                    onChange = { period ->
                        onDraftChange(draft.copy(endPeriod = period, error = null))
                    },
                )

                WeekRuleSelector(
                    draft = draft,
                    onDraftChange = onDraftChange,
                )

                if (!draft.isEvent) {
                    ColorSwatches(
                        selected = draft.colorHex,
                        onChange = { color -> onDraftChange(draft.copy(colorHex = color, error = null)) },
                    )
                }

                if (overlapName != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = WarningContainer,
                        contentColor = WarningContent,
                    ) {
                        Text(
                            text = "与「$overlapName」时间重叠，课表会相互覆盖",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }

                draft.error?.let { error ->
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isEdit) {
                        OutlinedButton(
                            onClick = onDelete,
                            shape = RoundedCornerShape(999.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Text("删除", color = MaterialTheme.colorScheme.error)
                        }
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        Text("取消")
                    }
                    Button(
                        onClick = onSave,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        Text("保存")
                    }
                }
            }
        }
    }
}

@Composable
private fun TypeSegment(
    selected: EditorItemType,
    onChange: (EditorItemType) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        EditorItemType.entries.forEach { type ->
            FilterChip(
                selected = selected == type,
                onClick = { onChange(type) },
                label = { Text(if (type == EditorItemType.COURSE) "课程" else "日程") },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WeekdaySelector(
    selected: Int,
    onChange: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("星期", style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (1..7).forEach { day ->
                FilterChip(
                    selected = selected == day,
                    onClick = { onChange(day) },
                    label = { Text(weekdayShort(day)) },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PeriodSelector(
    label: String,
    selected: Int,
    maxPeriod: Int,
    onChange: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val max = maxOf(maxPeriod, 1)
            (1..max).forEach { period ->
                FilterChip(
                    selected = selected == period,
                    onClick = { onChange(period) },
                    label = { Text(period.toString()) },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WeekRuleSelector(
    draft: ScheduleEditorDraft,
    onDraftChange: (ScheduleEditorDraft) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("周次规则", style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            WeekType.entries.forEach { type ->
                FilterChip(
                    selected = draft.weekType == type,
                    onClick = { onDraftChange(draft.copy(weekType = type, error = null)) },
                    label = { Text(weekTypeLabel(type)) },
                )
            }
        }
        if (draft.weekType == WeekType.CUSTOM) {
            OutlinedTextField(
                value = draft.customWeeksText,
                onValueChange = { onDraftChange(draft.copy(customWeeksText = it, error = null)) },
                label = { Text("自定义周次（逗号分隔，1–30）") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = draft.startWeek.toString(),
                    onValueChange = { value ->
                        onDraftChange(draft.copy(startWeek = value.toIntOrNull() ?: 1, error = null))
                    },
                    label = { Text("起始周") },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = draft.endWeek.toString(),
                    onValueChange = { value ->
                        onDraftChange(draft.copy(endWeek = value.toIntOrNull() ?: 1, error = null))
                    },
                    label = { Text("结束周") },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                )
            }
        }
    }
}

@Composable
private fun ColorSwatches(
    selected: String,
    onChange: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("颜色", style = MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ScheduleEditorDraft.DEFAULT_COLORS.forEach { color ->
                val selectedColor = selected.equals(color, ignoreCase = true)
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = androidx.compose.ui.graphics.Color(parseColor(color)),
                    modifier = Modifier
                        .width(32.dp)
                        .height(32.dp),
                    onClick = { onChange(color) },
                    border = if (selectedColor) {
                        androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.onSurface)
                    } else {
                        null
                    },
                ) {}
            }
        }
    }
}

private fun overlapName(draft: ScheduleEditorDraft, existing: List<CourseDetail>): String? {
    val excludeCourseId = draft.editingCourseId
    return existing.firstOrNull { block ->
        block.courseId != excludeCourseId &&
            block.dayOfWeek == draft.dayOfWeek &&
            block.startPeriod <= draft.endPeriod &&
            block.endPeriod >= draft.startPeriod
    }?.courseName
}

private fun weekdayShort(day: Int): String = when (day) {
    1 -> "周一"
    2 -> "周二"
    3 -> "周三"
    4 -> "周四"
    5 -> "周五"
    6 -> "周六"
    7 -> "周日"
    else -> "周$day"
}

private fun weekTypeLabel(type: WeekType): String = when (type) {
    WeekType.ALL -> "每周"
    WeekType.ODD -> "单周"
    WeekType.EVEN -> "双周"
    WeekType.CUSTOM -> "自定义"
}

private fun parseColor(hex: String): Int = try {
    android.graphics.Color.parseColor(hex)
} catch (_: Exception) {
    0xFF4F6BED.toInt()
}
