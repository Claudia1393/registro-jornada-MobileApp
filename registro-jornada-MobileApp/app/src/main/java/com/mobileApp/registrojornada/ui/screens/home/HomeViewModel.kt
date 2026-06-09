package com.mobileApp.registrojornada.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.mobileApp.registrojornada.JornadaApp
import com.mobileApp.registrojornada.data.local.JornadaEntity
import com.mobileApp.registrojornada.data.local.JornadaStatus
import com.mobileApp.registrojornada.data.local.Pause
import com.mobileApp.registrojornada.data.repository.JornadaRepository
import com.mobileApp.registrojornada.data.repository.TotalsResult
import com.mobileApp.registrojornada.util.DateTimeUtils
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class HomeUiState(
    val activeJornada: JornadaEntity? = null,
    val elapsedMillis: Long = 0L,
    val targetMillis: Long = 28_800_000L, // 8h default
    val monthlyTotals: TotalsResult = TotalsResult(0, 0),
    val weeklyTotals: TotalsResult = TotalsResult(0, 0),
    val isLoading: Boolean = true,
    val todayDeficit: Long = 0L,
    val todayExcess: Long = 0L
)

class HomeViewModel(
    private val repository: JornadaRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var tickerJob: Job? = null
    private val gson = Gson()

    init {
        viewModelScope.launch {
            // Auto-cerrar jornadas de días anteriores
            repository.autoClosePreviousDayJornadas()

            // Cargar objetivo por defecto
            val defaultTarget = repository.getDefaultTargetToday()
            _uiState.update { it.copy(targetMillis = defaultTarget) }

            // Observar jornada activa
            repository.getActiveJornada().collect { jornada ->
                _uiState.update { it.copy(activeJornada = jornada, isLoading = false) }

                if (jornada != null && jornada.status == JornadaStatus.ACTIVE) {
                    startTicker(jornada)
                } else {
                    stopTicker()
                }

                // Si hay jornada activa, actualizar elapsed
                if (jornada != null) {
                    updateElapsedTime(jornada)
                    calculateTodayDeficitExcess(jornada)
                } else {
                    _uiState.update { it.copy(elapsedMillis = 0L, todayDeficit = 0L, todayExcess = 0L) }
                }
            }
        }

        // Recargar totales periódicamente
        viewModelScope.launch {
            while (isActive) {
                refreshTotals()
                delay(30_000L) // cada 30s
            }
        }
    }

    fun startJornada() {
        viewModelScope.launch {
            val active = _uiState.value.activeJornada
            if (active != null && (active.status == JornadaStatus.ACTIVE || active.status == JornadaStatus.PAUSED)) {
                return@launch // Ya hay una activa
            }

            val target = _uiState.value.targetMillis
            val jornada = repository.startJornada(target)

            _uiState.update { it.copy(targetMillis = target) }
        }
    }

    fun pauseJornada() {
        viewModelScope.launch {
            val active = _uiState.value.activeJornada ?: return@launch
            if (active.status != JornadaStatus.ACTIVE) return@launch

            repository.pauseJornada(active)
            stopTicker()
        }
    }

    fun resumeJornada() {
        viewModelScope.launch {
            val active = _uiState.value.activeJornada ?: return@launch
            if (active.status != JornadaStatus.PAUSED) return@launch

            repository.resumeJornada(active)
        }
    }

    fun stopJornada() {
        viewModelScope.launch {
            val active = _uiState.value.activeJornada ?: return@launch
            repository.stopJornada(active)
            stopTicker()
            refreshTotals()
        }
    }

    fun updateTargetMillis(millis: Long) {
        _uiState.update { it.copy(targetMillis = millis) }
    }

    fun saveTargetMillis() {
        viewModelScope.launch {
            val active = _uiState.value.activeJornada ?: return@launch
            val updated = active.copy(targetMillis = _uiState.value.targetMillis)
            repository.updateJornada(updated)
        }
    }

    private suspend fun refreshTotals() {
        val now = System.currentTimeMillis()

        // Totales semanales (lunes → hoy)
        val weekStart = DateTimeUtils.currentWeekStartMillis()
        val weekTotals = repository.getTotalsForRange(weekStart, now)
        _uiState.update { it.copy(weeklyTotals = weekTotals) }

        // Totales mensuales
        val monthStart = DateTimeUtils.currentMonthStartMillis()
        val monthTotals = repository.getTotalsForRange(monthStart, now)
        _uiState.update { it.copy(monthlyTotals = monthTotals) }
    }

    private fun calculateTodayDeficitExcess(jornada: JornadaEntity) {
        if (jornada.endTimeMillis == null && jornada.status != JornadaStatus.AUTO_CLOSED) {
            // Jornada en curso → aún no hay déficit/exceso final
            _uiState.update { it.copy(todayDeficit = 0L, todayExcess = 0L) }
            return
        }

        val endTime = jornada.endTimeMillis ?: return
        val pausesList = parsePauses(jornada.pausesJson)
        val pausesMs = DateTimeUtils.calculatePausesTotalMillis(pausesList)
        val workedMs = DateTimeUtils.calculateWorkedMillis(jornada.startTimeMillis, endTime, pausesMs)
        val (deficit, excess) = DateTimeUtils.calculateDeficitExcess(workedMs, jornada.targetMillis)
        _uiState.update { it.copy(todayDeficit = deficit, todayExcess = excess) }
    }

    private fun startTicker(jornada: JornadaEntity) {
        tickerJob?.cancel()
        tickerJob = viewModelScope.launch {
            while (isActive) {
                updateElapsedTime(jornada)
                delay(1_000L)
            }
        }
    }

    private fun stopTicker() {
        tickerJob?.cancel()
        tickerJob = null
    }

    private fun updateElapsedTime(jornada: JornadaEntity) {
        val now = System.currentTimeMillis()
        val pausesList = parsePauses(jornada.pausesJson)
        val pausesMs = DateTimeUtils.calculatePausesTotalMillis(pausesList)

        val elapsed = when (jornada.status) {
            JornadaStatus.ACTIVE -> {
                (now - jornada.startTimeMillis) - pausesMs
            }
            JornadaStatus.PAUSED -> {
                // elapsed hasta el inicio de la pausa
                (pausesList.lastOrNull()?.startTimeMillis ?: now) - jornada.startTimeMillis -
                    DateTimeUtils.calculatePausesTotalMillis(pausesList.dropLast(1))
            }
            JornadaStatus.COMPLETED, JornadaStatus.AUTO_CLOSED -> {
                val end = jornada.endTimeMillis ?: now
                (end - jornada.startTimeMillis) - pausesMs
            }
        }

        _uiState.update { it.copy(elapsedMillis = maxOf(0L, elapsed)) }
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
            return HomeViewModel(repository) as T
        }
    }
}
