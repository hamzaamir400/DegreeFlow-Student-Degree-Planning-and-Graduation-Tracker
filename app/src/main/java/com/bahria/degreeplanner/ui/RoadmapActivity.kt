package com.bahria.degreeplanner.ui

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.bahria.degreeplanner.PlannerApplication
import com.bahria.degreeplanner.R
import com.bahria.degreeplanner.databinding.ActivityRoadmapBinding
import com.bahria.degreeplanner.logic.RoadmapLogic
import com.bahria.degreeplanner.logic.RoadmapResult
import java.util.Calendar

/** Multi-term roadmap preview; only writes to database following explicit user confirmation. */
class RoadmapActivity : AppCompatActivity() {
    private lateinit var b: ActivityRoadmapBinding
    private val app get() = application as PlannerApplication
    private var preview: RoadmapResult? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityRoadmapBinding.inflate(layoutInflater)
        setContentView(b.root)
        b.roadmapToolbar.setNavigationOnClickListener { finish() }
        b.spinnerStartTerm.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, listOf("Fall", "Spring", "Summer"))
        b.inputStartYear.setText(Calendar.getInstance().get(Calendar.YEAR).toString())
        b.inputCreditLimit.setText("15")
        b.buttonGenerate.setOnClickListener { generate() }
        b.buttonApply.setOnClickListener { apply() }
        b.buttonApply.visibility = View.GONE
        b.textWarning.text = "Generate a preview to see courses distributed across future semesters. Your saved plan will not change until you confirm."
    }

    private fun generate() {
        val year = b.inputStartYear.text.toString().toIntOrNull()
        val limit = b.inputCreditLimit.text.toString().toIntOrNull()
        if (year == null || year !in 2000..2200 || limit == null || limit !in 3..30) {
            toast("Enter a valid year and credit limit between 3 and 30.")
            return
        }
        b.buttonGenerate.isEnabled = false
        b.buttonApply.visibility = View.GONE
        preview = null
        val startTerm = b.spinnerStartTerm.selectedItem.toString()
        app.runDb({
            RoadmapLogic.generate(app.database.allCourses(), app.database.targetCredits(), app.database.categoryRules(), startTerm, year, limit)
        }, { result ->
            b.buttonGenerate.isEnabled = true
            preview = result
            render(result)
        }, { b.buttonGenerate.isEnabled = true; toast("Could not generate plan: ${it.message}") })
    }

    private fun render(result: RoadmapResult) {
        b.termsContainer.removeAllViews()
        b.textOverview.text = "${result.terms.size} terms  •  ${result.plannedCount} courses  •  ${result.plannedCredits} planned credits"
        b.textWarning.text = buildString {
            append("Courses are scheduled only after their prerequisites, and only in offered terms. Existing manual plans are replaced ONLY if you apply this preview.")
            if (result.warnings.isNotEmpty()) {
                append("\n\nReview before applying:\n")
                append(result.warnings.joinToString("\n") { "• $it" })
            }
            if (result.unscheduled.isNotEmpty()) append("\n\nUnscheduled: ${result.unscheduled.joinToString { it.code }}")
        }
        result.terms.forEachIndexed { index, term ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = ContextCompat.getDrawable(this@RoadmapActivity, R.drawable.df_surface)
                setPadding(dp(20), dp(19), dp(20), dp(17))
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) }
            }
            card.addView(label("TERM ${index + 1}   •   ${term.label}", 12f, R.color.teal, true))
            card.addView(label("${term.credits} credits  •  ${term.courses.size} courses", 15f, R.color.text, true).apply {
                setPadding(0, dp(6), 0, dp(10))
            })
            term.courses.forEach { course ->
                card.addView(label("${course.code}  ·  ${course.title}  (${course.credits} cr)", 13f, R.color.muted, false).apply {
                    setPadding(0, dp(5), 0, dp(5))
                })
            }
            b.termsContainer.addView(card)
        }
        b.buttonApply.visibility = if (result.terms.isNotEmpty() && result.unscheduled.isEmpty() && result.warnings.isEmpty()) View.VISIBLE else View.GONE
        if (result.terms.isEmpty()) b.termsContainer.addView(label("No new courses could be scheduled. Review catalog prerequisites and degree requirements.", 14f, R.color.muted, false))
    }

    private fun apply() {
        val plan = preview ?: return
        if (plan.unscheduled.isNotEmpty() || plan.warnings.isNotEmpty()) { toast("Resolve roadmap warnings before applying."); return }
        AlertDialog.Builder(this).setTitle("Apply recommended roadmap?")
            .setMessage("This replaces all currently planned semester assignments with this preview. Completed courses and course details will not be changed.")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Apply roadmap") { _, _ ->
                b.buttonApply.isEnabled = false
                app.runDb({ app.database.applyRoadmap(plan.terms) }, { count ->
                    toast("Saved $count planned courses to SQLite")
                    finish()
                }, { b.buttonApply.isEnabled = true; toast("Could not apply roadmap: ${it.message}") })
            }.show()
    }

    private fun label(value: String, sp: Float, color: Int, bold: Boolean) = TextView(this).apply {
        text = value; textSize = sp; setTextColor(ContextCompat.getColor(this@RoadmapActivity, color))
        if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
    }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun toast(value: String) = Toast.makeText(this, value, Toast.LENGTH_LONG).show()
}
