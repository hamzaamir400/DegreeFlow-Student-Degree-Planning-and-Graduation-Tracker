package com.bahria.degreeplanner.ui

import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.bahria.degreeplanner.PlannerApplication
import com.bahria.degreeplanner.data.Course
import com.bahria.degreeplanner.data.CourseStatus
import com.bahria.degreeplanner.databinding.ActivityPrerequisiteMapBinding
import com.bahria.degreeplanner.logic.PlannerLogic

/** Graphical map for a selectable root course; vertically and horizontally scrollable. */
class PrerequisiteMapActivity : AppCompatActivity() {
    private lateinit var b: ActivityPrerequisiteMapBinding
    private val app get() = application as PlannerApplication
    private var catalog: List<Course> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityPrerequisiteMapBinding.inflate(layoutInflater)
        setContentView(b.root)
        b.mapToolbar.setNavigationOnClickListener { finish() }
        b.spinnerCourse.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                catalog.getOrNull(position)?.let { show(it) }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }
        app.runDb({ app.database.allCourses() }, { courses ->
            catalog = courses
            if (courses.isEmpty()) { b.graphSummary.text = "No courses yet. Add courses to your catalog."; return@runDb }
            b.spinnerCourse.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, courses.map { "${it.code}  ·  ${it.title}" })
            val id = intent.getLongExtra("course_id", -1L)
            val position = courses.indexOfFirst { it.id == id }.coerceAtLeast(0)
            b.spinnerCourse.setSelection(position)
            show(courses[position])
        }, { Toast.makeText(this, "Map unavailable: ${it.message}", Toast.LENGTH_LONG).show() })
    }
    private fun show(course: Course) {
        b.graph.setCourse(course, catalog)
        b.graphSummary.text = "${course.code} • ${course.title}\n" +
            "Prerequisites: ${if (course.prerequisites.isEmpty()) "None" else course.prerequisites.joinToString()}\n" +
            "Status: ${course.status.label} • ${if (PlannerLogic.eligible(course, catalog) || course.status == CourseStatus.COMPLETED) "Eligible / completed" else "Missing: ${PlannerLogic.missingPrerequisites(course, catalog).joinToString()}"}"
        b.graphHorizontal.fullScroll(View.FOCUS_LEFT)
    }
}
