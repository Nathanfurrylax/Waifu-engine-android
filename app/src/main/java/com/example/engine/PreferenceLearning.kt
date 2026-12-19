package com.example.engine

import kotlin.math.exp
import kotlin.math.min
import kotlin.math.round

val FEEDBACK_SIGNAL: Map<String, Double> = mapOf(
    "like" to 0.6,
    "neutral" to 0.0,
    "dislike" to -0.8
)
const val NOT_INTERESTED_SIGNAL = -0.5
const val LIKED_MIN = 0.2
const val DISLIKED_MAX = -0.3
const val MATURITY_FULL = 30.0

private fun round4(x: Double): Double = round(x * 10000.0) / 10000.0

fun buildStates(events: List<InteractionEvent>): Map<String, CharacterState> {
    val states = linkedMapOf<String, CharacterState>()
    val sorted = events.sortedWith(compareBy({ it.createdAt }, { it.id }))
    for (ev in sorted) {
        val current = states[ev.characterId] ?: CharacterState()
        states[ev.characterId] = when (ev.eventType) {
            "favorite_added" -> current.copy(favorite = true)
            "favorite_removed" -> current.copy(favorite = false)
            "rating_created", "rating_updated" -> {
                val score = ev.payloadScore
                if (score != null && score in 1..10) current.copy(rating = score) else current
            }
            "feedback_changed" -> {
                when (val value = ev.payloadValue) {
                    "not_interested" -> current.copy(notInterested = true, feedback = null)
                    in FEEDBACK_SIGNAL.keys -> current.copy(feedback = value, notInterested = false)
                    null -> current.copy(feedback = null)
                    else -> current
                }
            }
            "not_interested" -> current.copy(notInterested = true)
            else -> current
        }
    }
    return states
}

fun stateSignal(st: CharacterState): Double? {
    val parts = mutableListOf<Double>()
    st.rating?.let { parts.add((it - 5.5) / 4.5) }
    st.feedback?.let { fb -> FEEDBACK_SIGNAL[fb]?.let { parts.add(it) } }
    if (st.notInterested) parts.add(NOT_INTERESTED_SIGNAL)
    val base = if (parts.isNotEmpty()) parts.average() else null
    if (st.favorite) {
        return if (base == null) 1.0 else (1.0 + base) / 2.0
    }
    return base
}

fun signals(states: Map<String, CharacterState>): Map<String, Double> =
    buildMap {
        for ((cid, st) in states) {
            val s = stateSignal(st)
            if (s != null) put(cid, s)
        }
    }

fun maturity(nSignals: Int): Double = min(1.0, nSignals / MATURITY_FULL)

private class TraitAcc(
    var total: Double = 0.0,
    var n: Int = 0,
    var pos: Int = 0,
    var neg: Int = 0
)

fun learnTraitWeights(
    states: Map<String, CharacterState>,
    characters: Map<String, Character>,
    manual: Map<String, Double>? = null
): Map<String, TraitWeight> {
    val acc = linkedMapOf<String, TraitAcc>()
    for ((cid, s) in signals(states)) {
        val ch = characters[cid] ?: continue
        for (group in toFeatures(ch).values) {
            for ((key, pair) in group) {
                val (intensity, conf) = pair
                val a = acc.getOrPut(key) { TraitAcc() }
                a.total += s * intensity * conf
                a.n += 1
                if (s > 0.1) a.pos += 1
                if (s < -0.1) a.neg += 1
            }
        }
    }
    val weights = linkedMapOf<String, TraitWeight>()
    for ((key, a) in acc) {
        val avg = a.total / a.n
        val shrink = a.n.toDouble() / (a.n + 2.0)
        val w = (1.0 + 2.0 * avg * shrink).coerceIn(0.0, 3.0)
        val conf = 1.0 - exp(-a.n / 4.0)
        weights[key] = TraitWeight(round4(w), round4(conf), a.pos, a.neg)
    }
    manual?.forEach { (key, w) ->
        val base = weights[key] ?: TraitWeight()
        weights[key] = TraitWeight(w.coerceIn(0.0, 3.0), 1.0, base.positiveCount, base.negativeCount)
    }
    return weights
}

fun weightToAffinity(w: Double): Double =
    if (w <= 1.0) 0.5 * w else min(1.0, 0.5 + 0.25 * (w - 1.0))

fun positiveKeys(weights: Map<String, TraitWeight>, threshold: Double = 1.3): Set<String> =
    weights.filterValues { it.weight >= threshold }.keys

private data class TasteCluster(val seed: FeatureMap, val ids: MutableList<String>)

fun clusterTastes(
    liked: List<Triple<String, FeatureMap, Double>>,
    threshold: Double = 0.35
): List<List<String>> {
    val clusters = mutableListOf<TasteCluster>()
    for ((cid, feat, _) in liked.sortedByDescending { it.third }) {
        val match = clusters.firstOrNull { cl ->
            val sim = traitSimilarity(feat, cl.seed).similarity
            sim != null && sim >= threshold
        }
        if (match != null) {
            match.ids.add(cid)
        } else {
            clusters.add(TasteCluster(feat, mutableListOf(cid)))
        }
    }
    return clusters.map { it.ids }
}
