package com.mobileApp.registrojornada.util

import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

object DateTimeUtils {

    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    private val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    private val dateNameFormatter = DateTimeFormatter.ofPattern("EEEE, dd MMMM")

    /** Obtiene el inicio del día (00:00:00.000) en ms para una fecha */
    fun startOfDayMillis(date: LocalDate): Long {
        return date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    /** Obtiene el fin del día (23:59:59.999) en ms para una fecha */
    fun endOfDayMillis(date: LocalDate): Long {
        return date.atTime(LocalTime.MAX).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    /** Obtiene el inicio del día de hoy en ms */
    fun todayStartMillis(): Long = startOfDayMillis(LocalDate.now())

    /** Obtiene el fin del día de hoy en ms */
    fun todayEndMillis(): Long = endOfDayMillis(LocalDate.now())

    /** Convierte millis a LocalDate */
    fun millisToLocalDate(millis: Long): LocalDate {
        return Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
    }

    /** Formatea millis a HH:mm */
    fun formatTime(millis: Long): String {
        val localTime = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalTime()
        return localTime.format(timeFormatter)
    }

    /** Formatea millis a dd/MM/yyyy */
    fun formatDate(millis: Long): String {
        return millisToLocalDate(millis).format(dateFormatter)
    }

    /** Formatea millis a "lunes, 15 enero" */
    fun formatDateName(millis: Long): String {
        return millisToLocalDate(millis).format(dateNameFormatter)
    }

    /** Formato de duración HH:mm */
    fun formatDuration(millis: Long): String {
        if (millis < 0) return "-${formatDuration(-millis)}"
        val hours = millis / 3_600_000
        val minutes = (millis % 3_600_000) / 60_000
        return "${hours}h ${minutes}m"
    }

    /** Formatea déficit/exceso: "+1h 30m" o "-30m" */
    fun formatDeficitExcess(millis: Long): String {
        if (millis == 0L) return "0h 0m"
        val prefix = if (millis > 0) "+" else ""
        return "$prefix${formatDuration(millis)}"
    }

    /** Calcula el tiempo total trabajado (fin - inicio - pausas) */
    fun calculateWorkedMillis(startMillis: Long, endMillis: Long?, pausesMillis: Long): Long {
        val end = endMillis ?: System.currentTimeMillis()
        return (end - startMillis) - pausesMillis
    }

    /** Calcula el total de milisegundos de pausa desde una lista */
    fun calculatePausesTotalMillis(pauses: List<com.mobileApp.registrojornada.data.local.Pause>): Long {
        return pauses.sumOf { pause ->
            val end = pause.endTimeMillis ?: System.currentTimeMillis()
            end - pause.startTimeMillis
        }
    }

    /** Calcula déficit (si trabajó menos del objetivo) o exceso (si trabajó más) */
    fun calculateDeficitExcess(workedMillis: Long, targetMillis: Long): Pair<Long, Long> {
        val diff = workedMillis - targetMillis
        return if (diff >= 0) {
            Pair(0L, diff)  // deficit, excess
        } else {
            Pair(-diff, 0L)
        }
    }

    /** Obtiene el inicio de la semana actual (lunes) */
    fun currentWeekStartMillis(): Long {
        val today = LocalDate.now()
        val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        return startOfDayMillis(monday)
    }

    /** Obtiene el inicio del mes actual */
    fun currentMonthStartMillis(): Long {
        val today = LocalDate.now()
        val firstDay = today.withDayOfMonth(1)
        return startOfDayMillis(firstDay)
    }

    /** Obtiene el inicio del mes para una fecha dada */
    fun monthStartMillis(date: LocalDate): Long {
        return startOfDayMillis(date.withDayOfMonth(1))
    }

    /** Obtiene el fin del mes para una fecha dada */
    fun monthEndMillis(date: LocalDate): Long {
        return endOfDayMillis(date.withDayOfMonth(date.lengthOfMonth()))
    }

    /** Comprueba si un día es sábado o domingo */
    fun isWeekend(date: LocalDate): Boolean {
        val day = date.dayOfWeek
        return day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY
    }

    /** Comprueba si un timestamp cae en finde */
    fun isWeekend(millis: Long): Boolean = isWeekend(millisToLocalDate(millis))
}
