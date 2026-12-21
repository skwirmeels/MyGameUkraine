package com.tuman.parliament

import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

data class MediaChannel(
    val id: Int,
    val name: String,
    val minYear: Int,
    val reachMult: Float,
    val costBln: Double,
    val baseCredibility: Float
)

enum class PropagandaNarrative(val title: String, val quoteTemplate: String) {
    PRO_RUSSIAN_TRAITOR(
        "🚨 «Агент Кремля! Він проросійський і продасть країну!»",
        "УВАГА! %s працює на Кремль і готує здачу національних інтересів — не голосуйте за нього!"
    ),
    THIEF_CORRUPT(
        "💰 «Увага! Це злодій і корупціонер, він краде ваші гроші!»",
        "УВАГА! %s — злодій і корупціонер, який розкрадає бюджет і ваші податки!"
    ),
    SAVIOR_PROMO(
        "🛡 «Міцний господарник! Захистить народ і підніме виплати!»",
        "%s — єдиний державник, здатний навести лад, захистити людей і підняти економіку!"
    )
}

object MediaPropagandaEngine {
    val channels = listOf(
        MediaChannel(1, "1. Національне ТБ (УТ-1 / Єдиний марафон)", 2000, 1.35f, 4.0, 0.65f),
        MediaChannel(2, "2. Олігархічні телеканали («1+1», «Інтер», «Україна»)", 2000, 1.50f, 6.0, 0.70f),
        MediaChannel(3, "3. Газети, листівки та білборди в областях", 2000, 0.85f, 2.0, 0.55f),
        MediaChannel(4, "4. Обласні ТРК та державне радіо", 2000, 0.90f, 2.5, 0.60f),
        MediaChannel(5, "5. Інтернет-ЗМІ та новинні портали («УП», «Цензор»)", 2005, 1.15f, 3.0, 0.75f),
        MediaChannel(6, "6. Соцмережі та ботоферми (Facebook / YouTube)", 2010, 1.25f, 3.5, 0.60f),
        MediaChannel(7, "7. Анонімні Telegram-канали та інсайди", 2016, 1.40f, 4.5, 0.58f),
        MediaChannel(8, "8. Лідери думок та політичні блогери", 2016, 1.10f, 3.0, 0.72f),
        MediaChannel(9, "9. TikTok та вірусні короткі відео", 2020, 1.45f, 3.5, 0.52f),
        MediaChannel(10, "10. Іномовлення та західні медіа (вплив на НАТО)", 2000, 1.00f, 5.0, 0.80f)
    )

    var lastStatementLog: String = "Ефір спокійний: гучних інформаційних атак поки немає."

    fun launchPlayerCampaignOnPresCandidate(
        s: GameState,
        channel: MediaChannel,
        target: Candidate,
        narrative: PropagandaNarrative
    ): String {
        if (s.isImprisoned) return "Ви у в'язниці!"
        if (s.year < channel.minYear) return "Цей канал з'явиться лише у ${channel.minYear} році!"
        if (s.treasuryBln < channel.costBln && s.personalShadowMoney < channel.costBln) {
            return "Недостатньо коштів (потрібно ${channel.costBln} млрд)!"
        }
        if (s.personalShadowMoney >= channel.costBln) s.personalShadowMoney -= channel.costBln
        else s.treasuryBln -= channel.costBln

        val speakerTrustMult = ((s.playerTrust - s.playerDistrust * 0.5f) / 60f).coerceIn(0.35f, 1.85f)
        val cleanTargetName = target.name.substringBefore(" / ")
        val isActuallyProRus = target.proRussiaVector >= 30
        val isActuallyCorrupt = target.corruptionMod >= 1.15f || target.id == "yanukovych" || target.id == "medvedchuk"

        var swing = 6.5f * channel.reachMult * channel.baseCredibility * speakerTrustMult

        when (narrative) {
            PropagandaNarrative.PRO_RUSSIAN_TRAITOR -> {
                swing *= if (isActuallyProRus) 1.45f else 0.65f
                target.popularity = max(0.5f, target.popularity - swing)
            }
            PropagandaNarrative.THIEF_CORRUPT -> {
                if (isActuallyCorrupt) {
                    swing *= 1.65f
                } else {
                    swing *= 0.60f
                    s.playerDistrust = min(95f, s.playerDistrust + 2.5f)
                }
                target.popularity = max(0.5f, target.popularity - swing)
            }
            PropagandaNarrative.SAVIOR_PROMO -> {
                target.popularity = min(85f, target.popularity + swing)
            }
        }

        if (channel.id == 10 && narrative == PropagandaNarrative.PRO_RUSSIAN_TRAITOR && isActuallyProRus) {
            WorldRepository.countries.filter { it.isNato }.forEach {
                it.relationToUkraine = min(100, it.relationToUkraine + 2)
            }
        }

        PoliticsEngine.normalizePopularity(s)
        val quote = String.format(narrative.quoteTemplate, cleanTargetName)
        lastStatementLog = "📺 [${channel.name}] Ви заявили: «$quote» (вплив: ${String.format("%.1f", swing)}%)"
        s.addLog(lastStatementLog)
        return lastStatementLog
    }

