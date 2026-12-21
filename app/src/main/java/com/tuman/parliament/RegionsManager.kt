package com.tuman.parliament

import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

data class RegionInfo(
    val id: Int,
    val name: String,
    var mayor: String,
    val mayorHistory: List<Pair<Int, String>>, // (год смены, имя мэра)
    val populationMln: Double,
    val monthlyIncomeBln: Double,
    val monthlyExpenseBln: Double,
    val normX: Float,
    val normY: Float,
    val extraSeeds: List<Pair<Float, Float>> = emptyList(),
    var loyalty: Int = 50,
    var isOccupied: Boolean = false,
    var isMayorArrested: Boolean = false,
    var totalCells: Int = 0,
    var occupiedCells: Int = 0
)

object RegionsRepository {
    fun createRegions(): MutableList<RegionInfo> = mutableListOf(
        RegionInfo(1, "Волинська обл.", "Антон Кривицький",
            listOf(2000 to "Антон Кривицький", 2006 to "Богдан Шиба", 2010 to "Микола Романюк", 2020 to "Ігор Поліщук"),
            1.02, 0.32, 0.28, 0.325f, 0.315f),
        RegionInfo(2, "Рівненська обл.", "Віктор Чайка",
            listOf(2000 to "Віктор Чайка", 2008 to "Володимир Хомко", 2020 to "Олександр Третяк"),
            1.14, 0.35, 0.30, 0.375f, 0.315f),
        RegionInfo(3, "Житомирська обл.", "Георгій Буравков",
            listOf(2000 to "Георгій Буравков", 2006 to "Віра Шелудченко", 2010 to "Володимир Дебой", 2015 to "Сергій Сухомлин"),
            1.18, 0.38, 0.34, 0.432f, 0.335f),
        RegionInfo(4, "Київська обл. + Київ", "Олександр Омельченко",
            listOf(2000 to "Олександр Омельченко", 2006 to "Леонід Черновецький", 2012 to "Олександр Попов", 2014 to "Віталій Кличко"),
            4.75, 2.40, 1.85, 0.495f, 0.345f),
        RegionInfo(5, "Чернігівська обл.", "Олександр Соколов",
            listOf(2000 to "Віталій Косих", 2002 to "Олександр Соколов", 2015 to "Владислав Атрошенко", 2023 to "ВГА / Олександр Ломако"),
            0.96, 0.30, 0.29, 0.548f, 0.295f),
        RegionInfo(6, "Сумська обл.", "Володимир Омельченко",
            listOf(2000 to "Олександр Андронов", 2003 to "Володимир Омельченко", 2006 to "Геннадій Мінаєв", 2014 to "Олександр Лисенко"),
            1.04, 0.36, 0.33, 0.612f, 0.318f),

        RegionInfo(7, "Львівська обл.", "Василь Куйбіда",
            listOf(2000 to "Василь Куйбіда", 2002 to "Любомир Буняк", 2006 to "Андрій Садовий"),
            2.48, 0.95, 0.80, 0.305f, 0.388f),
        RegionInfo(8, "Тернопільська обл.", "Анатолій Кучеренко",
            listOf(2000 to "Анатолій Кучеренко", 2002 to "Богдан Левків", 2006 to "Роман Заставний", 2010 to "Сергій Надал"),
            1.02, 0.30, 0.28, 0.355f, 0.402f),
        RegionInfo(9, "Хмельницька обл.", "Михайло Чекман",
            listOf(2000 to "Михайло Чекман", 2002 to "Микола Приступа", 2006 to "Сергій Мельник", 2015 to "Олександр Симчишин"),
            1.23, 0.38, 0.34, 0.398f, 0.402f),
        RegionInfo(10, "Вінницька обл.", "Дмитро Дворкіс",
            listOf(2000 to "Дмитро Дворкіс", 2002 to "Олександр Домбровський", 2006 to "Володимир Гройсман", 2014 to "Сергій Моргунов"),
            1.51, 0.50, 0.44, 0.448f, 0.435f),
        RegionInfo(11, "Черкаська обл.", "Володимир Олійник",
            listOf(2000 to "Володимир Олійник", 2002 to "Анатолій Волошин", 2006 to "Сергій Одарич", 2015 to "Анатолій Бондаренко"),
            1.16, 0.42, 0.37, 0.518f, 0.415f),
        RegionInfo(12, "Полтавська обл.", "Анатолій Кукоба",
            listOf(2000 to "Анатолій Кукоба", 2006 to "Андрій Матковський", 2010 to "Олександр Мамай", 2023 to "Катерина Ямщикова"),
            1.35, 0.68, 0.52, 0.592f, 0.398f),
        RegionInfo(13, "Харківська обл.", "Михайло Пилипчук",
            listOf(2000 to "Михайло Пилипчук", 2002 to "Володимир Шумілкін", 2006 to "Михайло Добкін", 2010 to "Геннадій Кернес", 2021 to "Ігор Терехов"),
            2.60, 1.15, 0.95, 0.675f, 0.415f),

        RegionInfo(14, "Закарпатська обл.", "Степан Сембер",
            listOf(2000 to "Степан Сембер", 2002 to "Віктор Погорєлов", 2006 to "Сергій Ратушняк", 2015 to "Богдан Андріїв"),
            1.24, 0.34, 0.31, 0.272f, 0.448f),
        RegionInfo(15, "Івано-Франківська обл.", "Зіновій Шкутяк",
            listOf(2000 to "Зіновій Шкутяк", 2006 to "Віктор Анушкевичус", 2015 to "Руслан Марцінків"),
            1.35, 0.40, 0.36, 0.320f, 0.448f),
        RegionInfo(16, "Чернівецька обл.", "Микола Федорук",
            listOf(2000 to "Микола Федорук", 2011 to "Віталій Михайлішин", 2014 to "Олексій Каспрук", 2020 to "Роман Клічук"),
            0.89, 0.26, 0.25, 0.375f, 0.468f),

        RegionInfo(17, "Кіровоградська обл.", "Олександр Нікулін",
            listOf(2000 to "Олександр Нікулін", 2006 to "Володимир Пузаков", 2010 to "Олександр Саінсус", 2015 to "Андрій Райкович"),
            0.90, 0.34, 0.31, 0.545f, 0.478f,
            extraSeeds = listOf(0.515f to 0.475f)),
        RegionInfo(18, "Дніпропетровська обл.", "Іван Куліченко",
            listOf(2000 to "Іван Куліченко", 2015 to "Борис Філатов"),
            3.10, 1.55, 1.20, 0.625f, 0.482f),
        RegionInfo(19, "Донецька обл.", "Володимир Рибак",
            listOf(2000 to "Володимир Рибак", 2002 to "Олександр Лук'янченко", 2015 to "Вадим Бойченко"),
            4.05, 1.85, 1.45, 0.720f, 0.495f),
        RegionInfo(20, "Луганська обл.", "Анатолій Ягоферов",
            listOf(2000 to "Анатолій Ягоферов", 2002 to "Євген Бурлаченко", 2006 to "Сергій Кравченко", 2014 to "ВГА / Сергій Гайдай"),
            2.10, 0.85, 0.78, 0.775f, 0.445f,
            extraSeeds = listOf(0.755f to 0.465f)),

        // Одесская область: основной центр + юг (Буджак) + северный полигон
        RegionInfo(21, "Одеська обл.", "Руслан Боделан",
            listOf(2000 to "Руслан Боделан", 2005 to "Едуард Гурвіц", 2010 to "Олексій Костусєв", 2014 to "Геннадій Труханов"),
            2.35, 1.05, 0.85, 0.482f, 0.535f,
            extraSeeds = listOf(0.442f to 0.595f, 0.462f to 0.562f, 0.472f to 0.505f)),
        RegionInfo(22, "Миколаївська обл.", "Володимир Чайка",
            listOf(2000 to "Володимир Чайка", 2013 to "Юрій Гранатуров", 2015 to "Олександр Сєнкевич"),
            1.10, 0.44, 0.39, 0.532f, 0.535f),
        RegionInfo(23, "Херсонська обл.", "Микола Ординський",
            listOf(2000 to "Микола Ординський", 2002 to "Володимир Сальдо", 2014 to "Володимир Миколаєнко", 2020 to "Ігор Колихаєв"),
            1.00, 0.36, 0.35, 0.595f, 0.568f),
        // Запорожская область: центр + приазовская часть (Бердянск / Мелитополь)
        RegionInfo(24, "Запорізька обл.", "Олександр Поляк",
            listOf(2000 to "Олександр Поляк", 2003 to "Євген Карташов", 2010 to "Олександр Сін", 2015 to "Володимир Буряк", 2021 to "Анатолій Куртєв"),
            1.64, 0.78, 0.64, 0.665f, 0.545f,
            extraSeeds = listOf(0.642f to 0.565f, 0.685f to 0.555f)),
        // АР Крым: степной центр + ЮБК + Керченский полуостров + Перекоп
        RegionInfo(25, "АР Крим", "Олександр Єрмак",
            listOf(2000 to "Олександр Єрмак", 2006 to "Геннадій Бабенко", 2010 to "Віктор Агєєв", 2014 to "Представник Президента в АРК"),
            1.95, 0.72, 0.68, 0.608f, 0.655f,
            extraSeeds = listOf(0.585f to 0.648f, 0.642f to 0.648f, 0.598f to 0.625f, 0.605f to 0.675f))
    )

