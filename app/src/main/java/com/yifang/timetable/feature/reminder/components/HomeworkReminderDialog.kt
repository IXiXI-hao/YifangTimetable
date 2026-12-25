package com.yifang.timetable.feature.reminder.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import com.yifang.timetable.ui.components.PillOutlinedButton
import com.yifang.timetable.ui.components.PillTonalButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.yifang.timetable.feature.reminder.model.CourseOption
import com.yifang.timetable.feature.reminder.model.HomeworkTaskDraft
import com.yifang.timetable.feature.reminder.scheduler.ReminderDateCalculator

@Composable
fun HomeworkReminderDialog(
    draft: HomeworkTaskDraft,
    courses: List<CourseOption>,
    isSaving: Boolean,
    onTitleChange: (String) -> Unit,
    onWeekChange: (String) -> Unit,
    onWeekdaySelected: (Int) -> Unit,
    onOffsetsChange: (String) -> Unit,
    onTimeChange: (String) -> Unit,
    onEnabledChange: (Boolean) -> Unit,
    onCourseSelected: (Long?) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = {
            Text(
                text = if (draft.isEditing) "编辑作业提醒" else "新建作业提醒",
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = draft.title,
                    onValueChange = onTitleChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("作业标题") },
                    placeholder = { Text("例如：完成高数第 3 章习题") },
                    singleLine = true,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = draft.targetWeek,
                        onValueChange = onWeekChange,
                        modifier = Modifier.weight(1f),
                        label = { Text("目标周次") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                    OutlinedTextField(
                        value = draft.remindTime,
                        onValueChange = onTimeChange,
                        modifier = Modifier.weight(1f),
                        label = { Text("提醒时间") },
                        placeholder = { Text("20:00") },
                        singleLine = true,
                    )
                }
                Text(
                    text = "目标星期",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    for (weekday in 1..7) {
                        FilterChip(
                            selected = draft.targetWeekday == weekday,
                            onClick = { onWeekdaySelected(weekday) },
                            label = { Text(ReminderDateCalculator.weekdayLabel(weekday)) },
                        )
                    }
                }
                OutlinedTextField(
                    value = draft.offsetsText,
                    onValueChange = onOffsetsChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("提前天数（可多个，逗号分隔）") },
                    placeholder = { Text("例如 1,0") },
                    supportingText = { Text("例如 1,0：同一任务提前 1 天和当天各提醒一次") },
                    singleLine = true,
                )
                Text(
                    text = "关联课程（可选）",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilterChip(
                        selected = draft.courseId == null,
                        onClick = { onCourseSelected(null) },
                        label = { Text("不关联") },
                    )
                    courses.forEach { course ->
                        FilterChip(
                            selected = draft.courseId == course.id,
                            onClick = { onCourseSelected(course.id) },
                            label = { Text(course.name) },
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Switch(
                        checked = draft.enabled,
                        onCheckedChange = onEnabledChange,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "启用该提醒",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            text = "同一任务的多个偏移共用此开关",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                if (draft.isEditing) {
                    Text(
                        text = "保存后会按当前提前天数列表更新该任务的全部触发规则。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
            }
        },
        confirmButton = {
            PillTonalButton(onClick = onSave, enabled = !isSaving) {
                Text(if (isSaving) "保存中…" else "保存")
            }
        },
        dismissButton = {
            PillOutlinedButton(onClick = onDismiss, enabled = !isSaving) {
                Text("取消")
            }
        },
    )
}