package com.example.mymedicinecabinet.domain

import com.example.mymedicinecabinet.data.MedicineEntity
import com.example.mymedicinecabinet.data.PlannedDoseEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderRulesTest {
    private val today = DayNumbers.of(2026, 11, 6)

    private fun medicine(personal: Boolean, mode: ScheduleMode = ScheduleMode.NONE) = MedicineEntity(
        id = 7, name = "Тест", quantity = 3, unit = "шт.", expiryDay = today + 40,
        conditionId = if (personal) 1 else null, scheduleMode = mode.name,
        scheduleStartDay = today, scheduleTimes = "720,1080", intervalDays = 3,
    )

    @Test fun expiryWindowDependsOnMedicineType() {
        assertEquals(today + 33, expiryWarningDay(medicine(false)))
        assertEquals(today + 10, expiryWarningDay(medicine(true)))
    }

    @Test fun dailyNextDoseSkipsPastTimeAndKeepsSecondTime() {
        assertEquals(DoseMoment(today, 1080), nextDose(medicine(true, ScheduleMode.DAILY), emptyList(), today, 721))
    }

    @Test fun customDateMustBelongToMedicine() {
        val m = medicine(true, ScheduleMode.CUSTOM)
        val planned = listOf(PlannedDoseEntity(7, today + 1, 720), PlannedDoseEntity(8, today, 720))
        assertTrue(hasDoseAt(m, planned, DoseMoment(today + 1, 720)))
        assertFalse(hasDoseAt(m, planned, DoseMoment(today, 720)))
    }

    @Test fun intervalCannotTriggerBetweenDays() {
        val m = medicine(true, ScheduleMode.INTERVAL)
        assertTrue(hasDoseAt(m, emptyList(), DoseMoment(today + 3, 720)))
        assertFalse(hasDoseAt(m, emptyList(), DoseMoment(today + 2, 720)))
    }
}
