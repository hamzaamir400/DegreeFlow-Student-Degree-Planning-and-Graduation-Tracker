package com.bahria.degreeplanner.logic

import com.bahria.degreeplanner.data.CategoryRule
import com.bahria.degreeplanner.data.Course
import com.bahria.degreeplanner.data.CourseStatus
import java.util.Locale

/** Recommendation engine: does not write to SQLite. Prerequisites must be finished in earlier terms. */
data class RoadmapTerm(val label: String, val courses: List<Course>) {
    val credits: Int get() = courses.sumOf { it.credits }
}

data class RoadmapResult(val terms: List<RoadmapTerm>, val unscheduled: List<Course>, val warnings: List<String>, val targetCredits: Int) {
    val plannedCount: Int get() = terms.sumOf { it.courses.size }
    val plannedCredits: Int get() = terms.sumOf { it.credits }
}

object RoadmapLogic {
    private val termOrder = listOf("Spring", "Summer", "Fall")
    private fun key(s: String) = s.trim().uppercase(Locale.ROOT)

    fun generate(
        courses: List<Course>, targetCredits: Int, rules: List<CategoryRule>,
        startTerm: String, startYear: Int, maxCreditsPerTerm: Int,
        maxTerms: Int = 18
    ): RoadmapResult {
        require(startTerm in termOrder && startYear in 2000..2200)
        require(maxCreditsPerTerm in 1..30 && maxTerms in 1..36)
        val warnings = mutableListOf<String>()
        val byCode = courses.associateBy { key(it.code) }
        val completed = courses.filter { it.status == CourseStatus.COMPLETED }
        val completedCodes = completed.map { key(it.code) }.toMutableSet()
        val nonCompleted = courses.filter { it.status != CourseStatus.COMPLETED }
        val selected = linkedMapOf<String, Course>()
        nonCompleted.filter { it.required }.forEach { selected[key(it.code)] = it }

        // Select additional non-required courses to satisfy category minima and then overall credits.
        val optional = nonCompleted.filterNot { it.required }.sortedWith(compareBy<Course> { it.prerequisites.size }.thenBy { it.code })
        fun projectedCredits(category: String? = null): Int =
            completed.filter { category == null || it.category == category }.sumOf { it.credits } +
                selected.values.filter { category == null || it.category == category }.sumOf { it.credits }

        rules.forEach { rule ->
            optional.filter { it.category == rule.category && key(it.code) !in selected.keys }.forEach { course ->
                if (projectedCredits(rule.category) < rule.minCredits) selected[key(course.code)] = course
            }
            val gap = rule.minCredits - projectedCredits(rule.category)
            if (gap > 0) warnings += "${rule.category}: catalog needs at least $gap more credits to meet its minimum."
        }
        optional.filter { key(it.code) !in selected.keys }.forEach { course ->
            if (projectedCredits() < targetCredits) selected[key(course.code)] = course
        }

        // Add missing prerequisite ancestors where available, even if they are optional.
        fun includeAncestors(course: Course, ancestry: Set<String>) {
            val current = key(course.code)
            if (current in ancestry) { warnings += "Circular prerequisite involving ${course.code}."; return }
            course.prerequisites.forEach { prerequisite ->
                val p = key(prerequisite)
                if (p !in completedCodes) {
                    val parent = byCode[p]
                    if (parent == null) warnings += "${course.code} refers to missing prerequisite $p."
                    else {
                        selected.putIfAbsent(p, parent)
                        includeAncestors(parent, ancestry + current)
                    }
                }
            }
        }
        selected.values.toList().forEach { includeAncestors(it, emptySet()) }

        val remaining = selected.toMutableMap()
        val schedules = mutableListOf<RoadmapTerm>()
        var termIndex = termOrder.indexOf(startTerm)
        var year = startYear
        repeat(maxTerms) {
            if (remaining.isEmpty()) return@repeat
            val termName = termOrder[termIndex]
            val label = "$termName $year"
            val eligible = remaining.values.filter { course ->
                termName in course.offeredIn && course.prerequisites.all { key(it) in completedCodes }
            }.sortedWith(compareByDescending<Course> { it.required }.thenBy { it.prerequisites.size }.thenBy { it.code })
            var credits = 0
            val chosen = mutableListOf<Course>()
            for (course in eligible) {
                if (credits + course.credits <= maxCreditsPerTerm) {
                    chosen += course
                    credits += course.credits
                }
            }
            if (chosen.isNotEmpty()) {
                schedules += RoadmapTerm(label, chosen)
                chosen.forEach { remaining.remove(key(it.code)) }
                // Courses completed in this term satisfy prerequisites starting NEXT term.
                chosen.forEach { completedCodes += key(it.code) }
            }
            termIndex++
            if (termIndex == termOrder.size) { termIndex = 0; year++ }
        }
        if (remaining.isNotEmpty()) warnings += "Some courses could not be placed. Check prerequisites, offerings, and the per-term credit limit."
        if (selected.isEmpty() && completed.sumOf { it.credits } < targetCredits) {
            warnings += "No remaining catalog courses can meet the full credit target. Add course choices."
        }
        val projected = completed.sumOf { it.credits } + schedules.sumOf { it.credits }
        if (projected < targetCredits) warnings += "Projected credits $projected / $targetCredits: add or revise courses before relying on this plan."
        return RoadmapResult(schedules, remaining.values.toList(), warnings.distinct(), targetCredits)
    }
}
