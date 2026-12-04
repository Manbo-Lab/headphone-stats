package com.example.headphonestats.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.headphonestats.data.DailyUsage
import com.example.headphonestats.data.StatsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** 主界面状态 */
data class StatsUiState(
    val running: Boolean = false,
    val todayMs: Long = 0L,
    val todayBtMs: Long = 0L,
    val weekMs: Long = 0L,
    val totalMs: Long = 0L,
    val last7Days: List<DailyUsage> = emptyList(),
)

class StatsViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = StatsRepository(app)

    val uiState: StateFlow<StatsUiState> =
        combine(
            repo.isRunning,
            repo.observeToday(StatsRepository.todayString()),
            repo.observeRange(StatsRepository.weekStartString()),
        ) { running, today, week ->
            StatsUiState(
                running = running,
                todayMs = today?.durationMs ?: 0L,
                todayBtMs = today?.bluetoothMs ?: 0L,
                weekMs = week.sumOf { it.durationMs },
                totalMs = 0L, // 简化，如需总量再单独查询
                last7Days = week,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatsUiState())
}
