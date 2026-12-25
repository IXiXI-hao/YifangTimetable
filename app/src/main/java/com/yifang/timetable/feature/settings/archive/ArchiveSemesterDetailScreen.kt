package com.yifang.timetable.feature.settings.archive

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.yifang.timetable.data.model.EpochDayUtils
import com.yifang.timetable.data.model.SchedulePeriodCategory
import com.yifang.timetable.feature.schedule.components.ScheduleWeekGrid
import com.yifang.timetable.feature.today.model.NowSnapshot
import com.yifang.timetable.feature.today.model.TodayScheduleCalculator
import com.yifang.timetable.feature.today.model.WeekViewState
import com.yifang.timetable.ui.components.PillOutlinedButton

@Composable
fun ArchiveSemesterDetailScreen(
    onBack: () -> Unit,
    viewModel: ArchiveSemesterDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val semester = state.semester

    var selectedWeek by rememberSaveable { mutableIntStateOf(1) }

    if (semester == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val regularPeriods = state.periods
        .filter { it.category == SchedulePeriodCategory.REGULAR && it.periodNumber != null }
        .sortedBy { it.periodNumber }
    val periodByNumber = regularPeriods.associateBy { it.periodNumber!! }
    val courseById = state.courses.associateBy { it.id }

    val finishedSelected = selectedWeek.coerceIn(1, semester.totalWeeks)
    val week: WeekViewState = remember(semester, finishedSelected, regularPeriods, state.courses, state.slots) {
        TodayScheduleCalculator.buildWeekView(
            semester = semester,
            currentWeek = -1,
            selectedWeek = finishedSelected,
            now = NowSnapshot.now(),
            periodByNumber = periodByNumber,
            regularPeriods = regularPeriods,
            slots = state.slots,
            courseById = courseById,
            ongoingIds = emptySet(),
            nextId = null,
        ).copy(isCurrentWeek = false, todayColumnDayOfWeek = null)
    }

    val endEpochDay = semester.startDateEpochDay + semester.totalWeeks * 7L - 1

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PillOutlinedButton(onClick = onBack) {
                Text("‹ 返回")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    semester.name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Surface(
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Text(
                        "历往学期 · 只读",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }

        Text(
            "${EpochDayUtils.formatIsoDate(semester.startDateEpochDay)} – " +
                "${EpochDayUtils.formatIsoDate(endEpochDay)} · 共 ${semester.totalWeeks} 周",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PillOutlinedButton(
                onClick = { selectedWeek = finishedSelected - 1 },
                enabled = finishedSelected > 1,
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
                    "${week.weekTitle} · ${week.parityLabel}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "${week.dateRangeText} · 共 ${semester.totalWeeks} 周",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            PillOutlinedButton(
                onClick = { selectedWeek = finishedSelected + 1 },
                enabled = finishedSelected < semester.totalWeeks,
                modifier = Modifier.size(40.dp),
                contentPadding = PaddingValues(0.dp),
            ) {
                Text("›", style = MaterialTheme.typography.titleLarge)
            }
        }

        Spacer(Modifier.height(10.dp))

        if (state.noProfile) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Text(
                    "这学期没有可显示的作息方案",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                item {
                    ScheduleWeekGrid(
                        week = week,
                        onBlockClick = {},
                        readOnly = true,
                    )
                }
            }
        }
    }
}
