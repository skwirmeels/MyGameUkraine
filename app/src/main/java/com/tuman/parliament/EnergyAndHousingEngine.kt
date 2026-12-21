package com.tuman.parliament

import kotlin.math.max
import kotlin.math.min

enum class EnergyProjectType {
    OIL_WELL, GAS_WELL, OFFSHORE_OIL_PLATFORM, OFFSHORE_GAS_PLATFORM, REFINERY, HOUSING
}

data class EnergyConstructionOrder(
    val regionId: Int,
    val type: EnergyProjectType,
    var daysLeft: Int
)

data class EnergyMonthlyReport(
    val incomeBln: Double,
    val expensesBln: Double,
    val exportUsdBln: Double
)

object EnergyAndHousingEngine {
    val constructions = mutableListOf<EnergyConstructionOrder>()
    var crudeOilStockMlnBarrels = 0.0
        private set
    var gasolineStockMlnBarrels = 0.0
        private set
    var dieselStockMlnBarrels = 0.0
        private set
    var gasStockBcm = 0.0
        private set
    var housingPriceIndex = 100.0
        private set
    var housingShortageMln = 0.0
        private set
    var refineCrudeOil = true
    var lastOilProductionMlnBarrels = 0.0
        private set
    var lastGasProductionBcm = 0.0
        private set
    var lastGasolineImportsMlnBarrels = 0.0
        private set
    var lastDieselImportsMlnBarrels = 0.0
        private set
    var lastGasImportsBcm = 0.0
        private set
    var lastFuelImportCostBlnUah = 0.0
        private set
    var lastGasImportCostBlnUah = 0.0
        private set

    fun reset() {
        constructions.clear()
        crudeOilStockMlnBarrels = 0.0
        gasolineStockMlnBarrels = 0.0
        dieselStockMlnBarrels = 0.0
        gasStockBcm = 0.0
        housingPriceIndex = 100.0
        housingShortageMln = 0.0
        refineCrudeOil = true
        lastOilProductionMlnBarrels = 0.0
        lastGasProductionBcm = 0.0
        lastGasolineImportsMlnBarrels = 0.0
        lastDieselImportsMlnBarrels = 0.0
        lastGasImportsBcm = 0.0
        lastFuelImportCostBlnUah = 0.0
        lastGasImportCostBlnUah = 0.0
    }

    fun build(s: GameState, region: RegionInfo, type: EnergyProjectType): String {
        if (s.isImprisoned) return "Ви у в'язниці — інвестиції недоступні."
        if (region.isOccupied) return "Не можна будувати в окупованому регіоні."

        val treasuryCost = when (type) {
            EnergyProjectType.OIL_WELL -> 5.0
            EnergyProjectType.GAS_WELL -> 6.0
            EnergyProjectType.OFFSHORE_OIL_PLATFORM -> 18.0
            EnergyProjectType.OFFSHORE_GAS_PLATFORM -> 20.0
            EnergyProjectType.REFINERY -> 85.0
            EnergyProjectType.HOUSING -> 0.0
        }
        val projectName = when (type) {
            EnergyProjectType.OIL_WELL -> "нафтову свердловину"
            EnergyProjectType.GAS_WELL -> "газову свердловину"
            EnergyProjectType.OFFSHORE_OIL_PLATFORM -> "морську нафтову платформу"
            EnergyProjectType.OFFSHORE_GAS_PLATFORM -> "морську газову платформу"
            EnergyProjectType.REFINERY -> "нафтопереробний завод"
            EnergyProjectType.HOUSING -> "житловий комплекс"
        }

        val hasDeposit = when (type) {
            EnergyProjectType.OIL_WELL -> region.oilReservesMlnBarrels > 0.0
            EnergyProjectType.GAS_WELL -> region.gasReservesBcm > 0.0
            EnergyProjectType.OFFSHORE_OIL_PLATFORM -> region.offshoreOilReservesMlnBarrels > 0.0
            EnergyProjectType.OFFSHORE_GAS_PLATFORM -> region.offshoreGasReservesBcm > 0.0
            EnergyProjectType.REFINERY, EnergyProjectType.HOUSING -> true
        }
        if (!hasDeposit) return "У цьому регіоні немає відповідного родовища."

        val days = when (type) {
            EnergyProjectType.OIL_WELL, EnergyProjectType.GAS_WELL -> 120
            EnergyProjectType.OFFSHORE_OIL_PLATFORM, EnergyProjectType.OFFSHORE_GAS_PLATFORM -> 240
            EnergyProjectType.REFINERY -> 300
            EnergyProjectType.HOUSING -> 180
        }

        if (type == EnergyProjectType.HOUSING) {
            val investor = OligarchsRepository.clans.find { it.id == "kolomoisky" }
                ?: return "Інвестора для житлового проєкту не знайдено."
            if (investor.isJailed) return "Інвестор за ґратами — житловий проєкт недоступний."
            val costUsdBln = 4.0
            if (investor.wealthBln < costUsdBln) return "У групи «Приват» недостатньо коштів для будівництва (\$$costUsdBln млрд)."
            investor.wealthBln -= costUsdBln
        } else {
            if (s.treasuryBln < treasuryCost) return "У казні недостатньо коштів: потрібно $treasuryCost млрд грн."
            s.treasuryBln -= treasuryCost
        }

        constructions.add(EnergyConstructionOrder(region.id, type, days))
        val costText = if (type == EnergyProjectType.HOUSING) "$4 млрд капіталу групи «Приват»" else "$treasuryCost млрд грн із казни"
        val msg = "🏗 Розпочато будівництво: $projectName у ${region.name} ($costText, $days дн.)."
        s.addLog(msg)
        return msg
    }

