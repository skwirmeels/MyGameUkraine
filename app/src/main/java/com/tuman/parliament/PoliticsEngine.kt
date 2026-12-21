package com.tuman.parliament

import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

object PoliticsEngine {
    var populismFatigue: Float = 0f
    var pendingPopulismInflation: Float = 0f

    fun tickPopulismHangover(s: GameState) {
        if (pendingPopulismInflation > 0.05f) {
            val bite = min(pendingPopulismInflation, 0.08f)
            pendingPopulismInflation -= bite
            s.inflationRate += bite
            s.usdRate *= (1f + bite / 900f)
            if (Random.nextFloat() < 0.03f) {
                s.playerTrust = max(0f, s.playerTrust - 0.6f)
                s.playerDistrust = min(100f, s.playerDistrust + 0.8f)
            }
        }
        populismFatigue = max(0f, populismFatigue - 0.04f)
    }

    fun proposeBill(s: GameState, item: BudgetItem, deltaPercent: Float, framingType: Int): String {
        return LegislativePipeline.submitBudgetBill(s, item, deltaPercent, framingType)
    }

    fun voteExternalBill(s: GameState, voteYes: Boolean): String {
        val bill = s.activeExternalBill ?: return "Немає активного законопроєкту."
        s.activeExternalBill = null
        return LegislativePipeline.submitExternalBillToPipeline(s, bill, voteYes)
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
                    s.presidentHatred = 22f; s.capitulationProgress = 0f; s.isImprisoned = false
                    s.addLog("МАЙДАН ПЕРЕМІГ! Режим повалено вулицею, владу змінено!")
                    electNewPresident(s, isRevolution = true)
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
        s.addLog("Кампанія ${if (isSupport) "на підтримку" else "на засудження"}: ${candidate.name.substringBefore(" / ")}.")
    }

    fun normalizePopularity(s: GameState) {
        val sum = s.candidates.sumOf { it.popularity.toDouble() }.toFloat()
        if (sum > 0f) s.candidates.forEach { it.popularity = (it.popularity / sum) * 100f }
    }

    fun isCandidateAvailableInYear(c: Candidate, year: Int): Boolean {
        val id = c.id.lowercase()
        val name = c.name.lowercase()
        return when {
            id.contains("zelensky") || name.contains("зеленський") -> year >= 2018
            id.contains("arestovych") || name.contains("арестович") -> year >= 2021
            id.contains("prytula") || name.contains("притула") -> year >= 2021
            id.contains("zaluzhny") || name.contains("залужний") -> year >= 2022
            id.contains("poroshenko") || name.contains("порошенко") -> year >= 2013
            id.contains("klitschko") || name.contains("кличко") -> year >= 2012
            id.contains("lyashko") || name.contains("ляшко") -> year >= 2012
            id.contains("boyko") || name.contains("бойко") -> year >= 2014
            id.contains("tyahnybok") || name.contains("тягнибок") -> year >= 2010
            id.contains("yatsenyuk") || name.contains("яценюк") -> year >= 2009
            id.contains("dobkin") || name.contains("добкін") -> year >= 2014
            id.contains("medvedchuk") || name.contains("медведчук") -> year >= 2018
            id.contains("sharij") || name.contains("шарій") -> year >= 2019
            id.contains("muraev") || name.contains("мураєв") -> year >= 2018
            id.contains("razumkov") || name.contains("разумков") -> year >= 2019
            else -> true // Ющенко, Янукович, Тимошенко, Симоненко, Мороз, Вітренко та ін.
        }
    }

    fun syncCandidatesForEra(s: GameState) {
        var changed = false
        for (c in s.candidates) {
            if (!isCandidateAvailableInYear(c, s.year)) {
                if (c.popularity > 0.05f) {
                    c.popularity = 0f
                    changed = true
                }
            } else if (c.popularity <= 0.1f && c.id != s.currentPresident.id) {
                // Кандидат только что вышел на политическую арену своего года
                c.popularity = 6.5f
                changed = true
            }
        }
        // На первых выборах (до 2005 года) фокус на дуэли Ющенко против Януковича
        if (s.year <= 2004) {
            for (c in s.candidates) {
                val n = c.name.lowercase()
                if (!n.contains("ющенко") && !n.contains("янукович") &&
                    !n.contains("тимошенко") && !n.contains("симоненко") &&
                    !n.contains("мороз") && !n.contains("вітренко")) {
                    if (c.popularity > 0f) {
                        c.popularity = 0f
                        changed = true
                    }
                }
            }
        }
        if (changed) normalizePopularity(s)
    }

