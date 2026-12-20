package com.tuman.parliament

class GameState {
    val mapW = 160
    val mapH = 100
    val ownerGrid = ByteArray(mapW * mapH)
    val regionGrid = ByteArray(mapW * mapH)
    val sabotageGrid = ByteArray(mapW * mapH)

    val regions = RegionsRepository.createRegions()
    var selectedRegion: RegionInfo? = null

    var day = 1
    var month = 1
    var year = 2000
    var daysUntilPresElection = 365 * 5
    var daysUntilRadaElection = 365 * 5
    var isAtWar = false
    var speed = 1

    var isInRada = true
    var isImprisoned = false
    var prisonDaysLeft = 0
    var playerProfession = 0
    var personalShadowMoney = 10.0

    var apoliticalRate = 62.0f
    var regimeName = "Олігархічна республіка (гібрид)"
    var ideologyScore = 0

    var populationMln = 43.00
    var inflationRate = 12.5f
    var usdRate = 5.45f
    var eurRate = 5.10f
    var fxReservesBln = 18.0
    var treasuryBln = 120.0
    var monthlyIncome = 14.0
    var monthlyExpenses = 13.5
    var exportBln = 2.2
    var btcPriceUsd = 10000.0

    var corruption = 44.0f
    var presidentHatred = 28.0f
    var propagandaPower = 40.0f
    var playerTrust = 55.0f
    var playerDistrust = 15.0f
    var pollutionLevel = 22.0f
    var radiationLevel = 8.0f
    var weatherStatus = "Ясно / Спокійно"

    var isGameOver = false
    var gameOverReason = ""
    var capitulationProgress = 0.0f
    var event2014Triggered = false
    var event2022Triggered = false

    val candidates = CandidatesRepository.getAllCandidates()
    var currentPresident: Candidate = candidates.first { it.id == "kuchma" }
    val budgetItems = mutableListOf<BudgetItem>()
    val industries = mutableListOf<IndustryItem>()
    var activeExternalBill: PendingBill? = null
    val logs = mutableListOf<String>()

    init {
        reset()
    }

    fun reset() {
        day = 1; month = 1; year = 2000
        daysUntilPresElection = 365 * 5
        daysUntilRadaElection = 365 * 5
        isAtWar = false; speed = 1
        isInRada = true; isImprisoned = false; prisonDaysLeft = 0
        playerProfession = 0; personalShadowMoney = 10.0
        apoliticalRate = 62.0f; ideologyScore = 0
        populationMln = 43.00; inflationRate = 12.5f
        usdRate = 5.45f; eurRate = 5.10f
        fxReservesBln = 18.0; treasuryBln = 120.0
        btcPriceUsd = 10000.0
        corruption = 44.0f; presidentHatred = 28.0f; propagandaPower = 40.0f
        playerTrust = 55.0f; playerDistrust = 15.0f
        pollutionLevel = 22.0f; radiationLevel = 8.0f
        weatherStatus = "Ясно / Спокійно"
        isGameOver = false; gameOverReason = ""; capitulationProgress = 0f
        event2014Triggered = false; event2022Triggered = false

        candidates.clear()
        candidates.addAll(CandidatesRepository.getAllCandidates())
        currentPresident = candidates.first { it.id == "kuchma" }

        PartiesRepository.initParties()
        OligarchsRepository.initClans()
        DiplomacyAndSave.resetState()

        regions.clear()
        regions.addAll(RegionsRepository.createRegions())
        selectedRegion = null

        initMap1991()
        init50BudgetItems()
        initIndustries()
        sabotageGrid.fill(0)
        activeExternalBill = null
        logs.clear()
        addLog("2000 рік. Кордони 1991 року збережено, 25 регіонів під контролем України. Ви — депутат Верховної Ради.")
    }

