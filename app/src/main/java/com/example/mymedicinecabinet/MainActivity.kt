package com.example.mymedicinecabinet

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.fragment.app.commit
import com.example.mymedicinecabinet.ui.HomeFragment
import com.example.mymedicinecabinet.ui.InventoryFragment
import com.example.mymedicinecabinet.ui.MedicineFormFragment
import com.example.mymedicinecabinet.ui.ConditionsFragment
import com.example.mymedicinecabinet.ui.ConditionDetailFragment
import com.example.mymedicinecabinet.ui.ReadinessFragment
import com.example.mymedicinecabinet.ui.MedicineViewModel
import com.example.mymedicinecabinet.notifications.ReminderScheduler
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private lateinit var bottomNavigation: BottomNavigationView
    private val medicineViewModel: MedicineViewModel by viewModels()
    private var askedExactThisSession = false
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        lifecycleScope.launch(Dispatchers.IO) { ReminderScheduler.reconcile(applicationContext, catchUp = true) }
        maybeAskExactForExisting()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("ru"))
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        ReminderScheduler.createChannels(this)
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        lifecycleScope.launch(Dispatchers.IO) { ReminderScheduler.reconcile(applicationContext, catchUp = true) }
        bottomNavigation = findViewById(R.id.bottom_navigation)
        supportFragmentManager.addOnBackStackChangedListener {
            bottomNavigation.visibility = if (supportFragmentManager.backStackEntryCount == 0) View.VISIBLE else View.GONE
        }
        bottomNavigation.setOnItemSelectedListener { item ->
            val fragment = when (item.itemId) {
                R.id.nav_home -> HomeFragment()
                R.id.nav_inventory -> InventoryFragment()
                R.id.nav_personal -> ConditionsFragment()
                else -> return@setOnItemSelectedListener false
            }
            supportFragmentManager.commit { replace(R.id.fragment_container, fragment) }
            true
        }
        if (savedInstanceState == null) bottomNavigation.selectedItemId = R.id.nav_home
        else bottomNavigation.visibility = if (supportFragmentManager.backStackEntryCount == 0) View.VISIBLE else View.GONE
        medicineViewModel.medicines.observe(this) { maybeAskExactForExisting() }
    }

    fun openForm(id: Long = 0, name: String? = null, catalogKey: String? = null, conditionId: Long? = null) {
        supportFragmentManager.commit {
            replace(R.id.fragment_container, MedicineFormFragment.newInstance(id, name, catalogKey, conditionId))
            addToBackStack("medicine_form")
        }
    }

    fun openCondition(conditionId: Long) {
        supportFragmentManager.commit {
            replace(R.id.fragment_container, ConditionDetailFragment.newInstance(conditionId))
            addToBackStack("condition_detail")
        }
    }

    fun openReadiness() {
        supportFragmentManager.commit {
            replace(R.id.fragment_container, ReadinessFragment())
            addToBackStack("readiness")
        }
    }

    fun closeForm() = supportFragmentManager.popBackStack()

    fun askForExactReminders() {
        if (Build.VERSION.SDK_INT < 31 || !ReminderScheduler.canPost(this) || ReminderScheduler.canScheduleExactly(this) || askedExactThisSession) return
        askedExactThisSession = true
        MaterialAlertDialogBuilder(this)
            .setTitle("Точные напоминания")
            .setMessage("Чтобы уведомление о приёме приходило в выбранное время, разрешите приложению точные напоминания в настройках Android.")
            .setNegativeButton("Позже", null)
            .setPositiveButton("Открыть настройки") { _, _ ->
                startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                    data = android.net.Uri.parse("package:$packageName")
                })
            }.show()
    }

    private fun maybeAskExactForExisting() {
        if (medicineViewModel.medicines.value.orEmpty().any { it.conditionId != null }) askForExactReminders()
    }

    override fun onResume() {
        super.onResume()
        if (Build.VERSION.SDK_INT >= 31 && ReminderScheduler.canScheduleExactly(this)) {
            lifecycleScope.launch(Dispatchers.IO) { ReminderScheduler.reconcile(applicationContext) }
        }
    }
}
