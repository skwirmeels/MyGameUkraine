package com.tuman.parliament

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.view.View
import android.widget.*

object UiTabsPart2 {
    fun showWorldAndNatoDialog(ctx: Context, s: GameState, onUpdate: () -> Unit, onRefreshTab: () -> Unit) {
        if (WorldRepository.countries.isEmpty()) WorldRepository.reset()
        val scroll = ScrollView(ctx)
        val box = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0F172A"))
            setPadding(24, 20, 24, 20)
        }

        val natoStatus = if (WorldRepository.ukraineInNato) "✅ УКРАЇНА В БЛОЦІ НАТО (Стаття 5 активна)"
                         else "❌ Україна поза НАТО (потрібен проєвропейський президент, корупція <35%, НАБУ >115%)"
        val eraWarn = if (WorldRepository.isUsaToughEra(s.year))
            "\n⚠️ Період 2018–2028: Відносини зі США -10%, ціни на зброю США +15%, економіка РФ біля 0%."
        else "\n📉 Економіка РФ у хронічному мінусі, рубль постійно падає."

        box.addView(TextView(ctx).apply {
            text = "🌐 СТАТУС: $natoStatus\n" +
                   "💱 Курси: 1$ = ${String.format("%.2f", s.usdRate)} грн | 1€ = ${String.format("%.2f", s.eurRate)} грн | Золото: $${WorldRepository.goldPriceUsd.toInt()}/oz | 1 грн = ${String.format("%.2f", WorldRepository.rubPerUah)} RUB$eraWarn"
            setTextColor(Color.parseColor("#FDE047"))
            textSize = 12.5f
            setPadding(0, 0, 0, 12)
        })

        if (!WorldRepository.ukraineInNato) {
            box.addView(Button(ctx).apply {
                text = "🌐 ПОДАТИ ЗАЯВКУ НА ВСТУП ДО АЛЬЯНСУ НАТО"
                setBackgroundColor(Color.parseColor("#1D4ED8"))
                setTextColor(Color.WHITE)
                setOnClickListener {
                    Toast.makeText(ctx, WorldRepository.applyForNato(s), Toast.LENGTH_LONG).show()
                    onUpdate(); onRefreshTab()
                }
            })
        }

        box.addView(TextView(ctx).apply {
            text = "\n🛡️ РИНОК ОЗБРОЄННЯ ТА ППО (Купівля виключно за $ або € із ЗВР: $${String.format("%.1f", s.fxReservesBln)}B):"
            setTextColor(Color.parseColor("#38BDF8"))
            textSize = 13.5f
            setPadding(0, 10, 0, 6)
        })

