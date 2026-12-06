package com.example.mymedicinecabinet.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.room.withTransaction
import com.example.mymedicinecabinet.MainActivity
import com.example.mymedicinecabinet.R
import com.example.mymedicinecabinet.data.AppDatabase
import com.example.mymedicinecabinet.data.DoseResponseEntity
import com.example.mymedicinecabinet.data.MedicineEntity
import com.example.mymedicinecabinet.data.PlannedDoseEntity
import com.example.mymedicinecabinet.domain.DayNumbers
import com.example.mymedicinecabinet.domain.DoseMoment
import com.example.mymedicinecabinet.domain.expiryWarningDay
import com.example.mymedicinecabinet.domain.hasDoseAt
import com.example.mymedicinecabinet.domain.nextDose
import com.example.mymedicinecabinet.domain.recentDoses
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.Calendar

/** Локальные уведомления: сеть и внешний push-сервис не требуются. */
object ReminderScheduler {
    private const val CHANNEL_DOSE = "medicine_doses"
    private const val CHANNEL_STOCK = "medicine_stock"
    private const val ACTION_DOSE_ALARM = "com.example.mymedicinecabinet.DOSE_ALARM"
    private const val ACTION_EXPIRY_ALARM = "com.example.mymedicinecabinet.EXPIRY_ALARM"
    private const val ACTION_RESPONSE = "com.example.mymedicinecabinet.DOSE_RESPONSE"
    private const val EXTRA_MEDICINE = "medicine_id"
    private const val EXTRA_DAY = "day"
    private const val EXTRA_MINUTE = "minute"
    private const val EXTRA_TAKEN = "taken"
    private const val PREFS = "reminders"
    private const val KEY_IDS = "scheduled_ids"
    private val mutex = Mutex()

    fun canPost(context: Context): Boolean =
        (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
            (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).areNotificationsEnabled()

    fun canScheduleExactly(context: Context): Boolean = Build.VERSION.SDK_INT < 31 ||
        (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).canScheduleExactAlarms()

    private fun preferences(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private fun deliveredKey(medicineId: Long, moment: DoseMoment) = "dose_${medicineId}_${moment.day}_${moment.minuteOfDay}"
    private fun expiryKey(medicine: MedicineEntity) = "expiry_${medicine.id}_${medicine.expiryDay}"
    private fun emptyKey(id: Long) = "empty_$id"
    private fun notificationId(key: String): Int = key.hashCode() and Int.MAX_VALUE

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(NotificationChannel(CHANNEL_DOSE, "Приём препаратов", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Напоминания о времени приёма личных препаратов"
        })
        manager.createNotificationChannel(NotificationChannel(CHANNEL_STOCK, "Сроки и остатки", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "Предупреждения о сроке годности и пустых упаковках"
        })
    }

    /** Вызывать после изменений БД, запуска приложения, перезагрузки и смены системного времени. */
    suspend fun reconcile(context: Context, catchUp: Boolean = false) = mutex.withLock {
        val appContext = context.applicationContext
        createChannels(appContext)
        val database = AppDatabase.get(appContext)
        val medicines = database.medicineDao().all()
        val doses = database.plannedDoseDao().all()
        val prefs = preferences(appContext)
        val currentIds = medicines.map { it.id.toString() }.toSet()
        val previousIds = prefs.getStringSet(KEY_IDS, emptySet()).orEmpty().toSet()
        (previousIds - currentIds).mapNotNull { it.toLongOrNull() }.forEach { id ->
            cancelAlarm(appContext, ACTION_DOSE_ALARM, id)
            cancelAlarm(appContext, ACTION_EXPIRY_ALARM, id)
            prefs.edit().remove(emptyKey(id)).apply()
        }
        prefs.edit().putStringSet(KEY_IDS, currentIds).apply()

        val now = Calendar.getInstance()
        val today = DayNumbers.today()
        val minuteNow = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        medicines.forEach { medicine ->
            scheduleExpiry(appContext, medicine, today, now.timeInMillis)
            if (medicine.conditionId != null && medicine.quantity > 0 && medicine.expiryDay >= today) {
                val ownDoses = doses.filter { it.medicineId == medicine.id }
                if (catchUp && canPost(appContext)) {
                    recentDoses(medicine, ownDoses, today, minuteNow).forEach { moment ->
                        showDoseIfNew(appContext, medicine, moment)
                    }
                }
                scheduleDose(appContext, medicine, ownDoses, today, minuteNow)
            } else cancelAlarm(appContext, ACTION_DOSE_ALARM, medicine.id)
            if (medicine.quantity > 0) prefs.edit().remove(emptyKey(medicine.id)).apply()
        }
    }

    private fun scheduleExpiry(context: Context, medicine: MedicineEntity, today: Long, nowMillis: Long) {
        val key = expiryKey(medicine)
        val prefs = preferences(context)
        cancelAlarm(context, ACTION_EXPIRY_ALARM, medicine.id)
        if (prefs.getBoolean(key, false) || today > medicine.expiryDay) return
        val warningDay = expiryWarningDay(medicine)
        if (today >= warningDay) {
            showExpiryIfNew(context, medicine)
            return
        }
        val at = localTimeMillis(warningDay, 9 * 60)
        if (at <= nowMillis) {
            showExpiryIfNew(context, medicine)
            return
        }
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = ACTION_EXPIRY_ALARM
            data = Uri.parse("medcabinet://expiry/${medicine.id}")
            putExtra(EXTRA_MEDICINE, medicine.id)
            putExtra(EXTRA_DAY, medicine.expiryDay)
        }
        scheduleAlarm(context, at, pending(context, intent))
    }

