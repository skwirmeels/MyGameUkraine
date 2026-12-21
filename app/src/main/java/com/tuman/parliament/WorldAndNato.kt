package com.tuman.parliament

import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

data class ForeignCountry(
    val id: String,
    val name: String,
    val flag: String,
    var leader: String,
    var regime: String,
    var gdpBln: Double,
    var gdpGrowthPct: Double,
    var inflationPct: Float,
    var armyPower: Int,
    var isNato: Boolean,
    var relationToUkraine: Int, // -100..+100
    var loanFromUkraineBln: Double = 0.0,
    var isAtWarWithUkraine: Boolean = false
)

data class MilitaryItem(
    val id: String,
    val name: String,
    val sellerCountryId: String,
    val sellerLabel: String,
    val currency: String, // "USD" или "EUR"
    val basePriceBln: Double,
    val minYear: Int,
    val isAirDefense: Boolean,
    val powerBonus: Float,
    var stockCount: Int = 0
)

object WorldRepository {
    val countries = mutableListOf<ForeignCountry>()
    val marketItems = mutableListOf<MilitaryItem>()

    var ukraineInNato: Boolean = false
    var goldPriceUsd: Double = 285.0  // Цена золота за унцию ($), растёт с 2000 года
    var rubPerUah: Float = 5.30f      // Сколько рублей дают за 1 грн (рубль постоянно падает -> число растёт)
    var rubPerUsd: Float = 28.5f      // Курс рубля к доллару (постоянно слабеет)

    fun reset() {
        ukraineInNato = false
        goldPriceUsd = 285.0
        rubPerUah = 5.30f
        rubPerUsd = 28.5f

        countries.clear()
        countries.addAll(listOf(
            ForeignCountry("usa", "США", "🇺🇸", "Білл Клінтон", "Президентська республіка", 10250.0, 3.8, 2.8f, 100, true, 65),
            ForeignCountry("germany", "Німеччина", "🇩🇪", "Герхард Шредер", "Парламентська республіка", 1950.0, 2.9, 1.9f, 72, true, 60),
            ForeignCountry("uk", "Велика Британія", "🇬🇧", "Тоні Блер", "Конституційна монархія", 1660.0, 3.4, 2.1f, 78, true, 68),
            ForeignCountry("france", "Франція", "🇫🇷", "Жак Ширак", "Змішана республіка", 1360.0, 3.1, 1.8f, 76, true, 58),
            ForeignCountry("poland", "Польща", "🇵🇱", "Олександр Квасневський", "Парламентська республіка", 172.0, 4.2, 6.5f, 58, true, 78),
            ForeignCountry("romania", "Румунія", "🇷🇴", "Йон Ілієску", "Змішана республіка", 42.0, 2.5, 18.0f, 44, false, 52),
            ForeignCountry("baltics", "Країни Балтії", "🇱🇹", "Валдас Адамкус", "Парламентські республіки", 34.0, 4.5, 4.1f, 35, false, 85),
            ForeignCountry("hungary", "Угорщина", "🇭🇺", "Віктор Орбан", "Парламентська республіка", 48.0, 3.9, 8.2f, 36, true, 40),
            ForeignCountry("turkey", "Туреччина", "🇹🇷", "Бюлент Еджевіт", "Президентська республіка", 273.0, 3.5, 35.0f, 74, true, 62),
            ForeignCountry("moldova", "Молдова", "🇲🇩", "Петру Лучинський", "Парламентська республіка", 1.4, 2.1, 16.0f, 18, false, 70),
            ForeignCountry("georgia", "Грузія", "🇬🇪", "Едуард Шеварднадзе", "Президентська республіка", 3.1, 1.9, 6.0f, 24, false, 75),
            ForeignCountry("belarus", "Білорусь", "🇧🇾", "Олександр Лукашенко", "Авторитарна республіка", 12.7, 2.0, 45.0f, 42, false, 20),
            ForeignCountry("russia", "РФ", "🇷🇺", "Володимир Путін", "Авторитарна федерація", 260.0, -1.8, 19.5f, 88, false, -25)
        ))

        marketItems.clear()
        marketItems.addAll(listOf(
            MilitaryItem("patriot", "ЗРК Patriot PAC-3 (ППО/ПРО)", "usa", "🇺🇸 США (USD)", "USD", 2.2, 2014, true, 2.4f),
            MilitaryItem("nasams", "ЗРК NASAMS (ППО середньої дальності)", "usa", "🇺🇸 США (USD)", "USD", 1.3, 2014, true, 1.7f),
            MilitaryItem("himars", "РСЗВ HIMARS + ракети ATACMS", "usa", "🇺🇸 США (USD)", "USD", 1.5, 2014, false, 1.9f),
            MilitaryItem("f16", "Ескадрилья винищувачів F-16", "usa", "🇺🇸 США (USD)", "USD", 2.8, 2016, false, 2.2f),

            MilitaryItem("irist", "ЗРК IRIS-T SLM (Німеччина)", "germany", "🇩🇪 Німеччина (EUR)", "EUR", 1.4, 2014, true, 1.8f),
            MilitaryItem("leopard2", "Бригада танків Leopard 2A6", "germany", "🇩🇪 Німеччина (EUR)", "EUR", 1.6, 2005, false, 1.6f),
            MilitaryItem("gepard", "ЗСУ Gepard (зенітні установки проти БПЛА)", "germany", "🇩🇪 Німеччина (EUR)", "EUR", 0.7, 2014, true, 1.3f),

            MilitaryItem("sampt", "ЗРК SAMP/T (Франція/Італія)", "france", "🇫🇷 Франція (EUR)", "EUR", 1.9, 2014, true, 2.1f),
            MilitaryItem("scalp", "Крилаті ракети Storm Shadow / SCALP", "uk", "🇬🇧 Британія/Франція (EUR)", "EUR", 1.4, 2015, false, 1.8f),

            MilitaryItem("bayraktar", "Ударні БПЛА Bayraktar TB2", "turkey", "🇹🇷 Туреччина (USD)", "USD", 0.6, 2014, false, 1.2f),
            MilitaryItem("krab", "Дивізіон САУ AHS Krab (Польща)", "poland", "🇵🇱 Польща (EUR)", "EUR", 0.9, 2012, false, 1.4f)
        ))
    }