    fun tickConstructions(s: GameState) {
        val iterator = constructions.iterator()
        while (iterator.hasNext()) {
            val order = iterator.next()
            val region = s.regions.firstOrNull { it.id == order.regionId }
            if (region == null || region.isOccupied) continue
            order.daysLeft--
            if (order.daysLeft > 0) continue

            when (order.type) {
                EnergyProjectType.OIL_WELL -> region.oilWells++
                EnergyProjectType.GAS_WELL -> region.gasWells++
                EnergyProjectType.OFFSHORE_OIL_PLATFORM -> region.offshoreOilPlatforms++
                EnergyProjectType.OFFSHORE_GAS_PLATFORM -> region.offshoreGasPlatforms++
                EnergyProjectType.REFINERY -> region.refineryCount++
                EnergyProjectType.HOUSING -> {
                    region.housingUnitsMln += 0.18
                    region.housingProjects++
                }
            }
            iterator.remove()
            val name = when (order.type) {
                EnergyProjectType.OIL_WELL -> "нафтову свердловину"
                EnergyProjectType.GAS_WELL -> "газову свердловину"
                EnergyProjectType.OFFSHORE_OIL_PLATFORM -> "морську нафтову платформу"
                EnergyProjectType.OFFSHORE_GAS_PLATFORM -> "морську газову платформу"
                EnergyProjectType.REFINERY -> "НПЗ"
                EnergyProjectType.HOUSING -> "житловий комплекс"
            }
            s.addLog("✅ Завершено будівництво: $name у ${region.name}.")
        }
    }

