package com.example.mymedicinecabinet.domain

import com.example.mymedicinecabinet.data.ConditionEntity
import com.example.mymedicinecabinet.data.MedicineEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class InventoryAnalysisTest {
    private val today = DayNumbers.of(2026, 11, 6)

    @Test fun searchTagStatusAndQuantitySortWorkTogether() {
        val medicines = listOf(
            medicine("Аскорбинка", 5, today + 20, tag = "RED"),
            medicine("Аспирин", 2, today + 4, tag = "RED"),
            medicine("Аспирин", 0, today + 2, tag = "RED"),
            medicine("Аспирин", 1, today + 2, tag = "YELLOW"),
        )
        assertEquals(listOf(2, 5), queryMedicines(medicines, "ас", MedicineTag.RED,
            InventoryFilter.AVAILABLE, InventorySort.QUANTITY_ASC, today).map { it.quantity })
        assertEquals(1, queryMedicines(medicines, "", MedicineTag.RED,
            InventoryFilter.EXPIRING, InventorySort.EXPIRY, today).size)
    }

    @Test fun personalReadinessUsesUniqueMedicineNamesPerCondition() {
        val conditions = listOf(ConditionEntity(1, "Аллергия", ""), ConditionEntity(2, "Другое", ""))
        val medicines = listOf(
            medicine("Сталоpаль", 0, today + 20, conditionId = 1),
            medicine("Сталоpаль", 3, today + 40, conditionId = 1),
            medicine("Средство Б", 3, today - 1, conditionId = 1),
        )
        val result = personalReadiness(conditions, medicines, today)
        assertEquals(2, result.total)
        assertEquals(1, result.ready)
        assertEquals("Средство Б", result.missing.single().medicine)
        assertEquals(listOf("Другое"), result.unconfiguredConditions)
    }

    private fun medicine(name: String, quantity: Int, expiry: Long, tag: String = "YELLOW", conditionId: Long? = null) =
        MedicineEntity(name = name, quantity = quantity, unit = "шт.", expiryDay = expiry,
            tagColor = tag, conditionId = conditionId)
}
