package com.tuman.parliament

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

object SwampBribes {
    fun getDynamicBribeCost(s: GameState, baseCost: Double): Double {
        val nabuPower = s.budgetItems[10].allocation
        val vaksPower = s.budgetItems[12].allocation
        val antiCorrMult = (1.0 + ((nabuPower + vaksPower - 200f) / 150f).toDouble()).coerceIn(0.65, 2.8)
        val yearMult = (1.0 + (s.year - 2000).coerceAtLeast(0) * 0.045)
        val corruptionMult = (0.75 + (s.corruption / 100.0) * 0.65)
        return (baseCost * antiCorrMult * yearMult * corruptionMult).roundToInt().toDouble().coerceAtLeast(5.0)
    }

    fun getTargetBaseCost(targetType: Int): Double = when (targetType) {
        0 -> 22.0 // Протащить закон / перекупить депутатов в Раде
        1 -> 15.0 // Замять скандал в СМИ
        else -> 32.0 // Накрутить рейтинг партии
    }

    fun bailOutInmate(s: GameState, inmate: PrisonInmate): String {
        if (s.isImprisoned) return "Ви самі у в'язниці!"
        val bailCost = getDynamicBribeCost(s, inmate.baseBailRub)
        if (CrisesAndSwamp.swampRubles < bailCost) {
            return "Недостатньо болотної валюти ₽ для застави (потрібно ${bailCost.toInt()} млрд ₽)!"
        }
        CrisesAndSwamp.swampRubles -= bailCost
        CrisesAndSwamp.inmates.remove(inmate)
        s.corruption = min(95f, s.corruption + 2.5f)

        if (inmate.role.startsWith("Мер (")) {
            val regName = inmate.role.removePrefix("Мер (").removeSuffix(")")
            val reg = s.regions.firstOrNull { it.name == regName }
            if (reg != null) {
                reg.isMayorArrested = false
                reg.mayor = inmate.name
                reg.loyalty = min(100, reg.loyalty + 30)
            }
        }

        val msg = "⚖️ ЗАСТАВА В ПЕЧЕРСЬКОМУ СУДІ: За ${bailCost.toInt()} млрд ₽ на волю вийшов ${inmate.name} (${inmate.role})!"
        s.addLog(msg)
        return msg
    }

    fun orderRaidOnRival(s: GameState): String {
        if (s.isImprisoned) return "Ви у в'язниці!"
        val cost = getDynamicBribeCost(s, 28.0)
        if (CrisesAndSwamp.swampRubles < cost) {
            return "Для замовної облави потрібно ${cost.toInt()} млрд ₽!"
        }

        // Сначала ищем реальных коррумпированных депутатов из чужих фракций в зале
        val rivalDeputies = PartiesRepository.activeDeputies.filter {
            !it.isStrippedOfMandate &&
                !it.isJailed() &&
                it.currentPartyId != PartiesRepository.playerPartyId &&
                it.corruptibility >= 55 &&
                CrisesAndSwamp.inmates.none { inm -> inm.name == it.name }
        }

        if (rivalDeputies.isNotEmpty()) {
            CrisesAndSwamp.swampRubles -= cost
            val targetDep = rivalDeputies.maxByOrNull { it.corruptibility } ?: rivalDeputies.random()
            CrisesAndSwamp.arrestPerson(
                name = targetDep.name,
                role = "Нардеп (${targetDep.roleNote})",
                crime = "Підозра в корупції та незаконному збагаченні (замовна облава)",
                days = 240,
                baseBail = cost * 1.4,
                isPlayerAlly = false,
                s = s
            )
            s.corruption = min(95f, s.corruption + 2.5f)
            val msg = "🚓 ЗАМОВНА ОБЛАВА СБУ/ДБР (${cost.toInt()} млрд ₽): Нардепа ${targetDep.name} затримано та позбавлено мандата!"
            s.addLog(msg)
            return msg
        }

        val rivals = s.candidates.filter {
            it.id != s.currentPresident.id &&
                CrisesAndSwamp.inmates.none { inm -> inm.name == it.name.substringBefore(" / ") }
        }
        if (rivals.isEmpty()) return "Усі головні конкуренти вже під слідством!"

        CrisesAndSwamp.swampRubles -= cost
        val target = rivals.maxByOrNull { it.popularity } ?: rivals.random()
        val cleanName = target.name.substringBefore(" / ")
        target.popularity = max(1f, target.popularity * 0.55f)
        PoliticsEngine.normalizePopularity(s)

        CrisesAndSwamp.arrestPerson(
            name = cleanName,
            role = "Кандидат / Політик",
            crime = "Підозра у незаконному збагаченні (замовна справа)",
            days = 210,
            baseBail = cost * 1.3,
            isPlayerAlly = false,
            s = s
        )
        s.corruption = min(95f, s.corruption + 3.0f)
        val msg = "🚓 ЗАМОВНА ОБЛАВА СБУ/ДБР (${cost.toInt()} млрд ₽): Конкурента $cleanName відправлено в СІЗО, рейтинг впав!"
        s.addLog(msg)
        return msg
    }

