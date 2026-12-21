package com.tuman.parliament

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.view.View
import android.widget.*

object UiTabs {
    fun buildEconomy50Tab(ctx: Context, s: GameState, onUpdate: () -> Unit): View {
        val wrapper = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        val catBar = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        val cats = listOf("Сила", "НАБУ/СБУ", "Медіа", "Соціал", "Інфра")
        val listLayout = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; setPadding(20, 12, 20, 20) }

        fun renderCat(catIdx: Int) {
            listLayout.removeAllViews()
            s.budgetItems.filter { it.category == catIdx }.forEach { item ->
                val card = LinearLayout(ctx).apply {
                    orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.parseColor("#1E293B")); setPadding(18, 14, 18, 14)
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 0, 14) }
                }
                card.addView(TextView(ctx).apply { text = "${item.name}: ${item.allocation.toInt()}%"; setTextColor(Color.WHITE); textSize = 14f })
                val deltaTv = TextView(ctx).apply { text = "Зміна: 0%"; setTextColor(Color.parseColor("#93C5FD")); textSize = 12f }
                card.addView(deltaTv)

                var delta = 0f
                card.addView(SeekBar(ctx).apply {
                    max = 100; progress = 50
                    setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                        override fun onProgressChanged(sb: SeekBar?, p: Int, u: Boolean) {
                            delta = (p - 50).toFloat()
                            deltaTv.text = "Зміна: ${if (delta >= 0) "+" else ""}${delta.toInt()}%"
                        }
                        override fun onStartTrackingTouch(sb: SeekBar?) {}
                        override fun onStopTrackingTouch(sb: SeekBar?) {}
                    })
                })

                val spinner = Spinner(ctx).apply {
                    adapter = ArrayAdapter(ctx, android.R.layout.simple_spinner_dropdown_item,
                        listOf("Чесний звіт", "Популістське гасло", "Із замовчуванням шкоди", "Під приводом загрози"))
                }
                card.addView(spinner)
                card.addView(Button(ctx).apply {
                    text = Loc.t("propose_bill")
                    setOnClickListener {
                        Toast.makeText(ctx, PoliticsEngine.proposeBill(s, item, delta, spinner.selectedItemPosition), Toast.LENGTH_SHORT).show()
                        onUpdate(); renderCat(catIdx)
                    }
                })
                listLayout.addView(card)
            }
        }

        cats.forEachIndexed { idx, name ->
            catBar.addView(Button(ctx).apply {
                text = name; textSize = 11f
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                setOnClickListener { renderCat(idx) }
            })
        }
        wrapper.addView(catBar); wrapper.addView(ScrollView(ctx).apply { addView(listLayout) })
        renderCat(0)
        return wrapper
    }

    fun buildIndustriesTab(ctx: Context, s: GameState, onUpdate: () -> Unit, onRefreshTab: () -> Unit): View {
        val list = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; setPadding(20, 16, 20, 20) }
        val btcHeader = if (s.year >= 2009) "\nКурс Bitcoin (для криптоферм): $${s.btcPriceUsd.toInt()}"
                        else "\nТехнології епохи (${s.year} р.): Bitcoin з'явиться у 2009, БПЛА — у 2014"
        val energy = EnergyAndHousingEngine

        list.addView(TextView(ctx).apply {
            text = "🛢️ НАФТА, ГАЗ І ЖИТЛО\n" +
                    "Сира нафта: ${String.format("%.2f", energy.crudeOilStockMlnBarrels)} млн бар. | " +
                    "Бензин: ${String.format("%.2f", energy.gasolineStockMlnBarrels)} | " +
                    "Дизель: ${String.format("%.2f", energy.dieselStockMlnBarrels)} млн бар.\n" +
                    "Газ у сховищах: ${String.format("%.2f", energy.gasStockBcm)} млрд м³ | " +
                    "Імпорт пального: ${String.format("%.1f", energy.lastFuelImportCostBlnUah)} млрд грн, " +
                    "газу: ${String.format("%.1f", energy.lastGasImportCostBlnUah)} млрд грн/міс.\n" +
                    "Видобуток: ${String.format("%.2f", energy.lastOilProductionMlnBarrels)} млн бар. нафти, " +
                    "${String.format("%.2f", energy.lastGasProductionBcm)} млрд м³ газу/міс.\n" +
                    "Житло: дефіцит ${String.format("%.2f", energy.housingShortageMln)} млн квартир | " +
                    "Індекс ціни: ${energy.housingPriceIndex.toInt()}%"
            setTextColor(Color.parseColor("#FDE68A")); textSize = 12f; setPadding(0, 0, 0, 12)
        })

        val refineryCount = s.regions.filterNot { it.isOccupied }.sumOf { it.refineryCount }
        list.addView(Button(ctx).apply {
            text = when {
                refineryCount == 0 -> "🛢️ НПЗ немає: сира нафта експортується дешево"
                energy.refineCrudeOil -> "🛢️ Нафта: переробляти на власних НПЗ"
                else -> "🛢️ Нафта: експортувати сирою"
            }
            isEnabled = refineryCount > 0
            setOnClickListener {
                energy.refineCrudeOil = !energy.refineCrudeOil
                onRefreshTab()
            }
        })

        list.addView(TextView(ctx).apply {
            text = "Регіон для будівництва:"
            setTextColor(Color.WHITE); textSize = 13f; setPadding(0, 10, 0, 4)
        })
        val selectedRegionIndex = s.regions.indexOfFirst { it.id == s.selectedIndustryRegionId }.coerceAtLeast(0)
        val energyButtons = mutableListOf<Pair<Button, (RegionInfo) -> Boolean>>()
        var regionInfoText: TextView? = null
        fun refreshResourceRegion(region: RegionInfo) {
            regionInfoText?.text = "У вибраному регіоні: нафтових свердловин ${region.oilWells}, газових ${region.gasWells}, " +
                    "морських платформ ${region.offshoreOilPlatforms + region.offshoreGasPlatforms}, " +
                    "НПЗ ${region.refineryCount}; житловий фонд ${String.format("%.2f", region.housingUnitsMln)} млн квартир."
            energyButtons.forEach { (button, condition) -> button.isEnabled = condition(region) }
        }
        list.addView(Spinner(ctx).apply {
            adapter = ArrayAdapter(
                ctx,
                android.R.layout.simple_spinner_dropdown_item,
                s.regions.map { region ->
                    val oil = region.oilReservesMlnBarrels + region.offshoreOilReservesMlnBarrels
                    val gas = region.gasReservesBcm + region.offshoreGasReservesBcm
                    "${region.name} | нафта ${oil.toInt()} млн бар., газ ${gas.toInt()} млрд м³"
                }
            )
            setSelection(selectedRegionIndex, false)
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                    s.selectedIndustryRegionId = s.regions[position].id
                    refreshResourceRegion(s.regions[position])
                }
                override fun onNothingSelected(parent: AdapterView<*>?) {}
            }
        })

        fun addEnergyProjectButton(label: String, type: EnergyProjectType, enabled: (RegionInfo) -> Boolean = { true }) {
            val button = Button(ctx).apply {
                text = label
                isEnabled = enabled(s.regions[selectedRegionIndex])
                setOnClickListener {
                    val region = s.regions.firstOrNull { it.id == s.selectedIndustryRegionId } ?: s.regions[selectedRegionIndex]
                    Toast.makeText(ctx, EnergyAndHousingEngine.build(s, region, type), Toast.LENGTH_LONG).show()
                    onUpdate(); onRefreshTab()
                }
            }
            energyButtons.add(button to enabled)
            list.addView(button)
        }

        addEnergyProjectButton("🛢️ Нафтова свердловина — 5 млрд грн, 120 днів", EnergyProjectType.OIL_WELL) {
            it.oilReservesMlnBarrels > 0.0
        }
        addEnergyProjectButton("🔥 Газова свердловина — 6 млрд грн, 120 днів", EnergyProjectType.GAS_WELL) {
            it.gasReservesBcm > 0.0
        }
        addEnergyProjectButton("🌊 Морська нафтова платформа — 18 млрд грн, 240 днів", EnergyProjectType.OFFSHORE_OIL_PLATFORM) {
            it.offshoreOilReservesMlnBarrels > 0.0
        }
        addEnergyProjectButton("🌊 Морська газова платформа — 20 млрд грн, 240 днів", EnergyProjectType.OFFSHORE_GAS_PLATFORM) {
            it.offshoreGasReservesBcm > 0.0
        }
        addEnergyProjectButton("🏭 Нафтопереробний завод — 85 млрд грн, 300 днів", EnergyProjectType.REFINERY)
        addEnergyProjectButton("🏘️ Житловий комплекс — $4 млрд «Привату», 180 днів", EnergyProjectType.HOUSING)
        val regionInfoView = TextView(ctx).apply {
            setTextColor(Color.parseColor("#CBD5E1")); textSize = 12f; setPadding(0, 6, 0, 12)
        }
        regionInfoText = regionInfoView
        list.addView(regionInfoView)
        refreshResourceRegion(s.regions[selectedRegionIndex])
        if (energy.constructions.isNotEmpty()) {
            list.addView(TextView(ctx).apply {
                text = "\n🏗 БУДІВНИЦТВО:\n" + energy.constructions.joinToString("\n") { order ->
                    val regionName = s.regions.firstOrNull { it.id == order.regionId }?.name ?: "Регіон ${order.regionId}"
                    val projectName = when (order.type) {
                        EnergyProjectType.OIL_WELL -> "Нафтова свердловина"
                        EnergyProjectType.GAS_WELL -> "Газова свердловина"
                        EnergyProjectType.OFFSHORE_OIL_PLATFORM -> "Морська нафтовидобувна платформа"
                        EnergyProjectType.OFFSHORE_GAS_PLATFORM -> "Морська газовидобувна платформа"
                        EnergyProjectType.REFINERY -> "НПЗ"
                        EnergyProjectType.HOUSING -> "Житловий комплекс"
                    }
                    "$projectName — $regionName, залишилось ${order.daysLeft} дн."
                }
                setTextColor(Color.parseColor("#93C5FD")); textSize = 12f; setPadding(0, 0, 0, 10)
            })
        }

        list.addView(TextView(ctx).apply {
            text = "Експорт: $${String.format("%.2f", s.exportBln)}B/міс | Доходи: ${String.format("%.1f", s.monthlyIncome)} млрд | Витрати: ${String.format("%.1f", s.monthlyExpenses)} млрд$btcHeader"
            setTextColor(Color.parseColor("#FDE047")); textSize = 13f; setPadding(0, 0, 0, 12)
        })
        list.addView(Button(ctx).apply {
            text = Loc.t("nbu_intervene")
            setOnClickListener { Toast.makeText(ctx, EconomyEngine.nbuIntervention(s), Toast.LENGTH_SHORT).show(); onUpdate(); onRefreshTab() }
        })
        list.addView(Button(ctx).apply {
            text = Loc.t("print_money")
            setOnClickListener { Toast.makeText(ctx, EconomyEngine.printMoney(s), Toast.LENGTH_SHORT).show(); onUpdate(); onRefreshTab() }
        })

        s.industries.forEach { ind ->
            val card = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.parseColor("#1E293B")); setPadding(18, 14, 18, 14)
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 10, 0, 10) }
            }
            val title = EconomyEngine.getDynamicIndustryName(s, ind)
            val buildTime = EconomyEngine.getBuildDurationDays(ind.id)
            val inProgress = EconomyEngine.activeConstructions.filter { it.industryId == ind.id }
            val buildStatus = if (inProgress.isNotEmpty()) {
                val minDays = inProgress.minOf { it.daysLeft }
                "\n🔨 В розробці / будується: ${inProgress.size} од. (найближчий: $minDays дн.)"
            } else ""

            card.addView(TextView(ctx).apply {
                text = "$title\nПрацює: ${ind.count} | Ціна: ${ind.costBln} млрд | Термін буд.: $buildTime дн.$buildStatus"
                setTextColor(Color.WHITE); textSize = 14f
            })
            val isLockedCrypto = (ind.id == 7 && s.year < 2009)
            card.addView(Button(ctx).apply {
                text = if (isLockedCrypto) "🔒 Доступно з 2009 року" else "🔨 Закласти будівництво ($buildTime дн.)"
                isEnabled = !isLockedCrypto
                setOnClickListener { Toast.makeText(ctx, EconomyEngine.buyIndustry(s, ind), Toast.LENGTH_SHORT).show(); onUpdate(); onRefreshTab() }
            })
            list.addView(card)
        }
        return ScrollView(ctx).apply { addView(list) }
    }

    fun buildRadaAndRoleTab(ctx: Context, s: GameState, onUpdate: () -> Unit, onRefreshTab: () -> Unit): View =
        UiTabsPart2.buildRadaAndRoleTab(ctx, s, onUpdate, onRefreshTab)

    fun buildElectionsTab(ctx: Context, s: GameState, onUpdate: () -> Unit, onRefreshTab: () -> Unit): View {
        val list = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; setPadding(20, 16, 20, 20) }
        list.addView(TextView(ctx).apply {
            text = if (s.isAtWar) "ВОЄННИЙ СТАН: Вибори заморожено! Ворог витрачає 3% бюджету на антипропаганду."
            else "МИРНИЙ ЧАС: Вибори кожні 5 років (залишилось ${s.daysUntilPresElection} дн.)."
            setTextColor(Color.parseColor("#FDE047")); textSize = 13f; setPadding(0, 0, 0, 12)
        })

        s.candidates.sortedByDescending { it.popularity }.forEach { cand ->
            val isProRus = cand.proRussiaVector >= 35
            val cleanName = cand.name.substringBefore(" / ")
            val card = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundColor(Color.parseColor(if (isProRus) "#3B1D2A" else "#1E293B"))
                setPadding(18, 14, 18, 14)
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 0, 12) }
            }
            val warn = if (isProRus) " [⚠️ Проросійський]" else ""
            card.addView(TextView(ctx).apply {
                text = "$cleanName$warn — ${String.format("%.1f", cand.popularity)}%\n${cand.role}"
                setTextColor(Color.WHITE); textSize = 14f
            })

            val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
            row.addView(Button(ctx).apply {
                text = Loc.t("dossier"); textSize = 11f
                setOnClickListener {
                    AlertDialog.Builder(ctx).setTitle(cleanName)
                        .setMessage("${cand.bioAndViews}\n\nПЛЮСИ: ${cand.pros}\n\nМІНУСИ: ${cand.cons}")
                        .setPositiveButton("OK", null).show()
                }
            })
            row.addView(Button(ctx).apply {
                text = Loc.t("support"); textSize = 11f
                setOnClickListener { PoliticsEngine.campaignCandidate(s, cand, true); onUpdate(); onRefreshTab() }
            })
            row.addView(Button(ctx).apply {
                text = Loc.t("condemn"); textSize = 11f
                setOnClickListener { PoliticsEngine.campaignCandidate(s, cand, false); onUpdate(); onRefreshTab() }
            })
            card.addView(row)
            list.addView(card)
        }
        return ScrollView(ctx).apply { addView(list) }
    }

    fun buildLogsTab(ctx: Context, s: GameState): View {
        val tv = TextView(ctx).apply { text = s.logs.joinToString("\n\n"); setTextColor(Color.WHITE); textSize = 13f; setPadding(20, 20, 20, 20) }
        return ScrollView(ctx).apply { addView(tv) }
    }
}