    fun processMonthly(s: GameState): EnergyMonthlyReport {
        var incomeBln = 0.0
        var expensesBln = 0.0
        var exportUsdBln = 0.0
        var depositDepletedThisMonth = false
        lastOilProductionMlnBarrels = 0.0
        lastGasProductionBcm = 0.0

        s.regions.filterNot { it.isOccupied }.forEach { region ->
            val oil = min(region.oilReservesMlnBarrels, region.oilWells * 0.10)
            if (oil > 0.0 && oil >= region.oilReservesMlnBarrels) depositDepletedThisMonth = true
            region.oilReservesMlnBarrels -= oil
            val offshoreOil = min(region.offshoreOilReservesMlnBarrels, region.offshoreOilPlatforms * 0.20)
            if (offshoreOil > 0.0 && offshoreOil >= region.offshoreOilReservesMlnBarrels) depositDepletedThisMonth = true
            region.offshoreOilReservesMlnBarrels -= offshoreOil
            val gas = min(region.gasReservesBcm, region.gasWells * 0.035)
            if (gas > 0.0 && gas >= region.gasReservesBcm) depositDepletedThisMonth = true
            region.gasReservesBcm -= gas
            val offshoreGas = min(region.offshoreGasReservesBcm, region.offshoreGasPlatforms * 0.08)
            if (offshoreGas > 0.0 && offshoreGas >= region.offshoreGasReservesBcm) depositDepletedThisMonth = true
            region.offshoreGasReservesBcm -= offshoreGas

            lastOilProductionMlnBarrels += oil + offshoreOil
            lastGasProductionBcm += gas + offshoreGas
            crudeOilStockMlnBarrels += oil + offshoreOil
            gasStockBcm += gas + offshoreGas
            expensesBln += (region.oilWells + region.gasWells) * 0.015
            expensesBln += (region.offshoreOilPlatforms + region.offshoreGasPlatforms) * 0.10
            expensesBln += region.refineryCount * 0.35
        }

        val refineryCapacity = s.regions.filterNot { it.isOccupied }.sumOf { it.refineryCount } * 0.45
        if (refineCrudeOil && refineryCapacity > 0.0) {
            val refined = min(crudeOilStockMlnBarrels, refineryCapacity)
            crudeOilStockMlnBarrels -= refined
            gasolineStockMlnBarrels += refined * 0.40
            dieselStockMlnBarrels += refined * 0.35
        } else {
            exportUsdBln += crudeOilStockMlnBarrels * 38.0 / 1000.0
            crudeOilStockMlnBarrels = 0.0
        }

        val warDemandMultiplier = if (s.isAtWar) 1.25 else 1.0
        val populationMultiplier = (s.populationMln / 43.0).coerceIn(0.25, 1.5)
        val gasolineDemand = 0.72 * populationMultiplier * warDemandMultiplier
        val dieselDemand = 0.62 * populationMultiplier * warDemandMultiplier
        val gasolineUsed = min(gasolineStockMlnBarrels, gasolineDemand)
        val dieselUsed = min(dieselStockMlnBarrels, dieselDemand)
        gasolineStockMlnBarrels -= gasolineUsed
        dieselStockMlnBarrels -= dieselUsed

        lastGasolineImportsMlnBarrels = gasolineDemand - gasolineUsed
        lastDieselImportsMlnBarrels = dieselDemand - dieselUsed
        val gasolineImportCost = lastGasolineImportsMlnBarrels * 155.0 * s.usdRate / 1000.0
        val dieselImportCost = lastDieselImportsMlnBarrels * 165.0 * s.usdRate / 1000.0
        val domesticFuelSales = (gasolineUsed * 112.0 + dieselUsed * 118.0) * s.usdRate / 1000.0
        incomeBln += domesticFuelSales
        expensesBln += gasolineImportCost + dieselImportCost
        lastFuelImportCostBlnUah = gasolineImportCost + dieselImportCost

        val winterDemand = if (s.month in listOf(11, 12, 1, 2, 3)) 0.85 else 0.58
        val gasDemand = winterDemand * populationMultiplier * warDemandMultiplier
        val gasUsed = min(gasStockBcm, gasDemand)
        gasStockBcm -= gasUsed
        lastGasImportsBcm = gasDemand - gasUsed
        incomeBln += gasUsed * 260.0 * s.usdRate / 1000.0
        lastGasImportCostBlnUah = lastGasImportsBcm * 620.0 * s.usdRate / 1000.0
        expensesBln += lastGasImportCostBlnUah

        if (gasStockBcm > 5.0) {
            val surplus = gasStockBcm - 5.0
            gasStockBcm = 5.0
            exportUsdBln += surplus * 220.0 / 1000.0
        }
        if (gasolineStockMlnBarrels > 3.0) {
            val surplus = gasolineStockMlnBarrels - 3.0
            gasolineStockMlnBarrels = 3.0
            exportUsdBln += surplus * 75.0 / 1000.0
        }
        if (dieselStockMlnBarrels > 3.0) {
            val surplus = dieselStockMlnBarrels - 3.0
            dieselStockMlnBarrels = 3.0
            exportUsdBln += surplus * 82.0 / 1000.0
        }

        if (crudeOilStockMlnBarrels > 2.0) {
            val surplus = crudeOilStockMlnBarrels - 2.0
            crudeOilStockMlnBarrels = 2.0
            exportUsdBln += surplus * 38.0 / 1000.0
        }

        val demandHomes = s.populationMln / 2.5
        val availableHomes = s.regions.filterNot { it.isOccupied }.sumOf { it.housingUnitsMln }
        housingShortageMln = max(0.0, demandHomes - availableHomes)
        val monthlyPriceChange = ((demandHomes - availableHomes) / demandHomes * 25.0).coerceIn(-4.0, 3.0)
        housingPriceIndex = (housingPriceIndex + monthlyPriceChange).coerceIn(35.0, 180.0)

        val kolomoisky = OligarchsRepository.clans.find { it.id == "kolomoisky" }
        if (kolomoisky != null && !kolomoisky.isJailed) {
            val oilProfit = exportUsdBln * 0.12 +
                    (lastOilProductionMlnBarrels * 0.025)
            val housingProjects = s.regions.filterNot { it.isOccupied }.sumOf { it.housingProjects }
            val housingProfit = housingProjects * (housingPriceIndex - 85.0) * 0.0007
            kolomoisky.wealthBln = max(0.0, kolomoisky.wealthBln + oilProfit + housingProfit)
        }
        val firtash = OligarchsRepository.clans.find { it.id == "firtash" }
        if (firtash != null && !firtash.isJailed) {
            firtash.wealthBln = max(0.0, firtash.wealthBln + lastGasProductionBcm * 0.025)
        }

        if (depositDepletedThisMonth) s.addLog("⛽ Частина свердловин зупинилась: запаси родовищ вичерпано.")

        return EnergyMonthlyReport(incomeBln, expensesBln, exportUsdBln)
    }

