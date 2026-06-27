package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull

class DatingRepository(private val datingDao: DatingDao) {

    val userProfile: Flow<UserProfile?> = datingDao.getUserProfileFlow()
    val matchProfiles: Flow<List<MatchProfile>> = datingDao.getAllMatchProfilesFlow()
    val allMessages: Flow<List<ChatMessage>> = datingDao.getAllMessagesFlow()
    val activityLogs: Flow<List<UserActivityLog>> = datingDao.getActivityLogsFlow()

    suspend fun getUserProfile(): UserProfile? {
        return datingDao.getUserProfile()
    }

    suspend fun saveUserProfile(profile: UserProfile) {
        datingDao.insertOrUpdateUserProfile(profile)
    }

    suspend fun getMatchProfile(id: String): MatchProfile? {
        return datingDao.getMatchProfile(id)
    }

    suspend fun updateMatchProfile(profile: MatchProfile) {
        datingDao.updateMatchProfile(profile)
    }

    suspend fun blockProfile(id: String) {
        datingDao.blockProfile(id)
        insertActivityLog(
            "block_profile",
            "Заблокирован подозрительный профиль ID: $id"
        )
    }

    suspend fun resetSwipes() {
        datingDao.resetSwipes()
        insertActivityLog("system", "Сброшены все свайпы для повторного просмотра")
    }

    fun getMessagesFlow(matchId: String): Flow<List<ChatMessage>> {
        return datingDao.getMessagesFlow(matchId)
    }

    suspend fun sendMessage(matchId: String, senderId: String, text: String) {
        val msg = ChatMessage(
            matchId = matchId,
            senderId = senderId,
            message = text,
            timestamp = System.currentTimeMillis()
        )
        datingDao.insertMessage(msg)
        if (senderId == "me") {
            insertActivityLog("message_sent", "Отправлено сообщение в чат с ID: $matchId")
        }
    }

    suspend fun markMessagesAsRead(matchId: String) {
        datingDao.markMessagesAsRead(matchId)
    }

    suspend fun insertActivityLog(eventType: String, details: String) {
        val log = UserActivityLog(
            eventType = eventType,
            details = details,
            timestamp = System.currentTimeMillis()
        )
        datingDao.insertActivityLog(log)
    }

    suspend fun clearActivityLogs() {
        datingDao.clearActivityLogs()
    }

    // Seeds the database with pre-defined match profiles if it's empty
    suspend fun seedDatabaseIfEmpty() {
        // Seed current user if not exists
        val currentProfile = datingDao.getUserProfile()
        if (currentProfile == null) {
            datingDao.insertOrUpdateUserProfile(UserProfile(isLoggedIn = false))
        }

        // Seed match profiles if empty
        val list = datingDao.getAllMatchProfilesFlow().firstOrNull() ?: emptyList()
        if (list.isEmpty()) {
            val seedProfiles = listOf(
                MatchProfile(
                    id = "match_anna",
                    name = "Анна",
                    age = 24,
                    gender = "Женский",
                    bio = "Люблю утренний кофе, пешие прогулки по паркам и фотографировать закаты. Ищу кого-то для совместных приключений!",
                    interests = "Кофе, Фотография, Путешествия, Искусство",
                    avatarResName = "img_match_anna_1782582413004",
                    distanceKm = 4.2,
                    isVerified = true,
                    isBlocked = false,
                    isLiked = null,
                    socialLink = "t.me/anna_ph",
                    locationName = "Москва"
                ),
                MatchProfile(
                    id = "match_dmitry",
                    name = "Дмитрий",
                    age = 26,
                    gender = "Мужской",
                    bio = "Увлекаюсь сноубордом, гитарой и архитектурой. Всегда рад пообщаться об искусстве и технологиях за чашкой чая.",
                    interests = "Спорт, Музыка, Искусство, Кофе",
                    avatarResName = "img_match_dmitry_1782582425537",
                    distanceKm = 12.5,
                    isVerified = true,
                    isBlocked = false,
                    isLiked = null,
                    socialLink = "instagram.com/dima_guitar",
                    locationName = "Санкт-Петербург"
                ),
                MatchProfile(
                    id = "match_elena",
                    name = "Елена",
                    age = 22,
                    gender = "Женский",
                    bio = "Занимаюсь современной хореографией, обожаю книги по психологии и научно-популярные подкасты. Давай найдем общие темы!",
                    interests = "Искусство, Книги, Спорт, Кино",
                    avatarResName = "img_match_elena_1782582437446",
                    distanceKm = 7.8,
                    isVerified = true,
                    isBlocked = false,
                    isLiked = null,
                    socialLink = "t.me/elena_dance",
                    locationName = "Екатеринбург"
                ),
                MatchProfile(
                    id = "match_pavel",
                    name = "Павел (Подозрительный)",
                    age = 29,
                    gender = "Мужской",
                    bio = "Предлагаю супер-выгодные финансовые вложения и быстрый доход! Никакого риска. Пиши сразу в личку.",
                    interests = "Финансы, Крипта, Путешествия",
                    avatarResName = "ic_launcher_foreground", // Use fallback launcher icon for spammer
                    distanceKm = 1.1,
                    isVerified = false, // Unverified profile to simulate block/reporting!
                    isBlocked = false,
                    isLiked = null,
                    socialLink = "t.me/pavel_easy_money",
                    locationName = "Москва"
                ),
                MatchProfile(
                    id = "match_sofia",
                    name = "София",
                    age = 25,
                    gender = "Женский",
                    bio = "Дизайнер интерфейсов. Обожаю йогу, минимализм, чайные церемонии и прогулки на велосипеде.",
                    interests = "Дизайн, Спорт, Кофе, Искусство",
                    avatarResName = "img_match_anna_1782582413004", // Re-use Anna for Sofia as we only generated 3 avatars
                    distanceKm = 3.1,
                    isVerified = true,
                    isBlocked = false,
                    isLiked = null,
                    socialLink = "behance.net/sofia_ui",
                    locationName = "Казань"
                )
            )
            datingDao.insertMatchProfiles(seedProfiles)
        }
    }
}
