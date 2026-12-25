package com.yifang.timetable.feature.imports

import android.graphics.Color as AndroidColor
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.yifang.timetable.data.model.DuplicateResolution
import com.yifang.timetable.data.model.ImportWarning
import com.yifang.timetable.data.model.ImportedCourse
import com.yifang.timetable.data.model.LOW_CONFIDENCE_THRESHOLD
import com.yifang.timetable.data.model.WeekType
import com.yifang.timetable.feature.imports.components.CourseEditorDialog
import com.yifang.timetable.feature.imports.model.ImportEvent
import com.yifang.timetable.feature.imports.model.ImportStage
import com.yifang.timetable.feature.imports.model.ImportUiState

@Composable
fun ImportScreen(
    onBack: () -> Unit,
    viewModel: ImportViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        uri?.let { viewModel.onEvent(ImportEvent.ImageSelected(it.toString())) }
    }
    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        uri?.let { viewModel.onEvent(ImportEvent.FileSelected(it.toString())) }
    }

    val handleBack: () -> Unit = {
        if (state.stage == ImportStage.SUCCESS) {
            onBack()
        } else {
            viewModel.onEvent(ImportEvent.ResetClicked)
        }
    }

    BackHandler(enabled = state.editor == null && state.stage != ImportStage.SOURCE) {
        if (state.stage == ImportStage.SUCCESS) onBack() else handleBack()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        ImportTopBar(
            title = when (state.stage) {
                ImportStage.SOURCE -> "导入课表"
                ImportStage.PARSING -> "正在解析"
                ImportStage.PREVIEW -> "预览与修正"
                ImportStage.SUCCESS -> "导入完成"
            },
            onBack = if (state.stage == ImportStage.SOURCE || state.stage == ImportStage.SUCCESS) {
                onBack
            } else {
                handleBack
            },
            actionLabel = if (state.stage == ImportStage.PREVIEW && state.preview != null) "重新选择" else null,
            onAction = if (state.stage == ImportStage.PREVIEW) {
                { viewModel.onEvent(ImportEvent.ResetClicked) }
            } else {
                null
            },
        )

        when (state.stage) {
            ImportStage.SOURCE -> SourceContent(
                errorMessage = state.errorMessage,
                onPickImage = { imagePicker.launch(arrayOf("*/*")) },
                onPickFile = { filePicker.launch(arrayOf("*/*")) },
                onManualEntry = { viewModel.onEvent(ImportEvent.ManualEntryClicked) },
                onDismissError = { viewModel.onEvent(ImportEvent.ErrorDismissed) },
            )

            ImportStage.PARSING -> ParsingContent(sourceLabel = state.sourceLabel)

            ImportStage.PREVIEW -> PreviewContent(
                state = state,
                onEdit = { viewModel.onEvent(ImportEvent.EditCourseClicked(it)) },
                onRemove = { viewModel.onEvent(ImportEvent.RemoveCourseClicked(it)) },
                onResolutionChange = { courseId, resolution ->
                    viewModel.onEvent(
                        ImportEvent.SetDuplicateResolutionClicked(courseId, resolution),
                    )
                },
                onManualAdd = { viewModel.onEvent(ImportEvent.ManualEntryClicked) },
                onConfirm = { viewModel.onEvent(ImportEvent.ConfirmImportClicked) },
                onDismissError = { viewModel.onEvent(ImportEvent.ErrorDismissed) },
            )

            ImportStage.SUCCESS -> SuccessContent(
                savedCount = state.savedCount,
                onBackToSchedule = onBack,
                onImportMore = { viewModel.onEvent(ImportEvent.ResetClicked) },
            )
        }
    }

    val editor = state.editor
    if (editor != null) {
        CourseEditorDialog(
            draft = editor,
            errorMessage = state.editorError,
            onDismiss = { viewModel.onEvent(ImportEvent.EditorDismissed) },
            onSave = { viewModel.onEvent(ImportEvent.SaveCourseClicked(it)) },
        )
    }
}

@Composable
private fun ImportTopBar(
    title: String,
    onBack: () -> Unit,
    actionLabel: String?,
    onAction: (() -> Unit)?,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Text(
                text = "←",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .weight(1f)
                .padding(start = 4.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(actionLabel)
            }
        } else {
            Spacer(Modifier.width(12.dp))
        }
    }
}

