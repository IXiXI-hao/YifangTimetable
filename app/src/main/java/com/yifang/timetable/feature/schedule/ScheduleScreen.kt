package com.yifang.timetable.feature.schedule

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.yifang.timetable.feature.schedule.components.ScheduleItemEditorDialog
import com.yifang.timetable.feature.schedule.components.ScheduleWeekGrid
import com.yifang.timetable.feature.schedule.model.ScheduleEvent
import com.yifang.timetable.feature.schedule.model.ScheduleUiState
import com.yifang.timetable.feature.today.model.TodayScreenPhase
import com.yifang.timetable.ui.components.PillOutlinedButton
import com.yifang.timetable.ui.components.PillTonalButton

@Composable
fun ScheduleScreen(
    onImportClick: () -> Unit = {},
    onNewSemesterClick: () -> Unit = {},
    onOpenArchiveClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: ScheduleViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(state.phase, state.isManualOverride) {
        if (state.phase == TodayScreenPhase.FINISHED && !state.isManualOverride) {
            viewModel.ensureArchived()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        TopBar()

        state.message?.let { message ->
            MessageBar(
                message = message,
                onDismiss = { viewModel.onEvent(ScheduleEvent.MessageDismissed) },
            )
        }

        when {
            state.isLoading -> Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator() }

            state.phase == TodayScreenPhase.FINISHED && state.week.periods.isNotEmpty() -> ScheduleBody(
                state = state,
                onEvent = viewModel::onEvent,
                onImportClick = onImportClick,
                onNewSemesterClick = onNewSemesterClick,
                onOpenArchiveClick = onOpenArchiveClick,
                modifier = Modifier.weight(1f),
            )

            state.phase != TodayScreenPhase.ACTIVE -> PhasePlaceholder(
                state = state,
                onImportClick = onImportClick,
                modifier = Modifier.weight(1f),
            )

            else -> ScheduleBody(
                state = state,
                onEvent = viewModel::onEvent,
                onImportClick = onImportClick,
                onNewSemesterClick = onNewSemesterClick,
                onOpenArchiveClick = onOpenArchiveClick,
                modifier = Modifier.weight(1f),
            )
        }
    }

    state.editorDraft?.let { draft ->
        ScheduleItemEditorDialog(
            draft = draft,
            totalPeriods = state.week.periods.size.coerceAtLeast(1),
            existingBlocks = state.week.blocks.map { it.detail },
            onDraftChange = { viewModel.onEvent(ScheduleEvent.DraftChanged(it)) },
            onDismiss = { viewModel.onEvent(ScheduleEvent.EditorDismissed) },
            onSave = { viewModel.onEvent(ScheduleEvent.SaveClicked) },
            onDelete = { viewModel.onEvent(ScheduleEvent.DeleteClicked) },
        )
    }

    state.confirmDeleteCourseId?.let {
        AlertDialog(
            onDismissRequest = { viewModel.onEvent(ScheduleEvent.EditorDismissed) },
            title = { Text("删除该${if (state.editorDraft?.isEvent == true) "日程" else "课程"}？") },
            text = { Text("删除后将从今日、课表与提醒中移除，确定删除？") },
            confirmButton = {
                Button(
                    onClick = { viewModel.onEvent(ScheduleEvent.ConfirmDelete) },
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Text("删除")
                }
            },
            dismissButton = {
                PillOutlinedButton(
                    onClick = { viewModel.onEvent(ScheduleEvent.EditorDismissed) },
                ) {
                    Text("取消")
                }
            },
        )
    }
}

@Composable
private fun MessageBar(
    message: String,
    onDismiss: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 6.dp),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(message, modifier = Modifier.weight(1f))
            PillOutlinedButton(onClick = onDismiss, modifier = Modifier.height(36.dp)) {
                Text("知道了")
            }
        }
    }
}

