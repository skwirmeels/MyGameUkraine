package com.tuman.parliament

import android.app.AlertDialog
import android.content.Context
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

enum class MayorArchetype(val title: String) {
    PRO_RUSSIAN("Проросійський"),
    SOCIALIST("Соціаліст"),
    ANTI_RUS_SOCIALIST("Соціаліст (антирашист)"),
    DEMOCRAT("Демократ"),
    LIBERAL("Ліберал"),
    TECHNOCRAT("Технократ"),
    NATIONALIST("Націоналіст / Ідеолог"),
    RAT_TURNCOAT("«Криса» (перевзувається)")
}

data class MayorCandidate(
    val id: String,
    val name: String,
    var archetype: MayorArchetype,
    val bioAndCases: String,
    val isSecretlyCorrupt: Boolean,
    var rating: Float,
    var bribeReceivedBln: Double = 0.0
)

object MayorCandidatesEngine {
    private val regionalPools = mutableMapOf<Int, MutableList<MayorCandidate>>()
    private val globallyAssignedRealNames = mutableSetOf<String>()

    fun reset() {
        regionalPools.clear()
        globallyAssignedRealNames.clear()
    }

    fun ensurePoolForRegion(reg: RegionInfo, s: GameState? = null): MutableList<MayorCandidate> {
        return regionalPools.getOrPut(reg.id) {
            generateRealCandidatesForRegion(reg, s)
        }
    }

    private fun cleanPersonName(raw: String): String =
        raw.substringBefore(" / ").substringBefore("(").trim()

    private fun isForbiddenPerson(name: String, s: GameState?): Boolean {
        val clean = cleanPersonName(name)
        if (globallyAssignedRealNames.contains(clean)) return true
        if (s != null) {
            if (cleanPersonName(s.currentPresident.name).equals(clean, ignoreCase = true)) return true
            if (s.regions.any { cleanPersonName(it.mayor).equals(clean, ignoreCase = true) }) return true
        }
        return false
    }

    private fun generateRealCandidatesForRegion(reg: RegionInfo, s: GameState?): MutableList<MayorCandidate> {
        val list = mutableListOf<MayorCandidate>()
        val localNames = mutableSetOf<String>()

        val currentMayorClean = cleanPersonName(reg.mayor)
        val realMatch = MayorRealRoster.regionalRealFigures[reg.id]
            ?.firstOrNull { cleanPersonName(it.first).equals(currentMayorClean, ignoreCase = true) }

        list.add(
            MayorCandidate(
                id = "m_${reg.id}_0",
                name = currentMayorClean,
                archetype = realMatch?.second ?: MayorArchetype.TECHNOCRAT,
                bioAndCases = realMatch?.third?.first ?: "Чинний міський голова та керівник обласного центру.",
                isSecretlyCorrupt = realMatch?.third?.second ?: false,
                rating = 26.0f
            )
        )
        localNames.add(currentMayorClean)
        globallyAssignedRealNames.add(currentMayorClean)

        val regionalFigures = MayorRealRoster.regionalRealFigures[reg.id].orEmpty()
        for ((rawName, arch, bioPair) in regionalFigures) {
            val clean = cleanPersonName(rawName)
            if (localNames.contains(clean) || isForbiddenPerson(clean, s)) continue

            localNames.add(clean)
            globallyAssignedRealNames.add(clean)
            list.add(
                MayorCandidate(
                    id = "m_${reg.id}_${list.size}",
                    name = clean,
                    archetype = arch,
                    bioAndCases = bioPair.first,
                    isSecretlyCorrupt = bioPair.second,
                    rating = (5.0f + Random.nextFloat() * 8.0f)
                )
            )
        }

        val shuffledNational = MayorRealRoster.nationalRealPoliticiansPool.shuffled()
        for ((rawName, arch, bioPair) in shuffledNational) {
            if (list.size >= 18) break
            val clean = cleanPersonName(rawName)
            if (localNames.contains(clean) || isForbiddenPerson(clean, s)) continue

            localNames.add(clean)
            globallyAssignedRealNames.add(clean)
            list.add(
                MayorCandidate(
                    id = "m_${reg.id}_${list.size}",
                    name = clean,
                    archetype = arch,
                    bioAndCases = bioPair.first,
                    isSecretlyCorrupt = bioPair.second,
                    rating = (2.0f + Random.nextFloat() * 5.0f)
                )
            )
        }

        normalizeRegionalRatings(list)
        return list
    }

    private fun normalizeRegionalRatings(list: MutableList<MayorCandidate>) {
        val sum = list.sumOf { it.rating.toDouble() }.toFloat()
        if (sum > 0f) {
            list.forEach { it.rating = (it.rating / sum) * 100f }
        }
    }

    fun getNextMayorLeader(reg: RegionInfo, s: GameState? = null): MayorCandidate {
        val pool = ensurePoolForRegion(reg, s)
        val presClean = s?.let { cleanPersonName(it.currentPresident.name) }
        return pool.filter { presClean == null || !cleanPersonName(it.name).equals(presClean, ignoreCase = true) }
            .maxByOrNull { it.rating } ?: pool.first()
    }