    private fun initMap1991() {
        regionGrid.fill(0)
        for (y in 0 until mapH) {
            for (x in 0 until mapW) {
                val idx = y * mapW + x
                val px = x + 0.5f
                val py = y + 0.5f

                var matchedRegion = 0
                for (reg in regions) {
                    if (RegionsRepository.isPointInPoly(px, py, reg.poly)) {
                        matchedRegion = reg.id
                        break
                    }
                }

                // Заклеиваем любые стыки между областями внутри Украины
                if (matchedRegion == 0 && x in 26..118 && y in 13..83) {
                    val near = RegionsRepository.findNearestRegionId(px, py, regions)
                    val isWaterGap = (y >= 66 && x in 59..88 && !(x in 76..86 && y in 69..72)) || // Каркинитский и Джарылгачский заливы
                                     (y in 64..74 && x in 89..108) // Азовское море
                    if (!isWaterGap && near > 0) matchedRegion = near
                }

                if (matchedRegion > 0) {
                    regionGrid[idx] = matchedRegion.toByte()
                    ownerGrid[idx] = 1
                } else {
                    // 0 = Чёрное и Азовское моря (весь юг)
                    val isSea = (y >= 66 && x in 58..112) || (y >= 84)
                    // 3 = Польша / Словакия / Венгрия / Румыния / Молдова (запад и юго-запад)
                    val isEurope = !isSea && ((x < 36 && y >= 17) || (x in 36..58 && y >= 47))
                    // 4 = Беларусь (север)
                    val isBelarus = !isSea && !isEurope && (x < 86 && y < 29)

                    ownerGrid[idx] = when {
                        isSea -> 0
                        isEurope -> 3
                        isBelarus -> 4
                        else -> 2 // РФ только на северо-востоке и востоке (и Тамань справа от Крыма)
                    }
                }
            }
        }
        RegionsRepository.syncRegionsWithGrid(this, applyCapturePenalties = false)
    }

    private fun init50BudgetItems() {
        budgetItems.clear()
        val names = listOf(
            "Міноборони / Минобороны", "Тероборона / Тероборона", "Виробництво БПЛА / Дроны",
            "Артилерія та снаряди", "ППО / ПВО", "Військова розвідка (ГУР)",
            "Прикордонна служба", "Військова медицина", "Ремонт бронетехніки", "Навчальні центри ЗСУ",

            "НАБУ (Антикорупція)", "САП (Прокуратура)", "ВАКС (Антикор. суд)",
            "СБУ / Служба безпеки", "Національна поліція", "ДБР / ГБР",
            "Бюро екон. безпеки", "Кіберполіція", "Фінмоніторинг", "Аудит держзакупівель",

            "Держтелебачення / Марафон", "Іномовлення", "Контрпропаганда в мережі",
            "Культура та кіно", "Цензура та контроль медіа", "Молодіжна політика",
            "Інформаційні операції", "Регіональні ЗМІ", "Гранти блогерам", "Соцмоніторинг",

            "Державна медицина", "Закупівля ліків", "Пенсійний фонд",
            "Субсидії на ЖКГ та газ", "Допомога переселенцям", "Середня освіта",
            "Вища освіта та наука", "Виплати на дітей", "Реабілітація ветеранів", "Захист інвалідів",

            "Енергетика (ТЕС/АЕС)", "Залізниця (УЗ)", "Ремонт доріг і мостів",
            "Дотації фермерам", "Оборонпром (ОПК)", "Податкова та митниця",
            "Підтримка малого бізнесу", "Видобуток газу та вугілля", "Екологія та очищення", "Обслуговування держборгу"
        )
        names.forEachIndexed { i, title -> budgetItems.add(BudgetItem(i, title, i / 10, 100f)) }
    }

    private fun initIndustries() {
        industries.clear()
        industries.addAll(listOf(
            IndustryItem(0, "Завод БПЛА та електроніки (фронт)", 25.0, 1),
            IndustryItem(1, "Снарядний / бронетанковий завод (ВПК)", 35.0, 2),
            IndustryItem(2, "Агропереробний комплекс (експорт)", 20.0, 4),
            IndustryItem(3, "Металургійний / хімкомбінат (податки+смог)", 40.0, 3),
            IndustryItem(4, "Теплова електростанція (ТЕС)", 30.0, 3),
            IndustryItem(5, "Атомний енергоблок (АЕС, ризик радіації)", 60.0, 2),
            IndustryItem(6, "Аграрні ферми та поля (їжа + експорт)", 15.0, 6),
            IndustryItem(7, "Криптоферми (майнінг BTC — тактика Трампа)", 20.0, 0)
        ))
    }

    fun addLog(msg: String) {
        logs.add(0, "[$day.$month.$year] $msg")
        if (logs.size > 60) logs.removeAt(logs.lastIndex)
    }
}
