package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "match_profiles")
data class MatchProfile(
    @PrimaryKey val id: String,
    val name: String,
    val age: Int,
    val gender: String, // "Male", "Female", "Other"
    val bio: String,
    val interests: String, // Comma-separated list of interests
    val avatarResName: String, // Resource identifier name
    val distanceKm: Double,
    val isVerified: Boolean,
    val isBlocked: Boolean = false,
    val isLiked: Boolean? = null, // null = unswiped, true = liked, false = passed
    val socialLink: String,
    val locationName: String
)

@Entity(tableName = "chat_messages")
data class ChatMessage(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val matchId: String,
    val senderId: String, // "me" or "match"
    val message: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isRead: Boolean = false
)

@Entity(tableName = "activity_logs")
data class UserActivityLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val eventType: String, // "swipe_like", "swipe_pass", "message_sent", "premium_purchased", "profile_verified", "block_profile", "auth", "export"
    val details: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "user_profile")
data class UserProfile(
    @PrimaryKey val id: String = "current_user",
    val name: String = "Алексей",
    val phone: String = "+7 (999) 123-45-67",
    val gender: String = "Мужской",
    val bio: String = "Люблю спорт, путешествия и программирование. Ищу новые знакомства!",
    val interests: String = "Спорт, Путешествия, Искусство, Кофе",
    val isVerifiedBySelfie: Boolean = false,
    val selfiePhotoPath: String? = null,
    val isPremium: Boolean = false,
    val isTwoFactorEnabled: Boolean = false,
    val isBiometricsEnabled: Boolean = false,
    val appTheme: String = "system", // "light", "dark", "system"
    val language: String = "ru", // "ru", "en"
    
    // Notification Toggles
    val notifyNewLikes: Boolean = true,
    val notifyNewMessages: Boolean = true,
    val notifyImportantUpdates: Boolean = true,
    
    // Auth settings
    val isLoggedIn: Boolean = false,
    val authMethod: String = "", // "phone", "social"
    
    // Filters
    val filterGender: String = "Любой", // "Мужской", "Женский", "Любой"
    val filterMaxDistanceKm: Int = 50,
    val filterInterests: String = "" // filter by comma separated interests
)
