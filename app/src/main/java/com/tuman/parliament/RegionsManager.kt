package com.tuman.parliament

import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

data class RegionInfo(
    val id: Int,
    val name: String,
    val mayor: String,
    val populationMln: Double,
    val monthlyIncomeBln: Double,
    val monthlyExpenseBln: Double,
    val centerX: Float,
    val centerY: Float,
    val poly: List<Pair<Float, Float>>,
    var isOccupied: Boolean = false,
    var totalCells: Int = 0,
    var occupiedCells: Int = 0
)

object RegionsRepository {
    fun createRegions(): MutableList<RegionInfo> = mutableListOf(
        // Северо-Запад и Полесье
        RegionInfo(1, "Волинська обл.", "Ігор Поліщук", 1.02, 0.32, 0.28, 41f, 23f,
            listOf(35f to 17f, 46f to 17f, 47f to 28f, 36f to 28f)),
        RegionInfo(2, "Рівненська обл.", "Олександр Третяк", 1.14, 0.35, 0.30, 50f, 23f,
            listOf(46f to 17f, 55f to 17f, 55f to 29f, 47f to 28f)),
        RegionInfo(3, "Житомирська обл.", "Сергій Сухомлин", 1.18, 0.38, 0.34, 60f, 24f,
            listOf(55f to 17f, 65f to 18f, 65f to 33f, 55f to 31f)),
        RegionInfo(4, "Київська обл. + Київ", "Віталій Кличко", 4.75, 2.40, 1.85, 70f, 27f,
            listOf(65f to 18f, 75f to 19f, 76f to 36f, 65f to 35f)),
        RegionInfo(5, "Чернігівська обл.", "Владислав Атрошенко", 0.96, 0.30, 0.29, 80f, 20f,
            listOf(75f to 12f, 86f to 13f, 85f to 29f, 75f to 29f)),
        RegionInfo(6, "Сумська обл.", "Олександр Лисенко", 1.04, 0.36, 0.33, 91f, 22f,
            listOf(86f to 13f, 97f to 17f, 95f to 32f, 85f to 30f)),

        // Запад
        RegionInfo(7, "Львівська обл.", "Андрій Садовий", 2.48, 0.95, 0.80, 36f, 34f,
            listOf(31f to 28f, 42f to 28f, 43f to 41f, 32f to 40f)),
        RegionInfo(8, "Тернопільська обл.", "Сергій Надал", 1.02, 0.30, 0.28, 45f, 35f,
            listOf(42f to 28f, 49f to 28f, 49f to 42f, 43f to 41f)),
        RegionInfo(9, "Хмельницька обл.", "Олександр Симчишин", 1.23, 0.38, 0.34, 52f, 35f,
            listOf(49f to 28f, 55f to 30f, 55f to 43f, 49f to 42f)),
        RegionInfo(14, "Закарпатська обл.", "Богдан Андріїв", 1.24, 0.34, 0.31, 30f, 44f,
            listOf(25f to 40f, 35f to 40f, 36f to 48f, 26f to 47f)),
        RegionInfo(15, "Івано-Франківська обл.", "Руслан Марцінків", 1.35, 0.40, 0.36, 38f, 45f,
            listOf(35f to 40f, 43f to 41f, 43f to 50f, 36f to 48f)),
        RegionInfo(16, "Чернівецька обл.", "Роман Клічук", 0.89, 0.26, 0.25, 47f, 46f,
            listOf(43f to 42f, 54f to 43f, 54f to 49f, 43f to 49f)),

        // Центр и Слобожанщина
        RegionInfo(10, "Вінницька обл.", "Сергій Моргунов", 1.51, 0.50, 0.44, 60f, 39f,
            listOf(55f to 31f, 65f to 34f, 65f to 47f, 55f to 45f)),
        RegionInfo(11, "Черкаська обл.", "Анатолій Бондаренко", 1.16, 0.42, 0.37, 71f, 40f,
            listOf(65f to 35f, 78f to 36f, 78f to 46f, 65f to 45f)),
        RegionInfo(12, "Полтавська обл.", "Олександр Мамай", 1.35, 0.68, 0.52, 85f, 37f,
            listOf(76f to 29f, 93f to 31f, 92f to 45f, 78f to 44f)),
        RegionInfo(13, "Харківська обл.", "Ігор Терехов", 2.60, 1.15, 0.95, 100f, 37f,
            listOf(93f to 30f, 108f to 32f, 107f to 46f, 92f to 45f)),

        // Промышленный Центр и Восток
        RegionInfo(17, "Кіровоградська обл.", "Андрій Райкович", 0.90, 0.34, 0.31, 72f, 50f,
            listOf(65f to 45f, 81f to 45f, 81f to 55f, 65f to 54f)),
        RegionInfo(18, "Дніпропетровська обл.", "Борис Філатов", 3.10, 1.55, 1.20, 88f, 50f,
            listOf(81f to 44f, 97f to 45f, 96f to 58f, 81f to 56f)),
        RegionInfo(19, "Донецька обл.", "Вадим Бойченко", 4.05, 1.85, 1.45, 103f, 53f,
            listOf(97f to 45f, 110f to 46f, 109f to 63f, 96f to 61f)),
        RegionInfo(20, "Луганська обл.", "Сергій Гайдай", 2.10, 0.85, 0.78, 113f, 44f,
            listOf(107f to 33f, 119f to 37f, 118f to 54f, 109f to 52f)),

        // Юг и Крым
        RegionInfo(21, "Одеська обл.", "Геннадій Труханов", 2.35, 1.05, 0.85, 60f, 61f,
            listOf(55f to 47f, 66f to 49f, 65f to 65f, 58f to 73f, 52f to 72f, 56f to 58f)),
        RegionInfo(22, "Миколаївська обл.", "Олександр Сєнкевич", 1.10, 0.44, 0.39, 71f, 60f,
            listOf(65f to 54f, 77f to 55f, 77f to 66f, 65f to 65f)),
        RegionInfo(23, "Херсонська обл.", "Ігор Колихаєв", 1.00, 0.36, 0.35, 82f, 64f,
            listOf(77f to 55f, 89f to 57f, 88f to 70f, 77f to 68f)),
        RegionInfo(24, "Запорізька обл.", "Анатолій Куртєв", 1.64, 0.78, 0.64, 93f, 62f,
            listOf(89f to 57f, 99f to 59f, 98f to 68f, 88f to 67f)),
        RegionInfo(25, "АР Крим", "Сергій Куніцин", 1.95, 0.72, 0.68, 84f, 77f,
            listOf(79f to 70f, 87f to 70f, 96f to 75f, 95f to 81f, 83f to 84f, 75f to 79f))
    )

    fun isPointInPoly(px: Float, py: Float, poly: List<Pair<Float, Float>>): Boolean {
        var inside = false
        var j = poly.size - 1
        for (i in poly.indices) {
            val xi = poly[i].first
            val yi = poly[i].second
            val xj = poly[j].first
            val yj = poly[j].second
            val intersect = ((yi > py) != (yj > py)) &&
                    (px < (xj - xi) * (py - yi) / ((yj - yi) + 0.0001f) + xi)
            if (intersect) inside = !inside
            j = i
        }
        return inside
    }

    fun findNearestRegionId(px: Float, py: Float, regions: List<RegionInfo>): Int {
        var bestId = 0
        var bestDist = 4.5f // Заполняем только микро-щели между областями (до 4.5 клеток)
        for (r in regions) {
            val d = hypot((px - r.centerX).toDouble(), (py - r.centerY).toDouble()).toFloat()
            if (d < bestDist) {
                bestDist = d
                bestId = r.id
            }
        }
        return bestId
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
