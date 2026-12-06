package com.example.mymedicinecabinet.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ConditionDao {
    @Query("SELECT * FROM conditions ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<ConditionEntity>>

    @Upsert
    suspend fun save(condition: ConditionEntity)

    @Delete
    suspend fun delete(condition: ConditionEntity)
}
