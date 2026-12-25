package com.yifang.timetable.feature.imports

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yifang.timetable.data.model.DuplicateResolution
import com.yifang.timetable.data.model.ImportPreview
import com.yifang.timetable.data.model.ImportedCourse
import com.yifang.timetable.data.model.WeekType
import com.yifang.timetable.data.model.buildImportWarnings
import com.yifang.timetable.data.repository.ScheduleProfileRepository
import com.yifang.timetable.data.repository.SemesterRepository
import com.yifang.timetable.data.repository.TimetableImportRepository
import com.yifang.timetable.feature.imports.model.CourseDraft
import com.yifang.timetable.feature.imports.model.ImportEvent
import com.yifang.timetable.feature.imports.model.ImportStage
import com.yifang.timetable.feature.imports.model.ImportUiState
import com.yifang.timetable.feature.imports.model.toDraft
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class ImportViewModel @Inject constructor(
    private val timetableImportRepository: TimetableImportRepository,
    private val semesterRepository: SemesterRepository,
    private val scheduleProfileRepository: ScheduleProfileRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ImportUiState())
    val uiState = _uiState.asStateFlow()

    private var parseJob: Job? = null
    private var activeProfileId: Long? = null

    fun onEvent(event: ImportEvent) {
        when (event) {
            is ImportEvent.ImageSelected -> parseImage(event.uri)
            is ImportEvent.FileSelected -> parseFile(event.uri)
            ImportEvent.ManualEntryClicked -> openManualEntry()
            is ImportEvent.EditCourseClicked -> editCourse(event.courseId)
            is ImportEvent.RemoveCourseClicked -> removeCourse(event.courseId)
            is ImportEvent.SetDuplicateResolutionClicked -> setDuplicateResolution(
                courseId = event.courseId,
                resolution = event.resolution,
            )
            is ImportEvent.SaveCourseClicked -> saveCourse(event.draft)
            ImportEvent.EditorDismissed -> _uiState.update {
                it.copy(editor = null, editorError = null)
            }
            ImportEvent.ConfirmImportClicked -> confirmImport()
            ImportEvent.ResetClicked -> reset()
            ImportEvent.ErrorDismissed -> _uiState.update { it.copy(errorMessage = null) }
        }
    }

    private fun parseImage(uri: String) {
        startParsing(label = "课表图片") {
            timetableImportRepository.parseImage(Uri.parse(uri))
        }
    }

    private fun parseFile(uri: String) {
        startParsing(label = "课表文件") {
            timetableImportRepository.parseFile(Uri.parse(uri))
        }
    }

    private fun startParsing(
        label: String,
        block: suspend () -> ImportPreview,
    ) {
        parseJob?.cancel()
        parseJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    stage = ImportStage.PARSING,
                    sourceLabel = label,
                    preview = null,
                    editor = null,
                    editorError = null,
                    errorMessage = null,
                )
            }
            try {
                val preview = block()
                val profileId = loadActiveProfileId()
                activeProfileId = profileId
                val markedCourses = timetableImportRepository.markDuplicates(profileId, preview.courses)
                val normalized = preview.copy(
                    courses = markedCourses,
                    warnings = buildImportWarnings(markedCourses),
                )
                _uiState.update {
                    it.copy(
                        stage = ImportStage.PREVIEW,
                        sourceLabel = normalized.sourceName,
                        preview = normalized,
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                _uiState.update {
                    it.copy(
                        stage = ImportStage.SOURCE,
                        errorMessage = error.message ?: "解析失败，请稍后重试",
                    )
                }
            }
        }
    }

    private fun openManualEntry() {
        _uiState.update {
            it.copy(
                editor = CourseDraft(),
                editorError = null,
                errorMessage = null,
            )
        }
    }

    private fun editCourse(courseId: String) {
        val course = _uiState.value.preview?.courses?.firstOrNull { it.id == courseId } ?: return
        _uiState.update {
            it.copy(
                editor = course.toDraft(),
                editorError = null,
            )
        }
    }

    private fun removeCourse(courseId: String) {
        _uiState.update { state ->
            val preview = state.preview ?: return@update state
            val updatedCourses = preview.courses.filterNot { it.id == courseId }
            state.copy(
                preview = preview.copy(
                    courses = updatedCourses,
                    warnings = buildImportWarnings(updatedCourses),
                ),
            )
        }
    }

    private fun setDuplicateResolution(courseId: String, resolution: DuplicateResolution) {
        _uiState.update { state ->
            val preview = state.preview ?: return@update state
            val updatedCourses = preview.courses.map { course ->
                if (course.id == courseId && course.duplicate != null) {
                    course.copy(resolution = resolution)
                } else {
                    course
                }
            }
            state.copy(
                preview = preview.copy(
                    courses = updatedCourses,
                    warnings = buildImportWarnings(updatedCourses),
                ),
            )
        }
    }

    private fun saveCourse(draft: CourseDraft) {
        val name = draft.name.trim()
        val startPeriod = draft.startPeriod.trim().toIntOrNull()?.takeIf { it in 1..16 }
        val endPeriod = draft.endPeriod.trim().toIntOrNull()?.takeIf { it in 1..16 }
        val isCustomWeek = draft.weekType == WeekType.CUSTOM
        val rawCustomWeeks = draft.customWeeks.trim()
        val parsedCustomWeeks = when {
            !isCustomWeek || rawCustomWeeks.isBlank() -> null
            else -> parseCustomWeeks(rawCustomWeeks)
        }
        val startWeek = if (isCustomWeek) {
            parsedCustomWeeks?.minOrNull()
        } else {
            draft.startWeek.trim().toIntOrNull()?.takeIf { it in 1..30 }
        }
        val endWeek = if (isCustomWeek) {
            parsedCustomWeeks?.maxOrNull()
        } else {
            draft.endWeek.trim().toIntOrNull()?.takeIf { it in 1..30 }
        }

        val validationError = when {
            name.isBlank() -> "请输入课程名称"
            startPeriod == null || endPeriod == null -> "节次需填写 1-16 的整数"
            endPeriod < startPeriod -> "结束节次不能早于开始节次"
            isCustomWeek && rawCustomWeeks.isBlank() -> "请填写自定义周次（如 1,3,5）"
            isCustomWeek && parsedCustomWeeks == null -> "自定义周次格式错误，请用逗号分隔 1-30 的周次"
            !isCustomWeek && (startWeek == null || endWeek == null) -> "周次需填写 1-30 的整数"
            !isCustomWeek && endWeek!! < startWeek!! -> "结束周不能早于开始周"
            else -> null
        }
        if (validationError != null) {
            _uiState.update { it.copy(editorError = validationError) }
            return
        }

        val state = _uiState.value
        val existing = state.preview?.courses?.firstOrNull { it.id == draft.id }
        val imported = ImportedCourse(
            id = existing?.id ?: draft.id ?: "manual-${System.currentTimeMillis()}",
            name = name,
            teacher = draft.teacher.trim().takeIf { it.isNotBlank() },
            location = draft.location.trim().takeIf { it.isNotBlank() },
            dayOfWeek = draft.dayOfWeek.coerceIn(1, 7),
            startPeriod = startPeriod!!,
            endPeriod = endPeriod!!,
            startWeek = startWeek!!,
            endWeek = endWeek!!,
            weekType = draft.weekType,
            customWeeks = parsedCustomWeeks.orEmpty(),
            confidence = existing?.confidence ?: 1f,
            colorHex = existing?.colorHex ?: draft.colorHex,
            confirmedByUser = true,
            duplicate = existing?.duplicate,
            resolution = existing?.resolution ?: DuplicateResolution.SKIP,
        )

        val currentPreview = state.preview
        val updatedCourses = if (currentPreview == null) {
            listOf(imported)
        } else if (existing == null) {
            currentPreview.courses + imported
        } else {
            currentPreview.courses.map { if (it.id == existing.id) imported else it }
        }

        _uiState.update {
            it.copy(
                stage = ImportStage.PREVIEW,
                sourceLabel = currentPreview?.sourceName ?: "手动录入",
                preview = ImportPreview(
                    sourceName = currentPreview?.sourceName ?: "手动录入",
                    courses = updatedCourses,
                    warnings = buildImportWarnings(updatedCourses),
                ),
                editor = null,
                editorError = null,
                errorMessage = null,
            )
        }

        // 手动新增/修正课程后重新核对重复项；保留用户已选中的重复处理方式。
        viewModelScope.launch {
            try {
                val profileId = activeProfileId ?: loadActiveProfileId().also { activeProfileId = it }
                val markedCourses = timetableImportRepository.markDuplicates(profileId, updatedCourses)
                _uiState.update { current ->
                    val preview = current.preview ?: return@update current
                    if (preview.courses.map { it.id } != updatedCourses.map { it.id }) {
                        return@update current
                    }
                    current.copy(
                        preview = preview.copy(
                            courses = markedCourses,
                            warnings = buildImportWarnings(markedCourses),
                        ),
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                _uiState.update {
                    it.copy(errorMessage = error.message ?: "重复课程检查失败，请重试")
                }
            }
        }
    }

    private fun parseCustomWeeks(raw: String): List<Int>? {
        val tokens = raw
            .replace("第", "")
            .replace("周", "")
            .split(Regex("[,，;；、\\s]+"))
            .filter { it.isNotBlank() }
        if (tokens.isEmpty()) return null
        val weeks = mutableListOf<Int>()
        tokens.forEach { token ->
            val value = token.toIntOrNull() ?: return null
            if (value !in 1..30) return null
            weeks += value
        }
        return weeks.distinct().sorted()
    }

    private fun confirmImport() {
        val state = _uiState.value
        if (state.isSaving) return
        if (state.warnings.isNotEmpty()) {
            _uiState.update {
                it.copy(errorMessage = "仍有 ${it.warnings.size} 项待修正，修正后才能写入课表")
            }
            return
        }
        val preview = state.preview ?: return
        if (state.activeCourses.isEmpty()) {
            val message = if (state.duplicateCourses.isNotEmpty()) {
                "已跳过的重复课程不会写入，请选择至少一门待写入课程"
            } else {
                "预览中没有可写入的课程"
            }
            _uiState.update { it.copy(errorMessage = message) }
            return
        }

        _uiState.update { it.copy(isSaving = true, errorMessage = null) }
        viewModelScope.launch {
            try {
                val semester = semesterRepository.observeActive().first()
                    ?: error("未找到当前学期，请先完成基础设置")
                val profile = scheduleProfileRepository.observeActive(semester.id).first()
                    ?: error("当前学期没有可用的课表")
                val count = timetableImportRepository.write(profile.id, preview.courses)
                _uiState.update {
                    it.copy(
                        stage = ImportStage.SUCCESS,
                        isSaving = false,
                        savedCount = count,
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = error.message ?: "写入课表失败，请稍后重试",
                    )
                }
            }
        }
    }

    private suspend fun loadActiveProfileId(): Long? {
        val semester = semesterRepository.observeActive().first() ?: return null
        return scheduleProfileRepository.observeActive(semester.id).first()?.id
    }

    private fun reset() {
        parseJob?.cancel()
        parseJob = null
        activeProfileId = null
        _uiState.value = ImportUiState()
    }
}