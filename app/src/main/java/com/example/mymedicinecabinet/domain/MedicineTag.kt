package com.example.mymedicinecabinet.domain

import com.example.mymedicinecabinet.R

enum class MedicineTag(val title: String, val color: Int) {
    RED("Красный", R.color.tag_red),
    YELLOW("Жёлтый", R.color.tag_yellow),
    GREEN("Зелёный", R.color.tag_green),
    BLUE("Синий", R.color.tag_blue),
    PURPLE("Фиолетовый", R.color.tag_purple);

    companion object {
        fun from(value: String): MedicineTag = entries.firstOrNull { it.name == value } ?: YELLOW
    }
}
