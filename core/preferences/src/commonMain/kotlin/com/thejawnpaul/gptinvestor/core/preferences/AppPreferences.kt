package com.thejawnpaul.gptinvestor.core.preferences

import kotlinx.coroutines.flow.Flow

interface AppPreferences {
    val themePreference: Flow<String?>
    suspend fun setThemePreference(theme: String)
    suspend fun clearThemePreference()

    val languagePreference: Flow<String?>
    suspend fun setLanguagePreference(code: String)

    val queryLastDate: Flow<String?>
    suspend fun setQueryLastDate(date: String)
    suspend fun clearQueryLastDate()

    val queryUsageCount: Flow<Int?>
    suspend fun setQueryUsageCount(count: Int)

    val notificationPermission: Flow<Boolean?>
    suspend fun setNotificationPermission(permission: Boolean)
    suspend fun clearNotificationPermission()

    val userId: Flow<String?>
    suspend fun setUserId(id: String)
    suspend fun clearUserId()

    val isFirstInstall: Flow<Boolean?>
    suspend fun setIsFirstInstall(isFirstInstall: Boolean)
    suspend fun clearIsFirstInstall()

    val isUserLoggedIn: Flow<Boolean?>
    suspend fun setIsUserLoggedIn(isLoggedIn: Boolean)
    suspend fun clearIsUserLoggedIn()

    val isGuestLoggedIn: Flow<Boolean?>
    suspend fun setIsGuestLoggedIn(isLoggedIn: Boolean)
    suspend fun clearIsGuestLoggedIn()

    val isUserOnModelWaitlist: Flow<Boolean?>
    suspend fun setIsUserOnModelWaitlist(isOnWaitlist: Boolean)
    suspend fun clearIsUserOnModelWaitlist()

    val fcmToken: Flow<String?>
    suspend fun setFcmToken(token: String)

    val isTokenSynced: Flow<Boolean>
    suspend fun setIsTokenSynced(isSynced: Boolean)

    val accessToken: Flow<String?>
    suspend fun setAccessToken(token: String)
    suspend fun replaceAccessToken(expected: String?, token: String): Boolean
    suspend fun clearAccessToken()

    val refreshToken: Flow<String?>
    suspend fun setRefreshToken(token: String)
    suspend fun clearRefreshToken()

    val userName: Flow<String?>
    suspend fun setUserName(name: String)
    suspend fun clearUserName()

    val hasCompletedPostAuthOnboarding: Flow<Boolean?>
    suspend fun setHasCompletedPostAuthOnboarding(completed: Boolean)

    val hasBriefSpotlightSeen: Flow<Boolean?>
    suspend fun setHasBriefSpotlightSeen(seen: Boolean)
    val hasTradeSpotlightSeen: Flow<Boolean?>
    suspend fun setHasTradeSpotlightSeen(seen: Boolean)

    val hasPracticeIntroSeen: Flow<Boolean?>
    suspend fun setHasPracticeIntroSeen(seen: Boolean)
    suspend fun clearHasPracticeIntroSeen()

    val watchlistPracticeView: Flow<Boolean?>
    suspend fun setWatchlistPracticeView(practice: Boolean)
    suspend fun clearWatchlistPracticeView()

    val browseMarket: Flow<String?>
    suspend fun setBrowseMarket(market: String?)

    val newsLastSeenAt: Flow<Long?>
    suspend fun setNewsLastSeenAt(epochSeconds: Long)

    suspend fun clearSessionData()
}
