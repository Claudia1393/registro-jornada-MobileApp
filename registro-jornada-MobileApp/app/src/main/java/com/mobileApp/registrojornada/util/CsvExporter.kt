package com.mobileApp.registrojornada.util

import android.content.Context
import android.net.Uri
import com.mobileApp.registrojornada.data.local.JornadaEntity
import com.mobileApp.registrojornada.data.local.Pause
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.OutputStream

object CsvExporter {

    private val gson = Gson()

    fun export(
        context: Context,
        jornadas: List<JornadaEntity>,
        uri: Uri
    ): Result<Unit> = runCatching {
        val outputStream: OutputStream = context.contentResolver.openOutputStream(uri)
            ?: throw IllegalStateException("No se pudo abrir el archivo para escritura")

        outputStream.bufferedWriter().use { writer ->
            // BOM for Excel UTF-8 compatibility
            writer.write("\uFEFF")
            // Header
            writer.write("Fecha,Inicio,Fin,Pausas (total),Objetivo,Trabajado,Déficit/Exceso,Vacaciones")
            writer.newLine()

            // Sort by date ascending
            val sorted = jornadas.sortedBy { it.startTimeMillis }

            for (j in sorted) {
                val date = DateTimeUtils.formatDate(j.startTimeMillis)
                val start = DateTimeUtils.formatTime(j.startTimeMillis)
                val end = j.endTimeMillis?.let { DateTimeUtils.formatTime(it) } ?: "En curso"
                val pausesTotal = j.endTimeMillis?.let {
                    val pausesList = parsePauses(j.pausesJson)
                    DateTimeUtils.calculatePausesTotalMillis(pausesList)
                }?.let { DateTimeUtils.formatDuration(it) } ?: "-"
                val target = DateTimeUtils.formatDuration(j.targetMillis)
                val worked = j.endTimeMillis?.let {
                    val pausesList = parsePauses(j.pausesJson)
                    val pausesMs = DateTimeUtils.calculatePausesTotalMillis(pausesList)
                    DateTimeUtils.calculateWorkedMillis(j.startTimeMillis, j.endTimeMillis, pausesMs)
                }?.let { DateTimeUtils.formatDuration(it) } ?: "En curso"

                val deficitExcess = if (j.endTimeMillis != null) {
                    val pausesList = parsePauses(j.pausesJson)
                    val pausesMs = DateTimeUtils.calculatePausesTotalMillis(pausesList)
                    val workedMs = DateTimeUtils.calculateWorkedMillis(j.startTimeMillis, j.endTimeMillis, pausesMs)
                    val (_, excess) = DateTimeUtils.calculateDeficitExcess(workedMs, j.targetMillis)
                    if (j.isVacation) {
                        "Vacaciones"
                    } else if (DateTimeUtils.isWeekend(j.startTimeMillis)) {
                        if (workedMs > 0) "+${DateTimeUtils.formatDuration(excess)}" else "Finde"
                    } else {
                        DateTimeUtils.formatDeficitExcess(workedMs - j.targetMillis)
                    }
                } else {
                    "En curso"
                }

                val vacaciones = if (j.isVacation) "Sí" else "No"

                writer.write(
                    "$date,$start,$end,\"$pausesTotal\",$target,$worked,\"$deficitExcess\",$vacaciones"
                )
                writer.newLine()
            }
        }

        Unit
    }

    private fun parsePauses(json: String): List<Pause> {
        val type = object : TypeToken<List<Pause>>() {}.type
        return gson.fromJson(json, type) ?: emptyList()
    }
}
