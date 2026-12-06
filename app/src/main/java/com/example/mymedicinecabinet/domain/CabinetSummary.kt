package com.example.mymedicinecabinet.domain

import com.example.mymedicinecabinet.data.MedicineEntity

data class CabinetSummary(
    val total: Int,
    val expiringSoon: Int,
    val expired: Int,
    val empty: Int,
    val seasonReady: Int,
    val seasonTotal: Int,
)

fun packageCount(count: Int): String {
    val ending = when {
        count % 100 in 11..14 -> "упаковок"
        count % 10 == 1 -> "упаковка"
        count % 10 in 2..4 -> "упаковки"
        else -> "упаковок"
    }
    return "$count $ending"
}

fun summarize(
    medicines: List<MedicineEntity>,
    season: Season,
    today: Long = DayNumbers.today(),
): CabinetSummary {
    val statuses = medicines.map { statusOf(it, today) }
    val catalog = SeasonalCatalog.items(season)
    return CabinetSummary(
        total = medicines.size,
        expiringSoon = statuses.count { it == MedicineStatus.EXPIRING_SOON },
        expired = statuses.count { it == MedicineStatus.EXPIRED },
        empty = statuses.count { it == MedicineStatus.EMPTY },
        seasonReady = catalog.count { item -> medicines.any { it.conditionId == null && it.matches(item) && isAvailable(it, today) } },
        seasonTotal = catalog.size,
    )
}

fun MedicineEntity.matches(item: CatalogItem): Boolean =
    catalogKey == item.key || name.trim().equals(item.name, ignoreCase = true)
