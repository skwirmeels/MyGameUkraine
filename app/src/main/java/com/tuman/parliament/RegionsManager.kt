package com.tuman.parliament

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
        RegionInfo(1, "Волинська обл.", "Ігор Поліщук", 1.02, 0.32, 0.28, 43f, 24f,
            listOf(39f to 18f, 47f to 18f, 48f to 29f, 39f to 29f)),
        RegionInfo(2, "Рівненська обл.", "Олександр Третяк", 1.14, 0.35, 0.30, 51f, 24f,
            listOf(47f to 18f, 55f to 18f, 55f to 31f, 48f to 29f)),
        RegionInfo(3, "Житомирська обл.", "Сергій Сухомлин", 1.18, 0.38, 0.34, 60f, 26f,
            listOf(55f to 19f, 65f to 19f, 65f to 35f, 55f to 33f)),
        RegionInfo(4, "Київська обл. + Київ", "Віталій Кличко", 4.75, 2.40, 1.85, 70f, 28f,
            listOf(65f to 19f, 75f to 20f, 76f to 38f, 65f to 37f)),
        RegionInfo(5, "Чернігівська обл.", "Владислав Атрошенко", 0.96, 0.30, 0.29, 79f, 21f,
            listOf(75f to 14f, 86f to 14f, 85f to 30f, 75f to 30f)),
        RegionInfo(6, "Сумська обл.", "Олександр Лисенко", 1.04, 0.36, 0.33, 90f, 24f,
            listOf(86f to 15f, 96f to 18f, 95f to 34f, 85f to 32f)),

        RegionInfo(7, "Львівська обл.", "Андрій Садовий", 2.48, 0.95, 0.80, 38f, 35f,
            listOf(33f to 29f, 43f to 29f, 44f to 42f, 33f to 41f)),
        RegionInfo(8, "Тернопільська обл.", "Сергій Надал", 1.02, 0.30, 0.28, 46f, 36f,
            listOf(43f to 30f, 49f to 30f, 49f to 43f, 44f to 42f)),
        RegionInfo(9, "Хмельницька обл.", "Олександр Симчишин", 1.23, 0.38, 0.34, 52f, 36f,
            listOf(49f to 30f, 55f to 32f, 55f to 44f, 49f to 43f)),
        RegionInfo(10, "Вінницька обл.", "Сергій Моргунов", 1.51, 0.50, 0.44, 60f, 40f,
            listOf(55f to 34f, 65f to 36f, 65f to 48f, 55f to 46f)),
        RegionInfo(11, "Черкаська обл.", "Анатолій Бондаренко", 1.16, 0.42, 0.37, 71f, 41f,
            listOf(65f to 37f, 77f to 38f, 77f to 47f, 65f to 46f)),
        RegionInfo(12, "Полтавська обл.", "Олександр Мамай", 1.35, 0.68, 0.52, 84f, 38f,
            listOf(76f to 30f, 92f to 33f, 91f to 46f, 77f to 45f)),
        RegionInfo(13, "Харківська обл.", "Ігор Терехов", 2.60, 1.15, 0.95, 98f, 39f,
            listOf(92f to 32f, 106f to 34f, 105f to 48f, 91f to 46f)),

        RegionInfo(14, "Закарпатська обл.", "Богдан Андріїв", 1.24, 0.34, 0.31, 32f, 45f,
            listOf(27f to 41f, 36f to 41f, 37f to 49f, 28f to 48f)),
        RegionInfo(15, "Івано-Франківська обл.", "Руслан Марцінків", 1.35, 0.40, 0.36, 39f, 45f,
            listOf(36f to 41f, 43f to 42f, 43f to 51f, 37f to 49f)),
        RegionInfo(16, "Чернівецька обл.", "Роман Клічук", 0.89, 0.26, 0.25, 46f, 47f,
            listOf(43f to 43f, 52f to 44f, 52f to 50f, 43f to 50f)),

        RegionInfo(17, "Кіровоградська обл.", "Андрій Райкович", 0.90, 0.34, 0.31, 72f, 51f,
            listOf(65f to 46f, 80f to 47f, 80f to 56f, 64f to 55f)),
        RegionInfo(18, "Дніпропетровська обл.", "Борис Філатов", 3.10, 1.55, 1.20, 87f, 52f,
            listOf(80f to 46f, 96f to 47f, 95f to 59f, 80f to 58f)),
        RegionInfo(19, "Донецька обл.", "Вадим Бойченко", 4.05, 1.85, 1.45, 102f, 54f,
            listOf(96f to 47f, 108f to 48f, 107f to 64f, 95f to 62f)),
        RegionInfo(20, "Луганська обл.", "Сергій Гайдай", 2.10, 0.85, 0.78, 111f, 47f,
            listOf(105f to 36f, 116f to 40f, 115f to 57f, 106f to 55f)),

        RegionInfo(21, "Одеська обл.", "Геннадій Труханов", 2.35, 1.05, 0.85, 61f, 62f,
            listOf(54f to 48f, 66f to 50f, 65f to 73f, 53f to 72f)),
        RegionInfo(22, "Миколаївська обл.", "Олександр Сєнкевич", 1.10, 0.44, 0.39, 71f, 61f,
            listOf(65f to 55f, 76f to 56f, 76f to 67f, 65f to 66f)),
        RegionInfo(23, "Херсонська обл.", "Ігор Колихаєв", 1.00, 0.36, 0.35, 81f, 65f,
            listOf(76f to 57f, 88f to 59f, 87f to 71f, 75f to 69f)),
        RegionInfo(24, "Запорізька обл.", "Анатолій Куртєв", 1.64, 0.78, 0.64, 92f, 63f,
            listOf(87f to 58f, 98f to 60f, 97f to 70f, 87f to 69f)),
        RegionInfo(25, "АР Крим", "Сергій Куніцин", 1.95, 0.72, 0.68, 83f, 78f,
            listOf(75f to 72f, 93f to 73f, 91f to 84f, 74f to 83f))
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
                // Перекрашиваем всю область в цвет РФ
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
