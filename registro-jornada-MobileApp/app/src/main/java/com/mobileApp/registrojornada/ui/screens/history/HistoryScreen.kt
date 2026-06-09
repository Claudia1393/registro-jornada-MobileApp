package com.mobileApp.registrojornada.ui.screens.history

import android.app.DatePickerDialog
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mobileApp.registrojornada.data.local.JornadaEntity
import com.mobileApp.registrojornada.ui.components.JornadaCard
import com.mobileApp.registrojornada.ui.components.PauseEditor
import com.mobileApp.registrojornada.ui.components.TimePickerField
import com.mobileApp.registrojornada.util.DateTimeUtils
import java.time.LocalDate

@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel = viewModel(factory = HistoryViewModel.Factory())
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    // Launcher para crear documento CSV
    val csvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.exportToCsv(context, uri)
        }
    }

    Scaffold(
        floatingActionButton = {
            FilledTonalButton(
                onClick = { viewModel.showExportDialog() }
            ) {
                Icon(Icons.Filled.FileDownload, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Exportar CSV")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            Text(
                text = "Historial",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(16.dp))

            if (state.isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.fillMaxSize().wrapContentSize()
                )
            } else if (state.jornadas.isEmpty()) {
                Text(
                    text = "No hay jornadas registradas",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxSize().wrapContentSize()
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.jornadas, key = { it.id }) { jornada ->
                        JornadaCard(
                            jornada = jornada,
                            onClick = { viewModel.openEditDialog(jornada) },
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }
        }
    }

    // ===== Diálogo de edición =====
    state.editState.jornada?.let { jornada ->
        EditJornadaDialog(
            editState = state.editState,
            onDismiss = { viewModel.closeEditDialog() },
            onStartChanged = { viewModel.updateEditStart(it) },
            onEndChanged = { viewModel.updateEditEnd(it) },
            onTargetChanged = { viewModel.updateEditTarget(it) },
            onPausesChanged = { viewModel.updateEditPauses(it) },
            onIsVacationChanged = { viewModel.updateEditIsVacation(it) },
            onSave = { viewModel.saveEdit() },
            onDelete = { viewModel.deleteJornada(jornada); viewModel.closeEditDialog() }
        )
    }

    // ===== Diálogo de exportación =====
    if (state.exportState.showDateRangePicker) {
        val export = state.exportState
        ExportDialog(
            startDate = export.startDate,
            endDate = export.endDate,
            isExporting = export.isExporting,
            onStartDateChanged = { viewModel.updateExportStartDate(it) },
            onEndDateChanged = { viewModel.updateExportEndDate(it) },
            onExport = {
                // Lanzar SAF para elegir dónde guardar
                val filename = "jornadas_${export.startDate}_${export.endDate}.csv"
                csvExportLauncher.launch(filename)
            },
            onDismiss = { viewModel.hideExportDialog() }
        )
    }
}

// ============================================================
// Diálogo de edición de jornada
// ============================================================

@Composable
private fun EditJornadaDialog(
    editState: EditJornadaState,
    onDismiss: () -> Unit,
    onStartChanged: (Long) -> Unit,
    onEndChanged: (Long) -> Unit,
    onTargetChanged: (Long) -> Unit,
    onPausesChanged: (List<com.mobileApp.registrojornada.data.local.Pause>) -> Unit,
    onIsVacationChanged: (Boolean) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Editar jornada")
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Fecha
                Text(
                    text = DateTimeUtils.formatDateName(editState.jornada!!.startTimeMillis),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )

                // Inicio
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Inicio:", style = MaterialTheme.typography.bodyMedium)
                    TimePickerField(
                        label = "Inicio",
                        millis = editState.editStartMillis,
                        onMillisChanged = onStartChanged
                    )
                }

                // Fin
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Fin:", style = MaterialTheme.typography.bodyMedium)
                    TimePickerField(
                        label = "Fin",
                        millis = editState.editEndMillis,
                        onMillisChanged = onEndChanged
                    )
                }

                // Objetivo
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Objetivo:", style = MaterialTheme.typography.bodyMedium)
                    TimePickerField(
                        label = "Horas objetivo",
                        millis = editState.editTargetMillis,
                        onMillisChanged = onTargetChanged
                    )
                }

                // Pausas
                PauseEditor(
                    pauses = editState.editPauses,
                    onPausesChanged = onPausesChanged
                )

                // Vacaciones
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Vacaciones", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = editState.editIsVacation,
                        onCheckedChange = onIsVacationChanged
                    )
                }
            }
        },
        confirmButton = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = onDelete) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
                Button(onClick = onSave) {
                    Text("Guardar")
                }
            }
        }
    )
}

// ============================================================
// Diálogo de exportación con selector de rango de fechas
// ============================================================

@Composable
private fun ExportDialog(
    startDate: LocalDate,
    endDate: LocalDate,
    isExporting: Boolean,
    onStartDateChanged: (LocalDate) -> Unit,
    onEndDateChanged: (LocalDate) -> Unit,
    onExport: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Exportar a CSV") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Selecciona el rango de fechas a exportar",
                    style = MaterialTheme.typography.bodyMedium
                )

                // Fecha inicio
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Desde:")
                    OutlinedButton(onClick = {
                        DatePickerDialog(
                            context,
                            { _, year, month, day ->
                                onStartDateChanged(LocalDate.of(year, month + 1, day))
                            },
                            startDate.year,
                            startDate.monthValue - 1,
                            startDate.dayOfMonth
                        ).show()
                    }) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(DateTimeUtils.formatDate(
                            startDate.atStartOfDay(java.time.ZoneId.systemDefault())
                                .toInstant().toEpochMilli()
                        ))
                    }
                }

                // Fecha fin
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Hasta:")
                    OutlinedButton(onClick = {
                        DatePickerDialog(
                            context,
                            { _, year, month, day ->
                                onEndDateChanged(LocalDate.of(year, month + 1, day))
                            },
                            endDate.year,
                            endDate.monthValue - 1,
                            endDate.dayOfMonth
                        ).show()
                    }) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(DateTimeUtils.formatDate(
                            endDate.atStartOfDay(java.time.ZoneId.systemDefault())
                                .toInstant().toEpochMilli()
                        ))
                    }
                }
            }
        },
        confirmButton = {
            if (isExporting) {
                CircularProgressIndicator()
            } else {
                Button(onClick = onExport) {
                    Text("Exportar")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
