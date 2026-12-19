package com.example.data

import com.example.data.supabase.SupabaseClientProvider
import com.example.data.supabase.SupabaseSyncResult
import com.example.engine.Character
import com.example.engine.DEFAULT_MIX
import com.example.engine.FAMILIES
import com.example.engine.FEEDBACK_VALUES
import com.example.engine.HashingEmbedder
import com.example.engine.InteractionEvent
import com.example.engine.LIKED_MIN
import com.example.engine.ProfileTraitRow
import com.example.engine.ReasonEntry
import com.example.engine.Recommendation
import com.example.engine.RecommendationEngine
import com.example.engine.RecommendationMeta
import com.example.engine.RecommendationResult
import com.example.engine.ScoreParts
import com.example.engine.SeedData
import com.example.engine.Trait
import com.example.engine.UserProfile
import com.example.engine.adaptMix
import com.example.engine.buildStates
import com.example.engine.characterText
import com.example.engine.clusterTastes
import com.example.engine.extractTraitsFromText
import com.example.engine.learnTraitWeights
import com.example.engine.maturity
import com.example.engine.mixCounts
import com.example.engine.signals
import com.example.engine.stateSignal
import com.example.engine.toFeatures
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

class WaifuRepository(
    private val dao: WaifuDao,
    private val engine: RecommendationEngine = RecommendationEngine(),
    private val embedder: HashingEmbedder = HashingEmbedder()
) {
    private val embeddingCache = mutableMapOf<String, DoubleArray>()

    // --------------------------------------------------------- session / auth
    // TODO: Integrate Supabase Auth + Discord OAuth when SUPABASE_URL & SUPABASE_ANON_KEY are configured.
    val sessionFlow: Flow<AppSessionEntity?> = dao.observeSession()

    suspend fun signInLocal(rawName: String): AppSessionEntity = withContext(Dispatchers.IO) {
        val display = rawName.trim().ifEmpty { "Invité" }.take(32)
        val userId = "local_" + display.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), "_").trim('_').ifEmpty { "user" }
        val session = AppSessionEntity(id = 1, activeUserId = userId, activeDisplayName = display)
        dao.saveSession(session)
        ensurePrefs(userId, display)
        session
    }

    suspend fun signOut() = withContext(Dispatchers.IO) {
        dao.saveSession(AppSessionEntity(id = 1, activeUserId = null, activeDisplayName = null))
    }

    // --------------------------------------------------------- supabase sync
    val isSupabaseConfigured: Boolean
        get() = SupabaseClientProvider.isConfigured

    val supabaseUrl: String
        get() = SupabaseClientProvider.supabaseUrl

    suspend fun syncCatalogFromSupabase(): SupabaseSyncResult = withContext(Dispatchers.IO) {
        if (!SupabaseClientProvider.isConfigured) {
            return@withContext SupabaseSyncResult.NotConfigured
        }
        val result = SupabaseClientProvider.fetchCatalog()
        result.fold(
            onSuccess = { remoteChars ->
                if (remoteChars.isNotEmpty()) {
                    dao.insertCharacters(remoteChars.map { it.toEntity() })
                    remoteChars.forEach { embeddingCache.remove(it.id) }
                }
                SupabaseSyncResult.Success(remoteChars.size)
            },
            onFailure = { err ->
                SupabaseSyncResult.Error(err.message ?: "Erreur réseau Supabase")
            }
        )
    }

    suspend fun seedIfNeeded() = withContext(Dispatchers.IO) {
        if (dao.countCharacters() == 0) {
            val entities = SeedData.sampleCharacters().map { ch ->
                ch.toEntity()
            }
            dao.insertCharacters(entities)
        }
    }

    // -------------------------------------------------------------- characters
    fun observeCharacters(): Flow<List<Character>> =
        dao.observeCharacters().map { list -> list.map { it.toDomainWithEmbedding() } }

    fun observeEvents(userId: String): Flow<List<InteractionEvent>> =
        dao.observeEvents(userId).map { list -> list.map { it.toDomain() } }

    fun observeHistory(userId: String, limit: Int = 100): Flow<List<Recommendation>> =
        dao.observeRecommendationHistory(userId, limit).map { list -> list.map { it.toDomain() } }

    suspend fun createCharacter(
        name: String,
        description: String,
        archetype: String?,
        imageUrl: String?
    ): Character = withContext(Dispatchers.IO) {
        val trimmedName = name.trim()
        require(trimmedName.isNotEmpty()) { "Le nom est obligatoire." }
        val trimmedDesc = description.trim()
        val autoTraits = extractTraitsFromText(trimmedDesc).toMutableList()
        if (!archetype.isNullOrBlank()) {
            val normArch = archetype.trim().lowercase(Locale.ROOT)
            autoTraits.removeAll { it.category == "archetype" }
            autoTraits.add(0, Trait("archetype", normArch, intensity = 1.0, confidence = 1.0, provenance = "manual"))
        }
        val cleanUrl = imageUrl?.trim()?.takeIf { it.startsWith("http://") || it.startsWith("https://") }
        val id = "char_custom_${UUID.randomUUID().toString().take(8)}"
        val ch = Character(
            id = id,
            name = trimmedName,
            description = trimmedDesc,
            traits = autoTraits,
            source = "custom",
            imageUrl = cleanUrl
        )
        dao.insertCharacter(ch.toEntity())
        ch.copy(embedding = embeddingFor(ch))
    }

    // ------------------------------------------------------------ interactions
    suspend fun addFavorite(userId: String, characterId: String) = withContext(Dispatchers.IO) {
        val states = buildStates(dao.getEvents(userId).map { it.toDomain() })
        if (states[characterId]?.favorite != true) {
            dao.insertEvent(InteractionEventEntity(userId = userId, characterId = characterId, eventType = "favorite_added"))
        }
    }

    suspend fun removeFavorite(userId: String, characterId: String) = withContext(Dispatchers.IO) {
        val states = buildStates(dao.getEvents(userId).map { it.toDomain() })
        if (states[characterId]?.favorite == true) {
            dao.insertEvent(InteractionEventEntity(userId = userId, characterId = characterId, eventType = "favorite_removed"))
        }
    }

    suspend fun toggleFavorite(userId: String, characterId: String): Boolean = withContext(Dispatchers.IO) {
        val states = buildStates(dao.getEvents(userId).map { it.toDomain() })
        val isFav = states[characterId]?.favorite == true
        if (isFav) {
            dao.insertEvent(InteractionEventEntity(userId = userId, characterId = characterId, eventType = "favorite_removed"))
        } else {
            dao.insertEvent(InteractionEventEntity(userId = userId, characterId = characterId, eventType = "favorite_added"))
        }
        !isFav
    }

    suspend fun rate(userId: String, characterId: String, score: Int) = withContext(Dispatchers.IO) {
        require(score in 1..10) { "La note doit être un entier entre 1 et 10." }
        val states = buildStates(dao.getEvents(userId).map { it.toDomain() })
        val existing = states[characterId]?.rating
        if (existing == score) return@withContext
        dao.insertEvent(
            InteractionEventEntity(
                userId = userId,
                characterId = characterId,
                eventType = if (existing != null) "rating_updated" else "rating_created",
                payloadScore = score
            )
        )
    }

    suspend fun feedback(userId: String, characterId: String, value: String) = withContext(Dispatchers.IO) {
        require(value in FEEDBACK_VALUES || value == "not_interested") { "Valeur de feedback invalide." }
        dao.insertEvent(
            InteractionEventEntity(
                userId = userId,
                characterId = characterId,
                eventType = "feedback_changed",
                payloadValue = value
            )
        )
    }

    suspend fun markOpened(userId: String, recId: String) = withContext(Dispatchers.IO) {
        if (recId.isNotBlank()) dao.markRecommendationOpened(userId, recId)
    }

    // --------------------------------------------------------- recommendations
    suspend fun recommendations(userId: String, limit: Int = 20, refresh: Boolean = false): RecommendationResult =
        withContext(Dispatchers.IO) {
            val events = dao.getEvents(userId).map { it.toDomain() }
            val latestSessionId = dao.getLatestSessionId(userId)
            val latestItems = if (latestSessionId != null) {
                dao.getSessionRecommendations(userId, latestSessionId)
            } else emptyList()

            val fresh = latestItems.isNotEmpty() && latestItems.first().nEventsAtSession == events.size
            val chars = dao.getAllCharacters().map { it.toDomainWithEmbedding() }
            val byId = chars.associateBy { it.id }
            val states = buildStates(events)

            if (fresh && !refresh) {
                val recs = latestItems.take(limit).map { it.toDomain() }
                val sig = signals(states)
                val prefs = ensurePrefs(userId)
                val weights = learnTraitWeights(states, byId, decodeWeights(prefs.manualWeightsJson))
                val meta = RecommendationMeta(
                    threshold = latestItems.first().thresholdAtSession,
                    maturity = latestItems.first().maturityAtSession,
                    nSignals = sig.size,
                    nCandidates = chars.size,
                    nSelected = recs.size,
                    mix = mixCounts(limit, decodeMix(prefs.mixJson)),
                    tasteClusters = emptyList(),
                    nEvents = events.size,
                    cached = true
                )
                return@withContext RecommendationResult(recs, meta, weights)
            }

            val prefs = ensurePrefs(userId)
            val mix = adaptCurrentMix(userId, prefs, states)
            val manual = decodeWeights(prefs.manualWeightsJson)
            val exclude = if (fresh && refresh) latestItems.map { it.characterId }.toSet() else emptySet()

            var result = engine.recommend(chars, states, limit, mix, manual, exclude, events.size)
            if (exclude.isNotEmpty() && result.items.size < limit) {
                result = engine.recommend(chars, states, limit, mix, manual, emptySet(), events.size)
            }

            val sessionId = UUID.randomUUID().toString()
            val now = System.currentTimeMillis()
            val savedItems = result.items.mapIndexed { idx, rec ->
                val rid = UUID.randomUUID().toString()
                rec.copy(id = rid, createdAt = now)
            }
            val entities = savedItems.mapIndexed { idx, rec ->
                RecommendationEntity(
                    id = rec.id,
                    sessionId = sessionId,
                    userId = userId,
                    characterId = rec.characterId,
                    position = idx,
                    compatibility = rec.compatibility,
                    confidence = rec.confidence,
                    category = rec.category,
                    reasonsJson = encodeReasons(rec.reasons),
                    textJson = encodeStringList(rec.text),
                    partsJson = encodeParts(rec.parts),
                    modelVersion = rec.modelVersion,
                    nEventsAtSession = events.size,
                    thresholdAtSession = result.meta.threshold,
                    maturityAtSession = result.meta.maturity,
                    createdAt = now
                )
            }
            if (entities.isNotEmpty()) dao.insertRecommendations(entities)
            result.copy(items = savedItems)
        }

    // ---------------------------------------------------------------- profile
    suspend fun profile(userId: String): UserProfile = withContext(Dispatchers.IO) {
        val events = dao.getEvents(userId).map { it.toDomain() }
        val states = buildStates(events)
        val sig = signals(states)
        val chars = dao.getAllCharacters().map { it.toDomainWithEmbedding() }
        val byId = chars.associateBy { it.id }
        val prefs = ensurePrefs(userId)
        val manual = decodeWeights(prefs.manualWeightsJson)
        val weights = learnTraitWeights(states, byId, manual)
        val ranked = weights.entries.sortedBy { it.value.weight }

        fun toRow(entry: Map.Entry<String, com.example.engine.TraitWeight>): ProfileTraitRow {
            val cat = entry.key.substringBefore(':')
            val valStr = entry.key.substringAfter(':')
            return ProfileTraitRow(
                trait = entry.key,
                category = cat,
                value = valStr,
                weight = entry.value.weight,
                confidence = entry.value.confidence,
                positive = entry.value.positiveCount,
                negative = entry.value.negativeCount,
                isManual = manual.containsKey(entry.key)
            )
        }

        val likedIds = sig.entries.filter { it.value >= LIKED_MIN && it.key in byId }.map { it.key }
        val clusters = clusterTastes(
            likedIds.map { cid -> Triple(cid, toFeatures(byId.getValue(cid)), sig.getValue(cid)) }
        )
        val latestSessionId = dao.getLatestSessionId(userId)
        val latestThreshold = latestSessionId?.let { sid ->
            dao.getSessionRecommendations(userId, sid).firstOrNull()?.thresholdAtSession
        }

        UserProfile(
            nSignals = sig.size,
            maturity = maturity(sig.size),
            favorites = states.values.count { it.favorite },
            ratings = states.values.count { it.rating != null },
            topTraits = ranked.takeLast(12).reversed().filter { it.value.weight > 1.0 }.map(::toRow),
            avoidedTraits = ranked.take(12).filter { it.value.weight < 1.0 }.map(::toRow),
            tasteGroups = clusters.map { list -> list.mapNotNull { byId[it]?.name } },
            mix = decodeMix(prefs.mixJson),
            manualWeights = manual,
            threshold = latestThreshold
        )
    }

    suspend fun updateWeight(userId: String, traitKey: String, value: Double?) = withContext(Dispatchers.IO) {
        val prefs = ensurePrefs(userId)
        val manual = decodeWeights(prefs.manualWeightsJson).toMutableMap()
        if (value == null) {
            manual.remove(traitKey)
        } else {
            manual[traitKey] = value.coerceIn(0.0, 3.0)
        }
        dao.savePreferences(
            prefs.copy(
                manualWeightsJson = encodeWeights(manual),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    private suspend fun ensurePrefs(userId: String, displayName: String = "Invité"): UserPreferencesEntity {
        return dao.getPreferences(userId) ?: UserPreferencesEntity(
            userId = userId,
            displayName = displayName,
            mixJson = encodeMix(DEFAULT_MIX),
            manualWeightsJson = "{}"
        ).also { dao.savePreferences(it) }
    }

    private suspend fun adaptCurrentMix(
        userId: String,
        prefs: UserPreferencesEntity,
        states: Map<String, com.example.engine.CharacterState>
    ): Map<String, Double> {
        val currentMix = decodeMix(prefs.mixJson)
        val stats = FAMILIES.associateWith { intArrayOf(0, 0) }
        val seen = mutableSetOf<String>()
        for (rec in dao.getRecommendationHistory(userId, 500)) {
            if (!seen.add(rec.characterId)) continue
            val st = states[rec.characterId] ?: continue
            if (!st.interacted) continue
            val arr = stats[rec.category] ?: continue
            arr[0] += 1
            if ((stateSignal(st) ?: 0.0) >= 0.3) arr[1] += 1
        }
        val adapted = adaptMix(currentMix, stats.mapValues { it.value[0] to it.value[1] })
        if (adapted != currentMix) {
            dao.savePreferences(
                prefs.copy(
                    mixJson = encodeMix(adapted),
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
        return adapted
    }

    private fun embeddingFor(character: Character): DoubleArray {
        return embeddingCache.getOrPut(character.id) {
            embedder.encode(characterText(character))
        }
    }

    private fun CharacterEntity.toDomainWithEmbedding(): Character {
        val base = Character(
            id = id,
            name = name,
            description = description,
            traits = decodeTraits(traitsJson),
            source = source,
            externalId = externalId,
            imageUrl = imageUrl
        )
        return base.copy(embedding = embeddingFor(base))
    }

    private fun Character.toEntity(): CharacterEntity = CharacterEntity(
        id = id,
        name = name,
        description = description,
        traitsJson = encodeTraits(traits),
        source = source,
        externalId = externalId,
        imageUrl = imageUrl
    )

    private fun InteractionEventEntity.toDomain(): InteractionEvent = InteractionEvent(
        id = id,
        userId = userId,
        characterId = characterId,
        eventType = eventType,
        payloadValue = payloadValue,
        payloadScore = payloadScore,
        createdAt = createdAt
    )

    private fun RecommendationEntity.toDomain(): Recommendation = Recommendation(
        id = id,
        characterId = characterId,
        compatibility = compatibility,
        confidence = confidence,
        category = category,
        reasons = decodeReasons(reasonsJson),
        text = decodeStringList(textJson),
        parts = decodeParts(partsJson),
        modelVersion = modelVersion,
        createdAt = createdAt
    )

    // -------------------------------------------------------- JSON serialization
    private fun encodeTraits(traits: List<Trait>): String {
        val arr = JSONArray()
        for (t in traits) {
            arr.put(JSONObject().apply {
                put("category", t.category)
                put("value", t.value)
                put("intensity", t.intensity)
                put("confidence", t.confidence)
                put("provenance", t.provenance)
            })
        }
        return arr.toString()
    }

    private fun decodeTraits(json: String): List<Trait> = runCatching {
        val arr = JSONArray(json)
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            Trait(
                category = o.getString("category"),
                value = o.getString("value"),
                intensity = o.optDouble("intensity", 1.0),
                confidence = o.optDouble("confidence", 1.0),
                provenance = o.optString("provenance", "manual")
            )
        }
    }.getOrDefault(emptyList())

    private fun encodeReasons(reasons: List<ReasonEntry>): String {
        val arr = JSONArray()
        reasons.forEach { r ->
            arr.put(JSONObject().apply {
                put("trait", r.trait)
                put("similarity", r.similarity)
            })
        }
        return arr.toString()
    }

    private fun decodeReasons(json: String): List<ReasonEntry> = runCatching {
        val arr = JSONArray(json)
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            ReasonEntry(o.getString("trait"), o.optDouble("similarity", 0.0))
        }
    }.getOrDefault(emptyList())

    private fun encodeStringList(items: List<String>): String = JSONArray(items).toString()

    private fun decodeStringList(json: String): List<String> = runCatching {
        val arr = JSONArray(json)
        List(arr.length()) { i -> arr.getString(i) }
    }.getOrDefault(emptyList())

    private fun encodeParts(parts: ScoreParts): String = JSONObject().apply {
        parts.c?.let { put("C", it) }
        parts.e?.let { put("E", it) }
        parts.p?.let { put("P", it) }
        parts.d?.let { put("D", it) }
        put("confidence", parts.confidence)
        put("score", parts.score)
        put("newKeys", JSONArray(parts.newKeys))
    }.toString()

    private fun decodeParts(json: String): ScoreParts = runCatching {
        val o = JSONObject(json)
        ScoreParts(
            c = if (o.has("C") && !o.isNull("C")) o.getDouble("C") else null,
            e = if (o.has("E") && !o.isNull("E")) o.getDouble("E") else null,
            p = if (o.has("P") && !o.isNull("P")) o.getDouble("P") else null,
            d = if (o.has("D") && !o.isNull("D")) o.getDouble("D") else null,
            confidence = o.optDouble("confidence", 0.0),
            score = o.optDouble("score", 0.0),
            newKeys = o.optJSONArray("newKeys")?.let { a -> List(a.length()) { a.getString(it) } }.orEmpty()
        )
    }.getOrDefault(ScoreParts())

    private fun encodeMix(mix: Map<String, Double>): String = JSONObject().apply {
        FAMILIES.forEach { f -> put(f, mix[f] ?: DEFAULT_MIX.getValue(f)) }
    }.toString()

    private fun decodeMix(json: String): Map<String, Double> = runCatching {
        val o = JSONObject(json)
        FAMILIES.associateWith { f -> o.optDouble(f, DEFAULT_MIX.getValue(f)) }
    }.getOrDefault(DEFAULT_MIX)

    private fun encodeWeights(map: Map<String, Double>): String = JSONObject().apply {
        map.forEach { (k, v) -> put(k, v) }
    }.toString()

    private fun decodeWeights(json: String): Map<String, Double> = runCatching {
        val o = JSONObject(json)
        buildMap {
            o.keys().forEach { k -> put(k, o.getDouble(k)) }
        }
    }.getOrDefault(emptyMap())
}
