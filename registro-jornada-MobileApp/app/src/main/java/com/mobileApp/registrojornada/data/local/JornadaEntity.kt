package com.mobileApp.registrojornada.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class JornadaStatus {
    /** Jornada en curso, cronómetro corriendo */
    ACTIVE,
    /** Jornada en curso pero pausada */
    PAUSED,
    /** Jornada finalizada manualmente */
    COMPLETED,
    /** Jornada cerrada automáticamente a medianoche */
    AUTO_CLOSED
}

data class Pause(
    val startTimeMillis: Long,
    val endTimeMillis: Long? = null
)

@Entity(tableName = "jornadas")
data class JornadaEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    /** Fecha en milisegundos (inicio del día UTC) */
    val dateMillis: Long,
    /** Timestamp de inicio de la jornada */
    val startTimeMillis: Long,
    /** Timestamp de fin de la jornada (null si sigue activa) */
    val endTimeMillis: Long? = null,
    /** Duración objetivo del día en milisegundos (ej: 8h = 28_800_000) */
    val targetMillis: Long = 28_800_000,
    /** Lista de pausas serializada como JSON */
    val pausesJson: String = "[]",
    /** Marca si el día es vacaciones */
    val isVacation: Boolean = false,
    /** Estado actual de la jornada */
    val status: JornadaStatus = JornadaStatus.ACTIVE,
    /** Último timestamp cuando el cronómetro estaba corriendo (para pausas) */
    val lastActiveTimestamp: Long? = null
)
