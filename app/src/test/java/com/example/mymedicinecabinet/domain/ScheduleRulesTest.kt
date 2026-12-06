package com.example.mymedicinecabinet.domain

import com.example.mymedicinecabinet.data.MedicineEntity
import com.example.mymedicinecabinet.data.PlannedDoseEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class ScheduleRulesTest {
    private val start = DayNumbers.of(2026, 11, 1)

    private fun medicine(mode: ScheduleMode, days: Int = 1, times: String = "720") = MedicineEntity(
        id = 8,
        name = "Личный препарат",
        quantity = 10,
        unit = "шт.",
        expiryDay = DayNumbers.of(2027, 0, 1),
        conditionId = 2,
        scheduleMode = mode.name,
        intervalDays = days,
        scheduleStartDay = start,
        scheduleTimes = times,
    )

    @Test fun dailyScheduleUsesAllSelectedTimes() {
        val doses = upcomingDoses(medicine(ScheduleMode.DAILY, times = "1200,480,1200"), emptyList(), start, 4)
        assertEquals(listOf(start to 480, start to 1200, start + 1 to 480, start + 1 to 1200), doses)
    }

    @Test fun intervalScheduleKeepsStartDateAlignment() {
        val doses = upcomingDoses(medicine(ScheduleMode.INTERVAL, days = 3), emptyList(), start + 4, 2)
        assertEquals(listOf(start + 6 to 720, start + 9 to 720), doses)
    }

    @Test fun calendarScheduleUsesOnlySelectedMedicineAndDates() {
        val doses = listOf(
            PlannedDoseEntity(8, start + 2, 540),
            PlannedDoseEntity(8, start, 600),
            PlannedDoseEntity(7, start + 1, 800),
        )
        assertEquals(listOf(start + 2 to 540), upcomingDoses(medicine(ScheduleMode.CUSTOM), doses, start + 1))
    }
}
