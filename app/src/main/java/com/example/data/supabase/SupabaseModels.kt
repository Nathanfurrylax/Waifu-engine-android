package com.example.data.supabase

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Remote DTOs matching the PostgreSQL schema (`characters`, `traits`, `character_traits`)
 * from the Waifu Recommendation Engine backend.
 */
@Serializable
data class SupabaseCharacterDto(
    val id: String,
    val name: String,
    val description: String? = null,
    val source: String = "custom",
    @SerialName("external_id") val externalId: String? = null,
    @SerialName("image_url") val imageUrl: String? = null
)

@Serializable
data class SupabaseTraitDto(
    val id: String,
    val category: String,
    val value: String
)

@Serializable
data class SupabaseCharacterTraitDto(
    @SerialName("character_id") val characterId: String,
    @SerialName("trait_id") val traitId: String,
    val intensity: Double = 1.0,
    val confidence: Double = 1.0,
    val provenance: String = "manual"
)

sealed interface SupabaseSyncResult {
    data class Success(val syncedCount: Int) : SupabaseSyncResult
    data object NotConfigured : SupabaseSyncResult
    data class Error(val message: String) : SupabaseSyncResult
}
