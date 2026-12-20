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
                    orientation = LinearLayout.VERTICAL
                    setBackgroundColor(Color.parseColor("#1E293B"))
                    setPadding(18, 14, 18, 14)
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { setMargins(0, 0, 0, 14) }
                }
                card.addView(TextView(ctx).apply {
                    text = "${item.name}: ${item.allocation.toInt()}%"
                    setTextColor(Color.WHITE); textSize = 14f
                })
                val deltaTv = TextView(ctx).apply {
                    text = "Зміна: 0%"
                    setTextColor(Color.parseColor("#93C5FD")); textSize = 12f
                }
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
        wrapper.addView(catBar)
        wrapper.addView(ScrollView(ctx).apply { addView(listLayout) })
        renderCat(0)
        return wrapper
    }

    fun buildIndustriesTab(ctx: Context, s: GameState, onUpdate: () -> Unit, onRefreshTab: () -> Unit): View {
        val list = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; setPadding(20, 16, 20, 20) }

        list.addView(TextView(ctx).apply {
            text = "Експорт: $${String.format("%.2f", s.exportBln)}B/міс | Доходи: ${String.format("%.1f", s.monthlyIncome)} млрд | Витрати: ${String.format("%.1f", s.monthlyExpenses)} млрд\nКурс Bitcoin (для криптоферм): $${s.btcPriceUsd.toInt()}"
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
            card.addView(TextView(ctx).apply {
                text = "${ind.name}\nКількість: ${ind.count} | Ціна: ${ind.costBln} млрд"
                setTextColor(Color.WHITE); textSize = 14f
            })
            card.addView(Button(ctx).apply {
                text = "Купити / Збудувати"
                setOnClickListener { Toast.makeText(ctx, EconomyEngine.buyIndustry(s, ind), Toast.LENGTH_SHORT).show(); onUpdate(); onRefreshTab() }
            })
            list.addView(card)
        }
        return ScrollView(ctx).apply { addView(list) }
    }

    fun buildRadaAndRoleTab(ctx: Context, s: GameState, onUpdate: () -> Unit, onRefreshTab: () -> Unit): View {
        val list = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; setPadding(20, 16, 20, 20) }

        val bill = s.activeExternalBill
        if (s.isInRada && bill != null) {
            val billCard = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.parseColor("#312E81")); setPadding(20, 16, 20, 16)
            }
            billCard.addView(TextView(ctx).apply {
                text = "НОВИЙ ЗАКОНОПРОЄКТ ВІД: ${bill.author}\n«${bill.title}»"
                setTextColor(Color.WHITE); textSize = 15f
            })
            val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
            row.addView(Button(ctx).apply { text = "✅ ЗА"; setOnClickListener { PoliticsEngine.voteExternalBill(s, true); onUpdate(); onRefreshTab() } })
            row.addView(Button(ctx).apply { text = "❌ ПРОТИ"; setOnClickListener { PoliticsEngine.voteExternalBill(s, false); onUpdate(); onRefreshTab() } })
            billCard.addView(row)
            list.addView(billCard)
        }

        list.addView(TextView(ctx).apply {
            text = if (s.isInRada)
                "Ви чинний депутат Верховної Ради (до виборів у Раду: ${s.daysUntilRadaElection} дн.). Якщо довіра впаде — втратите крісло на 5 років."
            else
                "Ви ПОЗА РАДОЮ (на 5 років, до виборів: ${s.daysUntilRadaElection} дн.). Оберіть позапарламентську професію:"
            setTextColor(Color.parseColor("#93C5FD")); textSize = 13f; setPadding(0, 16, 0, 12)
        })

        if (!s.isInRada) {
            val profs = listOf(
                1 to "Спостерігач (чекати виборів)",
                2 to "Розслідувач корупції (аналог ФБК)",
                3 to "Провладний пропагандист (+кеш)",
                4 to "Організатор Майдану"
            )
            profs.forEach { (id, title) ->
                list.addView(Button(ctx).apply {
                    text = (if (s.playerProfession == id) "▶ " else "") + title
                    setOnClickListener { s.playerProfession = id; onRefreshTab() }
                })
            }
            list.addView(Button(ctx).apply {
                text = "ВИКОНАТИ ДІЮ ЗА ПРОФЕСІЄЮ"
                setBackgroundColor(Color.parseColor("#2563EB"))
                setOnClickListener {
                    Toast.makeText(ctx, PoliticsEngine.performOutsideAction(s), Toast.LENGTH_LONG).show()
                    onUpdate(); onRefreshTab()
                }
            })
        }
        return ScrollView(ctx).apply { addView(list) }
    }

    fun buildElectionsTab(ctx: Context, s: GameState, onUpdate: () -> Unit, onRefreshTab: () -> Unit): View {
        val list = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; setPadding(20, 16, 20, 20) }
        list.addView(TextView(ctx).apply {
            text = if (s.isAtWar) "ВОЄННИЙ СТАН: Вибори заморожено! Ворог витрачає 3% бюджету на антипропаганду."
            else "МИРНИЙ ЧАС: Вибори кожні 5 років (залишилось ${s.daysUntilPresElection} дн.)."
            setTextColor(Color.parseColor("#FDE047")); textSize = 13f; setPadding(0, 0, 0, 12)
        })

        s.candidates.sortedByDescending { it.popularity }.forEach { cand ->
            val isProRus = cand.proRussiaVector >= 35
            val card = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundColor(Color.parseColor(if (isProRus) "#3B1D2A" else "#1E293B"))
                setPadding(18, 14, 18, 14)
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 0, 12) }
            }
            val warn = if (isProRus) " [⚠️ Проросійський]" else ""
            card.addView(TextView(ctx).apply {
                text = "${cand.name}$warn — ${String.format("%.1f", cand.popularity)}%\n${cand.role}"
                setTextColor(Color.WHITE); textSize = 14f
            })

            val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
            row.addView(Button(ctx).apply {
                text = Loc.t("dossier"); textSize = 11f
setOnClickListener {
AlertDialog.Builder(ctx).setTitle(cand.name)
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
val tv = TextView(ctx).apply {
text = s.logs.joinToString("\n\n")
setTextColor(Color.WHITE); textSize = 13f; setPadding(20, 20, 20, 20)
}
return ScrollView(ctx).apply { addView(tv) }
}
}
