package com.yifang.timetable.feature.imports.model

import com.yifang.timetable.data.model.DuplicateResolution

sealed interface ImportEvent {
    data class ImageSelected(val uri: String) : ImportEvent

    data class FileSelected(val uri: String) : ImportEvent

    data object ManualEntryClicked : ImportEvent

    data class EditCourseClicked(val courseId: String) : ImportEvent

    data class RemoveCourseClicked(val courseId: String) : ImportEvent

    data class SetDuplicateResolutionClicked(
        val courseId: String,
        val resolution: DuplicateResolution,
    ) : ImportEvent

    data class SaveCourseClicked(val draft: CourseDraft) : ImportEvent

    data object EditorDismissed : ImportEvent

    data object ConfirmImportClicked : ImportEvent

    data object ResetClicked : ImportEvent

    data object ErrorDismissed : ImportEvent
}