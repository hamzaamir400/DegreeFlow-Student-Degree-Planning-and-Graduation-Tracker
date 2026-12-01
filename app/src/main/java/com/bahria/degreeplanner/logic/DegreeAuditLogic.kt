package com.bahria.degreeplanner.logic

import com.bahria.degreeplanner.data.CategoryRule
import com.bahria.degreeplanner.data.Course
import com.bahria.degreeplanner.data.CourseStatus

data class CategoryProgress(val category: String, val earned: Int, val required: Int) {
    val remaining: Int get() = (required - earned).coerceAtLeast(0)
    val isMet: Boolean get() = earned >= required
}

data class GraduationAudit(
    val earned: Int,
    val totalGoal: Int,
    val pendingRequired: List<Course>,
    val categories: List<CategoryProgress>
) {
    val remainingCredits: Int get() = (totalGoal - earned).coerceAtLeast(0)
    val complete: Boolean get() = remainingCredits == 0 && pendingRequired.isEmpty() && categories.all { it.isMet }
}

object DegreeAuditLogic {
    fun calculate(courses: List<Course>, targetCredits: Int, rules: List<CategoryRule>): GraduationAudit {
        val completed = courses.filter { it.status == CourseStatus.COMPLETED }
        val categoryProgress = rules.map { rule ->
            CategoryProgress(rule.category, completed.filter { it.category == rule.category }.sumOf { it.credits }, rule.minCredits)
        }
        return GraduationAudit(
            earned = completed.sumOf { it.credits }, totalGoal = targetCredits,
            pendingRequired = courses.filter { it.required && it.status != CourseStatus.COMPLETED },
            categories = categoryProgress
        )
    }
}
