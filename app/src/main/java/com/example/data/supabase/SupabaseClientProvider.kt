package com.example.data.supabase

import com.example.BuildConfig
import com.example.engine.Character
import com.example.engine.Trait
import com.example.engine.extractTraitsFromText
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.serializer.KotlinXSerializer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

object SupabaseClientProvider {
    private const val PLACEHOLDER_KEY = "SUPABASE_ANON_KEY_DEFAULT_VALUE"

    val supabaseUrl: String
        get() = BuildConfig.SUPABASE_URL.trim()

    private val supabaseKey: String
        get() = BuildConfig.SUPABASE_ANON_KEY.trim()

    val isConfigured: Boolean
        get() = supabaseUrl.startsWith("https://") &&
            supabaseKey.isNotEmpty() &&
            supabaseKey != PLACEHOLDER_KEY

    val client: SupabaseClient? by lazy {
        if (!isConfigured) {
            null
        } else {
            createSupabaseClient(
                supabaseUrl = supabaseUrl,
                supabaseKey = supabaseKey
            ) {
                defaultSerializer = KotlinXSerializer(
                    Json {
                        ignoreUnknownKeys = true
                        coerceInputValues = true
                    }
                )
                install(Postgrest)
                install(Auth)
            }
        }
    }

    /**
     * Fetches the public catalog (`characters`, `traits`, `character_traits`) from Supabase Postgrest.
     * Falls back cleanly if the tables have not been created yet or the device is offline.
     */
    suspend fun fetchCatalog(): Result<List<Character>> = withContext(Dispatchers.IO) {
        val activeClient = client
            ?: return@withContext Result.failure(IllegalStateException("Clé SUPABASE_ANON_KEY non configurée."))
        runCatching {
            val remoteChars = activeClient.from("characters")
                .select()
                .decodeList<SupabaseCharacterDto>()

            val traitMap = runCatching {
                activeClient.from("traits").select().decodeList<SupabaseTraitDto>()
                    .associateBy { it.id }
            }.getOrDefault(emptyMap())

            val linksByChar = runCatching {
                activeClient.from("character_traits").select().decodeList<SupabaseCharacterTraitDto>()
                    .groupBy { it.characterId }
            }.getOrDefault(emptyMap())

            remoteChars.map { dto ->
                val traits = linksByChar[dto.id].orEmpty().mapNotNull { link ->
                    traitMap[link.traitId]?.let { t ->
                        Trait(
                            category = t.category,
                            value = t.value,
                            intensity = link.intensity.coerceIn(0.0, 1.0),
                            confidence = link.confidence.coerceIn(0.0, 1.0),
                            provenance = link.provenance
                        )
                    }
                }.ifEmpty {
                    extractTraitsFromText(dto.description.orEmpty())
                }
                val safeImageUrl = dto.imageUrl?.trim()
                    ?.takeIf { it.startsWith("https://") || it.startsWith("http://") }
                Character(
                    id = dto.id,
                    name = dto.name,
                    description = dto.description.orEmpty(),
                    traits = traits,
                    source = dto.source,
                    externalId = dto.externalId,
                    imageUrl = safeImageUrl
                )
            }
        }
    }
}
