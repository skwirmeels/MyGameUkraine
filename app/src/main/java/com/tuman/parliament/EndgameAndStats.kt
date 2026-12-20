package com.tuman.parliament

import android.app.AlertDialog
import android.content.Context

object EndgameAndStats {
    var billsPassedCount: Int = 0
    var presidentsServedCount: Int = 1
    var successorsCount: Int = 0

    fun reset() {
        billsPassedCount = 0
        presidentsServedCount = 1
        successorsCount = 0
    }

    // Подробный итоговый отчёт, когда игрок САМ нажимает кнопку завершения игры
    fun showManualEndgameReport(ctx: Context, s: GameState, onRestart: () -> Unit) {
        val yearsPlayed = s.year - 2000
        val party = PartiesRepository.getPlayerParty()

        val statusSummary = when {
            s.capitulationProgress >= 100f -> "Країна під окупацією / капітуляцією, але ви продовжили боротьбу."
            s.isAtWar -> "Країна перебуває у стані війни."
            else -> "Суверенна держава у мирному розвитку."
        }

        val report = """
            📅 Прожито епоху: з 2000 по ${s.year} рік ($yearsPlayed р.)
            🏛 Статус: $statusSummary
            👤 Президент у фіналі: ${s.currentPresident.name} (змінилося президентів: $presidentsServedCount)
            🚩 Ваша фракція: ${party.name} (${party.seats} місць)
            📜 Проведено законів у Раді: $billsPassedCount
            🔄 Політичних наступників: $successorsCount
            
            📊 Економіка та суспільство у фіналі:
            • Населення: ${String.format("%.2f", s.populationMln)} млн
            • Казна: ${String.format("%.1f", s.treasuryBln)} млрд грн | ЗВР: $${String.format("%.1f", s.fxReservesBln)}B
            • Курс USD: ${String.format("%.2f", s.usdRate)} | EUR: ${String.format("%.2f", s.eurRate)}
            • Інфляція: ${String.format("%.1f", s.inflationRate)}% | Корупція: ${s.corruption.toInt()}%
            • Болотна валюта: ${CrisesAndSwamp.swampRubles.toInt()} млрд ₽
            • Довіра / Недовіра: ${s.playerTrust.toInt()}% / ${s.playerDistrust.toInt()}%
        """.trimIndent()

        AlertDialog.Builder(ctx)
            .setTitle("🏁 ПІДСУМКИ ВАШОЇ ЕПОХИ (${s.year} РІК)")
            .setMessage(report)
            .setPositiveButton("Продовжити грати далі", null)
            .setNegativeButton("Почати нову гру (2000 рік)") { _, _ ->
                onRestart()
            }
            .show()
    }
}
