package com.bahria.degreeplanner.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.bahria.degreeplanner.PlannerApplication
import com.bahria.degreeplanner.data.Course
import com.bahria.degreeplanner.data.CourseStatus
import com.bahria.degreeplanner.databinding.FragmentCoursesBinding
import com.bahria.degreeplanner.logic.PlannerLogic
import com.google.android.material.chip.Chip

class CoursesFragment : Fragment() {
    private var _b: FragmentCoursesBinding? = null
    private val b get() = _b!!
    private val app get() = requireActivity().application as PlannerApplication
    private var all = emptyList<Course>()
    private lateinit var courseAdapter: CourseAdapter
    private var selectedFilter = 0
    private var catalogLoaded = false

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _b = FragmentCoursesBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        courseAdapter = CourseAdapter(
            onOpen = { course ->
                val detail = Intent(requireContext(), CourseDetailActivity::class.java)
                    .putExtra("course_id", course.id)
                startActivity(detail)
            },
            eligibilityLabel = { course ->
                val missing = PlannerLogic.missingPrerequisites(course, all)
                if (course.status != CourseStatus.COMPLETED && missing.isNotEmpty()) {
                    "Blocked · Needs ${missing.joinToString(", ")}"
                } else {
                    null
                }
            }
        )
        b.courseList.layoutManager = LinearLayoutManager(requireContext())
        b.courseList.adapter = courseAdapter

        val labels = listOf("All", "Not taken", "Planned", "Completed", "Required", "Optional")
        val chipIds = labels.map { label ->
            val chip = Chip(requireContext(), null, com.google.android.material.R.attr.chipStyle).apply {
                id = View.generateViewId()
                text = label
                isCheckable = true
            }
            b.courseFilters.addView(chip)
            chip.id
        }
        b.courseFilters.check(chipIds[selectedFilter])
        b.courseFilters.setOnCheckedStateChangeListener { _, checkedIds ->
            val index = chipIds.indexOf(checkedIds.firstOrNull())
            if (index >= 0) {
                selectedFilter = index
                applyFilters()
            }
        }
        b.searchCourses.addTextChangedListener { applyFilters() }
        b.buttonCatalogMap.setOnClickListener { startActivity(Intent(requireContext(), PrerequisiteMapActivity::class.java)) }
        b.buttonAdd.setOnClickListener { startActivity(Intent(requireContext(), CourseEditorActivity::class.java)) }
    }

    override fun onResume() {
        super.onResume()
        app.runDb({ app.database.allCourses() }, {
            if (_b == null) return@runDb
            all = it
            catalogLoaded = true
            applyFilters()
        }, { if (isAdded) Toast.makeText(requireContext(), "Could not load courses: ${it.message}", Toast.LENGTH_LONG).show() })
    }

    private fun applyFilters() {
        if (_b == null || !::courseAdapter.isInitialized || !catalogLoaded) return
        val q = b.searchCourses.text.toString().trim()
        val filter = selectedFilter
        val shown = all.filter { course ->
            val matchesText = q.isEmpty() || course.code.contains(q, ignoreCase = true) || course.title.contains(q, ignoreCase = true)
            val matchesStatus = when (filter) {
                1 -> course.status == CourseStatus.NOT_TAKEN
                2 -> course.status == CourseStatus.PLANNED
                3 -> course.status == CourseStatus.COMPLETED
                4 -> course.required
                5 -> !course.required
                else -> true
            }
            matchesText && matchesStatus
        }
        b.tvCount.text = if (shown.size == 1) "1 course" else "${shown.size} courses"
        b.courseEmpty.isVisible = shown.isEmpty()
        b.courseEmpty.text = if (all.isEmpty()) "Your catalog is empty. Tap Add course to get started."
        else "No matching courses. Try another search or filter."
        courseAdapter.submit(shown)
    }

    override fun onDestroyView() { _b = null; super.onDestroyView() }
}
