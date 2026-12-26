package com.yifang.timetable.feature.schedule.model

import com.yifang.timetable.data.model.WeekType
import com.yifang.timetable.feature.today.model.TodayScreenPhase
import com.yifang.timetable.feature.today.model.WeekViewState

enum class EditorItemType {
    COURSE,
    EVENT,
}

data class ScheduleEditorDraft(
    val editingCourseId: Long? = null,
    val editingSlotId: Long? = null,
    val itemType: EditorItemType = EditorItemType.COURSE,
    val name: String = "",
    val teacher: String = "",
    val location: String = "",
    val dayOfWeek: Int = 1,
    val startPeriod: Int = 1,
    val endPeriod: Int = 1,
    val weekType: WeekType = WeekType.ALL,
    val startWeek: Int = 1,
    val endWeek: Int = 1,
    val customWeeksText: String = "",
    val colorHex: String = DEFAULT_COLORS[0],
    val existingSlotCount: Int = 1,
    val error: String? = null,
) {
    val isEvent: Boolean get() = itemType == EditorItemType.EVENT

    companion object {
        val DEFAULT_COLORS = listOf(
            "#4F6BED",
            "#E07A5F",
            "#3D9970",
            "#9B5DE5",
            "#F4A261",
            "#2A9D8F",
        )
        const val EVENT_COLOR_HEX = "#94A3B8"
    }
}

data class ScheduleUiState(
    val isLoading: Boolean = true,
    val phase: TodayScreenPhase = TodayScreenPhase.LOADING,
    val phaseTitle: String? = null,
    val phaseDetail: String? = null,
    val profileName: String? = null,
    val totalWeeks: Int = 1,
    val currentWeek: Int? = null,
    val isManualOverride: Boolean = false,
    val week: WeekViewState = WeekViewState(),
    val showGuide: Boolean = false,
    val hasAnyItem: Boolean = false,
    val showImportEntry: Boolean = false,
    val editorDraft: ScheduleEditorDraft? = null,
    val confirmDeleteCourseId: Long? = null,
    val message: String? = null,
)

sealed interface ScheduleEvent {
    data object PreviousWeek : ScheduleEvent

    data object NextWeek : ScheduleEvent

    data object BackToCurrentWeek : ScheduleEvent

    data class CellTapped(val dayOfWeek: Int, val period: Int) : ScheduleEvent

    data class DraftForSelection(
        val dayOfWeek: Int,
        val startPeriod: Int,
        val endPeriod: Int,
    ) : ScheduleEvent

    data class BlockClicked(val courseId: Long, val slotId: Long) : ScheduleEvent

    data object EditorDismissed : ScheduleEvent

    data class DraftChanged(val draft: ScheduleEditorDraft) : ScheduleEvent

    data object SaveClicked : ScheduleEvent

    data object DeleteClicked : ScheduleEvent

    data object ConfirmDelete : ScheduleEvent

    data object GuideDismissed : ScheduleEvent

    data object MessageDismissed : ScheduleEvent
}
