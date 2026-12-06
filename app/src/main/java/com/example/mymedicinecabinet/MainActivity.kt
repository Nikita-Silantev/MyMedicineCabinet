package com.example.mymedicinecabinet

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.fragment.app.commit
import com.example.mymedicinecabinet.ui.HomeFragment
import com.example.mymedicinecabinet.ui.InventoryFragment
import com.example.mymedicinecabinet.ui.MedicineFormFragment
import com.example.mymedicinecabinet.ui.ConditionsFragment
import com.example.mymedicinecabinet.ui.ConditionDetailFragment
import com.google.android.material.bottomnavigation.BottomNavigationView

class MainActivity : AppCompatActivity() {
    private lateinit var bottomNavigation: BottomNavigationView

    override fun onCreate(savedInstanceState: Bundle?) {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("ru"))
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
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

    fun closeForm() = supportFragmentManager.popBackStack()
}
