package com.tuman.parliament

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import kotlin.math.min
import kotlin.random.Random

data class GameEventOption(
    val label: String,
    val effect: (GameState) -> String
)

data class GameEvent(
    val id: String,
    val title: String,
    val description: String,
    val soundTheme: String,
    val options: List<GameEventOption>
)

object EventsRepository {
    val triggeredIds = mutableSetOf<String>()
    private var proceduralPool: List<GameEvent>? = null
    var pendingEvent: GameEvent? = null

    fun reset() {
        triggeredIds.clear()
        pendingEvent = null
    }

    private fun getPool(): List<GameEvent> {
        if (proceduralPool == null) {
            proceduralPool = EventsData.buildAllProceduralEvents()
        }
        return proceduralPool!!
    }

    fun tickEvents(s: GameState) {
        if (pendingEvent != null) return

        val hist = EventsData.getHistoricalEvent(s, triggeredIds)
        if (hist != null) {
            triggeredIds.add(hist.id)
            pendingEvent = hist
            return
        }

        if (Random.nextFloat() < 0.014f) {
            val available = getPool().filter { !triggeredIds.contains(it.id) }
            if (available.isNotEmpty()) {
                val chosen = available.random()
                triggeredIds.add(chosen.id)
                pendingEvent = chosen
            }
        }
    }

    fun showPendingEventDialogIfNeeded(ctx: Context, s: GameState, onResolved: () -> Unit) {
        val ev = pendingEvent ?: return
        pendingEvent = null
        val prevSpeed = s.speed
        s.speed = 0

        SoundManager.playEventTheme(ev.soundTheme)

        val scroll = ScrollView(ctx)
        val container = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0F172A"))
            setPadding(32, 24, 32, 24)
        }

        container.addView(TextView(ctx).apply {
            text = ev.description
            setTextColor(Color.parseColor("#E2E8F0"))
            textSize = 15f
            setPadding(0, 0, 0, 24)
        })

        // Дополняем до 3 кнопок выбора нейтральной позицией (если вариантов 1 или 2)
        val finalOptions = ev.options.toMutableList()
        if (finalOptions.size in 1..2) {
            finalOptions.add(
                GameEventOption("⚖️ Зайняти вичікувальну позицію (без різких кроків)") { st ->
                    st.playerTrust = min(100f, st.playerTrust + 0.5f)
                    "Ви утрималися від різких заяв, зберігши простір для маневру."
                }
            )
        }

        val dialog = AlertDialog.Builder(ctx)
            .setTitle(ev.title)
            .setView(scroll)
            .setCancelable(false)
            .create()

        if (finalOptions.isEmpty()) {
            container.addView(Button(ctx).apply {
                text = "OK"
                setBackgroundColor(Color.parseColor("#2563EB"))
                setTextColor(Color.WHITE)
                setOnClickListener {
                    dialog.dismiss()
                    s.speed = if (prevSpeed == 0) 1 else prevSpeed
                    onResolved()
                }
            })
        } else {
            val btnColors = listOf("#1D4ED8", "#0F766E", "#334155")
            finalOptions.forEachIndexed { idx, opt ->
                val btn = Button(ctx).apply {
                    text = opt.label
                    setBackgroundColor(Color.parseColor(btnColors[idx % btnColors.size]))
                    setTextColor(Color.WHITE)
                    textSize = 13f
                    isAllCaps = false
                    setPadding(20, 18, 20, 18)
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply {
                        setMargins(0, 0, 0, 14)
                    }
                    setOnClickListener {
                        val resultLog = opt.effect(s)
                        s.addLog("📰 ПОДІЯ: $resultLog")
                        Toast.makeText(ctx, resultLog, Toast.LENGTH_LONG).show()
                        dialog.dismiss()
                        s.speed = if (prevSpeed == 0) 1 else prevSpeed
                        onResolved()
                    }
                }
                container.addView(btn)
            }
        }

        scroll.addView(container)
        dialog.show()
    }
}
