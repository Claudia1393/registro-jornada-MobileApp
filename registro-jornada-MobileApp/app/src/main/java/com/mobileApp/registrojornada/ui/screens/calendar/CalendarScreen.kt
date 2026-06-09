package com.mobileApp.registrojornada.ui.screens.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kizitonwose.calendar.compose.HorizontalCalendar
import com.kizitonwose.calendar.compose.rememberCalendarState
import com.kizitonwose.calendar.core.CalendarDay
import com.kizitonwose.calendar.core.DayPosition
import com.kizitonwose.calendar.core.OutDateStyle
import com.kizitonwose.calendar.core.daysOfWeek
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun CalendarScreen(
    viewModel: CalendarViewModel = viewModel(factory = CalendarViewModel.Factory())
) {
    val state by viewModel.uiState.collectAsState()
    val daysOfWeek = remember { daysOfWeek(DayOfWeek.MONDAY) }

    val calendarState = rememberCalendarState(
        startMonth = YearMonth.now().minusYears(2),
        endMonth = YearMonth.now().plusYears(2),
        firstVisibleMonth = state.currentMonth,
        outDateStyle = OutDateStyle.EndOfRow,
        firstDayOfWeek = DayOfWeek.MONDAY
    )

    // Sincronizar la navegación del ViewModel con el scroll del calendario
    LaunchedEffect(state.currentMonth) {
        calendarState.scrollToMonth(state.currentMonth)
    }

    if (state.isLoading) {
        CircularProgressIndicator(
            modifier = Modifier.fillMaxSize().wrapContentSize()
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // ===== Header con navegación de meses =====
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { viewModel.goToPreviousMonth() }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Mes anterior"
                )
            }

            Text(
                text = "${state.currentMonth.month.name.lowercase().replaceFirstChar { it.uppercase() }} ${state.currentMonth.year}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            IconButton(onClick = { viewModel.goToNextMonth() }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Mes siguiente"
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        // ===== Días de la semana =====
        Row(
            modifier = Modifier.fillMaxWidth()
        ) {
            daysOfWeek.forEach { dayOfWeek ->
                Text(
                    text = dayOfWeek.name.take(3).lowercase().replaceFirstChar { it.uppercase() },
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        // ===== Calendario =====
        HorizontalCalendar(
            state = calendarState,
            monthHeader = {},
            modifier = Modifier.fillMaxWidth()
        ) { day ->
            DayCell(
                day = day,
                dayData = state.dayDataMap[day.date],
                onDayClicked = {
                    if (day.position == DayPosition.MonthDate) {
                        viewModel.toggleVacation(day.date)
                    }
                }
            )
        }
    }
}

@Composable
private fun DayCell(
    day: CalendarDay,
    dayData: DayData?,
    onDayClicked: () -> Unit
) {
    val isToday = day.date == LocalDate.now()
    val isCurrentMonth = day.position == DayPosition.MonthDate

    val backgroundColor = when {
        !isCurrentMonth -> Color.Transparent
        dayData?.isVacation == true -> Color(0xFF1565C0).copy(alpha = 0.2f)
        dayData?.isWeekend == true && dayData?.hasData == false -> Color.Transparent
        dayData?.hasData != true -> Color.Transparent
        dayData?.deficitMillis ?: 0L > 0L -> Color(0xFFE53935).copy(alpha = 0.15f)
        dayData?.excessMillis ?: 0L > 0L -> Color(0xFF4CAF50).copy(alpha = 0.15f)
        else -> Color(0xFF4CAF50).copy(alpha = 0.08f)
    }

    Column(
        modifier = Modifier
            .aspectRatio(1f)
            .padding(2.dp)
            .clip(MaterialTheme.shapes.small)
            .background(backgroundColor, MaterialTheme.shapes.small)
            .then(
                if (isToday) Modifier.clip(CircleShape)
                    .then(
                        Modifier.background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
                    ) else Modifier
            )
            .clickable(enabled = isCurrentMonth) { onDayClicked() },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = day.date.dayOfMonth.toString(),
            style = MaterialTheme.typography.bodySmall,
            color = when {
                !isCurrentMonth -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                isToday -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.onSurface
            },
            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
        )

        // Etiqueta de déficit/exceso
        if (isCurrentMonth && dayData != null && dayData.hasData) {
            val label = when {
                dayData.isVacation -> "V"
                dayData.deficitMillis > 0 -> "-${formatCompactDuration(dayData.deficitMillis)}"
                dayData.excessMillis > 0 -> "+${formatCompactDuration(dayData.excessMillis)}"
                else -> "0"
            }

            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = when {
                    dayData.isVacation -> Color(0xFF1565C0)
                    dayData.deficitMillis > 0 -> Color(0xFFE53935)
                    dayData.excessMillis > 0 -> Color(0xFF4CAF50)
                    else -> Color(0xFF757575)
                },
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        } else if (isCurrentMonth && dayData?.isVacation == true) {
            Text(
                text = "V",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = Color(0xFF1565C0),
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private fun formatCompactDuration(millis: Long): String {
    val hours = millis / 3_600_000
    val minutes = (millis % 3_600_000) / 60_000
    return when {
        hours > 0 -> "${hours}h"
        minutes > 0 -> "${minutes}m"
        else -> "0"
    }
}
