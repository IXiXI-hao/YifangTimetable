package com.yifang.timetable.feature.today.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.yifang.timetable.data.model.EpochDayUtils
import com.yifang.timetable.data.repository.HomeworkImageStore
import com.yifang.timetable.feature.today.TodayViewModel
import com.yifang.timetable.feature.today.model.NoteEditorState
import com.yifang.timetable.feature.today.model.RemindOption
import com.yifang.timetable.feature.today.model.dayOfWeekFromEpochDay
import com.yifang.timetable.feature.today.model.weekdayLabel
import com.yifang.timetable.ui.components.PillErrorOutlinedButton
import com.yifang.timetable.ui.components.PillOutlinedButton
import com.yifang.timetable.ui.components.PillTonalButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar

@Composable
fun NoteEditorDialog(viewModel: TodayViewModel) {
    val editor = viewModel.uiState.collectAsState().value.noteEditor ?: return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val captureFile = remember { mutableStateOf<File?>(null) }
    var cameraError by remember { mutableStateOf<String?>(null) }

    val pickLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            viewModel.imageStore.copyFromUri(uri)?.let { viewModel.addAddedImage(it) }
        }
    }

    val captureLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture(),
    ) { success ->
        val file = captureFile.value
        if (success && file != null) {
            viewModel.addAddedImage(file.name)
        } else {
            file?.let { viewModel.imageStore.delete(it.name) }
        }
        captureFile.value = null
    }

    fun launchCapture() {
        val file = viewModel.imageStore.newImageFile()
        captureFile.value = file
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        runCatching { captureLauncher.launch(uri) }.onFailure {
            viewModel.imageStore.delete(file.name)
            captureFile.value = null
            cameraError = "当前设备无法拍照"
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("删除该备注？") },
            text = { Text("删除后不再提醒，已有图片一并移除。") },
            confirmButton = {
                PillErrorOutlinedButton(onClick = {
                    showDeleteConfirm = false
                    viewModel.deleteNote()
                }) { Text("删除") }
            },
            dismissButton = {
                PillOutlinedButton(onClick = { showDeleteConfirm = false }) { Text("取消") }
            },
        )
        return
    }

    Dialog(
        onDismissRequest = { viewModel.closeNoteEditor() },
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
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = if (editor.noteId == null) "记一笔" else "编辑备注",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = editor.courseName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = listOf(editor.periodText, editor.timeRangeText)
                            .filter { it.isNotBlank() }.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "日期：${formatNoteDate(editor.noteDateEpochDay)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                OutlinedTextField(
                    value = editor.draftText,
                    onValueChange = viewModel::setDraftText,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("写作业内容、课堂要点或提醒自己的事项") },
                    minLines = 3,
                    maxLines = 6,
                )

                ImageRow(
                    editor = editor,
                    imageStore = viewModel.imageStore,
                    onRemove = viewModel::removeImage,
                    onPick = { pickLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    onCapture = ::launchCapture,
                )

                cameraError?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }

                ReminderSection(editor = editor, onSelect = viewModel::selectRemindOption, onCustomTime = viewModel::setCustomTimeText)

                editor.error?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (editor.noteId != null) {
                        PillErrorOutlinedButton(onClick = { showDeleteConfirm = true }) { Text("删除") }
                    }
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PillOutlinedButton(onClick = { viewModel.closeNoteEditor() }) { Text("取消") }
                        PillTonalButton(onClick = { viewModel.saveNote() }) { Text("保存") }
                    }
                }
            }
        }
    }
}

@Composable
private fun ImageRow(
    editor: NoteEditorState,
    imageStore: HomeworkImageStore,
    onRemove: (String) -> Unit,
    onPick: () -> Unit,
    onCapture: () -> Unit,
) {
    val images = editor.allImages
    val maxReached = images.size >= MAX_IMAGES
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        images.take(4).forEach { fileName ->
            Box {
                EditorThumbnail(fileName = fileName, imageStore = imageStore)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    PillOutlinedButton(
                        onClick = { onRemove(fileName) },
                        contentPadding = PaddingValues(0.dp),
                    ) { Text("×", style = MaterialTheme.typography.labelSmall) }
                }
            }
        }
        PillOutlinedButton(onClick = { if (!maxReached) onCapture() }, enabled = !maxReached) { Text("拍照") }
        PillOutlinedButton(onClick = { if (!maxReached) onPick() }, enabled = !maxReached) { Text("从相册选") }
    }
    if (maxReached) {
        Text("最多添加 4 张图片", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun EditorThumbnail(fileName: String, imageStore: HomeworkImageStore) {
    val bitmap by produceState<ImageBitmap?>(initialValue = null, fileName) {
        value = withContext(Dispatchers.IO) { imageStore.loadThumbnail(fileName) }
    }
    Box(
        modifier = Modifier
            .width(72.dp)
            .height(72.dp)
            .clip(RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(bitmap = bitmap!!, contentDescription = null, modifier = Modifier.width(72.dp).height(72.dp), contentScale = ContentScale.Crop)
        } else {
            Text("图片已不可用", style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun ReminderSection(
    editor: NoteEditorState,
    onSelect: (RemindOption) -> Unit,
    onCustomTime: (String) -> Unit,
) {
    val now = System.currentTimeMillis()
    val tonightAt = todayAt(20, 0)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("写作业提醒", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RemindOption.entries.forEach { option ->
                val enabled = when (option) {
                    RemindOption.TONIGHT_20 -> tonightAt > now
                    else -> true
                }
                FilterChip(
                    selected = editor.remindOption == option,
                    onClick = { onSelect(option) },
                    enabled = enabled,
                    label = { Text(option.label) },
                )
            }
        }
        if (editor.remindOption == RemindOption.CUSTOM) {
            OutlinedTextField(
                value = editor.customTimeText,
                onValueChange = onCustomTime,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("如 20:30") },
                singleLine = true,
            )
        }
    }
}

private fun formatNoteDate(epochDay: Long): String {
    val parts = EpochDayUtils.formatIsoDate(epochDay).split("-")
    val month = parts.getOrNull(1)?.toIntOrNull() ?: 0
    val day = parts.getOrNull(2)?.toIntOrNull() ?: 0
    val week = weekdayLabel(dayOfWeekFromEpochDay(epochDay))
    return "${month}月${day}日 $week"
}

private fun todayAt(hour: Int, minute: Int): Long {
    val calendar = Calendar.getInstance()
    calendar.set(Calendar.HOUR_OF_DAY, hour)
    calendar.set(Calendar.MINUTE, minute)
    calendar.set(Calendar.SECOND, 0)
    calendar.set(Calendar.MILLISECOND, 0)
    return calendar.timeInMillis
}

private const val MAX_IMAGES = 4
