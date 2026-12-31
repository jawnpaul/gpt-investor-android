package com.thejawnpaul.gptinvestor.core.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Singleton

@Singleton(binds = [AppPreferences::class])
class DataStoreAppPreferences(private val dataStore: DataStore<Preferences>) : AppPreferences {

    companion object {
        private val THEME_KEY = stringPreferencesKey("theme_preference")
        private val LANGUAGE_KEY = stringPreferencesKey("language_preference")
        private val QUERY_LAST_DATE_KEY = stringPreferencesKey("query_last_day_preference")
        private val QUERY_USAGE_COUNT_KEY = intPreferencesKey("query_usage_count_preference")
        private val NOTIFICATION_PERMISSION_KEY =
            booleanPreferencesKey("notification_permission_preference")
        private val USER_ID_KEY = stringPreferencesKey("user_id_preference")
        private val IS_FIRST_INSTALL_KEY = booleanPreferencesKey("is_first_install_preference")
        private val IS_USER_LOGGED_IN_KEY = booleanPreferencesKey("is_user_logged_in_preference")
        private val USER_NAME_KEY = stringPreferencesKey("user_name_preference")
        private val IS_USER_ON_MODEL_WAITLIST_KEY =
            booleanPreferencesKey("is_user_on_model_waitlist_preference")
        private val FCM_TOKEN_KEY = stringPreferencesKey("fcm_token_preference")
        private val IS_TOKEN_SYNCED_KEY = booleanPreferencesKey("is_token_synced_preference")
        private val ACCESS_TOKEN_KEY = stringPreferencesKey("access_token_preference")
        private val REFRESH_TOKEN_KEY = stringPreferencesKey("refresh_token_preference")
        private val IS_GUEST_LOGGED_IN_KEY = booleanPreferencesKey("is_guest_logged_in_preference")
        private val HAS_COMPLETED_ONBOARDING_KEY = booleanPreferencesKey("has_completed_onboarding_preference")
        private val HAS_COMPLETED_POST_AUTH_ONBOARDING_KEY =
            booleanPreferencesKey("has_completed_post_auth_onboarding_preference")
        private val HAS_SEEN_BRIEF_SPOTLIGHT_KEY = booleanPreferencesKey("has_seen_brief_spotlight_preference")
        private val HAS_SEEN_TRADE_SPOTLIGHT_KEY = booleanPreferencesKey("has_seen_trade_spotlight_preference")
        private val HAS_SEEN_PRACTICE_INTRO_KEY = booleanPreferencesKey("has_seen_practice_intro_preference")
        private val BROWSE_MARKET_KEY = stringPreferencesKey("browse_market_preference")
        private val WATCHLIST_PRACTICE_VIEW_KEY = booleanPreferencesKey("watchlist_practice_view_preference")
        private val NEWS_LAST_SEEN_AT_KEY = longPreferencesKey("news_last_seen_at_preference")
    }

    override val themePreference: Flow<String?> = dataStore.data.map { preferences ->
        preferences[THEME_KEY]
    }

    override suspend fun setThemePreference(theme: String) {
        dataStore.edit { preferences ->
            preferences[THEME_KEY] = theme
        }
    }

    override suspend fun clearThemePreference() {
        dataStore.edit { preferences ->
            preferences.remove(THEME_KEY)
        }
    }

    override val languagePreference: Flow<String?> = dataStore.data.map { preferences ->
        preferences[LANGUAGE_KEY]
    }

    override suspend fun setLanguagePreference(code: String) {
        dataStore.edit { preferences ->
            preferences[LANGUAGE_KEY] = code
        }
    }

    override val queryLastDate: Flow<String?> = dataStore.data.map { preferences ->
        preferences[QUERY_LAST_DATE_KEY]
    }

    override suspend fun setQueryLastDate(date: String) {
        dataStore.edit { preferences ->
            preferences[QUERY_LAST_DATE_KEY] = date
        }
    }

    override suspend fun clearQueryLastDate() {
        dataStore.edit { preferences ->
            preferences.remove(QUERY_LAST_DATE_KEY)
        }
    }

    override val queryUsageCount: Flow<Int?> = dataStore.data.map { preferences ->
        preferences[QUERY_USAGE_COUNT_KEY]
    }

    override suspend fun setQueryUsageCount(count: Int) {
        dataStore.edit { preferences ->
            preferences[QUERY_USAGE_COUNT_KEY] = count
        }
    }

    override val notificationPermission: Flow<Boolean?> = dataStore.data.map { preferences ->
        preferences[NOTIFICATION_PERMISSION_KEY]
    }

    override suspend fun setNotificationPermission(permission: Boolean) {
        dataStore.edit { preferences ->
            preferences[NOTIFICATION_PERMISSION_KEY] = permission
        }
    }

