package com.bahria.degreeplanner.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.bahria.degreeplanner.PlannerApplication
import com.bahria.degreeplanner.data.Course
import com.bahria.degreeplanner.data.CourseStatus
import com.bahria.degreeplanner.databinding.ActivityCourseDetailBinding
import com.bahria.degreeplanner.logic.PlannerLogic

/** Course details, Intent + Bundle navigation, completion, reset and safe delete. */
class CourseDetailActivity : AppCompatActivity() {
    private lateinit var b: ActivityCourseDetailBinding
    private val app get() = application as PlannerApplication
    private var courseId = -1L
    private var current: Course? = null
    private var blockers: List<String> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityCourseDetailBinding.inflate(layoutInflater)
        setContentView(b.root)
        courseId = intent.getLongExtra("course_id", -1L)
        if (courseId < 0L) { finish(); return }
        b.detailToolbar.setNavigationOnClickListener { finish() }
        b.buttonComplete.setOnClickListener {
            if (blockers.isEmpty()) markStatus(CourseStatus.COMPLETED)
            else AlertDialog.Builder(this).setTitle("Prerequisites not completed")
                .setMessage("Missing: ${blockers.joinToString(", ")}. Mark completed anyway (e.g. transferred course credit)?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Mark completed") { _, _ -> markStatus(CourseStatus.COMPLETED) }.show()
        }
        b.buttonReset.setOnClickListener { markStatus(CourseStatus.NOT_TAKEN) }
        b.buttonVisualMap.setOnClickListener {
            startActivity(Intent(this, PrerequisiteMapActivity::class.java).putExtra("course_id", courseId))
        }
        b.buttonEdit.setOnClickListener { startActivity(Intent(this, CourseEditorActivity::class.java).putExtra("course_id", courseId)) }
        b.buttonDelete.setOnClickListener { confirmDelete() }
    }

    override fun onResume() { super.onResume(); reload() }

    private fun reload() {
        app.runDb({ app.database.allCourses() }, { courses ->
            val c = courses.firstOrNull { it.id == courseId }
            if (c == null) { finish(); return@runDb }
            current = c
            blockers = PlannerLogic.missingPrerequisites(c, courses)
            b.detailCode.text = c.code
            b.detailTitle.text = c.title
            val eligibility = if (c.status == CourseStatus.COMPLETED) "Completed"
                else if (blockers.isEmpty()) "Eligible to register" else "Blocked until ${blockers.joinToString(", ")} completed"
            b.detailStatusChip.text = eligibility
            b.detailInfo.text = "Credit hours: ${c.credits}\n" +
                "Category: ${c.category}\n" +
                "Required: ${if (c.required) "Yes" else "No"}\n" +
                "Status: ${c.status.label}\n" +
                "Offered semesters: ${c.offeredIn.sorted().joinToString(", ")}\n" +
                "Prerequisites: ${if (c.prerequisites.isEmpty()) "None" else c.prerequisites.joinToString(", ")}\n" +
                "Eligibility: $eligibility\n" +
                "Prerequisite map:\n${PlannerLogic.prerequisiteTree(c, courses)}" +
                if (c.status == CourseStatus.PLANNED) "\nPlanned term: ${c.plannedTerm}" else ""
            b.buttonComplete.isEnabled = c.status != CourseStatus.COMPLETED
            b.buttonReset.isEnabled = c.status != CourseStatus.NOT_TAKEN
        }, { toast("Could not load course: ${it.message}") })
    }

    private fun markStatus(status: CourseStatus) {
        app.runDb({ app.database.updateStatus(courseId, status) }, { reload() }, { toast("Could not update course: ${it.message}") })
    }

    private fun confirmDelete() {
        val c = current ?: return
        AlertDialog.Builder(this).setTitle("Delete ${c.code}?")
            .setMessage("This permanently removes the course and its saved progress from this device.")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Delete") { _, _ ->
                app.runDb({
                    val others = app.database.allCourses().filter { it.id != courseId }
                    val dependents = others.filter { item -> item.prerequisites.any { it.equals(c.code, ignoreCase = true) } }
                    if (dependents.isNotEmpty()) "Cannot delete: required by ${dependents.joinToString(", ") { it.code }}. Edit those prerequisites first."
                    else if (app.database.deleteCourse(courseId)) null else "Course not found."
                }, { error -> if (error == null) { toast("Course deleted"); finish() } else toast(error) },
                    { toast("Could not delete course: ${it.message}") })
            }.show()
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()
}
