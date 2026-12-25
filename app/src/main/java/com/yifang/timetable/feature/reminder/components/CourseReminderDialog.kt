package com.yifang.timetable.feature.reminder.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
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
import com.yifang.timetable.feature.reminder.model.CourseReminderDialogState

@Composable
fun CourseReminderDialog(
    state: CourseReminderDialogState,
    isSaving: Boolean,
    onOffsetChange: (String) -> Unit,
    onEnabledChange: (Boolean) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = {
            Text(
                text = "课前提醒 · ${state.courseName}",
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = state.offsetText,
                    onValueChange = onOffsetChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("提前分钟数") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    supportingText = { Text("触发时间 = 当前作息方案中该课程节次的开始时间 - 提前分钟数") },
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Switch(
                        checked = state.enabled,
                        onCheckedChange = onEnabledChange,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "启用该课程课前提醒",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            text = "关闭后保留提前分钟数，但不会调度提醒",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                state.error?.let { error ->
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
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