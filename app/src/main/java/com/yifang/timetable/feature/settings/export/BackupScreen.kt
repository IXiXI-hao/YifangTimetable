package com.yifang.timetable.feature.settings.export

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.yifang.timetable.ui.components.PillOutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.yifang.timetable.data.model.DuplicateResolution
import com.yifang.timetable.feature.settings.export.model.BACKUP_MIME_TYPE
import com.yifang.timetable.feature.settings.export.model.BackupCoursePreview
import com.yifang.timetable.feature.settings.export.model.BackupEvent
import com.yifang.timetable.feature.settings.export.model.BackupExportResult
import com.yifang.timetable.feature.settings.export.model.BackupImportPreview
import com.yifang.timetable.feature.settings.export.model.BackupImportResult
import com.yifang.timetable.feature.settings.export.model.BackupUiState
import com.yifang.timetable.ui.theme.WarningContainer
import com.yifang.timetable.ui.theme.WarningContent

@Composable
fun BackupScreen(
    onBack: () -> Unit,
    viewModel: BackupViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(BACKUP_MIME_TYPE),
    ) { uri ->
        uri?.let { viewModel.onEvent(BackupEvent.ExportUriSelected(it.toString())) }
    }
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        uri?.let { viewModel.onEvent(BackupEvent.ImportUriSelected(it.toString())) }
    }

    BackHandler(enabled = state.draft != null) {
        viewModel.onEvent(BackupEvent.PreviewDismissed)
    }

    if (state.draft != null) {
        BackupPreviewContent(
            state = state,
            onDismiss = { viewModel.onEvent(BackupEvent.PreviewDismissed) },
            onResolutionChange = { courseId, resolution ->
                viewModel.onEvent(BackupEvent.ResolutionChanged(courseId, resolution))
            },
            onConfirm = { viewModel.onEvent(BackupEvent.ConfirmImportClicked) },
            onErrorDismiss = { viewModel.onEvent(BackupEvent.ErrorDismissed) },
        )
    } else {
        BackupSourceContent(
            state = state,
            onBack = onBack,
            onExportClick = {
                val name = state.suggestedFileName.ifBlank { "yifang_timetable_backup.json" }
                exportLauncher.launch(name)
            },
            onImportClick = { importLauncher.launch(arrayOf("*/*")) },
            onMessageDismiss = { viewModel.onEvent(BackupEvent.MessageDismissed) },
            onErrorDismiss = { viewModel.onEvent(BackupEvent.ErrorDismissed) },
        )
    }
}

