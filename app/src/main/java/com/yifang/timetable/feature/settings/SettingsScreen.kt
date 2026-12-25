package com.yifang.timetable.feature.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import com.yifang.timetable.ui.components.PillErrorOutlinedButton
import com.yifang.timetable.ui.components.PillOutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.yifang.timetable.data.model.SchedulePeriod
import com.yifang.timetable.data.model.SchedulePeriodCategory
import com.yifang.timetable.data.model.ScheduleProfile
import com.yifang.timetable.data.model.SemesterPhase
import com.yifang.timetable.feature.settings.components.PeriodOverrideDialog
import com.yifang.timetable.feature.settings.model.ProfileDraft
import com.yifang.timetable.feature.settings.model.SettingsEvent
import com.yifang.timetable.feature.settings.model.SettingsTab
import com.yifang.timetable.feature.settings.model.SettingsUiState

@Composable
fun SettingsScreen(
    onOpenPermissionGuide: () -> Unit = {},
    onOpenReminder: () -> Unit = {},
    onOpenBackup: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    onOpenArchive: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val onEvent = viewModel::onEvent

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        SettingsHeader(state = state)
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
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                state.message?.let { message ->
                    item(key = "message") {
                        MessageBanner(
                            message = message,
                            onDismiss = { onEvent(SettingsEvent.MessageDismissed) },
                        )
                    }
                }
                item(key = "settings-entries") {
                    SettingsQuickEntriesCard(
                        selectedTab = state.selectedTab,
                        onOpenReminder = onOpenReminder,
                        onOpenSchedule = { onEvent(SettingsEvent.SelectTab(SettingsTab.SCHEDULE)) },
                        onOpenSemester = { onEvent(SettingsEvent.SelectTab(SettingsTab.SEMESTER)) },
                        onOpenPermissionGuide = onOpenPermissionGuide,
                        onOpenBackup = onOpenBackup,
                        onOpenAbout = onOpenAbout,
                        onOpenArchive = onOpenArchive,
                    )
                }
                item(key = "launch-tab") {
                    LaunchTabCard(
                        launchTab = state.launchTab,
                        onSelect = { onEvent(SettingsEvent.SelectLaunchTab(it)) },
                    )
                }
                when (state.selectedTab) {
                    SettingsTab.SCHEDULE -> scheduleContent(state = state, onEvent = onEvent)
                    SettingsTab.SEMESTER -> semesterContent(state = state, onEvent = onEvent)
                }
            }
        }
    }

    state.periodDialog?.let { dialog ->
        PeriodOverrideDialog(
            state = dialog,
            onStartChange = { onEvent(SettingsEvent.PeriodStartChanged(it)) },
            onEndChange = { onEvent(SettingsEvent.PeriodEndChanged(it)) },
            onSave = { onEvent(SettingsEvent.PeriodSaveClicked) },
            onReset = { onEvent(SettingsEvent.PeriodResetClicked) },
            onDismiss = { onEvent(SettingsEvent.PeriodDialogDismissed) },
        )
    }
}

@Composable
private fun SettingsHeader(
    state: SettingsUiState,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 4.dp),
    ) {
        Text(
            text = "设置",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "今天 ${state.todayText} · 常用入口、作息方案与学期周次",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SettingsQuickEntriesCard(
    selectedTab: SettingsTab,
    onOpenReminder: () -> Unit,
    onOpenSchedule: () -> Unit,
    onOpenSemester: () -> Unit,
    onOpenPermissionGuide: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenArchive: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column {
            SettingsEntryRow(
                title = "通知管理",
                subtitle = "打开提醒 Tab，查看作业提醒、课前提醒与提醒规则",
                onClick = onOpenReminder,
            )
            SettingsEntryDivider()
            SettingsEntryRow(
                title = "作息方案切换",
                subtitle = "在多套作息方案间切换，今日课程与提醒自动更新",
                active = selectedTab == SettingsTab.SCHEDULE,
                onClick = onOpenSchedule,
            )
            SettingsEntryDivider()
            SettingsEntryRow(
                title = "学期设置",
                subtitle = "开学日期、总周数、当前周次与单双周",
                active = selectedTab == SettingsTab.SEMESTER,
                onClick = onOpenSemester,
            )
            SettingsEntryDivider()
            SettingsEntryRow(
                title = "历往学期",
                subtitle = "查看已结束学期的课表与信息",
                onClick = onOpenArchive,
            )
            SettingsEntryDivider()
            SettingsEntryRow(
                title = "权限引导",
                subtitle = "通知 / 精确闹钟 / 电池优化 / 自启动状态与测试入口",
                onClick = onOpenPermissionGuide,
            )
            SettingsEntryDivider()
            SettingsEntryRow(
                title = "课表 JSON 导出 / 导入",
                subtitle = "导出或恢复课表全部数据；导入前先预览，重复课程逐条处理",
                onClick = onOpenBackup,
            )
            SettingsEntryDivider()
            SettingsEntryRow(
                title = "关于",
                subtitle = "版本信息、使用说明与旧版升级说明",
                onClick = onOpenAbout,
            )
        }
    }
}

@Composable
private fun SettingsEntryRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    active: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                if (active) {
                    Tag(
                        text = "当前显示",
                        container = MaterialTheme.colorScheme.secondaryContainer,
                        content = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "›",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SettingsEntryDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 14.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
    )
}

@Composable
private fun LaunchTabCard(
    launchTab: com.yifang.timetable.data.preferences.LaunchTab,
    onSelect: (com.yifang.timetable.data.preferences.LaunchTab) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                "启动页",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                "下次打开 App 时先看到哪一页",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(
                    selected = launchTab == com.yifang.timetable.data.preferences.LaunchTab.TODAY,
                    onClick = { onSelect(com.yifang.timetable.data.preferences.LaunchTab.TODAY) },
                    label = { Text("今日") },
                )
                FilterChip(
                    selected = launchTab == com.yifang.timetable.data.preferences.LaunchTab.SCHEDULE,
                    onClick = { onSelect(com.yifang.timetable.data.preferences.LaunchTab.SCHEDULE) },
                    label = { Text("课表") },
                )
            }
        }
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
            PillOutlinedButton(onClick = onDismiss) {
                Text("知道了")
            }
        }
    }
}