    fun updateMayorsForYear(s: GameState) {
        for (reg in s.regions) {
            if (reg.isMayorArrested) continue
            val candidateMayor = reg.mayorHistory.lastOrNull { s.year >= it.first }?.second
            if (candidateMayor != null && candidateMayor != reg.mayor) {
                val oldMayor = reg.mayor
                reg.mayor = candidateMayor
                reg.loyalty = (40 + Random.nextInt(25)).coerceIn(20, 80)
                s.addLog("🏛 МІСЦЕВІ ВИБОРИ (${reg.name}): Новим мером став $candidateMayor замість $oldMayor.")
            }
        }
    }

    fun bribeMayor(s: GameState, reg: RegionInfo): String {
        if (s.isImprisoned) return "Ви у в'язниці!"
        if (reg.isOccupied) return "Область окупована ворогом!"
        val cost = SwampBribes.getDynamicBribeCost(s, baseCost = 18.0)
        if (CrisesAndSwamp.swampRubles < cost) {
            return "Потрібно ${cost.toInt()} млрд ₽ болотної валюти для підкупу мера!"
        }
        CrisesAndSwamp.swampRubles -= cost
        s.corruption = min(95f, s.corruption + 2.0f)

        val nabuRisk = ((s.budgetItems[10].allocation - 100f) * 0.35f).coerceIn(5f, 45f)
        return if (Random.nextFloat() * 100f < nabuRisk) {
            reg.isMayorArrested = true
            val arrestedName = reg.mayor
            reg.mayor = "В.о. мера (після обшуку НАБУ)"
            reg.loyalty = 35
            CrisesAndSwamp.arrestPerson(
                name = arrestedName,
                role = "Мер (${reg.name})",
                crime = "Хабар ${cost.toInt()} млрд ₽ та розкрадання бюджету",
                days = 240,
                baseBail = cost * 1.4,
                isPlayerAlly = true
            )
            val msg = "🚨 ОБЛАВА НАБУ в ${reg.name}: Мера $arrestedName затримано на хабарі!"
            s.addLog(msg)
            msg
        } else {
            reg.loyalty = min(100, reg.loyalty + 25)
            s.playerTrust = min(100f, s.playerTrust + 1.5f)
            val msg = "🤝 Мер ${reg.mayor} (${reg.name}) отримав ${cost.toInt()} млрд ₽! Лояльність: ${reg.loyalty}% (+податки регіону)."
            s.addLog(msg)
            msg
        }
    }

