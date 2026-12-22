package com.tuman.parliament

import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

object PartiesRepository {
    val allParties = mutableListOf<PoliticalParty>()
    var playerPartyId: String = "independent"
    var loyaltyDays: Int = 0
    private var lastCalculatedYear: Int = 2000

    var speakerName: String = "Іван Плющ"
    var coalitionName: String = "Ситуативна більшість (234 голоси)"
    var coalitionSeats: Int = 234
    var isPlayerInCoalition: Boolean = true

    fun initParties() {
        allParties.clear()
        playerPartyId = "independent"
        loyaltyDays = 0
        lastCalculatedYear = 2000
        speakerName = "Іван Плющ"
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

    fun updateParliamentStructure(s: GameState) {
        val active = getAvailableParties(s.year)
        val presIsProRus = s.currentPresident.proRussiaVector >= 35

        val aligned = active.filter {
            if (presIsProRus) it.proRussiaVector >= 0 else it.proRussiaVector < 25
        }.sortedByDescending { it.seats }

        var sumSeats = 0
        val coalitionParties = mutableListOf<PoliticalParty>()
        for (p in aligned) {
            coalitionParties.add(p)
            sumSeats += p.seats
            if (sumSeats >= 235) break
        }

        if (sumSeats < 226) {
            sumSeats = (sumSeats + 38).coerceAtMost(260)
        }

        coalitionSeats = sumSeats.coerceIn(190, 340)
        val playerParty = getPlayerParty()
        isPlayerInCoalition = coalitionParties.any { it.id == playerParty.id } || playerParty.id == "independent"

        coalitionName = if (coalitionSeats >= 226) {
            "Коаліція «${coalitionParties.firstOrNull()?.name ?: "Більшість"}» ($coalitionSeats гол.)"
        } else {
            "⚠️ Парламентська криза — немає 226 голосів ($coalitionSeats)"
        }

        speakerName = when {
            s.year < 2002 -> "Іван Плющ"
            s.year < 2006 -> "Володимир Литвин"
            s.year < 2007 -> "Олександр Мороз"
            s.year < 2008 -> "Арсеній Яценюк"
            s.year < 2012 -> "Володимир Литвин"
            s.year < 2014 -> "Володимир Рибак"
            s.year < 2016 -> "Володимир Гройсман"
            s.year < 2019 -> "Андрій Парубій"
            s.year < 2021 -> "Дмитро Разумков"
            else -> "Руслан Стефанчук"
        }
    }

    fun formPlayerCoalition(s: GameState): String {
        if (!s.isInRada || s.isImprisoned) return "Ви повинні бути чинним депутатом у Раді!"
        val p = getPlayerParty()
        if (p.id == "independent") return "Спочатку вступіть у партію або створіть власну!"
        val cost = SwampBribes.getDynamicBribeCost(s, 20.0)
        if (CrisesAndSwamp.swampRubles < cost && s.treasuryBln < 10.0) {
            return "Потрібно ${cost.toInt()} млрд ₽ на переманювання мажоритарників у коаліцію!"
        }
        if (CrisesAndSwamp.swampRubles >= cost) CrisesAndSwamp.swampRubles -= cost else s.treasuryBln -= 10.0

        coalitionSeats = max(232, coalitionSeats + 24)
        isPlayerInCoalition = true
        coalitionName = "Коаліція «${p.name}» ($coalitionSeats гол.)"
        PoliticsEngine.shiftTrust(s, 3f)
        val msg = "🏛 СФОРМОВАНО НОВУ КОАЛІЦІЮ навколо «${p.name}» ($coalitionSeats голосів у Раді)!"
        s.addLog(msg)
        return msg
    }

    fun tickPartyDynamics(s: GameState) {
        if (allParties.isEmpty()) initParties()
        if (s.year != lastCalculatedYear) {
            recalculateSeats(s.year)
        }
        if (s.day == 1) {
            updateParliamentStructure(s)
        }

        val p = getPlayerParty()
        if (p.id != "independent" && !p.id.startsWith("custom_")) {
            loyaltyDays++
            // Очень редкий политический кризис только у партий-флюгеров (без насильного перекрашивания всех подряд)
            if (!p.courseChanged && loyaltyDays > 180 && Random.nextFloat() < 0.0008f) {
                p.courseChanged = true
                p.rating = max(1.5f, p.rating * 0.55f)
                recalculateSeats(s.year)
                if (p.proRussiaVector < 0) {
                    p.proRussiaVector = 35
                    p.ideology = "Зрада виборців! Таємний зговір із проросійським лобі"
                    p.scandalText = "Керівництво «${p.name}» зрадило проєвропейський курс! Рейтинг партії обвалився вдвічі."
                } else {
                    p.proRussiaVector = -30
                    p.ideology = "Зміна курсу! Договірняк із прозахідними олігархами"
                    p.scandalText = "Керівництво «${p.name}» різко змінило курс! Виборці масово тікають."
                }
                s.presidentHatred = min(100f, s.presidentHatred + 8f)
                s.currentPresident.popularity = max(2f, s.currentPresident.popularity - 7f)
                PoliticsEngine.normalizePopularity(s)
                s.addLog("⚠️ СКАНДАЛ ТА ОБВАЛ РЕЙТИНГІВ: ${p.scandalText}")
            }
            if (p.courseChanged && Random.nextFloat() < 0.15f) {
                PoliticsEngine.shiftDistrust(s, 0.5f)
            }
        }
    }

    fun joinParty(s: GameState, party: PoliticalParty): String {
        if (s.isImprisoned) return "Ви у в'язниці!"
        playerPartyId = party.id
        loyaltyDays = 1
        updateParliamentStructure(s)
        if (party.proRussiaVector >= 35) {
            PoliticsEngine.shiftDistrust(s, 8f)
            s.addLog("Ви вступили до проросійської фракції «${party.name}». Недовіра частини громадян зросла (+8%).")
        } else {
            PoliticsEngine.shiftTrust(s, 3f)
            s.addLog("Ви вступили до фракції «${party.name}» (${party.ideology}) і підтримуєте її курс.")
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
        updateParliamentStructure(s)

        if (wasBetrayal) {
            PoliticsEngine.shiftTrust(s, 9.0f)
            val msg = "Ви публічно ЗАСУДИЛИ зраду курсу «${old.name}» і вийшли з фракції! Довіра +9%."
            s.addLog(msg)
            return msg
        } else {
            PoliticsEngine.shiftTrust(s, 2.0f)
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
            ideology = "Власна партія гравця (Проукраїнський курс)",
            startYear = s.year,
            proRussiaVector = -35,
            rating = (6f + s.playerTrust * 0.25f).coerceIn(3f, 45f),
            seats = 35
        )
        allParties.add(0, newParty)
        playerPartyId = id
        loyaltyDays = 1
        recalculateSeats(s.year)
        updateParliamentStructure(s)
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