    private fun scheduleDose(context: Context, medicine: MedicineEntity, doses: List<PlannedDoseEntity>, today: Long, minuteNow: Int) {
        cancelAlarm(context, ACTION_DOSE_ALARM, medicine.id)
        val moment = nextDose(medicine, doses, today, minuteNow) ?: return
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = ACTION_DOSE_ALARM
            data = Uri.parse("medcabinet://dose/${medicine.id}")
            putExtra(EXTRA_MEDICINE, medicine.id)
            putExtra(EXTRA_DAY, moment.day)
            putExtra(EXTRA_MINUTE, moment.minuteOfDay)
        }
        scheduleAlarm(context, localTimeMillis(moment.day, moment.minuteOfDay), pending(context, intent))
    }

    private fun scheduleAlarm(context: Context, at: Long, intent: PendingIntent) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (canScheduleExactly(context)) {
            try {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
                return
            } catch (_: SecurityException) { /* Разрешение могло быть отозвано. */ }
        }
        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
    }

    private fun pending(context: Context, intent: Intent): PendingIntent =
        PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    private fun cancelAlarm(context: Context, action: String, id: Long) {
        val type = if (action == ACTION_DOSE_ALARM) "dose" else "expiry"
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            this.action = action
            data = Uri.parse("medcabinet://$type/$id")
        }
        PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)?.let {
            (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(it)
            it.cancel()
        }
    }

    private fun localTimeMillis(day: Long, minute: Int): Long {
        val date = DayNumbers.calendar(day)
        return Calendar.getInstance().apply {
            set(date.get(Calendar.YEAR), date.get(Calendar.MONTH), date.get(Calendar.DAY_OF_MONTH), minute / 60, minute % 60, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    suspend fun onAlarm(context: Context, intent: Intent) {
        val id = intent.getLongExtra(EXTRA_MEDICINE, 0)
        if (id <= 0) return
        val medicine = AppDatabase.get(context).medicineDao().find(id) ?: return
        when (intent.action) {
            ACTION_DOSE_ALARM -> {
                val moment = DoseMoment(intent.getLongExtra(EXTRA_DAY, -1), intent.getIntExtra(EXTRA_MINUTE, -1))
                val time = localTimeMillis(moment.day, moment.minuteOfDay)
                if (medicine.conditionId != null && medicine.quantity > 0 && medicine.expiryDay >= DayNumbers.today() &&
                    hasDoseAt(medicine, AppDatabase.get(context).plannedDoseDao().forMedicine(id), moment) &&
                    time <= System.currentTimeMillis() && System.currentTimeMillis() - time < 24 * 60 * 60 * 1000L) {
                    showDoseIfNew(context, medicine, moment)
                }
                reconcile(context)
            }
            ACTION_EXPIRY_ALARM -> {
                if (medicine.expiryDay == intent.getLongExtra(EXTRA_DAY, -1)) showExpiryIfNew(context, medicine)
                reconcile(context)
            }
        }
    }

    private suspend fun showDoseIfNew(context: Context, medicine: MedicineEntity, moment: DoseMoment) {
        createChannels(context)
        if (!canPost(context)) return
        val key = deliveredKey(medicine.id, moment)
        val prefs = preferences(context)
        if (prefs.getBoolean(key, false)) return
        if (AppDatabase.get(context).doseResponseDao().find(medicine.id, moment.day, moment.minuteOfDay) != null) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val content = NotificationCompat.Builder(context, CHANNEL_DOSE)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.medical_red))
            .setContentTitle("Пора принять: ${medicine.name}")
            .setContentText("Отметьте приём препарата из раздела «Своё»")
            .setStyle(NotificationCompat.BigTextStyle().bigText("Сейчас время приёма «${medicine.name}». Отметьте, приняли ли вы препарат."))
            .setContentIntent(openAppIntent(context))
            .setAutoCancel(false)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .addAction(0, "Принял", responseIntent(context, medicine.id, moment, true))
            .addAction(0, "Не принял", responseIntent(context, medicine.id, moment, false))
            .build()
        manager.notify(notificationId(key), content)
        prefs.edit().putBoolean(key, true).apply()
    }

    private fun showExpiryIfNew(context: Context, medicine: MedicineEntity) {
        createChannels(context)
        if (!canPost(context)) return
        val key = expiryKey(medicine)
        val prefs = preferences(context)
        if (prefs.getBoolean(key, false)) return
        val days = medicine.expiryDay - DayNumbers.today()
        val title = if (medicine.conditionId == null) "Проверьте срок в аптечке" else "Проверьте личный препарат"
        val text = "${medicine.name}: срок годности через $days дн. (${DayNumbers.format(medicine.expiryDay)})"
        val notification = NotificationCompat.Builder(context, CHANNEL_STOCK)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.medical_red))
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openAppIntent(context))
            .setAutoCancel(true)
            .build()
        (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).notify(notificationId(key), notification)
        prefs.edit().putBoolean(key, true).apply()
    }

    fun showEmptyIfNew(context: Context, medicine: MedicineEntity) {
        createChannels(context)
        if (!canPost(context) || medicine.quantity > 0) return
        val key = emptyKey(medicine.id)
        val prefs = preferences(context)
        if (prefs.getBoolean(key, false)) return
        val notification = NotificationCompat.Builder(context, CHANNEL_STOCK)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.medical_red))
            .setContentTitle("Препарат закончился")
            .setContentText("${medicine.name}: остаток 0 ${medicine.unit}")
            .setContentIntent(openAppIntent(context))
            .setAutoCancel(true)
            .build()
        (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).notify(notificationId(key), notification)
        prefs.edit().putBoolean(key, true).apply()
    }

    private fun responseIntent(context: Context, id: Long, moment: DoseMoment, taken: Boolean): PendingIntent {
        val intent = Intent(context, DoseActionReceiver::class.java).apply {
            action = ACTION_RESPONSE
            data = Uri.parse("medcabinet://response/$id/${moment.day}/${moment.minuteOfDay}/$taken")
            putExtra(EXTRA_MEDICINE, id)
            putExtra(EXTRA_DAY, moment.day)
            putExtra(EXTRA_MINUTE, moment.minuteOfDay)
            putExtra(EXTRA_TAKEN, taken)
        }
        return pending(context, intent)
    }

    private fun openAppIntent(context: Context): PendingIntent = PendingIntent.getActivity(
        context, 0, Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    suspend fun onResponse(context: Context, intent: Intent) {
        if (intent.action != ACTION_RESPONSE) return
        val id = intent.getLongExtra(EXTRA_MEDICINE, 0)
        val day = intent.getLongExtra(EXTRA_DAY, -1)
        val minute = intent.getIntExtra(EXTRA_MINUTE, -1)
        if (id <= 0 || day < 0 || minute !in 0..1439) return
        val taken = intent.getBooleanExtra(EXTRA_TAKEN, false)
        val database = AppDatabase.get(context)
        var updated: MedicineEntity? = null
        database.withTransaction {
            val medicine = database.medicineDao().find(id) ?: return@withTransaction
            if (medicine.conditionId == null || !hasDoseAt(medicine, database.plannedDoseDao().forMedicine(id), DoseMoment(day, minute))) return@withTransaction
            val inserted = database.doseResponseDao().insert(DoseResponseEntity(id, day, minute, taken))
            if (inserted != -1L && taken) {
                database.medicineDao().changeQuantity(id, -1)
                updated = database.medicineDao().find(id)
            }
        }
        val key = deliveredKey(id, DoseMoment(day, minute))
        (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(notificationId(key))
        updated?.let { showEmptyIfNew(context, it) }
        reconcile(context)
    }
}
