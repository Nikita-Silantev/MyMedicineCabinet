package com.example.mymedicinecabinet

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.mymedicinecabinet.data.AppDatabase
import com.example.mymedicinecabinet.data.ConditionEntity
import com.example.mymedicinecabinet.data.MedicineEntity
import com.example.mymedicinecabinet.domain.DayNumbers
import com.example.mymedicinecabinet.notifications.ReminderScheduler
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Calendar

@RunWith(AndroidJUnit4::class)
class ReminderFlowTest {
    @Test fun twoSimultaneousNotificationsAndIdempotentActions() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        if (Build.VERSION.SDK_INT >= 33) {
            InstrumentationRegistry.getInstrumentation().uiAutomation.grantRuntimePermission(
                context.packageName, Manifest.permission.POST_NOTIFICATIONS,
            )
            delay(500)
        }
        assertTrue("Нужно выдать разрешение на уведомления в эмуляторе", ReminderScheduler.canPost(context))
        val database = AppDatabase.get(context)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val conditionId = database.conditionDao().insert(ConditionEntity(name = "Тест уведомлений", note = ""))
        val now = Calendar.getInstance()
        val day = DayNumbers.today()
        val minute = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        val ids = mutableListOf<Long>()
        try {
            repeat(2) { index ->
                ids += database.medicineDao().save(MedicineEntity(
                    name = "Тестовый препарат ${index + 1}", quantity = 2, unit = "шт.",
                    expiryDay = day + 60, conditionId = conditionId, scheduleMode = "DAILY",
                    scheduleStartDay = day, scheduleTimes = minute.toString(),
                ))
            }
            ids.forEachIndexed { index, id ->
                ReminderScheduler.onAlarm(context, Intent("com.example.mymedicinecabinet.DOSE_ALARM").apply {
                    putExtra("medicine_id", id)
                    putExtra("day", day)
                    putExtra("minute", minute)
                })
                if (index == 0) {
                    var firstVisible = manager.activeNotifications.any { it.notification.extras.getString("android.title") == "Пора принять: Тестовый препарат 1" }
                    for (attempt in 0 until 20) {
                        if (firstVisible) break
                        delay(100)
                        firstVisible = manager.activeNotifications.any { it.notification.extras.getString("android.title") == "Пора принять: Тестовый препарат 1" }
                    }
                    assertTrue("Первое уведомление не появилось", firstVisible)
                }
            }
            var notifications = manager.activeNotifications.filter { it.notification.extras.getString("android.title")?.startsWith("Пора принять: Тестовый препарат") == true }
            for (attempt in 0 until 20) {
                if (notifications.size == 2) break
                delay(100)
                notifications = manager.activeNotifications.filter { it.notification.extras.getString("android.title")?.startsWith("Пора принять: Тестовый препарат") == true }
            }
            val observed = notifications.map { it.id to it.notification.extras.getString("android.title") }
            assertEquals("medicine IDs=$ids; notifications=$observed", 2, notifications.size)
            notifications.forEach { notification ->
                assertEquals(listOf("Принял", "Не принял"), notification.notification.actions.map { it.title.toString() })
            }
            val first = notifications.first { it.notification.extras.getString("android.title")?.endsWith("1") == true }
            first.notification.actions[0].actionIntent.send()
            repeat(50) {
                if (database.medicineDao().find(ids[0])?.quantity == 1) return@repeat
                delay(100)
            }
            assertEquals(1, database.medicineDao().find(ids[0])?.quantity)
            first.notification.actions[0].actionIntent.send()
            delay(300)
            assertEquals(1, database.medicineDao().find(ids[0])?.quantity)
            val second = notifications.first { it.notification.extras.getString("android.title")?.endsWith("2") == true }
            second.notification.actions[1].actionIntent.send()
            delay(300)
            assertEquals(2, database.medicineDao().find(ids[1])?.quantity)
        } finally {
            ids.forEach { id -> database.medicineDao().find(id)?.let { database.medicineDao().delete(it) } }
            database.conditionDao().delete(ConditionEntity(conditionId, "Тест уведомлений", ""))
            manager.activeNotifications.filter { it.notification.extras.getString("android.title")?.contains("Тестовый препарат") == true }
                .forEach { manager.cancel(it.id) }
            ReminderScheduler.reconcile(context)
        }
    }
}
