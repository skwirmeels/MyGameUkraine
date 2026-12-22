package com.tuman.parliament

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import kotlin.math.max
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

        // 1. Исторические события
        val hist = EventsData.getHistoricalEvent(s, triggeredIds)
        if (hist != null) {
            triggeredIds.add(hist.id)
            // Если Украина уже в НАТО, пропускаем старые ивенты про заявку в Альянс
            if (WorldRepository.ukraineInNato && (
                        hist.soundTheme == "event_nato" ||
                        hist.title.contains("НАТО", ignoreCase = true) ||
                        hist.description.contains("вступ до НАТО", ignoreCase = true)
                    )
            ) {
                return
            }
            pendingEvent = hist
            return
        }

        // 2. Журналистские расследования против самого игрока (за теневой кеш, коррупцию или болотные рубли)
        val suspicion = s.personalShadowMoney * 1.4 + CrisesAndSwamp.swampRubles * 0.45 + s.corruption * 0.5
        if (suspicion > 55.0 && Random.nextFloat() < 0.009f) {
            val scandalId = "player_investigation_${s.year}_${s.month}_${s.day}"
            if (!triggeredIds.contains(scandalId)) {
                triggeredIds.add(scandalId)
                pendingEvent = buildPlayerInvestigationEvent(s)
                return
            }
        }

        // 3. Эксклюзивные события для Украины, которая УЖЕ вступила в НАТО
        if (WorldRepository.ukraineInNato && Random.nextFloat() < 0.006f) {
            val natoMemberEvents = buildNatoMemberEvents().filter { !triggeredIds.contains(it.id) }
            if (natoMemberEvents.isNotEmpty()) {
                val chosenNato = natoMemberEvents.random()
                triggeredIds.add(chosenNato.id)
                pendingEvent = chosenNato
                return
            }
        }

        // 4. Обычные процедурные события (с жестким фильтром против спама про вступление в НАТО)
        if (Random.nextFloat() < 0.014f) {
            val available = getPool().filter { ev ->
                !triggeredIds.contains(ev.id) &&
                (!WorldRepository.ukraineInNato || (
                    !ev.title.contains("НАТО", ignoreCase = true) &&
                    !ev.description.contains("вступ до НАТО", ignoreCase = true) &&
                    !ev.description.contains("Альянс", ignoreCase = true)
                ))
            }
            if (available.isNotEmpty()) {
                val chosen = available.random()
                triggeredIds.add(chosen.id)
                pendingEvent = chosen
            }
        }
    }

    private fun buildPlayerInvestigationEvent(s: GameState): GameEvent {
        val sources = listOf("«Схеми»", "«Бігус.Інфо»", "«Українська правда»", "«Слідство.Інфо»")
        val outlet = sources.random()
        return GameEvent(
            id = "inv_${s.year}_${s.month}_${Random.nextInt(1000, 9999)}",
            title = "🔍 РОЗСЛІДУВАННЯ $outlet ПРОТИ ВАС!",
            description = "Журналісти-розслідувачі $outlet оприлюднили сюжет про ваші тіньові статки (${s.personalShadowMoney.toInt()} млрд), офшори та кулуарні домовленості з олігархами! Мільйони переглядів у мережі.",
            soundTheme = "event_raid",
            options = listOf(
                GameEventOption("📢 Запустити контрпропаганду та спростування в медіа") { st ->
                    val counterProp = st.budgetItems[22].allocation
                    val stateTv = st.budgetItems[20].allocation
                    if (counterProp >= 120f || stateTv >= 125f) {
                        PoliticsEngine.shiftTrust(st, 1.5f)
                        "Ваша медіамашина перебила сюжет $outlet! Рейтинг витримав удар (+1.5% довіри)."
                    } else {
                        PoliticsEngine.shiftDistrust(st, 7.0f)
                        "Виправдання прозвучали слабко (потрібна Контрпропаганда >120%). Недовіра зросла на +7%!"
                    }
                },
                GameEventOption("💰 Занести власникам телеканалів за зняття теми (-22 млрд ₽)") { st ->
                    if (CrisesAndSwamp.swampRubles >= 22.0) {
                        CrisesAndSwamp.swampRubles -= 22.0
                        "Власники медіагруп заблокували згадки про розслідування в телемарафоні (-22 млрд ₽)."
                    } else {
                        PoliticsEngine.shiftDistrust(st, 10.0f)
                        "Не вистачило болотної валюти на підкуп ЗМІ — скандал розгорівся на всю країну! Недовіра +10%."
                    }
                },
                GameEventOption("⚖️ Передати матеріали до НАБУ для показової перевірки (-5 млрд тіньових)") { st ->
                    st.personalShadowMoney = max(0.0, st.personalShadowMoney - 5.0)
                    st.corruption = max(5f, st.corruption - 2.0f)
                    PoliticsEngine.shiftTrust(st, 2.0f)
                    "Ви добровільно відкрили декларації та повернули 5 млрд — суспільство оцінило крок (+2% довіри)."
                }
            )
        )
    }

    private fun buildNatoMemberEvents(): List<GameEvent> = listOf(
        GameEvent(
            "nato_member_1",
            "🌐 САМІТ НАТО: СТАНДАРТ 2.5% ВВП НА ОБОРОНУ",
            "Як повноправний член НАТО, Україна отримала запит від союзників по Альянсу щодо збільшення фінансування спільної протиповітряної оборони східного флангу.",
            "event_nato",
            listOf(
                GameEventOption("Підтримати ініціативу Альянсу (-8 млрд грн, +відносини з НАТО)") { st ->
                    st.treasuryBln -= 8.0
                    st.budgetItems[0].allocation = min(300f, st.budgetItems[0].allocation + 10f)
                    WorldRepository.countries.filter { it.isNato }.forEach { it.relationToUkraine = min(100, it.relationToUkraine + 6) }
                    "Союзники по НАТО схвалили внесок України! Оборона +10%, відносини з країнами Альянсу +6."
                },
                GameEventOption("Зберегти поточний бюджет і сфокусуватися на економіці") { st ->
                    st.treasuryBln += 4.0
                    "Ви втримали витрати бюджету в межах норми (+4 млрд грн)."
                }
            )
        ),
        GameEvent(
            "nato_member_2",
            "🛡️ РОЗГОРТАННЯ СПІЛЬНОЇ БАЗИ ППО НАТО В УКРАЇНІ",
            "Командування НАТО пропонує розмістити в західних та центральних областях України постійний контингент інструкторів та радарів раннього попередження.",
            "event_nato",
            listOf(
                GameEventOption("Схвалити розміщення інфраструктури Альянсу (+захист, +довіра)") { st ->
                    PoliticsEngine.shiftTrust(st, 4.0f)
                    st.regions.filter { !it.isOccupied }.take(4).forEach { it.airDefenseBatteries++ }
                    "Бази НАТО розгорнуто! Посилено ППО в 4 областях, довіра +4%."
                },
                GameEventOption("Обмежитися спільними навчаннями без постійних баз") { st ->
                    PoliticsEngine.shiftTrust(st, 1.0f)
                    "Проведено спільні навчання ЗСУ та військ Альянсу."
                }
            )
        )
    )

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

        val finalOptions = ev.options.toMutableList()
        if (finalOptions.size in 1..2) {
            finalOptions.add(
                GameEventOption("⚖️ Зайняти вичікувальну позицію (без різких кроків)") { st ->
                    PoliticsEngine.shiftTrust(st, 0.5f)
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
                    PoliticsEngine.balancePublicOpinion(s)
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
PoliticsEngine.balancePublicOpinion(s)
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
