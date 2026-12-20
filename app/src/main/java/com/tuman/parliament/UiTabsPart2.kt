package com.tuman.parliament

import android.content.Context
import android.graphics.Color
import android.view.View
import android.widget.*

object UiTabsPart2 {
    fun buildRadaAndRoleTab(ctx: Context, s: GameState, onUpdate: () -> Unit, onRefreshTab: () -> Unit): View {
        val availableParties = PartiesRepository.getAvailableParties(s.year)
        if (OligarchsRepository.clans.isEmpty()) OligarchsRepository.initClans()

        val list = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; setPadding(20, 16, 20, 20) }

        // Кнопки Сохранить / Загрузить игру в память телефона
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

        // Входящий законопроект от президента или других фракций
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

        // Дипломатия, целевые кредиты, транши МВФ и Импичмент
        list.addView(TextView(ctx).apply {
            text = "\n🌍 КРЕДИТИ, ДИПЛОМАТІЯ ТА ІМПІЧМЕНТ:"
            setTextColor(Color.parseColor("#FDE047")); textSize = 14f; setPadding(0, 8, 0, 6)
        })
        list.addView(Button(ctx).apply {
            text = "💵 Цільовий кредит 30 млрд грн на розвиток (без умов)"
            textSize = 11f
            setOnClickListener { Toast.makeText(ctx, DiplomacyAndSave.takeDevelopmentLoan(s), Toast.LENGTH_SHORT).show(); onUpdate() }
        })
        list.addView(Button(ctx).apply {
            text = "💶 Великий транш ЄС/МВФ €25 млрд у ЗВР (вимагає НАБУ >115%)"
            textSize = 11f
            setOnClickListener { Toast.makeText(ctx, DiplomacyAndSave.takeLargeImfTranche(s), Toast.LENGTH_LONG).show(); onUpdate() }
        })
        if (s.isAtWar) {
            list.addView(Button(ctx).apply {
                text = "🚀 Запросити ленд-ліз (зброя та БПЛА від США/ЄС)"
                textSize = 11f
                setOnClickListener { Toast.makeText(ctx, DiplomacyAndSave.requestLendLease(s), Toast.LENGTH_SHORT).show(); onUpdate() }
            })
        }
        if (s.isInRada) {
            list.addView(Button(ctx).apply {
                text = "⚖️ ОГОЛОСИТИ ІМПІЧМЕНТ ПРЕЗИДЕНТУ В РАДІ"
                setBackgroundColor(Color.parseColor("#7F1D1D"))
                textSize = 11f
                setOnClickListener { Toast.makeText(ctx, DiplomacyAndSave.initiateImpeachment(s), Toast.LENGTH_LONG).show(); onUpdate(); onRefreshTab() }
            })
        }

        // Статус игрока и фракции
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
                text = "⚖️ Відкупитися через Печерський суд (-15 млрд тіньових)"
                setBackgroundColor(Color.parseColor("#B45309"))
                setOnClickListener { Toast.makeText(ctx, OligarchsRepository.bailPlayerViaPechersk(s), Toast.LENGTH_LONG).show(); onUpdate(); onRefreshTab() }
            })
        }

        // Олигархи и взятки
        list.addView(TextView(ctx).apply {
            text = "\n💼 ОЛІГАРХІЧНІ КЛАНИ (Тіньовий кеш: ${String.format("%.1f", s.personalShadowMoney)} млрд):"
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
                    text = "💰 Хабар (+10 млрд)"; textSize = 10.5f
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

        // Создание своей партии и список 50 партий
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
