package com.tuman.parliament

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.widget.*

object UiTabsPart3 {
    fun appendRoleOligarchsAndParties(
        ctx: Context,
        list: LinearLayout,
        s: GameState,
        onUpdate: () -> Unit,
        onRefreshTab: () -> Unit
    ) {
        val availableParties = PartiesRepository.getAvailableParties(s.year)
        if (OligarchsRepository.clans.isEmpty()) OligarchsRepository.initClans()

        val currentParty = PartiesRepository.getPlayerParty()
        val avgFear = PartiesRepository.getAverageRadaFear()
        val fearTag = if (avgFear >= 15) " | 😨 Страх втратити мандат: $avgFear%" else ""

        list.addView(TextView(ctx).apply {
            text = if (s.isInRada)
                "\n🏛 ВЕРХОВНА РАДА | Спікер: ${PartiesRepository.speakerName}\n" +
                "Більшість: ${PartiesRepository.coalitionName}$fearTag\n" +
                "Ваша фракція: ${currentParty.name} (${PartiesRepository.getEffectiveVotes(currentParty)}/${currentParty.seats} місць, стаж: ${PartiesRepository.loyaltyDays} дн.)\n" +
                "Втома від популізму: ${PoliticsEngine.populismFatigue.toInt()}% | До виборів: ${s.daysUntilRadaElection} дн."
            else
                "\n📢 Ви ПОЗА РАДОЮ (до виборів: ${s.daysUntilRadaElection} дн.). Оберіть професію:"
            setTextColor(Color.parseColor("#93C5FD")); textSize = 13f; setPadding(0, 10, 0, 8)
        })

        if (s.isInRada) {
            val trustRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
            trustRow.addView(Button(ctx).apply {
                text = "🎤 Округ (-2 млрд)"; textSize = 10f
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                setOnClickListener {
                    Toast.makeText(ctx, PoliticsEngine.holdConstituencyMeeting(s), Toast.LENGTH_SHORT).show()
                    onUpdate(); onRefreshTab()
                }
            })
            trustRow.addView(Button(ctx).apply {
                text = "📢 Викриття в Раді"; textSize = 10f
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                setOnClickListener {
                    Toast.makeText(ctx, PoliticsEngine.antiCorruptionSpeechInRada(s), Toast.LENGTH_LONG).show()
                    onUpdate(); onRefreshTab()
                }
            })
            list.addView(trustRow)

            list.addView(Button(ctx).apply {
                text = "🤝 Передати 5 млрд власних коштів на народ / ЗСУ (+довіра)"
                textSize = 10.5f
                setOnClickListener {
                    Toast.makeText(ctx, PoliticsEngine.donatePersonalCashToPublic(s), Toast.LENGTH_SHORT).show()
                    onUpdate(); onRefreshTab()
                }
            })
        }

        if (s.isInRada && currentParty.id != "independent") {
            list.addView(Button(ctx).apply {
                text = "🤝 Зібрати свою коаліцію навколо «${currentParty.name}» (226+ гол.)"
                setBackgroundColor(Color.parseColor("#1D4ED8"))
                textSize = 11f
                setOnClickListener {
                    Toast.makeText(ctx, PartiesRepository.formPlayerCoalition(s), Toast.LENGTH_LONG).show()
                    onUpdate(); onRefreshTab()
                }
            })
        }

        if (currentParty.id != "independent") {
            if (currentParty.courseChanged) {
                list.addView(TextView(ctx).apply {
                    text = "⚠️ УВАГА: ${currentParty.scandalText}"
                    setTextColor(Color.parseColor("#FCA5A5")); textSize = 13f
                })
            }
            list.addView(Button(ctx).apply {
                text = "🔥 Засудити курс і вийти з партії «${currentParty.name}»"
                setBackgroundColor(Color.parseColor("#991B1B"))
                setOnClickListener { Toast.makeText(ctx, PartiesRepository.condemnAndLeaveParty(s), Toast.LENGTH_LONG).show(); onUpdate(); onRefreshTab() }
            })
        }

        if (!s.isInRada) {
            val profs = listOf(1 to "Спостерігач (чекати виборів)", 2 to "Розслідувач корупції (аналог ФБК)", 3 to "Провладний пропагандист (+кеш)", 4 to "Організатор Майдану")
            profs.forEach { (id, title) ->
                list.addView(Button(ctx).apply {
                    text = (if (s.playerProfession == id) "▶ " else "") + title
                    setOnClickListener { s.playerProfession = id; onRefreshTab() }
                })
            }
            list.addView(Button(ctx).apply {
                text = "ВИКОНАТИ ДІЮ ЗА ПРОФЕСІЄЮ"
                setBackgroundColor(Color.parseColor("#2563EB"))
                setOnClickListener { Toast.makeText(ctx, PoliticsEngine.performOutsideAction(s), Toast.LENGTH_LONG).show(); onUpdate(); onRefreshTab() }
            })
        }

        if (s.isImprisoned) {
            val bailPrice = OligarchsRepository.getDynamicPecherskBail(s).toInt()
            list.addView(Button(ctx).apply {
                text = "⚖️ Відкупитися через Печерський суд (-$bailPrice млрд болотної валюти ₽)"
                setBackgroundColor(Color.parseColor("#B45309"))
                setOnClickListener { Toast.makeText(ctx, OligarchsRepository.bailPlayerViaPechersk(s), Toast.LENGTH_LONG).show(); onUpdate(); onRefreshTab() }
            })
        }

        list.addView(TextView(ctx).apply {
            text = "\n💼 ОЛІГАРХИ УКРАЇНИ (Болотна валюта: ${CrisesAndSwamp.swampRubles.toInt()} млрд ₽):"
            setTextColor(Color.parseColor("#FDE047")); textSize = 14f; setPadding(0, 8, 0, 8)
        })
        OligarchsRepository.clans.forEach { clan ->
            val card = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.parseColor("#1E293B")); setPadding(16, 12, 16, 12)
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 0, 10) }
            }
            val st = if (clan.isJailed) " [🔒 За ґратами]" else " [Капітал: $${clan.wealthBln.toInt()}B | Лояльність: ${clan.loyaltyToPlayer}%]"
            card.addView(TextView(ctx).apply {
                text = "${clan.personName} (${clan.name})$st\nСектор: ${clan.sector}"
                setTextColor(Color.WHITE); textSize = 13f
            })
            val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
            row.addView(Button(ctx).apply {
                text = "📖 Досьє"; textSize = 10f
                setOnClickListener {
                    AlertDialog.Builder(ctx)
                        .setTitle("${clan.personName} — ${clan.name}")
                        .setMessage("СЕКТОР: ${clan.sector}\nКАПІТАЛ: $${clan.wealthBln.toInt()} млрд\n\nІСТОРІЯ ТА ПОЛІТИЧНИЙ ВПЛИВ:\n${clan.bioAndPolitics}")
                        .setPositiveButton("OK", null).show()
                }
            })
            if (!clan.isJailed) {
                val dynBribe = OligarchsRepository.getDynamicOligarchBribe(s, clan).toInt()
                row.addView(Button(ctx).apply {
                    text = "💰 Хабар (+${dynBribe}₽)"; textSize = 10f
                    setOnClickListener { Toast.makeText(ctx, OligarchsRepository.takeBribe(s, clan), Toast.LENGTH_SHORT).show(); onUpdate(); onRefreshTab() }
                })
                row.addView(Button(ctx).apply {
                    text = "⚖️ Посадити"; textSize = 10f
                    setOnClickListener { Toast.makeText(ctx, OligarchsRepository.tryJailOligarch(s, clan), Toast.LENGTH_LONG).show(); onUpdate(); onRefreshTab() }
                })
            }
            card.addView(row)
            list.addView(card)
        }

        val nameInput = EditText(ctx).apply { hint = "Назва вашої нової партії..."; setHintTextColor(Color.GRAY); setTextColor(Color.WHITE) }
        list.addView(nameInput)
        list.addView(Button(ctx).apply {
            text = "⭐ ЗАСНУВАТИ ВЛАСНУ ПАРТІЮ (-15 млрд)"
            setOnClickListener { Toast.makeText(ctx, PartiesRepository.createCustomParty(s, nameInput.text.toString()), Toast.LENGTH_SHORT).show(); onUpdate(); onRefreshTab() }
        })

        list.addView(TextView(ctx).apply {
            text = "\n🏛 ДОСТУПНІ ПАРТІЇ ЕПОХИ (${availableParties.size} із 50):"
            setTextColor(Color.parseColor("#FDE047")); textSize = 14f; setPadding(0, 8, 0, 8)
        })
        availableParties.forEach { party ->
            val factionPeople = PartiesRepository.getDeputiesOfParty(party.id)
            val effectiveSeats = PartiesRepository.getEffectiveVotes(party)

            val card = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundColor(Color.parseColor(if (party.id == PartiesRepository.playerPartyId) "#1E3A8A" else "#1E293B"))
                setPadding(16, 12, 16, 12)
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 0, 10) }
            }

            val topNames = factionPeople.take(4).joinToString(", ") { it.name }

            card.addView(TextView(ctx).apply {
                text = "${party.name} — $effectiveSeats місць (${String.format("%.1f", party.rating)}%)\n" +
                       "${party.ideology}" +
                       if (topNames.isNotEmpty()) "\n👤 Депутати: $topNames..." else ""
                setTextColor(Color.WHITE); textSize = 13f
            })

            val btnRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }

            if (factionPeople.isNotEmpty()) {
                btnRow.addView(Button(ctx).apply {
                    text = "👥 Склад (${factionPeople.size})"; textSize = 11f
setOnClickListener {
val details = factionPeople.joinToString("\n\n") { dep ->
val typeTag = if (dep.isMajoritarian) "Мажоритарник" else "Списочник"
val fearInfo = if (dep.fearLevel >= 20) " | 😨 Страх за мандат: ${dep.fearLevel}%" else ""
"• ${dep.name} [$typeTag]\n  ${dep.roleNote}\n  Підкупність: ${dep.corruptibility}%$fearInfo"
}
AlertDialog.Builder(ctx)
.setTitle("Фракція: ${party.name}")
.setMessage(details)
.setPositiveButton("OK", null)
.show()
}
})
}
if (party.id != PartiesRepository.playerPartyId) {
btnRow.addView(Button(ctx).apply {
text = "Вступити у фракцію"; textSize = 11f
setOnClickListener { Toast.makeText(ctx, PartiesRepository.joinParty(s, party), Toast.LENGTH_SHORT).show(); onUpdate(); onRefreshTab() }
})
}
card.addView(btnRow)
list.addView(card)
}
}
}
