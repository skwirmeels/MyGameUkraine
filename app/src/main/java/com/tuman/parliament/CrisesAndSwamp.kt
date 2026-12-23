package com.tuman.parliament

import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

data class PrisonInmate(
    val id: Int,
    val name: String,
    val role: String,
    val crime: String,
    var daysLeft: Int,
    val baseBailRub: Double,
    val isPlayerAlly: Boolean
)

object CrisesAndSwamp {
    var swampRubles: Double = 35.0
    var crisis2008Triggered: Boolean = false
    var covidActive: Boolean = false
    var covidEnded: Boolean = false
    var covidInfectionRate: Float = 0f

    val inmates = mutableListOf<PrisonInmate>()
    private var nextInmateId = 1

    private val raidTargets = listOf(
        Triple("Ігор Коломойський", "Олігарх (Приват-клан)", "Виведення коштів банку та ухилення від податків"),
        Triple("Павло Лазаренко", "Екс-прем'єр", "Відмивання коштів та зловживання владою"),
        Triple("Роман Насіров", "Голова ДФС", "Списання податкових боргів на 2 млрд грн"),
        Triple("Микола Мартиненко", "Нардеп та бізнесмен", "Відкати на закупівлях урану (Енергоатом)"),
        Triple("Олександр Онищенко", "Нардеп (газові схеми)", "Розкрадання газу Укргазвидобування"),
        Triple("В'ячеслав Богуслаєв", "Директор Мотор Січ", "Держзрада та поставки двигунів ворогу"),
        Triple("Нестор Шуфрич", "Нардеп (ОПЗЖ)", "Фінансування диверсійних мереж та держзрада"),
        Triple("Всеволод Князєв", "Голова Верховного Суду", "Хабар в особливо великому розмірі"),
        Triple("Артур Палатний", "Депутат / куратор схем", "Зловживання впливом у Київраді"),
        Triple("Борислав Розенблат", "Нардеп", "Бурштинова мафія та хабарі"),
        Triple("Микола Тищенко", "Нардеп", "Незаконне позбавлення волі та тіньові кол-центри"),
        Triple("Олег Бахматюк", "Агроолігарх", "Розкрадання стабілізаційного кредиту НБУ"),
        Triple("Артем Дмитрук", "Нардеп-мажоритарник", "Напад на правоохоронця та незаконний перетин кордону"),
        Triple("Олександр Дубінський", "Нардеп", "Держзрада та робота на ворожу агентурну мережу"),
        Triple("Ігор Мосійчук", "Нардеп", "Отримання хабара за депутатські запити"),
        Triple("Антон Яценко", "Нардеп-мажоритарник", "Корупційні схеми на тендерах та оцінці майна")
    )

    fun reset() {
        swampRubles = 35.0
        crisis2008Triggered = false
        covidActive = false
        covidEnded = false
        covidInfectionRate = 0f
        inmates.clear()
        nextInmateId = 1

        arrestPerson(
            name = "Павло Лазаренко",
            role = "Екс-прем'єр-міністр",
            crime = "Розкрадання держкоштів та офшорні схеми",
            days = 320,
            baseBail = 30.0,
            isPlayerAlly = false
        )
    }

    fun arrestPerson(
        name: String,
        role: String,
        crime: String,
        days: Int,
        baseBail: Double,
        isPlayerAlly: Boolean,
        s: GameState? = null
    ) {
        if (inmates.any { it.name == name }) return
        inmates.add(PrisonInmate(nextInmateId++, name, role, crime, days, baseBail, isPlayerAlly))
        if (s != null) {
            PartiesRepository.handleDeputyArrested(s, name)
        }
    }

    fun tickCrises(s: GameState) {
        val iterator = inmates.iterator()
        while (iterator.hasNext()) {
            val inmate = iterator.next()
            inmate.daysLeft--
            if (inmate.daysLeft <= 0) {
                iterator.remove()
                s.addLog("🔓 ЗВІЛЬНЕННЯ ІЗ СІЗО: ${inmate.name} (${inmate.role}) вийшов на волю після завершення строку.")
            }
        }

        if (s.month == 1 && s.day == 2) {
            RegionsRepository.updateMayorsForYear(s)
        }

        val nabuPower = s.budgetItems[10].allocation
        val sbuPower = s.budgetItems[13].allocation
        val raidChance = ((nabuPower + sbuPower) / 200f) * (s.corruption / 50f) * 0.018f

        if (Random.nextFloat() < raidChance) {
            runLawEnforcementRaid(s, nabuPower, sbuPower)
        }

        if (Random.nextFloat() < 0.012f && (s.corruption > 40f || s.currentPresident.proRussiaVector >= 30)) {
            val yearScale = 1.0 + ((s.year - 2000).coerceAtLeast(0) * 0.06)
            val offer = (12.0 + Random.nextInt(25)) * yearScale * (s.corruption / 45.0)
            swampRubles += offer
            s.corruption = min(95f, s.corruption + 1.5f)
            s.addLog("💼 ТІНЬОВИЙ ТРАНШ: Посередники занесли у ваш фонд +${offer.toInt()} млрд ₽ болотної валюти за лобізм!")
        }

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

        if (s.year == 2019 && s.month == 12 && !covidActive && !covidEnded) {
            covidActive = true
            covidInfectionRate = 18.0f
            s.addLog("🦠 ПАНДЕМІЯ COVID-19 (2019): Вірус охопив країну! Піднімайте фінансування медицини та закупівлі ліків/вакцин у бюджеті, щоб вилікувати всіх!")
        }

        if (covidActive && !covidEnded) {
            val medPower = (s.budgetItems[30].allocation + s.budgetItems[31].allocation) / 2f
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

    private fun runLawEnforcementRaid(s: GameState, nabuPower: Float, sbuPower: Float) {
        val agency = if (nabuPower >= sbuPower) "НАБУ та САП" else "СБУ та ДБР"

        if (Random.nextFloat() < 0.30f) {
            val candidateRegions = s.regions.filter { !it.isOccupied && !it.isMayorArrested }
            if (candidateRegions.isNotEmpty()) {
                val reg = candidateRegions.random()
                val arrestedName = reg.mayor
                val wasLoyal = reg.loyalty >= 65
                reg.isMayorArrested = true
                reg.mayor = "В.о. мера (після облави)"
                reg.loyalty = 40
                val bail = 16.0 + Random.nextInt(18)
                arrestPerson(
                    name = arrestedName,
                    role = "Мер (${reg.name})",
                    crime = "Розкрадання міського бюджету та землі",
                    days = 180 + Random.nextInt(180),
                    baseBail = bail,
                    isPlayerAlly = wasLoyal,
                    s = s
                )
                s.corruption = max(5f, s.corruption - 1.5f)
                s.addLog("🚨 ОБЛАВА $agency: У ${reg.name} затримано мера $arrestedName! Відправлено в СІЗО.")
                return
            }
        }

        val available = raidTargets.filter { target -> inmates.none { it.name == target.first } }
        if (available.isNotEmpty()) {
            val (name, role, crime) = available.random()
            val bail = 22.0 + Random.nextInt(35)
            val days = 200 + Random.nextInt(250)
            arrestPerson(name, role, crime, days, bail, isPlayerAlly = false, s = s)
            s.corruption = max(5f, s.corruption - 2.0f)
            s.addLog("🚨 ОБЛАВА $agency: Затримано $name ($role) за підозрою: «$crime»!")
        }
    }
}
