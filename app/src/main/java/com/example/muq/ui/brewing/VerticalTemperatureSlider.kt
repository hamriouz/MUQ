package com.example.muq.ui.brewing

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import androidx.core.content.ContextCompat
import com.example.muq.R

class VerticalTemperatureSlider @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var minTemperature = MIN_TEMPERATURE
        set(value) {
            field = value
            setTemperatureInternal(temperature, notify = false)
            invalidate()
        }

    var maxTemperature = MAX_TEMPERATURE
        set(value) {
            field = value
            setTemperatureInternal(temperature, notify = false)
            invalidate()
        }

    private var temperature = DEFAULT_TEMPERATURE

    var onTemperatureChanged: ((Float) -> Unit)? = null

    private val inactiveTrackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.muq_text_muted)
        strokeWidth = dp(1.5f)
        strokeCap = Paint.Cap.ROUND
    }

    private val activeTrackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.muq_gold)
        strokeWidth = dp(4f)
        strokeCap = Paint.Cap.ROUND
    }

    private val thumbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.muq_gold)
        style = Paint.Style.FILL
    }

    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.muq_text_muted)
        textSize = sp(12f)
        textAlign = Paint.Align.RIGHT
    }

    private val scaleSteps = listOf(100, 80, 60)

    private val visibleScaleValues: List<Int>
        get() = scaleSteps.filter { it.toFloat() >= minTemperature && it.toFloat() <= maxTemperature }

    fun setTemperature(celsius: Float) {
        setTemperatureInternal(celsius, notify = true)
    }

    fun syncTemperature(celsius: Float) {
        setTemperatureInternal(celsius, notify = false)
    }

    private fun setTemperatureInternal(celsius: Float, notify: Boolean) {
        val clamped = celsius.coerceIn(minTemperature, maxTemperature)
        if (temperature == clamped) return
        temperature = clamped
        invalidate()
        if (notify) {
            onTemperatureChanged?.invoke(temperature)
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val trackTop = paddingTop + dp(8f)
        val trackBottom = height - paddingBottom - dp(8f)
        val trackHeight = trackBottom - trackTop
        val trackX = width * 0.55f

        val thumbFraction = (maxTemperature - temperature) / (maxTemperature - minTemperature)
        val thumbY = trackTop + trackHeight * thumbFraction

        // Inactive track above the thumb
        canvas.drawLine(trackX, trackTop, trackX, thumbY, inactiveTrackPaint)

        // Gold fill from bottom up to the current temperature
        canvas.drawLine(trackX, thumbY, trackX, trackBottom, activeTrackPaint)

        visibleScaleValues.forEach { value ->
            val fraction = (maxTemperature - value) / (maxTemperature - minTemperature)
            val y = trackTop + trackHeight * fraction
            canvas.drawText(value.toString(), trackX - dp(16f), y + labelPaint.textSize / 3f, labelPaint)
        }

        canvas.drawCircle(trackX, thumbY, dp(10f), thumbPaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN,
            MotionEvent.ACTION_MOVE -> {
                parent.requestDisallowInterceptTouchEvent(true)
                updateTemperatureFromTouch(event.y)
                return true
            }
            MotionEvent.ACTION_UP -> {
                updateTemperatureFromTouch(event.y)
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun updateTemperatureFromTouch(touchY: Float) {
        val trackTop = paddingTop + dp(8f)
        val trackBottom = height - paddingBottom - dp(8f)
        val trackHeight = trackBottom - trackTop
        val fraction = ((touchY - trackTop) / trackHeight).coerceIn(0f, 1f)
        setTemperature(maxTemperature - fraction * (maxTemperature - minTemperature))
    }

    private fun dp(value: Float): Float = value * resources.displayMetrics.density
    private fun sp(value: Float): Float = value * resources.displayMetrics.scaledDensity

    companion object {
        const val MIN_TEMPERATURE = 60f
        const val MAX_TEMPERATURE = 100f
        const val DEFAULT_TEMPERATURE = 92f
    }
}
