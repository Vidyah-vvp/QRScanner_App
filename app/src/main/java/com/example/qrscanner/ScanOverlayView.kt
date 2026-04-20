package com.example.qrscanner

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View

class ScanOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val overlayPaint = Paint().apply {
        color = Color.parseColor("#99000000") // semi-transparent black
    }

    private val borderPaint = Paint().apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 3f
        isAntiAlias = true
    }

    private val cornerPaint = Paint().apply {
        color = Color.parseColor("#FF4CAF50") // green corner brackets
        style = Paint.Style.STROKE
        strokeWidth = 8f
        strokeCap = Paint.Cap.ROUND
        isAntiAlias = true
    }

    // The scan window rect — calculated in onSizeChanged
    val scanRect = RectF()
    private val scanBoxSize = 260f   // size of the scan window in dp
    private val cornerLength = 40f  // length of each corner bracket line

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)

        // Centre the scan box on screen, slightly above centre
        val cx = w / 2f
        val cy = h / 2f - 40f   // shift up a bit so it sits above the result card

        val boxSize = scanBoxSize * resources.displayMetrics.density / 2.5f

        scanRect.set(cx - boxSize, cy - boxSize, cx + boxSize, cy + boxSize)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val w = width.toFloat()
        val h = height.toFloat()

        // Draw the full dark overlay, then punch a transparent hole
        val path = Path().apply {
            addRect(0f, 0f, w, h, Path.Direction.CW)
            addRoundRect(scanRect, 16f, 16f, Path.Direction.CCW) // hole
        }
        canvas.drawPath(path, overlayPaint)

        // Thin white border around the scan box
        canvas.drawRoundRect(scanRect, 16f, 16f, borderPaint)

        // Green corner brackets — top-left
        canvas.drawLine(scanRect.left, scanRect.top + cornerLength, scanRect.left, scanRect.top, cornerPaint)
        canvas.drawLine(scanRect.left, scanRect.top, scanRect.left + cornerLength, scanRect.top, cornerPaint)

        // Top-right
        canvas.drawLine(scanRect.right - cornerLength, scanRect.top, scanRect.right, scanRect.top, cornerPaint)
        canvas.drawLine(scanRect.right, scanRect.top, scanRect.right, scanRect.top + cornerLength, cornerPaint)

        // Bottom-left
        canvas.drawLine(scanRect.left, scanRect.bottom - cornerLength, scanRect.left, scanRect.bottom, cornerPaint)
        canvas.drawLine(scanRect.left, scanRect.bottom, scanRect.left + cornerLength, scanRect.bottom, cornerPaint)

        // Bottom-right
        canvas.drawLine(scanRect.right - cornerLength, scanRect.bottom, scanRect.right, scanRect.bottom, cornerPaint)
        canvas.drawLine(scanRect.right, scanRect.bottom, scanRect.right, scanRect.bottom - cornerLength, cornerPaint)
    }
}