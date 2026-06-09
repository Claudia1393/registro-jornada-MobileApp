package com.mobileApp.registrojornada.ui.screens.history

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.mobileApp.registrojornada.JornadaApp
import com.mobileApp.registrojornada.data.local.JornadaEntity
import com.mobileApp.registrojornada.data.local.Pause
import com.mobileApp.registrojornada.data.repository.JornadaRepository
import com.mobileApp.registrojornada.util.CsvExporter
import com.mobileApp.registrojornada.util.DateTimeUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class EditJornadaState(
    val jornada: JornadaEntity? = null,
    val editStartMillis: Long = 0L,
    val editEndMillis: Long = 0L,
    val editTargetMillis: Long = 28_800_000L,
    val editPauses: List<Pause> = emptyList(),
    val editIsVacation: Boolean = false
)

data class ExportState(
    val showDateRangePicker: Boolean = false,
    val startDate: LocalDate = LocalDate.now().minusMonths(1),
    val endDate: LocalDate = LocalDate.now(),
    val isExporting: Boolean = false
)

data class HistoryUiState(
    val jornadas: List<JornadaEntity> = emptyList(),
    val isLoading: Boolean = true,
    val editState: EditJornadaState = EditJornadaState(),
    val exportState: ExportState = ExportState()
)

class HistoryViewModel(
    private val repository: JornadaRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(HistoryUiState())
    val uiState: StateFlow<HistoryUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.allJornadas.collect { jornadas ->
                _uiState.update { it.copy(jornadas = jornadas, isLoading = false) }
            }
        }
    }

    // ===== Edición =====

    fun openEditDialog(jornada: JornadaEntity) {
        val pauses = parsePauses(jornada.pausesJson)
        _uiState.update {
            it.copy(
                editState = EditJornadaState(
                    jornada = jornada,
                    editStartMillis = jornada.startTimeMillis,
                    editEndMillis = jornada.endTimeMillis ?: jornada.startTimeMillis,
                    editTargetMillis = jornada.targetMillis,
                    editPauses = pauses,
                    editIsVacation = jornada.isVacation
                )
            )
        }
    }

    fun closeEditDialog() {
        _uiState.update { it.copy(editState = EditJornadaState()) }
    }

    fun updateEditStart(millis: Long) {
        _uiState.update { it.copy(editState = it.editState.copy(editStartMillis = millis)) }
    }

    fun updateEditEnd(millis: Long) {
        _uiState.update { it.copy(editState = it.editState.copy(editEndMillis = millis)) }
    }

    fun updateEditTarget(millis: Long) {
        _uiState.update { it.copy(editState = it.editState.copy(editTargetMillis = millis)) }
    }

    fun updateEditPauses(pauses: List<Pause>) {
        _uiState.update { it.copy(editState = it.editState.copy(editPauses = pauses)) }
    }

    fun updateEditIsVacation(isVacation: Boolean) {
        _uiState.update { it.copy(editState = it.editState.copy(editIsVacation = isVacation)) }
    }

    fun saveEdit() {
        viewModelScope.launch {
            val state = _uiState.value.editState
            val jornada = state.jornada ?: return@launch

            repository.updateJornadaWithChanges(
                jornadaId = jornada.id,
                startTimeMillis = state.editStartMillis,
                endTimeMillis = state.editEndMillis,
                targetMillis = state.editTargetMillis,
                pauses = state.editPauses,
                isVacation = state.editIsVacation
            )
            closeEditDialog()
        }
    }

    fun deleteJornada(jornada: JornadaEntity) {
        viewModelScope.launch {
            repository.deleteJornada(jornada)
        }
    }

    // ===== Exportación =====

    fun showExportDialog() {
        _uiState.update {
            it.copy(exportState = it.exportState.copy(showDateRangePicker = true))
        }
    }

    fun hideExportDialog() {
        _uiState.update {
            it.copy(exportState = it.exportState.copy(showDateRangePicker = false))
        }
    }

    fun updateExportStartDate(date: LocalDate) {
        _uiState.update {
            it.copy(exportState = it.exportState.copy(startDate = date))
        }
    }

    fun updateExportEndDate(date: LocalDate) {
        _uiState.update {
            it.copy(exportState = it.exportState.copy(endDate = date))
        }
    }

    fun exportToCsv(context: Context, uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(exportState = it.exportState.copy(isExporting = true)) }

            val startMillis = DateTimeUtils.startOfDayMillis(_uiState.value.exportState.startDate)
            val endMillis = DateTimeUtils.endOfDayMillis(_uiState.value.exportState.endDate)
            val jornadas = repository.getJornadasByDateRangeOnce(startMillis, endMillis)

            val result = CsvExporter.export(context, jornadas, uri)
            result.onFailure { error ->
                // Log error — en producción mostrar Snackbar
                android.util.Log.e("HistoryViewModel", "Error exporting CSV", error)
            }

            _uiState.update {
                it.copy(exportState = it.exportState.copy(isExporting = false, showDateRangePicker = false))
            }
        }
    }

    private fun parsePauses(json: String): List<Pause> {
        val type = com.google.gson.reflect.TypeToken<List<Pause>>() {}.type
        return com.google.gson.Gson().fromJson(json, type) ?: emptyList()
    }

    class Factory : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val app = JornadaApp.instance
            val repository = JornadaRepository(app.database.jornadaDao())
            return HistoryViewModel(repository) as T
        }
    }
}