@Composable
private fun TopBar() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = "课表",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun ScheduleBody(
    state: ScheduleUiState,
    onEvent: (ScheduleEvent) -> Unit,
    onImportClick: () -> Unit,
    onNewSemesterClick: () -> Unit,
    onOpenArchiveClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(top = 10.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (state.phase == TodayScreenPhase.FINISHED) {
            item {
                FinishedBanner(
                    onImportClick = onImportClick,
                    onNewSemesterClick = onNewSemesterClick,
                    onOpenArchiveClick = onOpenArchiveClick,
                )
            }
        }

        item {
            WeekNavRow(
                state = state,
                onPrevious = { onEvent(ScheduleEvent.PreviousWeek) },
                onNext = { onEvent(ScheduleEvent.NextWeek) },
                onBackToCurrent = { onEvent(ScheduleEvent.BackToCurrentWeek) },
            )
        }

        if (state.showGuide) {
            item {
                GuideCard(
                    onImportClick = onImportClick,
                    onDismiss = { onEvent(ScheduleEvent.GuideDismissed) },
                )
            }
        }

        item {
            ScheduleWeekGrid(
                week = state.week,
                onBlockClick = { detail ->
                    onEvent(ScheduleEvent.BlockClicked(detail.courseId, detail.slotId))
                },
                onCellTap = { day, period ->
                    onEvent(ScheduleEvent.CellTapped(day, period))
                },
                onSelectionEnd = { day, start, end ->
                    onEvent(ScheduleEvent.DraftForSelection(day, start, end))
                },
            )
        }

        item {
            Text(
                "点空白格添加，长按拖动可连续多节",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun FinishedBanner(
    onImportClick: () -> Unit,
    onNewSemesterClick: () -> Unit,
    onOpenArchiveClick: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                "本学期已经结束，可以好好休息啦",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
                "可以进行新学期导入啦",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PillTonalButton(onClick = onImportClick) {
                    Text("导入课表")
                }
                PillOutlinedButton(onClick = onNewSemesterClick) {
                    Text("新学期设置")
                }
                PillOutlinedButton(onClick = onOpenArchiveClick) {
                    Text("历往学期")
                }
            }
        }
    }
}

@Composable
private fun WeekNavRow(
    state: ScheduleUiState,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onBackToCurrent: () -> Unit,
) {
    val week = state.week
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PillOutlinedButton(
                onClick = onPrevious,
                enabled = week.canGoPrevious,
                modifier = Modifier.size(40.dp),
                contentPadding = PaddingValues(0.dp),
            ) {
                Text("‹", style = MaterialTheme.typography.titleLarge)
            }
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "${week.weekTitle} · ${week.parityLabel}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "${week.dateRangeText} · 共 ${state.totalWeeks} 周",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            PillOutlinedButton(
                onClick = onNext,
                enabled = week.canGoNext,
                modifier = Modifier.size(40.dp),
                contentPadding = PaddingValues(0.dp),
            ) {
                Text("›", style = MaterialTheme.typography.titleLarge)
            }
        }
        if (state.phase == TodayScreenPhase.ACTIVE && !week.isCurrentWeek) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                PillOutlinedButton(onClick = onBackToCurrent) {
                    Text("回到当前周")
                }
            }
        }
    }
}

@Composable
private fun GuideCard(
    onImportClick: () -> Unit,
    onDismiss: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("先导入一份课表", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "从图片、Excel / CSV 或手动录入，确认后写入当前学期。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "也可以直接点下方空白格添加，长按拖动可连续多节",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PillTonalButton(onClick = onImportClick) {
                    Text("导入课表")
                }
                PillOutlinedButton(onClick = onDismiss) {
                    Text("稍后再说")
                }
            }
        }
    }
}

@Composable
private fun PhasePlaceholder(
    state: ScheduleUiState,
    onImportClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = state.phaseTitle ?: "暂不可用",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = state.phaseDetail.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                if (state.showImportEntry) {
                    Text(
                        text = "新学期还没有课程，可以先导入一份课表，也可以直接点下方空白格添加。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    PillTonalButton(onClick = onImportClick) {
                        Text("导入课表")
                    }
                }
            }
        }
    }
}
