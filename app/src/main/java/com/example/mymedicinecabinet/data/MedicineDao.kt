package com.example.mymedicinecabinet.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface MedicineDao {
    @Query("SELECT * FROM medicines ORDER BY expiryDay ASC, name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<MedicineEntity>>

    @Query("SELECT * FROM medicines")
    suspend fun all(): List<MedicineEntity>

    @Query("SELECT * FROM medicines WHERE id = :id")
    suspend fun find(id: Long): MedicineEntity?

    @Query("SELECT * FROM medicines WHERE conditionId = :conditionId")
    suspend fun forCondition(conditionId: Long): List<MedicineEntity>

    @Upsert
    suspend fun save(medicine: MedicineEntity): Long

    @Delete
    suspend fun delete(medicine: MedicineEntity)

    @Query("UPDATE medicines SET quantity = MAX(0, quantity + :delta) WHERE id = :id")
    suspend fun changeQuantity(id: Long, delta: Int)
}