@Composable
private fun SourceContent(
    errorMessage: String?,
    onPickImage: () -> Unit,
    onPickFile: () -> Unit,
    onManualEntry: () -> Unit,
    onDismissError: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(8.dp))
        Text(
            text = "把课表带进一方课表",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = "选择一种导入方式，解析结果会先进入预览，确认无误后再写入。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp),
        )

        if (errorMessage != null) {
            ErrorBanner(
                message = errorMessage,
                onDismiss = onDismissError,
                modifier = Modifier.padding(top = 14.dp),
            )
        }

        Spacer(Modifier.height(24.dp))
        ImportOptionCard(
            badge = "图",
            title = "选择课表图片",
            subtitle = "从相册选择截图或课表照片",
            onClick = onPickImage,
        )
        Spacer(Modifier.height(12.dp))
        ImportOptionCard(
            badge = "表",
            title = "选择 Excel / CSV 文件",
            subtitle = "读取表格文件中的课程列表",
            onClick = onPickFile,
        )
        Text(
            text = "如果看不到文件，请选择所有文件类型",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, top = 6.dp),
        )
        Spacer(Modifier.height(12.dp))
        ImportOptionCard(
            badge = "＋",
            title = "手动录入课程",
            subtitle = "直接填写课程信息并加入预览",
            onClick = onManualEntry,
        )

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp, bottom = 24.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Text(
                    text = "!",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "低置信度、教室为空、周次不明确的课程会标出警告，必须逐条修正后才能写入课表。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun ImportOptionCard(
    badge: String,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            Text(
                text = "›",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ParsingContent(sourceLabel: String?) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(52.dp),
            strokeWidth = 4.dp,
        )
        Text(
            text = "正在解析${sourceLabel ?: "课表"}…",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 20.dp),
        )
        Text(
            text = "解析完成后先进入预览，不会直接写入",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
private fun PreviewContent(
    state: ImportUiState,
    onEdit: (String) -> Unit,
    onRemove: (String) -> Unit,
    onResolutionChange: (String, DuplicateResolution) -> Unit,
    onManualAdd: () -> Unit,
    onConfirm: () -> Unit,
    onDismissError: () -> Unit,
) {
    val preview = state.preview
    val courses = preview?.courses.orEmpty()
    val warnings = state.warnings
    val activeCount = state.activeCourses.size
    val duplicateCount = state.duplicateCourses.size
    val skippedCount = state.skippedDuplicateCount

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = preview?.sourceName ?: "导入预览",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val summary = buildString {
                    append("${courses.size} 门课程")
                    if (duplicateCount > 0) append(" · $duplicateCount 门重复")
                    if (skippedCount > 0) append("（跳过 $skippedCount）")
                    append(
                        when {
                            activeCount == 0 -> " · 无待写入"
                            warnings.isEmpty() -> " · 全部已核对"
                            else -> " · ${warnings.size} 项待修正"
                        },
                    )
                }
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            val badgeText = when {
                activeCount == 0 -> "无待写入"
                warnings.isEmpty() -> "可写入"
                else -> "待修正 ${warnings.size}"
            }
            val badgeReady = activeCount > 0 && warnings.isEmpty()
            Surface(
                shape = RoundedCornerShape(50),
                color = if (badgeReady) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.errorContainer
                },
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (badgeReady) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onErrorContainer
                    },
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }

        if (state.errorMessage != null) {
            ErrorBanner(
                message = state.errorMessage,
                onDismiss = onDismissError,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (courses.isEmpty()) {
                item(key = "empty") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = "还没有课程",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "可以手动添加，或返回重新选择课表来源。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                            TextButton(
                                onClick = onManualAdd,
                                modifier = Modifier.padding(top = 4.dp),
                            ) {
                                Text("手动添加课程")
                            }
                        }
                    }
                }
            }
            items(courses, key = { it.id }) { course ->
                CoursePreviewCard(
                    course = course,
                    warnings = warnings.filter { it.courseId == course.id },
                    onEdit = { onEdit(course.id) },
                    onRemove = { onRemove(course.id) },
                    onResolutionChange = { onResolutionChange(course.id, it) },
                )
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Button(
                    onClick = onConfirm,
                    enabled = state.canConfirm,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    if (state.isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = LocalContentColor.current,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("正在写入…")
                    } else {
                        Text(
                            text = when {
                                courses.isEmpty() -> "请先添加课程"
                                activeCount == 0 -> "请选择要写入的重复课程"
                                warnings.isNotEmpty() -> "还有 ${warnings.size} 项待修正"
                                else -> "写入课表（$activeCount 门）"
                            },
                        )
                    }
                }
                val footerNote = when {
                    state.isSaving -> null
                    courses.isEmpty() -> null
                    activeCount == 0 -> "当前重复课程全部选择跳过，本次没有可写入的课程"
                    warnings.isNotEmpty() -> "逐条修正全部警告后才允许写入 Room"
                    skippedCount > 0 -> "已跳过 $skippedCount 门重复课程，其余 $activeCount 门将写入 Room"
                    else -> null
                }
                if (footerNote != null) {
                    Text(
                        text = footerNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CoursePreviewCard(
    course: ImportedCourse,
    warnings: List<ImportWarning>,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
    onResolutionChange: (DuplicateResolution) -> Unit,
) {
    val accent = remember(course.colorHex) { parseCourseColor(course.colorHex) }
    val duplicate = course.duplicate
    val isSkippedDuplicate = duplicate != null &&
        course.resolution == DuplicateResolution.SKIP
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
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(42.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(accent),
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 10.dp),
                ) {
                    Text(
                        text = course.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = course.teacher?.takeIf { it.isNotBlank() } ?: "教师未填写",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 1.dp),
                    )
                }
                if (duplicate != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                    ) {
                        Text(
                            text = "已存在",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                }
                ConfidenceBadge(course.confidence)
            }

            Spacer(Modifier.height(8.dp))
            val hasLocation = !course.location.isNullOrBlank()
            Text(
                text = "教室：${if (hasLocation) course.location else "未填写"}",
                style = MaterialTheme.typography.bodySmall,
                color = if (hasLocation) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.error
                },
            )
            Text(
                text = scheduleSummary(course),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
            )

            if (duplicate != null) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f),
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = course.resolution != DuplicateResolution.SKIP,
                                onCheckedChange = { checked ->
                                    onResolutionChange(
                                        if (checked) {
                                            DuplicateResolution.OVERWRITE
                                        } else {
                                            DuplicateResolution.SKIP
                                        },
                                    )
                                },
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "课表中已存在相同课程",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "原记录：教师 ${duplicate.existingTeacher ?: "未填写"} · 教室 ${duplicate.existingLocation ?: "未填写"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 2.dp),
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.padding(start = 4.dp, top = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                    }
                }
            }

            when {
                isSkippedDuplicate -> {
                    Row(
                        modifier = Modifier.padding(top = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "已选择跳过，本次不会写入课表",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                warnings.isEmpty() -> {
                    Row(
                        modifier = Modifier.padding(top = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "✓ 已核对，无待修正项",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                else -> {
                    Column(
                        modifier = Modifier.padding(top = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        warnings.forEach { warning ->
                            WarningRow(warning = warning, onFix = onEdit)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onEdit) {
                    Text("编辑此条")
                }
                TextButton(onClick = onRemove) {
                    Text("移除")
                }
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
private fun ConfidenceBadge(confidence: Float) {
    val low = confidence < LOW_CONFIDENCE_THRESHOLD
    Surface(
        shape = RoundedCornerShape(50),
        color = if (low) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.primaryContainer
        },
    ) {
        Text(
            text = "置信度 ${(confidence * 100).toInt()}%",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (low) {
                MaterialTheme.colorScheme.onErrorContainer
            } else {
                MaterialTheme.colorScheme.onPrimaryContainer
            },
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun WarningRow(
    warning: ImportWarning,
    onFix: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f),
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "!",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            Text(
                text = warning.message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp),
            )
            TextButton(
                onClick = onFix,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                ),
            ) {
                Text("修正")
            }
        }
    }
}

@Composable
private fun ErrorBanner(
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.errorContainer,
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                ),
            ) {
                Text("知道了")
            }
        }
    }
}

@Composable
private fun SuccessContent(
    savedCount: Int,
    onBackToSchedule: () -> Unit,
    onImportMore: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "✓",
                fontSize = 38.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
        Text(
            text = "课表已写入",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 22.dp),
        )
        Text(
            text = "已成功保存 $savedCount 门课程到当前学期，可返回「课表」查看。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp),
        )
        Button(
            onClick = onBackToSchedule,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 28.dp)
                .height(52.dp),
            shape = RoundedCornerShape(16.dp),
        ) {
            Text("返回课表")
        }
        TextButton(
            onClick = onImportMore,
            modifier = Modifier.padding(top = 4.dp),
        ) {
            Text("继续导入")
        }
    }
}

