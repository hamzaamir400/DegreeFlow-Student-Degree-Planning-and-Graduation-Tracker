package com.bahria.degreeplanner.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.bahria.degreeplanner.PlannerApplication
import com.bahria.degreeplanner.data.Course
import com.bahria.degreeplanner.data.CourseStatus
import com.bahria.degreeplanner.databinding.FragmentSemestersBinding
import com.bahria.degreeplanner.logic.PlannerLogic
import com.bahria.degreeplanner.reminders.ReminderScheduler
import java.util.Calendar

class SemestersFragment : Fragment() {
    private var _b: FragmentSemestersBinding? = null
    private val b get() = _b!!
    private val app get() = requireActivity().application as PlannerApplication
    private var all = emptyList<Course>()
    private lateinit var adapter: CourseAdapter
    private val permissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) scheduleReminder() else toast("Notification permission is needed for reminders.")
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _b = FragmentSemestersBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        b.inputYear.setText(Calendar.getInstance().get(Calendar.YEAR).toString())
        adapter = CourseAdapter(
            onOpen = { c -> startActivity(Intent(requireContext(), CourseDetailActivity::class.java).putExtra("course_id", c.id)) },
            actionLabel = { c ->
                when {
                    c.status == CourseStatus.PLANNED && c.plannedTerm == selectedSemester() -> "Remove from plan"
                    PlannerLogic.eligible(c, all) -> "Add to plan"
                    else -> null
                }
            },
            onAction = { c -> changePlan(c) },
            eligibilityLabel = { c ->
                val missing = PlannerLogic.missingPrerequisites(c, all)
                if (missing.isEmpty()) "✓ Eligible — all prerequisites completed"
                else "Blocked — complete: ${missing.joinToString(", ")}"
            }
        )
        b.semesterList.layoutManager = LinearLayoutManager(requireContext())
        b.semesterList.adapter = adapter
        b.spinnerTerm.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, listOf("Fall", "Spring", "Summer"))
        b.spinnerTerm.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) = refresh()
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }
        b.inputYear.addTextChangedListener { refresh() }
        b.buttonRoadmap.setOnClickListener { startActivity(Intent(requireContext(), RoadmapActivity::class.java)) }
        b.buttonReminder.setOnClickListener {
            if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else scheduleReminder()
        }
    }

    override fun onResume() { super.onResume(); reload() }

    private fun reload() {
        app.runDb({ app.database.allCourses() }, {
            if (_b == null) return@runDb
            all = it; refresh()
        }, { if (isAdded) toast("Could not load semester: ${it.message}") })
    }

    private fun selectedTerm() = if (_b == null) "Fall" else b.spinnerTerm.selectedItem?.toString() ?: "Fall"
    private fun selectedSemester() = "${selectedTerm()} ${b.inputYear.text.toString().trim()}"
    private fun validYear(): Boolean {
        val year = b.inputYear.text.toString().toIntOrNull() ?: return false
        return year in 2000..2200
    }

    private fun refresh() {
        if (_b == null || !::adapter.isInitialized) return
        val term = selectedTerm()
        val display = all.filter { term in it.offeredIn && it.status != CourseStatus.COMPLETED }
            .sortedWith(compareByDescending<Course> { it.status == CourseStatus.PLANNED && it.plannedTerm == selectedSemester() }.thenBy { it.code })
        val planned = display.filter { it.status == CourseStatus.PLANNED && it.plannedTerm == selectedSemester() }
        val available = display.count { PlannerLogic.eligible(it, all) && it !in planned }
        b.tvSemesterSummary.text = "${selectedSemester()}  •  ${planned.size} courses planned  •  $available more available"
        b.textPlannedCredits.text = "${planned.sumOf { it.credits }} cr"
        b.textEligibleCount.text = "$available eligible"
        adapter.submit(display)
    }

    private fun changePlan(course: Course) {
        if (!validYear()) { toast("Enter a valid 4-digit year (2000–2200)."); return }
        val remove = course.status == CourseStatus.PLANNED && course.plannedTerm == selectedSemester()
        if (!remove && !PlannerLogic.eligible(course, all)) {
            toast("Complete prerequisites before planning this course."); return
        }
        app.runDb({
            app.database.updateStatus(course.id, if (remove) CourseStatus.NOT_TAKEN else CourseStatus.PLANNED,
                if (remove) "" else selectedSemester())
        }, { reload() }, { toast("Could not update semester plan: ${it.message}") })
    }

    private fun scheduleReminder() {
        if (_b == null) return
        if (!validYear()) { toast("Enter a valid year first."); return }
        val semester = selectedSemester()
        app.runDb({ app.database.allCourses().filter { it.status == CourseStatus.PLANNED && it.plannedTerm == semester } }, { planned ->
            if (!isAdded) return@runDb
            if (planned.isEmpty()) toast("Plan at least one course for $semester first.")
            else {
                ReminderScheduler.scheduleTomorrow(requireContext(), semester, planned)
                toast("Reminder scheduled for around 9:00 AM tomorrow.")
            }
        }, { if (isAdded) toast("Could not schedule reminder: ${it.message}") })
    }

    private fun toast(message: String) { if (isAdded) Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show() }
    override fun onDestroyView() { _b = null; super.onDestroyView() }
}
