package com.tuman.parliament

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View

class MapView(context: Context, private val s: GameState) : View(context) {
    private val paint = Paint()
    private val textPaint = Paint().apply {
        color = Color.WHITE
        textSize = 28f
        isFakeBoldText = true
        setShadowLayer(4f, 2f, 2f, Color.BLACK)
    }

    private var scaleFactor = 1.6f
    private var offsetX = -160f
    private var offsetY = 40f
    private var lastTouchX = 0f
    private var lastTouchY = 0f

    private val scaleDetector = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean {
            scaleFactor = (scaleFactor * detector.scaleFactor).coerceIn(0.8f, 6.0f)
            invalidate()
            return true
        }
    })

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(Color.parseColor("#0F172A"))

        canvas.save()
        canvas.translate(offsetX, offsetY)
        canvas.scale(scaleFactor, scaleFactor)

        val cellSize = 8f
        for (y in 0 until s.mapH) {
            val top = y * cellSize
            for (x in 0 until s.mapW) {
                val idx = y * s.mapW + x
                val owner = s.ownerGrid[idx].toInt()
                val sabotage = s.sabotageGrid[idx].toInt()

                paint.color = when {
                    sabotage == 1 -> Color.parseColor("#F59E0B") // Очаг саботажа / пожара
                    owner == 0 -> Color.parseColor("#1E293B")    // Море
                    owner == 1 -> Color.parseColor("#2563EB")    // Украина (границы 1991)
                    owner == 2 -> Color.parseColor("#DC2626")    // РФ
                    owner == 3 -> Color.parseColor("#16A34A")    // ЕС / Польша
                    else -> Color.parseColor("#7C3AED")          // Беларусь
                }

                val left = x * cellSize
                canvas.drawRect(left, top, left + cellSize, top + cellSize, paint)

                // Линия фронта на стыке территорий
                if (x < s.mapW - 1) {
                    val rightOwner = s.ownerGrid[idx + 1].toInt()
                    if ((owner == 1 && rightOwner == 2) || (owner == 2 && rightOwner == 1)) {
                        paint.color = Color.parseColor("#FEF08A")
                        canvas.drawRect(left + cellSize - 2f, top, left + cellSize + 1f, top + cellSize, paint)
                    }
                }
            }
        }

        canvas.drawText("ЄС / ПОЛЬЩА", 60f, 380f, textPaint)
        canvas.drawText("УКРАЇНА (1991)", 420f, 380f, textPaint)
        canvas.drawText("КРИМ", 630f, 620f, textPaint)
        canvas.drawText("РФ", 950f, 380f, textPaint)

        canvas.restore()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        scaleDetector.onTouchEvent(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastTouchX = event.x; lastTouchY = event.y
            }
            MotionEvent.ACTION_MOVE -> {
                if (!scaleDetector.isInProgress) {
                    offsetX += event.x - lastTouchX
                    offsetY += event.y - lastTouchY
                    lastTouchX = event.x; lastTouchY = event.y
                    invalidate()
                }
            }
        }
        return true
    }
}