    fun attemptBribe(s: GameState, targetType: Int): String {
        if (s.isImprisoned) return "Ви у в'язниці! Спочатку відкупіться через Печерський суд."
        val costRub = getDynamicBribeCost(s, getTargetBaseCost(targetType))
        if (CrisesAndSwamp.swampRubles < costRub) {
            return "Недостатньо болотної валюти ₽ (потрібно ${costRub.toInt()} млрд ₽)!"
        }

        val nabuPower = s.budgetItems[10].allocation
        val vaksPower = s.budgetItems[12].allocation
        val antiCorrFactor = ((nabuPower + vaksPower) / 2f - 100f).coerceAtLeast(0f)
        val radaFearPenalty = if (targetType == 0) PartiesRepository.getAverageRadaFear() * 0.45f else 0f

        val successChance = (70f - antiCorrFactor * 0.45f - radaFearPenalty).coerceIn(12f, 70f)
        val nabuCatchChance = (10f + antiCorrFactor * 0.35f).coerceIn(10f, 55f)
        val scamChance = 12f

        val roll = Random.nextFloat() * 100f

        return when {
            roll >= (successChance + nabuCatchChance + scamChance) -> {
                val fearHint = if (radaFearPenalty >= 10f) " Депутати налякані недавніми посадками та втратою мандатів!" else ""
                val msg = "🙅 ВІДМОВА: Посередники злякалися і відмовилися брати ${costRub.toInt()} млрд ₽.$fearHint Гроші залишилися при вас."
                s.addLog(msg)
                msg
            }
            roll >= (successChance + nabuCatchChance) -> {
                CrisesAndSwamp.swampRubles -= costRub
                val msg = "🤡 КИДОК: Болотну валюту (${costRub.toInt()} млрд ₽) забрали, але обіцянку не виконали!"
                s.addLog(msg)
                msg
            }
            roll >= successChance -> {
                CrisesAndSwamp.swampRubles = max(0.0, CrisesAndSwamp.swampRubles - costRub * 1.4)
                s.playerDistrust = min(100f, s.playerDistrust + 14f)
                s.playerTrust = max(0f, s.playerTrust - 8f)
                if (nabuPower > 130f && Random.nextFloat() < 0.45f) {
                    s.isImprisoned = true
                    s.prisonDaysLeft = 365
                    CrisesAndSwamp.arrestPerson(
                        name = "Ви (Гравець)",
                        role = "Депутат / Політик",
                        crime = "Передача хабара ${costRub.toInt()} млрд ₽",
                        days = 365,
                        baseBail = costRub * 1.5,
                        isPlayerAlly = true,
                        s = s
                    )
                    val msg = "🚨 ОБЛАВА НАБУ! Вас спіймали на передачі ${costRub.toInt()} млрд ₽ і посадили в СІЗО!"
                    s.addLog(msg)
                    msg
                } else {
                    val msg = "🚨 ПЛІВКИ НАБУ! Вас викрили на підкупі (${costRub.toInt()} млрд ₽): штраф та недовіра +14%!"
                    s.addLog(msg)
                    msg
                }
            }
            else -> {
                CrisesAndSwamp.swampRubles -= costRub
                s.corruption = min(95f, s.corruption + 4.0f)
                when (targetType) {
                    0 -> {
                        val boughtDeputies = PartiesRepository.activeDeputies
                            .filter { !it.isStrippedOfMandate && !it.isJailed() && !it.isCoalition && it.fearLevel < 70 }
                            .sortedByDescending { it.corruptibility }
                            .take(3)
                        boughtDeputies.forEach { it.isCoalition = true }

                        val boostItem = s.budgetItems.random()
                        boostItem.allocation = min(300f, boostItem.allocation + 15f)
                        s.playerTrust = min(100f, s.playerTrust + 2f)
                        val namesStr = if (boughtDeputies.isNotEmpty()) {
                            " Підкуплено голоси: ${boughtDeputies.joinToString(", ") { it.name }}."
                        } else ""
                        val msg = "✅ УСПІХ (${costRub.toInt()} млрд ₽): Протягнуто бюджет «${boostItem.name}» (+15%)!$namesStr"
                        s.addLog(msg)
                        msg
                    }
                    1 -> {
                        s.playerDistrust = max(0f, s.playerDistrust - 12f)
                        val msg = "✅ УСПІХ (${costRub.toInt()} млрд ₽): Скандали зам'ято, недовіра -12%!"
                        s.addLog(msg)
                        msg
                    }
                    else -> {
                        val p = PartiesRepository.getPlayerParty()
                        p.rating = min(85f, p.rating + 5.0f)
                        PartiesRepository.recalculateSeats(s.year)
                        val msg = "✅ УСПІХ (${costRub.toInt()} млрд ₽): Рейтинг партії «${p.name}» зріс на +5%!"
                        s.addLog(msg)
                        msg
                    }
                }
            }
        }
    }
}
