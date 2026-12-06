package com.example.mymedicinecabinet.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Название и заметку задаёт только пользователь. */
@Entity(tableName = "conditions")
data class ConditionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val note: String = "",
)