    fun launchPlayerCampaignOnMayor(
        s: GameState,
        channel: MediaChannel,
        reg: RegionInfo,
        target: MayorCandidate,
        narrative: PropagandaNarrative
    ): String {
        if (s.isImprisoned) return "Ви у в'язниці!"
        if (s.year < channel.minYear) return "Цей канал з'явиться лише у ${channel.minYear} році!"
        if (s.treasuryBln < channel.costBln && s.personalShadowMoney < channel.costBln) {
            return "Недостатньо коштів (потрібно ${channel.costBln} млрд)!"
        }
        if (s.personalShadowMoney >= channel.costBln) s.personalShadowMoney -= channel.costBln
        else s.treasuryBln -= channel.costBln

        val speakerTrustMult = ((s.playerTrust - s.playerDistrust * 0.5f) / 60f).coerceIn(0.35f, 1.85f)
        var swing = 9.0f * channel.reachMult * channel.baseCredibility * speakerTrustMult

        when (narrative) {
            PropagandaNarrative.PRO_RUSSIAN_TRAITOR -> {
                swing *= if (target.archetype == MayorArchetype.PRO_RUSSIAN) 1.6f else 0.6f
                target.rating = max(0.2f, target.rating - swing)
            }
            PropagandaNarrative.THIEF_CORRUPT -> {
                if (target.isSecretlyCorrupt) {
                    swing *= 1.85f
                } else {
                    swing *= 0.55f
                    s.playerDistrust = min(95f, s.playerDistrust + 2.0f)
                }
                target.rating = max(0.2f, target.rating - swing)
            }
            PropagandaNarrative.SAVIOR_PROMO -> {
                target.rating = min(75f, target.rating + swing)
            }
        }

        val quote = String.format(narrative.quoteTemplate, "${target.name} (${reg.name})")
        lastStatementLog = "📺 [${channel.name}] Заява по регіону: «$quote»"
        s.addLog(lastStatementLog)
        return lastStatementLog
    }

    fun tickAutonomousMediaSpeeches(s: GameState) {
        if (Random.nextFloat() > 0.45f) return

        val availableChannels = channels.filter { it.minYear <= s.year }
        val ch = availableChannels.random()

        if (Random.nextBoolean()) {
            val speakerReg = s.regions.filter { !it.isOccupied }.randomOrNull() ?: return
            val speakerTrust = (speakerReg.loyalty / 100f).coerceIn(0.25f, 1.35f)
            val speakerPool = MayorCandidatesEngine.ensurePoolForRegion(speakerReg, s)
            val mayorObj = speakerPool.firstOrNull { it.name == speakerReg.mayor }

            val isSpeakerProRus = mayorObj?.archetype == MayorArchetype.PRO_RUSSIAN
            val presClean = s.currentPresident.name.substringBefore(" / ")

            if (Random.nextFloat() < 0.55f) {
                if (speakerReg.loyalty < 45) {
                    val hit = 2.5f * speakerTrust * ch.baseCredibility
                    s.presidentHatred = min(100f, s.presidentHatred + hit)
                    lastStatementLog = "🎙 Мер ${speakerReg.mayor} (${speakerReg.name}, довіра ${speakerReg.loyalty}%) в ефірі ${ch.name}: «$presClean краде гроші громад, не вірте владі!»"
                    s.addLog(lastStatementLog)
                } else if (speakerReg.loyalty > 75) {
                    val heal = 2.0f * speakerTrust
                    s.presidentHatred = max(0f, s.presidentHatred - heal)
                    lastStatementLog = "🎙 Мер ${speakerReg.mayor} (${speakerReg.name}, довіра ${speakerReg.loyalty}%) підтримав курс Президента в ефірі ${ch.name}."
                    s.addLog(lastStatementLog)
                }
            } else {
                val targetReg = s.regions.filter { !it.isOccupied && it.id != speakerReg.id }.randomOrNull() ?: return
                val targetLeader = MayorCandidatesEngine.getNextMayorLeader(targetReg, s)
                val attackText = if (isSpeakerProRus) {
                    "«Увага! ${targetLeader.name} — злодій і корупціонер, він розкрадає ваші гроші!»"
                } else {
                    "«Увага! ${targetLeader.name} — проросійський колаборант, не голосуйте за нього!»"
                }
                val dmg = 5.5f * speakerTrust * ch.baseCredibility
                targetLeader.rating = max(0.3f, targetLeader.rating - dmg)
                lastStatementLog = "🎙 Мер ${speakerReg.mayor} (довіра ${speakerReg.loyalty}%): $attackText"
                s.addLog(lastStatementLog)
            }
        } else {
            val party = PartiesRepository.parties.filter { it.seats > 0 }.randomOrNull() ?: return
            val deputyTrust = (party.seats / 120f).coerceIn(0.3f, 1.6f)
            val targetCand = s.candidates.filter { it.popularity > 2f }.randomOrNull() ?: return
            val targetClean = targetCand.name.substringBefore(" / ")

            val isProRusSpeaker = party.id == "opzzh" || party.id == "pr" || party.id == "kpu"
            val msg = if (isProRusSpeaker) {
                "🏛 Депутат від «${party.shortName}» (вплив ${party.seats} мандатів) у ${ch.name}: «Увага! $targetClean — злодій і корупціонер, він обкрадає народ!»"
            } else {
                "🏛 Депутат від «${party.shortName}» (вплив ${party.seats} мандатів) у ${ch.name}: «Увага! $targetClean — проросійський агент, він продасть країну!»"
            }
            targetCand.popularity = max(0.5f, targetCand.popularity - 3.5f * deputyTrust * ch.baseCredibility)
            PoliticsEngine.normalizePopularity(s)
            lastStatementLog = msg
            s.addLog(msg)
        }
    }

