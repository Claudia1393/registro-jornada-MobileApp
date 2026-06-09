package com.mobileApp.registrojornada.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mobileApp.registrojornada.util.DateTimeUtils
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

/**
 * Selector de hora HH:mm que abre un TimePicker de Material3
 * al hacer clic. Almacena el valor como millis desde medianoche.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerField(
    label: String,
    millis: Long,
    onMillisChanged: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var showDialog by remember { mutableStateOf(false) }

    val localTime = Instant.ofEpochMilli(millis)
        .atZone(ZoneId.systemDefault())
        .toLocalTime()

    // Si millis=0, usar hora actual como valor inicial
    val initialHour = if (millis == 0L) LocalTime.now().hour else localTime.hour
    val initialMinute = if (millis == 0L) LocalTime.now().minute else localTime.minute

    val timeState = remember(initialHour, initialMinute) {
        TimePickerState(
            initialHour = initialHour,
            initialMinute = initialMinute,
            is24Hour = true
        )
    }

    OutlinedCard(
        modifier = modifier.clickable { showDialog = true }
    ) {
        Text(
            text = DateTimeUtils.formatTime(millis),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            style = androidx.compose.material3.MaterialTheme.typography.bodyMedium
        )
    }

    if (showDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(label) },
            text = {
                TimePicker(state = timeState)
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    val selectedTime = LocalTime.of(timeState.hour, timeState.minute)
                    val millisToday = selectedTime.toNanoOfDay() / 1_000_000L
                    onMillisChanged(millisToday)
                    showDialog = false
                }) {
                    Text("Aceptar")
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}
