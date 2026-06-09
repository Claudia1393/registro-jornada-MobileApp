package com.mobileApp.registrojornada.data.repository

import com.mobileApp.registrojornada.data.local.JornadaDao
import com.mobileApp.registrojornada.data.local.JornadaEntity
import com.mobileApp.registrojornada.data.local.JornadaStatus
import com.mobileApp.registrojornada.data.local.Pause
import com.mobileApp.registrojornada.util.DateTimeUtils
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

class JornadaRepository(private val dao: JornadaDao) {

    private val gson = Gson()

    /** Todas las jornadas ordenadas descendente */
    val allJornadas: Flow<List<JornadaEntity>> = dao.getAllJornadas()

    /** Obtener la jornada activa (ACTIVE o PAUSED) */
    fun getActiveJornada(): Flow<JornadaEntity?> = dao.getActiveJornada()

    /** Obtener la última jornada guardada */
    suspend fun getLastJornada(): JornadaEntity? = dao.getLastJornada()

    /** Obtener jornada por día */
    suspend fun getJornadaByDay(date: LocalDate): JornadaEntity? {
        val start = DateTimeUtils.startOfDayMillis(date)
        val end = DateTimeUtils.endOfDayMillis(date)
        return dao.getJornadaByDay(start, end)
    }

    /** Obtener jornada por ID */
    fun getJornadaById(id: Long): Flow<JornadaEntity?> = dao.getJornadaById(id)

    /** Obtener jornada por ID (una vez) */
    suspend fun getJornadaByIdOnce(id: Long): JornadaEntity? = dao.getJornadaByIdOnce(id)

    /** Obtener jornadas en rango de fechas */
    fun getJornadasByDateRange(startDate: Long, endDate: Long): Flow<List<JornadaEntity>> =
        dao.getJornadasByDateRange(startDate, endDate)

    /** Obtener jornadas en rango de fechas (una vez) */
    suspend fun getJornadasByDateRangeOnce(startDate: Long, endDate: Long): List<JornadaEntity> =
        dao.getJornadasByDateRangeOnce(startDate, endDate)

    // ===== Operaciones de escritura =====

    /** Insertar o actualizar una jornada */
    suspend fun saveJornada(jornada: JornadaEntity): Long = dao.insert(jornada)

    /** Actualizar una jornada existente */
    suspend fun updateJornada(jornada: JornadaEntity) = dao.update(jornada)

    /** Eliminar una jornada */
    suspend fun deleteJornada(jornada: JornadaEntity) = dao.delete(jornada)

    // ===== Lógica de negocio =====

    /** Iniciar una nueva jornada */
    suspend fun startJornada(targetMillis: Long): JornadaEntity {
        val now = System.currentTimeMillis()
        val jornada = JornadaEntity(
            dateMillis = DateTimeUtils.todayStartMillis(),
            startTimeMillis = now,
            targetMillis = targetMillis,
            status = JornadaStatus.ACTIVE,
            lastActiveTimestamp = now
        )
        val id = dao.insert(jornada)
        return jornada.copy(id = id)
    }

    /** Pausar la jornada activa */
    suspend fun pauseJornada(activeJornada: JornadaEntity) {
        val now = System.currentTimeMillis()
        val currentPauses = parsePauses(activeJornada.pausesJson)
        val newPause = Pause(startTimeMillis = now, endTimeMillis = null)
        val updatedPauses = currentPauses + newPause

        dao.update(
            activeJornada.copy(
                pausesJson = gson.toJson(updatedPauses),
                status = JornadaStatus.PAUSED
            )
        )
    }

    /** Reanudar la jornada pausada */
    suspend fun resumeJornada(pausedJornada: JornadaEntity) {
        val now = System.currentTimeMillis()
        val currentPauses = parsePauses(pausedJornada.pausesJson)

        // Cerrar la última pausa abierta
        val updatedPauses = currentPauses.mapIndexed { index, pause ->
            if (index == currentPauses.lastIndex && pause.endTimeMillis == null) {
                pause.copy(endTimeMillis = now)
            } else {
                pause
            }
        }

        dao.update(
            pausedJornada.copy(
                pausesJson = gson.toJson(updatedPauses),
                status = JornadaStatus.ACTIVE,
                lastActiveTimestamp = now
            )
        )
    }

    /** Finalizar la jornada activa/pausada */
    suspend fun stopJornada(activeJornada: JornadaEntity) {
        val now = System.currentTimeMillis()
        val currentPauses = parsePauses(activeJornada.pausesJson)

        // Cerrar pausa abierta si existe
        val updatedPauses = if (activeJornada.status == JornadaStatus.PAUSED) {
            currentPauses.mapIndexed { index, pause ->
                if (index == currentPauses.lastIndex && pause.endTimeMillis == null) {
                    pause.copy(endTimeMillis = now)
                } else {
                    pause
                }
            }
        } else {
            currentPauses
        }

        dao.update(
            activeJornada.copy(
                endTimeMillis = now,
                pausesJson = gson.toJson(updatedPauses),
                status = JornadaStatus.COMPLETED
            )
        )
    }

