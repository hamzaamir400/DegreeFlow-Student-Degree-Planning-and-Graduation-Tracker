package com.bahria.degreeplanner.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.bahria.degreeplanner.PlannerApplication
import com.bahria.degreeplanner.R
import com.bahria.degreeplanner.data.CourseStatus
import com.bahria.degreeplanner.databinding.FragmentAuditBinding
import com.bahria.degreeplanner.logic.DegreeAuditLogic
import com.bahria.degreeplanner.logic.GraduationAudit

class AuditFragment : Fragment() {
    private var _b: FragmentAuditBinding? = null
    private val b get() = _b!!
    private val app get() = requireActivity().application as PlannerApplication

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _b = FragmentAuditBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val openRules = { startActivity(Intent(requireContext(), CategoryRulesActivity::class.java)) }
        b.buttonGoal.setOnClickListener { openRules() }
        b.buttonRules.setOnClickListener { openRules() }
        b.buttonGoal.text = "Edit total + category credit rules"
    }

    override fun onResume() { super.onResume(); reload() }

    private fun reload() {
        app.runDb({
            val courses = app.database.allCourses()
            val audit = DegreeAuditLogic.calculate(courses, app.database.targetCredits(), app.database.categoryRules())
            audit to courses.count { it.status == CourseStatus.PLANNED }
        }, { (audit, plannedCount) ->
            val binding = _b ?: return@runDb
            binding.tvAuditSummary.text = if (audit.complete) "All recorded requirements met!" else "Your graduation checklist"
            binding.textAuditLarge.text = "${audit.earned} / ${audit.totalGoal}"
            binding.auditProgress.progress = if (audit.totalGoal > 0) (audit.earned * 100 / audit.totalGoal).coerceIn(0, 100) else 0
            binding.textRemainingCount.text = "${audit.pendingRequired.size} left"
            binding.tvAuditNumbers.text = "Earned: ${audit.earned} credits   •   Remaining: ${audit.remainingCredits}\n" +
                "Required courses left: ${audit.pendingRequired.size}   •   Planned: $plannedCount\n" +
                "Category targets: ${audit.categories.count { it.isMet }} / ${audit.categories.size} met"
            binding.tvMissingCourses.text = if (audit.pendingRequired.isEmpty()) "All individually required courses in your catalog are completed."
            else audit.pendingRequired.groupBy { it.category }.toSortedMap().entries.joinToString("\n\n") { (category, list) ->
                "$category (${list.size})\n" + list.joinToString("\n") { "• ${it.code} — ${it.title}" }
            }
            renderCategoryCards(audit)
        }, { if (isAdded) Toast.makeText(requireContext(), "Could not calculate audit: ${it.message}", Toast.LENGTH_LONG).show() })
    }

    private fun renderCategoryCards(audit: GraduationAudit) {
        val binding = _b ?: return
        val context = requireContext()
        val density = resources.displayMetrics.density
        fun dp(x: Int) = (density * x).toInt()
        binding.categoryContainer.removeAllViews()
        audit.categories.forEach { rule ->
            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(18), dp(17), dp(18), dp(15))
                background = ContextCompat.getDrawable(context, R.drawable.df_surface)
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) }
            }
            val title = TextView(context).apply {
                text = "${rule.category}   •   ${rule.earned} / ${rule.required} credits"
                textSize = 14f; setTypeface(typeface, android.graphics.Typeface.BOLD)
                setTextColor(ContextCompat.getColor(context, R.color.text))
            }
            val bar = ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply {
                max = 100
                progress = if (rule.required <= 0) 100 else (rule.earned * 100 / rule.required).coerceIn(0, 100)
                progressTintList = android.content.res.ColorStateList.valueOf(ContextCompat.getColor(context, R.color.teal))
                layoutParams = LinearLayout.LayoutParams(-1, dp(7)).apply { topMargin = dp(12) }
            }
            val caption = TextView(context).apply {
                text = if (rule.isMet) "✓ Minimum met" else "${rule.remaining} credits still needed"
                textSize = 12f; setTextColor(ContextCompat.getColor(context, if (rule.isMet) R.color.teal else R.color.muted))
                setPadding(0, dp(10), 0, 0)
            }
            card.addView(title); card.addView(bar); card.addView(caption)
            binding.categoryContainer.addView(card)
        }
    }

    override fun onDestroyView() { _b = null; super.onDestroyView() }
}
