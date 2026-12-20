package com.tuman.parliament

import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

object WarAndWeather {
    fun toggleWarPeace(s: GameState) {
        s.isAtWar = !s.isAtWar
        if (s.isAtWar) {
            s.addLog("Введено воєнний стан! Вибори заморожено до кінця війни.")
        } else {
            var lostCells = 0
            for (y in 22..82) for (x in 40..108) if (s.ownerGrid[y * s.mapW + x] == 2.toByte()) lostCells++
            if (lostCells < 25) {
                s.fxReservesBln += 25.0
                s.treasuryBln += 150.0
                s.addLog("ПЕРЕМОГА ТА МИР! Кордони 1991 року відновлено: ворог платить репарації (+$25 млрд ЗВР)!")
            } else {
                s.addLog("Важке перемир'я! Воєнний стан знято, вибори розморожено.")
            }
        }
    }

    fun tickDay(s: GameState) {
        if (s.year == 2000 && s.month == 1 && s.day == 1) {
            CrisesAndSwamp.reset()
            EndgameAndStats.reset()
        }

        PartiesRepository.tickPartyDynamics(s)
        OligarchsRepository.tickOligarchs(s)
        CrisesAndSwamp.tickCrises(s)

        s.day++
        if (s.day > 30) {
            s.day = 1; s.month++
            if (s.month > 12) { s.month = 1; s.year++ }
            EconomyEngine.processMonthly(s)

            // Обслуживание кредита
            if (DiplomacyAndSave.totalDebtBln > 0.0) {
                val payment = min(DiplomacyAndSave.totalDebtBln, 2.5)
                s.treasuryBln -= payment
                DiplomacyAndSave.totalDebtBln -= payment * 0.8
            }

            // Демография и смертность населения (от войны, радиации, смога и медицины)
            val medPower = s.budgetItems[30].allocation
            var mortalityFactor = 0.0
            if (s.isAtWar) mortalityFactor += 0.06
            if (s.radiationLevel > 30f || s.pollutionLevel > 65f) mortalityFactor += 0.04
            if (medPower < 85f) mortalityFactor += 0.03
            if (medPower > 130f && !s.isAtWar) mortalityFactor -= 0.04

            s.populationMln = (s.populationMln - mortalityFactor).coerceIn(15.0, 65.0)
            if (s.radiationLevel > 35f || s.pollutionLevel > 65f) {
                s.presidentHatred = min(100f, s.presidentHatred + 1.0f)
            }
        }

        // Если герой сидит в тюрьме при жёстком автократе — риск гибели в застенках с передачей дела преемнику
        if (s.isImprisoned) {
            s.prisonDaysLeft--
            if (s.currentPresident.authoritarianism >= 75 && Random.nextFloat() < 0.0015f) {
                s.isImprisoned = false
                s.prisonDaysLeft = 0
                EndgameAndStats.successorsCount++
                s.playerTrust = 50f
                s.playerDistrust = 15f
                s.addLog("🕯 ТРАГЕДІЯ В ТЮРМІ: Герой загинув у катівнях режиму, але справу продовжує ваш політичний наступник (#${EndgameAndStats.successorsCount})!")
            } else if (s.prisonDaysLeft <= 0) {
                s.isImprisoned = false
                s.addLog("Термін ув'язнення закінчився — ви вийшли на волю.")
            }
        }

        val defenseAvg = s.budgetItems.filter { it.category == 0 }.map { it.allocation }.average().toFloat()
        val nabuAvg = s.budgetItems.filter { it.category == 1 }.map { it.allocation }.average().toFloat()
        val propAvg = s.budgetItems.filter { it.category == 2 }.map { it.allocation }.average().toFloat()
        val socAvg = s.budgetItems.filter { it.category == 3 }.map { it.allocation }.average().toFloat()

        // 1. Враг всегда тратит 3% ВСЕХ расходов на пропаганду против игрока
        if (Random.nextFloat() < 0.25f) {
            s.playerDistrust = min(100f, s.playerDistrust + 0.12f * (3.0f / max(20f, propAvg * 0.5f)))
            val proRus = s.candidates.filter { it.proRussiaVector >= 35 }
            if (proRus.isNotEmpty()) {
                val target = proRus.random()
                target.popularity += 0.45f * max(0.1f, (130f - nabuAvg * 0.4f - propAvg * 0.4f) / 100f)
                PoliticsEngine.normalizePopularity(s)
            }
        }

        // 2. Угроза сдачи страны при пророссийском президенте (игра НЕ обрывается принудительно!)
        if (s.currentPresident.proRussiaVector >= 35) {
            val speedSurrender = (s.currentPresident.proRussiaVector / 100f) * 0.5f * (1.3f - (nabuAvg / 150f).coerceIn(0.2f, 1.0f))
            val prevCap = s.capitulationProgress
            s.capitulationProgress = (s.capitulationProgress + speedSurrender).coerceIn(0f, 100f)
            if (prevCap < 100f && s.capitulationProgress >= 100f) {
                for (i in s.ownerGrid.indices) if (s.ownerGrid[i] == 1.toByte()) s.ownerGrid[i] = 2
                s.isInRada = false
                s.playerProfession = 4
                s.addLog("⚠️ КАПІТУЛЯЦІЯ РЕЖИМУ: ${s.currentPresident.name} здав державу! Ви перейшли у підпілля для підготовки визвольного Майдану (або можете самі завершити гру кнопкою «🏁»).")
            }
        } else {
            s.capitulationProgress = max(0f, s.capitulationProgress - 0.5f)
        }

        // 3. Исторические развилки 2014 и 2022 годов
        if (s.year == 2014 && s.month == 2 && !s.event2014Triggered) {
            s.event2014Triggered = true
            if (s.currentPresident.id == "yanukovych" && (s.corruption > 45f || defenseAvg < 115f)) {
                s.presidentHatred = 95f
                for (y in 74..82) for (x in 78..92) if (s.ownerGrid[y * s.mapW + x] == 1.toByte()) s.ownerGrid[y * s.mapW + x] = 2
                for (y in 52..68) for (x in 98..108) if (s.ownerGrid[y * s.mapW + x] == 1.toByte()) s.ownerGrid[y * s.mapW + x] = 2
                s.addLog("КРИЗА 2014: Революція та гібридна окупація Криму й частини Донбасу (без великої війни)!")
            } else {
                s.addLog("2014 рік: Завдяки сильним інститутам країна уникнула окупації Криму та Донбасу!")
            }
        }

        if (s.year == 2022 && s.month == 2 && !s.event2022Triggered) {
            s.event2022Triggered = true
            if (defenseAvg < 135f || s.currentPresident.proRussiaVector >= 35) {
                s.isAtWar = true
                s.addLog("2022 РІК: Повномасштабне вторгнення! Воєнний стан, вибори заморожено.")
            } else {
                s.addLog("2022 рік: Потужна армія та ПВО стримали агресора — великої війни не сталося!")
            }
        }

        // 4. Погода
        if (Random.nextFloat() < 0.03f) {
            when (s.month) {
                in 6..8 -> {
                    s.weatherStatus = "Спека та степові пожежі!"
                    s.treasuryBln -= 3.0; s.presidentHatred = min(100f, s.presidentHatred + 1.5f)
                    s.addLog("ПОГОДА: Пожежі від літньої спеки — компенсація громадянам (-3 млрд).")
                }
                in 4..5, in 9..10 -> {
                    s.weatherStatus = "Сильна гроза та буревій!"
                    s.treasuryBln -= 1.5
                    s.addLog("ПОГОДА: Гроза пошкодила ЛЕП (-1.5 млрд на ремонт).")
                }
                else -> { s.weatherStatus = "Сильні зимові морози!"; s.treasuryBln -= 2.0 }
            }
        } else if (Random.nextFloat() < 0.1f) {
            s.weatherStatus = "Ясно / Спокійно"
        }

        // 5. Обновление показателей
        s.corruption = (s.corruption + 0.035f * s.currentPresident.corruptionMod - (nabuAvg - 100f) * 0.002f).coerceIn(5f, 95f)
        s.propagandaPower = (propAvg * 0.55f).coerceIn(5f, 100f)
        val hatredDelta = (s.corruption - 42f) * 0.004f - (s.propagandaPower - 45f) * 0.004f - (socAvg - 100f) * 0.002f +
                (if (s.inflationRate > 25f) 0.04f else 0f) + (if (s.isAtWar) 0.04f else -0.02f)
        s.presidentHatred = (s.presidentHatred + hatredDelta).coerceIn(0f, 100f)

        if (s.inflationRate > 22f || s.presidentHatred > 50f || s.isAtWar) {
            s.apoliticalRate = max(5f, s.apoliticalRate - 0.08f)
        } else {
            s.apoliticalRate = min(80f, s.apoliticalRate + 0.05f)
        }

        PoliticsEngine.updateRegimeName(s)

        var sabotageCount = 0
        if (s.presidentHatred > 58f && s.propagandaPower < 60f && Random.nextFloat() < 0.04f) {
            val idx = Random.nextInt(25, 78) * s.mapW + Random.nextInt(42, 95)
            if (s.ownerGrid[idx] == 1.toByte()) s.sabotageGrid[idx] = 1
        }
        for (b in s.sabotageGrid) if (b == 1.toByte()) sabotageCount++

        if (s.isAtWar) simulateFrontline(s, defenseAvg, sabotageCount)

        if (s.isInRada && s.activeExternalBill == null && Random.nextFloat() < 0.06f) {
            s.activeExternalBill = PoliticsEngine.generateExternalBill()
        }

        if (s.presidentHatred >= 99.5f) {
            s.addLog("РЕВОЛЮЦІЯ! Ненависть досягла 100% — президента ${s.currentPresident.name} повалено!")
            s.presidentHatred = 25f; s.capitulationProgress = 0f; s.isImprisoned = false
            EndgameAndStats.presidentsServedCount++
            PoliticsEngine.electNewPresident(s)
        }

        if (!s.isAtWar) {
            s.daysUntilPresElection--
            if (s.daysUntilPresElection <= 0) {
                s.daysUntilPresElection = 365 * 5
                EndgameAndStats.presidentsServedCount++
                PoliticsEngine.electNewPresident(s)
            }
            s.daysUntilRadaElection--
            if (s.daysUntilRadaElection <= 0) {
                s.daysUntilRadaElection = 365 * 5
                PoliticsEngine.runRadaElection(s)
            }
        }
    }

