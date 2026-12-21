package com.tuman.parliament

import android.app.AlertDialog
import android.content.Context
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
    val options: List<GameEventOption>
)

object EventsRepository {
    val triggeredHistoryIds = mutableSetOf<String>()
    var pendingEvent: GameEvent? = null

    fun reset() {
        triggeredHistoryIds.clear()
        pendingEvent = null
    }

    fun tickEvents(s: GameState) {
        if (pendingEvent != null) return

        // 1. Исторические события по годам
        when {
            s.year == 2000 && s.month == 11 && !triggeredHistoryIds.contains("melnychenko_2000") -> {
                triggeredHistoryIds.add("melnychenko_2000")
                pendingEvent = GameEvent(
                    id = "melnychenko_2000",
                    title = "📼 КАСЕТНИЙ СКАНДАЛ (Плівки Мельниченка)",
                    description = "У Верховній Раді оприлюднено аудіозаписи з кабінету Президента! По всій країні починається акція «Україна без Кучми». Ваша позиція?",
                    options = listOf(
                        GameEventOption("Підтримати опозицію та вимагати розслідування") { st ->
                            st.playerTrust = min(100f, st.playerTrust + 7f)
                            st.presidentHatred = min(100f, st.presidentHatred + 10f)
                            "Ви виступили на мітингу опозиції! Довіра +7%, ненависть до влади зросла."
                        },
                        GameEventOption("Захистити Президента в ефірі (+болотні ₽ від олігархів)") { st ->
                            CrisesAndSwamp.swampRubles += 25.0
                            st.playerDistrust = min(100f, st.playerDistrust + 8f)
                            "Олігархи подякували за лояльність (+25 млрд ₽), але недовіра виборців зросла."
                        }
                    )
                )
            }

            s.year == 2003 && s.month == 10 && !triggeredHistoryIds.contains("tuzla_2003") -> {
                triggeredHistoryIds.add("tuzla_2003")
                pendingEvent = GameEvent(
                    id = "tuzla_2003",
                    title = "🏝 КОНФЛІКТ НАВКОЛО ОСТРОВА ТУЗЛА (2003)",
                    description = "РФ почала терміново насипати дамбу від Тамані до українського острова Тузла у Керченській протоці!",
                    options = listOf(
                        GameEventOption("Перекинути прикордонників та артилерію на Тузлу (-5 млрд)") { st ->
                            st.treasuryBln -= 5.0
                            st.budgetItems[0].allocation = min(300f, st.budgetItems[0].allocation + 8f)
                            st.playerTrust = min(100f, st.playerTrust + 6f)
                            "Україна показала силу — будівництво дамби зупинено! Оборона +8%, довіра +6%."
                        },
                        GameEventOption("Обмежитись дипломатичною нотою") { st ->
                            st.playerDistrust = min(100f, st.playerDistrust + 6f)
                            "Громадяни обурені млявою реакцією влади (недовіра +6%)."
                        }
                    )
                )
            }

            s.year == 2004 && s.month == 11 && !triggeredHistoryIds.contains("orange_2004") -> {
                triggeredHistoryIds.add("orange_2004")
                pendingEvent = GameEvent(
                    id = "orange_2004",
                    title = "🧡 ПОМАРАНЧЕВА РЕВОЛЮЦІЯ (2004)",
                    description = "Масові фальсифікації на виборах вивели сотні тисяч людей на Майдан Незалежності. Верховний Суд розглядає третій тур.",
                    options = listOf(
                        GameEventOption("Вийти на Майдан і підтримати переголосування") { st ->
                            st.playerTrust = min(100f, st.playerTrust + 9f)
                            st.apoliticalRate = max(5f, st.apoliticalRate - 12f)
                            "Майдан переміг! Політична активність громадян зросла, ваша довіра +9%."
                        },
                        GameEventOption("Підтримати адмінресурс та «стабільність»") { st ->
                            st.playerDistrust = min(100f, st.playerDistrust + 10f)
                            CrisesAndSwamp.swampRubles += 30.0
                            "Ви отримали +30 млрд ₽ від кланів, але втратили довіру вулиці."
                        }
                    )
                )
            }

            s.year == 2006 && s.month == 1 && !triggeredHistoryIds.contains("gas_war_2006") -> {
                triggeredHistoryIds.add("gas_war_2006")
                pendingEvent = GameEvent(
                    id = "gas_war_2006",
                    title = "🔥 ГАЗОВА ВІЙНА ТА «РОСУКРЕНЕРГО» (2006)",
                    description = "Газпром перекрив вентиль посеред зими. Посередники пропонують непрозору газову схему з відкатами.",
                    options = listOf(
                        GameEventOption("Перейти на жорстку економію та прозорі контракти (-8 млрд)") { st ->
                            st.treasuryBln -= 8.0
                            st.corruption = max(5f, st.corruption - 4f)
                            "Витримали газовий шантаж без тіньових схем! Корупція -4%."
                        },
                        GameEventOption("Підписати схему з посередниками (+40 млрд ₽, +корупція)") { st ->
                            CrisesAndSwamp.swampRubles += 40.0
                            st.corruption = min(95f, st.corruption + 7f)
                            "Газ пішов, у ваш фонд осіло +40 млрд ₽, але корупція зросла на +7%!"
                        }
                    )
                )
            }

            s.year == 2010 && s.month == 4 && !triggeredHistoryIds.contains("kharkiv_pacts_2010") -> {
                triggeredHistoryIds.add("kharkiv_pacts_2010")
                pendingEvent = GameEvent(
                    id = "kharkiv_pacts_2010",
                    title = "⚓ ХАРКІВСЬКІ УГОДИ В РАДІ (2010)",
                    description = "У сесійній залі летять димові шашки та яйця: влада протягує продовження базування ЧФ РФ у Криму в обмін на знижку на газ.",
                    options = listOf(
                        GameEventOption("Блокувати трибуну та голосувати ПРОТИ") { st ->
                            st.playerTrust = min(100f, st.playerTrust + 6f)
                            "Виборці оцінили вашу принциповість у залі Ради! Довіра +6%."
                        },
                        GameEventOption("Натиснути кнопку «ЗА» в обмін на преференції (+35 млрд ₽)") { st ->
                            CrisesAndSwamp.swampRubles += 35.0
                            st.playerDistrust = min(100f, st.playerDistrust + 9f)
                            "Угоди ратифіковано, ви отримали +35 млрд ₽, але недовіра +9%."
                        }
                    )
                )
            }

            s.year == 2018 && s.month == 12 && !triggeredHistoryIds.contains("tomos_2018") -> {
                triggeredHistoryIds.add("tomos_2018")
                pendingEvent = GameEvent(
                    id = "tomos_2018",
                    title = "⛪ ОТРИМАННЯ ТОМОСУ ТА БЕЗВІЗУ З ЄС",
                    description = "Історичний етап євроінтеграції: українці їздять до ЄС без віз, а Православна Церква України отримує Томос про автокефалію.",
                    options = listOf(
                        GameEventOption("Повністю підтримати курс на ЄС та НАТО") { st ->
                            st.playerTrust = min(100f, st.playerTrust + 6f)
                            WorldRepository.countries.filter { it.isNato }.forEach { it.relationToUkraine = min(100, it.relationToUkraine + 5) }
                            "Авторитет України в Європі зріс! Відносини з країнами НАТО +5."
                        },
                        GameEventOption("Зосередитись на економіці та зниженні тарифів") { st ->
                            st.inflationRate = max(3f, st.inflationRate - 1.5f)
                            "Стабілізовано внутрішні ціни, інфляція -1.5%."
                        }
                    )
                )
            }
        }

        // 2. Случайные кризисные события (раз в ~4-6 месяцев)
        if (pendingEvent == null && Random.nextFloat() < 0.007f) {
            pendingEvent = generateRandomCrisisEvent(s)
        }
    }

