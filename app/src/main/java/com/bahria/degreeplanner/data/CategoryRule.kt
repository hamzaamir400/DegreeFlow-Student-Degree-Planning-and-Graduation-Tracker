package com.bahria.degreeplanner.data

/** Per-category minimum completed credits. Students enter the rules for their own degree. */
data class CategoryRule(val category: String, val minCredits: Int)