    fun serializeRegions(s: GameState): String = s.regions.joinToString(";") { region ->
        listOf(
            region.id, region.oilReservesMlnBarrels, region.gasReservesBcm,
            region.offshoreOilReservesMlnBarrels, region.offshoreGasReservesBcm,
            region.oilWells, region.gasWells, region.offshoreOilPlatforms,
            region.offshoreGasPlatforms, region.refineryCount, region.housingUnitsMln,
            region.housingProjects
        ).joinToString(",")
    }

    fun restoreRegions(s: GameState, data: String?) {
        data?.split(";")?.forEach { row ->
            val values = row.split(",")
            if (values.size != 12) return@forEach
            val region = s.regions.firstOrNull { it.id == values[0].toIntOrNull() } ?: return@forEach
            region.oilReservesMlnBarrels = values[1].toDoubleOrNull() ?: region.oilReservesMlnBarrels
            region.gasReservesBcm = values[2].toDoubleOrNull() ?: region.gasReservesBcm
            region.offshoreOilReservesMlnBarrels = values[3].toDoubleOrNull() ?: region.offshoreOilReservesMlnBarrels
            region.offshoreGasReservesBcm = values[4].toDoubleOrNull() ?: region.offshoreGasReservesBcm
            region.oilWells = values[5].toIntOrNull() ?: region.oilWells
            region.gasWells = values[6].toIntOrNull() ?: region.gasWells
            region.offshoreOilPlatforms = values[7].toIntOrNull() ?: region.offshoreOilPlatforms
            region.offshoreGasPlatforms = values[8].toIntOrNull() ?: region.offshoreGasPlatforms
            region.refineryCount = values[9].toIntOrNull() ?: region.refineryCount
            region.housingUnitsMln = values[10].toDoubleOrNull() ?: region.housingUnitsMln
            region.housingProjects = values[11].toIntOrNull() ?: region.housingProjects
        }
    }

    fun serializeConstructions(): String = constructions.joinToString(";") {
        "${it.regionId},${it.type.name},${it.daysLeft}"
    }

    fun restoreConstructions(data: String?) {
        constructions.clear()
        data?.split(";")?.forEach { row ->
            val values = row.split(",")
            if (values.size != 3) return@forEach
            val regionId = values[0].toIntOrNull() ?: return@forEach
            val type = runCatching { EnergyProjectType.valueOf(values[1]) }.getOrNull() ?: return@forEach
            val daysLeft = values[2].toIntOrNull() ?: return@forEach
            if (daysLeft > 0) constructions.add(EnergyConstructionOrder(regionId, type, daysLeft))
        }
    }

    fun restoreMarketState(
        s: GameState,
        crudeOil: Double,
        gasoline: Double,
        diesel: Double,
        gas: Double,
        housingPrice: Double,
        refineCrude: Boolean,
        regionData: String?,
        constructionData: String?
    ) {
        crudeOilStockMlnBarrels = crudeOil.coerceAtLeast(0.0)
        gasolineStockMlnBarrels = gasoline.coerceAtLeast(0.0)
        dieselStockMlnBarrels = diesel.coerceAtLeast(0.0)
        gasStockBcm = gas.coerceAtLeast(0.0)
        housingPriceIndex = housingPrice.coerceIn(35.0, 180.0)
        refineCrudeOil = refineCrude
        restoreRegions(s, regionData)
        restoreConstructions(constructionData)
    }
}
