package com.example.mymedicinecabinet.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/** Одна выбранная пользователем дата и время в свободном плане. */
@Entity(
    tableName = "planned_doses",
    primaryKeys = ["medicineId", "day", "minuteOfDay"],
    foreignKeys = [ForeignKey(
        entity = MedicineEntity::class,
        parentColumns = ["id"],
        childColumns = ["medicineId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("medicineId")],
)
data class PlannedDoseEntity(
    val medicineId: Long,
    val day: Long,
    val minuteOfDay: Int,
)
