package com.example.mymedicinecabinet.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PlannedDoseDao {
    @Query("SELECT * FROM planned_doses ORDER BY day, minuteOfDay")
    fun observeAll(): Flow<List<PlannedDoseEntity>>

    @Query("SELECT * FROM planned_doses")
    suspend fun all(): List<PlannedDoseEntity>

    @Query("SELECT * FROM planned_doses WHERE medicineId = :medicineId ORDER BY day, minuteOfDay")
    suspend fun forMedicine(medicineId: Long): List<PlannedDoseEntity>

    @Query("DELETE FROM planned_doses WHERE medicineId = :medicineId")
    suspend fun deleteForMedicine(medicineId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(doses: List<PlannedDoseEntity>)
}
