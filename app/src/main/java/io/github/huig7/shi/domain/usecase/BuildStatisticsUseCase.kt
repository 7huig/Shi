package io.github.huig7.shi.domain.usecase

import io.github.huig7.shi.data.repository.TimeLogRepository
import io.github.huig7.shi.domain.StatsWindow
import io.github.huig7.shi.domain.StatsWindows
import io.github.huig7.shi.domain.plan.CategoryHeatmapBuilder
import io.github.huig7.shi.util.DateTimeFormat
import java.time.ZoneId
import kotlinx.coroutines.flow.*

internal class BuildStatisticsUseCase(private val repository: TimeLogRepository) {
    private val clock = repository.clock
    fun comparison(window: StatsWindow, zone: ZoneId) =
        repository.range(StatsWindows.shift(window, -1, zone).startAt, window.endAt)

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val heatmaps = clock.map { now ->
        val zone = DateTimeFormat.zone()
        StatsWindows.dateOf(now, zone) to zone
    }.distinctUntilChanged().flatMapLatest { (today, zone) ->
        repository.categoryPlans.flatMapLatest { plans ->
            if (plans.none { it.heatmapEnabled }) flowOf(emptyList()) else {
                val start = today.minusDays(167).atStartOfDay(zone).toInstant().toEpochMilli()
                val end = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
                repository.range(start, end).flatMapLatest { events ->
                    val latest = events.maxOfOrNull { it.event.endAt } ?: 0L
                    val ticks = clock.map { it.coerceAtMost(latest) }.distinctUntilChanged()
                    combine(repository.categoryTree, ticks) { tree, until ->
                        CategoryHeatmapBuilder.build(events, tree, plans, today, zone, now = until)
                    }
                }
            }
        }
    }

}
