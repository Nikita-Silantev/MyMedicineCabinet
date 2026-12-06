package com.example.mymedicinecabinet.domain

import java.util.Calendar

enum class Season(val title: String) {
    WINTER("Зима"), SPRING("Весна"), SUMMER("Лето"), AUTUMN("Осень");

    companion object {
        fun fromMonth(monthZeroBased: Int): Season = when (monthZeroBased) {
            11, 0, 1 -> WINTER
            2, 3, 4 -> SPRING
            5, 6, 7 -> SUMMER
            else -> AUTUMN
        }

        fun current(): Season = fromMonth(Calendar.getInstance().get(Calendar.MONTH))
    }
}

data class CatalogItem(val key: String, val name: String)

/** Примеры для самопроверки, а не персональные назначения или список обязательных покупок. */
object SeasonalCatalog {
    private val paracetamol = CatalogItem("paracetamol", "Парацетамол")
    private val saline = CatalogItem("saline", "Солевой раствор для носа")
    private val antiseptic = CatalogItem("antiseptic", "Антисептик для кожи")
    private val plasters = CatalogItem("plasters", "Пластыри")
    private val rehydration = CatalogItem("rehydration", "Соли для регидратации")
    private val antihistamine = CatalogItem("antihistamine", "Антигистаминное средство")
    private val eyeDrops = CatalogItem("eye_drops", "Увлажняющие капли для глаз")
    private val insectRepellent = CatalogItem("insect_repellent", "Репеллент от насекомых")
    private val sunscreen = CatalogItem("sunscreen", "Солнцезащитное средство")

    fun items(season: Season): List<CatalogItem> = when (season) {
        Season.WINTER -> listOf(paracetamol, saline, antiseptic, plasters, rehydration)
        Season.SPRING -> listOf(antihistamine, saline, eyeDrops, plasters, antiseptic)
        Season.SUMMER -> listOf(insectRepellent, sunscreen, rehydration, antiseptic, plasters)
        Season.AUTUMN -> listOf(paracetamol, saline, antihistamine, antiseptic, plasters)
    }
}
