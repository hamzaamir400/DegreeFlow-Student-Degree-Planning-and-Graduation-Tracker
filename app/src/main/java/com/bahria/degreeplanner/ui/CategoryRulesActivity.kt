package com.bahria.degreeplanner.ui

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.bahria.degreeplanner.PlannerApplication
import com.bahria.degreeplanner.data.CategoryRule
import com.bahria.degreeplanner.databinding.ActivityCategoryRulesBinding

/** Users configure their own curriculum's total and category minima, saved offline in SQLite. */
class CategoryRulesActivity : AppCompatActivity() {
    private lateinit var b: ActivityCategoryRulesBinding
    private val app get() = application as PlannerApplication

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityCategoryRulesBinding.inflate(layoutInflater)
        setContentView(b.root)
        b.rulesToolbar.setNavigationOnClickListener { finish() }
        app.runDb({ app.database.targetCredits() to app.database.categoryRules() }, { (goal, rules) ->
            b.inputTotal.setText(goal.toString())
            b.inputCore.setText((rules.find { it.category == "Core" }?.minCredits ?: 0).toString())
            b.inputGeneral.setText((rules.find { it.category == "General" }?.minCredits ?: 0).toString())
            b.inputElective.setText((rules.find { it.category == "Elective" }?.minCredits ?: 0).toString())
        }, { toast("Cannot load degree rules: ${it.message}") })
        b.buttonSaveRules.setOnClickListener { save() }
    }

    private fun save() {
        val total = b.inputTotal.text.toString().toIntOrNull()
        val core = b.inputCore.text.toString().toIntOrNull()
        val general = b.inputGeneral.text.toString().toIntOrNull()
        val elective = b.inputElective.text.toString().toIntOrNull()
        if (total == null || total !in 1..300 || listOf(core, general, elective).any { it == null || it !in 0..300 }) {
            toast("Enter a total of 1–300 and category minima of 0–300 credits.")
            return
        }
        val rules = listOf(CategoryRule("Core", core!!), CategoryRule("General", general!!), CategoryRule("Elective", elective!!))
        if (rules.sumOf { it.minCredits } > total) {
            toast("Category minimum credits cannot exceed the overall credit target.")
            return
        }
        b.buttonSaveRules.isEnabled = false
        app.runDb({
            app.database.saveDegreeRules(total, rules)
        }, { toast("Degree rules saved offline"); finish() }, { b.buttonSaveRules.isEnabled = true; toast("Could not save: ${it.message}") })
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()
}
