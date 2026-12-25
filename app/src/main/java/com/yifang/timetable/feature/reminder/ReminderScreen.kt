package com.yifang.timetable.feature.reminder

import android.Manifest
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.yifang.timetable.data.model.CourseReminder
import com.yifang.timetable.feature.reminder.components.CourseReminderDialog
import com.yifang.timetable.feature.reminder.components.HomeworkReminderDialog
import com.yifang.timetable.feature.reminder.model.CourseReminderUi
import com.yifang.timetable.feature.reminder.model.HomeworkTaskGroupUi
import com.yifang.timetable.feature.reminder.model.ReminderEvent
import com.yifang.timetable.feature.reminder.model.ReminderUiState
import com.yifang.timetable.feature.reminder.scheduler.ReminderDateCalculator

@Composable
fun ReminderScreen(
    viewModel: ReminderViewModel = hiltViewModel(),
    onOpenPermissionGuide: (() -> Unit)? = null,
) {
    val state by viewModel.uiState.collectAsState()
    val onEvent = viewModel::onEvent
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        onEvent(ReminderEvent.NotificationPermissionResult(granted))
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onEvent(ReminderEvent.RefreshSystemState)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        ReminderHeader(
            state = state,
            onTestReminder = { onEvent(ReminderEvent.TestReminderClicked) },
        )
        if (state.isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                state.message?.let { message ->
                    item(key = "message") {
                        MessageBanner(
                            message = message,
                            onDismiss = { onEvent(ReminderEvent.MessageDismissed) },
                        )
                    }
                }
                if (!state.notificationsEnabled) {
                    item(key = "notification_permission") {
                        NotificationPermissionBanner(
                            onRequestPermission = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    openNotificationSettings(context)
                                    onEvent(ReminderEvent.RefreshSystemState)
                                }
                            },
                        )
                    }
                }
                if (!state.exactAlarmAllowed) {
                    item(key = "exact_alarm_permission") {
                        ExactAlarmBanner(
                            onOpenSettings = {
                                if (onOpenPermissionGuide != null) {
                                    onOpenPermissionGuide()
                                } else {
                                    openExactAlarmSettings(context)
                                }
                            },
                        )
                    }
                }

                item(key = "homework_header") {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "作业提醒",
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            OutlinedButton(
                                onClick = { onEvent(ReminderEvent.NewHomeworkClicked) },
                                enabled = !state.isSaving,
                            ) {
                                Text("新建作业提醒")
                            }
                        }
                        Text(
                            text = "共 ${state.totalHomeworkRules} 条触发规则 · 同一任务可填写多个提前天数",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (state.homeworkGroups.isEmpty()) {
                    item(key = "homework_empty") {
                        EmptyHomeworkCard()
                    }
                } else {
                    items(
                        items = state.homeworkGroups,
                        key = { group -> group.key },
                    ) { group ->
                        HomeworkGroupCard(
                            group = group,
                            isSaving = state.isSaving,
                            onToggle = { enabled ->
                                onEvent(ReminderEvent.ToggleHomeworkGroup(group.taskIds, enabled))
                            },
                            onEdit = { onEvent(ReminderEvent.EditHomeworkClicked(group.taskIds)) },
                            onDelete = { onEvent(ReminderEvent.DeleteHomeworkGroup(group.taskIds)) },
                        )
                    }
                }

                item(key = "course_header") {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "课前提醒",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "按当前作息方案常规节次开始时间提前触发；开关默认提前 ${CourseReminder.DEFAULT_OFFSET_MINUTES} 分钟",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (state.courseReminders.isEmpty()) {
                    item(key = "course_empty") {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Text(
                                text = "当前日期没有生效的作息方案与课程，请先到「设置」配置作息方案和学期，并导入课程。",
                                modifier = Modifier.padding(16.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    items(
                        items = state.courseReminders,
                        key = { course -> course.courseId },
                    ) { course ->
                        CourseReminderCard(
                            course = course,
                            isSaving = state.isSaving,
                            onToggle = { enabled ->
                                onEvent(ReminderEvent.ToggleCourseReminder(course.courseId, enabled))
                            },
                            onEdit = { onEvent(ReminderEvent.CourseReminderEditClicked(course.courseId)) },
                        )
                    }
                }

                item(key = "footer_note") {
                    Text(
                        text = "通知统一以「一方课表」发送；AlarmManager 精确闹钟 + WorkManager 每 15 分钟兜底。触发日早于今天的作业提醒会标记「已过期」并跳过调度。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    state.homeworkDialog?.let { draft ->
        HomeworkReminderDialog(
            draft = draft,
            courses = state.availableCourses,
            isSaving = state.isSaving,
            onTitleChange = { onEvent(ReminderEvent.HomeworkTitleChanged(it)) },
            onWeekChange = { onEvent(ReminderEvent.HomeworkWeekChanged(it)) },
            onWeekdaySelected = { onEvent(ReminderEvent.HomeworkWeekdaySelected(it)) },
            onOffsetsChange = { onEvent(ReminderEvent.HomeworkOffsetsChanged(it)) },
            onTimeChange = { onEvent(ReminderEvent.HomeworkTimeChanged(it)) },
            onEnabledChange = { onEvent(ReminderEvent.HomeworkEnabledChanged(it)) },
            onCourseSelected = { onEvent(ReminderEvent.HomeworkCourseSelected(it)) },
            onSave = { onEvent(ReminderEvent.SaveHomeworkClicked) },
            onDismiss = { onEvent(ReminderEvent.HomeworkDialogDismissed) },
        )
    }

    state.courseReminderDialog?.let { dialog ->
        CourseReminderDialog(
            state = dialog,
            isSaving = state.isSaving,
            onOffsetChange = { onEvent(ReminderEvent.CourseReminderOffsetChanged(it)) },
            onEnabledChange = { onEvent(ReminderEvent.CourseReminderEnabledChanged(it)) },
            onSave = { onEvent(ReminderEvent.SaveCourseReminderClicked) },
            onDismiss = { onEvent(ReminderEvent.CourseReminderDialogDismissed) },
        )
    }
}

@Composable
private fun ReminderHeader(
    state: ReminderUiState,
    onTestReminder: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "提醒",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "今天 ${state.todayText} · 作业提醒与课前提醒",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = onTestReminder,
                enabled = !state.isSaving,
            ) {
                Text("测试提醒")
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = state.schedulerModeText,
            style = MaterialTheme.typography.labelSmall,
            color = if (state.exactAlarmAllowed) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.error
            },
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = state.semesterSummaryText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun MessageBanner(
    message: String,
    onDismiss: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = message,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            TextButton(onClick = onDismiss) {
                Text("知道了")
            }
        }
    }
}

@Composable
private fun NotificationPermissionBanner(
    onRequestPermission: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.errorContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = "通知权限未开启",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            Text(
                text = "提醒到点时无法在状态栏弹出通知。请先开启通知权限，再使用「测试提醒」验证。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onRequestPermission) {
                    Text("开启通知")
                }
            }
        }
    }
}

