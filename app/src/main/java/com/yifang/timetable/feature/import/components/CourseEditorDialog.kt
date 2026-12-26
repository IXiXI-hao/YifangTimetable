package com.yifang.timetable.feature.imports.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.yifang.timetable.ui.components.PillOutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yifang.timetable.data.model.WeekType
import com.yifang.timetable.feature.imports.model.CourseDraft

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CourseEditorDialog(
    draft: CourseDraft,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSave: (CourseDraft) -> Unit,
) {
    val isNew = draft.id == null
    var name by remember(draft) { mutableStateOf(draft.name) }
    var teacher by remember(draft) { mutableStateOf(draft.teacher) }
    var location by remember(draft) { mutableStateOf(draft.location) }
    var dayOfWeek by remember(draft) { mutableIntStateOf(draft.dayOfWeek) }
    var startPeriod by remember(draft) { mutableStateOf(draft.startPeriod) }
    var endPeriod by remember(draft) { mutableStateOf(draft.endPeriod) }
    var startWeek by remember(draft) { mutableStateOf(draft.startWeek) }
    var endWeek by remember(draft) { mutableStateOf(draft.endWeek) }
    var weekType by remember(draft) { mutableStateOf(draft.weekType) }
    var customWeeks by remember(draft) { mutableStateOf(draft.customWeeks) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = if (isNew) "手动录入课程" else "修正课程信息",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "保存后会标记为已人工核对，并重新检查全部警告。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp, bottom = 16.dp),
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("课程名称") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = teacher,
                    onValueChange = { teacher = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    label = { Text("任课教师（选填）") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    label = { Text("上课教室") },
                    placeholder = { Text("例如：教学楼 A-203") },
                    singleLine = true,
                )

                Text(
                    text = "上课节次",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = startPeriod,
                        onValueChange = { startPeriod = it },
                        modifier = Modifier.weight(1f),
                        label = { Text("开始节") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                    OutlinedTextField(
                        value = endPeriod,
                        onValueChange = { endPeriod = it },
                        modifier = Modifier.weight(1f),
                        label = { Text("结束节") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                }

                Text(
                    text = "上课周次",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
                )
                if (weekType == WeekType.CUSTOM) {
                    OutlinedTextField(
                        value = customWeeks,
                        onValueChange = { customWeeks = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("自定义周次") },
                        placeholder = { Text("例如：1,3,5,8") },
                        supportingText = { Text("用逗号分隔 1-30 的周次") },
                        singleLine = true,
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = startWeek,
                            onValueChange = { startWeek = it },
                            modifier = Modifier.weight(1f),
                            label = { Text("开始周") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        )
                        OutlinedTextField(
                            value = endWeek,
                            onValueChange = { endWeek = it },
                            modifier = Modifier.weight(1f),
                            label = { Text("结束周") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        )
                    }
                }

                Text(
                    text = "周次规则",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(top = 16.dp, bottom = 6.dp),
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    WeekType.entries.forEach { type ->
                        FilterChip(
                            selected = weekType == type,
                            onClick = { weekType = type },
                            label = {
                                Text(
                                    when (type) {
                                        WeekType.ALL -> "每周"
                                        WeekType.ODD -> "单周"
                                        WeekType.EVEN -> "双周"
                                        WeekType.CUSTOM -> "自定义"
                                    },
                                )
                            },
                        )
                    }
                }

                Text(
                    text = "星期",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(top = 12.dp, bottom = 6.dp),
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    (1..7).forEach { day ->
                        FilterChip(
                            selected = dayOfWeek == day,
                            onClick = { dayOfWeek = day },
                            label = {
                                Text(
                                    listOf("一", "二", "三", "四", "五", "六", "日")[day - 1],
                                )
                            },
                        )
                    }
                }

                if (errorMessage != null) {
                    Text(
                        text = errorMessage,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 18.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    PillOutlinedButton(onClick = onDismiss) {
                        Text("取消")
                    }
                    Button(
                        onClick = {
                            onSave(
                                draft.copy(
                                    name = name,
                                    teacher = teacher,
                                    location = location,
                                    dayOfWeek = dayOfWeek,
                                    startPeriod = startPeriod,
                                    endPeriod = endPeriod,
                                    startWeek = startWeek,
                                    endWeek = endWeek,
                                    weekType = weekType,
                                    customWeeks = customWeeks,
                                ),
                            )
                        },
                        modifier = Modifier.padding(start = 8.dp),
                    ) {
                        Text(if (isNew) "添加到预览" else "保存并确认此条")
                    }
                }
            }
        }
    }
}