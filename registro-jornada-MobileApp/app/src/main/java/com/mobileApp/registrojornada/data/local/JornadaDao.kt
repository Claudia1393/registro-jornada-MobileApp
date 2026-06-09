package com.mobileApp.registrojornada.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface JornadaDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(jornada: JornadaEntity): Long

    @Update
    suspend fun update(jornada: JornadaEntity)

    @Delete
    suspend fun delete(jornada: JornadaEntity)

    @Query("SELECT * FROM jornadas ORDER BY startTimeMillis DESC")
    fun getAllJornadas(): Flow<List<JornadaEntity>>

    @Query("SELECT * FROM jornadas WHERE id = :id")
    fun getJornadaById(id: Long): Flow<JornadaEntity?>

    @Query("SELECT * FROM jornadas WHERE id = :id")
    suspend fun getJornadaByIdOnce(id: Long): JornadaEntity?

    @Query("SELECT * FROM jornadas WHERE startTimeMillis >= :startOfDay AND startTimeMillis < :endOfDay LIMIT 1")
    suspend fun getJornadaByDay(startOfDay: Long, endOfDay: Long): JornadaEntity?

    @Query("SELECT * FROM jornadas WHERE startTimeMillis >= :startDate AND startTimeMillis <= :endDate ORDER BY startTimeMillis DESC")
    fun getJornadasByDateRange(startDate: Long, endDate: Long): Flow<List<JornadaEntity>>

    @Query("SELECT * FROM jornadas WHERE startTimeMillis >= :startDate AND startTimeMillis <= :endDate ORDER BY startTimeMillis DESC")
    suspend fun getJornadasByDateRangeOnce(startDate: Long, endDate: Long): List<JornadaEntity>

    @Query("SELECT * FROM jornadas WHERE status = 'ACTIVE' OR status = 'PAUSED' LIMIT 1")
    fun getActiveJornada(): Flow<JornadaEntity?>

    @Query("SELECT * FROM jornadas WHERE status = 'ACTIVE' OR status = 'PAUSED' LIMIT 1")
    suspend fun getActiveJornadaOnce(): JornadaEntity?

    @Query("SELECT * FROM jornadas WHERE status = 'ACTIVE' OR status = 'PAUSED'")
    suspend fun getAllActiveJornadas(): List<JornadaEntity>

    @Query("SELECT * FROM jornadas ORDER BY startTimeMillis DESC LIMIT 1")
    suspend fun getLastJornada(): JornadaEntity?

    @Query("SELECT SUM(targetMillis) FROM jornadas WHERE startTimeMillis >= :startDate AND startTimeMillis <= :endDate AND isVacation = 0")
    suspend fun getTotalTargetMillisByRange(startDate: Long, endDate: Long): Long?

    @Query("SELECT * FROM jornadas WHERE isVacation = 1 AND startTimeMillis >= :startDate AND startTimeMillis <= :endDate")
    suspend fun getVacationDaysByRange(startDate: Long, endDate: Long): List<JornadaEntity>
}
