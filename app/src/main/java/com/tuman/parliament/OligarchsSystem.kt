package com.tuman.parliament

import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

data class OligarchClan(
    val id: String,
    val name: String,
    val sector: String,
    var wealthBln: Double,
    var loyaltyToPlayer: Int,
    var isJailed: Boolean = false
)

object OligarchsRepository {
    val clans = mutableListOf<OligarchClan>()

    fun initClans() {
        clans.clear()
        clans.addAll(listOf(
            OligarchClan("energy_metal", "Металургійний та енергетичний синдикат", "ТЕС, руда, металургія", 85.0, 20),
            OligarchClan("gas_chem", "Газово-хімічний картель", "Газові схеми та хімзаводи", 65.0, 15),
            OligarchClan("media_bank", "Медіа-банківська група", "Олігархічні телеканали та банки", 55.0, 25),
            OligarchClan("agro_land", "Агробарони та земельний клан", "Зерновий експорт та латифундії", 45.0, 20),
            OligarchClan("tender_road", "Будівельно-тендерний клан", "Держзакупівлі та дороги", 40.0, 30)
        ))
    }

    fun tickOligarchs(s: GameState) {
        if (clans.isEmpty()) initClans()
        val nabuPower = s.budgetItems[10].allocation
        val vaksPower = s.budgetItems[12].allocation

        clans.filter { !it.isJailed }.forEach { clan ->
            clan.wealthBln += 0.8 + (s.corruption / 50.0)
            if (clan.loyaltyToPlayer >= 60 && Random.nextFloat() < 0.12f) {
                val sponsorRub = 35.0
                CrisesAndSwamp.swampRubles += sponsorRub
                val party = PartiesRepository.getPlayerParty()
                party.rating = min(80f, party.rating + 0.6f)
                s.addLog("₽ СПОНСОРИ: «${clan.name}» занесли за вас +${sponsorRub.toInt()} млрд болотної валюти ₽ на піар партії!")
            }

            if (clan.loyaltyToPlayer >= 75 && nabuPower > 130f && vaksPower > 125f && Random.nextFloat() < 0.02f) {
                s.playerDistrust = min(100f, s.playerDistrust + 12f)
                s.addLog("⚖️ СКАНДАЛ НАБУ: Викрито ваші тіньові схеми з кланом «${clan.name}»! Недовіра +12%.")
            }
        }
    }

    fun takeBribe(s: GameState, clan: OligarchClan): String {
        if (s.isImprisoned) return "Ви у в'язниці!"
        if (clan.isJailed) return "Голова клану зараз за ґратами."

        val bribeRub = 100.0
        CrisesAndSwamp.swampRubles += bribeRub
        s.corruption = min(95f, s.corruption + 3.5f)
        s.playerDistrust = min(100f, s.playerDistrust + 2.5f)
        clan.loyaltyToPlayer = min(100, clan.loyaltyToPlayer + 25)
        clan.wealthBln += 5.0

        val msg = "Ви взяли хабар +${bribeRub.toInt()} млрд болотної валюти ₽ від «${clan.name}»!"
        s.addLog(msg)
        return msg
    }

    fun tryJailOligarch(s: GameState, clan: OligarchClan): String {
        if (s.isImprisoned) return "Ви самі за ґратами!"
        if (clan.isJailed) return "Цей олігарх уже сидить."

        val nabuPower = s.budgetItems[10].allocation
        val vaksPower = s.budgetItems[12].allocation
        clan.loyaltyToPlayer = max(0, clan.loyaltyToPlayer - 40)

        val pecherskBailChance = (85f - (vaksPower - 100f) * 0.45f - (nabuPower - 100f) * 0.3f).coerceIn(15f, 92f)

        if (clan.wealthBln >= 12.0 && Random.nextFloat() * 100f < pecherskBailChance) {
            clan.wealthBln -= 12.0
            s.playerTrust = min(100f, s.playerTrust + 2f)
            s.presidentHatred = min(100f, s.presidentHatred + 4f)
            val excuse = listOf(
                "у Печерському суді знайшлися «родичі», які закрили справу за болотну валюту ₽!",
                "друг олігарха вніс за нього заставу в Печерському суді — він на волі!",
                "Печерський суд відпустив підозрюваного під нічний домашній арешт!"
            ).random()
            val msg = "⚖️ ПЕЧЕРСЬКИЙ СУД: Спроба посадити «${clan.name}» зірвалась — $excuse"
            s.addLog(msg)
            return msg
        } else {
            clan.isJailed = true
            s.treasuryBln += 20.0
            s.corruption = max(5f, s.corruption - 5f)
            s.playerTrust = min(100f, s.playerTrust + 8f)
            val msg = "🔒 ПОСАДКА! ВАКС відправив главу «${clan.name}» за ґрати! Конфісковано +20 млрд грн у бюджет."
            s.addLog(msg)
            return msg
        }
    }

    fun bailPlayerViaPechersk(s: GameState): String {
        if (!s.isImprisoned) return "Ви не у в'язниці."
        if (CrisesAndSwamp.swampRubles < 150.0) return "Потрібно 150 млрд болотної валюти ₽ на відкуп у Печерському суді!"
        CrisesAndSwamp.swampRubles -= 150.0
        s.isImprisoned = false
        s.prisonDaysLeft = 0
        s.playerDistrust = min(100f, s.playerDistrust + 7f)
        val msg = "⚖️ ВИ НА ВОЛІ: За 150 млрд болотної валюти ₽ через знайомих у Печерському суді справу закрили!"
        s.addLog(msg)
        return msg
    }
}
