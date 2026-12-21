package com.tuman.parliament

import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.random.Random

data class ConstructionOrder(
    val industryId: Int,
    var daysLeft: Int
)

object EconomyEngine {
    val activeConstructions = mutableListOf<ConstructionOrder>()

    fun resetConstructions() {
        activeConstructions.clear()
    }

    fun getBuildDurationDays(industryId: Int): Int = when (industryId) {
        0 -> 90   // Завод електроніки / БПЛА
        1 -> 110  // Снарядний / бронетанковий завод
        2 -> 75   // Агропереробний комплекс
        3 -> 120  // Металургійний / хімкомбінат
        4 -> 130  // ТЕС
        5 -> 180  // Атомний енергоблок (АЕС)
        6 -> 60   // Аграрні ферми та поля
        7 -> 60   // Криптоферми (з 2009 року)
        else -> 90
    }

    fun getDynamicIndustryName(s: GameState, item: IndustryItem): String = when (item.id) {
        0 -> when {
            s.year < 2014 -> "Завод військової електроніки та РЛС (до БПЛА)"
            s.year < 2022 -> "Завод розвідувальних БПЛА та електроніки"
            else -> "Завод ударних FPV, БПЛА та морських дронів"
        }
        7 -> if (s.year < 2009) "Криптоферми (🔒 з'явиться у 2009 з появою Bitcoin)"
             else "Криптоферми (майнінг BTC)"
        else -> item.name
    }

    fun updateTechEras(s: GameState) {
        if (s.year == 2009 && s.month == 1 && s.day == 3) {
            s.btcPriceUsd = 100.0
            s.addLog("₿ ТЕХНОЛОГІЯ 2009: Запущено мережу Bitcoin! Відкрито будівництво криптоферм у промисловості.")
        }
        if (s.year < 2009) {
            s.btcPriceUsd = 0.0
        }

        if (s.year < 2014) {
            s.budgetItems[2].name = "Військова електроніка та зв'язок"
        } else if (s.year < 2022) {
            if (s.year == 2014 && s.month == 1 && s.day == 3) {
                s.addLog("🛸 ТЕХНОЛОГІЯ 2014: Початок ери розвідувальних БПЛА! Відкрито заводи дронів та фінансування БПЛА в бюджеті.")
            }
            s.budgetItems[2].name = "Виробництво розвідувальних БПЛА"
        } else {
            if (s.year == 2022 && s.month == 1 && s.day == 3) {
                s.addLog("🚀 ТЕХНОЛОГІЯ 2022: Масова війна дронів! Модернізація заводів до FPV та ударних БПЛА.")
            }
            s.budgetItems[2].name = "Масове виробництво FPV та ударних БПЛА"
        }
    }

    fun tickConstructions(s: GameState) {
        val iterator = activeConstructions.iterator()
        while (iterator.hasNext()) {
            val order = iterator.next()
            order.daysLeft--
            if (order.daysLeft <= 0) {
                iterator.remove()
                val ind = s.industries.firstOrNull { it.id == order.industryId }
                if (ind != null) {
                    ind.count++
                    val title = getDynamicIndustryName(s, ind)
                    s.addLog("🏗 ЗБУДОВАНО: Завершено будівництво «$title» (тепер працює: ${ind.count} од.)!")
                }
            }
        }
    }

    fun buyIndustry(s: GameState, item: IndustryItem): String {
        if (s.isImprisoned) return "Ви у в'язниці! Неможливо керувати інвестиціями."
        if (item.id == 7 && s.year < 2009) {
            return "⏳ Bitcoin ще не винайдено! Криптоферми стануть доступні у 2009 році."
        }
        if (s.treasuryBln < item.costBln) return "Недостатньо коштів у казні (${item.costBln} млрд)!"

        s.treasuryBln -= item.costBln
        val days = getBuildDurationDays(item.id)
        activeConstructions.add(ConstructionOrder(item.id, days))

        val title = getDynamicIndustryName(s, item)
        val msg = "🔨 ЗАКЛАДЕНО БУДІВНИЦТВО: «$title» (списано ${item.costBln} млрд, термін: $days дн.)."
        s.addLog(msg)
        return msg
    }

    fun nbuIntervention(s: GameState): String {
        if (s.fxReservesBln < 3.0) return "Недостатньо ЗВР для інтервенції!"
        s.fxReservesBln -= 3.0
        s.usdRate = max(2.0f, s.usdRate * 0.94f)
        s.eurRate = max(2.0f, s.eurRate * 0.94f)
        val minInfByCorruption = 3.0f + (s.corruption * 0.35f)
        s.inflationRate = max(minInfByCorruption, s.inflationRate - 1.2f)
        val msg = "НБУ продав $3 млрд із ЗВР: курс USD = ${String.format("%.2f", s.usdRate)}."
        s.addLog(msg)
        return msg
    }

    fun printMoney(s: GameState): String {
        if (!s.isInRada || s.isImprisoned) return "Тільки депутат у Раді може проголосувати за емісію!"
        s.treasuryBln += 40.0
        s.inflationRate += 5.5f
        s.usdRate *= 1.07f
        s.eurRate *= 1.07f
        val msg = "Надруковано 40 млрд грн на пенсії! Інфляція зросла до ${String.format("%.1f", s.inflationRate)}%."
        s.addLog(msg)
        return msg
    }

