package com.tuman.parliament

import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

data class RegionInfo(
    val id: Int,
    val name: String,
    var mayor: String,
    val mayorHistory: List<Triple<Int, String, String>>,
    val populationMln: Double,
    val monthlyIncomeBln: Double,
    val monthlyExpenseBln: Double,
    val normX: Float,
    val normY: Float,
    val extraSeeds: List<Pair<Float, Float>> = emptyList(),
    var loyalty: Int = 50,
    var airDefenseBatteries: Int = 0,
    var isOccupied: Boolean = false,
    var isMayorArrested: Boolean = false,
    var totalCells: Int = 0,
    var occupiedCells: Int = 0,
    var oilReservesMlnBarrels: Double = 0.0,
    var gasReservesBcm: Double = 0.0,
    var offshoreOilReservesMlnBarrels: Double = 0.0,
    var offshoreGasReservesBcm: Double = 0.0,
    var oilWells: Int = 0,
    var gasWells: Int = 0,
    var offshoreOilPlatforms: Int = 0,
    var offshoreGasPlatforms: Int = 0,
    var refineryCount: Int = 0,
    var housingUnitsMln: Double = 0.0,
    var housingProjects: Int = 0
)

object RegionsRepository {
    fun getAirDefenseTechEra(year: Int): Pair<String, Float> = when {
        year < 2014 -> "С-300ПС / Бук-М1 (радянські, стаціонарні)" to 0.6f
        year < 2022 -> "Модернізовані С-300ПТ + РЛС (епоха БПЛА)" to 1.0f
        year < 2024 -> "Patriot PAC-3 / IRIS-T / NASAMS / Gepard" to 1.8f
        else -> "Лазерні турелі, ІІ-перехоплювачі та ПРО" to 2.5f
    }

    fun deployAirDefenseToRegion(s: GameState, reg: RegionInfo): String {
        if (s.isImprisoned) return "Ви у в'язниці!"
        if (reg.isOccupied) return "Неможливо ставити ППО в окупованій області!"
        if (s.year < 2014) {
            return "⏳ Ручне розгортання мобільних дивізіонів ППО відкриється у 2014 році!"
        }

        val stockUnit = WorldRepository.consumeOneAirDefenseUnit()
        if (stockUnit != null) {
            reg.airDefenseBatteries++
            val (eraName, _) = getAirDefenseTechEra(s.year)
            val msg = "🛡️ ППО РОЗГОРНУТО (${reg.name}): Встановлено ${stockUnit.name} [$eraName]. Дивізіонів в області: ${reg.airDefenseBatteries}!"
            s.addLog(msg)
            return msg
        }

        val costUsd = 1.2
        if (s.fxReservesBln < costUsd) {
            return "На складі немає комплексів ППО! Купіть Patriot/IRIS-T/NASAMS у вікні «Світ та НАТО» або майте $1.2B у ЗВР."
        }
        s.fxReservesBln -= costUsd
        reg.airDefenseBatteries++
        val (eraName, mult) = getAirDefenseTechEra(s.year)
        val msg = "🛡️ ППО РОЗГОРНУТО (${reg.name}) за $${costUsd}B ЗВР: Потужність ${mult}x ($eraName). Всього в області: ${reg.airDefenseBatteries}."
        s.addLog(msg)
        return msg
    }

