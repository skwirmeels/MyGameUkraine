package com.tuman.parliament

import android.app.AlertDialog
import android.content.Context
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

        // 1. Сначала проверяем исторические события конкретного года/месяца
        val hist = EventsData.getHistoricalEvent(s, triggeredIds)
        if (hist != null) {
            triggeredIds.add(hist.id)
            pendingEvent = hist
            return
        }

        // 2. Случайные события из пула на 200+ уникальных кейсов (примерно раз в 2-3 месяца)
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

        val optionTitles = ev.options.map { it.label }.toTypedArray()
        AlertDialog.Builder(ctx)
            .setTitle(ev.title)
            .setMessage(ev.description)
            .setCancelable(false)
            .setItems(optionTitles) { _, which ->
                val resultLog = ev.options[which].effect(s)
                s.addLog("📰 ПОДІЯ: $resultLog")
                s.speed = if (prevSpeed == 0) 1 else prevSpeed
                onResolved()
            }
            .show()
    }
}