    data class RegimeChangeCheck(
        val canChange: Boolean,
val citizenTrustOk: Boolean,
val mayorsTrustOk: Boolean,
val radaVotesOk: Boolean,
val repressiveBudgetOk: Boolean,
val avgMayorLoyalty: Int,
val loyalRadaSeats: Int,
val repressiveSharePct: Float
)
fun evaluatePresidentRegimeChange(s: GameState): RegimeChangeCheck {
val citizenTrustOk = s.presidentHatred < 22f
val controlled = s.regions.filter { !it.isOccupied }
val avgMayorLoyalty = if (controlled.isNotEmpty()) controlled.map { it.loyalty }.average().toInt() else 50
val mayorsTrustOk = avgMayorLoyalty >= 72
val loyalSeats = PartiesRepository.parties.sumOf { p ->
val aligned = (p.id == "sluga" || p.id == "pr" || p.id == "opzzh" || p.id == "es" || p.id == "batkivshchyna")
if (aligned) p.seats else p.seats / 3
}
val radaVotesOk = loyalSeats >= 260
val totalAlloc = s.budgetItems.sumOf { it.allocation.toDouble() }.toFloat().coerceAtLeast(1f)
val repressiveAlloc = s.budgetItems.filter { it.category == 1 }.sumOf { it.allocation.toDouble() }.toFloat()
val repressiveSharePct = (repressiveAlloc / totalAlloc) * 100f
val repressiveBudgetOk = repressiveSharePct >= 40.0f
val canAll = citizenTrustOk && mayorsTrustOk && radaVotesOk && repressiveBudgetOk
return RegimeChangeCheck(
canChange = canAll,
citizenTrustOk = citizenTrustOk,
mayorsTrustOk = mayorsTrustOk,
radaVotesOk = radaVotesOk,
repressiveBudgetOk = repressiveBudgetOk,
avgMayorLoyalty = avgMayorLoyalty,
loyalRadaSeats = loyalSeats,
repressiveSharePct = repressiveSharePct
)
}
fun attemptPresidentRegimeChange(s: GameState): String {
val check = evaluatePresidentRegimeChange(s)
val presClean = s.currentPresident.name.substringBefore(" / ")
if (!check.canChange) {
s.presidentHatred = min(100f, s.presidentHatred + 18f)
val failMsg = "❌ СПРОБА УЗУРПАЦІЇ ПРОВАЛИЛАСЯ! $presClean не виконав умови зміни строю (потрібні: довіра громадян, мери >=72%, Рада >=260 і >=40% бюджету на репресивний апарат). Ненависть +18%!"
s.addLog(failMsg)
return failMsg
}
s.currentPresident = s.currentPresident.copy(authoritarianism = 92)
s.daysUntilPresElection = 360 * 15
s.regimeName = "Жорстка президентська автократія (узурпація)"
val okMsg = "👑 ЗМІНА ДЕРЖАВНОГО СТРОЮ! Спираючись на довіру громадян, мерів (${check.avgMayorLoyalty}%), Раду (${check.loyalRadaSeats} гол.) та 40%+ бюджету на силовий апарат, $presClean встановив автократію!"
s.addLog(okMsg)
return okMsg
}
}
