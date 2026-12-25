package com.yifang.timetable.feature.settings.export.model

data class BackupUiState(
    val suggestedFileName: String = "",
    val isExporting: Boolean = false,
    val isPreparingImport: Boolean = false,
    val isImporting: Boolean = false,
    val draft: BackupImportDraft? = null,
    val exportResult: BackupExportResult? = null,
    val importResult: BackupImportResult? = null,
    val message: String? = null,
    val errorMessage: String? = null,
)

sealed interface BackupEvent {
    data class ExportUriSelected(val uri: String) : BackupEvent

    data class ImportUriSelected(val uri: String) : BackupEvent

    data class ResolutionChanged(
        val courseId: Long,
        val resolution: com.yifang.timetable.data.model.DuplicateResolution,
    ) : BackupEvent

    data class DuplicateCheckedChanged(
        val courseId: Long,
        val checked: Boolean,
    ) : BackupEvent

    data object ConfirmImportClicked : BackupEvent

    data object PreviewDismissed : BackupEvent

    data object MessageDismissed : BackupEvent

    data object ErrorDismissed : BackupEvent
}