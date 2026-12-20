package com.tuman.parliament

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import kotlin.math.abs

class MapView(context: Context, private val s: GameState) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.0f
        color = Color.parseColor("#93C5FD")
    }
    private val selectedBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 4.5f
        color = Color.parseColor("#FACC15")
    }
    private val regionLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 13f
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
        setShadowLayer(3f, 1f, 1f, Color.BLACK)
    }
    private val countryLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#E2E8F0")
        textSize = 22f
        isFakeBoldText = true
        setShadowLayer(4f, 2f, 2f, Color.BLACK)
    }

    private val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#EE0F172A")
    }
    private val cardStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        color = Color.parseColor("#3B82F6")
    }
    private val cardTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 36f
        isFakeBoldText = true
    }
    private val cardTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#CBD5E1")
        textSize = 28f
    }

    private var scaleFactor = 1.35f
    private var offsetX = -100f
    private var offsetY = 70f
    private var downX = 0f
    private var downY = 0f
    private var lastTouchX = 0f
    private var lastTouchY = 0f
    private var isDragging = false

    private val scaleDetector = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean {
            scaleFactor = (scaleFactor * detector.scaleFactor).coerceIn(0.8f, 6.0f)
            invalidate()
            return true
        }
    })

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(Color.parseColor("#0B1120"))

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

                paint.style = Paint.Style.FILL
                paint.color = when {
                    sabotage == 1 -> Color.parseColor("#F59E0B")
                    owner == 0 -> Color.parseColor("#0F294A") // Чёрное и Азовское моря
                    owner == 1 -> Color.parseColor("#1E56C5") // Единый ровный синий цвет Украины
                    owner == 2 -> Color.parseColor("#B91C1C") // РФ / оккупация
                    owner == 3 -> Color.parseColor("#166534") // ЕС / Польша / Румыния / Молдова
                    else -> Color.parseColor("#5B21B6")       // Беларусь
                }

                val left = x * cellSize
                canvas.drawRect(left, top, left + cellSize + 0.4f, top + cellSize + 0.4f, paint)

                // Жёлтая линия фронта на стыке Украины и РФ
                if (x < s.mapW - 1) {
                    val rightOwner = s.ownerGrid[idx + 1].toInt()
                    if ((owner == 1 && rightOwner == 2) || (owner == 2 && rightOwner == 1)) {
                        paint.color = Color.parseColor("#FDE047")
                        canvas.drawRect(left + cellSize - 2f, top, left + cellSize + 2f, top + cellSize, paint)
                    }
                }
            }
        }

        // Аккуратные векторные границы 25 областей Украины
        for (reg in s.regions) {
            val path = Path()
            reg.poly.forEachIndexed { i, pt ->
                val sx = pt.first * cellSize
                val sy = pt.second * cellSize
                if (i == 0) path.moveTo(sx, sy) else path.lineTo(sx, sy)
            }
            path.close()

            if (s.selectedRegion?.id == reg.id) {
                paint.style = Paint.Style.FILL
                paint.color = Color.argb(75, 250, 204, 21)
                canvas.drawPath(path, paint)
                canvas.drawPath(path, selectedBorderPaint)
            } else {
                borderPaint.color = if (reg.isOccupied) Color.parseColor("#FCA5A5") else Color.parseColor("#93C5FD")
                canvas.drawPath(path, borderPaint)
            }

            if (scaleFactor >= 1.25f) {
                val shortName = reg.name.replace(" обл.", "").replace(" + Київ", "")
                canvas.drawText(shortName, reg.centerX * cellSize, reg.centerY * cellSize, regionLabelPaint)
            }
        }

        canvas.drawText("ЄС / ПОЛЬЩА", 70f, 290f, countryLabelPaint)
        canvas.drawText("МОЛДОВА / РУМУНІЯ", 210f, 510f, countryLabelPaint)
        canvas.drawText("БІЛОРУСЬ", 450f, 95f, countryLabelPaint)
        canvas.drawText("ЧОРНЕ МОРЕ", 520f, 685f, countryLabelPaint)
        canvas.drawText("РФ", 1040f, 260f, countryLabelPaint)

        canvas.restore()

        s.selectedRegion?.let { reg ->
            drawRegionCard(canvas, reg)
        }
    }

    private fun drawRegionCard(canvas: Canvas, reg: RegionInfo) {
        val margin = 24f
        val cardH = 255f
        val rect = RectF(margin, height - cardH - 16f, width - margin, height - 16f)

        cardStrokePaint.color = if (reg.isOccupied) Color.parseColor("#EF4444") else Color.parseColor("#3B82F6")
        canvas.drawRoundRect(rect, 22f, 22f, cardBgPaint)
        canvas.drawRoundRect(rect, 22f, 22f, cardStrokePaint)

        val status = if (reg.isOccupied) "🔴 ОКУПОВАНО РФ (доходи втрачено)" else "🔵 ПІД КОНТРОЛЕМ УКРАЇНИ"
        val x = rect.left + 26f
        var y = rect.top + 46f

        canvas.drawText("${reg.name}   [✕]", x, y, cardTitlePaint)
        y += 40f
        cardTextPaint.color = if (reg.isOccupied) Color.parseColor("#FCA5A5") else Color.parseColor("#86EFAC")
        canvas.drawText(status, x, y, cardTextPaint)
        y += 38f
        cardTextPaint.color = Color.parseColor("#E2E8F0")
        canvas.drawText("Мер: ${reg.mayor}  |  Нас.: ${reg.populationMln} млн", x, y, cardTextPaint)
        y += 38f
        val inc = if (reg.isOccupied) 0.0 else reg.monthlyIncomeBln
        val exp = if (reg.isOccupied) 0.0 else reg.monthlyExpenseBln
        canvas.drawText("Доходи: +${String.format("%.2f", inc)} млрд/міс  |  Витрати: -${String.format("%.2f", exp)} млрд/міс", x, y, cardTextPaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        scaleDetector.onTouchEvent(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x; downY = event.y
                lastTouchX = event.x; lastTouchY = event.y
                isDragging = false
            }
            MotionEvent.ACTION_MOVE -> {
                if (!scaleDetector.isInProgress) {
                    val dx = event.x - lastTouchX
                    val dy = event.y - lastTouchY
                    if (abs(event.x - downX) > 12f || abs(event.y - downY) > 12f) {
                        isDragging = true
                    }
                    offsetX += dx
                    offsetY += dy
                    lastTouchX = event.x; lastTouchY = event.y
                    invalidate()
                }
            }
            MotionEvent.ACTION_UP -> {
                if (!isDragging && !scaleDetector.isInProgress) {
                    handleMapTap(event.x, event.y)
                }
            }
        }
        return true
    }

    private fun handleMapTap(touchX: Float, touchY: Float) {
        if (s.selectedRegion != null && touchY >= height - 280f) {
            s.selectedRegion = null
            invalidate()
            return
        }

        val cellSize = 8f
        val mapX = ((touchX - offsetX) / scaleFactor) / cellSize
        val mapY = ((touchY - offsetY) / scaleFactor) / cellSize

        val tapped = s.regions.firstOrNull { RegionsRepository.isPointInPoly(mapX, mapY, it.poly) }
        s.selectedRegion = tapped
        invalidate()
    }
}