    fun updateExchangeRates(s: GameState) {
        val monthlyFxPressure = if (s.fxReservesBln < 10.0) 1.03 else 1.005
        val monthlyCorruptionDrag = 1.0 + s.corruption / 4000.0
        val monthlyInflationDrag = 1.0 + s.inflationRate / 1800.0
        val weeklyMultiplier = (monthlyFxPressure * monthlyCorruptionDrag * monthlyInflationDrag)
            .pow(7.0 / 30.0).toFloat()
        s.usdRate = (s.usdRate * weeklyMultiplier).coerceIn(2.0f, 500.0f)
        s.eurRate = s.usdRate * 1.08f
    }

    fun processMonthly(s: GameState) {
        val energyReport = EnergyAndHousingEngine.processMonthly(s)
        val uavCount = s.industries[0].count
        val milCount = s.industries[1].count
        val agroIndCount = s.industries[2].count
        val chemCount = s.industries[3].count
        val tesCount = s.industries[4].count
        val aesCount = s.industries[5].count
        val farmCount = s.industries[6].count
        val cryptoCount = if (s.year >= 2009) s.industries[7].count else 0

        if (s.year >= 2009) {
            if (s.btcPriceUsd <= 0.0) s.btcPriceUsd = 100.0
            val maxCap = when {
                s.year < 2013 -> 1200.0
                s.year < 2017 -> 20000.0
                s.year < 2021 -> 65000.0
                else -> 150000.0
            }
            s.btcPriceUsd = (s.btcPriceUsd * (0.85 + Random.nextDouble() * 0.36)).coerceIn(50.0, maxCap)
        } else {
            s.btcPriceUsd = 0.0
        }

        val cryptoProfit = if (s.year >= 2009 && cryptoCount > 0) {
            cryptoCount * (s.btcPriceUsd / 12000.0) * 1.6
        } else 0.0

        val antiCorruptionIncomeMult = (1.35 - (s.corruption / 100.0) * 0.75).coerceIn(0.55, 1.35)

        val controlledRegions = s.regions.filter { !it.isOccupied }
        val regionsIncome = controlledRegions.sumOf { it.monthlyIncomeBln * (0.85 + it.loyalty / 300.0) }
        val regionsExpense = controlledRegions.sumOf { it.monthlyExpenseBln }

        s.exportBln = (agroIndCount * 0.45 + chemCount * 0.65 + farmCount * 0.25 +
                (aesCount + tesCount) * 0.15 + max(0.0, cryptoProfit)) * antiCorruptionIncomeMult +
                energyReport.exportUsdBln
        s.fxReservesBln = (s.fxReservesBln + s.exportBln * 0.25 - (if (s.isAtWar) 0.6 else 0.1)).coerceAtLeast(0.5)

        val ecoBudget = s.budgetItems[48].allocation
        s.pollutionLevel = (15f + chemCount * 4.5f + tesCount * 3.5f + milCount * 2.5f - (ecoBudget - 100f) * 0.1f).coerceIn(5f, 100f)
        if (aesCount > 0 && s.isAtWar && Random.nextFloat() < 0.05f) {
            s.radiationLevel = min(100f, s.radiationLevel + 8f)
            s.addLog("ТРИВОГА: Обстріл біля енергоблоку АЕС! Рівень радіації: ${s.radiationLevel.toInt()}%!")
        }

        val socAvg = s.budgetItems.filter { it.category == 3 }.map { it.allocation }.average().toFloat()
        val uavIncomeMult = if (s.year >= 2014) 0.8 else 0.5
        val rawIncome = regionsIncome * 0.45 + (s.populationMln * 0.14) + chemCount * 1.4 + agroIndCount * 0.9 + uavCount * uavIncomeMult + cryptoProfit
        s.monthlyIncome = rawIncome * antiCorruptionIncomeMult + energyReport.incomeBln
        s.monthlyExpenses = regionsExpense * 0.45 + (socAvg / 100.0) * 5.5 +
                (if (s.isAtWar) 7.5 else 3.0) + cryptoCount * 0.5 + energyReport.expensesBln

        val balance = s.monthlyIncome - s.monthlyExpenses
        s.treasuryBln += balance

        // Жёсткая связка коррупции и инфляции:
        // При 60% коррупции минимальный порог инфляции = 3 + 60*0.35 = 24%, плюс ежемесячный разгон цен
        val minInflationFloor = 3.0f + (s.corruption * 0.35f)
        val corruptionInflationPush = if (s.corruption > 35f) (s.corruption - 35f) * 0.045f else 0f

        if (balance < 0) {
            s.inflationRate += (-balance * 0.35).toFloat() + corruptionInflationPush
        } else {
            s.inflationRate = max(minInflationFloor, s.inflationRate - 0.35f + corruptionInflationPush)
        }
        s.inflationRate = max(minInflationFloor, s.inflationRate)

        val maxPop = controlledRegions.sumOf { it.populationMln }.coerceAtLeast(12.0)
        if (s.inflationRate in 18f..45f && s.fxReservesBln > 8.0) {
            s.populationMln = max(10.0, s.populationMln - 0.14)
        } else if (s.inflationRate > 45f) {
            s.populationMln = max(10.0, s.populationMln - 0.03)
            s.presidentHatred = min(100f, s.presidentHatred + 3.5f)
        } else {
            s.populationMln = min(maxPop, s.populationMln + 0.02)
        }
    }
}
