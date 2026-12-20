package com.tuman.parliament

import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

object PartiesRepository {
    val allParties = mutableListOf<PoliticalParty>()
    var playerPartyId: String = "independent"
    var loyaltyDays: Int = 0
    private var lastCalculatedYear: Int = 2000

    fun initParties() {
        allParties.clear()
        playerPartyId = "independent"
        loyaltyDays = 0
        lastCalculatedYear = 2000
        allParties.addAll(PartiesPart1.getList())
        allParties.addAll(PartiesPart2.getList())
        recalculateSeats(2000)
    }

    fun getAvailableParties(currentYear: Int): List<PoliticalParty> {
        if (allParties.isEmpty()) initParties()
        if (currentYear != lastCalculatedYear) {
            recalculateSeats(currentYear)
        }
        return allParties.filter { it.startYear <= currentYear || it.id.startsWith("custom_") }
    }

    fun getPlayerParty(): PoliticalParty {
        if (allParties.isEmpty()) initParties()
        return allParties.find { it.id == playerPartyId } ?: allParties.first()
    }

    fun tickPartyDynamics(s: GameState) {
        if (allParties.isEmpty()) initParties()
        if (s.year != lastCalculatedYear) {
            recalculateSeats(s.year)
        }

        val p = getPlayerParty()
        if (p.id != "independent") {
            loyaltyDays++
            if (!p.courseChanged && Random.nextFloat() < 0.01f) {
                p.courseChanged = true
                if (p.proRussiaVector < 0) {
                    p.proRussiaVector = 45
                    p.ideology = "Зміна курсу! Таємний розворот на Схід"
                    p.scandalText = "Ваша фракція «${p.name}» раптово змінила курс і підтримала проросійські ініціативи!"
                } else {
                    p.proRussiaVector = -40
                    p.ideology = "Зміна курсу! Договірняк із прозахідними олігархами"
                    p.scandalText = "Ваша фракція «${p.name}» зрадила виборців і уклала таємний союз із владою!"
                }
                s.addLog("⚠️ ЗМІНА КУРСУ ПАРТІЇ: ${p.scandalText}")
            }
            if (p.courseChanged && Random.nextFloat() < 0.15f) {
                s.playerDistrust = min(100f, s.playerDistrust + 0.35f)
            }
        }
    }

    fun joinParty(s: GameState, party: PoliticalParty): String {
        if (s.isImprisoned) return "Ви у в'язниці!"
        playerPartyId = party.id
        loyaltyDays = 1
        if (party.proRussiaVector >= 35) {
            s.playerDistrust = min(100f, s.playerDistrust + 8f)
            s.addLog("Ви вступили до фракції «${party.name}». Недовіра частини громадян зросла.")
        } else {
            s.playerTrust = min(100f, s.playerTrust + 3f)
            s.addLog("Ви вступили до фракції «${party.name}» і тримаєтесь її курсу.")
        }
        return "Ви вступили до фракції: ${party.name}"
    }

    fun condemnAndLeaveParty(s: GameState): String {
        val old = getPlayerParty()
        if (old.id == "independent") return "Ви вже позафракційний депутат."

        val wasBetrayal = old.courseChanged
        old.courseChanged = false
        old.scandalText = ""
        playerPartyId = "independent"
        loyaltyDays = 0

        if (wasBetrayal) {
            s.playerTrust = min(100f, s.playerTrust + 9.0f)
            s.playerDistrust = max(0f, s.playerDistrust - 5.0f)
            val msg = "Ви публічно ЗАСУДИЛИ зміну курсу «${old.name}» і вийшли з фракції! Довіра +9%."
            s.addLog(msg)
            return msg
        } else {
            s.playerTrust = min(100f, s.playerTrust + 2.0f)
            val msg = "Ви засудили керівництво «${old.name}» та вийшли у вільне плавання."
            s.addLog(msg)
            return msg
        }
    }

    fun createCustomParty(s: GameState, customName: String): String {
        if (s.isImprisoned) return "Ви у в'язниці!"
        if (s.personalShadowMoney < 15.0 && s.treasuryBln < 15.0) {
            return "Потрібно 15 млрд на створення власної партії!"
        }
        if (s.personalShadowMoney >= 15.0) s.personalShadowMoney -= 15.0 else s.treasuryBln -= 15.0

        val id = "custom_${allParties.size}"
        val newParty = PoliticalParty(
            id = id,
            name = customName.ifBlank { "Партія Депутата" },
            ideology = "Власна партія гравця",
            startYear = s.year,
            proRussiaVector = -30,
            rating = (8f + (s.playerTrust - s.playerDistrust) * 0.2f).coerceIn(3f, 45f),
            seats = 35
        )
        allParties.add(0, newParty)
        playerPartyId = id
        loyaltyDays = 1
        recalculateSeats(s.year)
        s.addLog("СТВОРЕНО ВЛАСНУ ПАРТІЮ: «${newParty.name}»!")
        return "Створено партію «${newParty.name}»!"
    }

    fun recalculateSeats(currentYear: Int) {
        lastCalculatedYear = currentYear
        val active = allParties.filter { it.startYear <= currentYear || it.id.startsWith("custom_") }
        val totalRating = active.sumOf { it.rating.toDouble() }.toFloat()
        if (totalRating <= 0f) return
        active.forEach { p ->
            p.rating = (p.rating / totalRating) * 100f
            p.seats = ((p.rating / 100f) * 450).toInt()
        }
    }
}
