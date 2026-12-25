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
import androidx.compose.material3.FilterChip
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
import com.yifang.timetable.feature.today.components.CourseDetailDialog
import com.yifang.timetable.feature.today.components.TodayCourseCard
import com.yifang.timetable.feature.today.components.TodayEmptyCard
import com.yifang.timetable.feature.today.components.TodayStatusBanner
import com.yifang.timetable.feature.today.components.WeekSelectorCard
import com.yifang.timetable.feature.today.components.WeekTimetableContent
import com.yifang.timetable.feature.today.model.TodayEvent
import com.yifang.timetable.feature.today.model.TodayScreenPhase
import com.yifang.timetable.feature.today.model.TodayTab
import com.yifang.timetable.feature.today.model.TodayUiState

@Composable
fun TodayScreen(
    modifier: Modifier = Modifier,
    viewModel: TodayViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.onEvent(TodayEvent.RefreshNow)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        TodayHeader(
            state = state,
            onEvent = viewModel::onEvent,
        )

        when {
            state.isLoading -> TodayLoadingContent(modifier = Modifier.weight(1f))

            state.phase != TodayScreenPhase.ACTIVE -> TodayPhaseContent(
                state = state,
                modifier = Modifier.weight(1f),
            )

            state.selectedTab == TodayTab.TODAY -> TodayAgendaTab(
                state = state,
                onEvent = viewModel::onEvent,
                modifier = Modifier.weight(1f),
            )

            else -> TodayWeekTab(
                state = state,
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
}

@Composable
private fun TodayHeader(
    state: TodayUiState,
    onEvent: (TodayEvent) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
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

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(TodayTab.TODAY, TodayTab.WEEK).forEach { tab ->
                FilterChip(
                    selected = state.selectedTab == tab,
                    onClick = { onEvent(TodayEvent.SelectTab(tab)) },
                    label = { Text(tab.title) },
                )
            }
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
                if (state.phase == TodayScreenPhase.NOT_STARTED || state.phase == TodayScreenPhase.FINISHED) {
                    Text(
                        text = "可在「设置 → 学期设置」中调整开学日期、总周数或手动周次。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun TodayAgendaTab(
    state: TodayUiState,
    onEvent: (TodayEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (state.todayCourses.isEmpty()) {
            item(key = "today_empty") {
                TodayEmptyCard(state = state)
            }
        } else {
            item(key = "today_banner") {
                TodayStatusBanner(state = state)
            }
            item(key = "today_header") {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "今日课程（${state.todayCourses.size} 节）",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = state.todayCoursesSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(
                items = state.todayCourses,
                key = { it.detail.slotId },
            ) { item ->
                TodayCourseCard(
                    item = item,
                    onClick = { onEvent(TodayEvent.CourseClicked(item.detail)) },
                )
            }
        }

        state.profileName?.let { profileName ->
            item(key = "today_profile_note") {
                Text(
                    text = "当前作息方案：$profileName · 课程起止时间由节次时间推算",
                    modifier = Modifier.padding(top = 2.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun TodayWeekTab(
    state: TodayUiState,
    onEvent: (TodayEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val week = state.weekView
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "week_selector") {
            WeekSelectorCard(
                week = week,
                onPrevious = { onEvent(TodayEvent.PreviousWeek) },
                onNext = { onEvent(TodayEvent.NextWeek) },
                onBackToCurrent = { onEvent(TodayEvent.BackToCurrentWeek) },
            )
        }
        item(key = "week_grid") {
            WeekTimetableContent(
                week = week,
                onCourseClick = { detail -> onEvent(TodayEvent.CourseClicked(detail)) },
            )
        }
        item(key = "week_note") {
            Text(
                text = "点击课程块查看详情 · 单双周按当前所选周次的奇偶过滤" +
                    state.profileName?.let { " · 作息方案：$it" }.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}