@Composable
private fun ExactAlarmBanner(
    onOpenSettings: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = "未获得精确闹钟权限",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
            Text(
                text = "当前已自动降级为 setAndAllowWhileIdle，系统省电时可能延迟触发，创建提醒不会被阻断。请前往「设置 → 权限引导」处理。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onOpenSettings) {
                    Text("权限引导")
                }
            }
        }
    }
}

@Composable
private fun EmptyHomeworkCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = "还没有作业提醒",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "点击「新建作业提醒」，同一任务可填写多个提前天数（例如 1,0），列表会直接显示每个偏移的具体触发日期。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun HomeworkGroupCard(
    group: HomeworkTaskGroupUi,
    isSaving: Boolean,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = group.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    group.courseName?.let { courseName ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Text(
                                text = "关联：$courseName",
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                    Text(
                        text = "第${group.targetWeek}周 · ${ReminderDateCalculator.weekdayLabel(group.targetWeekday)} · ${group.remindTime} 提醒",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = group.enabled,
                    onCheckedChange = onToggle,
                    enabled = !isSaving,
                )
            }

            group.triggers.forEach { trigger ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (trigger.isExpired) {
                            MaterialTheme.colorScheme.surfaceVariant
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        },
                    ) {
                        Text(
                            text = trigger.offsetLabel,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (trigger.isExpired) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = trigger.triggerDateTimeText,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = if (trigger.isExpired) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                        Text(
                            text = trigger.statusText,
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                trigger.isExpired -> MaterialTheme.colorScheme.error
                                trigger.statusText == "待提醒" -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onEdit, enabled = !isSaving) {
                    Text("编辑")
                }
                TextButton(
                    onClick = onDelete,
                    enabled = !isSaving,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) {
                    Text("删除")
                }
            }
        }
    }
}

@Composable
private fun CourseReminderCard(
    course: CourseReminderUi,
    isSaving: Boolean,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
) {
    val courseColor = parseReminderColor(course.colorHex)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(courseColor),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = course.courseName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    val meta = listOfNotNull(
                        course.teacher?.takeIf { it.isNotBlank() },
                        course.location?.takeIf { it.isNotBlank() },
                    ).joinToString(" · ").ifBlank { "未填写教师/教室" }
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = course.enabled,
                    onCheckedChange = onToggle,
                    enabled = !isSaving,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = if (course.hasReminder) {
                            "提前 ${course.offsetMinutes} 分钟"
                        } else {
                            "未设置提醒"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    val detailText = when {
                        !course.hasReminder ->
                            "开启开关将按默认提前 ${CourseReminder.DEFAULT_OFFSET_MINUTES} 分钟提醒，也可点「调整」自定义"

                        !course.enabled -> "提醒已停用"
                        else -> course.nextTriggerText.ifBlank { "本学期暂无后续课次" }
                    }
                    val detailColor = if (
                        course.hasReminder && course.enabled &&
                        course.nextTriggerText.startsWith("下次提醒")
                    ) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Text(
                        text = detailText,
                        style = MaterialTheme.typography.bodySmall,
                        color = detailColor,
                    )
                }
                TextButton(onClick = onEdit, enabled = !isSaving) {
                    Text("调整")
                }
            }
        }
    }
}

private fun parseReminderColor(colorHex: String): Color = try {
    Color(AndroidColor.parseColor(colorHex))
} catch (_: Exception) {
    Color(0xFF4F6BED)
}

private fun openExactAlarmSettings(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
        data = Uri.parse("package:${context.packageName}")
    }
    runCatching { context.startActivity(intent) }.onFailure {
        runCatching {
            context.startActivity(
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:${context.packageName}"),
                ),
            )
        }
    }
}

private fun openNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}