private fun LazyListScope.scheduleContent(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
) {
    item(key = "current-schedule") {
        CurrentScheduleCard(state = state)
    }

    item(key = "profile-list-header") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "作息方案（${state.profiles.size} 套）",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "点击卡片编辑；右侧开关可将方案设为备用方案，今日课程与提醒会自动更新",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            OutlinedButton(
                onClick = { onEvent(SettingsEvent.NewProfileClicked) },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Text("新建方案", maxLines = 1)
            }
        }
    }

    if (state.profiles.isEmpty()) {
        item(key = "profile-empty") {
            Text(
                text = "当前学期还没有作息方案，点击「新建方案」开始配置。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    } else {
        items(state.profiles, key = { it.profile.id }) { item ->
            ProfileSummaryCard(
                profile = item.profile,
                selected = state.selectedProfileId == item.profile.id,
                isCurrent = state.currentProfileId == item.profile.id,
                onClick = { onEvent(SettingsEvent.SelectProfile(item.profile.id)) },
                onActiveChange = { enabled ->
                    onEvent(SettingsEvent.SetProfileActive(item.profile.id, enabled))
                },
            )
        }
    }

    val draft = state.profileDraft
    if (draft == null) {
        item(key = "profile-editor-empty") {
            Text(
                text = "暂无可编辑方案，点击「新建方案」创建。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    } else {
        item(key = "profile-editor") {
            ProfileEditorCard(
                draft = draft,
                error = state.profileError,
                isSaving = state.isSaving,
                onEvent = onEvent,
            )
        }
        item(key = "profile-periods") {
            PeriodsCard(
                draft = draft,
                onEdit = { periodKey -> onEvent(SettingsEvent.PeriodEditClicked(periodKey)) },
            )
        }
        item(key = "resolver-note") {
            ResolutionNoteCard()
        }
    }
}

@Composable
private fun CurrentScheduleCard(state: SettingsUiState) {
    val current = state.currentProfile
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = "当前生效作息方案",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )
            if (current == null) {
                Text(
                    text = "暂无生效方案",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "日期都未命中，也没有已设为备用的方案，请在下方设置。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            } else {
                Text(
                    text = current.name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                    text = if (state.currentMatchedByDate) {
                        "按日期匹配：${current.effectiveRangeText}"
                    } else {
                        "日期未匹配（${current.effectiveRangeText}），已使用备用方案"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                    text = current.durationSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Text(
                text = "生效规则：优先选择生效区间包含今天的方案；日期都未命中时使用备用方案。",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
            )
        }
    }
}

@Composable
private fun ProfileSummaryCard(
    profile: ScheduleProfile,
    selected: Boolean,
    isCurrent: Boolean,
    onClick: () -> Unit,
    onActiveChange: (Boolean) -> Unit,
) {
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.surface
            },
        ),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = profile.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (isCurrent) {
                        Tag(text = "当前生效", container = MaterialTheme.colorScheme.tertiaryContainer, content = MaterialTheme.colorScheme.onTertiaryContainer)
                    }
                    if (profile.isActive) {
                        Tag(text = "备用", container = MaterialTheme.colorScheme.secondaryContainer, content = MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                }
            }
            Text(
                text = profile.effectiveRangeText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = profile.durationSummary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "设为备用方案",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = if (profile.isActive) "已启用：日期未命中时优先使用本方案" else "未启用：仅按生效日期区间匹配",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = profile.isActive,
                    onCheckedChange = onActiveChange,
                )
            }
        }
    }
}

