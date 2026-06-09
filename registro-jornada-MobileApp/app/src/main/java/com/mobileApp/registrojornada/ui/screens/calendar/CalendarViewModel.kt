package com.mobileApp.registrojornada.ui.screens.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.mobileApp.registrojornada.JornadaApp
import com.mobileApp.registrojornada.data.local.JornadaEntity
import com.mobileApp.registrojornada.data.local.JornadaStatus
import com.mobileApp.registrojornada.data.local.Pause
import com.mobileApp.registrojornada.data.repository.JornadaRepository
import com.mobileApp.registrojornada.util.DateTimeUtils
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

data class DayData(
    val date: LocalDate,
    val workedMillis: Long = 0L,
    val deficitMillis: Long = 0L,
    val excessMillis: Long = 0L,
    val isVacation: Boolean = false,
    val isWeekend: Boolean = false,
    val hasData: Boolean = false,
    val isCompleted: Boolean = false
)

data class CalendarUiState(
    val currentMonth: YearMonth = YearMonth.now(),
    val dayDataMap: Map<LocalDate, DayData> = emptyMap(),
    val isLoading: Boolean = true
)

class CalendarViewModel(
    private val repository: JornadaRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CalendarUiState())
    val uiState: StateFlow<CalendarUiState> = _uiState.asStateFlow()

    private val gson = Gson()

    init {
        loadMonth(YearMonth.now())
    }

    fun loadMonth(yearMonth: YearMonth) {
        _uiState.update { it.copy(currentMonth = yearMonth, isLoading = true) }

        viewModelScope.launch {
            val startDate = DateTimeUtils.monthStartMillis(yearMonth.atDay(1))
            val endDate = DateTimeUtils.monthEndMillis(yearMonth.atDay(1))

            val jornadas = repository.getJornadasByDateRangeOnce(startDate, endDate)

            val dayDataMap = mutableMapOf<LocalDate, DayData>()
            val today = LocalDate.now()

            // Inicializar todos los días del mes
            var day = yearMonth.atDay(1)
            val lastDay = yearMonth.atEndOfMonth()
            while (!day.isAfter(lastDay)) {
                val isWeekend = DateTimeUtils.isWeekend(day)
                dayDataMap[day] = DayData(
                    date = day,
                    isWeekend = isWeekend,
                    hasData = false,
                    isCompleted = false
                )
                day = day.plusDays(1)
            }

            // Procesar jornadas
            for (j in jornadas) {
                val date = DateTimeUtils.millisToLocalDate(j.startTimeMillis)
                if (j.endTimeMillis == null) continue
                if (j.status == JornadaStatus.ACTIVE || j.status == JornadaStatus.PAUSED) continue

                val pausesList = parsePauses(j.pausesJson)
                val pausesMs = DateTimeUtils.calculatePausesTotalMillis(pausesList)
                val workedMs = DateTimeUtils.calculateWorkedMillis(
                    j.startTimeMillis, j.endTimeMillis, pausesMs
                )

                val existing = dayDataMap[date] ?: DayData(date = date)
                val isWeekend = DateTimeUtils.isWeekend(date)

                val (deficit, excess) = if (j.isVacation || isWeekend) {
                    // Vacaciones/finde: si se trabajó, todo es exceso
                    if (workedMs > 0) Pair(0L, workedMs) else Pair(0L, 0L)
                } else {
                    DateTimeUtils.calculateDeficitExcess(workedMs, j.targetMillis)
                }

                dayDataMap[date] = DayData(
                    date = date,
                    workedMillis = workedMs,
                    deficitMillis = deficit,
                    excessMillis = excess,
                    isVacation = j.isVacation,
                    isWeekend = isWeekend,
                    hasData = true,
                    isCompleted = true
                )
            }

            _uiState.update {
                it.copy(dayDataMap = dayDataMap, isLoading = false)
            }
        }
    }

    fun toggleVacation(date: LocalDate) {
        viewModelScope.launch {
            val currentTarget = repository.getDefaultTargetToday()
            repository.toggleVacation(date, currentTarget)
            loadMonth(_uiState.value.currentMonth)
        }
    }

    fun goToPreviousMonth() {
        val newMonth = _uiState.value.currentMonth.minusMonths(1)
        loadMonth(newMonth)
    }

    fun goToNextMonth() {
        val newMonth = _uiState.value.currentMonth.plusMonths(1)
        loadMonth(newMonth)
    }

    private fun parsePauses(json: String): List<Pause> {
        val type = object : TypeToken<List<Pause>>() {}.type
        return gson.fromJson(json, type) ?: emptyList()
    }

    class Factory : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val app = JornadaApp.instance
            val repository = JornadaRepository(app.database.jornadaDao())
            return CalendarViewModel(repository) as T
        }
    }
}
