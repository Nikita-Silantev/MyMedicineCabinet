package com.example.mymedicinecabinet.data

import kotlinx.coroutines.flow.Flow

class MedicineRepository(private val dao: MedicineDao) {
    val medicines: Flow<List<MedicineEntity>> = dao.observeAll()

    suspend fun save(medicine: MedicineEntity) = dao.save(medicine)

    suspend fun delete(medicine: MedicineEntity) = dao.delete(medicine)

    suspend fun changeQuantity(id: Long, delta: Int) = dao.changeQuantity(id, delta)
}
