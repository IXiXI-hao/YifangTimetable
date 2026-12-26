package com.yifang.timetable.feature.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yifang.timetable.data.model.Course
import com.yifang.timetable.data.model.CurrentScheduleResolver
import com.yifang.timetable.data.model.HomeworkNote
import com.yifang.timetable.data.model.ScheduleProfileWithPeriods
import com.yifang.timetable.data.model.Semester
import com.yifang.timetable.data.model.TimeSlot
import com.yifang.timetable.data.repository.CourseRepository
import com.yifang.timetable.data.repository.HomeworkImageStore
import com.yifang.timetable.data.repository.HomeworkNoteRepository
import com.yifang.timetable.data.repository.ScheduleProfileRepository
import com.yifang.timetable.data.repository.SemesterArchiveCoordinator
import com.yifang.timetable.data.repository.SemesterRepository
import com.yifang.timetable.data.repository.TimeSlotRepository
import com.yifang.timetable.feature.reminder.scheduler.ReminderScheduler
import com.yifang.timetable.feature.today.model.CourseDetail
import com.yifang.timetable.feature.today.model.NoteEditorState
import com.yifang.timetable.feature.today.model.NowSnapshot
import com.yifang.timetable.feature.today.model.RemindOption
import com.yifang.timetable.feature.today.model.TodayEvent
import com.yifang.timetable.feature.today.model.TodayScheduleCalculator
import com.yifang.timetable.feature.today.model.TodayUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.Calendar
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.update

private data class ResolvedToday(
    val semester: Semester,
    val current: ScheduleProfileWithPeriods?,
    val matchedByDate: Boolean,
)

