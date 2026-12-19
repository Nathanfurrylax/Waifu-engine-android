package com.example.engine

import kotlin.math.abs
import kotlin.math.round

private val SCORE_COEF: Map<String, Double> = mapOf(
    "C" to 0.35,
    "E" to 0.20,
    "P" to 0.30,
    "D" to 0.15
)

private val EXPLORATION_GROUPS = listOf("archetype", "universe", "role", "appearance")

data class Ref(
    val id: String,
    val name: String,
    val feat: FeatureMap,
    val emb: DoubleArray?,
    val signal: Double
)

private fun round2(x: Double): Double = round(x * 100.0) / 100.0
private fun round4(x: Double): Double = round(x * 10000.0) / 10000.0

fun globalScore(c: Double?, e: Double?, p: Double?, d: Double?): Double {
    val vals = mapOf("C" to c, "E" to e, "P" to p, "D" to d)
    val used = vals.filterValues { it != null }
    if (used.isEmpty()) return 0.0
    val totalCoef = used.keys.sumOf { SCORE_COEF[it] ?: 0.0 }
    val s = used.entries.sumOf { (k, v) -> (SCORE_COEF[k] ?: 0.0) * (v ?: 0.0) } / totalCoef
    return round2(100.0 * s.coerceIn(0.0, 1.0))
}

private fun weightedTop(pairs: List<Pair<Double, Ref>>, k: Int): Pair<Double?, List<Pair<String, Double>>> {
    val top = pairs.sortedByDescending { it.first }.take(k)
    val den = top.sumOf { it.second.signal }
    if (top.isEmpty() || den <= 0.0) return null to emptyList()
    val score = top.sumOf { it.first * it.second.signal } / den
    return score to top.map { it.second.id to round4(it.first) }
}

fun computeParts(
    candFeat: FeatureMap,
    candEmb: DoubleArray?,
    liked: List<Ref>,
    disliked: List<Ref>,
    weights: Map<String, TraitWeight>,
    exploredKeys: Set<String>,
    maturity: Double,
    k: Int = 3
): ScoreParts {
    // C: weighted trait similarity against top-k liked references with dislike penalty
    val pairs = mutableListOf<Pair<Double, Ref>>()
    val confs = mutableListOf<Pair<Double, Double>>()
    for (r in liked) {
        val res = traitSimilarity(candFeat, r.feat)
        if (res.similarity != null) {
            pairs.add(res.similarity to r)
            confs.add(res.similarity to res.confidence)
        }
    }
    var (cScore, nearest) = weightedTop(pairs, k)
    if (cScore != null) {
        var worst = 0.0
        for (r in disliked) {
            val sim = traitSimilarity(candFeat, r.feat).similarity
            if (sim != null && sim > 0.4) {
                worst = maxOf(worst, 0.6 * (sim - 0.4) * abs(r.signal))
            }
        }
        cScore = maxOf(0.0, cScore - worst)
    }

    // E: cosine similarity on embeddings
    val eScore = if (candEmb != null) {
        val ePairs = liked.mapNotNull { r ->
            r.emb?.let { maxOf(0.0, cosine(candEmb, it)) to r }
        }
        weightedTop(ePairs, k).first
    } else null

    // P: match with learned trait weights
    var num = 0.0
    var den = 0.0
    for (group in candFeat.values) {
        for ((key, pair) in group) {
            val (intensity, conf) = pair
            val w = weights[key]?.weight ?: 1.0
            num += weightToAffinity(w) * intensity * conf
            den += intensity * conf
        }
    }
    val pScore = if (den > 0.0) num / den else null

    // D: discovery potential = fraction of unexplored keys * familiarity factor
    val candKeys = buildSet {
        for (g in EXPLORATION_GROUPS) {
            candFeat[g]?.keys?.let { addAll(it) }
        }
    }
    var dScore: Double? = null
    var newKeys: List<String> = emptyList()
    if (candKeys.isNotEmpty()) {
        val unseen = candKeys.filter { it !in exploredKeys }.sorted()
        newKeys = unseen
        val familiarity = pScore ?: 0.5
        dScore = (unseen.size.toDouble() / candKeys.size) * (0.4 + 0.6 * familiarity)
    }

    val data = if (confs.isNotEmpty()) {
        val topConf = confs.sortedByDescending { it.first }.take(k).map { it.second }
        topConf.average()
    } else {
        dataQuality(candFeat)
    }
    val confidence = round4(data * (0.4 + 0.6 * maturity))
    val score = globalScore(cScore, eScore, pScore, dScore)
    return ScoreParts(
        c = cScore,
        e = eScore,
        p = pScore,
        d = dScore,
        confidence = confidence,
        score = score,
        nearest = nearest,
        newKeys = newKeys
    )
}
