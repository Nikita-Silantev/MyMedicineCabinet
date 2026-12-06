package com.example.mymedicinecabinet.domain

import com.example.mymedicinecabinet.data.MedicineEntity
import com.example.mymedicinecabinet.data.PlannedDoseEntity

enum class ScheduleMode { NONE, DAILY, INTERVAL, CUSTOM }

fun parseTimes(value: String): List<Int> = value.split(',')
    .mapNotNull { it.trim().toIntOrNull() }
    .filter { it in 0..1439 }
    .distinct().sorted()

fun encodeTimes(times: Collection<Int>): String = times.filter { it in 0..1439 }.distinct().sorted().joinToString(",")

fun formatTime(minuteOfDay: Int): String = "%02d:%02d".format(minuteOfDay / 60, minuteOfDay % 60)

fun scheduleSummary(medicine: MedicineEntity, customDoses: List<PlannedDoseEntity> = emptyList()): String {
    val times = parseTimes(medicine.scheduleTimes).joinToString(", ") { formatTime(it) }
    return when (medicine.scheduleMode) {
        ScheduleMode.DAILY.name -> "Каждый день: $times"
        ScheduleMode.INTERVAL.name -> "Каждые ${medicine.intervalDays} дн. с ${medicine.scheduleStartDay?.let(DayNumbers::format).orEmpty()}: $times"
        ScheduleMode.CUSTOM.name -> "В календаре: ${customDoses.size} дат"
        else -> "Без расписания"
    }
}

/** Показывает ближайшие запланированные моменты; сам остаток не изменяет. */
fun upcomingDoses(medicine: MedicineEntity, customDoses: List<PlannedDoseEntity>, fromDay: Long, limit: Int = 3): List<Pair<Long, Int>> {
    if (limit <= 0) return emptyList()
    return when (medicine.scheduleMode) {
        ScheduleMode.CUSTOM.name -> customDoses.asSequence()
            .filter { it.medicineId == medicine.id && it.day >= fromDay }
            .sortedWith(compareBy({ it.day }, { it.minuteOfDay }))
            .map { it.day to it.minuteOfDay }.take(limit).toList()
        ScheduleMode.DAILY.name, ScheduleMode.INTERVAL.name -> {
            val times = parseTimes(medicine.scheduleTimes)
            if (times.isEmpty()) return emptyList()
            val interval = if (medicine.scheduleMode == ScheduleMode.DAILY.name) 1 else medicine.intervalDays.coerceAtLeast(1)
            val start = medicine.scheduleStartDay ?: fromDay
            val firstDay = if (fromDay <= start) start else start + ((fromDay - start + interval - 1) / interval) * interval
            buildList {
                var day = firstDay
                while (size < limit) {
                    times.forEach { if (size < limit) add(day to it) }
                    day += interval
                }
            }
        }
        else -> emptyList()
    }
}
