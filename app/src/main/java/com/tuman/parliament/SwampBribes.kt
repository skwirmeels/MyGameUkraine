package com.tuman.parliament

import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

object SwampBribes {
    // Попытка подкупа за болотную валюту ₽ (4 исхода: отказ, кинули, НАБУ, успех до 70%)
    // targetType: 0 = протащить закон в Раде, 1 = замять недоверие в СМИ, 2 = накрутить рейтинг своей партии
    fun attemptBribe(s: GameState, targetType: Int): String {
        if (s.isImprisoned) return "Ви у в'язниці! Спочатку відкупіться через Печерський суд."
        val costRub = 40.0
        if (CrisesAndSwamp.swampRubles < costRub) {
            return "Недостатньо болотної валюти ₽ (потрібно ${costRub.toInt()} млрд ₽)!"
        }

        val nabuPower = s.budgetItems[10].allocation
        val vaksPower = s.budgetItems[12].allocation
        val antiCorrFactor = ((nabuPower + vaksPower) / 2f - 100f).coerceAtLeast(0f)

        // Шанс успеха: до 70% в начале при высокой коррупции, падает при росте НАБУ/ВАКС
        val successChance = (70f - antiCorrFactor * 0.45f).coerceIn(15f, 70f)
        val nabuCatchChance = (10f + antiCorrFactor * 0.35f).coerceIn(10f, 55f)
        val scamChance = 12f
        // Остаток — отказ

        val roll = Random.nextFloat() * 100f

        return when {
            // 1. Отказ (деньги не списываются)
            roll >= (successChance + nabuCatchChance + scamChance) -> {
                val msg = "🙅 ВІДМОВА: Посередники злякалися і відмовилися брати болотну валюту ₽. Гроші залишилися при вас."
                s.addLog(msg)
                msg
            }
            // 2. Взяли и кинули (деньги сгорели)
            roll >= (successChance + nabuCatchChance) -> {
                CrisesAndSwamp.swampRubles -= costRub
                val msg = "🤡 КИДОК: Болотну валюту ₽ (${costRub.toInt()} млрд ₽) забрали, але обіцянку не виконали!"
                s.addLog(msg)
                msg
            }
            // 3. Попались НАБУ с поличным
            roll >= successChance -> {
                CrisesAndSwamp.swampRubles = max(0.0, CrisesAndSwamp.swampRubles - costRub * 1.5)
                s.playerDistrust = min(100f, s.playerDistrust + 14f)
                s.playerTrust = max(0f, s.playerTrust - 8f)
                if (nabuPower > 130f && Random.nextFloat() < 0.45f) {
                    s.isImprisoned = true
                    s.prisonDaysLeft = 365
                    val msg = "🚨 ОБЛАВА НАБУ! Вас спіймали на передачі болотної валюти ₽ і посадили в СІЗО!"
                    s.addLog(msg)
                    msg
                } else {
                    val msg = "🚨 ПЛІВКИ НАБУ! Вас викрили на підкупі в рублях ₽: штраф та недовіра +14%!"
                    s.addLog(msg)
                    msg
                }
            }
            // 4. Всё прошло успешно (но коррупция по стране растёт и режет общие доходы бюджета)
            else -> {
                CrisesAndSwamp.swampRubles -= costRub
                s.corruption = min(95f, s.corruption + 4.5f)
                when (targetType) {
                    0 -> {
                        val boostItem = s.budgetItems.random()
                        boostItem.allocation = min(300f, boostItem.allocation + 15f)
                        s.playerTrust = min(100f, s.playerTrust + 2f)
                        val msg = "✅ УСПІХ (підкуп Ради за ₽): Протягнуто бюджет «${boostItem.name}» (+15%), але корупція по країні зросла!"
                        s.addLog(msg)
                        msg
                    }
                    1 -> {
                        s.playerDistrust = max(0f, s.playerDistrust - 12f)
                        val msg = "✅ УСПІХ (підкуп медіа за ₽): Скандали зам'ято, недовіра -12%, але корупція зросла!"
                        s.addLog(msg)
                        msg
                    }
                    else -> {
                        val p = PartiesRepository.getPlayerParty()
                        p.rating = min(85f, p.rating + 5.0f)
                        PartiesRepository.recalculateSeats(s.year)
                        val msg = "✅ УСПІХ (вкид ₽ у штаб): Рейтинг партії «${p.name}» зріс на +5%, але доходи країни падають від корупції!"
                        s.addLog(msg)
                        msg
                    }
                }
            }
        }
    }
}
