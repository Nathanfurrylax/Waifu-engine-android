package com.example.engine

import kotlin.math.round

const val NOT_INTERESTED_BLOCK = 0.85

class RecommendationEngine(private val mmrLambda: Double = 0.7) {
    companion object {
        const val VERSION = "1.0.0"
    }

    fun recommend(
        characters: List<Character>,
        states: Map<String, CharacterState>,
        limit: Int = 20,
        mix: Map<String, Double> = DEFAULT_MIX,
        manualWeights: Map<String, Double>? = null,
        excludeIds: Set<String> = emptySet(),
        nEvents: Int = 0
    ): RecommendationResult {
        val byId = characters.associateBy { it.id }
        val feats = characters.associate { it.id to toFeatures(it) }
        val sig = signals(states)
        val mat = maturity(sig.size)
        val weights = learnTraitWeights(states, byId, manualWeights)

        fun ref(cid: String): Ref {
            val ch = byId.getValue(cid)
            return Ref(cid, ch.name, feats.getValue(cid), ch.embedding, sig.getValue(cid))
        }

        val liked = sig.entries.filter { it.value >= LIKED_MIN && it.key in byId }.map { ref(it.key) }
        val disliked = sig.entries.filter { it.value <= DISLIKED_MAX && it.key in byId }.map { ref(it.key) }
        val blocked = states.entries.filter { it.value.notInterested && it.key in byId }.map { feats.getValue(it.key) }

        val explored = buildSet {
            for (cid in sig.keys) {
                feats[cid]?.let { addAll(traitKeys(it)) }
            }
        }
        val positive = positiveKeys(weights)
        val interacted = states.entries.filter { it.value.interacted }.map { it.key }.toSet()
        val skip = interacted + excludeIds

        val scored = mutableListOf<Candidate>()
        for (c in characters) {
            if (c.id in skip) continue
            val f = feats.getValue(c.id)
            val tooCloseToBlocked = blocked.any { bf ->
                val s = traitSimilarity(f, bf).similarity
                s != null && s >= NOT_INTERESTED_BLOCK
            }
            if (tooCloseToBlocked) continue
            val parts = computeParts(f, c.embedding, liked, disliked, weights, explored, mat)
            val family = classify(parts, traitKeys(f), positive)
            scored.add(Candidate(c.id, family, parts.score, relevance(family, parts), parts, f, c.embedding))
        }

        val thr = dynamicThreshold(sig.size, scored.map { it.score }, target = limit)
        val freeMin = maxOf(30.0, thr - 20.0)
        val kept = scored.filter { it.score >= if (it.family == FAMILY_FREE) freeMin else thr }

        val simCache = mutableMapOf<Pair<String, String>, Double>()
        val index = kept.associateBy { it.id }
        val simFn: (String, String) -> Double = { a, b ->
            val key = if (a < b) a to b else b to a
            simCache.getOrPut(key) {
                val xa = index[a]
                val xb = index[b]
                if (xa == null || xb == null) 0.0
                else pairwiseSimilarity(xa.feat, xa.emb, xb.feat, xb.emb)
            }
        }

        val chosen = selectCandidates(kept, limit, mix, simFn, mmrLambda)
        val refsById = liked.associateBy { it.id }
        val items = chosen.map { x ->
            var perGroup: Map<String, Double> = emptyMap()
            var nearName: String? = null
            if (x.parts.nearest.isNotEmpty()) {
                val nid = x.parts.nearest.first().first
                nearName = byId[nid]?.name
                val rFeat = refsById[nid]?.feat
                if (rFeat != null) {
                    perGroup = traitSimilarity(x.feat, rFeat).perGroup
                }
            }
            val shared = (traitKeys(x.feat) intersect positive).sorted()
            val (reasons, text) = buildExplanation(x.family, perGroup, nearName, shared, x.parts.newKeys)
            Recommendation(
                characterId = x.id,
                compatibility = round(x.score * 10.0) / 10.0,
                confidence = round(x.parts.confidence * 1000.0) / 10.0,
                category = x.family,
                reasons = reasons,
                text = text,
                parts = x.parts,
                modelVersion = VERSION
            )
        }

        val clusters = clusterTastes(liked.map { Triple(it.id, it.feat, it.signal) })
        val meta = RecommendationMeta(
            threshold = thr,
            maturity = round(mat * 1000.0) / 1000.0,
            nSignals = sig.size,
            nCandidates = scored.size,
            nSelected = items.size,
            mix = mixCounts(limit, mix),
            tasteClusters = clusters,
            nEvents = nEvents
        )
        return RecommendationResult(items, meta, weights)
    }
}
