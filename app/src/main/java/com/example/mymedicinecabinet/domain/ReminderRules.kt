package com.example.mymedicinecabinet.domain

import com.example.mymedicinecabinet.data.MedicineEntity
import com.example.mymedicinecabinet.data.PlannedDoseEntity

data class DoseMoment(val day: Long, val minuteOfDay: Int)

/** Граница предупреждения по сроку: 30 дней для «Своё», 7 для остальной аптечки. */
fun expiryWarningDay(medicine: MedicineEntity): Long = medicine.expiryDay - if (medicine.conditionId == null) 7 else 30

fun hasDoseAt(medicine: MedicineEntity, customDoses: List<PlannedDoseEntity>, moment: DoseMoment): Boolean {
    if (medicine.conditionId == null || moment.minuteOfDay !in 0..1439) return false
    return when (medicine.scheduleMode) {
        ScheduleMode.CUSTOM.name -> customDoses.any {
            it.medicineId == medicine.id && it.day == moment.day && it.minuteOfDay == moment.minuteOfDay
        }
        ScheduleMode.DAILY.name -> moment.day >= (medicine.scheduleStartDay ?: moment.day) &&
            moment.minuteOfDay in parseTimes(medicine.scheduleTimes)
        ScheduleMode.INTERVAL.name -> {
            val start = medicine.scheduleStartDay ?: return false
            medicine.intervalDays in 2..7 && moment.day >= start &&
                (moment.day - start) % medicine.intervalDays == 0L &&
                moment.minuteOfDay in parseTimes(medicine.scheduleTimes)
        }
        else -> false
    }
}

/** Ближайший ещё не наступивший приём. */
fun nextDose(
    medicine: MedicineEntity,
    customDoses: List<PlannedDoseEntity>,
    today: Long,
    minuteNow: Int,
): DoseMoment? = upcomingDoses(medicine, customDoses, today, 128)
    .firstOrNull { (day, minute) -> day > today || day == today && minute > minuteNow }
    ?.let { DoseMoment(it.first, it.second) }

/** Приёмы за последние сутки для восстановления после смены времени/перезагрузки. */
fun recentDoses(
    medicine: MedicineEntity,
    customDoses: List<PlannedDoseEntity>,
    today: Long,
    minuteNow: Int,
): List<DoseMoment> = upcomingDoses(medicine, customDoses, today - 1, 128)
    .filter { (day, minute) -> (today - day) * 1440 + minuteNow - minute in 0..1439 }
    .map { DoseMoment(it.first, it.second) }
