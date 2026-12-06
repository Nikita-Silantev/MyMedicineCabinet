package com.example.mymedicinecabinet.data

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Одна запись соответствует одной упаковке со своим сроком годности. */
@Entity(
    tableName = "medicines",
    foreignKeys = [ForeignKey(
        entity = ConditionEntity::class,
        parentColumns = ["id"],
        childColumns = ["conditionId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("conditionId")],
)
data class MedicineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val quantity: Int,
    val unit: String,
    val expiryDay: Long,
    val catalogKey: String? = null,
    val note: String = "",
    val conditionId: Long? = null,
    val photoPath: String? = null,
    /** NONE, DAILY, INTERVAL или CUSTOM. */
    val scheduleMode: String = "NONE",
    val intervalDays: Int = 1,
    val scheduleStartDay: Long? = null,
    /** Минуты от начала суток через запятую; для DAILY допускается несколько значений. */
    val scheduleTimes: String = "",
    /** Один из пяти пользовательских цветовых тегов. */
    @ColumnInfo(defaultValue = "'YELLOW'")
    val tagColor: String = "YELLOW",
)
