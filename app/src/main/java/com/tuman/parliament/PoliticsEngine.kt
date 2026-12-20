package com.tuman.parliament

import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

object PoliticsEngine {
    fun proposeBill(s: GameState, item: BudgetItem, deltaPercent: Float, framingType: Int): String {
        if (s.isImprisoned) return "Ви у в'язниці і не можете вносити закони!"
        if (!s.isInRada) return "Ви поза Верховною Радою! Оберіть дію у вкладці «Рада / Роль»."

        val basePass = 50f + (s.playerTrust - s.playerDistrust) * 0.35f + when (framingType) {
            1 -> 15f; 2 -> 12f; 3 -> if (s.isAtWar) 20f else -5f; else -> 0f
        }
        if (Random.nextFloat() * 100f >= basePass.coerceIn(10f, 92f)) {
            s.playerTrust = max(0f, s.playerTrust - 2.5f)
            val res = "Рада провалила проєкт «${item.name}». Довіра -2.5%."
            s.addLog(res)
            return res
        }

        item.allocation = (item.allocation + deltaPercent).coerceIn(10f, 300f)
        when (item.category) {
            0 -> { s.ideologyScore += 2; if (deltaPercent < 0) s.presidentHatred += 3f }
            1 -> {
                s.corruption = (s.corruption - deltaPercent * 0.25f).coerceIn(5f, 95f)
                if (s.currentPresident.proRussiaVector >= 35 && deltaPercent > 0) {
                    s.capitulationProgress = max(0f, s.capitulationProgress - deltaPercent * 0.2f)
                }
            }
            2 -> { s.propagandaPower = (s.propagandaPower + deltaPercent * 0.3f).coerceIn(5f, 100f); s.treasuryBln -= deltaPercent * 0.15 }
            3 -> { s.ideologyScore -= 2; s.presidentHatred = (s.presidentHatred - deltaPercent * 0.22f).coerceIn(0f, 100f); s.treasuryBln -= deltaPercent * 0.25 }
            4 -> { s.treasuryBln += deltaPercent * 0.10 }
        }

        when (framingType) {
            0 -> s.playerTrust = min(100f, s.playerTrust + 2.0f)
            1 -> { s.playerTrust = min(100f, s.playerTrust + 3.0f); if (deltaPercent < 0) s.playerDistrust = min(100f, s.playerDistrust + 4.5f) }
            2 -> { s.playerDistrust = min(100f, s.playerDistrust + 5.5f); s.addLog("ЗМІ викрили приховану шкоду вашого закону!") }
            3 -> if (!s.isAtWar) s.playerDistrust = min(100f, s.playerDistrust + 4.0f)
        }

        val res = "Прийнято закон: ${item.name} (${if (deltaPercent >= 0) "+" else ""}${deltaPercent.toInt()}%)."
        s.addLog(res)
        return res
    }

    fun voteExternalBill(s: GameState, voteYes: Boolean): String {
        val bill = s.activeExternalBill ?: return "Немає активного законопроєкту."
        s.activeExternalBill = null
        if (voteYes) {
            s.budgetItems.filter { it.category == bill.budgetCat }.forEach {
                it.allocation = (it.allocation + bill.delta * 0.3f).coerceIn(10f, 300f)
            }
            s.presidentHatred = (s.presidentHatred + bill.hatredImpact).coerceIn(0f, 100f)
            s.inflationRate = max(1f, s.inflationRate + bill.inflationImpact)
            s.playerTrust = (s.playerTrust + bill.trustForYes).coerceIn(0f, 100f)
            val res = "Ви підтримали закон (${bill.author}): «${bill.title}»."
            s.addLog(res)
            return res
        } else {
            s.playerTrust = (s.playerTrust - bill.trustForYes * 0.5f).coerceIn(0f, 100f)
            val res = "Ви проголосували ПРОТИ (${bill.author}): «${bill.title}»."
            s.addLog(res)
            return res
        }
    }