        WorldRepository.marketItems.forEach { item ->
            val price = WorldRepository.getEffectiveItemPrice(s, item)
            val card = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundColor(Color.parseColor("#1E293B"))
                setPadding(14, 10, 14, 10)
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    setMargins(0, 0, 0, 8)
                }
            }
            val lockTxt = if (s.year < item.minYear) " [🔒 з ${item.minYear} р.]" else " [На складі/в армії: ${item.stockCount}]"
            card.addView(TextView(ctx).apply {
                text = "${item.name}$lockTxt\nПродавець: ${item.sellerLabel} | Ціна: $price млрд ${item.currency}"
                setTextColor(Color.WHITE); textSize = 12f
            })
            card.addView(Button(ctx).apply {
                text = "Купити за $price млрд ${item.currency}"
                textSize = 11f
                isEnabled = s.year >= item.minYear
                setOnClickListener {
                    Toast.makeText(ctx, WorldRepository.buyMilitaryItem(s, item), Toast.LENGTH_LONG).show()
                    onUpdate(); onRefreshTab()
                }
            })
            box.addView(card)
        }

        box.addView(TextView(ctx).apply {
            text = "\n🌍 ДЕРЖАВИ СВІТУ (Економіка, НАТО, Відносини та Видача кредитів Україною):"
            setTextColor(Color.parseColor("#86EFAC"))
            textSize = 13.5f
            setPadding(0, 12, 0, 6)
        })

        WorldRepository.countries.forEach { c ->
            val card = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundColor(Color.parseColor(if (c.isAtWarWithUkraine) "#450A0A" else "#1E293B"))
                setPadding(14, 10, 14, 10)
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    setMargins(0, 0, 0, 8)
                }
            }
            val natoTag = if (c.isNato) " [🌐 НАТО]" else ""
            val warTag = if (c.isAtWarWithUkraine) " [⚔️ ВІЙНА З УКРАЇНОЮ]" else ""
            val loanTag = if (c.loanFromUkraineBln > 0.1) "\n💰 Борг Україні: ${String.format("%.1f", c.loanFromUkraineBln)} млрд грн" else ""
            val growthStr = "${if (c.gdpGrowthPct >= 0) "+" else ""}${String.format("%.1f", c.gdpGrowthPct)}%"

            card.addView(TextView(ctx).apply {
                text = "${c.flag} ${c.name}$natoTag$warTag — Відносини: ${c.relationToUkraine}\n" +
                       "Лідер: ${c.leader} | ВВП: $${c.gdpBln.toInt()}B ($growthStr) | Інфл: ${String.format("%.1f", c.inflationPct)}% | Армія: ${c.armyPower}$loanTag"
                setTextColor(Color.WHITE); textSize = 12f
            })

            if (c.id != "russia" && !c.isAtWarWithUkraine) {
                card.addView(Button(ctx).apply {
                    text = "🏦 Видати кредит 5 млрд грн під 18% (+відносини)"
                    textSize = 10.5f
                    setOnClickListener {
                        Toast.makeText(ctx, WorldRepository.giveLoanToCountry(s, c, 5.0), Toast.LENGTH_LONG).show()
                        onUpdate(); onRefreshTab()
                    }
                })
            }
            box.addView(card)
        }

        scroll.addView(box)
        AlertDialog.Builder(ctx)
            .setTitle("🌍 Світ, НАТО та Міжнародний ринок")
            .setView(scroll)
            .setPositiveButton("Закрити", null)
            .show()
    }

    fun buildRadaAndRoleTab(ctx: Context, s: GameState, onUpdate: () -> Unit, onRefreshTab: () -> Unit): View {
        val list = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; setPadding(20, 16, 20, 20) }

        val saveRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        saveRow.addView(Button(ctx).apply {
            text = "💾 Зберегти гру"; textSize = 11f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener { Toast.makeText(ctx, DiplomacyAndSave.saveGame(ctx, s), Toast.LENGTH_SHORT).show() }
        })
        saveRow.addView(Button(ctx).apply {
            text = "📂 Завантажити"; textSize = 11f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener { Toast.makeText(ctx, DiplomacyAndSave.loadGame(ctx, s), Toast.LENGTH_SHORT).show(); onUpdate(); onRefreshTab() }
        })
        list.addView(saveRow)

        list.addView(Button(ctx).apply {
            text = "🌍 ВІДНОСИНИ КРАЇН, БЛОК НАТО, КРЕДИТИ ІНШИМ КРАЇНАМ ТА РИНОК ППО ($/€)"
            setBackgroundColor(Color.parseColor("#0F766E"))
            setTextColor(Color.WHITE)
            textSize = 11.5f
            setOnClickListener { showWorldAndNatoDialog(ctx, s, onUpdate, onRefreshTab) }
        })

        // Очередь законов в процессе (Рада -> Подпись Президента -> Вето)
        if (LegislativePipeline.queue.isNotEmpty()) {
            list.addView(TextView(ctx).apply {
                text = "\n📜 ЗАКОНОПРОЄКТИ В ПРОЦЕСІ РОЗГЛЯДУ (${LegislativePipeline.queue.size}):"
                setTextColor(Color.parseColor("#38BDF8")); textSize = 13.5f; setPadding(0, 8, 0, 4)
            })
            LegislativePipeline.queue.toList().forEach { leg ->
                val card = LinearLayout(ctx).apply {
                    orientation = LinearLayout.VERTICAL
                    setBackgroundColor(Color.parseColor(if (leg.stage == BillStage.VETOED) "#450A0A" else "#1E293B"))
                    setPadding(14, 10, 14, 10)
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 4, 0, 4) }
                }
                val statusStr = when (leg.stage) {
                    BillStage.IN_RADA -> "⏳ На голосуванні в Раді (залишилось: ${leg.daysLeft} дн.)"
                    BillStage.AWAITING_PRESIDENT -> "✍️ Чекає на підпис Президента (залишилось: ${leg.daysLeft} дн.)"
                    BillStage.VETOED -> "🚫 ВЕТО ПРЕЗИДЕНТА: ${leg.vetoReason}"
                }
                card.addView(TextView(ctx).apply {
                    text = "${leg.title} (${leg.author})\n$statusStr"
                    setTextColor(Color.WHITE); textSize = 12f
                })
                if (leg.stage == BillStage.VETOED && s.isInRada) {
                    card.addView(Button(ctx).apply {
                        text = "🔥 Подолати вето Президента (300+ голосів)"
                        setBackgroundColor(Color.parseColor("#B45309"))
                        textSize = 10.5f
                        setOnClickListener {
                            Toast.makeText(ctx, LegislativePipeline.overrideVeto(s, leg), Toast.LENGTH_LONG).show()
                            onUpdate(); onRefreshTab()
                        }
                    })
                }
                list.addView(card)
            }
        }

        val bill = s.activeExternalBill
        if (s.isInRada && bill != null) {
            val billCard = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.parseColor("#312E81")); setPadding(20, 16, 20, 16)
layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 10, 0, 10) }
}
billCard.addView(TextView(ctx).apply {
text = "📜 ЗАКОНОПРОЄКТ ВІД: ${bill.author}\n«${bill.title}»"
setTextColor(Color.WHITE); textSize = 15f
})
val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
row.addView(Button(ctx).apply {
text = "✅ ПІДТРИМАТИ"; layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
setOnClickListener { Toast.makeText(ctx, PoliticsEngine.voteExternalBill(s, true), Toast.LENGTH_SHORT).show(); onUpdate(); onRefreshTab() }
})
row.addView(Button(ctx).apply {
text = "❌ ВІДХИЛИТИ (СКАСУВАТИ)"; layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
setOnClickListener { Toast.makeText(ctx, PoliticsEngine.voteExternalBill(s, false), Toast.LENGTH_SHORT).show(); onUpdate(); onRefreshTab() }
})
billCard.addView(row)
list.addView(billCard)
}
val costRada = SwampBribes.getDynamicBribeCost(s, SwampBribes.getTargetBaseCost(0)).toInt()
val costMedia = SwampBribes.getDynamicBribeCost(s, SwampBribes.getTargetBaseCost(1)).toInt()
val costParty = SwampBribes.getDynamicBribeCost(s, SwampBribes.getTargetBaseCost(2)).toInt()
val costRaid = SwampBribes.getDynamicBribeCost(s, 28.0).toInt()
list.addView(TextView(ctx).apply {
text = "\n₽ ТІНЬОВІ ПІДКУПИ (Баланс: ${CrisesAndSwamp.swampRubles.toInt()} млрд ₽):"
setTextColor(Color.parseColor("#FCA5A5")); textSize = 13f; setPadding(0, 8, 0, 6)
})
val bribeRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
bribeRow.addView(Button(ctx).apply {
text = "Рада (${costRada}₽)"; textSize = 10f
layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
setOnClickListener { Toast.makeText(ctx, SwampBribes.attemptBribe(s, 0), Toast.LENGTH_LONG).show(); onUpdate(); onRefreshTab() }
})
bribeRow.addView(Button(ctx).apply {
text = "ЗМІ (${costMedia}₽)"; textSize = 10f
layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
setOnClickListener { Toast.makeText(ctx, SwampBribes.attemptBribe(s, 1), Toast.LENGTH_LONG).show(); onUpdate(); onRefreshTab() }
})
bribeRow.addView(Button(ctx).apply {
text = "Партія (${costParty}₽)"; textSize = 10f
layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
setOnClickListener { Toast.makeText(ctx, SwampBribes.attemptBribe(s, 2), Toast.LENGTH_LONG).show(); onUpdate(); onRefreshTab() }
})
list.addView(bribeRow)
list.addView(TextView(ctx).apply {
text = "\n🚓 СІЗО ТА ОБЛАВИ НАБУ / СБУ (Хто зараз сидить: ${CrisesAndSwamp.inmates.size}):"
setTextColor(Color.parseColor("#93C5FD")); textSize = 14f; setPadding(0, 10, 0, 6)
})
list.addView(Button(ctx).apply {
text = "🕵️ Замовити облаву СБУ/ДБР на конкурента (${costRaid} млрд ₽)"
setBackgroundColor(Color.parseColor("#1E3A8A")); textSize = 11f
setOnClickListener { Toast.makeText(ctx, SwampBribes.orderRaidOnRival(s), Toast.LENGTH_LONG).show(); onUpdate(); onRefreshTab() }
})
if (CrisesAndSwamp.inmates.isEmpty()) {
list.addView(TextView(ctx).apply {
text = "У СІЗО зараз порожньо — антикорупційні органи готують нові обшуки."
setTextColor(Color.parseColor("#94A3B8")); textSize = 12f; setPadding(0, 6, 0, 8)
})
} else {
CrisesAndSwamp.inmates.toList().forEach { inmate ->
val bailCost = SwampBribes.getDynamicBribeCost(s, inmate.baseBailRub).toInt()
val inmateCard = LinearLayout(ctx).apply {
orientation = LinearLayout.VERTICAL
setBackgroundColor(Color.parseColor("#1E293B"))
setPadding(16, 12, 16, 12)
layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
setMargins(0, 6, 0, 6)
}
}
inmateCard.addView(TextView(ctx).apply {
text = "🔒 ${inmate.name} — ${inmate.role}\nСтаття: ${inmate.crime} | Залишилось: ${inmate.daysLeft} дн."
setTextColor(Color.WHITE); textSize = 12f
})
inmateCard.addView(Button(ctx).apply {
text = "⚖️ Внести заставу в Печерському суді (${bailCost} млрд ₽)"
textSize = 10f
setOnClickListener {
Toast.makeText(ctx, SwampBribes.bailOutInmate(s, inmate), Toast.LENGTH_LONG).show()
onUpdate(); onRefreshTab()
}
})
list.addView(inmateCard)
}
}
list.addView(TextView(ctx).apply {
text = "\n🌍 КРЕДИТИ ДЛЯ УКРАЇНИ ТА ІМПІЧМЕНТ:"
setTextColor(Color.parseColor("#FDE047")); textSize = 14f; setPadding(0, 8, 0, 6)
})
list.addView(Button(ctx).apply {
text = "💵 Цільовий кредит 30 млрд грн на розвиток (без умов)"; textSize = 11f
setOnClickListener { Toast.makeText(ctx, DiplomacyAndSave.takeDevelopmentLoan(s), Toast.LENGTH_SHORT).show(); onUpdate() }
})
list.addView(Button(ctx).apply {
text = "💶 Великий транш ЄС/МВФ €25 млрд у ЗВР (вимагає НАБУ >115%)"; textSize = 11f
setOnClickListener { Toast.makeText(ctx, DiplomacyAndSave.takeLargeImfTranche(s), Toast.LENGTH_LONG).show(); onUpdate() }
})
if (s.isAtWar) {
list.addView(Button(ctx).apply {
text = "🚀 Запросити ленд-ліз (зброя та БПЛА від США/ЄС)"; textSize = 11f
setOnClickListener { Toast.makeText(ctx, DiplomacyAndSave.requestLendLease(s), Toast.LENGTH_SHORT).show(); onUpdate() }
})
}
if (s.isInRada) {
list.addView(Button(ctx).apply {
text = "⚖️ ОГОЛОСИТИ ІМПІЧМЕНТ ПРЕЗИДЕНТУ В РАДІ"
setBackgroundColor(Color.parseColor("#7F1D1D")); textSize = 11f
setOnClickListener { Toast.makeText(ctx, DiplomacyAndSave.initiateImpeachment(s), Toast.LENGTH_LONG).show(); onUpdate(); onRefreshTab() }
})
}
UiTabsPart3.appendRoleOligarchsAndParties(ctx, list, s, onUpdate, onRefreshTab)
return ScrollView(ctx).apply { addView(list) }
}
}