@Composable
private fun BackupSourceContent(
    state: BackupUiState,
    onBack: () -> Unit,
    onExportClick: () -> Unit,
    onImportClick: () -> Unit,
    onMessageDismiss: () -> Unit,
    onErrorDismiss: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            BackupHeader(
                title = "数据备份",
                subtitle = "课表 JSON 导出 / 导入（全部数据）",
                onBack = onBack,
            )
        }
        item {
            OldPackageBanner()
        }
        if (state.message != null) {
            item {
                InfoBanner(
                    title = "操作成功",
                    body = state.message,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    actionText = "知道了",
                    onAction = onMessageDismiss,
                )
            }
        }
        if (state.errorMessage != null) {
            item {
                InfoBanner(
                    title = "无法完成",
                    body = state.errorMessage,
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    actionText = "关闭",
                    onAction = onErrorDismiss,
                )
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("导出全部数据", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "会导出学期、作息方案、节次时间、课程、时间段、作业提醒、课前提醒等全部数据。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        "建议文件名：${state.suggestedFileName.ifBlank { "yifang_timetable_backup_yyyyMMdd_HHmm.json" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = onExportClick,
                        enabled = !state.isExporting,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (state.isExporting) {
                            CircularProgressIndicator(
                                modifier = Modifier.width(18.dp).height(18.dp),
                                strokeWidth = 2.dp,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("正在生成 JSON…")
                        } else {
                            Text("导出 JSON")
                        }
                    }
                    Text(
                        "点击后在系统文件页面选择保存位置。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        state.exportResult?.let { result ->
            item {
                ExportResultCard(result)
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("从 JSON 恢复", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "先校验文件内容再进入预览；确认后才会写入课表。重复课程默认「跳过」。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = onImportClick,
                        enabled = !state.isPreparingImport,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (state.isPreparingImport) {
                            CircularProgressIndicator(
                                modifier = Modifier.width(18.dp).height(18.dp),
                                strokeWidth = 2.dp,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("正在校验并生成预览…")
                        } else {
                            Text("选择 JSON 备份")
                        }
                    }
                    Text(
                        "在系统文件页面选择备份文件，不会绕过系统直接读取外部存储。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        state.importResult?.let { result ->
            item { ImportResultCard(result) }
        }
    }
}

@Composable
private fun BackupPreviewContent(
    state: BackupUiState,
    onDismiss: () -> Unit,
    onResolutionChange: (Long, DuplicateResolution) -> Unit,
    onConfirm: () -> Unit,
    onErrorDismiss: () -> Unit,
) {
    val preview = state.draft?.preview ?: return
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            BackupHeader(
                title = "导入预览",
                subtitle = "${preview.sourceName} · 导出时间 ${preview.exportedAt}",
                onBack = onDismiss,
            )
        }
        if (state.errorMessage != null) {
            item {
                InfoBanner(
                    title = "导入失败",
                    body = state.errorMessage,
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    actionText = "关闭",
                    onAction = onErrorDismiss,
                )
            }
        }
        item { PreviewSummaryCard(preview) }
        item {
            InfoBanner(
                title = "重复项处理",
                body = "系统按课程名、星期、起止节次与周次和现有课程比对。重复项默认「跳过」，可逐条改为覆盖或保留两者；确认后才会写入课表。",
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
        if (preview.courses.isEmpty()) {
            item {
                Text(
                    "备份中没有课程，仍可导入学期、作息方案与提醒规则。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(preview.courses, key = { it.backupCourseId }) { course ->
                BackupCourseCard(
                    course = course,
                    onResolutionChange = { resolution ->
                        onResolutionChange(course.backupCourseId, resolution)
                    },
                )
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onConfirm,
                    enabled = !state.isImporting,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (state.isImporting) {
                        CircularProgressIndicator(
                            modifier = Modifier.width(18.dp).height(18.dp),
                            strokeWidth = 2.dp,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("正在写入…")
                    } else {
                        Text(
                            "确认导入（课程 ${preview.selectedCourseCount}/${preview.counts.courses} 门）",
                        )
                    }
                }
                OutlinedButton(
                    onClick = onDismiss,
                    enabled = !state.isImporting,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("取消，返回备份页")
                }
            }
        }
    }
}

@Composable
private fun PreviewSummaryCard(preview: BackupImportPreview) {
    val counts = preview.counts
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("将导入的数据", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SummaryStat("课程", "${counts.courses} 门", Modifier.weight(1f))
                SummaryStat("作息方案", "${counts.scheduleProfiles} 套", Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SummaryStat("学期", "${counts.semesters} 个", Modifier.weight(1f))
                SummaryStat(
                    label = "提醒规则",
                    value = "${counts.reminderRules} 条",
                    modifier = Modifier.weight(1f),
                    hint = "作业 ${counts.reminderTasks} · 课前 ${counts.courseReminders}",
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SummaryStat("备注", "${counts.homeworkNotes} 条", Modifier.weight(1f))
            }
            Text(
                "节次 ${counts.schedulePeriods} 条 · 课程时间段 ${counts.timeSlots} 条 · 重复课程 ${preview.duplicateCount} 门",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SummaryStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            if (hint != null) {
                Text(hint, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun BackupCourseCard(
    course: BackupCoursePreview,
    onResolutionChange: (DuplicateResolution) -> Unit,
) {
    val duplicate = course.duplicate
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = course.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val teacherRoom = listOfNotNull(
                        course.teacher?.takeIf { it.isNotBlank() }?.let { "教师 $it" },
                        course.location?.takeIf { it.isNotBlank() }?.let { "教室 $it" } ?: "教室未填",
                    ).joinToString(" · ")
                    Text(
                        teacherRoom,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                StatusTag(
                    text = if (duplicate != null) "已存在" else "新增",
                    containerColor = if (duplicate != null) {
                        WarningContainer
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    contentColor = if (duplicate != null) {
                        WarningContent
                    } else {
                        MaterialTheme.colorScheme.onPrimary
                    },
                )
            }
            Text(
                course.slotsSummary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "${course.semesterName} · ${course.profileName}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (duplicate != null) {
                val existingInfo = listOfNotNull(
                    duplicate.existingTeacher?.takeIf { it.isNotBlank() }?.let { "教师 $it" },
                    duplicate.existingLocation?.takeIf { it.isNotBlank() }?.let { "教室 $it" },
                ).joinToString(" · ").ifBlank { "无教师/教室信息" }
                Text(
                    "已存在：${duplicate.existingName}（$existingInfo）",
                    style = MaterialTheme.typography.bodySmall,
                    color = WarningContent,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ResolutionChip(
                        label = "跳过",
                        selected = course.resolution == DuplicateResolution.SKIP,
                        onClick = { onResolutionChange(DuplicateResolution.SKIP) },
                    )
                    ResolutionChip(
                        label = "覆盖",
                        selected = course.resolution == DuplicateResolution.OVERWRITE,
                        onClick = { onResolutionChange(DuplicateResolution.OVERWRITE) },
                    )
                    ResolutionChip(
                        label = "保留两者",
                        selected = course.resolution == DuplicateResolution.KEEP_BOTH,
                        onClick = { onResolutionChange(DuplicateResolution.KEEP_BOTH) },
                    )
                }
            } else {
                Text(
                    "将新增到「${course.profileName}」",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun ResolutionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
    )
}

@Composable
private fun StatusTag(
    text: String,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = containerColor,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun OldPackageBanner() {
    var expanded by remember { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "从旧包升级？旧数据不会自动迁移",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
                if (expanded) {
                    Text(
                        "旧包 com.example.yifangtimetable 与当前「一方课表」使用独立数据库。升级后请先在旧版导出 JSON 备份，再回到本页选择该 JSON 导入；若旧版没有导出入口，则需要在当前应用重新录入或重新导入课表。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
            PillOutlinedButton(onClick = { expanded = !expanded }) {
                Text(if (expanded) "收起" else "查看")
            }
        }
    }
}

@Composable
private fun ExportResultCard(result: BackupExportResult) {
    val clipboard = LocalClipboardManager.current
    var uriExpanded by remember { mutableStateOf(false) }
    var copied by remember { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "上次导出 · ${formatSize(result.byteCount)}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    result.exportedAt,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                )
            }
            Text(
                result.fileName,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (uriExpanded) result.uri else "保存位置：点击展开查看",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                PillOutlinedButton(onClick = { uriExpanded = !uriExpanded }) {
                    Text(if (uriExpanded) "收起" else "展开")
                }
                PillOutlinedButton(onClick = {
                    runCatching { clipboard.setText(AnnotatedString(result.uri)) }
                    copied = true
                }) {
                    Text(if (copied) "已复制" else "复制")
                }
            }
        }
    }
}

private fun formatSize(bytes: Int): String = when {
    bytes >= 1024 * 1024 -> "%.1f MB".format(bytes / 1024.0 / 1024)
    bytes >= 1024 -> "%.1f KB".format(bytes / 1024.0)
    else -> "$bytes 字节"
}

@Composable
private fun ImportResultCard(result: BackupImportResult) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("上次导入结果", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Text(
                "课程：新增 ${result.coursesAdded} · 覆盖 ${result.coursesOverwritten} · 跳过 ${result.coursesSkipped}",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                "学期 ${result.semestersProcessed} 个 · 作息方案 ${result.profilesProcessed} 套 · 作业提醒新增 ${result.reminderTasksAdded} 条 · 课前提醒保存 ${result.courseRemindersSaved} 条",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun BackupHeader(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        PillOutlinedButton(onClick = onBack, contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp)) {
            Text("‹ 返回")
        }
        Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(
            subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun InfoBanner(
    title: String,
    body: String,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = containerColor),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
            )
            Text(body, style = MaterialTheme.typography.bodySmall, color = contentColor)
            if (actionText != null && onAction != null) {
                PillOutlinedButton(
                    onClick = onAction,
                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp),
                ) {
                    Text(actionText)
                }
            }
        }
    }
}