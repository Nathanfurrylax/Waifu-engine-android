package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WaifuDao {
    // Session
    @Query("SELECT * FROM app_session WHERE id = 1")
    fun observeSession(): Flow<AppSessionEntity?>

    @Query("SELECT * FROM app_session WHERE id = 1")
    suspend fun getSession(): AppSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSession(session: AppSessionEntity)

    // Characters
    @Query("SELECT * FROM characters ORDER BY name COLLATE NOCASE ASC")
    fun observeCharacters(): Flow<List<CharacterEntity>>

    @Query("SELECT * FROM characters ORDER BY name COLLATE NOCASE ASC")
    suspend fun getAllCharacters(): List<CharacterEntity>

    @Query("SELECT COUNT(*) FROM characters")
    suspend fun countCharacters(): Int

    @Query("SELECT * FROM characters WHERE id = :id")
    suspend fun getCharacter(id: String): CharacterEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCharacters(items: List<CharacterEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCharacter(item: CharacterEntity)

    // Events journal
    @Query("SELECT * FROM interaction_events WHERE userId = :userId ORDER BY createdAt ASC, id ASC")
    fun observeEvents(userId: String): Flow<List<InteractionEventEntity>>

    @Query("SELECT * FROM interaction_events WHERE userId = :userId ORDER BY createdAt ASC, id ASC")
    suspend fun getEvents(userId: String): List<InteractionEventEntity>

    @Insert
    suspend fun insertEvent(event: InteractionEventEntity): Long

    // Recommendations history
    @Query("SELECT * FROM recommendations WHERE userId = :userId ORDER BY createdAt DESC, position ASC LIMIT :limit")
    suspend fun getRecommendationHistory(userId: String, limit: Int): List<RecommendationEntity>

    @Query("SELECT * FROM recommendations WHERE userId = :userId ORDER BY createdAt DESC, position ASC LIMIT :limit")
    fun observeRecommendationHistory(userId: String, limit: Int): Flow<List<RecommendationEntity>>

    @Query("SELECT * FROM recommendations WHERE userId = :userId AND sessionId = :sessionId ORDER BY position ASC")
    suspend fun getSessionRecommendations(userId: String, sessionId: String): List<RecommendationEntity>

    @Query("SELECT sessionId FROM recommendations WHERE userId = :userId ORDER BY createdAt DESC LIMIT 1")
    suspend fun getLatestSessionId(userId: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecommendations(items: List<RecommendationEntity>)

    @Query("UPDATE recommendations SET opened = 1 WHERE id = :recId AND userId = :userId")
    suspend fun markRecommendationOpened(userId: String, recId: String)

    // User preferences
    @Query("SELECT * FROM user_preferences WHERE userId = :userId")
    suspend fun getPreferences(userId: String): UserPreferencesEntity?

    @Query("SELECT * FROM user_preferences WHERE userId = :userId")
    fun observePreferences(userId: String): Flow<UserPreferencesEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun savePreferences(prefs: UserPreferencesEntity)
}
