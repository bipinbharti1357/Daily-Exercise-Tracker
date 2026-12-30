package com.example.dailyexercisetracker.presentation.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.dailyexercisetracker.R
import com.example.dailyexercisetracker.domain.model.DailyWorkout
import com.example.dailyexercisetracker.utils.formatFullDate
import com.example.dailyexercisetracker.utils.formatMonth
import com.example.dailyexercisetracker.utils.monthGrid
import java.time.LocalDate
import java.time.format.TextStyle
import java.time.temporal.WeekFields

private const val DAYS_IN_WEEK = 7
private const val FUTURE_DAY_ALPHA = 0.38f

@Composable
fun MonthCalendar(state: HistoryUiState, onEvent: (HistoryEvent) -> Unit, modifier: Modifier = Modifier) {
    val locale = LocalConfiguration.current.locales[0]
    val firstDay = remember(locale) { WeekFields.of(locale).firstDayOfWeek }
    val weeks = remember(state.month, firstDay) { monthGrid(state.month, firstDay) }

    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                formatMonth(state.month),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f).padding(start = 8.dp),
            )
            IconButton(onClick = { onEvent(HistoryEvent.MonthChanged(-1)) }) {
                Icon(painterResource(R.drawable.ic_chevron_left), stringResource(R.string.previous_month))
            }
            IconButton(
                onClick = { onEvent(HistoryEvent.MonthChanged(1)) },
                enabled = state.canGoToNextMonth,
            ) {
                Icon(painterResource(R.drawable.ic_chevron_right), stringResource(R.string.next_month))
            }
        }
        // Every day cell announces its full date, so the column headings are only visual.
        Row(Modifier.padding(vertical = 8.dp).clearAndSetSemantics {}) {
            repeat(DAYS_IN_WEEK) { offset ->
                Text(
                    firstDay.plus(offset.toLong()).getDisplayName(TextStyle.NARROW_STANDALONE, locale),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        weeks.forEach { week ->
            Row {
                week.forEach { date ->
                    Box(Modifier.weight(1f).height(48.dp), contentAlignment = Alignment.Center) {
                        if (date != null) {
                            DayCell(
                                date = date,
                                workout = state.workouts[date],
                                isSelected = date == state.selectedDate,
                                isToday = date == state.today,
                                enabled = date <= state.today,
                                onClick = { onEvent(HistoryEvent.DateSelected(date)) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    workout: DailyWorkout?,
    isSelected: Boolean,
    isToday: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val label = if (workout == null) {
        stringResource(R.string.calendar_day_empty, formatFullDate(date))
    } else {
        stringResource(R.string.calendar_day_recorded, formatFullDate(date), workout.percentage)
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(CircleShape)
            .selectable(selected = isSelected, enabled = enabled, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        if (workout != null) {
            CircularProgressIndicator(
                progress = { workout.fraction },
                modifier = Modifier.size(42.dp).clearAndSetSemantics {},
                strokeWidth = 3.dp,
                trackColor = colors.surfaceVariant,
                gapSize = 0.dp,
            )
        }
        Box(
            Modifier
                .size(32.dp)
                .background(if (isSelected) colors.primary else Color.Transparent, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                date.dayOfMonth.toString(),
                modifier = Modifier.clearAndSetSemantics {},
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isToday) FontWeight.Bold else null,
                color = when {
                    isSelected -> colors.onPrimary
                    !enabled -> colors.onSurface.copy(alpha = FUTURE_DAY_ALPHA)
                    isToday -> colors.primary
                    else -> colors.onSurface
                },
            )
        }
    }
}
