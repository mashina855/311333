package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface DatingDao {
    // Current User Profile queries
    @Query("SELECT * FROM user_profile WHERE id = 'current_user' LIMIT 1")
    fun getUserProfileFlow(): Flow<UserProfile?>

    @Query("SELECT * FROM user_profile WHERE id = 'current_user' LIMIT 1")
    suspend fun getUserProfile(): UserProfile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateUserProfile(profile: UserProfile)

    // Match Profiles queries
    @Query("SELECT * FROM match_profiles WHERE isBlocked = 0")
    fun getAllMatchProfilesFlow(): Flow<List<MatchProfile>>

    @Query("SELECT * FROM match_profiles WHERE id = :id")
    suspend fun getMatchProfile(id: String): MatchProfile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMatchProfiles(profiles: List<MatchProfile>)

    @Update
    suspend fun updateMatchProfile(profile: MatchProfile)

    @Query("UPDATE match_profiles SET isBlocked = 1 WHERE id = :profileId")
    suspend fun blockProfile(profileId: String)

    @Query("UPDATE match_profiles SET isLiked = NULL")
    suspend fun resetSwipes()

    // Chat Message queries
    @Query("SELECT * FROM chat_messages WHERE matchId = :matchId ORDER BY timestamp ASC")
    fun getMessagesFlow(matchId: String): Flow<List<ChatMessage>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessage)

    @Query("SELECT * FROM chat_messages ORDER BY timestamp DESC")
    fun getAllMessagesFlow(): Flow<List<ChatMessage>>

    @Query("UPDATE chat_messages SET isRead = 1 WHERE matchId = :matchId AND senderId = 'match'")
    suspend fun markMessagesAsRead(matchId: String)

    // Activity Log queries
    @Query("SELECT * FROM activity_logs ORDER BY timestamp DESC")
    fun getActivityLogsFlow(): Flow<List<UserActivityLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivityLog(log: UserActivityLog)

    @Query("DELETE FROM activity_logs")
    suspend fun clearActivityLogs()
}
