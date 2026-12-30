package com.example.dailyexercisetracker.presentation.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.dailyexercisetracker.R
import com.example.dailyexercisetracker.domain.model.StatsBar
import com.example.dailyexercisetracker.domain.model.StatsPeriod
import com.example.dailyexercisetracker.domain.model.WorkoutStats
import com.example.dailyexercisetracker.presentation.components.AppCard
import com.example.dailyexercisetracker.utils.formatDateRange
import com.example.dailyexercisetracker.utils.formatMonth
import com.example.dailyexercisetracker.utils.formatShortDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

private val PlotHeight = 180.dp

@Composable
fun StatsRoute(viewModel: StatsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    StatsContent(state, viewModel::onEvent)
}

@Composable
fun StatsContent(state: StatsUiState, onEvent: (StatsEvent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SegmentedSelector(
            options = StatsPeriod.entries,
            selected = state.period,
            label = { stringResource(it.labelRes) },
            onSelect = { onEvent(StatsEvent.PeriodSelected(it)) },
        )
        val stats = state.stats ?: return@Column
        AppCard {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PeriodHeader(stats, state.canGoToNext, onEvent)
                Text(
                    text = when {
                        state.selectedBar != null -> barDescription(stats.period, state.selectedBar)
                        stats.recordedDays == 0 -> stringResource(R.string.stats_empty)
                        else -> stringResource(R.string.stats_hint)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                BarChart(stats, state.selectedBar) { onEvent(StatsEvent.BarSelected(it.start)) }
            }
        }
        StatsSummary(stats)
    }
}

@Composable
private fun PeriodHeader(stats: WorkoutStats, canGoToNext: Boolean, onEvent: (StatsEvent) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { onEvent(StatsEvent.PeriodShifted(-1)) }) {
            Icon(painterResource(R.drawable.ic_chevron_left), stringResource(R.string.stats_previous))
        }
        Text(
            text = when (stats.period) {
                StatsPeriod.WEEK -> formatDateRange(stats.from, stats.to)
                StatsPeriod.MONTH -> formatMonth(YearMonth.from(stats.from))
                StatsPeriod.YEAR -> stats.from.year.toString()
            },
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = { onEvent(StatsEvent.PeriodShifted(1)) }, enabled = canGoToNext) {
            Icon(painterResource(R.drawable.ic_chevron_right), stringResource(R.string.stats_next))
        }
    }
}

@Composable
private fun BarChart(stats: WorkoutStats, selected: StatsBar?, onSelect: (StatsBar) -> Unit) {
    Row {
        AxisLabels()
        Box(Modifier.weight(1f).padding(start = 8.dp, top = 8.dp)) {
            Column(Modifier.height(PlotHeight), verticalArrangement = Arrangement.SpaceBetween) {
                repeat(3) { HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant) }
            }
            Row {
                stats.bars.forEach { bar ->
                    BarColumn(stats.period, bar, bar == selected) { onSelect(bar) }
                }
            }
        }
    }
}

/** Centres each label on its grid line. */
@Composable
private fun AxisLabels() {
    Column(
        // 16 dp taller than the plot, as each 16 dp label reaches 8 dp past its grid line.
        modifier = Modifier.height(PlotHeight + 16.dp).clearAndSetSemantics {},
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.End,
    ) {
        listOf(100, 50, 0).forEach {
            Box(Modifier.height(16.dp), contentAlignment = Alignment.CenterEnd) {
                AxisText(stringResource(R.string.percent, it))
            }
        }
    }
}

@Composable
private fun RowScope.BarColumn(
    period: StatsPeriod,
    bar: StatsBar,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val description = barDescription(period, bar)
    // The whole column is the touch target, so short bars are as easy to tap as tall ones.
    Column(
        Modifier
            .weight(1f)
            .selectable(selected = isSelected, onClick = onClick)
            .semantics { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .height(PlotHeight)
                .fillMaxWidth()
                .background(
                    if (isSelected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            if (bar.fraction != null) {
                Box(
                    Modifier
                        .padding(horizontal = 1.dp)
                        .widthIn(max = 24.dp)
                        .fillMaxWidth()
                        .fillMaxHeight(bar.fraction)
                        // Keeps a recorded 0% visible, unlike a day without a record.
                        .heightIn(min = 2.dp)
                        .background(
                            MaterialTheme.colorScheme.primary,
                            RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp),
                        ),
                )
            }
        }
        Box(Modifier.height(24.dp).clearAndSetSemantics {}, contentAlignment = Alignment.BottomCenter) {
            AxisText(barLabel(period, bar), Modifier.wrapContentWidth(unbounded = true))
        }
    }
}

@Composable
private fun AxisText(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        softWrap = false,
        modifier = modifier,
    )
}

/** Short text under a bar. A month only labels every seventh day, as 31 numbers do not fit. */
private fun barLabel(period: StatsPeriod, bar: StatsBar): String = when (period) {
    StatsPeriod.WEEK -> bar.start.dayOfWeek.getDisplayName(TextStyle.SHORT_STANDALONE, Locale.getDefault())
    StatsPeriod.MONTH -> bar.start.dayOfMonth.let { if (it % 7 == 1) it.toString() else "" }
    StatsPeriod.YEAR -> bar.start.month.getDisplayName(TextStyle.NARROW_STANDALONE, Locale.getDefault())
}

@Composable
private fun barDescription(period: StatsPeriod, bar: StatsBar): String {
    val isMonth = period == StatsPeriod.YEAR
    val date = if (isMonth) formatMonth(YearMonth.from(bar.start)) else formatShortDate(bar.start)
    val percentage = bar.percentage
    return when {
        percentage == null -> stringResource(R.string.calendar_day_empty, date)
        isMonth -> stringResource(R.string.stats_month_average, date, percentage)
        else -> stringResource(R.string.calendar_day_recorded, date, percentage)
    }
}

@Composable
private fun StatsSummary(stats: WorkoutStats) {
    AppCard {
        Row(Modifier.fillMaxWidth().padding(16.dp), Arrangement.spacedBy(12.dp)) {
            SummaryValue(
                stats.averagePercentage?.let { stringResource(R.string.percent, it) } ?: "–",
                stringResource(R.string.stats_average),
            )
            SummaryValue(stats.recordedDays.toString(), stringResource(R.string.stats_recorded_days))
            SummaryValue(stats.fullyCompletedDays.toString(), stringResource(R.string.stats_completed_days))
        }
    }
    Text(
        stringResource(R.string.stats_note),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun RowScope.SummaryValue(value: String, label: String) {
    Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
        Text(value, style = MaterialTheme.typography.titleLarge)
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private val StatsPeriod.labelRes: Int
    get() = when (this) {
        StatsPeriod.WEEK -> R.string.stats_week
        StatsPeriod.MONTH -> R.string.stats_month
        StatsPeriod.YEAR -> R.string.stats_year
    }
