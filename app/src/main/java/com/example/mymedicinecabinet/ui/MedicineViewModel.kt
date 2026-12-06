package com.example.mymedicinecabinet.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.example.mymedicinecabinet.data.AppDatabase
import com.example.mymedicinecabinet.data.MedicineEntity
import com.example.mymedicinecabinet.data.MedicineRepository
import com.example.mymedicinecabinet.data.ConditionEntity
import com.example.mymedicinecabinet.domain.ScheduleMode
import com.example.mymedicinecabinet.notifications.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MedicineViewModel(application: Application) : AndroidViewModel(application) {
    private val database = AppDatabase.get(application)
    private val repository = MedicineRepository(database, application)
    private val conditionDao = database.conditionDao()
    val medicines = repository.medicines.asLiveData()
    val conditions = conditionDao.observeAll().asLiveData()
    val plannedDoses = repository.plannedDoses.asLiveData()

    fun find(id: Long): MedicineEntity? = medicines.value?.firstOrNull { it.id == id }
    fun findCondition(id: Long): ConditionEntity? = conditions.value?.firstOrNull { it.id == id }

    fun saveCondition(id: Long, name: String, note: String): String? {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return "Введите название состояния"
        viewModelScope.launch(Dispatchers.IO) { conditionDao.save(ConditionEntity(id, cleanName, note.trim())) }
        return null
    }

    fun deleteCondition(condition: ConditionEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val photos = database.medicineDao().forCondition(condition.id).mapNotNull { it.photoPath }
            conditionDao.delete(condition)
            photos.forEach { java.io.File(it).delete() }
            ReminderScheduler.reconcile(getApplication())
        }
    }

    /** Возвращает ошибку ввода; null означает, что запись поставлена в очередь на сохранение. */
    fun save(
        id: Long,
        name: String,
        quantityText: String,
        unit: String,
        expiryDay: Long?,
        catalogKey: String?,
        note: String,
        conditionId: Long? = null,
        photoPath: String? = null,
        scheduleMode: String = ScheduleMode.NONE.name,
        intervalDays: Int = 1,
        scheduleStartDay: Long? = null,
        scheduleTimes: String = "",
        customDates: Map<Long, Int> = emptyMap(),
        tagColor: String = "YELLOW",
    ): String? {
        val cleanName = name.trim()
        val quantity = quantityText.trim().toIntOrNull()
        if (cleanName.isEmpty()) return "Введите название"
        if (quantity == null || quantity < 0) return "Количество должно быть целым числом от 0"
        if (expiryDay == null) return "Укажите срок годности"
        if (conditionId != null && findCondition(conditionId) == null) return "Состояние не найдено"
        if (conditionId != null && scheduleMode == ScheduleMode.DAILY.name && scheduleTimes.isEmpty()) return "Добавьте время приёма"
        if (conditionId != null && scheduleMode == ScheduleMode.INTERVAL.name && (intervalDays !in 2..7 || scheduleTimes.isEmpty() || scheduleStartDay == null)) return "Укажите интервал, начало и время"
        if (conditionId != null && scheduleMode == ScheduleMode.CUSTOM.name && customDates.isEmpty()) return "Выберите даты в календаре"
        val medicine = MedicineEntity(
            id = id,
            name = cleanName,
            quantity = quantity,
            unit = unit.trim().ifEmpty { "шт." },
            expiryDay = expiryDay,
            catalogKey = catalogKey,
            note = note.trim(),
            conditionId = conditionId,
            photoPath = photoPath,
            scheduleMode = if (conditionId == null) ScheduleMode.NONE.name else scheduleMode,
            intervalDays = intervalDays,
            scheduleStartDay = scheduleStartDay,
            scheduleTimes = scheduleTimes,
            tagColor = tagColor,
        )
        val oldPhotoPath = find(id)?.photoPath
        viewModelScope.launch(Dispatchers.IO) { repository.save(medicine, customDates, oldPhotoPath) }
        return null
    }

    fun changeQuantity(id: Long, delta: Int) {
        viewModelScope.launch(Dispatchers.IO) { repository.changeQuantity(id, delta) }
    }

    fun delete(medicine: MedicineEntity) {
        viewModelScope.launch(Dispatchers.IO) { repository.delete(medicine) }
    }
}