@Composable
private fun Tag(
    text: String,
    container: Color,
    content: Color,
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = container,
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            color = content,
        )
    }
}

@Composable
private fun ProfileEditorCard(
    draft: ProfileDraft,
    error: String?,
    isSaving: Boolean,
    onEvent: (SettingsEvent) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (draft.isNew) "新建作息方案" else "编辑作息方案",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                PillErrorOutlinedButton(onClick = { onEvent(SettingsEvent.DeleteProfileClicked) }) {
                    Text(if (draft.isNew) "放弃" else "删除方案")
                }
            }

            OutlinedTextField(
                value = draft.name,
                onValueChange = { onEvent(SettingsEvent.ProfileNameChanged(it)) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("方案名称") },
                singleLine = true,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = draft.effectiveFrom,
                    onValueChange = { onEvent(SettingsEvent.EffectiveFromChanged(it)) },
                    modifier = Modifier.weight(1f),
                    label = { Text("生效开始") },
                    placeholder = { Text("YYYY-MM-DD") },
                    supportingText = { Text("留空=不限") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = draft.effectiveTo,
                    onValueChange = { onEvent(SettingsEvent.EffectiveToChanged(it)) },
                    modifier = Modifier.weight(1f),
                    label = { Text("生效结束") },
                    placeholder = { Text("YYYY-MM-DD") },
                    supportingText = { Text("留空=不限") },
                    singleLine = true,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = draft.defaultClassMinutes,
                    onValueChange = { onEvent(SettingsEvent.DefaultClassMinutesChanged(it)) },
                    modifier = Modifier.weight(1f),
                    label = { Text("单节时长(分)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                OutlinedTextField(
                    value = draft.breakMinutes,
                    onValueChange = { onEvent(SettingsEvent.BreakMinutesChanged(it)) },
                    modifier = Modifier.weight(1f),
                    label = { Text("课间(分)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                OutlinedTextField(
                    value = draft.totalPeriods,
                    onValueChange = { onEvent(SettingsEvent.TotalPeriodsChanged(it)) },
                    modifier = Modifier.weight(1f),
                    label = { Text("节数") },
                    supportingText = { Text("1–24") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            }

            Text(
                text = "修改单节时长或课间后，未覆盖节次自动重算；常规课从 08:00 起排。早读 / 晚读 / 晚自习为独立分类。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Switch(
                    checked = draft.isActive,
                    onCheckedChange = { onEvent(SettingsEvent.ActiveToggled(it)) },
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "设为备用方案",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = "今天的日期不在任何方案生效区间时，优先使用本方案",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            error?.let { message ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Button(
                onClick = { onEvent(SettingsEvent.SaveProfileClicked) },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isSaving,
            ) {
                Text(if (isSaving) "保存中..." else "保存方案")
            }
        }
    }
}

@Composable
private fun PeriodsCard(
    draft: ProfileDraft,
    onEdit: (String) -> Unit,
) {
    val earlyReading = draft.periods.filter { it.category == SchedulePeriodCategory.MORNING_READING }
    val regular = draft.periods
        .filter { it.category == SchedulePeriodCategory.REGULAR }
        .sortedBy { it.periodNumber ?: 0 }
    val eveningReading = draft.periods.filter { it.category == SchedulePeriodCategory.EVENING_READING }
    val eveningStudy = draft.periods.filter { it.category == SchedulePeriodCategory.EVENING_STUDY }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "节次时间（1–24 节）",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "点「调整」可单独覆盖起止时间；恢复默认后重新跟随单节时长与课间自动计算。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (draft.periods.isEmpty()) {
                Text(
                    text = "暂无节次数据",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (earlyReading.isNotEmpty()) {
                PeriodGroupHeader(title = "早读", category = SchedulePeriodCategory.MORNING_READING)
                earlyReading.forEach { period ->
                    PeriodRow(period = period, onEdit = onEdit)
                }
            }

            if (regular.isNotEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                PeriodGroupHeader(
                    title = "常规课 · 第1–${regular.size}节",
                    category = SchedulePeriodCategory.REGULAR,
                )
                regular.forEach { period ->
                    PeriodRow(period = period, onEdit = onEdit)
                }
            }

            if (eveningReading.isNotEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                PeriodGroupHeader(title = "晚读", category = SchedulePeriodCategory.EVENING_READING)
                eveningReading.forEach { period ->
                    PeriodRow(period = period, onEdit = onEdit)
                }
            }

            if (eveningStudy.isNotEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                PeriodGroupHeader(title = "晚自习", category = SchedulePeriodCategory.EVENING_STUDY)
                eveningStudy.forEach { period ->
                    PeriodRow(period = period, onEdit = onEdit)
                }
            }
        }
    }
}

@Composable
private fun PeriodGroupHeader(
    title: String,
    category: SchedulePeriodCategory,
) {
    val background = when (category) {
        SchedulePeriodCategory.REGULAR -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.tertiaryContainer
    }
    val foreground = when (category) {
        SchedulePeriodCategory.REGULAR -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onTertiaryContainer
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = background,
    ) {
        Text(
            text = title,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = foreground,
        )
    }
}

@Composable
private fun PeriodRow(
    period: SchedulePeriod,
    onEdit: (String) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = period.label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                )
                if (period.isOverridden) {
                    Tag(
                        text = "已覆盖",
                        container = MaterialTheme.colorScheme.tertiaryContainer,
                        content = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                }
            }
            Text(
                text = period.timeRangeText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        PillOutlinedButton(onClick = { onEdit(period.periodKey) }) {
            Text("调整")
        }
    }
}

@Composable
private fun ResolutionNoteCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        ),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = "方案生效规则",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "1. 优先选择生效区间包含今天的方案；同时命中时优先备用方案。\n" +
                    "2. 日期全部未命中时，使用已设为备用的方案。\n" +
                    "3. 都没有则按无生效作息处理。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun LazyListScope.semesterContent(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
) {
    item(key = "semester-status") {
        SemesterStatusCard(state = state)
    }
    item(key = "semester-editor") {
        SemesterEditorCard(state = state, onEvent = onEvent)
    }
    item(key = "semester-formula-note") {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            ),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "学期周次规则",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "• 按开学日期自动推算当前周次。\n" +
                        "• 开学前显示「未开学」；超过总周数显示「学期已结束」。\n" +
                        "• 手动覆盖必须落在 1..总周数 内；覆盖后仍按奇偶输出单/双周。\n" +
                        "• 当前周次为奇数 → 单周，偶数 → 双周。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SemesterStatusCard(state: SettingsUiState) {
    val status = state.semesterStatus
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(
                text = "当前学期状态",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )
            if (status == null) {
                Text(
                    text = "暂无激活学期",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            } else {
                Text(
                    text = status.statusLabel,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                if (status.phase == SemesterPhase.IN_PROGRESS) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        status.parity?.let { parity ->
                            Tag(
                                text = parity.label,
                                container = MaterialTheme.colorScheme.surface,
                                content = MaterialTheme.colorScheme.primary,
                            )
                        }
                        if (status.isManualOverride) {
                            Tag(
                                text = "手动覆盖",
                                container = MaterialTheme.colorScheme.tertiaryContainer,
                                content = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                        }
                    }
                }
                Text(
                    text = status.detailText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                    text = "按开学日期推算：第 ${status.autoWeek} 周",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                )
                status.boundaryNote?.let { note ->
                    Text(
                        text = note,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun SemesterEditorCard(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
) {
    val draft = state.semesterDraft
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        if (draft == null) {
            Text(
                text = "暂无激活学期，无法编辑学期设置。",
                modifier = Modifier.padding(16.dp),
                style = MaterialTheme.typography.bodyMedium,
            )
            return@Card
        }
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "编辑学期设置",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "当前学期：${draft.name}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            OutlinedTextField(
                value = draft.startDateText,
                onValueChange = { onEvent(SettingsEvent.SemesterStartDateChanged(it)) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("开学日期（YYYY-MM-DD）") },
                placeholder = { Text("2026-09-07") },
                singleLine = true,
            )

            OutlinedTextField(
                value = draft.totalWeeksText,
                onValueChange = { onEvent(SettingsEvent.SemesterTotalWeeksChanged(it)) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("总周数（1–30）") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Switch(
                    checked = draft.manualOverrideEnabled,
                    onCheckedChange = { onEvent(SettingsEvent.ManualWeekToggleChanged(it)) },
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "手动覆盖当前周次",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = "关闭时按开学日期自动计算；开启后校验 1..总周数",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (draft.manualOverrideEnabled) {
                OutlinedTextField(
                    value = draft.manualCurrentWeekText,
                    onValueChange = { onEvent(SettingsEvent.ManualWeekChanged(it)) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("当前周次（手动覆盖）") },
                    supportingText = { Text("范围 1–${draft.totalWeeksText.trim().ifEmpty { "?" }}") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            }

            Text(
                text = "单双周由当前周次奇偶决定：奇数 = 单周，偶数 = 双周。保存后今日课程与提醒会自动更新。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            state.semesterError?.let { error ->
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Button(
                onClick = { onEvent(SettingsEvent.SaveSemesterClicked) },
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.isSaving,
            ) {
                Text(if (state.isSaving) "保存中..." else "保存学期设置")
            }
        }
    }
}