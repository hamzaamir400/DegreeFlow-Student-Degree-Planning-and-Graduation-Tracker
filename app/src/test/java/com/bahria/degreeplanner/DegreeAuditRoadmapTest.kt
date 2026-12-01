package com.bahria.degreeplanner

import com.bahria.degreeplanner.data.CategoryRule
import com.bahria.degreeplanner.data.Course
import com.bahria.degreeplanner.data.CourseStatus
import com.bahria.degreeplanner.logic.DegreeAuditLogic
import com.bahria.degreeplanner.logic.RoadmapLogic
import org.junit.Assert.*
import org.junit.Test

class DegreeAuditRoadmapTest {
    private val cs101 = Course(id=1, code="CS101", title="Intro", credits=3, category="Core", status=CourseStatus.COMPLETED)
    private val cs102 = Course(id=2, code="CS102", title="OOP", credits=3, category="Core", prerequisites=listOf("CS101"), offeredIn=setOf("Spring"))
    private val cs201 = Course(id=3, code="CS201", title="Data Structures", credits=3, category="Core", prerequisites=listOf("CS102"), offeredIn=setOf("Fall"))
    private val opt = Course(id=4, code="EL101", title="Elective", credits=3, category="Elective", required=false, offeredIn=setOf("Summer"))

    @Test fun auditRequiresTotalCategoryAndRequiredCourses() {
        val catalog = listOf(cs101, cs102, cs201, opt)
        val audit = DegreeAuditLogic.calculate(catalog, 12, listOf(CategoryRule("Core",9), CategoryRule("Elective",3)))
        assertFalse(audit.complete)
        assertEquals(9, audit.remainingCredits)
        assertEquals(2, audit.pendingRequired.size)
        assertEquals(3, audit.categories.first().earned)
        assertEquals(6, audit.categories.first().remaining)
    }

    @Test fun auditRequiresEachCategoryEvenWhenTotalCreditsMet() {
        val catalog = listOf(cs101, cs102.copy(status=CourseStatus.COMPLETED), cs201.copy(status=CourseStatus.COMPLETED))
        val audit = DegreeAuditLogic.calculate(catalog, 9, listOf(CategoryRule("Core",9), CategoryRule("Elective",3)))
        assertFalse(audit.complete)
    }

    @Test fun roadmapRespectsPrerequisitesOfferingsAndCategoryElectives() {
        val result = RoadmapLogic.generate(listOf(cs101, cs102, cs201, opt), 12,
            listOf(CategoryRule("Core",9), CategoryRule("Elective",3)), "Fall", 2026, 6)
        assertTrue(result.unscheduled.isEmpty())
        assertTrue(result.warnings.isEmpty())
        val codeToTerm = result.terms.flatMapIndexed { i, term -> term.courses.map { it.code to i } }.toMap()
        assertTrue(codeToTerm.getValue("CS102") < codeToTerm.getValue("CS201"))
        assertTrue(result.terms.any { it.label.startsWith("Summer") && it.courses.any { c -> c.code == "EL101" } })
    }

    @Test fun roadmapWarnsOnMissingRequiredPrerequisite() {
        val missing = cs201.copy(prerequisites=listOf("UNKNOWN"))
        val result = RoadmapLogic.generate(listOf(cs101,missing),6, listOf(CategoryRule("Core",6)), "Fall", 2026, 6)
        assertTrue(result.unscheduled.isNotEmpty())
        assertTrue(result.warnings.any { it.contains("missing prerequisite", ignoreCase=true) })
    }

    @Test fun roadmapNeverPlacesPrerequisitesInSameSemester() {
        val p1 = cs102.copy(offeredIn=setOf("Fall","Spring"))
        val p2 = cs201.copy(offeredIn=setOf("Fall","Spring"))
        val result = RoadmapLogic.generate(listOf(cs101,p1,p2),9, listOf(CategoryRule("Core",9)), "Fall", 2026, 15)
        val i1 = result.terms.indexOfFirst { it.courses.any { c -> c.code == "CS102" } }
        val i2 = result.terms.indexOfFirst { it.courses.any { c -> c.code == "CS201" } }
        assertTrue(i2 > i1)
    }
}
