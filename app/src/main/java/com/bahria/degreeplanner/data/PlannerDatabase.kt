package com.bahria.degreeplanner.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/** Offline SQLite storage. Call all public methods through PlannerApplication.runDb. */
class PlannerDatabase(context: Context) : SQLiteOpenHelper(context, "degree_planner.db", null, 2) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE courses (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            code TEXT NOT NULL UNIQUE COLLATE NOCASE,
            title TEXT NOT NULL,
            credits INTEGER NOT NULL,
            category TEXT NOT NULL,
            prerequisites TEXT NOT NULL,
            offerings TEXT NOT NULL,
            required INTEGER NOT NULL DEFAULT 1,
            status TEXT NOT NULL DEFAULT 'NOT_TAKEN',
            planned_term TEXT NOT NULL DEFAULT ''
        )""".trimIndent())
        db.execSQL("CREATE TABLE settings (name TEXT PRIMARY KEY, value TEXT NOT NULL)")
        db.execSQL("INSERT INTO settings(name, value) VALUES('target_credits', '78')")
        createCategoryRules(db)
        insertDemoCatalog(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) createCategoryRules(db, demoDefaults = false) // Existing curricula get editable blank category minima, preserving saved courses and targets.
    }

    private fun createCategoryRules(db: SQLiteDatabase, demoDefaults: Boolean = true) {
        db.execSQL("CREATE TABLE IF NOT EXISTS category_rules (category TEXT PRIMARY KEY, min_credits INTEGER NOT NULL CHECK(min_credits >= 0))")
        (if (demoDefaults) listOf("Core" to 51, "General" to 21, "Elective" to 6)
        else listOf("Core" to 0, "General" to 0, "Elective" to 0)).forEach { (name, value) ->
            db.execSQL("INSERT OR IGNORE INTO category_rules(category, min_credits) VALUES(?, ?)", arrayOf(name, value))
        }
    }

    fun categoryRules(): List<CategoryRule> {
        val rules = mutableListOf<CategoryRule>()
        readableDatabase.rawQuery("SELECT category, min_credits FROM category_rules ORDER BY CASE category WHEN 'Core' THEN 0 WHEN 'General' THEN 1 ELSE 2 END", null).use { cursor ->
            while (cursor.moveToNext()) rules += CategoryRule(cursor.getString(0), cursor.getInt(1))
        }
        return rules
    }

    fun saveDegreeRules(target: Int, rules: List<CategoryRule>) {
        require(target in 1..300 && rules.isNotEmpty() && rules.sumOf { it.minCredits } <= target)
        require(rules.all { it.minCredits in 0..300 })
        val db = writableDatabase
        db.beginTransaction()
        try {
            rules.forEach { rule ->
                val values = ContentValues().apply { put("category", rule.category); put("min_credits", rule.minCredits) }
                db.insertWithOnConflict("category_rules", null, values, SQLiteDatabase.CONFLICT_REPLACE)
            }
            val setting = ContentValues().apply { put("value", target.toString()) }
            db.update("settings", setting, "name=?", arrayOf("target_credits"))
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    fun saveCategoryRules(rules: List<CategoryRule>) {
        require(rules.isNotEmpty() && rules.all { it.minCredits in 0..300 })
        val db = writableDatabase
        db.beginTransaction()
        try {
            rules.forEach { rule ->
                val values = ContentValues().apply { put("category", rule.category); put("min_credits", rule.minCredits) }
                db.insertWithOnConflict("category_rules", null, values, SQLiteDatabase.CONFLICT_REPLACE)
            }
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    /** Apply a confirmed roadmap atomically. Earlier manual PLANNED statuses are replaced, COMPLETED are never modified. */
    fun applyRoadmap(terms: List<com.bahria.degreeplanner.logic.RoadmapTerm>): Int {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.execSQL("UPDATE courses SET status='NOT_TAKEN', planned_term='' WHERE status='PLANNED'")
            var updated = 0
            for (term in terms) for (course in term.courses) {
                val v = ContentValues().apply { put("status", "PLANNED"); put("planned_term", term.label) }
                updated += db.update("courses", v, "id=? AND status!='COMPLETED'", arrayOf(course.id.toString()))
            }
            db.setTransactionSuccessful()
            return updated
        } finally { db.endTransaction() }
    }

    fun allCourses(): List<Course> {
        val result = mutableListOf<Course>()
        readableDatabase.query("courses", null, null, null, null, null, "code COLLATE NOCASE ASC").use { cursor ->
            val iId = cursor.getColumnIndexOrThrow("id")
            val iCode = cursor.getColumnIndexOrThrow("code")
            val iTitle = cursor.getColumnIndexOrThrow("title")
            val iCredits = cursor.getColumnIndexOrThrow("credits")
            val iCategory = cursor.getColumnIndexOrThrow("category")
            val iPrereqs = cursor.getColumnIndexOrThrow("prerequisites")
            val iOfferings = cursor.getColumnIndexOrThrow("offerings")
            val iRequired = cursor.getColumnIndexOrThrow("required")
            val iStatus = cursor.getColumnIndexOrThrow("status")
            val iPlanned = cursor.getColumnIndexOrThrow("planned_term")
            while (cursor.moveToNext()) {
                result += Course(
                    id = cursor.getLong(iId),
                    code = cursor.getString(iCode),
                    title = cursor.getString(iTitle),
                    credits = cursor.getInt(iCredits),
                    category = cursor.getString(iCategory),
                    prerequisites = parseCsv(cursor.getString(iPrereqs)),
                    offeredIn = parseCsv(cursor.getString(iOfferings)).toSet(),
                    required = cursor.getInt(iRequired) == 1,
                    status = CourseStatus.fromDatabase(cursor.getString(iStatus)),
                    plannedTerm = cursor.getString(iPlanned)
                )
            }
        }
        return result
    }

    fun course(id: Long): Course? = allCourses().firstOrNull { it.id == id }

    private fun values(c: Course) = ContentValues().apply {
        put("code", c.code.trim().uppercase())
        put("title", c.title.trim())
        put("credits", c.credits)
        put("category", c.category)
        put("prerequisites", c.prerequisites.joinToString(",") { it.trim().uppercase() })
        put("offerings", listOf("Fall", "Spring", "Summer").filter { it in c.offeredIn }.joinToString(","))
        put("required", if (c.required) 1 else 0)
        put("status", c.status.name)
        put("planned_term", if (c.status == CourseStatus.PLANNED) c.plannedTerm.trim() else "")
    }

    fun addCourse(course: Course): Long = writableDatabase.insertOrThrow("courses", null, values(course))

    fun updateCourse(course: Course): Boolean =
        writableDatabase.update("courses", values(course), "id=?", arrayOf(course.id.toString())) > 0

    fun updateStatus(id: Long, status: CourseStatus, term: String = ""): Boolean {
        val v = ContentValues().apply {
            put("status", status.name)
            put("planned_term", if (status == CourseStatus.PLANNED) term.trim() else "")
        }
        return writableDatabase.update("courses", v, "id=?", arrayOf(id.toString())) > 0
    }

    fun deleteCourse(id: Long): Boolean =
        writableDatabase.delete("courses", "id=?", arrayOf(id.toString())) > 0

    fun targetCredits(): Int {
        readableDatabase.rawQuery("SELECT value FROM settings WHERE name='target_credits'", null).use { c ->
            return if (c.moveToFirst()) c.getString(0).toIntOrNull() ?: 78 else 78
        }
    }

    fun saveTargetCredits(target: Int) {
        val v = ContentValues().apply { put("value", target.toString()) }
        writableDatabase.update("settings", v, "name=?", arrayOf("target_credits"))
    }

    private fun parseCsv(text: String): List<String> = text.split(",").map { it.trim() }.filter { it.isNotBlank() }

    private fun insertDemoCatalog(db: SQLiteDatabase) {
        // SAMPLE curriculum only, not an official Bahria University degree catalog.
        // 24 required courses (72 credits) + 6 optional elective credits = 78 DEMO credit target.
        data class Seed(val code: String, val title: String, val category: String, val p: String, val offered: String, val required: Boolean = true, val completed: Boolean = false)
        val demo = listOf(
            Seed("CS101", "Introduction to Programming", "Core", "", "Fall,Spring", completed = true),
            Seed("MTH101", "Calculus I", "General", "", "Fall,Spring", completed = true),
            Seed("ENG101", "Academic Writing", "General", "", "Fall,Spring", completed = true),
            Seed("CS102", "Object-Oriented Programming", "Core", "CS101", "Spring"),
            Seed("MTH102", "Discrete Mathematics", "General", "MTH101", "Spring,Fall"),
            Seed("PHY101", "Applied Physics", "General", "", "Spring"),
            Seed("CS201", "Data Structures", "Core", "CS102", "Fall,Spring"),
            Seed("CS202", "Database Systems", "Core", "CS102", "Fall"),
            Seed("CS203", "Digital Logic Design", "Core", "CS101", "Fall"),
            Seed("MTH201", "Linear Algebra", "General", "MTH101", "Fall,Spring"),
            Seed("CS204", "Computer Networks", "Core", "CS203", "Spring"),
            Seed("IT201", "Human Computer Interaction", "Core", "CS102", "Spring,Fall"),
            Seed("CS301", "Operating Systems", "Core", "CS201", "Fall"),
            Seed("CS302", "Software Engineering", "Core", "CS201", "Spring"),
            Seed("CS303", "Artificial Intelligence", "Core", "CS201,MTH201", "Fall"),
            Seed("IT301", "Mobile Application Development", "Core", "CS102", "Fall,Spring"),
            Seed("IT302", "Web Technologies", "Core", "CS102", "Spring"),
            Seed("CS304", "Algorithms", "Core", "CS201", "Spring"),
            Seed("CS401", "Information Security", "Core", "CS204", "Fall"),
            Seed("CS402", "Data Science", "Core", "CS303", "Spring"),
            Seed("CS403", "Final Year Project I", "Core", "CS302", "Fall"),
            Seed("CS404", "Final Year Project II", "Core", "CS403", "Spring"),
            Seed("BUS201", "Entrepreneurship", "General", "", "Fall,Spring"),
            Seed("HUM201", "Professional Ethics", "General", "ENG101", "Spring"),
            Seed("ELC101", "UI Design Elective", "Elective", "IT201", "Summer,Spring", required = false),
            Seed("ELC102", "Cloud Concepts Elective", "Elective", "CS204", "Summer,Fall", required = false)
        )
        for (s in demo) {
            val row = Course(
                code = s.code, title = s.title, credits = 3, category = s.category,
                prerequisites = parseCsv(s.p), offeredIn = parseCsv(s.offered).toSet(),
                required = s.required,
                status = if (s.completed) CourseStatus.COMPLETED else CourseStatus.NOT_TAKEN
            )
            db.insertOrThrow("courses", null, values(row))
        }
    }
}
