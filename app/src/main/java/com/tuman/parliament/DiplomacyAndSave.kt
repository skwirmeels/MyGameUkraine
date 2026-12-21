package com.tuman.parliament

import android.content.Context
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

object DiplomacyAndSave {
    var totalDebtBln: Double = 0.0
    var imfConditionActive: Boolean = false

    fun resetState() {
        totalDebtBln = 0.0
        imfConditionActive = false
    }

    fun takeDevelopmentLoan(s: GameState): String {
        if (s.isImprisoned) return "Ви у в'язниці!"
        if (totalDebtBln > 250.0) return "Кредитний ліміт вичерпано — спочатку погасіть частину боргу!"
        s.treasuryBln += 30.0
        totalDebtBln += 33.0
        val msg = "Отримано цільовий кредит 30 млрд грн на розвиток (без політичних умов)."
        s.addLog(msg)
        return msg
    }

    fun takeLargeImfTranche(s: GameState): String {
        if (s.isImprisoned) return "Ви у в'язниці!"
        val nabuPower = s.budgetItems[10].allocation
        if (imfConditionActive && nabuPower < 115f) {
            return "❌ МВФ заморозив транш! Спочатку підніміть бюджет НАБУ вище 115%."
        }
        s.fxReservesBln += 25.0
        s.usdRate = max(2.0f, s.usdRate * 0.90f)
        s.eurRate = max(2.0f, s.eurRate * 0.90f)
        imfConditionActive = true
        val msg = "💶 Отримано великий транш €25 млрд у ЗВР! МВФ вимагає тримати НАБУ >115%."
        s.addLog(msg)
        return msg
    }

    fun requestLendLease(s: GameState): String {
        if (!s.isAtWar) return "Ленд-ліз доступний лише під час війни!"
        if (s.currentPresident.proRussiaVector >= 35) return "Захід відмовив у зброї через проросійського президента!"
        s.budgetItems[0].allocation = min(300f, s.budgetItems[0].allocation + 15f)
        s.budgetItems[2].allocation = min(300f, s.budgetItems[2].allocation + 20f)
        val msg = "🚀 США та ЄС передали пакет озброєння та БПЛА для фронту!"
        s.addLog(msg)
        return msg
    }

    fun initiateImpeachment(s: GameState): String {
        if (!s.isInRada || s.isImprisoned) return "Імпічмент може оголосити лише чинний депутат у Раді!"
        val party = PartiesRepository.getPlayerParty()
        val passChance = (s.presidentHatred - 45f) * 1.3f + (party.seats / 12f) + (s.playerTrust - s.playerDistrust) * 0.2f

        if (Random.nextFloat() * 100f < passChance.coerceIn(5f, 90f)) {
            val oldPres = s.currentPresident.name
            s.presidentHatred = 25f
            s.capitulationProgress = 0f
            s.playerTrust = min(100f, s.playerTrust + 10f)
            s.addLog("🏛 ІМПІЧМЕНТ! Верховна Рада усунула президента $oldPres від влади!")
            PoliticsEngine.electNewPresident(s)
            return "ІМПІЧМЕНТ УСПІШНИЙ! Президента $oldPres знято!"
        } else {
            s.playerTrust = max(0f, s.playerTrust - 4f)
            val msg = "Голосів за імпічмент не вистачило."
            s.addLog(msg)
            return msg
        }
    }

