package com.example.mymedicinecabinet.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.example.mymedicinecabinet.data.AppDatabase
import com.example.mymedicinecabinet.data.MedicineEntity
import com.example.mymedicinecabinet.data.MedicineRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MedicineViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = MedicineRepository(AppDatabase.get(application).medicineDao())
    val medicines = repository.medicines.asLiveData()

    fun find(id: Long): MedicineEntity? = medicines.value?.firstOrNull { it.id == id }

    /** Возвращает ошибку ввода; null означает, что запись поставлена в очередь на сохранение. */
    fun save(
        id: Long,
        name: String,
        quantityText: String,
        unit: String,
        expiryDay: Long?,
        catalogKey: String?,
        note: String,
    ): String? {
        val cleanName = name.trim()
        val quantity = quantityText.trim().toIntOrNull()
        if (cleanName.isEmpty()) return "Введите название"
        if (quantity == null || quantity < 0) return "Количество должно быть целым числом от 0"
        if (expiryDay == null) return "Укажите срок годности"
        val medicine = MedicineEntity(
            id = id,
            name = cleanName,
            quantity = quantity,
            unit = unit.trim().ifEmpty { "шт." },
            expiryDay = expiryDay,
            catalogKey = catalogKey,
            note = note.trim(),
        )
        viewModelScope.launch(Dispatchers.IO) { repository.save(medicine) }
        return null
    }

    fun changeQuantity(id: Long, delta: Int) {
        viewModelScope.launch(Dispatchers.IO) { repository.changeQuantity(id, delta) }
    }

    fun delete(medicine: MedicineEntity) {
        viewModelScope.launch(Dispatchers.IO) { repository.delete(medicine) }
    }
}
