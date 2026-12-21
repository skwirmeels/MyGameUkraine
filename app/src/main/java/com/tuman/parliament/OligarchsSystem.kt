package com.tuman.parliament

import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

data class OligarchClan(
    val id: String,
    val name: String,
    val personName: String,
    val bioAndPolitics: String,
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
            OligarchClan(
                id = "akhmetov",
                name = "СКМ / Метінвест та ДТЕК",
                personName = "Рінат Ахметов",
                bioAndPolitics = "Найбагатший олігарх Донбасу (Донецьк). Контролює вугілля, руду, металургію, ТЕС та «Шахтар». Спонсор Партії регіонів у 2000-х, після 2014 — орієнтується на збереження активів та енергомонополію.",
                sector = "ТЕС, руда, металургія",
                wealthBln = 95.0,
                loyaltyToPlayer = 20
            ),
            OligarchClan(
                id = "kolomoisky",
                name = "Група «Приват» та 1+1 Медіа",
                personName = "Ігор Коломойський",
                bioAndPolitics = "Олігарх із Дніпра. Співвласник ПриватБанку, Укрнафти, феросплавних заводів та холдингу 1+1. Жорсткий прагматик, у 2014 фінансував добробати, але постійно воює з НБУ та МВФ.",
                sector = "Банки, нафта, медіа",
                wealthBln = 70.0,
                loyaltyToPlayer = 25
            ),
            OligarchClan(
                id = "firtash",
                name = "Group DF та РосУкрЕнерго",
                personName = "Дмитро Фірташ",
                bioAndPolitics = "Газовий і хімічний магнат (облгази, титан, азотні заводи) та телеканал «Інтер». Тісно пов'язаний із газовими схемами 2000-х та проросійським лобі.",
                sector = "Газові схеми та хімзаводи",
                wealthBln = 60.0,
                loyaltyToPlayer = 15
            ),
            OligarchClan(
                id = "pinchuk",
                name = "Інтерпайп та StarLightMedia",
                personName = "Віктор Пінчук",
                bioAndPolitics = "Зять Леоніда Кучми, власник трубних заводів «Інтерпайп» та найбільшого медіахолдингу (ICTV, СТБ, Новий канал). Просуває західний лобізм та «Український дім» у Давосі.",
                sector = "Трубна промисловість та ТБ",
                wealthBln = 55.0,
                loyaltyToPlayer = 30
            ),
            OligarchClan(
                id = "poroshenko_clan",
                name = "Укрпромінвест / Roshen",
                personName = "Петро Порошенко",
                bioAndPolitics = "Кондитерський магнат (Roshen), суднобудування, агробізнес та «5 канал». Поєднує великий бізнес із власною політичною кар'єрою та проєвропейським курсом.",
                sector = "Харчопром, автопром, медіа",
                wealthBln = 50.0,
                loyaltyToPlayer = 25
            ),
            OligarchClan(
                id = "novinsky",
                name = "Смарт-Холдинг",
                personName = "Вадим Новинський",
                bioAndPolitics = "Бізнес-партнер Ахметова по Метінвесту, власник суднобудівних заводів і газових родовищ. Головний спонсор УПЦ (МП) та проросійського крила в парламенті.",
                sector = "Металургія, газ, суднобудування",
                wealthBln = 42.0,
                loyaltyToPlayer = 10
            ),
            OligarchClan(
                id = "zhevago",
                name = "Ferrexpo та Фінанси і Кредит",
                personName = "Костянтин Жеваго",
                bioAndPolitics = "Власник Полтавського ГЗК (залізорудні окатиші), КрАЗу та фармацевтики. Багаторічний позафракційний мажоритарник із Полтавщини.",
                sector = "ГЗК, машинобудування, фарма",
                wealthBln = 38.0,
                loyaltyToPlayer = 20
            ),
            OligarchClan(
                id = "bakhmatyuk",
                name = "UkrLandFarming та Авангард",
                personName = "Олег Бахматюк",
                bioAndPolitics = "Агробарон із Прикарпаття, власник найбільшого земельного банку та яєчної монополії. Відомий гучними скандалами навколо рефінансування банків НБУ.",
                sector = "Агрохолдинги та земельні латифундії",
                wealthBln = 35.0,
                loyaltyToPlayer = 25
            )
        ))
    }

    fun getDynamicOligarchBribe(s: GameState, clan: OligarchClan): Double {
        val base = 25.0 + (clan.wealthBln * 0.45)
        return SwampBribes.getDynamicBribeCost(s, base)
    }

    fun getDynamicPecherskBail(s: GameState): Double {
        return SwampBribes.getDynamicBribeCost(s, 65.0)
    }

    fun tickOligarchs(s: GameState) {
        if (clans.isEmpty()) initClans()
        val nabuPower = s.budgetItems[10].allocation
        val vaksPower = s.budgetItems[12].allocation

        clans.filter { !it.isJailed }.forEach { clan ->
            val housingProjects = if (clan.id == "kolomoisky") {
                s.regions.filterNot { it.isOccupied }.sumOf { it.housingProjects }
            } else 0
            val housingMarketAdjustment = if (clan.id == "kolomoisky") {
                housingProjects * (EnergyAndHousingEngine.housingPriceIndex - 100.0) * 0.015
            } else 0.0
            clan.wealthBln = max(0.0, clan.wealthBln + 0.6 + (s.corruption / 60.0) + housingMarketAdjustment)
            if (clan.loyaltyToPlayer >= 60 && Random.nextFloat() < 0.10f) {
                val sponsorRub = SwampBribes.getDynamicBribeCost(s, 18.0)
                CrisesAndSwamp.swampRubles += sponsorRub
                val party = PartiesRepository.getPlayerParty()
                party.rating = min(80f, party.rating + 0.6f)
                s.addLog("₽ СПОНСОРИ: ${clan.personName} (${clan.name}) заніс за вас +${sponsorRub.toInt()} млрд ₽ на піар партії!")
            }

            if (clan.loyaltyToPlayer >= 75 && nabuPower > 130f && vaksPower > 125f && Random.nextFloat() < 0.02f) {
                s.playerDistrust = min(100f, s.playerDistrust + 12f)
                s.addLog("⚖️ СКАНДАЛ НАБУ: Журналісти викрили ваші таємні зустрічі з олігархом ${clan.personName}! Недовіра +12%.")
            }
        }
    }

    fun takeBribe(s: GameState, clan: OligarchClan): String {
        if (s.isImprisoned) return "Ви у в'язниці!"
        if (clan.isJailed) return "${clan.personName} зараз за ґратами."

        val bribeRub = getDynamicOligarchBribe(s, clan)
        CrisesAndSwamp.swampRubles += bribeRub
        s.corruption = min(95f, s.corruption + 3.5f)
        s.playerDistrust = min(100f, s.playerDistrust + 2.5f)
        clan.loyaltyToPlayer = min(100, clan.loyaltyToPlayer + 25)
        clan.wealthBln += 4.0

        val msg = "💰 Ви взяли хабар +${bribeRub.toInt()} млрд ₽ від олігарха ${clan.personName} (${clan.name})!"
        s.addLog(msg)
        return msg
    }

    fun tryJailOligarch(s: GameState, clan: OligarchClan): String {
        if (s.isImprisoned) return "Ви самі за ґратами!"
        if (clan.isJailed) return "${clan.personName} уже сидить."

        val nabuPower = s.budgetItems[10].allocation
        val vaksPower = s.budgetItems[12].allocation
        clan.loyaltyToPlayer = max(0, clan.loyaltyToPlayer - 40)

        val pecherskBailChance = (85f - (vaksPower - 100f) * 0.45f - (nabuPower - 100f) * 0.3f).coerceIn(15f, 92f)

        if (clan.wealthBln >= 12.0 && Random.nextFloat() * 100f < pecherskBailChance) {
            clan.wealthBln -= 12.0
            s.playerTrust = min(100f, s.playerTrust + 2f)
            s.presidentHatred = min(100f, s.presidentHatred + 4f)
            val excuse = listOf(
                "у Печерському суді знайшлися «родичі», які закрили справу проти ${clan.personName}!",
                "адвокати внесли заставу в Печерському суді — ${clan.personName} вийшов під електронний браслет!",
                "Печерський суд відпустив ${clan.personName} на поруки народних депутатів!"
            ).random()
            val msg = "⚖️ ПЕЧЕРСЬКИЙ СУД: Спроба посадити ${clan.personName} зірвалась — $excuse"
            s.addLog(msg)
            return msg
        } else {
            clan.isJailed = true
            s.treasuryBln += 20.0
            s.corruption = max(5f, s.corruption - 5f)
            s.playerTrust = min(100f, s.playerTrust + 8f)
            CrisesAndSwamp.arrestPerson(
                name = clan.personName,
                role = "Олігарх (${clan.name})",
                crime = "Незаконне збагачення, монополізм та розкрадання бюджету",
                days = 365,
                baseBail = 45.0,
                isPlayerAlly = false
            )
            val msg = "🔒 ПОСАДКА! ВАКС відправив олігарха ${clan.personName} за ґрати! Конфісковано +20 млрд грн у бюджет."
            s.addLog(msg)
            return msg
        }
    }

    fun bailPlayerViaPechersk(s: GameState): String {
        if (!s.isImprisoned) return "Ви не у в'язниці."
        val cost = getDynamicPecherskBail(s)
        if (CrisesAndSwamp.swampRubles < cost) {
            return "Потрібно ${cost.toInt()} млрд ₽ на відкуп у Печерському суді!"
        }
        CrisesAndSwamp.swampRubles -= cost
        s.isImprisoned = false
        s.prisonDaysLeft = 0
        CrisesAndSwamp.inmates.removeAll { it.name == "Ви (Гравець)" }
        s.playerDistrust = min(100f, s.playerDistrust + 7f)
        val msg = "⚖️ ВИ НА ВОЛІ: За ${cost.toInt()} млрд ₽ через знайомих у Печерському суді справу закрили!"
        s.addLog(msg)
        return msg
    }
}