    fun saveGame(ctx: Context, s: GameState): String {
        val prefs = ctx.getSharedPreferences("Rada1991Save", Context.MODE_PRIVATE).edit()
        prefs.putBoolean("has_save", true)
        prefs.putInt("day", s.day); prefs.putInt("month", s.month); prefs.putInt("year", s.year)
        prefs.putInt("presTimer", s.daysUntilPresElection)
        prefs.putInt("radaTimer", s.daysUntilRadaElection)
        prefs.putInt("exchangeTimer", s.daysUntilExchangeUpdate)
        prefs.putBoolean("isAtWar", s.isAtWar)
        prefs.putBoolean("isInRada", s.isInRada)
        prefs.putBoolean("isImprisoned", s.isImprisoned)
        prefs.putInt("prisonDays", s.prisonDaysLeft)
        prefs.putInt("prof", s.playerProfession)
        prefs.putFloat("pop", s.populationMln.toFloat())
        prefs.putFloat("inf", s.inflationRate)
        prefs.putFloat("usd", s.usdRate); prefs.putFloat("eur", s.eurRate)
        prefs.putFloat("fx", s.fxReservesBln.toFloat())
        prefs.putFloat("treasury", s.treasuryBln.toFloat())
        prefs.putFloat("shadow", s.personalShadowMoney.toFloat())
        prefs.putFloat("corr", s.corruption)
        prefs.putFloat("hatred", s.presidentHatred)
        prefs.putFloat("trust", s.playerTrust)
        prefs.putFloat("distrust", s.playerDistrust)
        prefs.putFloat("apolitical", s.apoliticalRate)
        prefs.putFloat("pollution", s.pollutionLevel)
        prefs.putFloat("radiation", s.radiationLevel)
        prefs.putFloat("capProg", s.capitulationProgress)
        prefs.putBoolean("ev2014", s.event2014Triggered)
        prefs.putBoolean("ev2022", s.event2022Triggered)
        prefs.putFloat("debt", totalDebtBln.toFloat())
        prefs.putBoolean("imfCond", imfConditionActive)
        prefs.putString("presId", s.currentPresident.id)
        prefs.putFloat("crudeOilStock", EnergyAndHousingEngine.crudeOilStockMlnBarrels.toFloat())
        prefs.putFloat("gasolineStock", EnergyAndHousingEngine.gasolineStockMlnBarrels.toFloat())
        prefs.putFloat("dieselStock", EnergyAndHousingEngine.dieselStockMlnBarrels.toFloat())
        prefs.putFloat("gasStock", EnergyAndHousingEngine.gasStockBcm.toFloat())
        prefs.putFloat("housingPrice", EnergyAndHousingEngine.housingPriceIndex.toFloat())
        prefs.putBoolean("refineCrude", EnergyAndHousingEngine.refineCrudeOil)
        prefs.putString("energyRegions", EnergyAndHousingEngine.serializeRegions(s))
        prefs.putString("energyConstructions", EnergyAndHousingEngine.serializeConstructions())

        // Сохраняем 50 статей бюджета, 8 предприятий, кандидатов, партии и олигархов
        prefs.putString("budgets", s.budgetItems.joinToString(",") { it.allocation.toString() })
        prefs.putString("industries", s.industries.joinToString(",") { it.count.toString() })
        prefs.putString("candPops", s.candidates.joinToString(";") { "${it.id}:${it.popularity}" })

        prefs.putString("partyId", PartiesRepository.playerPartyId)
        prefs.putInt("loyaltyDays", PartiesRepository.loyaltyDays)
        prefs.putString("partiesData", PartiesRepository.allParties.joinToString(";") {
            "${it.id}:${it.rating}:${it.seats}:${it.courseChanged}"
        })

        prefs.putString("oligarchsData", OligarchsRepository.clans.joinToString(";") {
            "${it.id}:${it.wealthBln}:${it.loyaltyToPlayer}:${it.isJailed}"
        })

        prefs.putString("grid", String(s.ownerGrid, Charsets.ISO_8859_1))
        prefs.apply()
        return "💾 Гру повністю збережено (${s.day}.${s.month}.${s.year})!"
    }

