package com.example.mymedicinecabinet.domain

import com.example.mymedicinecabinet.data.MedicineEntity

enum class MedicineStatus { EMPTY, EXPIRED, EXPIRING_SOON, GOOD }

fun statusOf(medicine: MedicineEntity, today: Long = DayNumbers.today()): MedicineStatus = when {
    medicine.quantity <= 0 -> MedicineStatus.EMPTY
    medicine.expiryDay < today -> MedicineStatus.EXPIRED
    medicine.expiryDay <= today + 30 -> MedicineStatus.EXPIRING_SOON
    else -> MedicineStatus.GOOD
}

fun isAvailable(medicine: MedicineEntity, today: Long = DayNumbers.today()): Boolean =
    statusOf(medicine, today) == MedicineStatus.GOOD ||
        statusOf(medicine, today) == MedicineStatus.EXPIRING_SOON
