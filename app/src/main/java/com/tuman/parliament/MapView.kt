package com.tuman.parliament

import android.app.AlertDialog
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
    private val aaBadgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#38BDF8")
        textSize = 16f
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
        setShadowLayer(4f, 1f, 1f, Color.BLACK)
    }
    private val countryLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 24f
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
        setShadowLayer(5f, 2f, 2f, Color.BLACK)
    }

    private val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#F20F172A")
    }
    private val cardStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        color = Color.parseColor("#3B82F6")
    }
    private val cardTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 34f
        isFakeBoldText = true
    }
    private val cardTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#CBD5E1")
        textSize = 25f
    }
    private val btnPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#1D4ED8")
    }
    private val btnTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 22f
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

            // 1. Все 25 регионов Украины (включая Одессу, Запорожье и весь Крым)
            for (reg in s.regions) {
                val color = when {
                    reg.id == selId -> Color.parseColor("#FACC15")
                    reg.isOccupied -> Color.parseColor("#DC2626")
                    else -> Color.parseColor("#2563EB")
                }
                floodFill(reg.normX, reg.normY, color, alpha = 0.58f, kind = 2)
                for ((ex, ey) in reg.extraSeeds) {
                    floodFill(ex, ey, color, alpha = 0.58f, kind = 2)
                }
            }

            // 2. Моря: раскрашиваем только незанятые области вне сетки Украины
            val seaColor = Color.parseColor("#0284C7")
            val seaSeeds = listOf(
                0.48f to 0.70f, 0.62f to 0.71f, 0.72f to 0.67f,
                0.16f to 0.08f, 0.12f to 0.72f, 0.34f to 0.88f,
                0.96f to 0.75f
            )
            for ((sx, sy) in seaSeeds) {
                floodFill(sx, sy, seaColor, alpha = 0.72f, kind = 1)
            }

            // 3. Точная сетка Украины перекрывает возможные потеки заливки
            for (gy in 0 until s.mapH) {
                for (gx in 0 until s.mapW) {
                    val owner = s.ownerGrid[gy * s.mapW + gx].toInt()
                    if (owner != 1 && owner != 2) continue

                    val regId = s.regionGrid[gy * s.mapW + gx].toInt()
                    val reg = s.regions.firstOrNull { it.id == regId } ?: continue
                    val color = when {
                        reg.id == selId -> Color.parseColor("#FACC15")
                        reg.isOccupied || owner == 2 -> Color.parseColor("#DC2626")
                        else -> Color.parseColor("#2563EB")
                    }
                    val tr = (color shr 16) and 0xFF
                    val tg = (color shr 8) and 0xFF
                    val tb = color and 0xFF
                    val left = (gx.toFloat() / s.mapW * w).toInt()
                    val right = (((gx + 1).toFloat() / s.mapW * w).toInt()).coerceAtMost(w)
                    val top = (gy.toFloat() / s.mapH * h).toInt()
                    val bottom = (((gy + 1).toFloat() / s.mapH * h).toInt()).coerceAtMost(h)

                    for (py in top until bottom) {
                        var pi = py * w + left
                        for (px in left until right) {
                            if (!borderMask[pi]) {
                                val orig = pixels[pi]
                                val or = (orig shr 16) and 0xFF
                                val og = (orig shr 8) and 0xFF
                                val ob = orig and 0xFF
                                val nr = (or * 0.42f + tr * 0.58f).toInt()
                                val ng = (og * 0.42f + tg * 0.58f).toInt()
                                val nb = (ob * 0.42f + tb * 0.58f).toInt()
                                pixels[pi] = (0xFF shl 24) or (nr shl 16) or (ng shl 8) or nb
                                claimKind[pi] = 2
                            }
                            pi++
                        }
                    }
                }
            }

            // 4. Соседи: ЕС/Молдова, Беларусь, РФ, Турция, Кавказ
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
canvas.drawText("ПОЛЬЩА / ЄС (НАТО)", mapWpx * 0.16f, mapHpx * 0.24f, countryLabelPaint)
canvas.drawText("БІЛОРУСЬ", mapWpx * 0.38f, mapHpx * 0.19f, countryLabelPaint)
canvas.drawText("РУМУНІЯ (НАТО) / МОЛДОВА", mapWpx * 0.29f, mapHpx * 0.54f, countryLabelPaint)
canvas.drawText("ЧОРНЕ МОРЕ", mapWpx * 0.55f, mapHpx * 0.72f, countryLabelPaint)
canvas.drawText("ТУРЕЧЧИНА (НАТО)", mapWpx * 0.58f, mapHpx * 0.85f, countryLabelPaint)
canvas.drawText("КАВКАЗ", mapWpx * 0.85f, mapHpx * 0.73f, countryLabelPaint)
canvas.drawText("РФ", mapWpx * 0.80f, mapHpx * 0.28f, countryLabelPaint)
for (reg in s.regions) {
val rx = reg.normX * mapWpx
val ry = reg.normY * mapHpx
if (reg.oilReservesMlnBarrels > 0.0 || reg.gasReservesBcm > 0.0 ||
    reg.offshoreOilReservesMlnBarrels > 0.0 || reg.offshoreGasReservesBcm > 0.0) {
canvas.drawText("⛽", rx, ry - 20f, aaBadgePaint)
}
if (reg.refineryCount > 0) {
canvas.drawText("🏭", rx + 18f, ry - 20f, aaBadgePaint)
}
if (reg.airDefenseBatteries > 0 && !reg.isOccupied) {
canvas.drawText("🛡️x${reg.airDefenseBatteries}", rx, ry - 15f, aaBadgePaint)
}
if (scaleFactor >= 1.40f) {
val shortName = reg.name.replace(" обл.", "").replace(" + Київ", "")
canvas.drawText(shortName, rx, ry, regionLabelPaint)
}
}
canvas.restore()
s.selectedRegion?.let { reg ->
drawRegionCard(canvas, reg)
}
}
private fun getBribeBtnRect(): RectF {
val margin = 20f
val cardH = 420f
val top = height - cardH - 14f
val midX = width / 2f
return RectF(margin + 20f, top + 230f, midX - 8f, top + 284f)
}
private fun getDossierBtnRect(): RectF {
val margin = 20f
val cardH = 420f
val top = height - cardH - 14f
val midX = width / 2f
return RectF(midX + 8f, top + 230f, width - margin - 20f, top + 284f)
}
private fun getAirDefenseBtnRect(): RectF {
val margin = 20f
val cardH = 420f
val top = height - cardH - 14f
return RectF(margin + 20f, top + 292f, width - margin - 20f, top + 352f)
}
private fun drawRegionCard(canvas: Canvas, reg: RegionInfo) {
val margin = 20f
val cardH = 420f
val rect = RectF(margin, height - cardH - 14f, width - margin, height - 14f)
cardStrokePaint.color = if (reg.isOccupied) Color.parseColor("#EF4444") else Color.parseColor("#3B82F6")
canvas.drawRoundRect(rect, 22f, 22f, cardBgPaint)
canvas.drawRoundRect(rect, 22f, 22f, cardStrokePaint)
val (_, aaMult) = RegionsRepository.getAirDefenseTechEra(s.year)
val status = if (reg.isOccupied) "🔴 ОКУПОВАНО РФ"
else "🔵 УКРАЇНА | Лояльність: ${reg.loyalty}% | ППО: ${reg.airDefenseBatteries} див. (${aaMult}x)"
val x = rect.left + 22f
var y = rect.top + 42f
canvas.drawText("${reg.name}   [✕]", x, y, cardTitlePaint)
y += 35f
cardTextPaint.color = if (reg.isOccupied) Color.parseColor("#FCA5A5") else Color.parseColor("#86EFAC")
canvas.drawText(status, x, y, cardTextPaint)
y += 34f
cardTextPaint.color = Color.parseColor("#E2E8F0")
canvas.drawText("Мер: ${reg.mayor}  |  Нас.: ${reg.populationMln} млн", x, y, cardTextPaint)
y += 34f
val inc = if (reg.isOccupied) 0.0 else reg.monthlyIncomeBln
val exp = if (reg.isOccupied) 0.0 else reg.monthlyExpenseBln
canvas.drawText("Бюджет: +${String.format("%.2f", inc)} / -${String.format("%.2f", exp)} млрд/міс", x, y, cardTextPaint)
y += 34f
cardTextPaint.textSize = 20f
canvas.drawText(
    "Нафта: ${String.format("%.1f", reg.oilReservesMlnBarrels + reg.offshoreOilReservesMlnBarrels)} млн бар. | " +
            "Газ: ${String.format("%.0f", reg.gasReservesBcm + reg.offshoreGasReservesBcm)} млрд м³ | " +
            "Житло: ${String.format("%.2f", reg.housingUnitsMln)} млн квартир",
    x, y, cardTextPaint
)
cardTextPaint.textSize = 25f
if (!reg.isOccupied) {
val bribeRect = getBribeBtnRect()
val bribeCost = SwampBribes.getDynamicBribeCost(s, 18.0).toInt()
btnPaint.color = Color.parseColor("#1D4ED8")
canvas.drawRoundRect(bribeRect, 12f, 12f, btnPaint)
canvas.drawText("🤝 Підкупити (${bribeCost}₽)", bribeRect.centerX(), bribeRect.centerY() + 8f, btnTextPaint)
val dosRect = getDossierBtnRect()
btnPaint.color = Color.parseColor("#334155")
canvas.drawRoundRect(dosRect, 12f, 12f, btnPaint)
canvas.drawText("📖 Досьє мера", dosRect.centerX(), dosRect.centerY() + 8f, btnTextPaint)
val aaRect = getAirDefenseBtnRect()
val stock = WorldRepository.getAvailableAirDefenseStock()
btnPaint.color = if (s.year >= 2014) Color.parseColor("#0F766E") else Color.parseColor("#475569")
canvas.drawRoundRect(aaRect, 12f, 12f, btnPaint)
val aaLabel = if (s.year < 2014) "🔒 ППО в області доступне з 2014 року"
else if (stock > 0) "🛡️ Розгорнути ППО зі складу (є $stock шт.)"
else "🛡️ Розгорнути дивізіон ППО ($1.2B ЗВР)"
canvas.drawText(aaLabel, aaRect.centerX(), aaRect.centerY() + 8f, btnTextPaint)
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
if (currentReg != null && touchY >= height - 435f) {
if (!currentReg.isOccupied) {
if (getBribeBtnRect().contains(touchX, touchY)) {
Toast.makeText(context, RegionsRepository.bribeMayor(s, currentReg), Toast.LENGTH_LONG).show()
invalidate()
return
}
if (getDossierBtnRect().contains(touchX, touchY)) {
val bio = RegionsRepository.getCurrentMayorBio(currentReg)
val historyText = currentReg.mayorHistory.joinToString("\n") { "• ${it.first} р.: ${it.second}" }
AlertDialog.Builder(context)
.setTitle("Мер: ${currentReg.mayor} (${currentReg.name})")
.setMessage("ХТО ВІН І ЗА КОГО:\n$bio\n\nІСТОРІЯ МЕРІВ РЕГІОНУ:\n$historyText")
.setPositiveButton("OK", null)
.show()
return
}
if (getAirDefenseBtnRect().contains(touchX, touchY)) {
Toast.makeText(context, RegionsRepository.deployAirDefenseToRegion(s, currentReg), Toast.LENGTH_LONG).show()
invalidate()
return
}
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
if (tapped != null) {
s.selectedRegion = tapped
invalidate()
return
}
val foreignTarget = when {
normX in 0.12f..0.26f && normY in 0.16f..0.34f -> WorldRepository.countries.find { it.id == "poland" }
normX in 0.25f..0.38f && normY in 0.46f..0.60f -> WorldRepository.countries.find { it.id == "romania" }
normX in 0.30f..0.46f && normY in 0.10f..0.26f -> WorldRepository.countries.find { it.id == "belarus" }
normX > 0.72f && normY in 0.20f..0.55f -> WorldRepository.countries.find { it.id == "russia" }
else -> null
}
if (foreignTarget != null && s.isAtWar) {
AlertDialog.Builder(context)
.setTitle("⚔️ Наступ на регіон: ${foreignTarget.flag} ${foreignTarget.name}")
.setMessage(
if (foreignTarget.isNato)
"⚠️ УВАГА! ${foreignTarget.name} є членом БЛОКУ НАТО!\nЗахоплення їхньої області активує СТАТТЮ 5 НАТО — усі країни альянсу оголосять війну Україні!"
else
"Віддати наказ ЗСУ атакувати прикордонний регіон (${foreignTarget.name})?"
)
.setPositiveButton("Атакувати") { _, _ ->
if (foreignTarget.isNato) {
WorldRepository.triggerNatoArticle5AgainstUkraine(s, foreignTarget.name)
} else {
foreignTarget.relationToUkraine = -100
s.treasuryBln += 8.0
s.addLog("⚔️ ЗСУ провели операцію на території ${foreignTarget.name} (+8 млрд трофеїв/ресурсів)!")
}
invalidate()
}
.setNegativeButton("Скасувати", null)
.show()
}
}
}