    private fun generateRandomCrisisEvent(s: GameState): GameEvent {
        val pool = mutableListOf(
            GameEvent(
                id = "miners_strike_${s.year}_${s.month}",
                title = "⛏ СТРАЙК ШАХТАРІВ ТА ПРОТЕСТИ ПІД РАДОЮ",
                description = "Шахтарі та підприємці перекрили урядовий квартал, вимагаючи виплати боргів із зарплат і скасування перевірок.",
                options = listOf(
                    GameEventOption("Виділити 12 млрд грн із казни на виплати") { st ->
                        st.treasuryBln -= 12.0
                        st.presidentHatred = max(0f, st.presidentHatred - 5f)
                        st.playerTrust = min(100f, st.playerTrust + 4f)
                        "Борги виплачено (-12 млрд грн), протестувальники розійшлися."
                    },
                    GameEventOption("Відмовити та розігнати намети силовиками") { st ->
                        st.presidentHatred = min(100f, st.presidentHatred + 8f)
                        st.playerDistrust = min(100f, st.playerDistrust + 5f)
                        "Силовий розгін обурив країну! Ненависть до влади +8%."
                    }
                )
            ),
            GameEvent(
                id = "nabu_leak_${s.year}_${s.month}",
title = "🎙 ЗЛИВ ПЛІВОК НАБУ У ПРЕСУ",
description = "Журналісти опублікували записи розмов про дерибан держзакупівель у міністерствах.",
options = listOf(
GameEventOption("Підтримати НАБУ та вимагати відставки міністрів") { st ->
st.corruption = max(5f, st.corruption - 3.5f)
st.playerTrust = min(100f, st.playerTrust + 4f)
"Корупціонерів звільнено! Корупція -3.5%, ваша довіра +4%."
},
GameEventOption("Зам'яти скандал за болотну валюту (-15 млрд ₽)") { st ->
CrisesAndSwamp.swampRubles = max(0.0, CrisesAndSwamp.swampRubles - 15.0)
st.corruption = min(95f, st.corruption + 2f)
"Тему зняли з ефірів телеканалів (-15 млрд ₽)."
}
)
)
)
if (s.isAtWar) {
pool.add(
GameEvent(
id = "blackout_${s.year}${s.month}",
title = "⚡ МАСОВАНИЙ ОБСТРІЛ ЕНЕРГЕТИКИ ТА БЛЕКАУТ",
description = "Ворог атакував підстанції та ТЕС. У кількох областях аварійні відключення світла.",
options = listOf(
GameEventOption("Терміново виділити 15 млрд грн на ремонт мереж і ППО") { st ->
st.treasuryBln -= 15.0
st.playerTrust = min(100f, st.playerTrust + 5f)
"Енергетики за 48 годин повернули світло! Довіра громадян +5%."
},
GameEventOption("Запросити аварійну допомогу електроенергією з ЄС (-$2B ЗВР)") { st ->
st.fxReservesBln = max(0.5, st.fxReservesBln - 2.0)
"Європа підстрахувала енергосистему України (-$2 млрд ЗВР)."
}
)
)
)
pool.add(
GameEvent(
id = "grain_corridor${s.year}_${s.month}",
title = "🚢 МОРСЬКИЙ ЗЕРНОВИЙ КОРИДОР ІЗ ОДЕСИ",
description = "Аграрії просять запустити експорт зерна морським коридором попри мінну небезпеку в Чорному морі.",
options = listOf(
GameEventOption("Відкрити коридор під прикриттям ППО та морських дронів") { st ->
st.fxReservesBln += 4.5
st.exportBln += 0.8
"Зерновий коридор запрацював! У ЗВР надійшло +$4.5 млрд валютної виручки."
},
GameEventOption("Експортувати лише залізницею через ЄС (без ризику)") { st ->
st.fxReservesBln += 1.5
"Стабільний, але менший потік експорту (+$1.5 млрд ЗВР)."
}
)
)
)
}
return pool.random()
}
fun showPendingEventDialogIfNeeded(ctx: Context, s: GameState, onResolved: () -> Unit) {
val ev = pendingEvent ?: return
pendingEvent = null
val prevSpeed = s.speed
s.speed = 0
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
