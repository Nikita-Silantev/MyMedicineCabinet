package com.example.mymedicinecabinet.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Одна запись соответствует одной упаковке со своим сроком годности. */
@Entity(tableName = "medicines")
data class MedicineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val quantity: Int,
    val unit: String,
    val expiryDay: Long,
    val catalogKey: String? = null,
    val note: String = "",
)
