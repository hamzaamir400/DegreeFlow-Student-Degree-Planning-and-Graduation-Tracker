package com.bahria.degreeplanner.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.bahria.degreeplanner.PlannerApplication
import com.bahria.degreeplanner.R
import com.bahria.degreeplanner.data.Course
import com.bahria.degreeplanner.data.CourseStatus
import com.bahria.degreeplanner.databinding.FragmentDashboardBinding
import com.bahria.degreeplanner.logic.PlannerLogic
import java.util.Calendar

class DashboardFragment : Fragment() {
    private var _b: FragmentDashboardBinding? = null
    private val b get() = _b!!
    private val app get() = requireActivity().application as PlannerApplication

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _b = FragmentDashboardBinding.inflate(inflater, container, false)
        return b.root
    }
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        b.buttonViewCourses.setOnClickListener { (activity as? MainActivity)?.navigateTo(R.id.nav_courses) }
        b.buttonDashboardRoadmap.setOnClickListener { startActivity(Intent(requireContext(), RoadmapActivity::class.java)) }
        b.buttonStartPlan.setOnClickListener { (activity as? MainActivity)?.navigateTo(R.id.nav_semesters) }
    }
    override fun onResume() {
        super.onResume()
        val prefs = requireContext().getSharedPreferences("degreeflow_user", android.content.Context.MODE_PRIVATE)
        val name = prefs.getString("student_name", "Student") ?: "Student"
        b.textWelcome.text = "You've got this, $name."
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        b.textGreeting.text = when (hour) {
            in 5..11 -> "GOOD MORNING"
            in 12..16 -> "GOOD AFTERNOON"
            else -> "GOOD EVENING"
        }
        app.runDb({ Pair(app.database.allCourses(), app.database.targetCredits()) }, { (courses, target) ->
            val binding = _b ?: return@runDb
            val percent = PlannerLogic.completionPercent(courses, target)
            val completed = PlannerLogic.completedCredits(courses)
            binding.tvPercent.text = "$percent%"
            binding.degreeRing.setProgress(percent)
            binding.progressCredits.progress = percent
            binding.tvCreditSummary.text = "$completed credits earned  •  ${PlannerLogic.remainingCredits(courses, target)} credits to go"
            binding.tvCompleted.text = courses.count { it.status == CourseStatus.COMPLETED }.toString()
            binding.tvPending.text = courses.count { it.status == CourseStatus.NOT_TAKEN }.toString()
            binding.tvPlanned.text = courses.count { it.status == CourseStatus.PLANNED }.toString()
            binding.tvRemaining.text = PlannerLogic.remainingRequired(courses).size.toString()
            val eligible = courses.filter { it.status == CourseStatus.NOT_TAKEN && PlannerLogic.eligible(it, courses) }.take(4)
            displayRecommendations(eligible)
        }, { if (isAdded) Toast.makeText(requireContext(), "Dashboard unavailable: ${it.message}", Toast.LENGTH_LONG).show() })
    }
    private fun displayRecommendations(courses: List<Course>) {
        if (_b == null) return
        b.eligibleContainer.removeAllViews()
        if (courses.isEmpty()) {
            b.tvEligible.visibility = View.VISIBLE
            b.tvEligible.text = "No new eligible courses found. Review your course catalog."
            return
        }
        b.tvEligible.visibility = View.GONE
        val density = resources.displayMetrics.density
        for (course in courses) {
            val row = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.CENTER_VERTICAL
                setPadding((17 * density).toInt(), (15 * density).toInt(), (17 * density).toInt(), (15 * density).toInt())
                background = ContextCompat.getDrawable(requireContext(), R.drawable.df_surface)
                val params = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                params.bottomMargin = (10 * density).toInt()
                layoutParams = params
                isClickable = true
                isFocusable = true
                setOnClickListener { startActivity(Intent(requireContext(), CourseDetailActivity::class.java).putExtra("course_id", course.id)) }
            }
            val code = TextView(requireContext()).apply {
                text = course.code.take(5)
                textSize = 11f
                setTextColor(ContextCompat.getColor(requireContext(), R.color.teal))
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                gravity = android.view.Gravity.CENTER
                background = ContextCompat.getDrawable(requireContext(), R.drawable.df_green)
                layoutParams = LinearLayout.LayoutParams((61 * density).toInt(), (45 * density).toInt())
            }
            val details = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                val params = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                params.leftMargin = (12 * density).toInt()
                layoutParams = params
            }
            details.addView(TextView(requireContext()).apply {
                text = course.title
                textSize = 13f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setTextColor(ContextCompat.getColor(requireContext(), R.color.text))
                maxLines = 2
            })
            details.addView(TextView(requireContext()).apply {
                text = "${course.credits} credits  •  ${course.category}"
                textSize = 11f
                setTextColor(ContextCompat.getColor(requireContext(), R.color.muted))
            })
            row.addView(code)
            row.addView(details)
            row.addView(TextView(requireContext()).apply {
                text = "›"
                textSize = 27f
                setTextColor(ContextCompat.getColor(requireContext(), R.color.teal))
            })
            b.eligibleContainer.addView(row)
        }
    }
    override fun onDestroyView() { _b = null; super.onDestroyView() }
}



