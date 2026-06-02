package com.example.muq.ui.devicesearch

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.os.SystemClock
import android.util.AttributeSet
import android.view.Choreographer
import android.view.View
import androidx.core.content.ContextCompat
import com.example.muq.R

/**
 * Radar-style ripple animation: rings expand from a fixed center and fade out at [maxRadius].
 */
class ScanRippleView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(RING_STROKE_DP)
        color = ContextCompat.getColor(context, R.color.muq_gold)
    }

    private var frameCallback: Choreographer.FrameCallback? = null
    private var animationStartTimeMs = 0L

    private val minRadiusPx = dp(MIN_RADIUS_DP)
    private val maxRadiusPx = dp(MAX_RADIUS_DP)

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val centerX = width / 2f
        val centerY = height / 2f
        val elapsed = SystemClock.uptimeMillis() - animationStartTimeMs

        for (index in 0 until RIPPLE_COUNT) {
            val age = elapsed - index * RIPPLE_STAGGER_MS
            if (age < 0L) continue

            val rippleAge = age % RIPPLE_DURATION_MS
            val progress = rippleAge.toFloat() / RIPPLE_DURATION_MS

            val radius = minRadiusPx + (maxRadiusPx - minRadiusPx) * progress
            ringPaint.alpha = ((1f - progress) * MAX_RING_ALPHA).toInt().coerceIn(0, 255)
            canvas.drawCircle(centerX, centerY, radius, ringPaint)
        }
    }

    fun startRipples() {
        if (frameCallback != null) return

        animationStartTimeMs = SystemClock.uptimeMillis()
        lateinit var callback: Choreographer.FrameCallback
        callback = Choreographer.FrameCallback {
            invalidate()
            Choreographer.getInstance().postFrameCallback(callback)
        }
        frameCallback = callback
        Choreographer.getInstance().postFrameCallback(callback)
    }

    fun stopRipples() {
        frameCallback?.let { Choreographer.getInstance().removeFrameCallback(it) }
        frameCallback = null
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        startRipples()
    }

    override fun onDetachedFromWindow() {
        stopRipples()
        super.onDetachedFromWindow()
    }

    private fun dp(value: Float): Float =
        value * resources.displayMetrics.density

    companion object {
        private const val RIPPLE_COUNT = 3
        private const val RIPPLE_DURATION_MS = 2_000L
        private const val RIPPLE_STAGGER_MS = RIPPLE_DURATION_MS / RIPPLE_COUNT
        private const val MIN_RADIUS_DP = 20f
        private const val MAX_RADIUS_DP = 90f
        private const val RING_STROKE_DP = 1f
        private const val MAX_RING_ALPHA = 200f
    }
}
