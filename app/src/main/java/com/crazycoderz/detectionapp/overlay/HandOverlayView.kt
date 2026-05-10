package com.crazycoderz.detectionapp.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult

class HandOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var results: HandLandmarkerResult? = null
    private val linePaint = Paint().apply {
        color = Color.GREEN
        strokeWidth = 5f
        style = Paint.Style.STROKE
    }
    private val pointPaint = Paint().apply {
        color = Color.RED
        strokeWidth = 10f
        style = Paint.Style.FILL
    }

    fun setResults(handLandmarkerResult: HandLandmarkerResult) {
        results = handLandmarkerResult
        invalidate()
    }

    fun clearResults() {
        results = null
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        results?.let { result ->
            for (landmarks in result.landmarks()) {
                for (landmark in landmarks) {
                    canvas.drawPoint(
                        landmark.x() * width,
                        landmark.y() * height,
                        pointPaint
                    )
                }
                
                // Draw connections (simplified)
                // In a full implementation, we'd draw lines between specific landmark indices
            }
        }
    }
}
