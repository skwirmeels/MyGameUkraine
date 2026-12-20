package com.tuman.parliament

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
        list.addView(TextView(ctx).apply {
            text = if (s.isInRada)
                "\n🏛 Ви в Раді | Фракція: ${currentParty.name} (${currentParty.seats} місць, стаж: ${PartiesRepository.loyaltyDays} дн.)\nДо виборів у Раду: ${s.daysUntilRadaElection} дн."
            else
                "\n📢 Ви ПОЗА РАДОЮ (до виборів: ${s.daysUntilRadaElection} дн.). Оберіть професію:"
            setTextColor(Color.parseColor("#93C5FD")); textSize = 13f; setPadding(0, 10, 0, 10)
        })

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
            list.addView(Button(ctx).apply {
                text = "⚖️ Відкупитися через Печерський суд (-150 млрд болотної валюти ₽)"
                setBackgroundColor(Color.parseColor("#B45309"))
                setOnClickListener { Toast.makeText(ctx, OligarchsRepository.bailPlayerViaPechersk(s), Toast.LENGTH_LONG).show(); onUpdate(); onRefreshTab() }
            })
        }

        list.addView(TextView(ctx).apply {
            text = "\n💼 ОЛІГАРХІЧНІ КЛАНИ (Болотна валюта: ${CrisesAndSwamp.swampRubles.toInt()} млрд ₽):"
            setTextColor(Color.parseColor("#FDE047")); textSize = 14f; setPadding(0, 8, 0, 8)
        })
        OligarchsRepository.clans.forEach { clan ->
            val card = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.parseColor("#1E293B")); setPadding(16, 12, 16, 12)
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 0, 10) }
            }
            val st = if (clan.isJailed) " [🔒 За ґратами]" else " [Капітал: $${clan.wealthBln.toInt()}B | Лояльність: ${clan.loyaltyToPlayer}%]"
            card.addView(TextView(ctx).apply { text = "${clan.name}$st\n${clan.sector}"; setTextColor(Color.WHITE); textSize = 13f })
            if (!clan.isJailed) {
                val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
                row.addView(Button(ctx).apply {
                    text = "💰 Хабар (+100 млрд ₽)"; textSize = 10.5f
                    setOnClickListener { Toast.makeText(ctx, OligarchsRepository.takeBribe(s, clan), Toast.LENGTH_SHORT).show(); onUpdate(); onRefreshTab() }
                })
                row.addView(Button(ctx).apply {
                    text = "⚖️ Посадити (НАБУ/Суд)"; textSize = 10.5f
                    setOnClickListener { Toast.makeText(ctx, OligarchsRepository.tryJailOligarch(s, clan), Toast.LENGTH_LONG).show(); onUpdate(); onRefreshTab() }
                })
                card.addView(row)
            }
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
            val card = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundColor(Color.parseColor(if (party.id == PartiesRepository.playerPartyId) "#1E3A8A" else "#1E293B"))
                setPadding(16, 12, 16, 12)
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 0, 10) }
            }
            card.addView(TextView(ctx).apply {
                text = "${party.name} — ${party.seats} місць (${String.format("%.1f", party.rating)}%)\n${party.ideology}"
                setTextColor(Color.WHITE); textSize = 13f
            })
            if (party.id != PartiesRepository.playerPartyId) {
                card.addView(Button(ctx).apply {
                    text = "Вступити у фракцію"; textSize = 11f
                    setOnClickListener { Toast.makeText(ctx, PartiesRepository.joinParty(s, party), Toast.LENGTH_SHORT).show(); onUpdate(); onRefreshTab() }
                })
            }
            list.addView(card)
        }
    }
}
