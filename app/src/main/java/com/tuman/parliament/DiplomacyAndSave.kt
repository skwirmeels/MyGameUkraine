package com.tuman.parliament

import android.content.Context
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

object DiplomacyAndSave {
    var totalDebtBln: Double = 0.0
    var imfConditionActive: Boolean = false

    // 1. Целевой кредит на развитие (до 30 млрд грн) — БЕЗ политических условий, только на постройку
    fun takeDevelopmentLoan(s: GameState): String {
        if (s.isImprisoned) return "Ви у в'язниці!"
        if (totalDebtBln > 250.0) return "Кредитний ліміт вичерпано — спочатку погасіть частину боргу!"
        s.treasuryBln += 30.0
        totalDebtBln += 33.0 // +10% на обслуговування
        val msg = "Отримано цільовий кредит 30 млрд грн на будівництво та економіку (без політичних умов)."
        s.addLog(msg)
        return msg
    }

    // 2. Крупный транш МВФ / ЕС (€25 млрд в ЗВР) — С требованиями антикоррупции и реформ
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
        val msg = "💶 Отримано великий транш €25 млрд у ЗВР! Курс зміцнився, але МВФ вимагає тримати НАБУ >115%."
        s.addLog(msg)
        return msg
    }

    // Военный ленд-лиз от США и ЕС (усиливает фронт во время войны)
    fun requestLendLease(s: GameState): String {
        if (!s.isAtWar) return "Ленд-ліз доступний лише під час війни!"
        if (s.currentPresident.proRussiaVector >= 35) return "Захід відмовив у зброї через проросійського президента!"
        s.budgetItems[0].allocation = min(300f, s.budgetItems[0].allocation + 15f)
        s.budgetItems[2].allocation = min(300f, s.budgetItems[2].allocation + 20f)
        val msg = "🚀 США та ЄС передали пакет озброєння та БПЛА для фронту!"
        s.addLog(msg)
        return msg
    }

    // 3. Импичмент президента в Верховной Раде
    fun initiateImpeachment(s: GameState): String {
        if (!s.isInRada || s.isImprisoned) return "Імпічмент може оголосити лише чинний депутат у Раді!"
        val party = PartiesRepository.getPlayerParty()
        val passChance = (s.presidentHatred - 45f) * 1.3f + (party.seats / 12f) + (s.playerTrust - s.playerDistrust) * 0.2f

        if (Random.nextFloat() * 100f < passChance.coerceIn(5f, 90f)) {
            val oldPres = s.currentPresident.name
            s.presidentHatred = 25f
            s.capitulationProgress = 0f
            s.playerTrust = min(100f, s.playerTrust + 10f)
            s.addLog("🏛 ІМПІЧМЕНТ! Верховна Рада усунула президента $oldPres від влади! Дострокові вибори:")
            PoliticsEngine.electNewPresident(s)
            return "ІМПІЧМЕНТ УСПІШНИЙ! Президента $oldPres знято!"
        } else {
            s.playerTrust = max(0f, s.playerTrust - 4f)
            val msg = "Голосів за імпічмент не вистачило (потрібна більша ненависть до президента або сильніша фракція)."
            s.addLog(msg)
            return msg
        }
    }

    // 4. Сохранение партии в память телефона
    fun saveGame(ctx: Context, s: GameState): String {
        val prefs = ctx.getSharedPreferences("Rada1991Save", Context.MODE_PRIVATE).edit()
        prefs.putBoolean("has_save", true)
        prefs.putInt("day", s.day); prefs.putInt("month", s.month); prefs.putInt("year", s.year)
        prefs.putBoolean("isAtWar", s.isAtWar)
        prefs.putBoolean("isInRada", s.isInRada)
        prefs.putBoolean("isImprisoned", s.isImprisoned)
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
        prefs.putString("presId", s.currentPresident.id)
        prefs.putString("partyId", PartiesRepository.playerPartyId)
        prefs.putString("grid", String(s.ownerGrid, Charsets.ISO_8859_1))
        prefs.apply()
        return "💾 Гру збережено (${s.day}.${s.month}.${s.year})!"
    }

    // Загрузка партии из памяти телефона
    fun loadGame(ctx: Context, s: GameState): String {
        val prefs = ctx.getSharedPreferences("Rada1991Save", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("has_save", false)) return "Збережень поки немає!"
        s.day = prefs.getInt("day", 1); s.month = prefs.getInt("month", 1); s.year = prefs.getInt("year", 2000)
        s.isAtWar = prefs.getBoolean("isAtWar", false)
        s.isInRada = prefs.getBoolean("isInRada", true)
        s.isImprisoned = prefs.getBoolean("isImprisoned", false)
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
        val pid = prefs.getString("presId", "kuchma") ?: "kuchma"
        s.currentPresident = s.candidates.find { it.id == pid } ?: s.currentPresident
        PartiesRepository.playerPartyId = prefs.getString("partyId", "independent") ?: "independent"
        val gridStr = prefs.getString("grid", null)
        if (gridStr != null && gridStr.length == s.ownerGrid.size) {
            val bytes = gridStr.toByteArray(Charsets.ISO_8859_1)
            System.arraycopy(bytes, 0, s.ownerGrid, 0, bytes.size)
        }
        s.addLog("📂 Завантажено збережену гру (${s.day}.${s.month}.${s.year})!")
        return "📂 Гру завантажено (${s.day}.${s.month}.${s.year})!"
    }
}
