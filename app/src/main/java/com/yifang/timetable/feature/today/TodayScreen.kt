package com.yifang.timetable.feature.today

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.yifang.timetable.data.repository.HomeworkImageStore
import com.yifang.timetable.feature.today.components.CourseDetailDialog
import com.yifang.timetable.feature.today.components.NoteEditorDialog
import com.yifang.timetable.feature.today.components.NoteItemCard
import com.yifang.timetable.feature.today.components.TodayCourseCard
import com.yifang.timetable.feature.today.components.TodayEmptyCard
import com.yifang.timetable.feature.today.model.TodayCourseStatus
import com.yifang.timetable.feature.today.model.TodayEvent
import com.yifang.timetable.feature.today.model.TodayScreenPhase
import com.yifang.timetable.feature.today.model.TodayUiState
import com.yifang.timetable.ui.components.PillOutlinedButton

@Composable
fun TodayScreen(
    modifier: Modifier = Modifier,
    viewModel: TodayViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.onEvent(TodayEvent.RefreshNow)
    }

    LaunchedEffect(state.phase, state.semesterStatus?.isManualOverride) {
        if (state.phase == TodayScreenPhase.FINISHED && state.semesterStatus?.isManualOverride == false) {
            viewModel.ensureArchived()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        TodayHeader(state = state)

        state.message?.let { message ->
            MessageBanner(
                message = message,
                onDismiss = { viewModel.onEvent(TodayEvent.MessageConsumed) },
            )
        }

        when {
            state.isLoading -> TodayLoadingContent(modifier = Modifier.weight(1f))

            state.phase != TodayScreenPhase.ACTIVE -> TodayPhaseContent(
                state = state,
                modifier = Modifier.weight(1f),
            )

            else -> TodayAgendaList(
                state = state,
                imageStore = viewModel.imageStore,
                onEvent = viewModel::onEvent,
                modifier = Modifier.weight(1f),
            )
        }
    }

    state.selectedDetail?.let { detail ->
        CourseDetailDialog(
            detail = detail,
            onDismiss = { viewModel.onEvent(TodayEvent.DismissDetail) },
        )
    }

    if (state.noteEditor != null) {
        NoteEditorDialog(viewModel = viewModel)
    }
}

@Composable
private fun MessageBanner(message: String, onDismiss: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            PillOutlinedButton(onClick = onDismiss, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 3.dp)) {
                Text("知道了", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun TodayHeader(state: TodayUiState) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "今日",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            if (state.currentWeekText.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ) {
                    Text(
                        text = state.currentWeekText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = state.todayTitleText.ifBlank { "—" },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "现在 ${state.nowTimeText.ifBlank { "--:--" }}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TodayLoadingContent(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator()
    }
}

@Composable
private fun TodayPhaseContent(
    state: TodayUiState,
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
            }
        }
    }
}

@Composable
private fun TodayAgendaList(
    state: TodayUiState,
    imageStore: HomeworkImageStore,
    onEvent: (TodayEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (state.todayCourses.isEmpty()) {
            item(key = "today_empty") {
                TodayEmptyCard(state = state)
            }
        } else {
            item(key = "today_summary") {
                Text(
                    text = state.todayCoursesSummary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(
                items = state.todayCourses,
                key = { it.detail.slotId },
            ) { item ->
                val noteClick = if (item.status == TodayCourseStatus.ONGOING && !item.detail.isCustom) {
                    { onEvent(TodayEvent.NoteEntryClicked(item.detail)) }
                } else {
                    null
                }
                TodayCourseCard(
                    item = item,
                    onClick = noteClick ?: { onEvent(TodayEvent.CourseClicked(item.detail)) },
                    noteClick = noteClick,
                )
            }
        }

        if (state.todayNotes.isNotEmpty()) {
            item(key = "notes_header") {
                Text(
                    text = "今日作业 · 备注",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            items(
                items = state.todayNotes,
                key = { it.id },
            ) { note ->
                NoteItemCard(
                    note = note,
                    imageStore = imageStore,
                    onClick = { onEvent(TodayEvent.NoteOpened(note)) },
                )
            }
        }
    }
}
