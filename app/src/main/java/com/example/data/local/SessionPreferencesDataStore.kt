package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AppLanguage
import com.example.domain.model.AuthSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.madadgarDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "madadgar_session_prefs"
)

data class StoredSessionPreferences(
    val language: AppLanguage = AppLanguage.EN,
    val darkModeOverride: Boolean? = null,
    val onboardingCompleted: Boolean = false,
    val dpdpConsentIso: String? = null,
    val userId: String? = null,
    val accessToken: String? = null,
    val refreshToken: String? = null,
    val phoneE164: String? = null,
    val isSandboxSession: Boolean = false
) {
    val authSession: AuthSession?
        get() = if (!userId.isNullOrBlank() && !accessToken.isNullOrBlank() && !phoneE164.isNullOrBlank()) {
            AuthSession(
                userId = userId,
                accessToken = accessToken,
                refreshToken = refreshToken.orEmpty(),
                phoneE164 = phoneE164,
                isSandboxSession = isSandboxSession
            )
        } else {
            null
        }
}

class SessionPreferencesDataStore(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val DARK_MODE = stringPreferencesKey("dark_mode_override")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val DPDP_CONSENT_ISO = stringPreferencesKey("dpdp_consent_iso")
        val USER_ID = stringPreferencesKey("user_id")
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        val PHONE_E164 = stringPreferencesKey("phone_e164")
        val IS_SANDBOX = booleanPreferencesKey("is_sandbox_session")
    }

    val preferencesFlow: Flow<StoredSessionPreferences> = context.madadgarDataStore.data.map { prefs ->
        val darkOverride = when (prefs[Keys.DARK_MODE]) {
            "dark" -> true
            "light" -> false
            else -> null
        }
        StoredSessionPreferences(
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
            darkModeOverride = darkOverride,
            onboardingCompleted = prefs[Keys.ONBOARDING_DONE] ?: false,
            dpdpConsentIso = prefs[Keys.DPDP_CONSENT_ISO],
            userId = prefs[Keys.USER_ID],
            accessToken = prefs[Keys.ACCESS_TOKEN],
            refreshToken = prefs[Keys.REFRESH_TOKEN],
            phoneE164 = prefs[Keys.PHONE_E164],
            isSandboxSession = prefs[Keys.IS_SANDBOX] ?: false
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.madadgarDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setDarkModeOverride(dark: Boolean?) {
        context.madadgarDataStore.edit { prefs ->
            when (dark) {
                true -> prefs[Keys.DARK_MODE] = "dark"
                false -> prefs[Keys.DARK_MODE] = "light"
                null -> prefs.remove(Keys.DARK_MODE)
            }
        }
    }

    suspend fun markOnboardingCompleted() {
        context.madadgarDataStore.edit { it[Keys.ONBOARDING_DONE] = true }
    }

    suspend fun recordDpdpConsent(timestampIso: String) {
        context.madadgarDataStore.edit { it[Keys.DPDP_CONSENT_ISO] = timestampIso }
    }

    suspend fun saveSession(session: AuthSession) {
        context.madadgarDataStore.edit { prefs ->
            prefs[Keys.USER_ID] = session.userId
            prefs[Keys.ACCESS_TOKEN] = session.accessToken
            prefs[Keys.REFRESH_TOKEN] = session.refreshToken
            prefs[Keys.PHONE_E164] = session.phoneE164
            prefs[Keys.IS_SANDBOX] = session.isSandboxSession
        }
    }

    suspend fun clearSessionOnly() {
        context.madadgarDataStore.edit { prefs ->
            prefs.remove(Keys.USER_ID)
            prefs.remove(Keys.ACCESS_TOKEN)
            prefs.remove(Keys.REFRESH_TOKEN)
            prefs.remove(Keys.PHONE_E164)
            prefs.remove(Keys.IS_SANDBOX)
        }
    }

    suspend fun wipeAllUserDataForDpdpDeletion() {
        context.madadgarDataStore.edit { prefs ->
            val currentLang = prefs[Keys.LANGUAGE] ?: AppLanguage.EN.code
            prefs.clear()
            prefs[Keys.LANGUAGE] = currentLang
        }
    }
}