    fun isUsaToughEra(year: Int): Boolean = year in 2018..2028

    fun getEffectiveItemPrice(s: GameState, item: MilitaryItem): Double {
        var mult = 1.0
        // В 2018-2028 гг. США ухудшают отношения (-10%) и поднимают цены на +15%
        if (item.sellerCountryId == "usa" && isUsaToughEra(s.year)) {
            mult *= 1.15
        }
        val seller = countries.firstOrNull { it.id == item.sellerCountryId }
        if (seller != null && seller.relationToUkraine < 20) {
            mult *= 1.20
        }
        return (item.basePriceBln * mult * 10.0).toInt() / 10.0
    }

    fun buyMilitaryItem(s: GameState, item: MilitaryItem): String {
        if (s.isImprisoned) return "Ви у в'язниці!"
        if (s.year < item.minYear) return "Цей вид озброєння з'явиться лише у ${item.minYear} році!"
        if (s.currentPresident.proRussiaVector >= 35) {
            return "❌ Захід заблокував продаж зброї через проросійського президента!"
        }
        val seller = countries.firstOrNull { it.id == item.sellerCountryId }
        if (seller != null && seller.isAtWarWithUkraine) {
            return "❌ Країна ${seller.name} воює проти України (стаття 5 НАТО)!"
        }

        val price = getEffectiveItemPrice(s, item)
        // Евро дороже доллара (~1.08), поэтому списываем эквивалент из валютных ЗВР
        val fxCostUsd = if (item.currency == "EUR") price * 1.08 else price
        if (s.fxReservesBln < fxCostUsd) {
            return "Недостатньо валюти у ЗВР (потрібно $price млрд ${item.currency})!"
        }

        s.fxReservesBln -= fxCostUsd
        item.stockCount++
        if (seller != null) {
            seller.relationToUkraine = min(100, seller.relationToUkraine + 2)
        }

        val hint = if (item.isAirDefense) " (натисніть на область на карті, щоб розгорнути ППО!)" else " (посилило армію!)"
        val msg = "🛡 КУПЛЕНО за $price млрд ${item.currency}: ${item.name}$hint"
        s.addLog(msg)
        return msg
    }

    fun getAvailableAirDefenseStock(): Int =
        marketItems.filter { it.isAirDefense }.sumOf { it.stockCount }

    fun consumeOneAirDefenseUnit(): MilitaryItem? {
        val item = marketItems.filter { it.isAirDefense && it.stockCount > 0 }
            .maxByOrNull { it.powerBonus } ?: return null
        item.stockCount--
        return item
    }

    fun getTotalGroundWeaponsBonus(): Float =
        marketItems.filter { !it.isAirDefense }.sumOf { (it.stockCount * it.powerBonus * 0.06).toDouble() }.toFloat()

    fun giveLoanToCountry(s: GameState, target: ForeignCountry, amountBln: Double = 5.0): String {
        if (s.isImprisoned) return "Ви у в'язниці!"
        if (target.id == "russia" || target.isAtWarWithUkraine) return "Неможливо кредитувати ворожу державу!"
        if (s.treasuryBln < amountBln + 5.0) return "Недостатньо вільних коштів у казні для кредитування!"

        s.treasuryBln -= amountBln
        target.loanFromUkraineBln += amountBln * 1.18 // Под 18% годовых
        target.gdpBln += amountBln * 0.8
        target.relationToUkraine = min(100, target.relationToUkraine + 14)

        val msg = "🏦 ВИДАНО КРЕДИТ: Україна надала ${target.flag} ${target.name} кредит $amountBln млрд грн під 18% (відносини +14)!"
        s.addLog(msg)
        return msg
    }

