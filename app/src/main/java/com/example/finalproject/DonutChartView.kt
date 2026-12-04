package com.example.finalproject

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class DonutChartView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bounds = RectF()
    private val values = IntArray(4)
    private val colors = intArrayOf(R.color.status_present, R.color.status_absent, R.color.status_late, R.color.status_none)

    fun setValues(present: Int, absent: Int, late: Int, unmarked: Int) {
        values[0] = max(0, present); values[1] = max(0, absent)
        values[2] = max(0, late); values[3] = max(0, unmarked); invalidate()
    }
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val density = resources.displayMetrics.density
        val size = min(width, height).toFloat()
        val stroke = 22f * density
        val inset = stroke / 2f + 3f * density
        val left = (width - size) / 2f; val top = (height - size) / 2f
        bounds.set(left + inset, top + inset, left + size - inset, top + size - inset)
        paint.style = Paint.Style.STROKE; paint.strokeWidth = stroke; paint.strokeCap = Paint.Cap.ROUND
        val total = values.sum()
        if (total == 0) {
            paint.color = ContextCompat.getColor(context, R.color.status_none_fill)
            canvas.drawArc(bounds, 0f, 360f, false, paint)
        } else {
            var start = -90f
            values.forEachIndexed { index, value ->
                if (value != 0) {
                    val sweep = 360f * value / total
                    paint.color = ContextCompat.getColor(context, colors[index])
                    canvas.drawArc(bounds, start + 2f, max(0f, sweep - 4f), false, paint)
                    start += sweep
                }
            }
        }
        paint.style = Paint.Style.FILL; paint.textAlign = Paint.Align.CENTER
        paint.color = ContextCompat.getColor(context, R.color.canvas_dark)
        paint.typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
        paint.textSize = 29f * density
        val centerX = width / 2f; val centerY = height / 2f
        val rate = if (total == 0) 0 else (100f * (values[0] + values[2]) / total).roundToInt()
        canvas.drawText("$rate%", centerX, centerY + 2f * density, paint)
        paint.typeface = android.graphics.Typeface.DEFAULT; paint.textSize = 11f * density
        paint.color = ContextCompat.getColor(context, R.color.canvas_text_light)
        canvas.drawText("attendance", centerX, centerY + 21f * density, paint)
    }
}
