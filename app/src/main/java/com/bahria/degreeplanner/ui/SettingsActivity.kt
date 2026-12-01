package com.bahria.degreeplanner.ui

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import com.bahria.degreeplanner.R
import com.bahria.degreeplanner.databinding.ActivitySettingsBinding

class SettingsActivity : AppCompatActivity() {
    private lateinit var b: ActivitySettingsBinding
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(b.root)
        val prefs = getSharedPreferences("degreeflow_user", MODE_PRIVATE)
        b.settingsToolbar.setNavigationOnClickListener { finish() }
        b.inputName.setText(prefs.getString("student_name", "Student"))
        when (prefs.getInt("ui_theme", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)) {
            AppCompatDelegate.MODE_NIGHT_NO -> b.themeLight.isChecked = true
            AppCompatDelegate.MODE_NIGHT_YES -> b.themeDark.isChecked = true
            else -> b.themeSystem.isChecked = true
        }
        b.saveSettings.setOnClickListener {
            val name = b.inputName.text.toString().trim().ifEmpty { "Student" }.take(36)
            val mode = when (b.themeGroup.checkedRadioButtonId) {
                R.id.themeLight -> AppCompatDelegate.MODE_NIGHT_NO
                R.id.themeDark -> AppCompatDelegate.MODE_NIGHT_YES
                else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            }
            prefs.edit().putString("student_name", name).putInt("ui_theme", mode).apply()
            if (AppCompatDelegate.getDefaultNightMode() != mode) AppCompatDelegate.setDefaultNightMode(mode)
            Toast.makeText(this, "Preferences saved", Toast.LENGTH_SHORT).show()
            finish()
        }
    }
}
