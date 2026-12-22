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

        // Оптимальное разрешение без разрыва тонких границ
        var sample = 1
        while (boundsOpts.outWidth / sample > 2000 || boundsOpts.outHeight / sample > 1500) {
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
        textSize = 22f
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
            val rawBorder = BooleanArray(w * h)
            val borderMask = BooleanArray(w * h)
            val claimKind = IntArray(w * h)

            // Более чувствительный порог для серых антиалиасинг-границ
            for (i in pixels.indices) {
                val p = pixels[i]
                val r = (p shr 16) and 0xFF
                val g = (p shr 8) and 0xFF
                val b = p and 0xFF
                rawBorder[i] = (r + g + b) < 540
            }

            // Утолщаем границы на 1 пиксель, чтобы закрыть все микроразрывы между странами и морем
            for (y in 1 until h - 1) {
                for (x in 1 until w - 1) {
                    val idx = y * w + x
                    if (rawBorder[idx] || rawBorder[idx - 1] || rawBorder[idx + 1] || rawBorder[idx - w] || rawBorder[idx + w]) {
                        borderMask[idx] = true
                    }
                }
            }

            // Поиск ближайшей неграничной точки, если координата попала прямо на линию границы
            fun findCleanStart(nx: Float, ny: Float): Int {
                val cx = (nx * w).toInt().coerceIn(2, w - 3)
                val cy = (ny * h).toInt().coerceIn(2, h - 3)
                val center = cy * w + cx
                if (!borderMask[center]) return center
                for (rad in 1..6) {
                    for (dy in -rad..rad) {
                        for (dx in -rad..rad) {
                            val tx = (cx + dx).coerceIn(2, w - 3)
                            val ty = (cy + dy).coerceIn(2, h - 3)
                            val tidx = ty * w + tx
                            if (!borderMask[tidx]) return tidx
                        }
                    }
                }
                return -1
            }

            fun floodFill(
                startNormX: Float,
                startNormY: Float,
                tintColor: Int,
                alpha: Float = 0.58f,
                kind: Int,
                maxPixels: Int = w * h
            ) {
                val startIdx = findCleanStart(startNormX, startNormY)
                if (startIdx == -1 || claimKind[startIdx] != 0) return

                val visited = BooleanArray(w * h)
                val tr = (tintColor shr 16) and 0xFF
                val tg = (tintColor shr 8) and 0xFF
                val tb = tintColor and 0xFF

                var head = 0
                var tail = 0
                queue[tail++] = startIdx
                visited[startIdx] = true

                // Сначала проверяем размер контура (защита от протечки в море или другую страну)
                while (head < tail) {
                    if (tail > maxPixels) return // Прерываем, если контур аномально огромный
                    val curr = queue[head++]
                    val cx = curr % w
                    val cy = curr / w

                    if (cx > 1) {
                        val n = curr - 1
                        if (!visited[n] && !borderMask[n] && claimKind[n] == 0) {
                            visited[n] = true; queue[tail++] = n
                        }
                    }
                    if (cx < w - 2) {
                        val n = curr + 1
                        if (!visited[n] && !borderMask[n] && claimKind[n] == 0) {
                            visited[n] = true; queue[tail++] = n
                        }
                    }
                    if (cy > 1) {
                        val n = curr - w
                        if (!visited[n] && !borderMask[n] && claimKind[n] == 0) {
                            visited[n] = true; queue[tail++] = n
                        }
                    }
                    if (cy < h - 2) {
                        val n = curr + w
                        if (!visited[n] && !borderMask[n] && claimKind[n] == 0) {
                            visited[n] = true; queue[tail++] = n
                        }
                    }
                }

                // Закрашиваем только проверенный замкнутый полигон
                for (i in 0 until tail) {
                    val idx = queue[i]
                    val orig = pixels[idx]
                    val or = (orig shr 16) and 0xFF
                    val og = (orig shr 8) and 0xFF
                    val ob = orig and 0xFF

                    val nr = (or * (1f - alpha) + tr * alpha).toInt()
                    val ng = (og * (1f - alpha) + tg * alpha).toInt()
                    val nb = (ob * (1f - alpha) + tb * alpha).toInt()
                    pixels[idx] = (0xFF shl 24) or (nr shl 16) or (ng shl 8) or nb
                    claimKind[idx] = kind
                }
            }

            // Максимум 3.5% площади карты на одну область Украины (100% защита от вытекания в море или Румынию)
            val maxRegionPixels = (w * h * 0.035).toInt()

            // 1. Все 25 регионов Украины
            for (reg in s.regions) {
                val color = when {
                    reg.id == selId -> Color.parseColor("#FACC15")
                    reg.isOccupied -> Color.parseColor("#DC2626")
                    else -> Color.parseColor("#2563EB")
                }
                floodFill(reg.normX, reg.normY, color, alpha = 0.62f, kind = 2, maxPixels = maxRegionPixels)
                for ((ex, ey) in reg.extraSeeds) {
                    floodFill(ex, ey, color, alpha = 0.62f, kind = 2, maxPixels = maxRegionPixels)
                }
            }
// 2. Моря (Чёрное, Азовское, Балтийское, Средиземное/Адриатика, Каспий)
val seaColor = Color.parseColor("#0284C7")
val seaSeeds = listOf(
0.48f to 0.70f, 0.58f to 0.71f, 0.70f to 0.68f, // Чёрное море
0.655f to 0.590f, 0.630f to 0.605f,              // Азовское море
0.15f to 0.07f, 0.21f to 0.04f,                  // Балтийское море
0.08f to 0.72f, 0.34f to 0.89f,                  // Адриатика и Эгейское море
0.96f to 0.76f                                   // Каспийское море
)
for ((sx, sy) in seaSeeds) {
floodFill(sx, sy, seaColor, alpha = 0.75f, kind = 1)
}
// 3. Соседние государства
val euColor = Color.parseColor("#16A34A")       // ЕС / НАТО
val byColor = Color.parseColor("#7C3AED")       // Беларусь
val ruColor = Color.parseColor("#B91C1C")       // РФ
val turkeyColor = Color.parseColor("#D97706")   // Турция
val caucasusColor = Color.parseColor("#0D9488") // Грузия / Армения / Азербайджан
// Калининградская область РФ
floodFill(0.215f, 0.112f, ruColor, alpha = 0.54f, kind = 3, maxPixels = maxRegionPixels)
// Все 6 областей Беларуси
val belarusSeeds = listOf(
0.345f to 0.135f, 0.420f to 0.125f, 0.475f to 0.135f,
0.345f to 0.210f, 0.420f to 0.205f, 0.485f to 0.210f
)
for ((bx, by) in belarusSeeds) {
floodFill(bx, by, byColor, alpha = 0.56f, kind = 3, maxPixels = maxRegionPixels)
}
// Страны Балтии (Литва, Латвия, Эстония)
val balticsSeeds = listOf(
0.265f to 0.095f, 0.285f to 0.055f, 0.310f to 0.020f
)
for ((lx, ly) in balticsSeeds) {
floodFill(lx, ly, euColor, alpha = 0.52f, kind = 3, maxPixels = maxRegionPixels * 2)
}
// Грузия и Армения (Кавказ)
val caucasusSeeds = listOf(
0.815f to 0.715f, 0.855f to 0.735f, 0.865f to 0.785f, 0.915f to 0.765f
)
for ((cx, cy) in caucasusSeeds) {
floodFill(cx, cy, caucasusColor, alpha = 0.56f, kind = 3, maxPixels = maxRegionPixels * 2)
}
// Заливка остальных регионов Европы, Турции и РФ
for (y in 2 until h - 2 step 4) {
for (x in 2 until w - 2 step 4) {
val idx = y * w + x
if (claimKind[idx] != 0 || borderMask[idx]) continue
val nx = x.toFloat() / w
val ny = y.toFloat() / h
val neighborColor = when {
ny > 0.77f && nx in 0.40f..0.85f -> turkeyColor
ny in 0.68f..0.83f && nx > 0.78f -> caucasusColor
nx in 0.30f..0.51f && ny in 0.09f..0.25f -> byColor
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
// Чёткие подписи стран по их реальному положению
canvas.drawText("БАЛТІЯ (ЄС/НАТО)", mapWpx * 0.28f, mapHpx * 0.06f, countryLabelPaint)
canvas.drawText("ПОЛЬЩА / ЄС (НАТО)", mapWpx * 0.16f, mapHpx * 0.23f, countryLabelPaint)
canvas.drawText("БІЛОРУСЬ", mapWpx * 0.41f, mapHpx * 0.18f, countryLabelPaint)
canvas.drawText("РУМУНІЯ / МОЛДОВА", mapWpx * 0.30f, mapHpx * 0.54f, countryLabelPaint)
canvas.drawText("ЧОРНЕ МОРЕ", mapWpx * 0.57f, mapHpx * 0.71f, countryLabelPaint)
canvas.drawText("ТУРЕЧЧИНА (НАТО)", mapWpx * 0.58f, mapHpx * 0.86f, countryLabelPaint)
canvas.drawText("ГРУЗІЯ / ВІРМЕНІЯ", mapWpx * 0.85f, mapHpx * 0.74f, countryLabelPaint)
canvas.drawText("РФ", mapWpx * 0.78f, mapHpx * 0.26f, countryLabelPaint)
for (reg in s.regions) {
val rx = reg.normX * mapWpx
val ry = reg.normY * mapHpx
val hasRes = reg.oilReservesMlnBarrels > 0.0 || reg.gasReservesBcm > 0.0 ||
reg.offshoreOilReservesMlnBarrels > 0.0 || reg.offshoreGasReservesBcm > 0.0
if (hasRes) {
canvas.drawText("⛽", rx, ry - 20f, aaBadgePaint)
}
if (reg.refineryCount > 0) {
canvas.drawText("🏭", rx + 18f, ry - 20f, aaBadgePaint)
}
if (reg.airDefenseBatteries > 0 && !reg.isOccupied) {
canvas.drawText("🛡️x${reg.airDefenseBatteries}", rx, ry - 15f, aaBadgePaint)
}
if (scaleFactor >= 1.35f) {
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
val totalOil = reg.oilReservesMlnBarrels + reg.offshoreOilReservesMlnBarrels
val totalGas = reg.gasReservesBcm + reg.offshoreGasReservesBcm
canvas.drawText(
"Нафта: ${String.format("%.1f", totalOil)} млн бар. | " +
"Газ: ${String.format("%.0f", totalGas)} млрд м³ | " +
"Житло: ${String.format("%.2f", reg.housingUnitsMln)} млн кв.",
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
val tapped = RegionsRepository.findNearestRegion(normX, normY, s.regions, maxRadius = 0.048f)
if (tapped != null) {
s.selectedRegion = tapped
invalidate()
return
}
val foreignTarget = when {
normX in 0.25f..0.34f && normY in 0.01f..0.11f -> WorldRepository.countries.find { it.id == "baltics" }
normX in 0.12f..0.26f && normY in 0.16f..0.34f -> WorldRepository.countries.find { it.id == "poland" }
normX in 0.25f..0.38f && normY in 0.46f..0.60f -> WorldRepository.countries.find { it.id == "romania" }
normX in 0.30f..0.49f && normY in 0.10f..0.25f -> WorldRepository.countries.find { it.id == "belarus" }
normX in 0.78f..0.92f && normY in 0.68f..0.82f -> WorldRepository.countries.find { it.id == "georgia" }
normX > 0.68f && normY in 0.15f..0.58f -> WorldRepository.countries.find { it.id == "russia" }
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
