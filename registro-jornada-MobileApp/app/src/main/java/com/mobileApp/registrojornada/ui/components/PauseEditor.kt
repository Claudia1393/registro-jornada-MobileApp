package com.mobileApp.registrojornada.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mobileApp.registrojornada.data.local.Pause
import java.time.LocalTime

@Composable
fun PauseEditor(
    pauses: List<Pause>,
    onPausesChanged: (List<Pause>) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "Pausas",
            style = MaterialTheme.typography.titleSmall
        )

        Spacer(Modifier.height(8.dp))

        pauses.forEachIndexed { index, pause ->
            PauseRow(
                index = index,
                pause = pause,
                onUpdate = { updatedPause ->
                    val updated = pauses.toMutableList()
                    updated[index] = updatedPause
                    onPausesChanged(updated)
                },
                onDelete = {
                    val updated = pauses.toMutableList()
                    updated.removeAt(index)
                    onPausesChanged(updated)
                }
            )
            Spacer(Modifier.height(4.dp))
        }

        if (pauses.isNotEmpty()) {
            Text(
                text = "Total pausas: ${formatPausesTotal(pauses)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
        }

        FilledTonalButton(
            onClick = {
                onPausesChanged(pauses + Pause(0L, 0L))
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Spacer(Modifier.width(4.dp))
            Text("Añadir pausa")
        }
    }
}

@Composable
private fun PauseRow(
    index: Int,
    pause: Pause,
    onUpdate: (Pause) -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "Pausa ${index + 1}:",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.width(56.dp)
        )

        TimePickerField(
            label = "Inicio",
            millis = pause.startTimeMillis,
            onMillisChanged = { onUpdate(pause.copy(startTimeMillis = it)) },
            modifier = Modifier.weight(1f)
        )

        Text(
            text = "—",
            style = MaterialTheme.typography.bodySmall
        )

        TimePickerField(
            label = "Fin",
            millis = pause.endTimeMillis ?: pause.startTimeMillis,
            onMillisChanged = { onUpdate(pause.copy(endTimeMillis = it)) },
            modifier = Modifier.weight(1f)
        )

        IconButton(onClick = onDelete) {
            Icon(
                imageVector = Icons.Filled.Delete,
                contentDescription = "Eliminar pausa",
                tint = MaterialTheme.colorScheme.error
            )
        }
    }
}

private fun formatPausesTotal(pauses: List<Pause>): String {
    val totalMs = pauses.sumOf {
        val end = it.endTimeMillis ?: it.startTimeMillis
        end - it.startTimeMillis
    }
    val hours = totalMs / 3_600_000
    val minutes = (totalMs % 3_600_000) / 60_000
    return "${hours}h ${minutes}m"
}
