    fun reset() {
        day = 1; month = 1; year = 2000
        daysUntilPresElection = 360 * 4 + 300
        daysUntilRadaElection = 360 * 2 + 60
        daysUntilExchangeUpdate = 7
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
        selectedIndustryRegionId = 19
        EnergyAndHousingEngine.reset()

        initMap1991()
        init50BudgetItems()
        initIndustries()
        sabotageGrid.fill(0)
        activeExternalBill = null
        logs.clear()
        PoliticsEngine.syncCandidatesForEra(this)
        addLog("2000 рік. Кордони 1991 року збережено, 25 регіонів під контролем України. Ви — депутат Верховної Ради.")
    }
