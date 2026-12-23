package com.tuman.parliament

import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

object PartiesRepository {
    val allParties = mutableListOf<PoliticalParty>()
    val activeDeputies = mutableListOf<RealDeputy>()
    var playerPartyId: String = "independent"
    var loyaltyDays: Int = 0
    private var lastCalculatedYear: Int = 2000

    var speakerName: String = "Іван Плющ"
    var coalitionName: String = "Ситуативна більшість (234 голоси)"
    var coalitionSeats: Int = 234
    var isPlayerInCoalition: Boolean = true

    fun initParties() {
        allParties.clear()
        activeDeputies.clear()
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

    fun syncDeputiesWithSeats(currentYear: Int) {
        val available = allParties.filter { it.startYear <= currentYear || it.id.startsWith("custom_") }
        val availableIds = available.map { it.id }.toSet()
        val allKnown = RealDeputiesRoster.buildAllRealDeputies()

        activeDeputies.clear()

        for (party in available) {
            if (party.seats <= 0) continue
            val ownMembers = allKnown.filter { it.homePartyId == party.id && !it.isJailed() }
                .distinctBy { it.name }
                .take(party.seats)
            ownMembers.forEach {
                it.currentPartyId = party.id
                activeDeputies.add(it)
            }
        }

        val usedNames = activeDeputies.map { it.name }.toMutableSet()
        val freePool = allKnown.filter {
            it.name !in usedNames && it.homePartyId !in availableIds && !it.isJailed()
        }.toMutableList()

        for (party in available.sortedByDescending { it.seats }) {
            val currentCount = activeDeputies.count { it.currentPartyId == party.id }
            val deficit = party.seats - currentCount
            if (deficit > 0 && freePool.isNotEmpty()) {
                val recruits = freePool.take(deficit)
                recruits.forEach { dep ->
                    dep.currentPartyId = party.id
                    activeDeputies.add(dep)
                    usedNames.add(dep.name)
                }
                freePool.removeAll(recruits)
            }
        }
    }

    fun getDeputiesOfParty(partyId: String): List<RealDeputy> =
        activeDeputies.filter { it.currentPartyId == partyId && !it.isStrippedOfMandate }

    fun getEffectiveVotes(party: PoliticalParty): Int {
        val jailedInFaction = activeDeputies.count {
            it.currentPartyId == party.id && (it.isJailed() || it.isStrippedOfMandate)
        }
        return max(0, party.seats - jailedInFaction)
    }

    fun getAverageRadaFear(): Int {
        val active = activeDeputies.filter { !it.isStrippedOfMandate && !it.isJailed() }
        if (active.isEmpty()) return 0
        return active.map { it.fearLevel }.average().toInt()
    }

    // Вызывается при любом аресте человека: если он нардеп — забираем мандат, пугаем зал и вызываем ЦВК
    fun handleDeputyArrested(s: GameState, arrestedName: String) {
        val deputy = activeDeputies.firstOrNull {
            !it.isStrippedOfMandate && (
                it.name.equals(arrestedName, ignoreCase = true) ||
                it.name.contains(arrestedName.substringAfterLast(" "), ignoreCase = true)
            )
        } ?: return

        deputy.isStrippedOfMandate = true
        val party = allParties.find { it.id == deputy.currentPartyId }

        // Пугаем остальных депутатов (особенно коррумпированных)
        activeDeputies.filter { !it.isStrippedOfMandate && !it.isJailed() }.forEach { other ->
            val fearGain = if (other.corruptibility >= 55) 30 else 12
            other.fearLevel = (other.fearLevel + fearGain).coerceIn(0, 100)
        }

        if (party != null) {
            if (!deputy.isMajoritarian) {
                // Списочник: ЦВК заводит следующего реального кандидата из резерва этой партии
                val usedNames = activeDeputies.map { it.name }.toSet()
                val replacement = RealDeputiesRoster.buildAllRealDeputies().firstOrNull {
                    it.homePartyId == party.id && it.name !in usedNames && !it.isJailed()
                }
                if (replacement != null) {
                    replacement.currentPartyId = party.id
                    replacement.isCoalition = deputy.isCoalition
                    replacement.fearLevel = 45
                    activeDeputies.add(replacement)
                    s.addLog("⚖️ ПОЗБАВЛЕННЯ МАНДАТА: ${deputy.name} втратив мандат! ЦВК ввела до Ради наступного за списком: ${replacement.name} (${party.name}). У залі паніка!")
                } else {
                    party.seats = max(0, party.seats - 1)
                    s.addLog("⚖️ ПОЗБАВЛЕННЯ МАНДАТА: ${deputy.name} втратив мандат (резерв списку «${party.name}» вичерпано, крісло вакантне). Депутати налякані!")
                }
            } else {
                // Мажоритарник: место остаётся пустым до следующих выборов
                party.seats = max(0, party.seats - 1)
                val warNote = if (s.isAtWar) "під час воєнного стану довибори заборонені" else "округ вакантний до виборів"
                s.addLog("⚖️ ПОЗБАВЛЕННЯ МАНДАТА: Мажоритарник ${deputy.name} втратив мандат ($warNote). У Раді зріс страх за крісла!")
            }
        }
        updateParliamentStructure(s)
    }

    fun updateParliamentStructure(s: GameState) {
        val active = getAvailableParties(s.year)
        if (activeDeputies.isEmpty()) {
            syncDeputiesWithSeats(s.year)
        }
        val presIsProRus = s.currentPresident.proRussiaVector >= 35

        val aligned = active.filter {
            if (presIsProRus) it.proRussiaVector >= 0 else it.proRussiaVector < 25
        }.sortedByDescending { getEffectiveVotes(it) }

        var sumSeats = 0
        val coalitionParties = mutableListOf<PoliticalParty>()
        for (p in aligned) {
            coalitionParties.add(p)
            sumSeats += getEffectiveVotes(p)
            if (sumSeats >= 235) break
        }

        if (sumSeats < 226) {
            sumSeats = (sumSeats + 38).coerceAtMost(260)
        }

        coalitionSeats = sumSeats.coerceIn(190, 340)
        val playerParty = getPlayerParty()
        isPlayerInCoalition = coalitionParties.any { it.id == playerParty.id } || playerParty.id == "independent"

        val coalitionIds = coalitionParties.map { it.id }.toSet()
        activeDeputies.filter { !it.isStrippedOfMandate }.forEach {
            it.isCoalition = it.currentPartyId in coalitionIds
        }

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

        val defectors = activeDeputies
            .filter { !it.isCoalition && !it.isJailed() && !it.isStrippedOfMandate && it.currentPartyId != p.id && it.fearLevel < 65 }
            .sortedByDescending { it.corruptibility }
            .take(6)

        defectors.forEach {
            it.isCoalition = true
            it.currentPartyId = p.id
        }

        coalitionSeats = max(232, coalitionSeats + 24)
        isPlayerInCoalition = true
        coalitionName = "Коаліція «${p.name}» ($coalitionSeats гол.)"
        PoliticsEngine.shiftTrust(s, 3f)

        val defectorsNames = if (defectors.isNotEmpty()) {
            " Перейшли: ${defectors.joinToString(", ") { it.name }}."
        } else ""
        val msg = "🏛 СФОРМОВАНО НОВУ КОАЛІЦІЮ навколо «${p.name}» ($coalitionSeats голосів у Раді)!$defectorsNames"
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

        // Страх потерять мандат постепенно остывает на 1 пункт в день
        activeDeputies.forEach {
            if (it.fearLevel > 0) it.fearLevel = max(0, it.fearLevel - 1)
        }
val p = getPlayerParty()
if (p.id != "independent" && !p.id.startsWith("custom_")) {
loyaltyDays++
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
syncDeputiesWithSeats(currentYear)
}
}
