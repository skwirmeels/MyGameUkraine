package com.tuman.parliament

import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

object WarAndWeather {
    fun toggleWpackage com.tuman.parliament

import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

object WarAndWeather {
    fun toggleWarPeace(s: GameState) {
        LegislativePipeline.requestMartialLawVote(s)
    }

    fun tickDay(s: GameState) {
        if (s.year == 2000 && s.month == 1 && s.day == 1) {
            CrisesAndSwamp.reset()
            EndgameAndStats.reset()
            DemographicsAndLife.reset()
            EconomyEngine.resetConstructions()
            WorldRepository.reset()
            LegislativePipeline.reset()
            EventsRepository.reset()
            MayorCandidatesEngine.reset()
            PoliticsEngine.populismFatigue = 0f
            PoliticsEngine.pendingPopulismInflation = 0f
            PoliticsEngine.syncCandidatesForEra(s)
        }

        EconomyEngine.updateTechEras(s)
        EconomyEngine.tickConstructions(s)
        EnergyAndHousingEngine.tickConstructions(s)
        LegislativePipeline.tickLegislation(s)
        EventsRepository.tickEvents(s)
        PoliticsEngine.tickPopulismHangover(s)
        PartiesRepository.tickPartyDynamics(s)
        OligarchsRepository.tickOligarchs(s)
        CrisesAndSwamp.tickCrises(s)

        s.day++
        if (s.day > 30) {
            s.day = 1; s.month++
            if (s.month > 12) { s.month = 1; s.year++ }
            PoliticsEngine.syncCandidatesForEra(s)
            EconomyEngine.processMonthly(s)
            WorldRepository.tickWorldMonthly(s)
            DemographicsAndLife.processMonthlyDemographics(s)
            MayorCandidatesEngine.tickMonthlyRegionalPolitics(s)
            MediaPropagandaEngine.tickAutonomousMediaSpeeches(s)

            if (s.currentPresident.proRussiaVector < 15 && !s.isAtWar) {
                s.budgetItems[10].allocation = min(200f, s.budgetItems[10].allocation + 1.5f)
                s.budgetItems[0].allocation = min(200f, s.budgetItems[0].allocation + 1.5f)
                s.corruption = max(5f, s.corruption - 0.4f)
            }

            if (DiplomacyAndSave.totalDebtBln > 0.0) {
                val payment = min(DiplomacyAndSave.totalDebtBln, 2.5)
                s.treasuryBln -= payment
                DiplomacyAndSave.totalDebtBln -= payment * 0.8
            }

            if (s.radiationLevel > 35f || s.pollutionLevel > 65f) {
                s.presidentHatred = min(100f, s.presidentHatred + 1.0f)
            }
        }

        if (s.isImprisoned) {
            s.prisonDaysLeft--
            if (s.currentPresident.authoritarianism >= 75 && Random.nextFloat() < 0.0015f) {
                s.isImprisoned = false
                s.prisonDaysLeft = 0
                EndgameAndStats.successorsCount++
                s.playerTrust = 50f
                s.playerDistrust = 15f
                s.addLog("🕯 ТРАГЕДІЯ В ТЮРМІ: Герой загинув у катівнях, але справу продовжує наступник (#${EndgameAndStats.successorsCount})!")
            } else if (s.prisonDaysLeft <= 0) {
                s.isImprisoned = false
                s.addLog("Термін ув'язнення закінчився — ви вийшли на волю.")
            }
        }

        val defenseAvg = s.budgetItems.filter { it.category == 0 }.map { it.allocation }.average().toFloat()
        val nabuAvg = s.budgetItems.filter { it.category == 1 }.map { it.allocation }.average().toFloat()
        val propAvg = s.budgetItems.filter { it.category == 2 }.map { it.allocation }.average().toFloat()
        val socAvg = s.budgetItems.filter { it.category == 3 }.map { it.allocation }.average().toFloat()

        if (Random.nextFloat() < 0.15f) {
            s.playerDistrust = min(85f, s.playerDistrust + 0.06f * (3.0f / max(25f, propAvg * 0.5f)))
        }

        if (s.currentPresident.proRussiaVector >= 35) {
            val speedSurrender = (s.currentPresident.proRussiaVector / 100f) * 0.25f * (1.2f - (nabuAvg / 150f).coerceIn(0.2f, 1.0f))
            val prevCap = s.capitulationProgress
            s.capitulationProgress = (s.capitulationProgress + speedSurrender).coerceIn(0f, 100f)
            if (prevCap < 100f && s.capitulationProgress >= 100f) {
                for (i in s.ownerGrid.indices) if (s.ownerGrid[i] == 1.toByte()) s.ownerGrid[i] = 2
                s.isInRada = false
                s.playerProfession = 4
                s.addLog("⚠️ КАПІТУЛЯЦІЯ РЕЖИМУ: ${s.currentPresident.name} здав державу! Ви перейшли у підпілля для підготовки Майдану.")
            }
        } else {
            s.capitulationProgress = max(0f, s.capitulationProgress - 0.5f)
        }

        if (s.year == 2014 && s.month == 2 && !s.event2014Triggered) {
            s.event2014Triggered = true
            if (s.currentPresident.proRussiaVector >= 35) {
                s.addLog("2014 рік: Через проросійський курс президента РФ не вторгається, але корупція та залежність від Кремля зростають.")
            } else if (s.currentPresident.id == "yanukovych" && (s.corruption > 45f || defenseAvg < 115f)) {
                s.presidentHatred = 95f
                for (y in 72..84) for (x in 74..93) if (s.ownerGrid[y * s.mapW + x] == 1.toByte()) s.ownerGrid[y * s.mapW + x] = 2
                for (y in 47..64) for (x in 96..116) if (s.ownerGrid[y * s.mapW + x] == 1.toByte()) s.ownerGrid[y * s.mapW + x] = 2
                s.addLog("КРИЗА 2014: Революція та гібридна окупація Криму й частини Донбасу!")
            } else {
                s.addLog("2014 рік: Завдяки сильним інститутам країна уникнула окупації Криму та Донбасу!")
            }
        }

        if (s.year == 2022 && s.month == 2 && !s.event2022Triggered) {
            s.event2022Triggered = true
            if (s.currentPresident.proRussiaVector >= 35) {
                s.addLog("2022 рік: Проросійський президент утримав РФ від вторгнення, але країна застрягла в корупції (+20%) та поза НАТО.")
            } else if (defenseAvg < 135f) {
                s.isAtWar = true
                s.addLog("2022 РІК: Повномасштабне вторгнення! Воєнний стан, вибори заморожено.")
            } else {
                s.addLog("2022 рік: Потужна армія та ПВО стримали агресора — повномасштабної війни не сталося!")
            }
        }

        if (Random.nextFloat() < 0.025f) {
            when (s.month) {
                in 6..8 -> {
                    s.weatherStatus = "Спека та степові пожежі!"
                    s.treasuryBln -= 2.0; s.presidentHatred = min(100f, s.presidentHatred + 1.0f)
                    s.addLog("ПОГОДА: Пожежі від літньої спеки — компенсація громадянам (-2 млрд).")
                }
                in 4..5, in 9..10 -> {
                    s.weatherStatus = "Сильна гроза та буревій!"
                    s.treasuryBln -= 1.0
                    s.addLog("ПОГОДА: Гроза пошкодила ЛЕП (-1 млрд на ремонт).")
                }
                else -> { s.weatherStatus = "Сильні зимові морози!"; s.treasuryBln -= 1.5 }
            }
        } else if (Random.nextFloat() < 0.1f) {
            s.weatherStatus = "Ясно / Спокійно"
        }

        s.corruption = (s.corruption + 0.014f * s.currentPresident.corruptionMod - (nabuAvg - 100f) * 0.002f).coerceIn(5f, 92f)
        s.daysUntilExchangeUpdate--
        if (s.daysUntilExchangeUpdate <= 0) {
            EconomyEngine.updateExchangeRates(s)
            s.daysUntilExchangeUpdate = 7
        }
        s.propagandaPower = (propAvg * 0.55f).coerceIn(5f, 100f)
        val hatredDelta = (s.corruption - 45f) * 0.003f - (s.propagandaPower - 45f) * 0.004f - (socAvg - 100f) * 0.002f +
                (if (s.inflationRate > 25f) 0.03f else 0f) + (if (s.isAtWar) 0.04f else -0.02f)
        s.presidentHatred = (s.presidentHatred + hatredDelta).coerceIn(0f, 100f)

        if (s.inflationRate > 22f || s.presidentHatred > 50f || s.isAtWar) {
            s.apoliticalRate = max(5f, s.apoliticalRate - 0.06f)
        } else {
            s.apoliticalRate = min(80f, s.apoliticalRate + 0.04f)
        }

        PoliticsEngine.updateRegimeName(s)

        var sabotageCount = 0
        if (s.presidentHatred > 58f && s.propagandaPower < 60f && Random.nextFloat() < 0.03f) {
            val idx = Random.nextInt(18, 78) * s.mapW + Random.nextInt(30, 108)
            if (s.ownerGrid[idx] == 1.toByte()) s.sabotageGrid[idx] = 1
        }
        for (b in s.sabotageGrid) if (b == 1.toByte()) sabotageCount++

        if (s.isAtWar) simulateFrontline(s, defenseAvg, sabotageCount)

        if (s.isInRada && s.activeExternalBill == null && Random.nextFloat() < 0.06f) {
            s.activeExternalBill = PoliticsEngine.generateExternalBill(s)
        }

        if (s.presidentHatred >= 99.5f) {
            s.addLog("РЕВОЛЮЦІЯ! Ненависть досягла 100% — президента ${s.currentPresident.name} повалено!")
            s.presidentHatred = 22f; s.capitulationProgress = 0f; s.isImprisoned = false
            EndgameAndStats.presidentsServedCount++
            PoliticsEngine.electNewPresident(s, isRevolution = true)
        }

        if (!s.isAtWar) {
            s.daysUntilPresElection--
            if (s.daysUntilPresElection <= 0) {
                s.daysUntilPresElection = 360 * 5
                EndgameAndStats.presidentsServedCount++
                PoliticsEngine.electNewPresident(s, isRevolution = false)
            }
            s.daysUntilRadaElection--
            if (s.daysUntilRadaElection <= 0) {
                s.daysUntilRadaElection = 360 * 5
                PoliticsEngine.runRadaElection(s)
            }
        }

        RegionsRepository.syncRegionsWithGrid(s, applyCapturePenalties = true)
    }

