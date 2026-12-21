package com.tuman.parliament

import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

object DemographicsAndLife {
    var lifeExpectancyYears: Float = 67.5f // Средняя продолжительность жизни (лет)
    var medicineQualityScore: Float = 50.0f // Реальное качество медицины (0..100%)
    var dietStatus: String = "Звичайний раціон" // От "Пустий хліб без білків" до "Нормальне харчування"

    fun reset() {
        lifeExpectancyYears = 67.5f
        medicineQualityScore = 50.0f
        dietStatus = "Звичайний раціон"
    }

    fun processMonthlyDemographics(s: GameState) {
        // 1. Реальное качество медицины = бюджет на больницы и лекарства МИнус воровство (коррупция)
        val medBudget = (s.budgetItems[30].allocation + s.budgetItems[31].allocation) / 2f
        val corruptionDrain = s.corruption * 0.45f
        medicineQualityScore = (medBudget * 0.65f - corruptionDrain + 20f).coerceIn(10f, 100f)

        // 2. Стоимость жизни и рацион граждан ("Пустой хлеб без белков" против "Лобстеров за рубли")
        val socBudget = s.budgetItems[32].allocation // Пенсии и соцвыплаты
        val housingCostPressure = ((EnergyAndHousingEngine.housingPriceIndex - 100.0) * 0.15)
            .coerceIn(-12.0, 12.0).toFloat()
        val purchasingPower = socBudget - s.inflationRate * 1.4f - housingCostPressure

        dietStatus = when {
            purchasingPower < 35f -> "Пустий хліб без білків і вітамінів (виснаження!)"
            purchasingPower < 70f -> "Дешеві крупи та економія на м'ясі"
            purchasingPower < 110f -> "Звичайний раціон"
            else -> "Повноцінне харчування та високий рівень життя"
        }

        // 3. Расчёт средней продолжительности жизни (в годах)
        var targetLife = 66.0f + (medicineQualityScore - 50f) * 0.22f
        if (purchasingPower < 35f) targetLife -= 4.5f // Недоедание на пустом хлебе режет годы жизни
        if (CrisesAndSwamp.covidActive) targetLife -= (CrisesAndSwamp.covidInfectionRate * 0.08f)
        if (s.radiationLevel > 25f) targetLife -= (s.radiationLevel - 25f) * 0.08f
        if (s.pollutionLevel > 55f) targetLife -= (s.pollutionLevel - 55f) * 0.05f
        if (s.isAtWar) targetLife -= 3.5f

        lifeExpectancyYears = (lifeExpectancyYears * 0.85f + targetLife.coerceIn(52f, 86f) * 0.15f)

        // 4. Постоянная естественная смертность и рождаемость (население живёт и умирает всегда!)
        // Базовая смертность тем выше, чем ниже продолжительность жизни
        val monthlyDeathsMln = (s.populationMln * (0.0014 * (72.0 / lifeExpectancyYears))) +
                (if (s.isAtWar) 0.025 else 0.0)
        val monthlyBirthsMln = s.populationMln * (if (purchasingPower > 60f && !s.isAtWar) 0.0011 else 0.00065)

        s.populationMln = (s.populationMln - monthlyDeathsMln + monthlyBirthsMln).coerceIn(12.0, 65.0)

        // Контраст: народ на пустом хлебе, а верхушка жрёт лобстеров за болотные рубли ₽
        if (purchasingPower < 35f && CrisesAndSwamp.swampRubles > 120.0) {
            s.presidentHatred = min(100f, s.presidentHatred + 1.8f)
            if (Random.nextFloat() < 0.25f) {
                s.addLog("🦞 КОНТРАСТ ЕПОХИ: Народ сидить на пустому хлібі без білків, поки еліта жре лобстерів за болотні рублі ₽ — ненависть зростає!")
            }
        }
    }
}
