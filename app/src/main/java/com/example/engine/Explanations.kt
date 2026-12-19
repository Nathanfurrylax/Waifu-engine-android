package com.example.engine

import kotlin.math.round

val GROUP_LABELS: Map<String, String> = mapOf(
    "personality" to "Personnalité",
    "appearance" to "Style visuel",
    "archetype" to "Archétype",
    "behavior" to "Comportement",
    "universe" to "Univers",
    "role" to "Rôle"
)

fun buildExplanation(
    family: String,
    perGroup: Map<String, Double>,
    nearestName: String?,
    shared: List<String>,
    newKeys: List<String>
): Pair<List<ReasonEntry>, List<String>> {
    val sorted = perGroup.entries.sortedByDescending { it.value }
    val reasons = sorted
        .filter { it.value > 0.0 }
        .map { ReasonEntry(it.key, round(it.value * 100.0) / 100.0) }
    val text = mutableListOf<String>()
    for ((g, s) in sorted.take(3)) {
        if (s >= 0.5) {
            text.add("${GROUP_LABELS[g] ?: g} proche de tes favoris.")
        }
    }
    if (!nearestName.isNullOrBlank() && family in setOf(FAMILY_DIRECT, FAMILY_NEIGHBOR)) {
        text.add("Ressemble surtout à $nearestName.")
    }
    if (shared.isNotEmpty()) {
        val labels = shared.take(3).joinToString(", ") { it.substringAfter(':').replace('_', ' ') }
        text.add("Traits que tu apprécies : $labels.")
    }
    if (family == FAMILY_NEIGHBOR && newKeys.isNotEmpty()) {
        val labels = newKeys.take(2).joinToString(", ") { it.substringAfter(':').replace('_', ' ') }
        text.add("Une nouveauté proche de tes goûts : $labels.")
    }
    if (family == FAMILY_FREE) {
        val names = newKeys.take(3).joinToString(", ") { it.substringAfter(':').replace('_', ' ') }
        val mid = if (names.isNotEmpty()) " ($names)" else ""
        text.add("Sort de tes habitudes$mid pour découvrir de nouveaux goûts.")
    }
    return reasons to text
}
