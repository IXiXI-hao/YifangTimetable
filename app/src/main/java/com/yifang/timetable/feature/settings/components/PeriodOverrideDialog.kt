package com.yifang.timetable.feature.settings.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.yifang.timetable.ui.components.PillOutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yifang.timetable.feature.settings.model.PeriodOverrideDialogState

@Composable
fun PeriodOverrideDialog(
    state: PeriodOverrideDialogState,
    onStartChange: (String) -> Unit,
    onEndChange: (String) -> Unit,
    onSave: () -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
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
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "调整「${state.label}」",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "覆盖后仅当前方案这一节使用手动起止时间；修改默认时长时不会被重算。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = state.startText,
                    onValueChange = onStartChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("开始时间") },
                    placeholder = { Text("08:00") },
                    singleLine = true,
                    isError = state.error != null,
                )
                OutlinedTextField(
                    value = state.endText,
                    onValueChange = onEndChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("结束时间") },
                    placeholder = { Text("08:45") },
                    singleLine = true,
                    isError = state.error != null,
                )
                Text(
                    text = "格式 HH:mm；跨日可写「次日 HH:mm」。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                state.error?.let { error ->
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    PillOutlinedButton(onClick = onReset) {
                        Text("恢复默认")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PillOutlinedButton(onClick = onDismiss) {
                            Text("取消")
                        }
                        Button(onClick = onSave) {
                            Text("确定")
                        }
                    }
                }
            }
        }
    }
}