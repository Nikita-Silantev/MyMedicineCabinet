package com.example.mymedicinecabinet.data

import android.content.Context
import com.example.mymedicinecabinet.notifications.ReminderScheduler
import kotlinx.coroutines.flow.Flow
import androidx.room.withTransaction

class MedicineRepository(private val database: AppDatabase, private val context: Context) {
    private val dao = database.medicineDao()
    private val doseDao = database.plannedDoseDao()
    val medicines: Flow<List<MedicineEntity>> = dao.observeAll()
    val plannedDoses: Flow<List<PlannedDoseEntity>> = doseDao.observeAll()

    suspend fun save(medicine: MedicineEntity, customDates: Map<Long, Int> = emptyMap(), oldPhotoPath: String? = null): Long {
        val savedId = database.withTransaction {
        val insertedId = dao.save(medicine)
        val id = if (medicine.id == 0L) insertedId else medicine.id
        doseDao.deleteForMedicine(id)
        if (medicine.scheduleMode == "CUSTOM") {
            doseDao.insertAll(customDates.map { (day, minute) -> PlannedDoseEntity(id, day, minute) })
        }
        id
        }
        if (oldPhotoPath != null && oldPhotoPath != medicine.photoPath) java.io.File(oldPhotoPath).delete()
        dao.find(savedId)?.let { ReminderScheduler.showEmptyIfNew(context, it) }
        ReminderScheduler.reconcile(context)
        return savedId
    }

    suspend fun delete(medicine: MedicineEntity) {
        dao.delete(medicine)
        medicine.photoPath?.let { java.io.File(it).delete() }
        ReminderScheduler.reconcile(context)
    }

    suspend fun changeQuantity(id: Long, delta: Int) {
        dao.changeQuantity(id, delta)
        dao.find(id)?.let { ReminderScheduler.showEmptyIfNew(context, it) }
        ReminderScheduler.reconcile(context)
    }

    suspend fun customDates(medicineId: Long): List<PlannedDoseEntity> = doseDao.forMedicine(medicineId)
}
