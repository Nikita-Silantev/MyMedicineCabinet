package com.example.mymedicinecabinet.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface DoseResponseDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(response: DoseResponseEntity): Long

    @Query("SELECT * FROM dose_responses WHERE medicineId = :medicineId AND day = :day AND minuteOfDay = :minute")
    suspend fun find(medicineId: Long, day: Long, minute: Int): DoseResponseEntity?

    @Query("DELETE FROM dose_responses WHERE medicineId = :medicineId")
    suspend fun deleteForMedicine(medicineId: Long)
}
