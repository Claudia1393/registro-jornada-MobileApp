package com.mobileApp.registrojornada.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mobileApp.registrojornada.data.local.JornadaEntity
import com.mobileApp.registrojornada.data.local.JornadaStatus
import com.mobileApp.registrojornada.util.DateTimeUtils
import java.time.LocalDate
import java.time.LocalTime

// ============================================================
// StatusIndicator
// ============================================================

@Composable
fun StatusIndicator(
    status: JornadaStatus,
    modifier: Modifier = Modifier
) {
    val (icon, text, color) = when (status) {
        JornadaStatus.ACTIVE -> Triple(
            Icons.Filled.PlayCircle,
            "En curso",
            Color(0xFF4CAF50)
        )
        JornadaStatus.PAUSED -> Triple(
            Icons.Filled.PauseCircle,
            "Pausada",
            Color(0xFFFF9800)
        )
        JornadaStatus.COMPLETED -> Triple(
            Icons.Filled.CheckCircle,
            "Completada",
            Color(0xFF2196F3)
        )
        JornadaStatus.AUTO_CLOSED -> Triple(
            Icons.Filled.Schedule,
            "Cerrada autom.",
            Color(0xFF9E9E9E)
        )
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = text,
            tint = color,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color
        )
    }
}

// ============================================================
// JornadaCard — resumen de una jornada para listas
// ============================================================

@Composable
fun JornadaCard(
    jornada: JornadaEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = DateTimeUtils.formatDateName(jornada.startTimeMillis),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium
                )
                StatusIndicator(status = jornada.status)
            }

            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Inicio: ${DateTimeUtils.formatTime(jornada.startTimeMillis)}",
                    style = MaterialTheme.typography.bodySmall
                )
                if (jornada.endTimeMillis != null) {
                    Text(
                        text = "Fin: ${DateTimeUtils.formatTime(jornada.endTimeMillis)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    Text(
                        text = "Fin: --:--",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                }
            }

            if (jornada.isVacation) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Vacaciones",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF1565C0),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// ============================================================
// DeficitExcessBar — barra visual de déficit/exceso
// ============================================================

@Composable
fun DeficitExcessBar(
    deficitMillis: Long,
    excessMillis: Long,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (deficitMillis > 0) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Warning,
                    contentDescription = "Déficit",
                    tint = Color(0xFFE53935),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Déficit: ${DateTimeUtils.formatDuration(deficitMillis)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFE53935)
                )
            }
        }
        if (excessMillis > 0) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Exceso",
                    tint = Color(0xFF4CAF50),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Exceso: ${DateTimeUtils.formatDuration(excessMillis)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF4CAF50)
                )
            }
        }
    }
}
