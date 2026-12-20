package com.tuman.parliament

import android.content.Context
import android.graphics.Color
import android.view.View
import android.widget.*

object UiTabsPart2 {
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

        // Блок подкупа за болотную валюту ₽ с 4 рандомными исходами
        list.addView(TextView(ctx).apply {
            text = "\n₽ ТІНЬОВІ ПІДКУПИ ЗА БОЛОТНУ ВАЛЮТУ (Баланс: ${CrisesAndSwamp.swampRubles.toInt()} млрд ₽):"
            setTextColor(Color.parseColor("#FCA5A5")); textSize = 13f; setPadding(0, 8, 0, 6)
        })
        val bribeRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        bribeRow.addView(Button(ctx).apply {
            text = "Підкуп Ради (40₽)"; textSize = 10f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener { Toast.makeText(ctx, SwampBribes.attemptBribe(s, 0), Toast.LENGTH_LONG).show(); onUpdate(); onRefreshTab() }
        })
        bribeRow.addView(Button(ctx).apply {
            text = "Підкуп ЗМІ (40₽)"; textSize = 10f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener { Toast.makeText(ctx, SwampBribes.attemptBribe(s, 1), Toast.LENGTH_LONG).show(); onUpdate(); onRefreshTab() }
        })
        bribeRow.addView(Button(ctx).apply {
            text = "Рейтинг партії (40₽)"; textSize = 10f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener { Toast.makeText(ctx, SwampBribes.attemptBribe(s, 2), Toast.LENGTH_LONG).show(); onUpdate(); onRefreshTab() }
        })
        list.addView(bribeRow)

        list.addView(TextView(ctx).apply {
            text = "\n🌍 КРЕДИТИ, ДИПЛОМАТІЯ ТА ІМПІЧМЕНТ:"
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