    fun createRegions(): MutableList<RegionInfo> = mutableListOf(
        RegionInfo(1, "Волинська обл.", "Антон Кривицький",
            listOf(
                Triple(2000, "Антон Кривицький", "Господарник старої школи, орієнтований на місцеві еліти та транскордонну торгівлю з Польщею."),
                Triple(2006, "Богдан Шиба", "Представник «Нашої України», прозахідний вектор, конфліктував із міськрадою."),
                Triple(2010, "Микола Романюк", "Колишній банкір («ПриватБанк»), поміркований центрист та господарник."),
                Triple(2020, "Ігор Поліщук", "Соратник групи «За майбутнє» (Палиця/Приват), ставка на інфраструктуру.")
            ), 1.02, 0.32, 0.28, 0.325f, 0.315f),

        RegionInfo(2, "Рівненська обл.", "Віктор Чайка",
            listOf(
                Triple(2000, "Віктор Чайка", "Багаторічний мер Рівного, балансував між Києвом та місцевими бізнес-групами."),
                Triple(2008, "Володимир Хомко", "Комунальник-господарник, тричі переобирався як безпартійний центрист."),
                Triple(2020, "Олександр Третяк", "Представник «Європейської Солідарності», прозахідний та консервативний курс.")
            ), 1.14, 0.35, 0.30, 0.375f, 0.315f),

        RegionInfo(3, "Житомирська обл.", "Георгій Буравков",
            listOf(
                Triple(2000, "Георгій Буравков", "Бізнесмен 90-х, орієнтувався на владу Кучми."),
                Triple(2006, "Віра Шелудченко", "Представниця «Нашої України», орієнтація на Помаранчевий табір."),
                Triple(2010, "Володимир Дебой", "Висуванець Партії регіонів, провладний курс часів Януковича."),
                Triple(2015, "Сергій Сухомлин", "Бізнесмен, проєвропейський курс, модернізація транспорту та тепломереж.")
            ), 1.18, 0.38, 0.34, 0.432f, 0.335f),

        RegionInfo(4, "Київська обл. + Київ", "Олександр Омельченко",
            listOf(
                Triple(2000, "Олександр Омельченко", "«Сан Санич» — будівельник, жорсткий господарник, підтримав Помаранчеву революцію у 2004."),
                Triple(2006, "Леонід Черновецький", "Банкір («Правекс»), король гречки та популізму («бабусі Черновецького»)."),
                Triple(2012, "Олександр Попов", "Призначений Януковичем голова КМДА, технократ із Полтавщини."),
                Triple(2014, "Віталій Кличко", "Чемпіон світу з боксу, лідер партії УДАР, проєвропейський мер Києва.")
            ), 4.75, 2.40, 1.85, 0.495f, 0.345f),

        RegionInfo(5, "Чернігівська обл.", "Віталій Косих",
            listOf(
                Triple(2000, "Віталій Косих", "Партійний функціонер 90-х, поміркований лівоцентрист."),
                Triple(2002, "Олександр Соколов", "Багаторічний мер, спирався на Соцпартію та Партію регіонів."),
                Triple(2015, "Владислав Атрошенко", "Впливовий агробізнесмен Чернігівщини, жорсткий регіональний лідер."),
                Triple(2023, "Олександр Ломако / ВГА", "Виконувач обов'язків мера у конфлікті з військовою адміністрацією.")
            ), 0.96, 0.30, 0.29, 0.548f, 0.295f),

        RegionInfo(6, "Сумська обл.", "Олександр Андронов",
            listOf(
                Triple(2000, "Олександр Андронов", "Місцевий керівник епохи Кучми."),
                Triple(2003, "Володимир Омельченко", "Ставленик губернатора Щербаня, був повалений студентською революцією на траві у 2004."),
                Triple(2006, "Геннадій Мінаєв", "Бізнесмен, висуванець «Нічного Дозору», запам'ятався епатажем і конфліктами з БЮТ."),
                Triple(2014, "Олександр Лисенко", "Представник «Батьківщини», у 2023 затриманий НАБУ на хабарі.")
            ), 1.04, 0.36, 0.33, 0.612f, 0.318f),

        RegionInfo(7, "Львівська обл.", "Василь Куйбіда",
            listOf(
                Triple(2000, "Василь Куйбіда", "Один із лідерів Народного Руху України, націонал-демократ."),
                Triple(2002, "Любомир Буняк", "Колишній керівник нафтопроводу «Дружба», технократ."),
                Triple(2006, "Андрій Садовий", "Засновник медіахолдингу «Люкс» та партії «Самопоміч», прозахідний мер-довгожитель.")
            ), 2.48, 0.95, 0.80, 0.305f, 0.388f),

        RegionInfo(8, "Тернопільська обл.", "Анатолій Кучеренко",
            listOf(
                Triple(2000, "Анатолій Кучеренко", "Господарник 90-х, орієнтувався на центр."),
                Triple(2006, "Роман Заставний", "Бізнесмен, орієнтація на «Нашу Україну»."),
                Triple(2010, "Сергій Надал", "Представник ВО «Свобода», правий націоналістичний курс.")
            ), 1.02, 0.30, 0.28, 0.355f, 0.402f),

        RegionInfo(9, "Хмельницька обл.", "Михайло Чекман",
            listOf(
                Triple(2000, "Михайло Чекман", "Популярний господарник 90-х, загинув у ДТП у 2002."),
                Triple(2006, "Сергій Мельник", "Фінансист, орієнтувався на БЮТ та місцеві еліти."),
                Triple(2015, "Олександр Симчишин", "Представник ВО «Свобода», проукраїнський активний мер.")
            ), 1.23, 0.38, 0.34, 0.398f, 0.402f),

        RegionInfo(10, "Вінницька обл.", "Дмитро Дворкіс",
            listOf(
                Triple(2000, "Дмитро Дворкіс", "Бізнесмен, підтримував партію «Громада» Лазаренка."),
                Triple(2002, "Олександр Домбровський", "Промисловець, згодом перейшов у команду Ющенка та Порошенка."),
                Triple(2006, "Володимир Гройсман", "Наймолодший мер обласного центру, перетворив Вінницю на вітрину реформ та пішов у прем'єри."),
                Triple(2014, "Сергій Моргунов", "Найближчий соратник Гройсмана, партія «Українська стратегія».")
            ), 1.51, 0.50, 0.44, 0.448f, 0.435f),

        RegionInfo(11, "Черкаська обл.", "Володимир Олійник",
            listOf(
                Triple(2000, "Володимир Олійник", "Починав як опозиціонер Кучмі, згодом перейшов у Партію регіонів."),
                Triple(2006, "Сергій Одарич", "Соратник Михайла Бродського, вів жорсткі війни з місцевими депутатами."),
                Triple(2015, "Анатолій Бондаренко", "Голова обласної «Батьківщини», під час COVID-19 відкрито сперечався з Офісом Президента.")
            ), 1.16, 0.42, 0.37, 0.518f, 0.415f),

        RegionInfo(12, "Полтавська обл.", "Анатолій Кукоба",
            listOf(
                Triple(2000, "Анатолій Кукоба", "Незмінний мер Полтави з 1990 року, «батько міста» старої формації."),
                Triple(2006, "Андрій Матковський", "Податківець, орієнтувався на БЮТ."),
                Triple(2010, "Олександр Мамай", "Популіст («Совість України» / «За майбутнє»), засуджений ВАКС у 2023."),
                Triple(2023, "Катерина Ямщикова", "Секретар міськради («Слуга народу»), ветеранка ЗСУ.")
            ), 1.35, 0.68, 0.52, 0.592f, 0.398f),

        RegionInfo(13, "Харківська обл.", "Михайло Пилипчук",
            listOf(
                Triple(2000, "Михайло Пилипчук", "Технократ, будівничий харківського метро."),
                Triple(2002, "Володимир Шумілкін", "Поміркований центрист, у 2004 підтримав Помаранчеву революцію."),
                Triple(2006, "Михайло Добкін", "Один із лідерів Партії регіонів, проросійська риторика та знаменитий передвиборчий ролик."),
                Triple(2010, "Геннадій Кернес", "Харизматичний та авторитарний господарник Харкова, «парк Горького та лавочки»."),
                Triple(2021, "Ігор Терехов", "Колишній заступник Кернеса, після 2022 перейшов на жорстку проукраїнську позицію.")
            ), 2.60, 1.15, 0.95, 0.675f, 0.415f),

        RegionInfo(14, "Закарпатська обл.", "Степан Сембер",
            listOf(
Triple(2000, "Степан Сембер", "Місцевий керівник епохи Кучми."),
Triple(2006, "Сергій Ратушняк", "Скандальний бізнесмен 90-х, конфліктував із кланом Балоги."),
Triple(2015, "Богдан Андріїв", "Бізнесмен, близький до партії «Відродження» та місцевих еліт.")
), 1.24, 0.34, 0.31, 0.272f, 0.448f),
RegionInfo(15, "Івано-Франківська обл.", "Зіновій Шкутяк",
listOf(
Triple(2000, "Зіновій Шкутяк", "Представник «Нашої України», прозахідний вектор."),
Triple(2006, "Віктор Анушкевичус", "Бізнесмен, орієнтований на правий центр."),
Triple(2015, "Руслан Марцінків", "Представник ВО «Свобода», націоналістичний та господарський курс.")
), 1.35, 0.40, 0.36, 0.320f, 0.448f),
RegionInfo(16, "Чернівецька обл.", "Микола Федорук",
listOf(
Triple(2000, "Микола Федорук", "Мер Чернівців з 1994 по 2011, підтримував Батьківщину та Народний Фронт."),
Triple(2014, "Олексій Каспрук", "Син першого мера, проєвропейський курс."),
Triple(2020, "Роман Клічук", "Місцевий бізнесмен («Єдина Альтернатива»), ставка на підприємців.")
), 0.89, 0.26, 0.25, 0.375f, 0.468f),
RegionInfo(17, "Кіровоградська обл.", "Олександр Нікулін",
listOf(
Triple(2000, "Олександр Нікулін", "Представник старої номенклатури."),
Triple(2010, "Олександр Саінсус", "Директор заводу «Червона зірка», висуванець Партії регіонів."),
Triple(2015, "Андрій Райкович", "Власник м'ясокомбінату «Ятрань», проєвропейський господарник.")
), 0.90, 0.34, 0.31, 0.545f, 0.478f,
extraSeeds = listOf(0.515f to 0.475f)),
RegionInfo(18, "Дніпропетровська обл.", "Іван Куліченко",
listOf(
Triple(2000, "Іван Куліченко", "«Фонтанич» — очолював Дніпро 15 років, лавірував між усіма президентами."),
Triple(2015, "Борис Філатов", "Соратник Корбана та Коломойського у 2014, лідер партії «Пропозиція», жорсткий мер Дніпра.")
), 3.10, 1.55, 1.20, 0.625f, 0.482f),
RegionInfo(19, "Донецька обл.", "Володимир Рибак",
listOf(
Triple(2000, "Володимир Рибак", "Один із засновників Партії регіонів, близький до Ахметова та Януковича."),
Triple(2002, "Олександр Лук'янченко", "Незмінний мер Донецька до 2014 року, ставленик донецького клану."),
Triple(2015, "Вадим Бойченко", "Колишній топ-менеджер «Метінвесту» Ахметова, розбудовував Маріуполь до 2022.")
), 4.05, 1.85, 1.45, 0.720f, 0.495f),
RegionInfo(20, "Луганська обл.", "Анатолій Ягоферов",
listOf(
Triple(2000, "Анатолій Ягоферов", "Червоний директор, опонент команди Єфремова."),
Triple(2006, "Сергій Кравченко", "Висуванець Партії регіонів, підтримав «руську весну» у 2014."),
Triple(2014, "ВГА / Сергій Гайдай", "Обласна військово-цивільна адміністрація, оборона Сєвєродонецька та Лисичанська.")
), 2.10, 0.85, 0.78, 0.775f, 0.445f,
extraSeeds = listOf(0.755f to 0.465f)),
RegionInfo(21, "Одеська обл.", "Руслан Боделан",
listOf(
Triple(2000, "Руслан Боделан", "Колишній перший секретар обкому, прихильник Кучми та Януковича, втік до РФ після 2004."),
Triple(2005, "Едуард Гурвіц", "Проєвропейський мер Одеси, переміг через суд після Помаранчевої революції."),
Triple(2010, "Олексій Костусєв", "Висуванець Партії регіонів, батько Олексія Гончаренка."),
Triple(2014, "Геннадій Труханов", "Лідер партії «Довіряй ділам», колишній «регіонал», що зберіг владу в Одесі.")
), 2.35, 1.05, 0.85, 0.482f, 0.535f,
extraSeeds = listOf(0.442f to 0.595f, 0.462f to 0.562f, 0.472f to 0.505f)),
RegionInfo(22, "Миколаївська обл.", "Володимир Чайка",
listOf(
Triple(2000, "Володимир Чайка", "«Людина року», керував Миколаєвом до смерті у 2013 році."),
Triple(2015, "Олександр Сєнкевич", "IT-підприємець («Самопоміч» / «Пропозиція»), прозахідний технократ.")
), 1.10, 0.44, 0.39, 0.532f, 0.535f,
extraSeeds = listOf(0.555f to 0.535f)),
RegionInfo(23, "Херсонська обл.", "Микола Ординський",
listOf(
Triple(2000, "Микола Ординський", "Місцевий керівник епохи Кучми."),
Triple(2002, "Володимир Сальдо", "Мер Херсона від Партії регіонів, у 2022 став колаборантом РФ."),
Triple(2014, "Володимир Миколаєнко", "Учасник Євромайдану, патріотичний мер Херсона."),
Triple(2020, "Ігор Колихаєв", "Агробізнесмен («Нам тут жити»), викрадений окупантами у 2022.")
), 1.00, 0.36, 0.35, 0.595f, 0.568f,
extraSeeds = listOf(0.580f to 0.550f)),
RegionInfo(24, "Запорізька обл.", "Олександр Поляк",
listOf(
Triple(2000, "Олександр Поляк", "Генерал міліції, найпопулярніший мер в історії Запоріжжя."),
Triple(2003, "Євген Карташов", "Дипломат і господарник, орієнтований на «Запоріжсталь»."),
Triple(2010, "Олександр Сін", "Переміг від «Батьківщини», але швидко перейшов під контроль Партії регіонів."),
Triple(2015, "Володимир Буряк", "Головний інженер «Запоріжсталі» (ставленик Ахметова)."),
Triple(2021, "Анатолій Куртєв", "Секретар міськради від «Слуги народу».")
), 1.64, 0.78, 0.64, 0.665f, 0.545f,
extraSeeds = listOf(0.642f to 0.565f, 0.685f to 0.555f)),
RegionInfo(25, "АР Крим", "Олександр Єрмак",
listOf(
Triple(2000, "Олександр Єрмак", "Мер Сімферополя, орієнтувався на Київ та місцеві клани."),
Triple(2006, "Геннадій Бабенко", "Ставленик кримського крила Партії регіонів."),
Triple(2010, "Віктор Агєєв", "Висуванець «регіоналів» (донецька команда в Криму)."),
Triple(2014, "Представництво Президента в АРК", "Конституційний орган України після гібридної загрози в Криму.")
), 1.95, 0.72, 0.68, 0.608f, 0.655f,
extraSeeds = listOf(0.585f to 0.648f, 0.642f to 0.648f, 0.598f to 0.625f, 0.605f to 0.675f))
).apply {
    forEach { region ->
        region.housingUnitsMln = region.populationMln / 2.5 * 0.94
        when (region.id) {
            13, 18, 19, 20, 24 -> {
                region.oilReservesMlnBarrels = when (region.id) {
                    19, 20 -> 45.0
                    18 -> 32.0
                    13 -> 24.0
                    else -> 18.0
                }
                region.gasReservesBcm = when (region.id) {
                    20, 19 -> 180.0
                    18 -> 120.0
                    13 -> 90.0
                    else -> 60.0
                }
            }
            2, 7, 14, 15, 16 -> {
                region.oilReservesMlnBarrels = if (region.id == 15 || region.id == 7) 12.0 else 6.0
                region.gasReservesBcm = if (region.id == 15 || region.id == 7) 65.0 else 35.0
            }
        }
        when (region.id) {
            21 -> {
                region.offshoreOilReservesMlnBarrels = 28.0
                region.offshoreGasReservesBcm = 110.0
            }
            22, 23 -> {
                region.offshoreOilReservesMlnBarrels = 18.0
                region.offshoreGasReservesBcm = 75.0
            }
            25 -> {
                region.offshoreOilReservesMlnBarrels = 42.0
                region.offshoreGasReservesBcm = 150.0
            }
        }
    }
}
fun updateMayorsForYear(s: GameState) {
for (reg in s.regions) {
if (reg.isMayorArrested) continue
val candidateEntry = reg.mayorHistory.lastOrNull { s.year >= it.first }
if (candidateEntry != null && candidateEntry.second != reg.mayor) {
val oldMayor = reg.mayor
reg.mayor = candidateEntry.second
reg.loyalty = (40 + Random.nextInt(25)).coerceIn(20, 80)
s.addLog("🏛 МІСЦЕВІ ВИБОРИ (${reg.name}): Новим мером став ${candidateEntry.second} замість $oldMayor.")
}
}
}
fun getCurrentMayorBio(reg: RegionInfo): String {
val entry = reg.mayorHistory.firstOrNull { it.second == reg.mayor }
return entry?.third ?: "Виконувач обов'язків керівника регіону."
}
fun bribeMayor(s: GameState, reg: RegionInfo): String {
if (s.isImprisoned) return "Ви у в'язниці!"
if (reg.isOccupied) return "Область окупована ворогом!"
val cost = SwampBribes.getDynamicBribeCost(s, baseCost = 18.0)
if (CrisesAndSwamp.swampRubles < cost) {
return "Потрібно ${cost.toInt()} млрд ₽ болотної валюти для підкупу мера!"
}
CrisesAndSwamp.swampRubles -= cost
s.corruption = min(95f, s.corruption + 2.0f)
val nabuRisk = ((s.budgetItems[10].allocation - 100f) * 0.35f).coerceIn(5f, 45f)
return if (Random.nextFloat() * 100f < nabuRisk) {
reg.isMayorArrested = true
val arrestedName = reg.mayor
reg.mayor = "В.о. мера (після обшуку НАБУ)"
reg.loyalty = 35
CrisesAndSwamp.arrestPerson(
name = arrestedName,
role = "Мер (${reg.name})",
crime = "Хабар ${cost.toInt()} млрд ₽ та розкрадання бюджету",
days = 240,
baseBail = cost * 1.4,
isPlayerAlly = true
)
val msg = "🚨 ОБЛАВА НАБУ в ${reg.name}: Мера $arrestedName затримано на хабарі!"
s.addLog(msg)
msg
} else {
reg.loyalty = min(100, reg.loyalty + 25)
s.playerTrust = min(100f, s.playerTrust + 1.5f)
val msg = "🤝 Мер ${reg.mayor} (${reg.name}) отримав ${cost.toInt()} млрд ₽! Лояльність: ${reg.loyalty}% (+податки регіону)."
s.addLog(msg)
msg
}
}
fun findNearestRegion(normX: Float, normY: Float, regions: List<RegionInfo>, maxRadius: Float = 0.055f): RegionInfo? {
var best: RegionInfo? = null
var bestDist = maxRadius
for (r in regions) {
val d = hypot((normX - r.normX).toDouble(), (normY - r.normY).toDouble()).toFloat()
if (d < bestDist) {
bestDist = d
best = r
}
for ((ex, ey) in r.extraSeeds) {
val ed = hypot((normX - ex).toDouble(), (normY - ey).toDouble()).toFloat()
if (ed < bestDist) {
bestDist = ed
best = r
}
}
}
return best
}
fun syncRegionsWithGrid(s: GameState, applyCapturePenalties: Boolean) {
for (r in s.regions) {
r.totalCells = 0
r.occupiedCells = 0
}
for (y in 0 until s.mapH) {
for (x in 0 until s.mapW) {
val idx = y * s.mapW + x
val regId = s.regionGrid[idx].toInt()
if (regId in 1..s.regions.size) {
val reg = s.regions[regId - 1]
reg.totalCells++
if (s.ownerGrid[idx] == 2.toByte()) {
reg.occupiedCells++
}
}
}
}
for (reg in s.regions) {
if (reg.totalCells == 0) continue
val ratio = reg.occupiedCells.toFloat() / reg.totalCells.toFloat()
val nowOccupied = ratio >= 0.55f
if (nowOccupied && !reg.isOccupied) {
reg.isOccupied = true
for (i in s.regionGrid.indices) {
if (s.regionGrid[i].toInt() == reg.id) s.ownerGrid[i] = 2
}
if (applyCapturePenalties) {
s.populationMln = max(10.0, s.populationMln - reg.populationMln)
s.playerTrust = max(0f, s.playerTrust - 6.0f)
s.presidentHatred = min(100f, s.presidentHatred + 7.5f)
s.addLog("⚠️ ОКУПАЦІЯ: Ворог захопив ${reg.name} (мер: ${reg.mayor})! Втрачено ${reg.populationMln} млн нас., доходи області та довіру громадян!")
}
} else if (!nowOccupied && reg.isOccupied && ratio <= 0.25f) {
reg.isOccupied = false
for (i in s.regionGrid.indices) {
if (s.regionGrid[i].toInt() == reg.id) s.ownerGrid[i] = 1
}
if (applyCapturePenalties) {
s.populationMln = min(52.0, s.populationMln + reg.populationMln * 0.75)
s.playerTrust = min(100f, s.playerTrust + 5.0f)
s.presidentHatred = max(0f, s.presidentHatred - 5.0f)
s.addLog("🇺🇦 ЗВІЛЬНЕННЯ: ЗСУ повернули ${reg.name} під контроль України!")
}
}
}
}
}
