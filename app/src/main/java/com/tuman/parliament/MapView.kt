package com.tuman.parliament

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.widget.Toast
import kotlin.math.abs
import kotlin.math.max

class MapView(context: Context, private val s: GameState) : View(context) {
    private val baseMap: Bitmap? = runCatching {
        val boundsOpts = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
            inScaled = false
        }
        BitmapFactory.decodeResource(context.resources, R.drawable.eastern_europe_regions, boundsOpts)

        var sample = 1
        while (boundsOpts.outWidth / sample > 1400 || boundsOpts.outHeight / sample > 1000) {
            sample *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = max(1, sample)
            inScaled = false
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        BitmapFactory.decodeResource(context.resources, R.drawable.eastern_europe_regions, decodeOpts)
    }.getOrNull()

    private var paintedMap: Bitmap? = null
    private var lastOccupiedMask: Int = -1
    private var lastSelectedId: Int = -1

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val regionLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 14f
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
        setShadowLayer(4f, 1.5f, 1.5f, Color.BLACK)
    }
    private val countryLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 24f
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
        setShadowLayer(5f, 2f, 2f, Color.BLACK)
    }

    private val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#F00F172A")
    }
    private val cardStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        color = Color.parseColor("#3B82F6")
    }
    private val cardTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 35f
        isFakeBoldText = true
    }
    private val cardTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#CBD5E1")
        textSize = 27f
    }
    private val btnPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#1D4ED8")
    }
    private val btnTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 26f
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }

    private var scaleFactor = 1.65f
    private var offsetX = -260f
    private var offsetY = -50f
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

    private fun rebuildPaintedMapIfNeeded() {
        val src = baseMap ?: return
        var mask = 0
        s.regions.forEachIndexed { i, r -> if (r.isOccupied) mask = mask or (1 shl i) }
        val selId = s.selectedRegion?.id ?: 0

        if (paintedMap != null && mask == lastOccupiedMask && selId == lastSelectedId) return
        lastOccupiedMask = mask
        lastSelectedId = selId

        runCatching {
            val bmp = src.copy(Bitmap.Config.ARGB_8888, true) ?: return
            val w = bmp.width
            val h = bmp.height
            val pixels = IntArray(w * h)
            bmp.getPixels(pixels, 0, w, 0, 0, w, h)

            val queue = IntArray(w * h)
            val borderMask = BooleanArray(w * h)
            val claimKind = IntArray(w * h)

            fun isBorder(pixel: Int): Boolean {
                val r = (pixel shr 16) and 0xFF
                val g = (pixel shr 8) and 0xFF
                val b = pixel and 0xFF
                return (r + g + b) < 380
            }

            for (i in pixels.indices) {
                borderMask[i] = isBorder(pixels[i])
            }

            fun floodFill(
                startNormX: Float,
                startNormY: Float,
                tintColor: Int,
                alpha: Float = 0.56f,
                kind: Int,
                allowedKinds: IntArray = intArrayOf(0)
            ) {
                val sx = (startNormX * w).toInt().coerceIn(1, w - 2)
                val sy = (startNormY * h).toInt().coerceIn(1, h - 2)
                val startIdx = sy * w + sx
                if (borderMask[startIdx] || claimKind[startIdx] !in allowedKinds) return

                val visited = BooleanArray(w * h)
                val tr = (tintColor shr 16) and 0xFF
                val tg = (tintColor shr 8) and 0xFF
                val tb = tintColor and 0xFF

                var head = 0
                var tail = 0
                queue[tail++] = startIdx
                visited[startIdx] = true

                while (head < tail) {
                    val curr = queue[head++]
                    val orig = pixels[curr]
                    val or = (orig shr 16) and 0xFF
                    val og = (orig shr 8) and 0xFF
                    val ob = orig and 0xFF

                    val nr = (or * (1f - alpha) + tr * alpha).toInt()
                    val ng = (og * (1f - alpha) + tg * alpha).toInt()
                    val nb = (ob * (1f - alpha) + tb * alpha).toInt()
                    pixels[curr] = (0xFF shl 24) or (nr shl 16) or (ng shl 8) or nb
                    claimKind[curr] = kind

                    val cx = curr % w
                    val cy = curr / w
                    if (cx > 0) {
                        val n = curr - 1
                        if (!visited[n] && !borderMask[n] && claimKind[n] in allowedKinds) {
                            visited[n] = true; queue[tail++] = n
                        }
                    }
                    if (cx < w - 1) {
                        val n = curr + 1
                        if (!visited[n] && !borderMask[n] && claimKind[n] in allowedKinds) {
                            visited[n] = true; queue[tail++] = n
                        }
                    }
                    if (cy > 0) {
                        val n = curr - w
                        if (!visited[n] && !borderMask[n] && claimKind[n] in allowedKinds) {
                            visited[n] = true; queue[tail++] = n
                        }
                    }
                    if (cy < h - 1) {
                        val n = curr + w
                        if (!visited[n] && !borderMask[n] && claimKind[n] in allowedKinds) {
                            visited[n] = true; queue[tail++] = n
                        }
                    }
                }
            }

            // 1. Чёрное, Азовское и соседние моря
            val seaColor = Color.parseColor("#0284C7")
            val seaSeeds = listOf(
                0.48f to 0.70f, 0.62f to 0.71f, 0.72f to 0.67f, // Чёрное море
                0.645f to 0.595f, 0.625f to 0.615f,               // Азовское море
                0.16f to 0.08f, 0.12f to 0.72f, 0.34f to 0.88f,   // Балтика, Адриатика, Эгейское
                0.96f to 0.75f                                    // Каспийское море
            )
            for ((sx, sy) in seaSeeds) {
                floodFill(sx, sy, seaColor, alpha = 0.72f, kind = 1)
            }

            // 2. Все 25 регионов Украины (включая Одессу, Запорожье и весь Крым)
            for (reg in s.regions) {
                val color = when {
                    reg.id == selId -> Color.parseColor("#FACC15")
                    reg.isOccupied -> Color.parseColor("#DC2626")
                    else -> Color.parseColor("#2563EB")
                }
                floodFill(reg.normX, reg.normY, color, alpha = 0.58f, kind = 2, allowedKinds = intArrayOf(0, 1))
                for ((ex, ey) in reg.extraSeeds) {
                    floodFill(ex, ey, color, alpha = 0.58f, kind = 2, allowedKinds = intArrayOf(0, 1))
                }
            }

            // 3. Соседи: ЕС/Молдова, Беларусь, РФ, Турция, Кавказ
            val euColor = Color.parseColor("#16A34A")
            val byColor = Color.parseColor("#7C3AED")
            val ruColor = Color.parseColor("#B91C1C")
            val turkeyColor = Color.parseColor("#D97706")
            val caucasusColor = Color.parseColor("#0D9488")

            for (y in 2 until h - 2 step 4) {
                for (x in 2 until w - 2 step 4) {
                    val idx = y * w + x
                    if (claimKind[idx] != 0 || borderMask[idx]) continue
                    val nx = x.toFloat() / w
                    val ny = y.toFloat() / h

                    val neighborColor = when {
                        ny > 0.77f && nx > 0.40f -> turkeyColor
                        ny in 0.66f..0.82f && nx > 0.75f -> caucasusColor
                        nx in 0.25f..0.48f && ny in 0.08f..0.28f -> byColor
                        nx < 0.44f -> euColor
                        else -> ruColor
                    }
                    floodFill(nx, ny, neighborColor, alpha = 0.50f, kind = 3)
                }
            }

            bmp.setPixels(pixels, 0, w, 0, 0, w, h)
            paintedMap?.recycle()
            paintedMap = bmp
        }
    
}
override fun onDraw(canvas: Canvas) {
super.onDraw(canvas)
canvas.drawColor(Color.parseColor("#0B1120"))
rebuildPaintedMapIfNeeded()
canvas.save()
canvas.translate(offsetX, offsetY)
canvas.scale(scaleFactor, scaleFactor)
val mapWpx = 1100f
val mapHpx = 760f
val destRect = RectF(0f, 0f, mapWpx, mapHpx)
(paintedMap ?: baseMap)?.let {
canvas.drawBitmap(it, null, destRect, paint)
}
for (y in 0 until s.mapH) {
for (x in 0 until s.mapW) {
if (s.sabotageGrid[y * s.mapW + x] == 1.toByte()) {
paint.color = Color.parseColor("#F59E0B")
val sx = (x.toFloat() / s.mapW) * mapWpx
val sy = (y.toFloat() / s.mapH) * mapHpx
canvas.drawCircle(sx, sy, 5f, paint)
}
}
}
canvas.drawText("ПОЛЬЩА / ЄС", mapWpx * 0.16f, mapHpx * 0.24f, countryLabelPaint)
canvas.drawText("БІЛОРУСЬ", mapWpx * 0.38f, mapHpx * 0.19f, countryLabelPaint)
canvas.drawText("РУМУНІЯ / МОЛДОВА", mapWpx * 0.30f, mapHpx * 0.54f, countryLabelPaint)
canvas.drawText("ЧОРНЕ МОРЕ", mapWpx * 0.55f, mapHpx * 0.72f, countryLabelPaint)
canvas.drawText("ТУРЕЧЧИНА", mapWpx * 0.58f, mapHpx * 0.85f, countryLabelPaint)
canvas.drawText("КАВКАЗ", mapWpx * 0.85f, mapHpx * 0.73f, countryLabelPaint)
canvas.drawText("РФ", mapWpx * 0.80f, mapHpx * 0.28f, countryLabelPaint)
if (scaleFactor >= 1.40f) {
for (reg in s.regions) {
val shortName = reg.name.replace(" обл.", "").replace(" + Київ", "")
canvas.drawText(shortName, reg.normX * mapWpx, reg.normY * mapHpx, regionLabelPaint)
}
}
canvas.restore()
s.selectedRegion?.let { reg ->
drawRegionCard(canvas, reg)
}
}
private fun getActionBtnRect(): RectF {
val margin = 24f
val cardH = 315f
val top = height - cardH - 16f
return RectF(margin + 26f, top + 225f, width - margin - 26f, top + 292f)
}
private fun drawRegionCard(canvas: Canvas, reg: RegionInfo) {
val margin = 24f
val cardH = 315f
val rect = RectF(margin, height - cardH - 16f, width - margin, height - 16f)
cardStrokePaint.color = if (reg.isOccupied) Color.parseColor("#EF4444") else Color.parseColor("#3B82F6")
canvas.drawRoundRect(rect, 22f, 22f, cardBgPaint)
canvas.drawRoundRect(rect, 22f, 22f, cardStrokePaint)
val status = if (reg.isOccupied) "🔴 ОКУПОВАНО РФ (доходи втрачено)" else "🔵 ПІД КОНТРОЛЕМ УКРАЇНИ (Лояльність: ${reg.loyalty}%)"
val x = rect.left + 26f
var y = rect.top + 44f
canvas.drawText("${reg.name}   [✕]", x, y, cardTitlePaint)
y += 38f
cardTextPaint.color = if (reg.isOccupied) Color.parseColor("#FCA5A5") else Color.parseColor("#86EFAC")
canvas.drawText(status, x, y, cardTextPaint)
y += 36f
cardTextPaint.color = Color.parseColor("#E2E8F0")
canvas.drawText("Мер: \({reg.mayor}  \vert{}  Нас.: \){reg.populationMln} млн", x, y, cardTextPaint)
y += 36f
val inc = if (reg.isOccupied) 0.0 else reg.monthlyIncomeBln
val exp = if (reg.isOccupied) 0.0 else reg.monthlyExpenseBln
canvas.drawText("Доходи: +\({String.format("\%.2f", inc)} млрд/міс  \vert{}  Витрати: -\){String.format("%.2f", exp)} млрд/міс", x, y, cardTextPaint)
if (!reg.isOccupied) {
val btnRect = getActionBtnRect()
val bribeCost = SwampBribes.getDynamicBribeCost(s, 18.0).toInt()
btnPaint.color = Color.parseColor("#1D4ED8")
canvas.drawRoundRect(btnRect, 14f, 14f, btnPaint)
canvas.drawText("🤝 Підкупити мера (${bribeCost} млрд ₽ -> +лояльність)", btnRect.centerX(), btnRect.centerY() + 9f, btnTextPaint)
}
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
val currentReg = s.selectedRegion
if (currentReg != null && touchY >= height - 340f) {
val btnRect = getActionBtnRect()
if (!currentReg.isOccupied && btnRect.contains(touchX, touchY)) {
val res = RegionsRepository.bribeMayor(s, currentReg)
Toast.makeText(context, res, Toast.LENGTH_LONG).show()
invalidate()
return
}
s.selectedRegion = null
invalidate()
return
}
val mapWpx = 1100f
val mapHpx = 760f
val normX = ((touchX - offsetX) / scaleFactor) / mapWpx
val normY = ((touchY - offsetY) / scaleFactor) / mapHpx
val tapped = RegionsRepository.findNearestRegion(normX, normY, s.regions, maxRadius = 0.055f)
s.selectedRegion = tapped
invalidate()
}
}