    fun tickMonthlyRegionalPolitics(s: GameState) {
        val presClean = cleanPersonName(s.currentPresident.name)
        val activeMayorsElsewhere = mutableSetOf<String>()

        for (reg in s.regions) {
            val pool = ensurePoolForRegion(reg, s)

            if (cleanPersonName(reg.mayor).equals(presClean, ignoreCase = true)) {
                val replacement = getNextMayorLeader(reg, s)
                reg.mayor = replacement.name
                reg.mayorHistory = reg.mayorHistory + Triple(
                    s.year,
                    replacement.name,
                    "В.о. після обрання мера Президентом."
                )
            }

            val corruptOnes = pool.filter { it.isSecretlyCorrupt && it.rating > 0.2f }
            val rats = pool.filter { it.archetype == MayorArchetype.RAT_TURNCOAT && it.rating > 0.2f }
            if (corruptOnes.isNotEmpty() && rats.isNotEmpty() && Random.nextFloat() < 0.25f) {
                val rat = rats.random()
                rat.bribeReceivedBln += 1.5
                rat.rating += 1.8f
                rat.archetype = if (s.currentPresident.proRussiaVector >= 30) {
                    MayorArchetype.PRO_RUSSIAN
                } else {
                    listOf(MayorArchetype.DEMOCRAT, MayorArchetype.TECHNOCRAT, MayorArchetype.NATIONALIST).random()
                }
            }

            val leader = getNextMayorLeader(reg, s)
            if (leader.isSecretlyCorrupt && !reg.isOccupied) {
                s.corruption = min(92f, s.corruption + 0.06f)
                reg.loyalty = max(15, reg.loyalty - 1)
            }

            repeat(3) {
                val c = pool.random()
                if (c.rating > 0f) {
                    c.rating = (c.rating + (Random.nextFloat() * 1.6f - 0.7f)).coerceIn(0.2f, 45f)
                }
            }
            normalizeRegionalRatings(pool)

            if (s.month == 10 && s.year % 5 == 0 && s.day == 1 && !reg.isOccupied) {
                val winner = getNextMayorLeader(reg, s)
                if (!cleanPersonName(winner.name).equals(cleanPersonName(reg.mayor), ignoreCase = true) &&
                    !activeMayorsElsewhere.contains(cleanPersonName(winner.name))
                ) {
                    reg.mayor = winner.name
                    reg.mayorHistory = reg.mayorHistory + Triple(
                        s.year,
                        winner.name,
                        "Обраний мер — ${winner.archetype.title}."
                    )
                }
            }

            activeMayorsElsewhere.add(cleanPersonName(reg.mayor))
        }
    }

    fun showRegionalCandidatesDialog(ctx: Context, s: GameState, reg: RegionInfo, onUpdated: () -> Unit) {
        val pool = ensurePoolForRegion(reg, s).sortedByDescending { it.rating }
        val items = pool.mapIndexed { idx, c ->
            "${idx + 1}. ${c.name} [${c.archetype.title}] — ${String.format("%.1f", c.rating)}%"
        }.toTypedArray()

        AlertDialog.Builder(ctx)
            .setTitle("🗳 Реальні кандидати області: ${reg.name}")
            .setItems(items) { _, which ->
                val chosen = pool[which]
                val msg = "Ідеологія: ${chosen.archetype.title}\n" +
                        "Рейтинг в області: ${String.format("%.1f", chosen.rating)}%\n\n" +
                        "📋 ДОСЬЄ ТА КЕЙСИ:\n${chosen.bioAndCases}"

                AlertDialog.Builder(ctx)
                    .setTitle("Кандидат: ${chosen.name}")
                    .setMessage(msg)
                    .setPositiveButton("📣 Підтримати (-4 млрд)") { _, _ ->
                        if (s.treasuryBln >= 4.0) {
                            s.treasuryBln -= 4.0
                            chosen.rating += 8.0f
                            normalizeRegionalRatings(ensurePoolForRegion(reg, s))
                            s.addLog("🗳 Місцеві вибори (${reg.name}): Ви підтримали ${chosen.name}!")
                            onUpdated()
                        }
                    }
                    .setNeutralButton("🕵️ Перевірка НАБУ (-3 млрд)") { _, _ ->
                        if (s.treasuryBln >= 3.0) {
                            s.treasuryBln -= 3.0
                            val verdict = if (chosen.isSecretlyCorrupt) {
                                chosen.rating = 0.2f
                                normalizeRegionalRatings(ensurePoolForRegion(reg, s))
                                s.corruption = max(5f, s.corruption - 1.5f)
                                "🚨 НАБУ ВИКРИЛО КОРУПЦІОНЕРА! ${chosen.name} втягнутий у схеми — рейтинг обвалено!"
                            } else {
                                "✅ Перевірка НАБУ: ${chosen.name} чистий перед законом."
                            }
                            s.addLog(verdict)
                            AlertDialog.Builder(ctx).setTitle("Вердикт НАБУ").setMessage(verdict).setPositiveButton("OK", null).show()
                            onUpdated()
                         }
                    }
                    .setNegativeButton("Назад", null)
                    .show()
            }
            .setNegativeButton("Закрити", null)
            .show()
    }
}