    fun loadGame(ctx: Context, s: GameState): String {
        val prefs = ctx.getSharedPreferences("Rada1991Save", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("has_save", false)) return "Збережень поки немає!"

        s.reset()
        s.day = prefs.getInt("day", 1); s.month = prefs.getInt("month", 1); s.year = prefs.getInt("year", 2000)
        s.daysUntilPresElection = prefs.getInt("presTimer", 365 * 5)
        s.daysUntilRadaElection = prefs.getInt("radaTimer", 365 * 5)
        s.daysUntilExchangeUpdate = prefs.getInt("exchangeTimer", 7).coerceIn(1, 7)
        s.isAtWar = prefs.getBoolean("isAtWar", false)
        s.isInRada = prefs.getBoolean("isInRada", true)
        s.isImprisoned = prefs.getBoolean("isImprisoned", false)
        s.prisonDaysLeft = prefs.getInt("prisonDays", 0)
        s.playerProfession = prefs.getInt("prof", 0)
        s.populationMln = prefs.getFloat("pop", 43f).toDouble()
        s.inflationRate = prefs.getFloat("inf", 12.5f)
        s.usdRate = prefs.getFloat("usd", 5.45f); s.eurRate = prefs.getFloat("eur", 5.10f)
        s.fxReservesBln = prefs.getFloat("fx", 18f).toDouble()
        s.treasuryBln = prefs.getFloat("treasury", 120f).toDouble()
        s.personalShadowMoney = prefs.getFloat("shadow", 10f).toDouble()
        s.corruption = prefs.getFloat("corr", 44f)
        s.presidentHatred = prefs.getFloat("hatred", 28f)
        s.playerTrust = prefs.getFloat("trust", 55f)
        s.playerDistrust = prefs.getFloat("distrust", 15f)
        s.apoliticalRate = prefs.getFloat("apolitical", 62f)
        s.pollutionLevel = prefs.getFloat("pollution", 22f)
        s.radiationLevel = prefs.getFloat("radiation", 8f)
        s.capitulationProgress = prefs.getFloat("capProg", 0f)
        s.event2014Triggered = prefs.getBoolean("ev2014", false)
        s.event2022Triggered = prefs.getBoolean("ev2022", false)
        totalDebtBln = prefs.getFloat("debt", 0f).toDouble()
        imfConditionActive = prefs.getBoolean("imfCond", false)
        EnergyAndHousingEngine.restoreMarketState(
            s,
            prefs.getFloat("crudeOilStock", 0f).toDouble(),
            prefs.getFloat("gasolineStock", 0f).toDouble(),
            prefs.getFloat("dieselStock", 0f).toDouble(),
            prefs.getFloat("gasStock", 0f).toDouble(),
            prefs.getFloat("housingPrice", 100f).toDouble(),
            prefs.getBoolean("refineCrude", true),
            prefs.getString("energyRegions", null),
            prefs.getString("energyConstructions", null)
        )

        val pid = prefs.getString("presId", "kuchma") ?: "kuchma"
        s.currentPresident = s.candidates.find { it.id == pid } ?: s.currentPresident

        prefs.getString("budgets", null)?.split(",")?.forEachIndexed { idx, v ->
            if (idx < s.budgetItems.size) s.budgetItems[idx].allocation = v.toFloatOrNull() ?: 100f
        }
        prefs.getString("industries", null)?.split(",")?.forEachIndexed { idx, v ->
            if (idx < s.industries.size) s.industries[idx].count = v.toIntOrNull() ?: 0
        }
        prefs.getString("candPops", null)?.split(";")?.forEach { entry ->
            val p = entry.split(":")
            if (p.size == 2) s.candidates.find { it.id == p[0] }?.popularity = p[1].toFloatOrNull() ?: 2f
        }

        PartiesRepository.playerPartyId = prefs.getString("partyId", "independent") ?: "independent"
        PartiesRepository.loyaltyDays = prefs.getInt("loyaltyDays", 0)
        prefs.getString("partiesData", null)?.split(";")?.forEach { entry ->
            val p = entry.split(":")
            if (p.size == 4) {
                PartiesRepository.allParties.find { it.id == p[0] }?.apply {
                    rating = p[1].toFloatOrNull() ?: rating
                    seats = p[2].toIntOrNull() ?: seats
                    courseChanged = p[3].toBooleanStrictOrNull() ?: false
                }
            }
        }

        prefs.getString("oligarchsData", null)?.split(";")?.forEach { entry ->
            val p = entry.split(":")
            if (p.size == 4) {
                OligarchsRepository.clans.find { it.id == p[0] }?.apply {
                    wealthBln = p[1].toDoubleOrNull() ?: wealthBln
                    loyaltyToPlayer = p[2].toIntOrNull() ?: loyaltyToPlayer
                    isJailed = p[3].toBooleanStrictOrNull() ?: false
                }
            }
        }

        val gridStr = prefs.getString("grid", null)
        if (gridStr != null && gridStr.length == s.ownerGrid.size) {
            val bytes = gridStr.toByteArray(Charsets.ISO_8859_1)
            System.arraycopy(bytes, 0, s.ownerGrid, 0, bytes.size)
        }
        s.addLog("📂 Завантажено збережену гру (${s.day}.${s.month}.${s.year})!")
        return "📂 Гру завантажено (${s.day}.${s.month}.${s.year})!"
    }
}