    private fun simulateFrontline(s: GameState, defenseAvg: Float, sabotageCount: Int) {
        val uavBonus = s.industries[0].count * 0.08f
        val milBonus = s.industries[1].count * 0.08f
        val playerPower = (defenseAvg / 100f + uavBonus + milBonus) * s.currentPresident.frontMod *
                (1f - s.corruption / 160f) * (1f - min(0.6f, sabotageCount * 0.05f))
        val enemyPower = 0.90f

        repeat(20) {
val x = Random.nextInt(40, s.mapW - 2)
val y = Random.nextInt(22, 82)
val idx = y * s.mapW + x
val owner = s.ownerGrid[idx]
if (owner == 1.toByte() || owner == 2.toByte()) {
val nIdx = (y + Random.nextInt(-1, 2)) * s.mapW + (x + Random.nextInt(-1, 2))
val neighbor = s.ownerGrid[nIdx]
if (owner == 1.toByte() && neighbor == 2.toByte() && Random.nextFloat() * (playerPower + enemyPower) < playerPower * 0.55f) {
s.ownerGrid[nIdx] = 1
} else if (owner == 2.toByte() && neighbor == 1.toByte() && Random.nextFloat() * (playerPower + enemyPower) < enemyPower * 0.52f) {
s.ownerGrid[nIdx] = 2
}
}
}
}
}
