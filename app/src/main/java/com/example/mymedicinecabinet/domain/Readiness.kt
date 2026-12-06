package com.example.mymedicinecabinet.domain

import com.example.mymedicinecabinet.data.ConditionEntity
import com.example.mymedicinecabinet.data.MedicineEntity

data class MissingMedicine(val condition: String, val medicine: String)
data class PersonalReadiness(
    val ready: Int,
    val total: Int,
    val missing: List<MissingMedicine>,
    val unconfiguredConditions: List<String>,
)

fun personalReadiness(
    conditions: List<ConditionEntity>,
    medicines: List<MedicineEntity>,
    today: Long = DayNumbers.today(),
): PersonalReadiness {
    val byCondition = medicines.filter { it.conditionId != null }.groupBy { it.conditionId }
    val missing = mutableListOf<MissingMedicine>()
    var total = 0
    var ready = 0
    val unconfigured = mutableListOf<String>()
    conditions.forEach { condition ->
        val entries = byCondition[condition.id].orEmpty()
        if (entries.isEmpty()) unconfigured += condition.name
        entries.groupBy { it.name.trim().lowercase() }.values.forEach { packages ->
            total++
            if (packages.any { isAvailable(it, today) }) ready++
            else missing += MissingMedicine(condition.name, packages.first().name)
        }
    }
    return PersonalReadiness(ready, total, missing, unconfigured)
}
