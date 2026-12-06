package com.example.mymedicinecabinet.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/** Один ответ на один запланированный приём. Повторное нажатие не меняет остаток. */
@Entity(
    tableName = "dose_responses",
    primaryKeys = ["medicineId", "day", "minuteOfDay"],
    foreignKeys = [ForeignKey(
        entity = MedicineEntity::class,
        parentColumns = ["id"],
        childColumns = ["medicineId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("medicineId")],
)
data class DoseResponseEntity(
    val medicineId: Long,
    val day: Long,
    val minuteOfDay: Int,
    val taken: Boolean,
)
