package com.bahria.degreeplanner.ui

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.bahria.degreeplanner.PlannerApplication
import com.bahria.degreeplanner.data.Course
import com.bahria.degreeplanner.data.CourseStatus
import com.bahria.degreeplanner.databinding.ActivityCourseEditorBinding
import com.bahria.degreeplanner.logic.PlannerLogic
import java.util.Locale

/** Add/edit UI: validates duplicate codes, missing prerequisites and circular dependencies. */
class CourseEditorActivity : AppCompatActivity() {
    private lateinit var b: ActivityCourseEditorBinding
    private val app get() = application as PlannerApplication
    private var id: Long = -1L
    private val categories = listOf("Core", "General", "Elective")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityCourseEditorBinding.inflate(layoutInflater)
        setContentView(b.root)
        id = intent.getLongExtra("course_id", -1L)
        b.editorToolbar.title = if (id < 0) "Add course" else "Edit course"
        b.editorToolbar.setNavigationOnClickListener { finish() }
        b.editCategory.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, categories)
        b.editStatus.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, CourseStatus.entries.map { it.label })
        b.checkFall.isChecked = true
        b.checkSpring.isChecked = true
        b.editCredits.setText("3")
        if (id >= 0) load()
        b.buttonSave.setOnClickListener { save() }
    }

    private fun load() {
        app.runDb({ app.database.course(id) }, { c ->
            if (c == null) { toast("Course not found"); finish(); return@runDb }
            b.editCode.setText(c.code)
            b.editTitle.setText(c.title)
            b.editCredits.setText(c.credits.toString())
            b.editCategory.setSelection(categories.indexOf(c.category).coerceAtLeast(0))
            b.editPrerequisites.setText(c.prerequisites.joinToString(", "))
            b.checkFall.isChecked = "Fall" in c.offeredIn
            b.checkSpring.isChecked = "Spring" in c.offeredIn
            b.checkSummer.isChecked = "Summer" in c.offeredIn
            b.checkRequired.isChecked = c.required
            b.editStatus.setSelection(CourseStatus.entries.indexOf(c.status).coerceAtLeast(0))
            b.editPlannedTerm.setText(c.plannedTerm)
        }, { toast("Could not load course: ${it.message}") })
    }

    private fun save() {
        val credits = b.editCredits.text.toString().toIntOrNull()
        if (credits == null) { toast("Enter valid credit hours (1–6)."); return }
        val offered = buildSet {
            if (b.checkFall.isChecked) add("Fall")
            if (b.checkSpring.isChecked) add("Spring")
            if (b.checkSummer.isChecked) add("Summer")
        }
        val code = b.editCode.text.toString().trim().uppercase(Locale.ROOT)
        val prerequisites = b.editPrerequisites.text.toString().split(',')
            .map { it.trim().uppercase(Locale.ROOT) }.filter { it.isNotEmpty() }
        val newCourse = Course(
            id = if (id >= 0) id else 0,
            code = code, title = b.editTitle.text.toString().trim(), credits = credits,
            category = categories[b.editCategory.selectedItemPosition.coerceIn(categories.indices)],
            prerequisites = prerequisites, offeredIn = offered,
            required = b.checkRequired.isChecked,
            status = CourseStatus.entries[b.editStatus.selectedItemPosition.coerceIn(CourseStatus.entries.indices)],
            plannedTerm = b.editPlannedTerm.text.toString().trim()
        )
        b.buttonSave.isEnabled = false
        app.runDb({
            val existing = app.database.allCourses()
            val err = PlannerLogic.validateCourse(newCourse, existing)
            if (err != null) err else {
                val previous = existing.firstOrNull { it.id == id }
                val oldCode = previous?.code
                val referenced = oldCode != null && oldCode != newCourse.code &&
                    existing.any { item -> item.id != id && item.prerequisites.any { p -> p.equals(oldCode, ignoreCase = true) } }
                when {
                    referenced -> "Cannot rename this course while other courses depend on its code. Edit their prerequisites first."
                    id >= 0 && !app.database.updateCourse(newCourse) -> "Course no longer exists."
                    id >= 0 -> null
                    else -> { app.database.addCourse(newCourse); null }
                }
            }
        }, { error ->
            b.buttonSave.isEnabled = true
            if (error == null) { toast("Course saved offline"); finish() } else toast(error)
        }, { error ->
            b.buttonSave.isEnabled = true
            toast("Could not save course: ${error.message}")
        })
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()
}
