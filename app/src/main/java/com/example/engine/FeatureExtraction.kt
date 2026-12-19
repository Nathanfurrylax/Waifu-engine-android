package com.example.engine

import java.text.Normalizer
import java.util.Locale

val GROUP_WEIGHTS: Map<String, Double> = linkedMapOf(
    "personality" to 0.25,
    "appearance" to 0.20,
    "archetype" to 0.20,
    "behavior" to 0.15,
    "universe" to 0.10,
    "role" to 0.10
)

private val CATEGORY_GROUP: Map<String, String> = mapOf(
    "personality" to "personality",
    "temperament" to "personality",
    "appearance" to "appearance",
    "style" to "appearance",
    "species" to "appearance",
    "archetype" to "archetype",
    "relational" to "behavior",
    "abilities" to "behavior",
    "universe" to "universe",
    "role" to "role"
)

private val CATEGORY_ALIASES: Map<String, String> = mapOf(
    "personnalite" to "personality",
    "temperament" to "temperament",
    "archetype" to "archetype",
    "apparence" to "appearance",
    "espece" to "species",
    "capacites" to "abilities",
    "relationnel" to "relational",
    "comportement" to "relational",
    "behavior" to "relational",
    "univers" to "universe",
    "role" to "role",
    "roles" to "role"
)

private val VALUE_ALIASES: Map<String, String> = mapOf(
    "calme" to "calm",
    "timide" to "shy",
    "energique" to "energetic",
    "gentille" to "kind",
    "determinee" to "determined",
    "froide" to "cold",
    "protectrice" to "protective",
    "independante" to "independent",
    "joueuse" to "playful",
    "loyale" to "loyal",
    "heroine" to "heroine",
    "rivale" to "rival",
    "antagoniste" to "antagonist",
    "intelligente" to "intelligent",
    "mysterieuse" to "mysterious"
)

private val KEYWORDS: Map<String, Map<String, List<String>>> = mapOf(
    "archetype" to listOf("tsundere", "kuudere", "dandere", "yandere", "deredere", "genki")
        .associateWith { listOf(it) },
    "personality" to mapOf(
        "calm" to listOf("calm", "calme"),
        "shy" to listOf("shy", "timide"),
        "energetic" to listOf("energetic", "cheerful", "energique", "joyeuse"),
        "kind" to listOf("kind", "gentle", "gentille", "douce"),
        "cold" to listOf("cold", "aloof", "froide", "distante"),
        "playful" to listOf("playful", "joueuse"),
        "intelligent" to listOf("intelligent", "smart", "clever", "brillante"),
        "determined" to listOf("determined", "determinee"),
        "mysterious" to listOf("mysterious", "mysterieuse")
    ),
    "relational" to mapOf(
        "protective" to listOf("protective", "protectrice"),
        "independent" to listOf("independent", "independante"),
        "loyal" to listOf("loyal", "loyale")
    ),
    "species" to mapOf(
        "elf" to listOf("elf", "elfe"),
        "demon" to listOf("demon", "demone"),
        "android" to listOf("android", "androide", "robot"),
        "vampire" to listOf("vampire"),
        "catgirl" to listOf("catgirl", "neko")
    )
)

private val COLORS: Map<String, List<String>> = mapOf(
    "purple" to listOf("purple", "violet", "violette", "violets", "mauve"),
    "blue" to listOf("blue", "bleu", "bleue", "bleus"),
    "pink" to listOf("pink", "rose", "roses"),
    "blonde" to listOf("blonde", "blond", "blondes", "yellow", "jaune"),
    "black" to listOf("black", "noir", "noire", "noirs"),
    "white" to listOf("white", "silver", "blanc", "blanche", "argent"),
    "red" to listOf("red", "rouge", "rouges"),
    "green" to listOf("green", "vert", "verte"),
    "brown" to listOf("brown", "brun", "brune", "marron"),
    "orange" to listOf("orange")
)

fun stripAccents(text: String): String {
    val normalized = Normalizer.normalize(text, Normalizer.Form.NFKD)
    return normalized.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
}

fun normalizeValue(value: String): String {
    val v = stripAccents(value).lowercase(Locale.ROOT)
        .replace(Regex("[^a-z0-9]+"), "_")
        .trim('_')
    return VALUE_ALIASES[v] ?: v
}

fun normalizeCategory(category: String): String {
    val c = stripAccents(category).lowercase(Locale.ROOT)
        .replace(Regex("[^a-z0-9]+"), "_")
        .trim('_')
    return CATEGORY_ALIASES[c] ?: c
}

fun normalizeTrait(t: Trait): Trait = Trait(
    category = normalizeCategory(t.category),
    value = normalizeValue(t.value),
    intensity = t.intensity.coerceIn(0.0, 1.0),
    confidence = t.confidence.coerceIn(0.0, 1.0),
    provenance = t.provenance
)

fun toFeatures(character: Character): FeatureMap {
    val out = linkedMapOf<String, LinkedHashMap<String, Pair<Double, Double>>>()
    for (raw in character.traits) {
        val t = normalizeTrait(raw)
        val group = CATEGORY_GROUP[t.category] ?: continue
        if (t.value.isEmpty()) continue
        val slot = out.getOrPut(group) { linkedMapOf() }
        val prev = slot[t.key]
        if (prev == null || t.intensity > prev.first) {
            slot[t.key] = t.intensity to t.confidence
        }
    }
    return out
}

fun traitKeys(features: FeatureMap): Set<String> =
    buildSet {
        features.values.forEach { addAll(it.keys) }
    }

fun dataQuality(features: FeatureMap): Double {
    if (features.isEmpty()) return 0.0
    val totalWeight = GROUP_WEIGHTS.values.sum()
    val coverage = features.keys.sumOf { GROUP_WEIGHTS[it] ?: 0.0 } / totalWeight
    val confs = features.values.flatMap { it.values.map { pair -> pair.second } }
    if (confs.isEmpty()) return 0.0
    return coverage * (confs.sum() / confs.size)
}

fun characterText(character: Character): String {
    val traitsStr = character.traits.joinToString(" ") { it.value.replace('_', ' ') }
    return "${character.description} $traitsStr".trim()
}

fun extractTraitsFromText(text: String, confidence: Double = 0.6): List<Trait> {
    if (text.isBlank()) return emptyList()
    val t = " " + stripAccents(text).lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), " ") + " "
    val found = mutableListOf<Trait>()
    for ((cat, table) in KEYWORDS) {
        for ((value, words) in table) {
            if (words.any { " $it " in t }) {
                found.add(Trait(cat, value, 1.0, confidence, "auto"))
            }
        }
    }
    for ((color, words) in COLORS) {
        val matched = words.any { w ->
            Regex(" $w (hair|haired)\\b").containsMatchIn(t) ||
                Regex(" cheveux $w ").containsMatchIn(t) ||
                Regex(" cheveux (longs |courts )?$w ").containsMatchIn(t)
        }
        if (matched) {
            found.add(Trait("appearance", "${color}_hair", 1.0, confidence, "auto"))
        }
    }
    val seen = mutableSetOf<String>()
    return found.filter { seen.add(it.key) }
}
