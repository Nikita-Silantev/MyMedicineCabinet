package com.example.mymedicinecabinet.data

import kotlinx.coroutines.flow.Flow
import androidx.room.withTransaction

class MedicineRepository(private val database: AppDatabase) {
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
        return savedId
    }

    suspend fun delete(medicine: MedicineEntity) {
        dao.delete(medicine)
        medicine.photoPath?.let { java.io.File(it).delete() }
    }

    suspend fun changeQuantity(id: Long, delta: Int) = dao.changeQuantity(id, delta)

    suspend fun customDates(medicineId: Long): List<PlannedDoseEntity> = doseDao.forMedicine(medicineId)
}
