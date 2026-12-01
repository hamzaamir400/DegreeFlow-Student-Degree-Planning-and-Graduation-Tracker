package com.bahria.degreeplanner.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import com.bahria.degreeplanner.data.Course
import com.bahria.degreeplanner.data.CourseStatus
import java.util.Locale
import kotlin.math.max

/** Custom Canvas visualization of a selected course and ALL reachable prerequisite ancestors. */
class PrerequisiteGraphView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val nodes = linkedMapOf<String, Course>()
    private val depth = mutableMapOf<String, Int>()
    private val coordinates = mutableMapOf<String, Pair<Float, Float>>()
    private var targetCode = ""
    private val nodeWidth = d(154)
    private val nodeHeight = d(77)
    private val colGap = d(22)
    private val rowGap = d(132)
    private var drawnWidth = d(390)
    private var drawnHeight = d(300)

    fun setCourse(target: Course, catalog: List<Course>) {
        nodes.clear(); depth.clear(); coordinates.clear()
        targetCode = target.code.uppercase(Locale.ROOT)
        val all = catalog.associateBy { it.code.uppercase(Locale.ROOT) }
        fun collect(code: String, level: Int, visited: Set<String>) {
            val key = code.uppercase(Locale.ROOT)
            if (key in visited || level > 12) return
            val c = all[key] ?: return
            nodes[key] = c
            depth[key] = max(depth[key] ?: 0, level)
            c.prerequisites.forEach { collect(it, level + 1, visited + key) }
        }
        collect(targetCode, 0, emptySet())
        // Reverse levels so that prerequisites are above, selected course at bottom.
        val maxDepth = depth.values.maxOrNull() ?: 0
        val byRow = nodes.keys.groupBy { maxDepth - (depth[it] ?: 0) }
        val widest = byRow.values.maxOfOrNull { it.size } ?: 1
        drawnWidth = max(d(380), d(40) + widest * nodeWidth + (widest - 1) * colGap)
        drawnHeight = d(54) + (maxDepth + 1) * rowGap
        byRow.forEach { (row, list) ->
            val totalWidth = list.size * nodeWidth + (list.size - 1) * colGap
            val left = (drawnWidth - totalWidth) / 2f
            list.sorted().forEachIndexed { index, code ->
                coordinates[code] = (left + index * (nodeWidth + colGap)) to (d(26) + row * rowGap)
            }
        }
        requestLayout(); invalidate()
    }
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(drawnWidth.toInt(), drawnHeight.toInt())
    }
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        // Draw edges first, below nodes. Curves always point from prerequisite toward dependent course.
        paint.style = Paint.Style.STROKE; paint.strokeWidth = d(2); paint.color = 0xffa4bfca.toInt()
        for ((code, course) in nodes) {
            val child = coordinates[code] ?: continue
            for (p in course.prerequisites) {
                val parent = coordinates[p.uppercase(Locale.ROOT)] ?: continue
                val x1 = parent.first + nodeWidth / 2; val y1 = parent.second + nodeHeight
                val x2 = child.first + nodeWidth / 2; val y2 = child.second
                val curve = Path().apply {
                    moveTo(x1, y1)
                    cubicTo(x1, (y1 + y2) / 2, x2, (y1 + y2) / 2, x2, y2)
                }
                canvas.drawPath(curve, paint)
            }
        }
        paint.style = Paint.Style.FILL
        for ((code, course) in nodes) {
            val (x, y) = coordinates[code] ?: continue
            val isTarget = code == targetCode
            val fill = if (isTarget) 0xff143047.toInt() else when (course.status) {
                CourseStatus.COMPLETED -> 0xffd8f5e9.toInt()
                CourseStatus.PLANNED -> 0xffe9edff.toInt()
                CourseStatus.NOT_TAKEN -> 0xffffffff.toInt()
            }
            paint.color = fill
            canvas.drawRoundRect(RectF(x, y, x + nodeWidth, y + nodeHeight), d(15), d(15), paint)
            paint.style = Paint.Style.STROKE; paint.strokeWidth = d(1)
            paint.color = if (isTarget) 0xff143047.toInt() else 0xffccdce5.toInt()
            canvas.drawRoundRect(RectF(x, y, x + nodeWidth, y + nodeHeight), d(15), d(15), paint)
            paint.style = Paint.Style.FILL
            paint.typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD)
            paint.textSize = d(14); paint.color = if (isTarget) -1 else 0xff153147.toInt()
            canvas.drawText(code.take(16), x + d(13), y + d(28), paint)
            paint.typeface = android.graphics.Typeface.DEFAULT
            paint.textSize = d(11); paint.color = if (isTarget) 0xffbde6e3.toInt() else 0xff587184.toInt()
            val status = when (course.status) {
                CourseStatus.COMPLETED -> "✓ Completed"
                CourseStatus.PLANNED -> "◷ Planned"
                CourseStatus.NOT_TAKEN -> "Not yet taken"
            }
            canvas.drawText(status, x + d(13), y + d(50), paint)
            canvas.drawText("${course.credits} credits", x + d(13), y + d(65), paint)
        }
    }
    private fun d(n: Int) = n * resources.displayMetrics.density
}
