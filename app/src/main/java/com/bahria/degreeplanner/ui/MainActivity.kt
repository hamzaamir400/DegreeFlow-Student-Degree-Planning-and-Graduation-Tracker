package com.bahria.degreeplanner.ui

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.bahria.degreeplanner.R
import com.bahria.degreeplanner.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {
    private lateinit var b: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityMainBinding.inflate(layoutInflater)
        setContentView(b.root)
        b.buttonSettings.setOnClickListener { startActivity(Intent(this, SettingsActivity::class.java)) }
        b.bottomNavigation.setOnItemSelectedListener { item ->
            val screen: Fragment = when(item.itemId) {
                R.id.nav_dashboard -> DashboardFragment()
                R.id.nav_courses -> CoursesFragment()
                R.id.nav_semesters -> SemestersFragment()
                R.id.nav_audit -> AuditFragment()
                else -> DashboardFragment()
            }
            supportFragmentManager.beginTransaction()
                .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
                .replace(R.id.fragmentHost, screen).commit()
            true
        }
        if (savedInstanceState == null) b.bottomNavigation.selectedItemId = R.id.nav_dashboard
    }
    fun navigateTo(destination: Int) { b.bottomNavigation.selectedItemId = destination }
}
