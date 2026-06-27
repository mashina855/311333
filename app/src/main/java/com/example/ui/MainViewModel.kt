package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: DatingRepository
    
    // UI Navigation State
    private val _currentScreen = MutableStateFlow<Screen>(Screen.Auth)
    val currentScreen: StateFlow<Screen> = _currentScreen.asStateFlow()

    private val _activeTab = MutableStateFlow(Tab.Swipe)
    val activeTab: StateFlow<Tab> = _activeTab.asStateFlow()

    private val _selectedChatMatchId = MutableStateFlow<String?>(null)
    val selectedChatMatchId: StateFlow<String?> = _selectedChatMatchId.asStateFlow()

    // Notification State for Banner Overlay
    private val _realtimeNotification = MutableStateFlow<NotificationEvent?>(null)
    val realtimeNotification: StateFlow<NotificationEvent?> = _realtimeNotification.asStateFlow()

    // Match Success Dialog State
    private val _recentMatchProfile = MutableStateFlow<MatchProfile?>(null)
    val recentMatchProfile: StateFlow<MatchProfile?> = _recentMatchProfile.asStateFlow()

    // Filters UI State
    val filterGender = MutableStateFlow("Любой")
    val filterMaxDistance = MutableStateFlow(50f)
    val filterInterest = MutableStateFlow("")

    // Simulated Authentication Fields
    val authPhone = MutableStateFlow("")
    val authSmsCode = MutableStateFlow("")
    val is2faStep = MutableStateFlow(false)
    val biometricsStatusMessage = MutableStateFlow("")

    // Simulated Payments Fields
    val selectedPaymentMethod = MutableStateFlow("SBP") // "SBP", "CARD", "SBERPAY"
    val isPaying = MutableStateFlow(false)

    // Selfie Verification UI State
    val isVerifyingSelfie = MutableStateFlow(false)
    val verificationProgress = MutableStateFlow(0f)

    // Cloud Sync UI State
    val isSyncingCloud = MutableStateFlow(false)
    val syncProgress = MutableStateFlow(0f)

    init {
        val database = AppDatabase.getDatabase(application)
        repository = DatingRepository(database.datingDao())
        
        viewModelScope.launch {
            repository.seedDatabaseIfEmpty()
            
            // Check if user is already logged in
            val profile = repository.getUserProfile()
            if (profile != null && profile.isLoggedIn) {
                _currentScreen.value = Screen.Main
                // Restore filters in VM state
                filterGender.value = profile.filterGender
                filterMaxDistance.value = profile.filterMaxDistanceKm.toFloat()
                filterInterest.value = profile.filterInterests
            }
            
            // Start background notification simulation
            simulateBackgroundEvents()
        }
    }

    // Reactively observe room data
    val userProfile: StateFlow<UserProfile> = repository.userProfile
        .filterNotNull()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = UserProfile()
        )

    val allMatchProfiles: StateFlow<List<MatchProfile>> = repository.matchProfiles
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val activityLogs: StateFlow<List<UserActivityLog>> = repository.activityLogs
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Filtered swipe profiles stream
    val filteredProfiles: StateFlow<List<MatchProfile>> = combine(
        allMatchProfiles,
        filterGender,
        filterMaxDistance,
        filterInterest
    ) { profiles, gender, distance, interest ->
        profiles.filter { profile ->
            val genderMatch = gender == "Любой" || gender == "Any" || 
                    profile.gender.equals(gender, ignoreCase = true) ||
                    (gender == "Мужской" && profile.gender == "Мужской") ||
                    (gender == "Женский" && profile.gender == "Женский") ||
                    (gender == "Male" && profile.gender == "Мужской") ||
                    (gender == "Female" && profile.gender == "Женский")
            
            val distanceMatch = profile.distanceKm <= distance
            
            val interestMatch = if (interest.isBlank()) {
                true
            } else {
                profile.interests.contains(interest, ignoreCase = true)
            }
            
            profile.isLiked == null && genderMatch && distanceMatch && interestMatch
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // List of active matched chats (profiles where isLiked == true)
    val chatMatches: StateFlow<List<MatchProfile>> = allMatchProfiles
        .map { profiles -> profiles.filter { it.isLiked == true } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Flow of all chat messages across all matched profiles
    val allMessages: StateFlow<List<ChatMessage>> = repository.allMessages
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Current active chat messages
    val activeChatMessages: StateFlow<List<ChatMessage>> = selectedChatMatchId
        .flatMapLatest { id ->
            if (id != null) {
                repository.getMessagesFlow(id)
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Actions & Handlers
    fun navigateTo(screen: Screen) {
        _currentScreen.value = screen
    }

    fun setTab(tab: Tab) {
        _activeTab.value = tab
    }

    fun selectChat(matchId: String?) {
        _selectedChatMatchId.value = matchId
        if (matchId != null) {
            viewModelScope.launch {
                repository.markMessagesAsRead(matchId)
            }
        }
    }

    // Authentications
    fun loginWithPhone(phone: String) {
        if (phone.isBlank()) return
        viewModelScope.launch {
            if (userProfile.value.isTwoFactorEnabled) {
                is2faStep.value = true
                repository.insertActivityLog("auth", "Запрос 2FA для входа по номеру: $phone")
                showNotification("2FA", "SMS-код отправлен на номер $phone", "ic_launcher_foreground")
            } else {
                completeLogin("phone", phone)
            }
        }
    }

    fun verifySmsCode(code: String) {
        if (code == "1234" || code == "0000" || code.length == 4) {
            completeLogin("phone", authPhone.value)
        } else {
            biometricsStatusMessage.value = "Неверный код 2FA. Попробуйте '1234'"
        }
    }

    fun loginWithSocial(provider: String) {
        completeLogin("social", provider)
    }

    fun loginWithBiometrics() {
        viewModelScope.launch {
            if (userProfile.value.isBiometricsEnabled) {
                biometricsStatusMessage.value = "Биометрия успешно подтверждена"
                completeLogin("biometrics", "Biometrics")
            } else {
                biometricsStatusMessage.value = "Биометрический вход не включен в настройках"
            }
        }
    }

    private fun completeLogin(method: String, details: String) {
        viewModelScope.launch {
            val current = userProfile.value
            repository.saveUserProfile(
                current.copy(
                    isLoggedIn = true,
                    authMethod = method,
                    phone = if (method == "phone") details else current.phone,
                    name = if (method == "social") details else current.name
                )
            )
            repository.insertActivityLog("auth", "Успешный вход через: $method ($details)")
            _currentScreen.value = Screen.Main
            is2faStep.value = false
            biometricsStatusMessage.value = ""
        }
    }

    fun logout() {
        viewModelScope.launch {
            val current = userProfile.value
            repository.saveUserProfile(current.copy(isLoggedIn = false))
            repository.insertActivityLog("auth", "Пользователь вышел из аккаунта")
            _currentScreen.value = Screen.Auth
        }
    }

    // Swipes
    fun swipe(profile: MatchProfile, isLike: Boolean) {
        viewModelScope.launch {
            val updated = profile.copy(isLiked = isLike)
            repository.updateMatchProfile(updated)
            
            val actionName = if (isLike) "Лайк" else "Пропуск"
            repository.insertActivityLog(
                eventType = if (isLike) "swipe_like" else "swipe_pass",
                details = "$actionName для профиля: ${profile.name}, ${profile.age} лет"
            )

            // If user liked a verified profile, simulate a Match with 75% chance!
            if (isLike && (profile.isVerified || Math.random() < 0.5)) {
                delay(400) // Beautiful slight delay for visual suspense
                _recentMatchProfile.value = profile
                repository.insertActivityLog("match", "Взаимный лайк! Совпадение с ${profile.name}!")
                
                // Show floating realtime notification too!
                showNotification(
                    title = "Новое совпадение! ❤️",
                    message = "Вы и ${profile.name} понравились друг другу!",
                    avatarRes = profile.avatarResName
                )
                
                // Simulate an introductory message from the match after 3 seconds
                viewModelScope.launch {
                    delay(3000)
                    val introMsg = when (profile.id) {
                        "match_anna" -> "Привет! Очень рада совпадению! 😊 Расскажи, чем занимаешься?"
                        "match_dmitry" -> "Привет! Здорово, что наши интересы совпали. Как проходят твои выходные?"
                        "match_elena" -> "О, привет! Рада знакомству. Любишь современное искусство?"
                        "match_sofia" -> "Привет-привет! Твой профиль выглядит очень интересно. Поболтаем?"
                        else -> "Привет! Рад знакомству. Чем занимаешься в свободное время?"
                    }
                    repository.sendMessage(profile.id, "match", introMsg)
                    showNotification(
                        title = "${profile.name} прислал(а) сообщение",
                        message = introMsg,
                        avatarRes = profile.avatarResName
                    )
                }
            }
        }
    }

    fun closeMatchDialog() {
        _recentMatchProfile.value = null
    }

    // Block Suspicious Profile
    fun reportAndBlockProfile(profileId: String) {
        viewModelScope.launch {
            repository.blockProfile(profileId)
            showNotification(
                title = "Профиль заблокирован",
                message = "Подозрительный аккаунт успешно скрыт и отправлен на проверку модераторам.",
                avatarRes = "ic_launcher_foreground"
            )
        }
    }

    fun resetAllSwipes() {
        viewModelScope.launch {
            repository.resetSwipes()
        }
    }

    // Chat
    fun sendMessage(text: String) {
        val matchId = _selectedChatMatchId.value ?: return
        if (text.isBlank()) return
        
        viewModelScope.launch {
            repository.sendMessage(matchId, "me", text)
            
            // Simulate AI reply back in real time!
            delay(1500 + (Math.random() * 1500).toLong())
            val match = repository.getMatchProfile(matchId)
            val replyText = when (matchId) {
                "match_anna" -> if (text.contains("фото", ignoreCase = true)) {
                    "Да, я обожаю пленочную фотографию! 📸 Снимаю в основном на старый Зенит. А ты фотографируешь?"
                } else if (text.contains("путешеств", ignoreCase = true) || text.contains("город", ignoreCase = true)) {
                    "Я мечтаю съездить в Алтай этой осенью. Там невероятная природа! А какое твое лучшее путешествие?"
                } else {
                    "Интересно! Расскажи побольше. 😊 Чем обычно любишь заниматься по вечерам?"
                }
                "match_dmitry" -> if (text.contains("музык", ignoreCase = true) || text.contains("гитар", ignoreCase = true)) {
                    "Гитара — моя страсть! Играю в основном инди-рок. Могу как-нибудь напеть что-нибудь. 😉"
                } else if (text.contains("сноуборд", ignoreCase = true) || text.contains("спорт", ignoreCase = true)) {
                    "Сноуборд — это чистый адреналин! Каждую зиму езжу в Сочи или Шерегеш. Катаешься на чем-нибудь?"
                } else {
                    "Звучит здорово! Рад, что мы общаемся. Давай встретимся на следующей неделе?"
                }
                "match_elena" -> if (text.contains("книг", ignoreCase = true) || text.contains("психолог", ignoreCase = true)) {
                    "Психология помогает лучше понять себя и других. Сейчас читаю Эриха Фромма. Слышал о нем?"
                } else {
                    "Прекрасно! Хореография учит выражать эмоции без слов. А что тебя вдохновляет больше всего?"
                }
                else -> "Здорово! Обожаю общаться с интересными людьми. Расскажи подробнее!"
            }
            
            repository.sendMessage(matchId, "match", replyText)
            showNotification(
                title = match?.name ?: "Собеседник",
                message = replyText,
                avatarRes = match?.avatarResName ?: "ic_launcher_foreground"
            )
        }
    }

    // Settings & Toggles
    fun updateLanguage(lang: String) {
        viewModelScope.launch {
            val current = userProfile.value
            repository.saveUserProfile(current.copy(language = lang))
            repository.insertActivityLog("settings", "Язык интерфейса изменен на: ${lang.uppercase()}")
        }
    }

    fun updateTheme(theme: String) {
        viewModelScope.launch {
            val current = userProfile.value
            repository.saveUserProfile(current.copy(appTheme = theme))
            repository.insertActivityLog("settings", "Тема оформления изменена на: $theme")
        }
    }

    fun toggleTwoFactor(enabled: Boolean) {
        viewModelScope.launch {
            val current = userProfile.value
            repository.saveUserProfile(current.copy(isTwoFactorEnabled = enabled))
            repository.insertActivityLog(
                "settings",
                if (enabled) "Включена двухфакторная аутентификация" else "Отключена двухфакторная аутентификация"
            )
        }
    }

    fun toggleBiometrics(enabled: Boolean) {
        viewModelScope.launch {
            val current = userProfile.value
            repository.saveUserProfile(current.copy(isBiometricsEnabled = enabled))
            repository.insertActivityLog(
                "settings",
                if (enabled) "Включен вход по биометрии" else "Отключен вход по биометрии"
            )
        }
    }

    fun updateNotificationToggles(likes: Boolean, messages: Boolean, updates: Boolean) {
        viewModelScope.launch {
            val current = userProfile.value
            repository.saveUserProfile(
                current.copy(
                    notifyNewLikes = likes,
                    notifyNewMessages = messages,
                    notifyImportantUpdates = updates
                )
            )
            repository.insertActivityLog("settings", "Обновлены настройки уведомлений")
        }
    }

    fun updateProfileInfo(name: String, bio: String, interests: String, gender: String) {
        viewModelScope.launch {
            val current = userProfile.value
            repository.saveUserProfile(
                current.copy(
                    name = name,
                    bio = bio,
                    interests = interests,
                    gender = gender
                )
            )
            repository.insertActivityLog("settings", "Профиль успешно отредактирован")
        }
    }

    fun updateSearchFilters(gender: String, distanceKm: Int, interest: String) {
        viewModelScope.launch {
            val current = userProfile.value
            repository.saveUserProfile(
                current.copy(
                    filterGender = gender,
                    filterMaxDistanceKm = distanceKm,
                    filterInterests = interest
                )
            )
            filterGender.value = gender
            filterMaxDistance.value = distanceKm.toFloat()
            filterInterest.value = interest
            repository.insertActivityLog(
                "filters",
                "Установлены фильтры: Пол=$gender, Расстояние=${distanceKm}км, Интерес=$interest"
            )
        }
    }

    // Selfie Verification Simulator
    fun startSelfieVerification() {
        viewModelScope.launch {
            isVerifyingSelfie.value = true
            verificationProgress.value = 0f
            
            // Simulate camera frames / verification check
            for (i in 1..10) {
                delay(300)
                verificationProgress.value = i * 0.1f
            }
            
            val current = userProfile.value
            repository.saveUserProfile(current.copy(isVerifiedBySelfie = true))
            isVerifyingSelfie.value = false
            repository.insertActivityLog("profile_verified", "Профиль успешно верифицирован по селфи!")
            showNotification(
                title = "Профиль подтвержден! ✅",
                message = "Ваш аккаунт получил синюю галочку безопасности.",
                avatarRes = "ic_launcher_foreground"
            )
        }
    }

    // Premium Subscription Payments
    fun purchaseSubscription(tierName: String, priceRub: Int) {
        viewModelScope.launch {
            isPaying.value = true
            delay(2000) // Simulate Secure Gateway (Mir Pay / SberPay / Card)
            
            val current = userProfile.value
            repository.saveUserProfile(current.copy(isPremium = true))
            isPaying.value = false
            
            repository.insertActivityLog(
                "premium_purchased",
                "Приобретена подписка $tierName на сумму $priceRub руб. через ${selectedPaymentMethod.value}"
            )
            
            showNotification(
                title = "Премиум активирован! 💎",
                message = "Добро пожаловать в клуб Aesthetics of Love. Безлимитные лайки и расширенные фильтры открыты!",
                avatarRes = "ic_launcher_foreground"
            )
        }
    }

    // Real-time Cloud Backup Sync Simulator
    fun syncCloudData() {
        viewModelScope.launch {
            isSyncingCloud.value = true
            syncProgress.value = 0f
            
            for (i in 1..10) {
                delay(200)
                syncProgress.value = i * 0.1f
            }
            
            isSyncingCloud.value = false
            repository.insertActivityLog("cloud_sync", "Резервное копирование и синхронизация в облако завершены.")
            showNotification(
                title = "Синхронизация завершена ☁️",
                message = "Резервная копия ваших данных надежно сохранена в зашифрованном облаке.",
                avatarRes = "ic_launcher_foreground"
            )
        }
    }

    // Data Export: JSON & CSV
    fun exportDataAsJson(): String {
        return try {
            val user = userProfile.value
            val logs = activityLogs.value
            
            val root = JSONObject()
            
            val userJson = JSONObject()
            userJson.put("name", user.name)
            userJson.put("phone", user.phone)
            userJson.put("bio", user.bio)
            userJson.put("interests", user.interests)
            userJson.put("isVerified", user.isVerifiedBySelfie)
            userJson.put("isPremium", user.isPremium)
            userJson.put("language", user.language)
            root.put("user_profile", userJson)
            
            val logsArray = JSONArray()
            logs.forEach { log ->
                val l = JSONObject()
                l.put("eventType", log.eventType)
                l.put("details", log.details)
                l.put("timestamp", log.timestamp)
                logsArray.put(l)
            }
            root.put("activity_logs", logsArray)
            
            val result = root.toString(4)
            viewModelScope.launch {
                repository.insertActivityLog("export", "Экспортированы персональные данные в формате JSON")
                showNotification("Экспорт данных", "JSON файл успешно сгенерирован и сохранен.", "ic_launcher_foreground")
            }
            result
        } catch (e: Exception) {
            "{ \"error\": \"${e.localizedMessage}\" }"
        }
    }

    fun exportDataAsCsv(): String {
        return try {
            val user = userProfile.value
            val logs = activityLogs.value
            
            val csv = StringBuilder()
            csv.append("--- USER PROFILE ---\n")
            csv.append("Name,Phone,Bio,Interests,Verified,Premium,Language\n")
            csv.append("\"${user.name}\",\"${user.phone}\",\"${user.bio}\",\"${user.interests}\",${user.isVerifiedBySelfie},${user.isPremium},\"${user.language}\"\n\n")
            
            csv.append("--- USER ACTIVITY LOGS ---\n")
            csv.append("ID,Event Type,Details,Timestamp\n")
            logs.forEach { log ->
                csv.append("${log.id},\"${log.eventType}\",\"${log.details}\",${log.timestamp}\n")
            }
            
            val result = csv.toString()
            viewModelScope.launch {
                repository.insertActivityLog("export", "Экспортированы персональные данные в формате CSV")
                showNotification("Экспорт данных", "CSV файл успешно сгенерирован и сохранен.", "ic_launcher_foreground")
            }
            result
        } catch (e: Exception) {
            "error,export,${e.localizedMessage}"
        }
    }

    // Account Deletion
    fun deleteAccount() {
        viewModelScope.launch {
            // Delete current preference and logs
            repository.clearActivityLogs()
            repository.resetSwipes()
            repository.saveUserProfile(UserProfile(isLoggedIn = false))
            _currentScreen.value = Screen.Auth
            showNotification(
                title = "Аккаунт удален",
                message = "Ваши данные были полностью стерты в соответствии с GDPR и законами о конфиденциальности.",
                avatarRes = "ic_launcher_foreground"
            )
        }
    }

    // Helper to trigger in-app realtime floating notification
    private fun showNotification(title: String, message: String, avatarRes: String) {
        _realtimeNotification.value = NotificationEvent(title, message, avatarRes)
        viewModelScope.launch {
            delay(5000) // Auto-dismiss notification after 5 seconds
            if (_realtimeNotification.value?.message == message) {
                _realtimeNotification.value = null
            }
        }
    }

    // Periodically simulate background likes to keep the app fully dynamic!
    private fun simulateBackgroundEvents() {
        viewModelScope.launch {
            // Wait 12 seconds after start, then show a mock "someone liked you!"
            delay(12000)
            if (userProfile.value.isLoggedIn && userProfile.value.notifyNewLikes) {
                showNotification(
                    title = "Новый лайк! 💖",
                    message = "Кто-то проявил к вам интерес! Оформите Premium, чтобы увидеть его профиль сразу.",
                    avatarRes = "img_match_anna_1782582413004"
                )
                repository.insertActivityLog("system_notification", "Получено фоновое уведомление о новом лайке")
            }
            
            // Loop background updates to keep activity logs alive
            while (true) {
                delay(45000)
                if (userProfile.value.isLoggedIn) {
                    val randomEvent = listOf(
                        "Рекомендация: Попробуйте расширить радиус поиска для новых анкет!",
                        "Безопасность: Не передавайте личные данные сторонним контактам.",
                        "Важно: Пройдите проверку селфи, чтобы повысить доверие других пользователей на 80%."
                    ).random()
                    
                    if (userProfile.value.notifyImportantUpdates) {
                        showNotification(
                            title = "Совет по безопасности",
                            message = randomEvent,
                            avatarRes = "ic_launcher_foreground"
                        )
                        repository.insertActivityLog("system_tip", randomEvent)
                    }
                }
            }
        }
    }

    // Multi-Language localization dictionary
    fun t(key: String): String {
        val isEn = userProfile.value.language == "en"
        return if (isEn) {
            localizationEn[key] ?: key
        } else {
            localizationRu[key] ?: key
        }
    }

    private val localizationRu = mapOf(
        "app_title" to "Aesthetics of Love",
        "auth_welcome" to "Добро пожаловать в Aesthetics of Love",
        "auth_subtitle" to "Найдите свою идеальную пару в безопасной и уютной атмосфере",
        "phone_label" to "Номер телефона",
        "phone_placeholder" to "+7 (999) 123-45-67",
        "sms_label" to "Код из SMS",
        "sms_placeholder" to "Введите 1234",
        "btn_login" to "Войти по номеру",
        "btn_social_vk" to "Войти через Instagram",
        "btn_social_tg" to "Войти через Telegram",
        "btn_biometrics" to "Биометрический вход",
        "verify_code_btn" to "Подтвердить код",
        "two_factor_alert" to "Включена двухфакторная аутентификация",
        "swipe_tab" to "Знакомства",
        "chats_tab" to "Чаты",
        "profile_tab" to "Профиль",
        "verified_badge" to "Проверен",
        "unverified_badge" to "Не проверен",
        "verify_btn" to "Пройти верификацию по селфи",
        "verify_progress" to "Сканирование лица... Пожалуйста, не закрывайте приложение",
        "filters_title" to "Фильтры поиска",
        "filter_gender" to "Пол собеседника",
        "filter_distance" to "Максимальное расстояние: ",
        "filter_interests" to "Поиск по интересу",
        "filter_apply" to "Применить фильтры",
        "gender_any" to "Любой",
        "gender_male" to "Мужской",
        "gender_female" to "Женский",
        "distance_km" to "км",
        "no_more_profiles" to "Вокруг больше нет анкет! 😮",
        "reset_swipes_btn" to "Смотреть анкеты заново",
        "report_suspicious" to "Пожаловаться и заблокировать",
        "premium_banner_title" to "Подписка Aesthetics Premium",
        "premium_banner_sub" to "Безлимитные лайки, расширенные фильтры и продвинутые рекомендации!",
        "premium_buy_btn" to "Купить Premium за 299₽",
        "payment_title" to "Безопасная оплата",
        "payment_method" to "Способ оплаты",
        "pay_now" to "Оплатить",
        "settings_title" to "Настройки безопасности и темы",
        "settings_lang" to "Язык приложения",
        "settings_theme" to "Тема оформления",
        "theme_light" to "Светлая",
        "theme_dark" to "Темная",
        "theme_system" to "Системная",
        "two_factor_auth" to "Двухфакторная защита (SMS-код)",
        "biometrics" to "Биометрическая защита (Fingerprint/FaceID)",
        "notif_settings" to "Настройка уведомлений",
        "notif_likes" to "Новые лайки",
        "notif_messages" to "Новые сообщения",
        "notif_updates" to "Важные обновления",
        "data_management" to "Управление данными",
        "cloud_sync_btn" to "Синхронизация с облаком",
        "export_json" to "Экспортировать JSON",
        "export_csv" to "Экспортировать CSV",
        "delete_acc_btn" to "Удалить аккаунт навсегда",
        "delete_acc_confirm" to "Вы уверены? Все ваши совпадения и чаты будут безвозвратно стерты.",
        "delete_acc_yes" to "Да, удалить",
        "delete_acc_no" to "Отмена",
        "premium_badge" to "AESTHETICS PREMIUM 💎",
        "bio_title" to "О себе",
        "interests_title" to "Интересы",
        "analytics_title" to "Аналитика вашей активности",
        "analytics_swipes" to "Всего свайпов: ",
        "analytics_likes" to "Поставлено лайков: ",
        "analytics_passes" to "Пропущено анкет: ",
        "analytics_messages" to "Отправлено сообщений: ",
        "match_title" to "Это взаимно! ❤️",
        "match_text" to "Вы понравились друг другу! Напишите скорее первое сообщение.",
        "write_first_btn" to "Написать привет",
        "chat_input_placeholder" to "Напишите сообщение...",
        "chat_empty_title" to "Ваши совпадения",
        "chat_empty_sub" to "Здесь будут отображаться ваши чаты. Лайкните тех, кто вам нравится, чтобы начать разговор!",
        "save_profile" to "Сохранить профиль",
        "social_link_label" to "Ссылка на соцсеть",
        "sync_progress" to "Выполняется резервное копирование в облако..."
    )

    private val localizationEn = mapOf(
        "app_title" to "Aesthetics of Love",
        "auth_welcome" to "Welcome to Aesthetics of Love",
        "auth_subtitle" to "Find your ideal match in a safe and warm atmosphere",
        "phone_label" to "Phone Number",
        "phone_placeholder" to "+1 (555) 123-4567",
        "sms_label" to "SMS Verification Code",
        "sms_placeholder" to "Enter 1234",
        "btn_login" to "Login with Phone",
        "btn_social_vk" to "Login with Instagram",
        "btn_social_tg" to "Login with Telegram",
        "btn_biometrics" to "Biometric Login",
        "verify_code_btn" to "Verify Code",
        "two_factor_alert" to "Two-factor authentication is enabled",
        "swipe_tab" to "Dating",
        "chats_tab" to "Chats",
        "profile_tab" to "Profile",
        "verified_badge" to "Verified",
        "unverified_badge" to "Unverified",
        "verify_btn" to "Verify account by selfie",
        "verify_progress" to "Scanning face... Please do not close the app",
        "filters_title" to "Search Filters",
        "filter_gender" to "Partner Gender",
        "filter_distance" to "Max distance: ",
        "filter_interests" to "Filter by interest",
        "filter_apply" to "Apply Filters",
        "gender_any" to "Any",
        "gender_male" to "Male",
        "gender_female" to "Female",
        "distance_km" to "km",
        "no_more_profiles" to "No more profiles around! 😮",
        "reset_swipes_btn" to "View profiles again",
        "report_suspicious" to "Report and block",
        "premium_banner_title" to "Aesthetics Premium Subscription",
        "premium_banner_sub" to "Unlimited swipes, advanced filters, and priority recommendations!",
        "premium_buy_btn" to "Buy Premium for 299₽",
        "payment_title" to "Secure Payment",
        "payment_method" to "Payment Method",
        "pay_now" to "Pay Now",
        "settings_title" to "Security and Theme Settings",
        "settings_lang" to "App Language",
        "settings_theme" to "Interface Theme",
        "theme_light" to "Light",
        "theme_dark" to "Dark",
        "theme_system" to "System",
        "two_factor_auth" to "Two-Factor Auth (SMS code)",
        "biometrics" to "Biometrics Protection (Fingerprint/FaceID)",
        "notif_settings" to "Notification Settings",
        "notif_likes" to "New Likes",
        "notif_messages" to "New Messages",
        "notif_updates" to "Important Updates",
        "data_management" to "Data Management",
        "cloud_sync_btn" to "Sync with Cloud",
        "export_json" to "Export as JSON",
        "export_csv" to "Export as CSV",
        "delete_acc_btn" to "Delete account permanently",
        "delete_acc_confirm" to "Are you sure? All matches and chats will be lost forever.",
        "delete_acc_yes" to "Yes, delete",
        "delete_acc_no" to "Cancel",
        "premium_badge" to "AESTHETICS PREMIUM 💎",
        "bio_title" to "Bio",
        "interests_title" to "Interests",
        "analytics_title" to "Your Activity Analytics",
        "analytics_swipes" to "Total swipes: ",
        "analytics_likes" to "Likes sent: ",
        "analytics_passes" to "Profiles skipped: ",
        "analytics_messages" to "Messages sent: ",
        "match_title" to "It's a Match! ❤️",
        "match_text" to "You liked each other! Send a message to start the talk.",
        "write_first_btn" to "Say Hello",
        "chat_input_placeholder" to "Write a message...",
        "chat_empty_title" to "Your Matches",
        "chat_empty_sub" to "Your chats will appear here. Like users you match with to begin conversations!",
        "save_profile" to "Save Profile",
        "social_link_label" to "Social Network Link",
        "sync_progress" to "Performing cloud backup sync..."
    )
}

sealed class Screen {
    object Auth : Screen()
    object Main : Screen()
}

enum class Tab {
    Swipe, Chats, Profile
}

data class NotificationEvent(
    val title: String,
    val message: String,
    val avatarRes: String
)
