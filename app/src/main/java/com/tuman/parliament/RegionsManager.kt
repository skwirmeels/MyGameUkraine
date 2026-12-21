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
    val normX: Float,
    val normY: Float,
    val extraSeeds: List<Pair<Float, Float>> = emptyList(),
    var isOccupied: Boolean = false,
    var totalCells: Int = 0,
    var occupiedCells: Int = 0
)

object RegionsRepository {
    fun createRegions(): MutableList<RegionInfo> = mutableListOf(
        RegionInfo(1, "Волинська обл.", "Ігор Поліщук", 1.02, 0.32, 0.28, 0.325f, 0.315f),
        RegionInfo(2, "Рівненська обл.", "Олександр Третяк", 1.14, 0.35, 0.30, 0.375f, 0.315f),
        RegionInfo(3, "Житомирська обл.", "Сергій Сухомлин", 1.18, 0.38, 0.34, 0.432f, 0.335f),
        RegionInfo(4, "Київська обл. + Київ", "Віталій Кличко", 4.75, 2.40, 1.85, 0.495f, 0.345f),
        RegionInfo(5, "Чернігівська обл.", "Владислав Атрошенко", 0.96, 0.30, 0.29, 0.548f, 0.295f),
        RegionInfo(6, "Сумська обл.", "Олександр Лисенко", 1.04, 0.36, 0.33, 0.612f, 0.318f),

        RegionInfo(7, "Львівська обл.", "Андрій Садовий", 2.48, 0.95, 0.80, 0.305f, 0.388f),
        RegionInfo(8, "Тернопільська обл.", "Сергій Надал", 1.02, 0.30, 0.28, 0.355f, 0.402f),
        RegionInfo(9, "Хмельницька обл.", "Олександр Симчишин", 1.23, 0.38, 0.34, 0.398f, 0.402f),
        RegionInfo(10, "Вінницька обл.", "Сергій Моргунов", 1.51, 0.50, 0.44, 0.448f, 0.435f),
        RegionInfo(11, "Черкаська обл.", "Анатолій Бондаренко", 1.16, 0.42, 0.37, 0.518f, 0.415f),
        RegionInfo(12, "Полтавська обл.", "Олександр Мамай", 1.35, 0.68, 0.52, 0.592f, 0.398f),
        RegionInfo(13, "Харківська обл.", "Ігор Терехов", 2.60, 1.15, 0.95, 0.675f, 0.415f),

        RegionInfo(14, "Закарпатська обл.", "Богдан Андріїв", 1.24, 0.34, 0.31, 0.272f, 0.448f),
        RegionInfo(15, "Івано-Франківська обл.", "Руслан Марцінків", 1.35, 0.40, 0.36, 0.320f, 0.448f),
        RegionInfo(16, "Чернівецька обл.", "Роман Клічук", 0.89, 0.26, 0.25, 0.375f, 0.468f),

        RegionInfo(17, "Кіровоградська обл.", "Андрій Райкович", 0.90, 0.34, 0.31, 0.545f, 0.478f,
            extraSeeds = listOf(0.515f to 0.475f)),
        RegionInfo(18, "Дніпропетровська обл.", "Борис Філатов", 3.10, 1.55, 1.20, 0.625f, 0.482f),
        RegionInfo(19, "Донецька обл.", "Вадим Бойченко", 4.05, 1.85, 1.45, 0.720f, 0.495f),
        RegionInfo(20, "Луганська обл.", "Сергій Гайдай", 2.10, 0.85, 0.78, 0.775f, 0.445f,
            extraSeeds = listOf(0.755f to 0.465f, 0.788f to 0.465f)),

        RegionInfo(21, "Одеська обл.", "Геннадій Труханов", 2.35, 1.05, 0.85, 0.482f, 0.535f,
            extraSeeds = listOf(0.452f to 0.595f, 0.468f to 0.568f)),
        RegionInfo(22, "Миколаївська обл.", "Олександр Сєнкевич", 1.10, 0.44, 0.39, 0.532f, 0.535f,
            extraSeeds = listOf(0.555f to 0.545f)),
        RegionInfo(23, "Херсонська обл.", "Ігор Колихаєв", 1.00, 0.36, 0.35, 0.595f, 0.568f),
        RegionInfo(24, "Запорізька обл.", "Анатолій Куртєв", 1.64, 0.78, 0.64, 0.665f, 0.545f),
        RegionInfo(25, "АР Крим", "Сергій Куніцин", 1.95, 0.72, 0.68, 0.608f, 0.655f,
            extraSeeds = listOf(0.585f to 0.652f, 0.635f to 0.655f))
    )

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
