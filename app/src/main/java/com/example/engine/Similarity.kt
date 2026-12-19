package com.example.engine

import kotlin.math.min
import kotlin.math.sqrt

fun groupSimilarity(
    a: Map<String, Pair<Double, Double>>?,
    b: Map<String, Pair<Double, Double>>?
): Pair<Double?, Double> {
    if (a.isNullOrEmpty() || b.isNullOrEmpty()) return null to 0.0
    val keys = a.keys + b.keys
    val inter = keys.sumOf { k ->
        min(a[k]?.first ?: 0.0, b[k]?.first ?: 0.0)
    }
    val total = a.values.sumOf { it.first } + b.values.sumOf { it.first }
    val sim = if (total > 0.0) (2.0 * inter / total) else 0.0
    val conf = (a.values.sumOf { it.second } + b.values.sumOf { it.second }) / (a.size + b.size)
    return sim to conf
}

data class TraitSimilarityResult(
    val similarity: Double?,
    val confidence: Double,
    val perGroup: Map<String, Double>
)

fun traitSimilarity(
    fa: FeatureMap,
    fb: FeatureMap,
    weights: Map<String, Double> = GROUP_WEIGHTS
): TraitSimilarityResult {
    var num = 0.0
    var den = 0.0
    var conf = 0.0
    val perGroup = linkedMapOf<String, Double>()
    for ((group, w) in weights) {
        val (sim, c) = groupSimilarity(fa[group], fb[group])
        if (sim == null) continue
        perGroup[group] = sim
        num += w * sim
        den += w
        conf += w * c
    }
    if (den == 0.0) return TraitSimilarityResult(null, 0.0, perGroup)
    val coverage = den / weights.values.sum()
    return TraitSimilarityResult(num / den, (conf / den) * coverage, perGroup)
}

fun cosine(a: DoubleArray?, b: DoubleArray?): Double {
    if (a == null || b == null) return 0.0
    val len = min(a.size, b.size)
    var dot = 0.0
    var na = 0.0
    var nb = 0.0
    for (i in 0 until len) {
        dot += a[i] * b[i]
        na += a[i] * a[i]
        nb += b[i] * b[i]
    }
    val denom = sqrt(na) * sqrt(nb)
    return if (denom > 0.0) dot / denom else 0.0
}

fun pairwiseSimilarity(
    fa: FeatureMap,
    ea: DoubleArray?,
    fb: FeatureMap,
    eb: DoubleArray?
): Double {
    val sim = traitSimilarity(fa, fb).similarity
    val parts = mutableListOf<Double>()
    if (sim != null) parts.add(sim)
    if (ea != null && eb != null) parts.add(maxOf(0.0, cosine(ea, eb)))
    return if (parts.isNotEmpty()) parts.average() else 0.0
}
