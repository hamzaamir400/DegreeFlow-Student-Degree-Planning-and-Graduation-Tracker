package com.bahria.degreeplanner.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import kotlin.math.min

/** Lightweight custom view: progress ring drawn locally without graphing dependencies. */
class DegreeRingView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {
    private var current = 0
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val track = 0xFF476376.toInt()
    private val progressColor = 0xFF48E0B5.toInt()
    fun setProgress(value: Int) { current = value.coerceIn(0, 100); invalidate() }
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val size = min(width, height).toFloat()
        val stroke = size * 0.095f
        val bounds = RectF((width - size) / 2f + stroke, (height - size) / 2f + stroke,
            (width + size) / 2f - stroke, (height + size) / 2f - stroke)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = stroke
        paint.strokeCap = Paint.Cap.ROUND
        paint.color = track
        canvas.drawArc(bounds, 0f, 360f, false, paint)
        paint.color = progressColor
        canvas.drawArc(bounds, -90f, current * 3.6f, false, paint)
        paint.style = Paint.Style.FILL
        paint.textAlign = Paint.Align.CENTER
        paint.typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD)
        paint.textSize = size * 0.21f
        paint.color = 0xFFFFFFFF.toInt()
        canvas.drawText("$current%", width/2f, height/2f + paint.textSize * 0.33f, paint)
    }
}
