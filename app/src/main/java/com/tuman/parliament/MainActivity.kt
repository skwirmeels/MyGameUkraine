package com.tuman.parliament

import android.app.AlertDialog
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    private val state = GameState()
    private lateinit var mapView: MapView
    private lateinit var statusText: TextView
    private lateinit var contentContainer: FrameLayout
    private lateinit var navButtons: List<Button>
    private var currentTab = 0
    private var gameOverShown = false

    private val handler = Handler(Looper.getMainLooper())
    private val gameLoop = object : Runnable {
        override fun run() {
            if (state.speed > 0 && !state.isGameOver) {
                repeat(state.speed) { WarAndWeather.tickDay(state) }
                SoundManager.isWarMode = state.isAtWar
                updateStatusBar()
                if (currentTab == 0) mapView.invalidate()

                EventsRepository.showPendingEventDialogIfNeeded(this@MainActivity, state) {
                    updateStatusBar()
                    mapView.invalidate()
                    switchTab(currentTab)
                }

                if (state.isGameOver && !gameOverShown) {
                    gameOverShown = true
                    mapView.invalidate()
                    showGameOverDialog()
                }
            }
            handler.postDelayed(this, 850L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0B1120"))
        }

        statusText = TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = 10.5f
            setPadding(18, 12, 18, 12)
            setBackgroundColor(Color.parseColor("#1E293B"))
        }
        root.addView(statusText)

        val controlBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.parseColor("#172033"))
            setPadding(6, 6, 6, 6)
        }
        listOf("⏸" to 0, "▶ x1" to 1, "⏩ x3" to 3).forEach { (label, spd) ->
            controlBar.addView(Button(this).apply {
                text = label
                textSize = 10f
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.85f)
                setOnClickListener { if (!state.isGameOver) { state.speed = spd; updateStatusBar() } }
            })
        }
        controlBar.addView(Button(this).apply {
            text = "🔊"
            textSize = 11f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.7f)
            setOnClickListener {
                SoundManager.isMuted = !SoundManager.isMuted
                text = if (SoundManager.isMuted) "🔇" else "🔊"
            }
        })
        controlBar.addView(Button(this).apply {
            text = "🌍 Світ/НАТО"
            textSize = 9.5f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.3f)
            setOnClickListener {
                UiTabsPart2.showWorldAndNatoDialog(this@MainActivity, state, { updateStatusBar() }, { switchTab(currentTab) })
            }
        })
        controlBar.addView(Button(this).apply {
            text = "⚔️ Воєн. стан"
            textSize = 9.5f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.2f)
            setOnClickListener {
                val res = LegislativePipeline.requestMartialLawVote(state)
                Toast.makeText(this@MainActivity, res, Toast.LENGTH_LONG).show()
                updateStatusBar()
                switchTab(currentTab)
            }
        })
        root.addView(controlBar)

        contentContainer = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        root.addView(contentContainer)

        val bottomNav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.parseColor("#1E293B"))
        }
        navButtons = (0..5).map { idx ->
            Button(this).apply {
                textSize = 9.5f
                setPadding(4, 8, 4, 8)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                setOnClickListener { switchTab(idx) }
            }.also { bottomNav.addView(it) }
        }
        root.addView(bottomNav)

        setContentView(root)
        mapView = MapView(this, state)
        refreshNavLabels()
        updateStatusBar()
        switchTab(0)
        SoundManager.start(this)
        handler.post(gameLoop)
    }

    override fun onResume() {
        super.onResume()
        SoundManager.start(this)
    }

    override fun onPause() {
        super.onPause()
        SoundManager.stop()
    }

    private fun refreshNavLabels() {
        val keys = listOf("tab_front", "tab_econ", "tab_ind", "tab_rada", "tab_elec", "tab_logs")
        navButtons.forEachIndexed { i, btn -> btn.text = Loc.t(keys[i]) }
    }

    private fun showGameOverDialog() {
        AlertDialog.Builder(this)
            .setTitle("КІНЕЦЬ ГРИ — КРАЇНУ ЗДАНО")
            .setMessage(state.gameOverReason)
            .setCancelable(false)
            .setPositiveButton("Нова гра (2000 рік)") { _, _ ->
                state.reset(); gameOverShown = false; updateStatusBar(); mapView.invalidate(); switchTab(0)
            }.show()
    }

    private fun updateStatusBar() {
        val natoTag = if (WorldRepository.ukraineInNato) " | 🌐 НАТО" else ""
        val warTxt = if (state.isAtWar) "⚔️ ВОЄННИЙ СТАН (Вибори заморожено)" else "🕊 МИР (Вибори: ${state.daysUntilPresElection} дн.)"
        val roleTxt = when {
            state.isImprisoned -> "🔒 У В'ЯЗНИЦІ (${state.prisonDaysLeft} дн.)"
            state.isInRada -> "🏛 Депутат Ради"
            else -> "📢 Поза Радою"
        }
        val presCleanName = state.currentPresident.name.substringBefore(" / ")
        val capWarn = if (state.currentPresident.proRussiaVector >= 35)
            "\n⚠️ РИЗИК ЗДАЧІ КРАЇНИ ПРЕЗИДЕНТОМ: ${state.capitulationProgress.toInt()}%!" else ""

        statusText.text =
            "${state.day}.${state.month}.${state.year} | $warTxt | $roleTxt$natoTag\n" +
            "През: $presCleanName | Лад: ${state.regimeName}\n" +
            "Нас: ${String.format("%.2f", state.populationMln)} млн | Поза політикою: ${state.apoliticalRate.toInt()}% | Погода: ${state.weatherStatus}\n" +
            "Казна: ${String.format("%.1f", state.treasuryBln)} млрд | ЗВР: $${String.format("%.1f", state.fxReservesBln)}B | USD: ${String.format("%.2f", state.usdRate)} | EUR: ${String.format("%.2f", state.eurRate)} | Золото: $${WorldRepository.goldPriceUsd.toInt()} | 1₴=${String.format("%.1f", WorldRepository.rubPerUah)}₽ | Інфл: ${String.format("%.1f", state.inflationRate)}%\n" +
            "Корупція: ${state.corruption.toInt()}% | Ненависть: ${state.presidentHatred.toInt()}% | Еко/Рад: ${state.pollutionLevel.toInt()}%/${state.radiationLevel.toInt()}% | Довіра/Недов: ${state.playerTrust.toInt()}%/${state.playerDistrust.toInt()}%$capWarn"
    }

    private fun switchTab(index: Int) {
        currentTab = index
        contentContainer.removeAllViews()
        val view = when (index) {
            0 -> mapView
            1 -> UiTabs.buildEconomy50Tab(this, state) { updateStatusBar() }
            2 -> UiTabs.buildIndustriesTab(this, state, { updateStatusBar() }, { switchTab(2) })
            3 -> UiTabs.buildRadaAndRoleTab(this, state, { updateStatusBar() }, { switchTab(3) })
            4 -> UiTabs.buildElectionsTab(this, state, { updateStatusBar() }, { switchTab(4) })
            else -> UiTabs.buildLogsTab(this, state)
        }
        contentContainer.addView(view)
    }

    override fun onDestroy() {
        super.onDestroy()
        SoundManager.stop()
        handler.removeCallbacks(gameLoop)
    }
}
