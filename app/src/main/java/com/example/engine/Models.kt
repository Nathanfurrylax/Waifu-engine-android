package com.example.engine

const val FAMILY_DIRECT = "direct"
const val FAMILY_NEIGHBOR = "similar_discovery"
const val FAMILY_FREE = "free_exploration"
val FAMILIES = listOf(FAMILY_DIRECT, FAMILY_NEIGHBOR, FAMILY_FREE)
val DEFAULT_MIX: Map<String, Double> = mapOf(
    FAMILY_DIRECT to 0.40,
    FAMILY_NEIGHBOR to 0.35,
    FAMILY_FREE to 0.25
)

val FEEDBACK_VALUES = setOf("like", "neutral", "dislike")

data class Trait(
    val category: String,
    val value: String,
    val intensity: Double = 1.0,
    val confidence: Double = 1.0,
    val provenance: String = "manual"
) {
    val key: String get() = "$category:$value"
}

data class Character(
    val id: String,
    val name: String,
    val description: String = "",
    val traits: List<Trait> = emptyList(),
    val embedding: DoubleArray? = null,
    val source: String = "custom",
    val externalId: String? = null,
    val imageUrl: String? = null
) {
    val primaryArchetype: String?
        get() = traits.firstOrNull { it.category == "archetype" }?.value
}

data class InteractionEvent(
    val id: Long = 0,
    val userId: String,
    val characterId: String,
    val eventType: String,
    val payloadValue: String? = null,
    val payloadScore: Int? = null,
    val createdAt: Long = System.currentTimeMillis()
)

data class CharacterState(
    val favorite: Boolean = false,
    val rating: Int? = null,
    val feedback: String? = null,
    val notInterested: Boolean = false
) {
    val interacted: Boolean
        get() = favorite || rating != null || feedback != null || notInterested
}

data class TraitWeight(
    val weight: Double = 1.0,
    val confidence: Double = 0.0,
    val positiveCount: Int = 0,
    val negativeCount: Int = 0
)

data class ScoreParts(
    val c: Double? = null,
    val e: Double? = null,
    val p: Double? = null,
    val d: Double? = null,
    val confidence: Double = 0.0,
    val score: Double = 0.0,
    val nearest: List<Pair<String, Double>> = emptyList(),
    val newKeys: List<String> = emptyList()
)

data class ReasonEntry(
    val trait: String,
    val similarity: Double
)

data class Recommendation(
    val id: String = "",
    val characterId: String,
    val compatibility: Double,
    val confidence: Double,
    val category: String,
    val reasons: List<ReasonEntry> = emptyList(),
    val text: List<String> = emptyList(),
    val parts: ScoreParts = ScoreParts(),
    val modelVersion: String = "1.0.0",
    val createdAt: Long = System.currentTimeMillis()
)

data class RecommendationMeta(
    val threshold: Double,
    val maturity: Double,
    val nSignals: Int,
    val nCandidates: Int,
    val nSelected: Int,
    val mix: Map<String, Int>,
    val tasteClusters: List<List<String>>,
    val nEvents: Int = 0,
    val cached: Boolean = false
)

data class RecommendationResult(
    val items: List<Recommendation>,
    val meta: RecommendationMeta,
    val weights: Map<String, TraitWeight>
)

typealias FeatureMap = Map<String, Map<String, Pair<Double, Double>>>

data class ProfileTraitRow(
    val trait: String,
    val category: String,
    val value: String,
    val weight: Double,
    val confidence: Double,
    val positive: Int,
    val negative: Int,
    val isManual: Boolean
)

data class UserProfile(
    val nSignals: Int,
    val maturity: Double,
    val favorites: Int,
    val ratings: Int,
    val topTraits: List<ProfileTraitRow>,
    val avoidedTraits: List<ProfileTraitRow>,
    val tasteGroups: List<List<String>>,
    val mix: Map<String, Double>,
    val manualWeights: Map<String, Double>,
    val threshold: Double?
)