    fun performOutsideAction(s: GameState): String {
        if (s.isImprisoned) return "Ви за ґратами! Залишилось днів: ${s.prisonDaysLeft}."
        when (s.playerProfession) {
            1 -> return "Ви спостерігаєте за політикою збоку та готуєтесь до виборів."
            2 -> {
                val awareness = (100f - s.apoliticalRate) / 100f
                val impact = (4.0f + awareness * 8.0f)
                s.presidentHatred = min(100f, s.presidentHatred + impact)
                s.playerTrust = min(100f, s.playerTrust + 3.5f)
                s.apoliticalRate = max(5f, s.apoliticalRate - 3.0f)
                if (s.currentPresident.authoritarianism >= 55 && Random.nextFloat() < 0.35f) {
                    s.isImprisoned = true; s.prisonDaysLeft = 365 * 2
                    s.addLog("АРЕШТ! Влада кинула вас до в'язниці за антикорупційні розслідування!")
                    return "Вас заарештували за розслідування проти влади!"
                }
                val msg = "Вийшло розслідування про корупцію! Ненависть до влади +${impact.toInt()}%."
                s.addLog(msg)
                return msg
            }
            3 -> {
                s.personalShadowMoney += 8.0
                s.presidentHatred = max(0f, s.presidentHatred - 5.0f)
                s.playerDistrust = min(100f, s.playerDistrust + 6.0f)
                val msg = "Ефір на користь влади: +8 млрд тіньового кешу, але недовіра громадян зросла."
                s.addLog(msg)
                return msg
            }
            4 -> {
                val awareness = (100f - s.apoliticalRate) / 100f
                if (s.presidentHatred > 68f && awareness > 0.45f) {
                    s.presidentHatred = 25f; s.capitulationProgress = 0f; s.isImprisoned = false
                    s.addLog("МАЙДАН ПЕРЕМІГ! Режим повалено вулицею, призначено вибори!")
                    electNewPresident(s)
                    return "МАЙДАН ПЕРЕМІГ! Владу змінено!"
                } else {
                    if (s.currentPresident.authoritarianism >= 50 && Random.nextFloat() < 0.45f) {
                        s.isImprisoned = true; s.prisonDaysLeft = 365 * 3
                        s.addLog("Розгін протесту! Вас заарештували за організацію Майдану.")
                        return "Протест придушено, вас посадили!"
                    }
                    return "Людей ще замало (потрібна ненависть >68% і політизація >45%)."
                }
            }
        }
        return ""
    }

    fun campaignCandidate(s: GameState, candidate: Candidate, isSupport: Boolean) {
        if (s.isImprisoned) return
        if (s.treasuryBln < 5.0 && s.personalShadowMoney < 5.0) return
        if (s.personalShadowMoney >= 5.0) s.personalShadowMoney -= 5.0 else s.treasuryBln -= 5.0

        val effectiveTrust = (s.playerTrust - s.playerDistrust) / 100f
        val swing = (4.0f + effectiveTrust * 8.0f) * (if (isSupport) 1f else -1f)
        candidate.popularity = (candidate.popularity + swing).coerceIn(0.5f, 85f)
        normalizePopularity(s)
        s.addLog("Кампанія ${if (isSupport) "на підтримку" else "на засудження"}: ${candidate.name}.")
    }

    fun normalizePopularity(s: GameState) {
        val sum = s.candidates.sumOf { it.popularity.toDouble() }.toFloat()
        if (sum > 0f) s.candidates.forEach { it.popularity = (it.popularity / sum) * 100f }
    }

    fun electNewPresident(s: GameState) {
        val winner = s.candidates.maxByOrNull { it.popularity } ?: return
        s.currentPresident = winner
        s.presidentHatred = (18f + winner.hatredShock).coerceIn(5f, 85f)
        s.corruption = (s.corruption * winner.corruptionMod).coerceIn(10f, 95f)
        s.ideologyScore = ((s.ideologyScore + winner.ideologyAxis) / 2).coerceIn(-100, 100)
        s.addLog("ВИБОРИ ПРЕЗИДЕНТА: Переміг ${winner.name} (${String.format("%.1f", winner.popularity)}%).")
    }

    fun runRadaElection(s: GameState) {
        val netTrust = s.playerTrust - s.playerDistrust
        if (netTrust >= 25f && !s.isImprisoned) {
            s.isInRada = true; s.playerProfession = 0
            s.addLog("ВИБОРИ ДО РАДИ: Ви переобралися депутатом (Довіра: ${s.playerTrust.toInt()}%)!")
        } else {
            s.isInRada = false
            if (s.playerProfession == 0) s.playerProfession = 1
            s.addLog("ПРОГРАШ НА ВИБОРАХ ДО РАДИ: Ви втратили мандат на 5 років! Оберіть професію.")
        }
    }

    fun updateRegimeName(s: GameState) {
        val dir = when {
            s.ideologyScore < -25 -> " (Ліві)"
            s.ideologyScore > 25 -> " (Праві)"
            else -> " (Центр)"
        }
        s.regimeName = when {
            s.isAtWar -> "Воєнний стан / Гібрид$dir"
            s.currentPresident.ideologyAxis <= -75 -> "Соціалістичний / Комуністичний режим"
            s.currentPresident.authoritarianism >= 70 -> "Суперпрезидентська автократія$dir"
            s.currentPresident.authoritarianism >= 45 -> "Олігархічний гібридний режим$dir"
            else -> "Парламентсько-президентська демократія$dir"
        }
    }

    fun generateExternalBill(): PendingBill = listOf(
        PendingBill("Президент", "Популістська надбавка до пенсій перед виборами", 3, 25f, -5f, 2.5f, 3f),
        PendingBill("Офіс Президента", "Скорочення повноважень НАБУ та САП", 1, -30f, 6f, 0f, -5f),
        PendingBill("Фракція промисловців", "Дотації металургії та енергетиці", 4, 25f, 1f, 1.2f, -1f),
        PendingBill("Опозиція", "Посилення ПВО та виробництва БПЛА", 0, 25f, -2f, 0.8f, 4f)
    ).random()
}
