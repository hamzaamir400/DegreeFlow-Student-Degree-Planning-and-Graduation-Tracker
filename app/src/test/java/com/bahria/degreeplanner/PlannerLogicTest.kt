package com.bahria.degreeplanner

import com.bahria.degreeplanner.data.Course
import com.bahria.degreeplanner.data.CourseStatus
import com.bahria.degreeplanner.logic.PlannerLogic
import org.junit.Assert.*
import org.junit.Test

class PlannerLogicTest {
    private val first = Course(id = 1, code = "CS101", title = "Intro", credits = 3, category = "Core", status = CourseStatus.COMPLETED)
    private val next = Course(id = 2, code = "CS102", title = "OOP", credits = 3, category = "Core", prerequisites = listOf("CS101"))

    @Test fun calculatesCreditsAndPercent() {
        assertEquals(3, PlannerLogic.completedCredits(listOf(first, next)))
        assertEquals(9, PlannerLogic.remainingCredits(listOf(first, next), 12))
        assertEquals(25, PlannerLogic.completionPercent(listOf(first, next), 12))
    }

    @Test fun checksPrerequisites() {
        assertTrue(PlannerLogic.eligible(next, listOf(first, next)))
        assertFalse(PlannerLogic.eligible(next, listOf(first.copy(status = CourseStatus.NOT_TAKEN), next)))
    }

    @Test fun preventsUnknownPrerequisitesAndCycles() {
        assertNotNull(PlannerLogic.validateCourse(next.copy(prerequisites = listOf("MISSING")), listOf(first)))
        val circular = first.copy(prerequisites = listOf("CS102"))
        assertNotNull(PlannerLogic.validateCourse(circular, listOf(first, next)))
    }

    @Test fun verifiesRemainingRequired() {
        assertEquals(listOf(next), PlannerLogic.remainingRequired(listOf(first, next)))
    }
}