    /** Auto-cerrar jornadas que quedaron activas/pausadas de días anteriores */
    suspend fun autoClosePreviousDayJornadas() {
        val active = dao.getAllActiveJornadas()
        val todayStart = DateTimeUtils.todayStartMillis()

        for (jornada in active) {
            if (jornada.startTimeMillis < todayStart) {
                val yesterdayEnd = DateTimeUtils.endOfDayMillis(
                    DateTimeUtils.millisToLocalDate(jornada.startTimeMillis)
                )
                // Cerrar pausa abierta si está pausada
                val currentPauses = parsePauses(jornada.pausesJson)
                val updatedPauses = if (jornada.status == JornadaStatus.PAUSED) {
                    currentPauses.mapIndexed { index, pause ->
                        if (index == currentPauses.lastIndex && pause.endTimeMillis == null) {
                            pause.copy(endTimeMillis = yesterdayEnd)
                        } else {
                            pause
                        }
                    }
                } else {
                    currentPauses
                }

                dao.update(
                    jornada.copy(
                        endTimeMillis = yesterdayEnd,
                        pausesJson = gson.toJson(updatedPauses),
                        status = JornadaStatus.AUTO_CLOSED
                    )
                )
            }
        }
    }

    /** Marcar un día como vacaciones */
    suspend fun toggleVacation(date: LocalDate, targetMillis: Long) {
        val existing = getJornadaByDay(date)
        if (existing != null) {
            if (existing.isVacation) {
                // Desmarcar vacaciones → restaurar estado como COMPLETED (sin modificar horas)
                dao.update(existing.copy(isVacation = false))
            } else {
                // Solo marcar como vacaciones, mantener datos existentes
                dao.update(existing.copy(isVacation = true))
            }
        } else {
            // Crear día de vacaciones vacío
            val startOfDay = DateTimeUtils.startOfDayMillis(date)
            val jornada = JornadaEntity(
                dateMillis = startOfDay,
                startTimeMillis = startOfDay,
                endTimeMillis = startOfDay,
                targetMillis = targetMillis,
                isVacation = true,
                status = JornadaStatus.COMPLETED
            )
            dao.insert(jornada)
        }
    }

    /** Obtiene el objetivo por defecto para hoy (último valor usado) */
    suspend fun getDefaultTargetToday(): Long {
        val last = dao.getLastJornada()
        return last?.targetMillis ?: 28_800_000L // default 8h
    }

    /** Obtener totales de déficit/exceso para un rango de fechas */
    suspend fun getTotalsForRange(
        startDate: Long,
        endDate: Long
    ): TotalsResult {
        val jornadas = dao.getJornadasByDateRangeOnce(startDate, endDate)
        var totalDeficit = 0L
        var totalExcess = 0L

        for (j in jornadas) {
            if (j.status == JornadaStatus.ACTIVE || j.status == JornadaStatus.PAUSED) continue
            if (j.endTimeMillis == null) continue

            val date = DateTimeUtils.millisToLocalDate(j.startTimeMillis)
            val isWeekend = DateTimeUtils.isWeekend(date)

            // Vacaciones y findes sin trabajo → no generan déficit ni exceso
            if (j.isVacation || isWeekend) {
                val pausesList = parsePauses(j.pausesJson)
                val pausesMs = DateTimeUtils.calculatePausesTotalMillis(pausesList)
                val workedMs = DateTimeUtils.calculateWorkedMillis(
                    j.startTimeMillis, j.endTimeMillis, pausesMs
                )
                // Si se trabajó en vacaciones/finde → todo es exceso
                if (workedMs > 0) {
                    totalExcess += workedMs
                }
                continue
            }

            // Días laborables normales
            val pausesList = parsePauses(j.pausesJson)
            val pausesMs = DateTimeUtils.calculatePausesTotalMillis(pausesList)
            val workedMs = DateTimeUtils.calculateWorkedMillis(
                j.startTimeMillis, j.endTimeMillis, pausesMs
            )
            val (deficit, excess) = DateTimeUtils.calculateDeficitExcess(workedMs, j.targetMillis)
            totalDeficit += deficit
            totalExcess += excess
        }

        // El déficit y exceso pueden compensarse: mostramos valores netos positivos
        // (si hay más déficit que exceso, exceso=0 y viceversa)
        return if (totalDeficit > totalExcess) {
            TotalsResult(deficit = totalDeficit - totalExcess, excess = 0L)
        } else {
            TotalsResult(deficit = 0L, excess = totalExcess - totalDeficit)
        }
    }

    /** Actualiza el estado de una jornada (para edición manual) */
    suspend fun updateJornadaWithChanges(
        jornadaId: Long,
        startTimeMillis: Long,
        endTimeMillis: Long,
        targetMillis: Long,
        pauses: List<Pause>,
        isVacation: Boolean
    ) {
        val existing = dao.getJornadaByIdOnce(jornadaId) ?: return
        dao.update(
            existing.copy(
                startTimeMillis = startTimeMillis,
                endTimeMillis = endTimeMillis,
                targetMillis = targetMillis,
                pausesJson = gson.toJson(pauses),
                isVacation = isVacation,
                status = JornadaStatus.COMPLETED
            )
        )
    }

    /** Obtener días de vacaciones en un rango */
    suspend fun getVacationDaysInRange(startDate: Long, endDate: Long): List<JornadaEntity> {
        return dao.getVacationDaysByRange(startDate, endDate)
    }

    // ===== Helpers =====

    private fun parsePauses(json: String): List<Pause> {
        val type = object : TypeToken<List<Pause>>() {}.type
        return gson.fromJson(json, type) ?: emptyList()
    }
}

data class TotalsResult(
    val deficit: Long,
    val excess: Long
)
