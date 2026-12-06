package com.example.mymedicinecabinet.domain

import com.example.mymedicinecabinet.data.MedicineEntity

enum class InventoryFilter(val title: String) {
    ALL("Все"), REGULAR("Обычные"), PERSONAL("Свои"), AVAILABLE("В наличии"), EMPTY("Закончились"), EXPIRING("Скоро срок"), EXPIRED("Просрочены")
}

enum class InventorySort(val title: String) {
    EXPIRY("Ближайший срок"), QUANTITY_ASC("Меньше остаток"), QUANTITY_DESC("Больше остаток"), NAME("По названию")
}

fun queryMedicines(
    medicines: List<MedicineEntity>,
    search: String,
    tag: MedicineTag?,
    filter: InventoryFilter,
    sort: InventorySort,
    today: Long = DayNumbers.today(),
): List<MedicineEntity> {
    val term = search.trim()
    val matching = medicines.filter { medicine ->
        (term.isEmpty() || medicine.name.contains(term, ignoreCase = true) || medicine.note.contains(term, ignoreCase = true)) &&
            (tag == null || MedicineTag.from(medicine.tagColor) == tag) &&
            when (filter) {
                InventoryFilter.ALL -> true
                InventoryFilter.REGULAR -> medicine.conditionId == null
                InventoryFilter.PERSONAL -> medicine.conditionId != null
                InventoryFilter.AVAILABLE -> isAvailable(medicine, today)
                InventoryFilter.EMPTY -> medicine.quantity <= 0
                InventoryFilter.EXPIRING -> isAvailable(medicine, today) && medicine.expiryDay <= today + if (medicine.conditionId == null) 7 else 30
                InventoryFilter.EXPIRED -> medicine.expiryDay < today
            }
    }
    return when (sort) {
        InventorySort.EXPIRY -> matching.sortedWith(compareBy<MedicineEntity> { it.expiryDay }.thenBy { it.name.lowercase() })
        InventorySort.QUANTITY_ASC -> matching.sortedWith(compareBy<MedicineEntity> { it.quantity }.thenBy { it.name.lowercase() })
        InventorySort.QUANTITY_DESC -> matching.sortedWith(compareByDescending<MedicineEntity> { it.quantity }.thenBy { it.name.lowercase() })
        InventorySort.NAME -> matching.sortedWith(compareBy<MedicineEntity> { it.name.lowercase() }.thenBy { it.expiryDay })
    }
}