    fun electNewPresident(s: GameState, isRevolution: Boolean = false) {
        syncCandidatesForEra(s)
        val oustedId = s.currentPresident.id
        val oustedProRus = s.currentPresident.proRussiaVector >= 30

        val eligible = s.candidates.filter { c ->
            isCandidateAvailableInYear(c, s.year) && (!isRevolution || c.id != oustedId)
        }
        val pool = if (eligible.isNotEmpty()) eligible else s.candidates.filter { it.id != oustedId }

        val winner = if (isRevolution) {
            // После Майдана побеждает лидер противоположного лагеря
            val opposite = pool.filter { (it.proRussiaVector >= 30) != oustedProRus }
            (if (opposite.isNotEmpty()) opposite else pool).maxByOrNull { it.popularity }
        } else {
            pool.maxByOrNull { it.popularity }
        } ?: return

        if (isRevolution) {
            // Обрушиваем рейтинг свергнутого президента, чтобы он не воскрес сразу
            s.candidates.find { it.id == oustedId }?.popularity = 1.0f
            winner.popularity = max(winner.popularity, 38.0f)
            normalizePopularity(s)
        }

        val cleanName = winner.name.substringBefore(" / ")
        s.currentPresident = winner
        s.presidentHatred = (16f + winner.hatredShock).coerceIn(5f, 75f)
        s.ideologyScore = ((s.ideologyScore + winner.ideologyAxis) / 2).coerceIn(-100, 100)

        when {
            winner.proRussiaVector >= 35 -> {
                s.corruption = (s.corruption + 20f).coerceIn(15f, 92f)
                s.addLog("ВИБОРИ ПРЕЗИДЕНТА: Переміг проросійський кандидат $cleanName! РФ не нападає, але корупція зросла до ${s.corruption.toInt()}%, курс у НАТО заблоковано!")
            }
            winner.proRussiaVector < 15 -> {
                s.corruption = (s.corruption - 12f).coerceIn(5f, 92f)
                s.addLog("ВИБОРИ ПРЕЗИДЕНТА: Переміг проєвропейський кандидат $cleanName! Корупція впала на -12%, президент просуває реформи та курс у НАТО!")
            }
            else -> {
                s.corruption = (s.corruption * winner.corruptionMod).coerceIn(10f, 92f)
                s.addLog("ВИБОРИ ПРЕЗИДЕНТА: Переміг $cleanName (${String.format("%.1f", winner.popularity)}%).")
            }
        }
        PartiesRepository.updateParliamentStructure(s)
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
PartiesRepository.updateParliamentStructure(s)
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
fun generateExternalBill(s: GameState): PendingBill {
val presName = s.currentPresident.name.substringBefore(" / ")
val isProEu = s.currentPresident.proRussiaVector < 15
val isProRus = s.currentPresident.proRussiaVector >= 35
val pool = mutableListOf(
PendingBill("Президент ($presName)", "Популістська надбавка до пенсій перед виборами", 3, 25f, -5f, 3.0f, 3f),
PendingBill("Фракція промисловців", "Дотації металургії та енергетиці", 4, 25f, 1f, 1.2f, -1f),
PendingBill("Опозиція", "Посилення ППО та виробництва БПЛА", 0, 25f, -2f, 0.8f, 4f)
)
if (isProEu) {
pool.add(PendingBill("Президент ($presName)", "Євроінтеграційна реформа НАБУ, САП та судів для вступу в НАТО", 1, 30f, -2f, -0.5f, 4f))
pool.add(PendingBill("Президент ($presName)", "Перехід армії та ППО на стандарти НАТО", 0, 25f, -1f, 0.5f, 3f))
} else if (isProRus) {
pool.add(PendingBill("Президент ($presName)", "Скорочення повноважень НАБУ та САП", 1, -30f, 6f, 1.5f, -5f))
pool.add(PendingBill("Президент ($presName)", "Позаблоковий статус та відмова від НАТО", 0, -20f, 5f, 0.5f, -6f))
} else {
pool.add(PendingBill("Офіс Президента", "Посилення вертикалі та контроль над ЗМІ", 2, 25f, 4f, 0.8f, -3f))
}
return pool.random()
}
}
