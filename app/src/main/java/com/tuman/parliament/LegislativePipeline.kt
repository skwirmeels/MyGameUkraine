package com.tuman.parliament

import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

enum class BillStage {
    IN_RADA,            // В процессе рассмотрения и голосования в Раде
    AWAITING_PRESIDENT, // Принят Радой, ждёт подписи Президента
    VETOED              // Заветирован Президентом (можно преодолеть 300+ голосами)
}

data class ActiveLegislation(
    val id: Int,
    val title: String,
    val author: String,
    var stage: BillStage,
    var daysLeft: Int,
    val isMartialLawToggle: Boolean = false,
    val targetMartialLawState: Boolean = false,
    val budgetItemId: Int = -1,
    val budgetCategory: Int = -1,
    val deltaPercent: Float = 0f,
    val framingType: Int = 0,
    val hatredImpact: Float = 0f,
    val inflationImpact: Float = 0f,
    val trustImpact: Float = 0f,
    var vetoReason: String = ""
)

object LegislativePipeline {
    val queue = mutableListOf<ActiveLegislation>()
    private var nextId = 1

    fun reset() {
        queue.clear()
        nextId = 1
    }

    fun submitBudgetBill(s: GameState, item: BudgetItem, deltaPercent: Float, framingType: Int): String {
        if (s.isImprisoned) return "Ви у в'язниці і не можете подавати законопроєкти!"
        if (!s.isInRada) return "Ви поза Верховною Радою!"
        if (queue.size >= 6) return "Черга законопроєктів у Раді переповнена (макс. 6)! Зачекайте розгляду."

        val daysInRada = 3 + Random.nextInt(3)
        val signStr = if (deltaPercent >= 0) "+" else ""
        val bill = ActiveLegislation(
            id = nextId++,
            title = "Бюджет: «${item.name}» ($signStr${deltaPercent.toInt()}%)",
            author = "Депутат (Ви)",
            stage = BillStage.IN_RADA,
            daysLeft = daysInRada,
            budgetItemId = item.id,
            budgetCategory = item.category,
            deltaPercent = deltaPercent,
            framingType = framingType
        )
        queue.add(bill)
        val msg = "📜 ПОДАНО В РАДУ: «${bill.title}». Етап 1: розгляд у залі Ради ($daysInRada дн.), далі — підпис Президента."
        s.addLog(msg)
        return msg
    }

    fun submitExternalBillToPipeline(s: GameState, pending: PendingBill, voteYes: Boolean): String {
        if (!voteYes) {
            val isPres = pending.author.startsWith("Президент")
            if (isPres) {
                s.presidentHatred = min(100f, s.presidentHatred + 3.5f)
                s.playerTrust = (s.playerTrust - pending.trustForYes * 0.3f).coerceIn(0f, 100f)
                val res = "❌ ВІДХИЛЕНО: Законопроєкт Президента «${pending.title}» повністю скасовано!"
                s.addLog(res)
                return res
            } else {
                s.playerTrust = (s.playerTrust - pending.trustForYes * 0.4f).coerceIn(0f, 100f)
                val res = "❌ Ви проголосували ПРОТИ (${pending.author}): «${pending.title}» скасовано."
                s.addLog(res)
                return res
            }
        }

        val isFromPresident = pending.author.startsWith("Президент")
        val bill = ActiveLegislation(
            id = nextId++,
            title = pending.title,
            author = pending.author,
            stage = if (isFromPresident) BillStage.IN_RADA else BillStage.AWAITING_PRESIDENT,
            daysLeft = 3,
            budgetCategory = pending.budgetCat,
            deltaPercent = pending.delta * 0.35f,
            hatredImpact = pending.hatredImpact,
            inflationImpact = pending.inflationImpact,
            trustImpact = pending.trustForYes
        )
        queue.add(bill)
        val stageText = if (isFromPresident) "голосування фракцій у Раді (3 дн.)" else "очікує підписання Президентом (3 дн.)"
        val msg = "⏳ ЗАКОН У ПРОЦЕСІ: «${pending.title}» — $stageText."
        s.addLog(msg)
        return msg
    }

