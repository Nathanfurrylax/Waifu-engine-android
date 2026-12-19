package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "characters")
data class CharacterEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val traitsJson: String,
    val source: String = "custom",
    val externalId: String? = null,
    val imageUrl: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "interaction_events")
data class InteractionEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: String,
    val characterId: String,
    val eventType: String,
    val payloadValue: String? = null,
    val payloadScore: Int? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "recommendations")
data class RecommendationEntity(
    @PrimaryKey val id: String,
    val sessionId: String,
    val userId: String,
    val characterId: String,
    val position: Int,
    val compatibility: Double,
    val confidence: Double,
    val category: String,
    val reasonsJson: String,
    val textJson: String,
    val partsJson: String,
    val modelVersion: String,
    val nEventsAtSession: Int,
    val thresholdAtSession: Double,
    val maturityAtSession: Double,
    val opened: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "user_preferences")
data class UserPreferencesEntity(
    @PrimaryKey val userId: String,
    val displayName: String,
    val mixJson: String,
    val manualWeightsJson: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "app_session")
data class AppSessionEntity(
    @PrimaryKey val id: Int = 1,
    val activeUserId: String? = null,
    val activeDisplayName: String? = null
)