private fun scheduleSummary(course: ImportedCourse): String {
    val day = dayLabel(course.dayOfWeek)
    val periods = "第${course.startPeriod}-${course.endPeriod}节"
    val weeks = when {
        course.weekType == WeekType.CUSTOM && course.customWeeks.isNotEmpty() ->
            "第${course.customWeeks.distinct().sorted().joinToString(",")}周"
        course.startWeek <= 0 ||
            course.endWeek <= 0 ||
            course.endWeek < course.startWeek -> "周次不明确"
        course.startWeek == course.endWeek -> "第${course.startWeek}周"
        else -> "第${course.startWeek}-${course.endWeek}周"
    }
    return "$day $periods · $weeks · ${weekTypeLabel(course.weekType)}"
}

private fun dayLabel(dayOfWeek: Int): String {
    val labels = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")
    return labels.getOrElse(dayOfWeek - 1) { "周${dayOfWeek.coerceIn(1, 7)}" }
}

private fun weekTypeLabel(weekType: WeekType): String = when (weekType) {
    WeekType.ALL -> "每周"
    WeekType.ODD -> "单周"
    WeekType.EVEN -> "双周"
    WeekType.CUSTOM -> "自定义周次"
}

private fun parseCourseColor(hex: String): Color =
    runCatching { Color(AndroidColor.parseColor(hex)) }
        .getOrDefault(Color(0xFF4F6BED))