    fun requestMartialLawVote(s: GameState): String {
        if (s.isImprisoned) return "Ви у в'язниці!"
        if (queue.any { it.isMartialLawToggle }) {
            return "⏳ Указ про Воєнний стан вже на розгляді у Верховній Раді!"
        }

        val wantWar = !s.isAtWar
        if (wantWar) {
            val hasOccupied = s.regions.any { it.isOccupied }
            val natoWar = WorldRepository.countries.any { it.isAtWarWithUkraine }
            val highThreat = (s.year >= 2014 && s.currentPresident.proRussiaVector < 35 && s.budgetItems[0].allocation < 125f)
            if (!hasOccupied && !natoWar && !highThreat) {
                return "❌ Рада відмовилася реєструвати Указ: немає реального вторгнення, окупації областей або воєнної загрози!"
            }
        } else {
            val occupiedCount = s.regions.count { it.isOccupied }
            if (occupiedCount > 4) {
                return "❌ Неможливо скасувати Воєнний стан: під окупацією залишається $occupiedCount обл. (спершу звільніть території або укладіть перемир'я)!"
            }
        }

        val title = if (wantWar) "Указ Президента: Введення Воєнного стану в Україні"
                    else "Указ Президента: Скасування Воєнного стану та повернення виборів"

        queue.add(
            ActiveLegislation(
                id = nextId++,
                title = title,
                author = "РНБО та Президент",
                stage = BillStage.IN_RADA,
                daysLeft = 2,
                isMartialLawToggle = true,
                targetMartialLawState = wantWar
            )
        )
        val msg = "🚨 ВНЕСЕНО ДО РАДИ: «$title». Термінове засідання та голосування через 2 дні!"
        s.addLog(msg)
        return msg
    }

    fun overrideVeto(s: GameState, bill: ActiveLegislation): String {
        if (!s.isInRada || s.isImprisoned) return "Подолати вето може лише чинний депутат у Раді!"
        if (bill.stage != BillStage.VETOED) return "Цей закон не під вето."

        val cost = SwampBribes.getDynamicBribeCost(s, 24.0)
        val has300Votes = (PartiesRepository.coalitionSeats >= 285 && PartiesRepository.isPlayerInCoalition)
        if (!has300Votes && CrisesAndSwamp.swampRubles < cost) {
            return "Для 300 голосів подолання вето не вистачає більшості або ${cost.toInt()} млрд ₽ на збір голосів!"
        }
        if (!has300Votes) {
            CrisesAndSwamp.swampRubles -= cost
        }

        queue.remove(bill)
        s.presidentHatred = min(100f, s.presidentHatred + 5f)
        s.playerTrust = min(100f, s.playerTrust + 4f)
        applyEnactedLaw(s, bill)
        val msg = "🔥 ВЕТО ПОДОЛАНО (300+ голосів)! Закон «${bill.title}» набув чинності всупереч Президенту!"
        s.addLog(msg)
        return msg
    }