    private fun simulateFrontline(s: GameState, defenseAvg: Float, sabotageCount: Int) {
        val uavPowerPerFactory = when {
            s.year < 2014 -> 0.04f
            s.year < 2022 -> 0.09f
            else -> 0.15f
        }
        val uavBonus = s.industries[0].count * uavPowerPerFactory
        val milBonus = s.industries[1].count * 0.08f
        val foreignWeaponsBonus = WorldRepository.getTotalGroundWeaponsBonus()
 = totalAaDivisions * 0.04f * aaTechMult
val natoSupportBonus = if (WorldRepository.ukraineInNato) 0.65f else 0f
val playerPower = (defenseAvg / 100f + uavBonus + milBonus + foreignWeaponsBonus + aaShieldBonus + natoSupportBonus) *
s.currentPresident.frontMod * (1f - s.corruption / 160f) * (1f - min(0.6f, sabotageCount * 0.05f))
val natoEnemyCount = WorldRepository.countries.count { it.isAtWarWithUkraine }
val enemyPower = 0.90f + (natoEnemyCount * 0.35f)
repeat(25) {
val x = Random.nextInt(27, s.mapW - 2)
val y = Random.nextInt(14, 86)
val idx = y * s.mapW + x
val owner = s.ownerGrid[idx]
if (owner == 1.toByte() || owner == 2.toByte()) {
val nIdx = (y + Random.nextInt(-1, 2)) * s.mapW + (x + Random.nextInt(-1, 2))
val neighbor = s.ownerGrid[nIdx]
if (owner == 1.toByte() && neighbor == 2.toByte() && Random.nextFloat() * (playerPower + enemyPower) < playerPower * 0.55f) {
s.ownerGrid[nIdx] = 1
} else if (owner == 2.toByte() && neighbor == 1.toByte()) {
val regId = s.regionGrid[nIdx].toInt()
val regAa = if (regId in 1..s.regions.size) s.regions[regId - 1].airDefenseBatteries else 0
val aaDeflect = (regAa * 0.08f * aaTechMult).coerceAtMost(0.65f)
if (Random.nextFloat() > aaDeflect && Random.nextFloat() * (playerPower + enemyPower) < enemyPower * 0.52f) {
s.ownerGrid[nIdx] = 2
}
}
}
}
}
}owerPerFactory
        val milBonus = s.industries[1].count * 0.08f
        val foreignWeaponsBonus = WorldRepository.getTotalGroundWeaponsBonus()
val (_, aaTechMult) = RegionsRepository.getAirDefenseTechEra(s.year)
val totalAaDivisions = s.regions.filter { !it.isOccupied }.sumOf { it.airDefenseBatteries }
val aaShieldBonus = totalAaDivisions * 0.04f * aaTechMult
val natoSupportBonus = if (WorldRepository.ukraineInNato) 0.65f else 0f
val playerPower = (defenseAvg / 100f + uavBonus + milBonus + foreignWeaponsBonus + aaShieldBonus + natoSupportBonus) *
s.currentPresident.frontMod * (1f - s.corruption / 160f) * (1f - min(0.6f, sabotageCount * 0.05f))
val natoEnemyCount = WorldRepository.countries.count { it.isAtWarWithUkraine }
val enemyPower = 0.90f + (natoEnemyCount * 0.35f)
repeat(25) {
val x = Random.nextInt(27, s.mapW - 2)
val y = Random.nextInt(14, 86)
val idx = y * s.mapW + x
val owner = s.ownerGrid[idx]
if (owner == 1.toByte() || owner == 2.toByte()) {
val nIdx = (y + Random.nextInt(-1, 2)) * s.mapW + (x + Random.nextInt(-1, 2))
val neighbor = s.ownerGrid[nIdx]
if (owner == 1.toByte() && neighbor == 2.toByte() && Random.nextFloat() * (playerPower + enemyPower) < playerPower * 0.55f) {
s.ownerGrid[nIdx] = 1
} else if (owner == 2.toByte() && neighbor == 1.toByte()) {
val regId = s.regionGrid[nIdx].toInt()
val regAa = if (regId in 1..s.regions.size) s.regions[regId - 1].airDefenseBatteries else 0
val aaDeflect = (regAa * 0.08f * aaTechMult).coerceAtMost(0.65f)
if (Random.nextFloat() > aaDeflect && Random.nextFloat() * (playerPower + enemyPower) < enemyPower * 0.52f) {
s.ownerGrid[nIdx] = 2
}
}
}
}
}
}
val (_, aaTechMult) = RegionsRepository.getAirDefenseTechEra(s.year)
val totalAaDivisions = s.regions.filter { !it.isOccupied }.sumOf { it.airDefenseBatteries }
val aaShieldBonus = totalAaDivisions * 0.04f * aaTechMult
val natoSupportBonus = if (WorldRepository.ukraineInNato) 0.65f else 0f
val playerPower = (defenseAvg / 100f + uavBonus + milBonus + foreignWeaponsBonus + aaShieldBonus + natoSupportBonus) *
s.currentPresident.frontMod * (1f - s.corruption / 160f) * (1f - min(0.6f, sabotageCount * 0.05f))
val natoEnemyCount = WorldRepository.countries.count { it.isAtWarWithUkraine }
val enemyPower = 0.90f + (natoEnemyCount * 0.35f)
repeat(25) {
val x = Random.nextInt(27, s.mapW - 2)
val y = Random.nextInt(14, 86)
val idx = y * s.mapW + x
val owner = s.ownerGrid[idx]
if (owner == 1.toByte() || owner == 2.toByte()) {
val nIdx = (y + Random.nextInt(-1, 2)) * s.mapW + (x + Random.nextInt(-1, 2))
val neighbor = s.ownerGrid[nIdx]
if (owner == 1.toByte() && neighbor == 2.toByte() && Random.nextFloat() * (playerPower + enemyPower) < playerPower * 0.55f) {
s.ownerGrid[nIdx] = 1
} else if (owner == 2.toByte() && neighbor == 1.toByte()) {
val regId = s.regionGrid[nIdx].toInt()
val regAa = if (regId in 1..s.regions.size) s.regions[regId - 1].airDefenseBatteries else 0
val aaDeflect = (regAa * 0.08f * aaTechMult).coerceAtMost(0.65f)
if (Random.nextFloat() > aaDeflect && Random.nextFloat() * (playerPower + enemyPower) < enemyPower * 0.52f) {
s.ownerGrid[nIdx] = 2
}
}
}
}
}
}