    fun applyForNato(s: GameState): String {
        if (s.isImprisoned) return "Ви у в'язниці!"
        if (ukraineInNato) return "Україна вже є повноправним членом Альянсу НАТО!"
        if (s.currentPresident.proRussiaVector >= 25) {
            return "❌ Вступ до НАТО неможливий: чинний президент має проросійський вектор!"
        }
        if (s.isAtWar) {
            return "❌ Статут НАТО не дозволяє прийняти країну під час активних бойових дій на її території!"
        }
        val nabuPower = s.budgetItems.allocation
        val defensePower = s.budgetItems.allocation
        if (s.corruption > 35f || nabuPower < 115f || defensePower < 120f) {
            return "❌ НАТО вимагає: корупція <35% (зараз ${s.corruption.toInt()}%), НАБУ >115% та Міноборони >120%!"
        }

        ukraineInNato = true
        s.playerTrust = min(100f, s.playerTrust + 12f)
        s.fxReservesBln += 15.0
        countries.filter { it.isNato }.forEach { it.relationToUkraine = min(100, it.relationToUkraine + 15) }

        val msg = "🌐 ІСТОРИЧНА ПОДІЯ: УКРАЇНА ВСТУПИЛА В НАТО! Активовано колективний захист (Стаття 5)!"
        s.addLog(msg)
        return msg
    }

    fun triggerNatoArticle5AgainstUkraine(s: GameState, attackedCountryName: String) {
        val natoMembers = countries.filter { it.isNato && !it.isAtWarWithUkraine }
        if (natoMembers.isEmpty()) return

        s.isAtWar = true
        ukraineInNato = false
        natoMembers.forEach {
            it.isAtWarWithUkraine = true
            it.relationToUkraine = -100
        }
        s.addLog("🚨 СТАТТЯ 5 НАТО ПРОТИ УКРАЇНИ! Через захоплення території ($attackedCountryName) увесь блок НАТО (${natoMembers.size} країн) оголосив війну Україні! Західні кредити й постачання заблоковано.")
    }

    fun tickWorldMonthly(s: GameState) {
        if (countries.isEmpty()) reset()

        // 1. Рост золота (XAU) и постоянное обесценивание рубля РФ (RUB)
goldPriceUsd = (goldPriceUsd * (1.003 + Random.nextDouble() * 0.012)).coerceIn(250.0, 4500.0)
val is2018to2028 = isUsaToughEra(s.year)
// Рубль всегда падает (курс RUB/USD и RUB/UAH растёт), в 2018-2028 падает медленнее
val rubDevalFactor = if (is2018to2028) (1.002f + Random.nextFloat() * 0.006f)
else (1.012f + Random.nextFloat() * 0.025f)
rubPerUsd = (rubPerUsd * rubDevalFactor).coerceIn(25.0f, 9999.0f)
rubPerUah = (rubPerUsd / max(2.0f, s.usdRate)).coerceIn(1.5f, 500.0f)
// Вход Румынии и Балтии в НАТО в 2004 году
if (s.year >= 2004) {
countries.find { it.id == "romania" }?.isNato = true
countries.find { it.id == "baltics" }?.isNato = true
}
// Особый период 2018-2028 для США и РФ
if (s.year == 2018 && s.month == 1) {
countries.find { it.id == "usa" }?.let {
it.relationToUkraine = max(-100, it.relationToUkraine - 10)
}
s.addLog("🇺🇸 ГЕОПОЛІТИКА 2018–2028: Відносини зі США погіршились (-10%), ціни на закупівлю зброї США +15%, експортні ціни -15%.")
}
// 2. Автономная симуляция экономик всех стран
for (c in countries) {
if (c.id == "russia") {
// Для РФ 2018-2028 — единственное время, когда экономика около нуля, а иначе постоянно минусовая
c.gdpGrowthPct = if (is2018to2028) {
(-0.4 + Random.nextDouble() * 0.9) // около 0% (-0.4% .. +0.5%)
} else {
(-3.8 + Random.nextDouble() * 2.5) // постоянно минусовая (-3.8% .. -1.3%)
}
c.inflationPct = if (is2018to2028) (6.5f + Random.nextFloat() * 3f) else (14.0f + Random.nextFloat() * 9f)
c.gdpBln = max(80.0, c.gdpBln * (1.0 + c.gdpGrowthPct / 1200.0))
} else {
val baseGrowth = if (c.isNato) 2.3 else 1.8
c.gdpGrowthPct = baseGrowth + (Random.nextDouble() * 1.6 - 0.6)
c.inflationPct = (2.2f + Random.nextFloat() * 3.5f)
c.gdpBln *= (1.0 + c.gdpGrowthPct / 1200.0)
}
// Погашение кредитов, выданных Украиной
if (c.loanFromUkraineBln > 0.05) {
val monthlyRepay = min(c.loanFromUkraineBln, 0.45)
c.loanFromUkraineBln -= monthlyRepay
s.treasuryBln += monthlyRepay
}
}
}
}