    fun findNearestRegion(normX: Float, normY: Float, regions: List<RegionInfo>, maxRadius: Float = 0.055f): RegionInfo? {
        var best: RegionInfo? = null
        var bestDist = maxRadius
        for (r in regions) {
            val d = hypot((normX - r.normX).toDouble(), (normY - r.normY).toDouble()).toFloat()
            if (d < bestDist) {
                bestDist = d
                best = r
            }
            for ((ex, ey) in r.extraSeeds) {
val ed = hypot((normX - ex).toDouble(), (normY - ey).toDouble()).toFloat()
if (ed < bestDist) {
bestDist = ed
best = r
}
}
}
return best
}
fun syncRegionsWithGrid(s: GameState, applyCapturePenalties: Boolean) {
for (r in s.regions) {
r.totalCells = 0
r.occupiedCells = 0
}
for (y in 0 until s.mapH) {
for (x in 0 until s.mapW) {
val idx = y * s.mapW + x
val regId = s.regionGrid[idx].toInt()
if (regId in 1..s.regions.size) {
val reg = s.regions[regId - 1]
reg.totalCells++
if (s.ownerGrid[idx] == 2.toByte()) {
reg.occupiedCells++
}
}
}
}
for (reg in s.regions) {
if (reg.totalCells == 0) continue
val ratio = reg.occupiedCells.toFloat() / reg.totalCells.toFloat()
val nowOccupied = ratio >= 0.55f
if (nowOccupied && !reg.isOccupied) {
reg.isOccupied = true
for (i in s.regionGrid.indices) {
if (s.regionGrid[i].toInt() == reg.id) s.ownerGrid[i] = 2
}
if (applyCapturePenalties) {
s.populationMln = max(10.0, s.populationMln - reg.populationMln)
s.playerTrust = max(0f, s.playerTrust - 6.0f)
s.presidentHatred = min(100f, s.presidentHatred + 7.5f)
s.addLog("⚠️ ОКУПАЦІЯ: Ворог захопив ${reg.name} (мер: ${reg.mayor})! Втрачено ${reg.populationMln} млн нас., доходи області та довіру громадян!")
}
} else if (!nowOccupied && reg.isOccupied && ratio <= 0.25f) {
reg.isOccupied = false
for (i in s.regionGrid.indices) {
if (s.regionGrid[i].toInt() == reg.id) s.ownerGrid[i] = 1
}
if (applyCapturePenalties) {
s.populationMln = min(52.0, s.populationMln + reg.populationMln * 0.75)
s.playerTrust = min(100f, s.playerTrust + 5.0f)
s.presidentHatred = max(0f, s.presidentHatred - 5.0f)
s.addLog("🇺🇦 ЗВІЛЬНЕННЯ: ЗСУ повернули ${reg.name} під контроль України!")
}
}
}
}
}
