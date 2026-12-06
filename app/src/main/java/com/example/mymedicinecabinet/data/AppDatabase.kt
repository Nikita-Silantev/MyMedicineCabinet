package com.example.mymedicinecabinet.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [ConditionEntity::class, MedicineEntity::class, PlannedDoseEntity::class, DoseResponseEntity::class], version = 4, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun medicineDao(): MedicineDao
    abstract fun conditionDao(): ConditionDao
    abstract fun plannedDoseDao(): PlannedDoseDao
    abstract fun doseResponseDao(): DoseResponseDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS conditions (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, note TEXT NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS medicines_new (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, quantity INTEGER NOT NULL, unit TEXT NOT NULL, expiryDay INTEGER NOT NULL, catalogKey TEXT, note TEXT NOT NULL, conditionId INTEGER, photoPath TEXT, scheduleMode TEXT NOT NULL, intervalDays INTEGER NOT NULL, scheduleStartDay INTEGER, scheduleTimes TEXT NOT NULL, FOREIGN KEY(conditionId) REFERENCES conditions(id) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("INSERT INTO medicines_new (id, name, quantity, unit, expiryDay, catalogKey, note, conditionId, photoPath, scheduleMode, intervalDays, scheduleStartDay, scheduleTimes) SELECT id, name, quantity, unit, expiryDay, catalogKey, note, NULL, NULL, 'NONE', 1, NULL, '' FROM medicines")
                db.execSQL("DROP TABLE medicines")
                db.execSQL("ALTER TABLE medicines_new RENAME TO medicines")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_medicines_conditionId ON medicines (conditionId)")
                db.execSQL("CREATE TABLE IF NOT EXISTS planned_doses (medicineId INTEGER NOT NULL, day INTEGER NOT NULL, minuteOfDay INTEGER NOT NULL, PRIMARY KEY(medicineId, day, minuteOfDay), FOREIGN KEY(medicineId) REFERENCES medicines(id) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_planned_doses_medicineId ON planned_doses (medicineId)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS dose_responses (medicineId INTEGER NOT NULL, day INTEGER NOT NULL, minuteOfDay INTEGER NOT NULL, taken INTEGER NOT NULL, PRIMARY KEY(medicineId, day, minuteOfDay), FOREIGN KEY(medicineId) REFERENCES medicines(id) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_dose_responses_medicineId ON dose_responses (medicineId)")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE medicines ADD COLUMN tagColor TEXT NOT NULL DEFAULT 'YELLOW'")
            }
        }

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "my_medicine_cabinet.db",
            ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4).build().also { instance = it }
        }
    }
}
