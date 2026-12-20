package com.tuman.parliament

import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

object EconomyEngine {
    fun buyIndustry(s: GameState, item: IndustryItem): String {
        if (s.isImprisoned) return "Ви у в'язниці! Неможливо керувати інвестиціями."
        if (s.treasuryBln < item.costBln) return "Недостатньо коштів у казні (${item.costBln} млрд)!"
        s.treasuryBln -= item.costBln
        item.count++
        val msg = "Побудовано/куплено: ${item.name} (тепер: ${item.count})."
        s.addLog(msg)
        return msg
    }

    fun nbuIntervention(s: GameState): String {
        if (s.fxReservesBln < 3.0) return "Недостатньо ЗВР для інтервенції!"
        s.fxReservesBln -= 3.0
        s.usdRate = max(2.0f, s.usdRate * 0.94f)
        s.eurRate = max(2.0f, s.eurRate * 0.94f)
        s.inflationRate = max(2.0f, s.inflationRate - 1.2f)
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

    fun processMonthly(s: GameState) {
        val uavCount = s.industries[0].count
        val milCount = s.industries[1].count
        val agroIndCount = s.industries[2].count
        val chemCount = s.industries[3].count
        val tesCount = s.industries[4].count
        val aesCount = s.industries[5].count
        val farmCount = s.industries[6].count
        val cryptoCount = s.industries[7].count

        s.btcPriceUsd = (s.btcPriceUsd * (0.82 + Random.nextDouble() * 0.38)).coerceIn(1500.0, 150000.0)
        val cryptoProfit = if (cryptoCount > 0) cryptoCount * ((s.btcPriceUsd - 18000.0) / 10000.0) * 1.8 else 0.0

        val antiCorruptionIncomeMult = (1.35 - (s.corruption / 100.0) * 0.75).coerceIn(0.55, 1.35)

        val controlledRegions = s.regions.filter { !it.isOccupied }
        val regionsIncome = controlledRegions.sumOf { it.monthlyIncomeBln }
        val regionsExpense = controlledRegions.sumOf { it.monthlyExpenseBln }

        s.exportBln = (agroIndCount * 0.45 + chemCount * 0.65 + farmCount * 0.25 +
                (aesCount + tesCount) * 0.15 + max(0.0, cryptoProfit)) * antiCorruptionIncomeMult
        s.fxReservesBln = (s.fxReservesBln + s.exportBln * 0.25 - (if (s.isAtWar) 0.6 else 0.1)).coerceAtLeast(0.5)

        val ecoBudget = s.budgetItems[48].allocation
        s.pollutionLevel = (15f + chemCount * 4.5f + tesCount * 3.5f + milCount * 2.5f - (ecoBudget - 100f) * 0.1f).coerceIn(5f, 100f)
        if (aesCount > 0 && s.isAtWar && Random.nextFloat() < 0.05f) {
            s.radiationLevel = min(100f, s.radiationLevel + 8f)
            s.addLog("ТРИВОГА: Обстріл біля енергоблоку АЕС! Рівень радіації: ${s.radiationLevel.toInt()}%!")
        }

        val socAvg = s.budgetItems.filter { it.category == 3 }.map { it.allocation }.average().toFloat()
        val rawIncome = regionsIncome * 0.45 + (s.populationMln * 0.14) + chemCount * 1.4 + agroIndCount * 0.9 + uavCount * 0.6 + cryptoProfit
        s.monthlyIncome = rawIncome * antiCorruptionIncomeMult
        s.monthlyExpenses = regionsExpense * 0.45 + (socAvg / 100.0) * 5.5 + (if (s.isAtWar) 7.5 else 3.0) + cryptoCount * 0.6

        val balance = s.monthlyIncome - s.monthlyExpenses
        s.treasuryBln += balance
        if (balance < 0) s.inflationRate += (-balance * 0.35).toFloat()
        else s.inflationRate = max(3.0f, s.inflationRate - 0.3f)

        val fxPressure = if (s.fxReservesBln < 10.0) 1.03f else 1.005f
        s.usdRate = (s.usdRate * fxPressure * (1f + s.inflationRate / 1800f)).coerceIn(2.0f, 500.0f)
        s.eurRate = s.usdRate * 1.08f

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
