package com.yifang.timetable.feature.settings.export

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yifang.timetable.data.model.DuplicateResolution
import com.yifang.timetable.data.payload.TodayCoursesPayloadCoordinator
import com.yifang.timetable.feature.reminder.scheduler.ReminderScheduler
import com.yifang.timetable.feature.settings.export.model.BackupEvent
import com.yifang.timetable.feature.settings.export.model.BackupImportDraft
import com.yifang.timetable.feature.settings.export.model.BackupImportResult
import com.yifang.timetable.feature.settings.export.model.BackupUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class BackupViewModel @Inject constructor(
    private val backupRepository: TimetableBackupRepository,
    private val reminderScheduler: ReminderScheduler,
    private val payloadCoordinator: TodayCoursesPayloadCoordinator,
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        BackupUiState(suggestedFileName = backupRepository.suggestFileName()),
    )
    val uiState: StateFlow<BackupUiState> = _uiState.asStateFlow()

    fun onEvent(event: BackupEvent) {
        when (event) {
            is BackupEvent.ExportUriSelected -> exportToUri(event.uri)
            is BackupEvent.ImportUriSelected -> prepareImport(event.uri)
            is BackupEvent.ResolutionChanged -> updateResolution(event.courseId, event.resolution)
            is BackupEvent.DuplicateCheckedChanged -> updateResetResolution(event.courseId, event.checked)
            BackupEvent.ConfirmImportClicked -> confirmImport()
            BackupEvent.PreviewDismissed -> _uiState.update {
                it.copy(draft = null, errorMessage = null)
            }

            BackupEvent.MessageDismissed -> _uiState.update { it.copy(message = null) }
            BackupEvent.ErrorDismissed -> _uiState.update { it.copy(errorMessage = null) }
        }
    }

    private fun exportToUri(uriText: String) {
        val state = _uiState.value
        if (state.isExporting) return
        _uiState.update { it.copy(isExporting = true, message = null, errorMessage = null) }
        viewModelScope.launch {
            try {
                val result = backupRepository.exportToUri(
                    uri = Uri.parse(uriText),
                    fileName = state.suggestedFileName,
                )
                _uiState.update {
                    it.copy(
                        isExporting = false,
                        exportResult = result,
                        suggestedFileName = backupRepository.suggestFileName(),
                        message = "导出成功：${result.fileName}（${result.byteCount} 字节）",
                    )
                }
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isExporting = false,
                        errorMessage = error.message ?: "导出失败，请重试",
                    )
                }
            }
        }
    }

    private fun prepareImport(uriText: String) {
        if (_uiState.value.isPreparingImport) return
        _uiState.update {
            it.copy(
                isPreparingImport = true,
                draft = null,
                importResult = null,
                message = null,
                errorMessage = null,
            )
        }
        viewModelScope.launch {
            try {
                val draft = backupRepository.prepareImport(Uri.parse(uriText))
                _uiState.update {
                    it.copy(
                        isPreparingImport = false,
                        draft = draft,
                        message = null,
                        errorMessage = null,
                    )
                }
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isPreparingImport = false,
                        draft = null,
                        errorMessage = error.message ?: "读取备份失败，请确认选择了有效 JSON 文件",
                    )
                }
            }
        }
    }

    private fun updateResolution(courseId: Long, resolution: DuplicateResolution) {
        _uiState.update { state ->
            val draft = state.draft ?: return@update state
            state.copy(
                draft = draft.withResolution(courseId, resolution),
                errorMessage = null,
            )
        }
    }

    private fun updateResetResolution(courseId: Long, checked: Boolean) {
        updateResolution(
            courseId = courseId,
            resolution = if (checked) DuplicateResolution.OVERWRITE else DuplicateResolution.SKIP,
        )
    }

    private fun confirmImport() {
        val state = _uiState.value
        val draft = state.draft ?: return
        if (state.isImporting) return
        val resolutions = draft.preview.courses.associate { course ->
            course.backupCourseId to course.resolution
        }
        _uiState.update { it.copy(isImporting = true, message = null, errorMessage = null) }
        viewModelScope.launch {
            try {
                val result = backupRepository.importBackup(draft.backup, resolutions)
                val reminderScheduleOk = runCatching { reminderScheduler.rescheduleAll() }.isSuccess
                runCatching { payloadCoordinator.refreshNow() }
                _uiState.update {
                    it.copy(
                        isImporting = false,
                        draft = null,
                        importResult = result,
                        message = buildImportMessage(result, reminderScheduleOk),
                    )
                }
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isImporting = false,
                        errorMessage = "导入失败：${error.message ?: "写入数据库时出错"}",
                    )
                }
            }
        }
    }

    private fun buildImportMessage(result: BackupImportResult, reminderScheduleOk: Boolean): String {
        val scheduleText = if (reminderScheduleOk) "提醒已重新调度" else "提醒调度将稍后重试"
        return "导入完成：新增课程 ${result.coursesAdded} 门，覆盖 ${result.coursesOverwritten} 门，" +
            "跳过 ${result.coursesSkipped} 门；学期 ${result.semestersProcessed} 个，作息方案 " +
            "${result.profilesProcessed} 套，提醒任务 ${result.reminderTasksAdded} 条。$scheduleText，Today / Reminder / Payload 已按 Flow 刷新。"
    }

    private fun BackupImportDraft.withResolution(
        courseId: Long,
        resolution: DuplicateResolution,
    ): BackupImportDraft {
        val updatedCourses = preview.courses.map { course ->
            if (course.backupCourseId == courseId && course.duplicate != null) {
                course.copy(resolution = resolution)
            } else {
                course
            }
        }
        return copy(preview = preview.copy(courses = updatedCourses))
    }
}