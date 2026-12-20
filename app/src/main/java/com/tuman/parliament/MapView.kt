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
import kotlin.math.abs
import kotlin.math.max

class MapView(context: Context, private val s: GameState) : View(context) {
    private val baseMap: Bitmap? = runCatching {
        // 1. Сначала узнаём реальный размер 4K-картинки, не загружая её в память
        val boundsOpts = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
            inScaled = false
        }
        BitmapFactory.decodeResource(context.resources, R.drawable.eastern_europe_regions, boundsOpts)

        // 2. Вычисляем коэффициент сжатия до ~1280px (FullHD/HD), чтобы не пробить лимит памяти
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
        textSize = 15f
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

    private var scaleFactor = 1.65f
    private var offsetX = -320f
    private var offsetY = -60f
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

            val visited = BooleanArray(w * h)
            val queue = IntArray(w * h)

            fun isBorder(pixel: Int): Boolean {
                val r = (pixel shr 16) and 0xFF
                val g = (pixel shr 8) and 0xFF
                val b = pixel and 0xFF
                return (r + g + b) < 380
            }

            fun floodFill(startNormX: Float, startNormY: Float, tintColor: Int) {
                val sx = (startNormX * w).toInt().coerceIn(1, w - 2)
                val sy = (startNormY * h).toInt().coerceIn(1, h - 2)
                val startIdx = sy * w + sx
                if (visited[startIdx] || isBorder(pixels[startIdx])) return

                val tr = (tintColor shr 16) and 0xFF
                val tg = (tintColor shr 8) and 0xFF
                val tb = tintColor and 0xFF
                val alpha = 0.52f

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

                    val cx = curr % w
                    val cy = curr / w
                    if (cx > 0) {
                        val n = curr - 1
                        if (!visited[n] && !isBorder(pixels[n])) { visited[n] = true; queue[tail++] = n }
                    }
                    if (cx < w - 1) {
                        val n = curr + 1
                        if (!visited[n] && !isBorder(pixels[n])) { visited[n] = true; queue[tail++] = n }
                    }
                    if (cy > 0) {
                        val n = curr - w
                        if (!visited[n] && !isBorder(pixels[n])) { visited[n] = true; queue[tail++] = n }
                    }
                    if (cy < h - 1) {
                        val n = curr + w
                        if (!visited[n] && !isBorder(pixels[n])) { visited[n] = true; queue[tail++] = n }
                    }
                }
            }

            val seaColor = Color.parseColor("#1E3A8A")
            val seaSeeds = listOf(
                0.55f to 0.65f, 0.72f to 0.68f, 0.68f to 0.58f,
                0.16f to 0.08f, 0.12f to 0.72f, 0.34f to 0.88f
            )
            for ((sx, sy) in seaSeeds) floodFill(sx, sy, seaColor)

            for (reg in s.regions) {
                val color = when {
                    reg.id == selId -> Color.parseColor("#FACC15")
                    reg.isOccupied -> Color.parseColor("#DC2626")
                    else -> Color.parseColor("#2563EB")
                }
                floodFill(reg.normX, reg.normY, color)
            }

            val euColor = Color.parseColor("#16A34A")
            val byColor = Color.parseColor("#7C3AED")
            val ruColor = Color.parseColor("#991B1B")
            val neutralColor = Color.parseColor("#475569")

            for (y in 2 until h - 2 step 5) {
                for (x in 2 until w - 2 step 5) {
                    val idx = y * w + x
                    if (visited[idx] || isBorder(pixels[idx])) continue
                    val nx = x.toFloat() / w
                    val ny = y.toFloat() / h

                    val neighborColor = when {
                        ny > 0.74f && nx > 0.42f -> neutralColor
                        nx in 0.31f..0.52f && ny in 0.08f..0.28f -> byColor
                        nx < 0.49f -> euColor
                        else -> ruColor
                    }
                    floodFill(nx, ny, neighborColor)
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

        canvas.drawText("ПОЛЬЩА / ЄС", mapWpx * 0.19f, mapHpx * 0.22f, countryLabelPaint)
        canvas.drawText("БІЛОРУСЬ", mapWpx * 0.42f, mapHpx * 0.18f, countryLabelPaint)
        canvas.drawText("РУМУНІЯ / МОЛДОВА", mapWpx * 0.34f, mapHpx * 0.56f, countryLabelPaint)
        canvas.drawText("РФ", mapWpx * 0.82f, mapHpx * 0.28f, countryLabelPaint)

        if (scaleFactor >= 1.45f) {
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
val mapWpx = 1100f
  val mapHpx = 760f
val normX = ((touchX - offsetX) / scaleFactor) / mapWpx
val normY = ((touchY - offsetY) / scaleFactor) / mapHpx
val tapped = RegionsRepository.findNearestRegion(normX, normY, s.regions, maxRadius = 0.055f)
s.selectedRegion = tapped
invalidate()
}
}
