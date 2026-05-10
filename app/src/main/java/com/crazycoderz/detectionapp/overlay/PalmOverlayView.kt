package com.crazycoderz.detectionapp.overlay

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat

/**
 * Custom View to draw palm alignment guides and landmark overlays.
 * Features a semi-transparent "hole" for the hand and animated indicators.
 */
class PalmOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val scrimPaint = Paint().apply {
        color = Color.parseColor("#99000000") // Semi-transparent black
        style = Paint.Style.FILL
    }

    private val eraserPaint = Paint().apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        isAntiAlias = true
    }

    private val guidePaint = Paint().apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 6f
        pathEffect = DashPathEffect(floatArrayOf(30f, 20f), 0f)
        isAntiAlias = true
    }

    private val activePaint = Paint().apply {
        color = Color.GREEN
        style = Paint.Style.STROKE
        strokeWidth = 8f
        isAntiAlias = true
    }

    private var isPalmDetected = false
    private val guidePath = Path()
    private val fullScreenPath = Path()

    // Animation state
    private var pulseScale = 1.0f
    private var pulseDirection = 1

    init {
        // Required for PorterDuff.Mode.CLEAR to work
        setLayerType(LAYER_TYPE_SOFTWARE, null)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        setupPaths(w, h)
    }

    private fun setupPaths(width: Int, height: Int) {
        fullScreenPath.reset()
        fullScreenPath.addRect(0f, 0f, width.toFloat(), height.toFloat(), Path.Direction.CW)

        guidePath.reset()
        // Oval guide centered in the screen
        val rect = RectF(
            width * 0.15f,
            height * 0.2f,
            width * 0.85f,
            height * 0.8f
        )
        guidePath.addOval(rect, Path.Direction.CW)
    }

    fun setPalmDetected(detected: Boolean) {
        if (isPalmDetected != detected) {
            isPalmDetected = detected
            invalidate()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        // 1. Draw the semi-transparent background
        canvas.drawPath(fullScreenPath, scrimPaint)

        // 2. "Punch" an oval hole in the background
        canvas.drawPath(guidePath, eraserPaint)

        // 3. Draw the guide outline
        val paint = if (isPalmDetected) activePaint else guidePaint
        
        // Simple pulse animation logic if not detected
        if (!isPalmDetected) {
            updatePulse()
            canvas.save()
            canvas.scale(pulseScale, pulseScale, width / 2f, height / 2f)
            canvas.drawPath(guidePath, paint)
            canvas.restore()
            postInvalidateDelayed(32)
        } else {
            canvas.drawPath(guidePath, paint)
        }
    }

    private fun updatePulse() {
        if (pulseScale > 1.05f) pulseDirection = -1
        if (pulseScale < 0.95f) pulseDirection = 1
        pulseScale += 0.002f * pulseDirection
    }
}
