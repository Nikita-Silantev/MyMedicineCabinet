package com.example.mymedicinecabinet.domain

import com.example.mymedicinecabinet.data.MedicineEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class CabinetRulesTest {
    private val today = DayNumbers.of(2026, 11, 6)

    @Test fun seasonsChangeAtMonthBoundaries() {
        assertEquals(Season.WINTER, Season.fromMonth(11))
        assertEquals(Season.SPRING, Season.fromMonth(2))
        assertEquals(Season.SUMMER, Season.fromMonth(5))
        assertEquals(Season.AUTUMN, Season.fromMonth(8))
        assertEquals(5, SeasonalCatalog.items(Season.WINTER).size)
    }

    @Test fun russianPackageCount() {
        assertEquals("1 упаковка", packageCount(1))
        assertEquals("2 упаковки", packageCount(2))
        assertEquals("5 упаковок", packageCount(5))
        assertEquals("11 упаковок", packageCount(11))
        assertEquals("21 упаковка", packageCount(21))
    }

    @Test fun expiryAndEmptyRules() {
        assertEquals(MedicineStatus.EXPIRED, statusOf(medicine(today - 1), today))
        assertEquals(MedicineStatus.EXPIRING_SOON, statusOf(medicine(today + 30), today))
        assertEquals(MedicineStatus.GOOD, statusOf(medicine(today + 31), today))
        assertEquals(MedicineStatus.EMPTY, statusOf(medicine(today + 100, quantity = 0), today))
    }

    @Test fun seasonalReadinessCountsOnlyUsablePackages() {
        val medicines = listOf(
            medicine(today + 10, catalogKey = "paracetamol"),
            medicine(today - 1, catalogKey = "saline"),
            medicine(today + 40, quantity = 0, catalogKey = "plasters"),
        )
        val result = summarize(medicines, Season.WINTER, today)
        assertEquals(3, result.total)
        assertEquals(1, result.seasonReady)
        assertEquals(5, result.seasonTotal)
        assertEquals(1, result.expiringSoon)
        assertEquals(1, result.expired)
        assertEquals(1, result.empty)
    }

    private fun medicine(expiryDay: Long, quantity: Int = 1, catalogKey: String? = null) =
        MedicineEntity(name = "Тест", quantity = quantity, unit = "шт.", expiryDay = expiryDay, catalogKey = catalogKey)
}