private data class TodayDataSnapshot(
    val semester: Semester?,
    val current: ScheduleProfileWithPeriods?,
    val matchedByDate: Boolean,
    val courses: List<Course>,
    val slots: List<TimeSlot>,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TodayViewModel @Inject constructor(
    private val semesterRepository: SemesterRepository,
    private val scheduleProfileRepository: ScheduleProfileRepository,
    private val courseRepository: CourseRepository,
    private val timeSlotRepository: TimeSlotRepository,
    private val currentScheduleResolver: CurrentScheduleResolver,
    private val archiveCoordinator: SemesterArchiveCoordinator,
    private val homeworkNoteRepository: HomeworkNoteRepository,
    val imageStore: HomeworkImageStore,
    private val reminderScheduler: ReminderScheduler,
) : ViewModel() {
    private val nowFlow = MutableStateFlow(NowSnapshot.now())
    private val selectedDetailFlow = MutableStateFlow<CourseDetail?>(null)
    private val noteEditorFlow = MutableStateFlow<NoteEditorState?>(null)
    private val messageFlow = MutableStateFlow<String?>(null)

    private val timetableFlow: Flow<TodayDataSnapshot> = combine(
        semesterRepository.observeActive(),
        nowFlow.map { it.epochDay }.distinctUntilChanged(),
    ) { semester, todayEpochDay ->
        semester to todayEpochDay
    }.flatMapLatest { (semester, todayEpochDay) ->
        if (semester == null) {
            flowOf(
                TodayDataSnapshot(
                    semester = null,
                    current = null,
                    matchedByDate = false,
                    courses = emptyList(),
                    slots = emptyList(),
                ),
            )
        } else {
            scheduleProfileRepository.observeBySemesterWithPeriods(semester.id)
                .map { profiles ->
                    val resolved = currentScheduleResolver.resolve(
                        profiles = profiles.map { it.profile },
                        todayEpochDay = todayEpochDay,
                    )
                    val current = resolved?.let { resolution ->
                        profiles.firstOrNull { it.profile.id == resolution.profile.id }
                    }
                    ResolvedToday(
                        semester = semester,
                        current = current,
                        matchedByDate = resolved?.matchedByDate ?: false,
                    )
                }
                .flatMapLatest { resolved ->
                    val profileId = resolved.current?.profile?.id
                    if (profileId == null) {
                        flowOf(
                            TodayDataSnapshot(
                                semester = resolved.semester,
                                current = null,
                                matchedByDate = false,
                                courses = emptyList(),
                                slots = emptyList(),
                            ),
                        )
                    } else {
                        combine(
                            courseRepository.observeByProfile(profileId),
                            timeSlotRepository.observeByProfile(profileId),
                        ) { courses, slots ->
                            TodayDataSnapshot(
                                semester = resolved.semester,
                                current = resolved.current,
                                matchedByDate = resolved.matchedByDate,
                                courses = courses,
                                slots = slots,
                            )
                        }
                    }
                }
        }
    }

    private val notesFlow: Flow<List<HomeworkNote>> =
        nowFlow.map { it.epochDay }.distinctUntilChanged().flatMapLatest { epochDay ->
            homeworkNoteRepository.observeByDate(epochDay)
        }

    private val baseStateFlow: Flow<TodayUiState> = combine(
        timetableFlow,
        nowFlow,
        selectedDetailFlow,
    ) { data, now, selectedDetail ->
        TodayScheduleCalculator.calculate(
            semester = data.semester,
            current = data.current,
            matchedByDate = data.matchedByDate,
            courses = data.courses,
            slots = data.slots,
            now = now,
        ).copy(selectedDetail = selectedDetail)
    }

    val uiState: StateFlow<TodayUiState> = combine(
        baseStateFlow,
        notesFlow,
        noteEditorFlow,
        messageFlow,
    ) { base, notes, editor, message ->
        base.copy(
            todayNotes = notes,
            noteEditor = editor,
            message = message,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TodayUiState(),
    )

    init {
        viewModelScope.launch {
            while (isActive) {
                delay(REFRESH_INTERVAL_MS)
                refreshNow()
            }
        }
    }

    fun onEvent(event: TodayEvent) {
        when (event) {
            is TodayEvent.CourseClicked -> {
                selectedDetailFlow.value = event.detail
            }

            TodayEvent.DismissDetail -> {
                selectedDetailFlow.value = null
            }

            TodayEvent.RefreshNow -> refreshNow()

            is TodayEvent.NoteEntryClicked -> openNoteEditor(event.detail)

            is TodayEvent.NoteOpened -> openNoteEditorForNote(event.note)

            TodayEvent.NoteEditorClosed -> closeNoteEditor()

            TodayEvent.MessageConsumed -> messageFlow.value = null
        }
    }

    fun ensureArchived() {
        viewModelScope.launch {
            archiveCoordinator.ensureArchived(nowFlow.value.epochDay)
        }
    }

    fun openNoteEditor(detail: CourseDetail) {
        noteEditorFlow.value = NoteEditorState(
            noteId = null,
            courseId = detail.courseId,
            courseName = detail.courseName,
            periodText = detail.periodText,
            timeRangeText = detail.timeRangeText,
            noteDateEpochDay = nowFlow.value.epochDay,
        )
    }

    fun openNoteEditorForNote(note: HomeworkNote) {
        val nowMillis = System.currentTimeMillis()
        val originalRemind = note.remindAtEpochMillis
        val remindValid = originalRemind != null && originalRemind > nowMillis
        noteEditorFlow.value = NoteEditorState(
            noteId = note.id,
            courseId = note.courseId,
            courseName = note.courseName,
            periodText = "",
            timeRangeText = "",
            noteDateEpochDay = note.noteDateEpochDay,
            draftText = note.content.orEmpty(),
            keptImages = note.imageList(),
            remindOption = if (remindValid) RemindOption.CUSTOM else RemindOption.NONE,
            customTimeText = if (remindValid) formatHhmm(originalRemind!!) else "",
            remindAtMillis = if (remindValid) originalRemind else null,
        )
    }

    fun setDraftText(text: String) {
        noteEditorFlow.update { current -> current?.copy(draftText = text, error = null) }
    }

    fun addAddedImage(fileName: String) {
        noteEditorFlow.update { current ->
            if (current == null) return@update current
            if (current.allImages.size >= MAX_IMAGES) {
                return@update current.copy(error = "最多添加 4 张图片")
            }
            current.copy(addedImages = current.addedImages + fileName, error = null)
        }
    }

    fun removeImage(fileName: String) {
        noteEditorFlow.update { current ->
            if (current == null) return@update current
            when {
                current.keptImages.contains(fileName) -> current.copy(
                    keptImages = current.keptImages - fileName,
                    removedImages = current.removedImages + fileName,
                )
                current.addedImages.contains(fileName) -> {
                    imageStore.delete(fileName)
                    current.copy(addedImages = current.addedImages - fileName)
                }
                else -> current
            }
        }
    }

    fun selectRemindOption(option: RemindOption) {
        val nowMillis = System.currentTimeMillis()
        val remindAt = when (option) {
            RemindOption.NONE -> null
            RemindOption.MIN_10 -> nowMillis + 10 * 60_000L
            RemindOption.MIN_30 -> nowMillis + 30 * 60_000L
            RemindOption.HOUR_1 -> nowMillis + 60 * 60_000L
            RemindOption.TONIGHT_20 -> todayAt(20, 0)
            RemindOption.CUSTOM -> noteEditorFlow.value?.remindAtMillis
        }
        noteEditorFlow.update { current ->
            current?.copy(remindOption = option, remindAtMillis = remindAt, error = null)
        }
    }

    fun setCustomTimeText(text: String) {
        val millis = parseTodayHhmm(text)
        noteEditorFlow.update { current ->
            if (current == null) return@update current
            when {
                text.isBlank() -> current.copy(customTimeText = text, remindOption = RemindOption.CUSTOM, remindAtMillis = null, error = null)
                millis == null -> current.copy(customTimeText = text, remindOption = RemindOption.CUSTOM, remindAtMillis = null, error = "请按 HH:mm 格式输入时间")
                millis <= System.currentTimeMillis() -> current.copy(customTimeText = text, remindOption = RemindOption.CUSTOM, remindAtMillis = null, error = "该时间已过，请选择其他时间")
                else -> current.copy(customTimeText = text, remindOption = RemindOption.CUSTOM, remindAtMillis = millis, error = null)
            }
        }
    }

    fun saveNote() {
        val editor = noteEditorFlow.value ?: return
        val text = editor.draftText.trim()
        val images = editor.allImages
        if (text.isEmpty() && images.isEmpty()) {
            noteEditorFlow.update { it?.copy(error = "文字和图片至少填一项") }
            return
        }
        val nowMillis = System.currentTimeMillis()
        var remindAt = editor.remindAtMillis
        if (editor.remindOption == RemindOption.CUSTOM) {
            val parsed = parseTodayHhmm(editor.customTimeText)
            when {
                parsed == null -> {
                    noteEditorFlow.update { it?.copy(error = "请按 HH:mm 格式输入时间") }
                    return
                }
                parsed <= nowMillis -> {
                    noteEditorFlow.update { it?.copy(error = "该时间已过，请选择其他时间") }
                    return
                }
                else -> remindAt = parsed
            }
        }
        if (remindAt != null && remindAt <= nowMillis) {
            noteEditorFlow.update { it?.copy(error = "该时间已过，请选择其他时间") }
            return
        }
        viewModelScope.launch {
            val existing = editor.noteId?.let { homeworkNoteRepository.getById(it) }
            val now = System.currentTimeMillis()
            val note = HomeworkNote(
                id = editor.noteId ?: 0,
                courseId = editor.courseId,
                courseName = editor.courseName,
                noteDateEpochDay = editor.noteDateEpochDay,
                content = text.ifBlank { null },
                imagePaths = HomeworkNote.encodeImagePaths(images),
                remindAtEpochMillis = remindAt,
                createdAtMillis = existing?.createdAtMillis ?: now,
                updatedAtMillis = now,
            )
            val saved = runCatching { homeworkNoteRepository.save(note) }
            if (saved.isFailure) {
                noteEditorFlow.update { it?.copy(error = "保存失败，请稍后重试") }
                return@launch
            }
            editor.removedImages.forEach { imageStore.delete(it) }
            noteEditorFlow.value = null
            messageFlow.value = if (remindAt != null) "已记下，到点提醒你" else "已记下"
            runCatching { reminderScheduler.rescheduleAll() }
        }
    }

    fun deleteNote() {
        val editor = noteEditorFlow.value ?: return
        val id = editor.noteId ?: return
        viewModelScope.launch {
            homeworkNoteRepository.getById(id)?.imageList()?.forEach { imageStore.delete(it) }
            homeworkNoteRepository.deleteById(id)
            noteEditorFlow.value = null
            messageFlow.value = "已删除"
            runCatching { reminderScheduler.rescheduleAll() }
        }
    }

    fun closeNoteEditor() {
        val editor = noteEditorFlow.value ?: return
        editor.addedImages.forEach { imageStore.delete(it) }
        noteEditorFlow.value = null
    }

    private fun refreshNow() {
        nowFlow.value = NowSnapshot.now()
    }

    private fun todayAt(hour: Int, minute: Int): Long {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, hour)
        calendar.set(Calendar.MINUTE, minute)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }

    private fun formatHhmm(millis: Long): String {
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        return String.format(java.util.Locale.ROOT, "%02d:%02d", cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
    }

    private fun parseTodayHhmm(text: String): Long? {
        val match = Regex("^([01]?\\d|2[0-3]):([0-5]\\d)$").matchEntire(text.trim()) ?: return null
        val hour = match.groupValues[1].toIntOrNull() ?: return null
        val minute = match.groupValues[2].toIntOrNull() ?: return null
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, hour)
        calendar.set(Calendar.MINUTE, minute)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }

    private companion object {
        const val REFRESH_INTERVAL_MS = 20_000L
        const val MAX_IMAGES = 4
    }
}