    fun tickLegislation(s: GameState) {
        val iterator = queue.iterator()
        val toAddAfter = mutableListOf<ActiveLegislation>()

        while (iterator.hasNext()) {
            val bill = iterator.next()
            if (bill.stage == BillStage.VETOED) continue

            bill.daysLeft--
            if (bill.daysLeft > 0) continue

            when (bill.stage) {
                BillStage.IN_RADA -> {
                    val coalitionBonus = if (PartiesRepository.isPlayerInCoalition && PartiesRepository.coalitionSeats >= 226) 16f else -10f
                    val fearLevel = PartiesRepository.getAverageRadaFear()
                    // Испуганные посадками депутаты боятся голосовать против
                    val fearBonus = fearLevel * 0.25f

                    val passChance = if (bill.isMartialLawToggle) 88f
                    else (52f + coalitionBonus + fearBonus + (s.playerTrust - s.playerDistrust) * 0.25f).coerceIn(18f, 96f)

                    if (Random.nextFloat() * 100f < passChance) {
                        if (bill.isMartialLawToggle) {
                            iterator.remove()
                            s.isAtWar = bill.targetMartialLawState
                            if (s.isAtWar) {
                                s.addLog("⚔️ РАДА ЗАТВЕРДИЛА ВОЄННИЙ СТАН (289 голосів «ЗА»)! Вибори заморожено до кінця війни.")
                            } else {
                                var lostCells = 0
                                for (y in 14..84) for (x in 27..116) if (s.ownerGrid[y * s.mapW + x] == 2.toByte()) lostCells++
                                if (lostCells < 25) {
                                    s.fxReservesBln += 25.0
                                    s.treasuryBln += 150.0
                                    s.addLog("🕊 ПЕРЕМОГА ТА МИР! Рада скасувала Воєнний стан, ворог платить репарації (+$25B ЗВР)!")
                                } else {
                                    s.addLog("🕊 Рада скасувала Воєнний стан: підписано важке перемир'я, вибори розморожено.")
                                }
                            }
                        } else {
                            bill.stage = BillStage.AWAITING_PRESIDENT
                            bill.daysLeft = 3 + Random.nextInt(3)
                            val activeVoters = PartiesRepository.activeDeputies
                                .filter { !it.isStrippedOfMandate && !it.isJailed() && it.isCoalition }
                                .shuffled()
                                .take(3)
                                .joinToString(", ") { it.name }
                            val fearNote = if (fearLevel >= 20) " (налякані посадками депутати одностайно тиснули «ЗА»)" else ""
                            val votersNote = if (activeVoters.isNotEmpty()) " Зокрема голосували: $activeVoters." else ""
                            s.addLog("✍️ ПРИЙНЯТО РАДОЮ: «${bill.title}»$fearNote передано на підпис Президенту (очікування: ${bill.daysLeft} дн.).$votersNote")
                        }
                    } else {
                        iterator.remove()
                        s.playerTrust = max(0f, s.playerTrust - 2.0f)
                        s.addLog("❌ ПРОВАЛЕНО У РАДІ: Не вистачило голосів за «${bill.title}».")
                    }
                }
BillStage.AWAITING_PRESIDENT -> {
val vetoReason = checkPresidentVeto(s, bill)
if (vetoReason != null) {
bill.stage = BillStage.VETOED
bill.vetoReason = vetoReason
s.addLog("🚫 ВЕТО ПРЕЗИДЕНТА на «${bill.title}»: $vetoReason (можна подолати 300 голосами у вкладці «Рада»).")
} else {
iterator.remove()
applyEnactedLaw(s, bill)
s.addLog("✅ ПІДПИСАНО ПРЕЗИДЕНТОМ: Закон «${bill.title}» офіційно набув чинності!")
}
}
BillStage.VETOED -> {}
}
}
queue.addAll(toAddAfter)
}
private fun checkPresidentVeto(s: GameState, bill: ActiveLegislation): String? {
if (bill.author.startsWith("Президент")) return null
val pres = s.currentPresident
if (bill.budgetCategory == 1 && bill.deltaPercent > 15f && (pres.authoritarianism >= 60 || s.corruption >= 55f)) {
return "Президент заблокував посилення антикорупційних органів під приводом «недосконалості процедури»."
}
if (bill.budgetCategory == 0 && bill.deltaPercent < -15f && pres.authoritarianism >= 55) {
return "Президент наклав вето на скорочення фінансування силового блоку."
}
if (bill.budgetCategory == 0 && bill.deltaPercent > 20f && pres.proRussiaVector >= 35) {
return "Проросійський президент заветував посилення оборони."
}
if (bill.budgetCategory == 3 && bill.deltaPercent > 25f && s.treasuryBln < 25.0) {
return "Президент заветував закон через критичний дефіцит держбюджету."
}
return null
}
private fun applyEnactedLaw(s: GameState, bill: ActiveLegislation) {
if (bill.budgetItemId >= 0 && bill.budgetItemId < s.budgetItems.size) {
val item = s.budgetItems[bill.budgetItemId]
val deltaPercent = bill.deltaPercent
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
3 -> {
s.ideologyScore -= 2
s.presidentHatred = (s.presidentHatred - deltaPercent * 0.22f).coerceIn(0f, 100f)
s.treasuryBln -= deltaPercent * 0.28
if (deltaPercent >= 15f) PoliticsEngine.pendingPopulismInflation += (deltaPercent * 0.12f)
}
4 -> { s.treasuryBln += deltaPercent * 0.10 }
}
when (bill.framingType) {
0 -> s.playerTrust = min(100f, s.playerTrust + 2.0f)
1 -> {
val effectiveGain = (5.5f * (1f - PoliticsEngine.populismFatigue / 100f)).coerceAtLeast(0.5f)
s.playerTrust = min(100f, s.playerTrust + effectiveGain)
val party = PartiesRepository.getPlayerParty()
party.rating = min(85f, party.rating + effectiveGain * 0.45f)
PartiesRepository.recalculateSeats(s.year)
PoliticsEngine.populismFatigue = min(100f, PoliticsEngine.populismFatigue + 16f)
PoliticsEngine.pendingPopulismInflation += 3.2f
DiplomacyAndSave.imfConditionActive = true
if (deltaPercent < 0) s.playerDistrust = min(100f, s.playerDistrust + 6.5f)
}
2 -> s.playerDistrust = min(100f, s.playerDistrust + 5.5f)
3 -> if (!s.isAtWar) s.playerDistrust = min(100f, s.playerDistrust + 4.0f)
}
} else if (bill.budgetCategory in 0..4) {
s.budgetItems.filter { it.category == bill.budgetCategory }.forEach {
it.allocation = (it.allocation + bill.deltaPercent).coerceIn(10f, 300f)
}
if (bill.budgetCategory == 1 && bill.deltaPercent > 0) {
s.corruption = max(5f, s.corruption - 3.0f)
}
s.presidentHatred = (s.presidentHatred + bill.hatredImpact).coerceIn(0f, 100f)
s.inflationRate = max(1f, s.inflationRate + bill.inflationImpact)
s.playerTrust = (s.playerTrust + bill.trustImpact).coerceIn(0f, 100f)
}
}
}
