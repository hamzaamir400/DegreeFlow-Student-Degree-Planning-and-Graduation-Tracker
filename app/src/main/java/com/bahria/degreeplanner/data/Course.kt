package com.bahria.degreeplanner.data

enum class CourseStatus(val label: String) {
    NOT_TAKEN("Not taken"), PLANNED("Planned"), COMPLETED("Completed");
    companion object {
        fun fromDatabase(value: String): CourseStatus = entries.firstOrNull { it.name == value } ?: NOT_TAKEN
    }
}

data class Course(
    val id: Long = 0L,
    val code: String,
    val title: String,
    val credits: Int,
    val category: String,
    val prerequisites: List<String> = emptyList(),
    val offeredIn: Set<String> = setOf("Fall", "Spring"),
    val required: Boolean = true,
    val status: CourseStatus = CourseStatus.NOT_TAKEN,
    val plannedTerm: String = ""
)
