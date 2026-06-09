package com.mobileApp.registrojornada.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mobileApp.registrojornada.data.local.JornadaStatus
import com.mobileApp.registrojornada.ui.components.DeficitExcessBar
import com.mobileApp.registrojornada.ui.components.TimePickerField
import com.mobileApp.registrojornada.util.DateTimeUtils

@Composable
fun HomeScreen(
    viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory())
) {
    val state by viewModel.uiState.collectAsState()

    if (state.isLoading) {
        CircularProgressIndicator(
            modifier = Modifier.fillMaxSize().wrapContentSize()
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(24.dp))

        // ===== Cronómetro grande =====
        Text(
            text = formatElapsedTime(state.elapsedMillis),
            style = MaterialTheme.typography.displayLarge.copy(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            ),
            color = when (state.activeJornada?.status) {
                JornadaStatus.ACTIVE -> Color(0xFF4CAF50)
                JornadaStatus.PAUSED -> Color(0xFFFF9800)
                else -> MaterialTheme.colorScheme.onSurface
            },
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(4.dp))

        // Estado
        val statusText = when (state.activeJornada?.status) {
            JornadaStatus.ACTIVE -> "Jornada en curso"
            JornadaStatus.PAUSED -> "Jornada pausada"
            else -> "Sin jornada activa"
        }
        Text(
            text = statusText,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(24.dp))

        // ===== Botones de control =====
        when (state.activeJornada?.status) {
            null -> {
                // Sin jornada activa → botón Iniciar
                Button(
                    onClick = { viewModel.startJornada() },
                    modifier = Modifier.fillMaxWidth().height(56.dp)
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text("INICIAR JORNADA", fontSize = 18.sp)
                }
            }
            JornadaStatus.ACTIVE -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.pauseJornada() },
                        modifier = Modifier.weight(1f).height(56.dp)
                    ) {
                        Icon(Icons.Filled.Pause, contentDescription = null)
                        Spacer(Modifier.size(4.dp))
                        Text("PAUSAR")
                    }
                    Button(
                        onClick = { viewModel.stopJornada() },
                        modifier = Modifier.weight(1f).height(56.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFE53935)
                        )
                    ) {
                        Icon(Icons.Filled.Stop, contentDescription = null)
                        Spacer(Modifier.size(4.dp))
                        Text("FINALIZAR")
                    }
                }
            }
            JornadaStatus.PAUSED -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FilledTonalButton(
                        onClick = { viewModel.resumeJornada() },
                        modifier = Modifier.weight(1f).height(56.dp)
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(Modifier.size(4.dp))
                        Text("REANUDAR")
                    }
                    Button(
                        onClick = { viewModel.stopJornada() },
                        modifier = Modifier.weight(1f).height(56.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFE53935)
                        )
                    ) {
                        Icon(Icons.Filled.Stop, contentDescription = null)
                        Spacer(Modifier.size(4.dp))
                        Text("FINALIZAR")
                    }
                }
            }
            JornadaStatus.COMPLETED, JornadaStatus.AUTO_CLOSED -> {
                // Jornada ya finalizada → botón para nueva
                Button(
                    onClick = { viewModel.startJornada() },
                    modifier = Modifier.fillMaxWidth().height(56.dp)
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text("INICIAR NUEVA JORNADA", fontSize = 18.sp)
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        // ===== Horas objetivo =====
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Duración objetivo del día",
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TimePickerField(
                        label = "Horas objetivo",
                        millis = state.targetMillis,
                        onMillisChanged = { viewModel.updateTargetMillis(it) },
                        modifier = Modifier.weight(1f)
                    )
                    FilledTonalButton(
                        onClick = { viewModel.saveTargetMillis() }
                    ) {
                        Text("Guardar")
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // ===== Déficit/Exceso del día (si jornada finalizada) =====
        if (state.activeJornada != null &&
            (state.activeJornada!!.status == JornadaStatus.COMPLETED ||
                    state.activeJornada!!.status == JornadaStatus.AUTO_CLOSED)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Jornada de hoy",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Spacer(Modifier.height(8.dp))
                    if (state.todayDeficit > 0) {
                        Text(
                            text = "Déficit: ${DateTimeUtils.formatDuration(state.todayDeficit)}",
                            color = Color(0xFFE53935),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (state.todayExcess > 0) {
                        Text(
                            text = "Exceso: ${DateTimeUtils.formatDuration(state.todayExcess)}",
                            color = Color(0xFF4CAF50),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (state.todayDeficit == 0L && state.todayExcess == 0L) {
                        Text(
                            text = "Objetivo cumplido exacto",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }

        // ===== Totales acumulados =====
        TotalsSection(
            weeklyDeficit = state.weeklyTotals.deficit,
            weeklyExcess = state.weeklyTotals.excess,
            monthlyDeficit = state.monthlyTotals.deficit,
            monthlyExcess = state.monthlyTotals.excess
        )
    }
}

@Composable
private fun TotalsSection(
    weeklyDeficit: Long,
    weeklyExcess: Long,
    monthlyDeficit: Long,
    monthlyExcess: Long
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Totales acumulados",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(12.dp))

            // Semana
            Text(
                text = "Esta semana",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
            )
            Spacer(Modifier.height(4.dp))
            DeficitExcessBar(
                deficitMillis = weeklyDeficit,
                excessMillis = weeklyExcess
            )

            Spacer(Modifier.height(12.dp))

            // Mes
            Text(
                text = "Este mes",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
            )
            Spacer(Modifier.height(4.dp))
            DeficitExcessBar(
                deficitMillis = monthlyDeficit,
                excessMillis = monthlyExcess
            )
        }
    }
}

private fun formatElapsedTime(millis: Long): String {
    val totalSeconds = millis / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return String.format("%02d:%02d:%02d", hours, minutes, seconds)
}
