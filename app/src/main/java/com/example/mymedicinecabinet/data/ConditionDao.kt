package com.example.mymedicinecabinet.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ConditionDao {
    @Insert
    suspend fun insert(condition: ConditionEntity): Long

    @Query("SELECT * FROM conditions ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<ConditionEntity>>

    @Upsert
    suspend fun save(condition: ConditionEntity)

    @Delete
    suspend fun delete(condition: ConditionEntity)
}
