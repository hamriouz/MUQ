package com.example.muq.ui.brewing

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.example.muq.R
import kotlin.math.roundToInt

class HeatingProgressView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var progress: Float = 0f
        set(value) {
            field = value.coerceIn(0f, 1f)
            invalidate()
        }

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.muq_text_muted)
        style = Paint.Style.STROKE
        strokeWidth = dp(6f)
        strokeCap = Paint.Cap.ROUND
    }

    private val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.muq_gold)
        style = Paint.Style.STROKE
        strokeWidth = dp(6f)
        strokeCap = Paint.Cap.ROUND
    }

    private val percentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.muq_gold)
        textSize = sp(36f)
        textAlign = Paint.Align.CENTER
    }

    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.muq_text_secondary)
        textSize = sp(12f)
        textAlign = Paint.Align.CENTER
    }

    private val arcBounds = RectF()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val strokeHalf = progressPaint.strokeWidth / 2f
        val size = minOf(width, height).toFloat()
        val left = (width - size) / 2f + strokeHalf
        val top = (height - size) / 2f + strokeHalf
        val right = left + size - strokeHalf * 2f
        val bottom = top + size - strokeHalf * 2f
        arcBounds.set(left, top, right, bottom)

        canvas.drawArc(arcBounds, 0f, 360f, false, trackPaint)

        if (progress > 0f) {
            canvas.drawArc(arcBounds, -90f, progress * 360f, false, progressPaint)
        }

        val centerX = width / 2f
        val centerY = height / 2f
        val percentText = "${(progress * 100f).roundToInt()}%"
        val label = context.getString(R.string.brewing_heating_progress)

        val percentY = centerY - (labelPaint.textSize / 3f)
        canvas.drawText(percentText, centerX, percentY, percentPaint)
        canvas.drawText(label, centerX, centerY + percentPaint.textSize / 2f, labelPaint)
    }

    private fun dp(value: Float): Float = value * resources.displayMetrics.density
    private fun sp(value: Float): Float = value * resources.displayMetrics.scaledDensity
}
