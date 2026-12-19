package com.example.engine

import kotlin.math.min
import kotlin.math.round
import kotlin.math.roundToInt

const val DIRECT_MIN_C = 0.40

private val FALLBACK = mapOf(
    FAMILY_DIRECT to listOf(FAMILY_NEIGHBOR, FAMILY_FREE),
    FAMILY_NEIGHBOR to listOf(FAMILY_FREE, FAMILY_DIRECT),
    FAMILY_FREE to listOf(FAMILY_NEIGHBOR, FAMILY_DIRECT)
)

data class Candidate(
    val id: String,
    val family: String,
    val score: Double,
    val relevance: Double,
    val parts: ScoreParts,
    val feat: FeatureMap,
    val emb: DoubleArray?
)

fun mmr(
    candidates: List<Candidate>,
    sim: (String, String) -> Double,
    k: Int,
    lam: Double = 0.7,
    selected: List<Candidate> = emptyList()
): List<Candidate> {
    val pool = candidates.toMutableList()
    val chosen = mutableListOf<Candidate>()
    while (pool.isNotEmpty() && chosen.size < k) {
        val refs = selected + chosen
        val best = pool.maxByOrNull { c ->
            val redundancy = refs.maxOfOrNull { s -> sim(c.id, s.id) } ?: 0.0
            lam * (c.relevance / 100.0) - (1.0 - lam) * redundancy
        } ?: break
        chosen.add(best)
        pool.remove(best)
    }
    return chosen
}

fun classify(parts: ScoreParts, candKeys: Set<String>, positive: Set<String>): String {
    if (parts.c != null && parts.c >= DIRECT_MIN_C) return FAMILY_DIRECT
    if (parts.c != null && candKeys.any { it in positive } && parts.newKeys.isNotEmpty()) {
        return FAMILY_NEIGHBOR
    }
    return FAMILY_FREE
}

fun relevance(family: String, parts: ScoreParts): Double {
    if (family == FAMILY_FREE) {
        val d = parts.d ?: 0.0
        return 0.6 * 100.0 * d + 0.4 * parts.score
    }
    return parts.score
}

fun mixCounts(limit: Int = 20, mix: Map<String, Double> = DEFAULT_MIX): Map<String, Int> {
    val total = mix.values.sum().takeIf { it > 0.0 } ?: 1.0
    val d = (limit * (mix[FAMILY_DIRECT] ?: 0.0) / total).roundToInt()
    val n = min((limit * (mix[FAMILY_NEIGHBOR] ?: 0.0) / total).roundToInt(), limit - d)
    return mapOf(
        FAMILY_DIRECT to d,
        FAMILY_NEIGHBOR to n,
        FAMILY_FREE to maxOf(0, limit - d - n)
    )
}

fun selectCandidates(
    cands: List<Candidate>,
    limit: Int,
    mix: Map<String, Double>,
    sim: (String, String) -> Double,
    lam: Double = 0.7
): List<Candidate> {
    val pools = FAMILIES.associateWith { fam ->
        cands.filter { it.family == fam }.sortedByDescending { it.relevance }.toMutableList()
    }
    val counts = mixCounts(limit, mix)
    val chosen = mutableListOf<Candidate>()
    for (fam in FAMILIES) {
        val pool = pools[fam] ?: continue
        val picked = mmr(pool, sim, counts[fam] ?: 0, lam, selected = chosen)
        chosen.addAll(picked)
        pool.removeAll(picked.toSet())
    }
    for (fam in FAMILIES) {
        var missing = (counts[fam] ?: 0) - chosen.count { it.family == fam }
        for (src in FALLBACK[fam].orEmpty()) {
            if (missing <= 0) break
            val srcPool = pools[src] ?: continue
            val picked = mmr(srcPool, sim, missing, lam, selected = chosen)
            chosen.addAll(picked)
            srcPool.removeAll(picked.toSet())
            missing -= picked.size
        }
    }
    return interleave(chosen)
}

private fun interleave(chosen: List<Candidate>): List<Candidate> {
    val by = FAMILIES.associateWith { fam ->
        chosen.filter { it.family == fam }.sortedByDescending { it.score }.toMutableList()
    }
    val out = mutableListOf<Candidate>()
    while (by.values.any { it.isNotEmpty() }) {
        for (fam in FAMILIES) {
            val list = by[fam] ?: continue
            if (list.isNotEmpty()) out.add(list.removeAt(0))
        }
    }
    return out
}

fun adaptMix(
    mix: Map<String, Double>,
    stats: Map<String, Pair<Int, Int>>,
    step: Double = 0.05,
    minShare: Double = 0.10,
    minShown: Int = 10
): Map<String, Double> {
    val rates = buildMap {
        for (f in FAMILIES) {
            val st = stats[f] ?: continue
            if (st.first >= minShown) put(f, st.second.toDouble() / st.first)
        }
    }
    if (rates.size < 2) return mix.toMap()
    val best = rates.maxByOrNull { it.value }?.key ?: return mix.toMap()
    val worst = rates.minByOrNull { it.value }?.key ?: return mix.toMap()
    val worstShare = mix[worst] ?: 0.0
    if (best == worst || (rates.getValue(best) - rates.getValue(worst)) < 0.1 || worstShare - step < minShare) {
        return mix.toMap()
    }
    val updated = mix.toMutableMap()
    updated[best] = (updated[best] ?: 0.0) + step
    updated[worst] = worstShare - step
    val total = updated.values.sum().takeIf { it > 0.0 } ?: 1.0
    return FAMILIES.associateWith { f ->
        round(((updated[f] ?: 0.0) / total) * 10000.0) / 10000.0
    }
}
