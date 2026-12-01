package com.bahria.degreeplanner.logic

import com.bahria.degreeplanner.data.Course
import com.bahria.degreeplanner.data.CourseStatus
import java.util.Locale

/** This file has no Android dependencies and is tested with local JVM unit tests. */
object PlannerLogic {
    private fun key(code: String) = code.trim().uppercase(Locale.ROOT)

    fun completedCredits(courses: List<Course>): Int =
        courses.filter { it.status == CourseStatus.COMPLETED }.sumOf { it.credits }

    fun remainingCredits(courses: List<Course>, target: Int): Int =
        (target - completedCredits(courses)).coerceAtLeast(0)

    fun completionPercent(courses: List<Course>, target: Int): Int =
        if (target <= 0) 0 else ((completedCredits(courses).toDouble() / target) * 100).toInt().coerceIn(0, 100)

    fun remainingRequired(courses: List<Course>): List<Course> =
        courses.filter { it.required && it.status != CourseStatus.COMPLETED }

    fun missingPrerequisites(course: Course, courses: List<Course>): List<String> {
        val completed = courses.filter { it.status == CourseStatus.COMPLETED }.map { key(it.code) }.toSet()
        return course.prerequisites.filter { key(it) !in completed }
    }

    fun eligible(course: Course, courses: List<Course>): Boolean =
        course.status != CourseStatus.COMPLETED && missingPrerequisites(course, courses).isEmpty()

    fun isOffered(course: Course, term: String): Boolean = term in course.offeredIn

    /** Readable prerequisite map, including indirect dependencies. */
    fun prerequisiteTree(course: Course, courses: List<Course>): String {
        if (course.prerequisites.isEmpty()) return "None"
        val byCode = courses.associateBy { key(it.code) }
        val lines = mutableListOf<String>()
        fun add(code: String, depth: Int, ancestry: Set<String>) {
            val current = key(code)
            lines += "${"  ".repeat(depth)}↳ $current"
            if (current in ancestry || depth > 12) return
            for (parent in byCode[current]?.prerequisites.orEmpty()) add(parent, depth + 1, ancestry + current)
        }
        for (parent in course.prerequisites) add(parent, 0, setOf(key(course.code)))
        return lines.joinToString("\n")
    }

    /** Returns a user-readable error or null when the proposed course is valid. */
    fun validateCourse(proposed: Course, existing: List<Course>): String? {
        if (!proposed.code.matches(Regex("[A-Za-z][A-Za-z0-9_-]{1,14}")))
            return "Course code must be 2–15 letters/numbers, starting with a letter."
        if (proposed.title.isBlank()) return "Enter a course title."
        if (proposed.credits !in 1..6) return "Credits must be between 1 and 6."
        if (proposed.offeredIn.isEmpty()) return "Select at least one offered semester."
        if (proposed.status == CourseStatus.PLANNED) {
            if (!proposed.plannedTerm.matches(Regex("(Fall|Spring|Summer) [0-9]{4}")))
                return "Planned semester must look like Fall 2026."
            if (proposed.plannedTerm.substringBefore(" ") !in proposed.offeredIn)
                return "The course is not offered in that planned semester."
        }
        val current = key(proposed.code)
        if (existing.any { it.id != proposed.id && key(it.code) == current })
            return "This course code already exists."
        if (proposed.prerequisites.any { key(it) == current }) return "A course cannot require itself."
        val all = existing.filter { it.id != proposed.id } + proposed
        val byCode = all.associateBy { key(it.code) }
        for (p in proposed.prerequisites) {
            if (key(p) !in byCode) return "Unknown prerequisite: $p. Add that course first."
        }
        if (proposed.prerequisites.map(::key).toSet().size != proposed.prerequisites.size)
            return "Duplicate prerequisite codes are not allowed."

        // Detect any cycle introduced by editing or adding this course.
        val states = mutableMapOf<String, Int>()
        fun walk(code: String): Boolean {
            val n = key(code)
            if (states[n] == 1) return true
            if (states[n] == 2) return false
            states[n] = 1
            for (parent in byCode[n]?.prerequisites.orEmpty()) {
                if (byCode.containsKey(key(parent)) && walk(parent)) return true
            }
            states[n] = 2
            return false
        }
        if (byCode.keys.any { walk(it) }) return "Prerequisites contain a circular dependency."
        return null
    }
}