    override suspend fun clearNotificationPermission() {
        dataStore.edit { preferences ->
            preferences.remove(NOTIFICATION_PERMISSION_KEY)
        }
    }

    override val userId: Flow<String?> = dataStore.data.map { preferences ->
        preferences[USER_ID_KEY]
    }

    override suspend fun setUserId(id: String) {
        dataStore.edit { preferences ->
            preferences[USER_ID_KEY] = id
        }
    }

    override suspend fun clearUserId() {
        dataStore.edit { preferences ->
            preferences.remove(USER_ID_KEY)
        }
    }

    override val isFirstInstall: Flow<Boolean?> = dataStore.data.map { preferences ->
        preferences[IS_FIRST_INSTALL_KEY]
    }

    override suspend fun setIsFirstInstall(isFirstInstall: Boolean) {
        dataStore.edit { preferences ->
            preferences[IS_FIRST_INSTALL_KEY] = isFirstInstall
        }
    }

    override suspend fun clearIsFirstInstall() {
        dataStore.edit { preferences ->
            preferences.remove(IS_FIRST_INSTALL_KEY)
        }
    }

    override val isUserLoggedIn: Flow<Boolean?> = dataStore.data.map { preferences ->
        preferences[IS_USER_LOGGED_IN_KEY]
    }

    override suspend fun setIsUserLoggedIn(isLoggedIn: Boolean) {
        dataStore.edit { preferences ->
            preferences[IS_USER_LOGGED_IN_KEY] = isLoggedIn
        }
    }

    override suspend fun clearIsUserLoggedIn() {
        dataStore.edit { preferences ->
            preferences.remove(IS_USER_LOGGED_IN_KEY)
        }
    }

    override val isGuestLoggedIn: Flow<Boolean?> = dataStore.data.map { preferences ->
        preferences[IS_GUEST_LOGGED_IN_KEY]
    }

    override suspend fun setIsGuestLoggedIn(isLoggedIn: Boolean) {
        dataStore.edit { preferences ->
            preferences[IS_GUEST_LOGGED_IN_KEY] = isLoggedIn
        }
    }

    override suspend fun clearIsGuestLoggedIn() {
        dataStore.edit { preferences ->
            preferences.remove(IS_GUEST_LOGGED_IN_KEY)
        }
    }

    override val isUserOnModelWaitlist: Flow<Boolean?> = dataStore.data.map { preferences ->
        preferences[IS_USER_ON_MODEL_WAITLIST_KEY]
    }

    override suspend fun setIsUserOnModelWaitlist(isOnWaitlist: Boolean) {
        dataStore.edit { preferences ->
            preferences[IS_USER_ON_MODEL_WAITLIST_KEY] = isOnWaitlist
        }
    }

    override suspend fun clearIsUserOnModelWaitlist() {
        dataStore.edit { preferences ->
            preferences.remove(IS_USER_ON_MODEL_WAITLIST_KEY)
        }
    }

    override val fcmToken: Flow<String?> = dataStore.data.map { preferences ->
        preferences[FCM_TOKEN_KEY]
    }

    override suspend fun setFcmToken(token: String) {
        dataStore.edit { preferences ->
            preferences[FCM_TOKEN_KEY] = token
        }
    }

