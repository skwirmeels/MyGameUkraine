package com.tuman.parliament

import kotlin.math.max
import kotlin.math.min

object CrisesAndSwamp {
    var swampRubles: Double = 50.0 // Болотна валюта ₽ (для олигархов, взяток и откупов)
    var crisis2008Triggered: Boolean = false
    var covidActive: Boolean = false
    var covidEnded: Boolean = false
    var covidInfectionRate: Float = 0f // 0..100%

    fun reset() {
        swampRubles = 50.0
        crisis2008Triggered = false
        covidActive = false
        covidEnded = false
        covidInfectionRate = 0f
    }

    fun tickCrises(s: GameState) {
        // 1. Мировой экономический кризис 2008 года (октябрь 2008)
        if (s.year == 2008 && s.month == 10 && !crisis2008Triggered) {
            crisis2008Triggered = true
            s.fxReservesBln = max(2.0, s.fxReservesBln * 0.58)
            s.usdRate *= 1.48f
            s.eurRate *= 1.45f
            s.inflationRate += 11.5f
            s.exportBln *= 0.60
            s.presidentHatred = min(100f, s.presidentHatred + 10f)
            s.addLog("📉 СВІТОВА КРИЗА 2008: Обвал світових ринків! Експорт впав, курс USD злетів до ${String.format("%.2f", s.usdRate)}, ЗВР скоротилися.")
        }

        // 2. Пандемия COVID-19 (старт в декабре 2019 — неизбежно, пока не вылечите всю страну)
        if (s.year == 2019 && s.month == 12 && !covidActive && !covidEnded) {
            covidActive = true
            covidInfectionRate = 18.0f
            s.addLog("🦠 ПАНДЕМІЯ COVID-19 (2019): Вірус охопив країну! Піднімайте фінансування медицини та закупівлі ліків/вакцин у бюджеті, щоб вилікувати всіх!")
        }

        if (covidActive && !covidEnded) {
            val medPower = (s.budgetItems[30].allocation + s.budgetItems[31].allocation) / 2f
            // Если медицина и закупка лекарств выше 125% — вирус отступает, иначе растёт
            val delta = if (medPower > 125f) -(medPower - 120f) * 0.015f else (130f - medPower) * 0.008f
            covidInfectionRate = (covidInfectionRate + delta).coerceIn(0f, 100f)

            if (covidInfectionRate > 25f) {
                s.treasuryBln -= 0.08
                s.populationMln = max(20.0, s.populationMln - 0.003)
                s.presidentHatred = min(100f, s.presidentHatred + 0.03f)
            }

            if (covidInfectionRate <= 0.1f) {
                covidActive = false
                covidEnded = true
                covidInfectionRate = 0f
                s.playerTrust = min(100f, s.playerTrust + 8f)
                s.addLog("💉 ПЕРЕМОГА НАД COVID-19: Усіх громадян вилікувано! Пандемію офіційно завершено.")
            }
        }
    }
}