    override val isTokenSynced: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[IS_TOKEN_SYNCED_KEY] ?: false
    }

    override suspend fun setIsTokenSynced(isSynced: Boolean) {
        dataStore.edit { preferences ->
            preferences[IS_TOKEN_SYNCED_KEY] = isSynced
        }
    }

    override val accessToken: Flow<String?> = dataStore.data.map { preferences ->
        preferences[ACCESS_TOKEN_KEY]
    }

    override suspend fun setAccessToken(token: String) {
        dataStore.edit { preferences ->
            preferences[ACCESS_TOKEN_KEY] = token
        }
    }

    override suspend fun replaceAccessToken(expected: String?, token: String): Boolean {
        var replaced = false
        dataStore.edit { preferences ->
            if (preferences[ACCESS_TOKEN_KEY] == expected) {
                preferences[ACCESS_TOKEN_KEY] = token
                replaced = true
            }
        }
        return replaced
    }

    override suspend fun clearAccessToken() {
        dataStore.edit { preferences ->
            preferences.remove(ACCESS_TOKEN_KEY)
        }
    }

    override val refreshToken: Flow<String?> = dataStore.data.map { preferences ->
        preferences[REFRESH_TOKEN_KEY]
    }

    override suspend fun setRefreshToken(token: String) {
        dataStore.edit { preferences ->
            preferences[REFRESH_TOKEN_KEY] = token
        }
    }

    override suspend fun clearRefreshToken() {
        dataStore.edit { preferences ->
            preferences.remove(REFRESH_TOKEN_KEY)
        }
    }

    override val userName: Flow<String?> = dataStore.data.map { preferences ->
        preferences[USER_NAME_KEY]
    }

    override suspend fun setUserName(name: String) {
        dataStore.edit { preferences ->
            preferences[USER_NAME_KEY] = name
        }
    }

    override suspend fun clearUserName() {
        dataStore.edit { preferences ->
            preferences.remove(USER_NAME_KEY)
        }
    }

    override val hasCompletedPostAuthOnboarding: Flow<Boolean?> = dataStore.data.map { preferences ->
        preferences[HAS_COMPLETED_POST_AUTH_ONBOARDING_KEY]
    }

    override suspend fun setHasCompletedPostAuthOnboarding(completed: Boolean) {
        dataStore.edit { preferences ->
            preferences[HAS_COMPLETED_POST_AUTH_ONBOARDING_KEY] = completed
        }
    }

    override val hasBriefSpotlightSeen: Flow<Boolean?> = dataStore.data.map { preferences ->
        preferences[HAS_SEEN_BRIEF_SPOTLIGHT_KEY]
    }

    override suspend fun setHasBriefSpotlightSeen(seen: Boolean) {
        dataStore.edit { preferences ->
            preferences[HAS_SEEN_BRIEF_SPOTLIGHT_KEY] = seen
        }
    }

    override val hasTradeSpotlightSeen: Flow<Boolean?> = dataStore.data.map { preferences ->
        preferences[HAS_SEEN_TRADE_SPOTLIGHT_KEY]
    }

    override suspend fun setHasTradeSpotlightSeen(seen: Boolean) {
        dataStore.edit { preferences ->
            preferences[HAS_SEEN_TRADE_SPOTLIGHT_KEY] = seen
        }
    }

    override val watchlistPracticeView: Flow<Boolean?> = dataStore.data.map { preferences ->
        preferences[WATCHLIST_PRACTICE_VIEW_KEY]
    }

    override suspend fun setWatchlistPracticeView(practice: Boolean) {
        dataStore.edit { preferences ->
            preferences[WATCHLIST_PRACTICE_VIEW_KEY] = practice
        }
    }

    override suspend fun clearWatchlistPracticeView() {
        dataStore.edit { preferences ->
            preferences.remove(WATCHLIST_PRACTICE_VIEW_KEY)
        }
    }

    override val hasPracticeIntroSeen: Flow<Boolean?> = dataStore.data.map { preferences ->
        preferences[HAS_SEEN_PRACTICE_INTRO_KEY]
    }

    override suspend fun setHasPracticeIntroSeen(seen: Boolean) {
        dataStore.edit { preferences ->
            preferences[HAS_SEEN_PRACTICE_INTRO_KEY] = seen
        }
    }

    override suspend fun clearHasPracticeIntroSeen() {
        dataStore.edit { preferences ->
            preferences.remove(HAS_SEEN_PRACTICE_INTRO_KEY)
        }
    }

    override val browseMarket: Flow<String?> = dataStore.data.map { preferences ->
        preferences[BROWSE_MARKET_KEY]
    }

    override suspend fun setBrowseMarket(market: String?) {
        dataStore.edit { preferences ->
            if (market == null) preferences.remove(BROWSE_MARKET_KEY) else preferences[BROWSE_MARKET_KEY] = market
        }
    }

    override val newsLastSeenAt: Flow<Long?> = dataStore.data.map { preferences ->
        preferences[NEWS_LAST_SEEN_AT_KEY]
    }

    override suspend fun setNewsLastSeenAt(epochSeconds: Long) {
        dataStore.edit { preferences ->
            preferences[NEWS_LAST_SEEN_AT_KEY] = epochSeconds
        }
    }

    override suspend fun clearSessionData() {
        dataStore.edit { preferences ->
            preferences.remove(USER_ID_KEY)
            preferences.remove(IS_USER_LOGGED_IN_KEY)
            preferences.remove(THEME_KEY)
            preferences.remove(IS_USER_ON_MODEL_WAITLIST_KEY)
            preferences.remove(ACCESS_TOKEN_KEY)
            preferences.remove(REFRESH_TOKEN_KEY)
            preferences.remove(IS_GUEST_LOGGED_IN_KEY)
            preferences.remove(USER_NAME_KEY)
            preferences.remove(IS_FIRST_INSTALL_KEY)
            preferences.remove(HAS_COMPLETED_ONBOARDING_KEY)
            preferences.remove(WATCHLIST_PRACTICE_VIEW_KEY)
        }
    }
}
