package com.example.data.repository

import com.example.data.local.CategoryDao
import com.example.data.local.CategoryEntity
import com.example.data.local.ProfileDao
import com.example.data.local.ProfileEntity
import com.example.data.local.SessionPreferencesDataStore
import com.example.data.local.StoredSessionPreferences
import com.example.data.remote.SendPhoneOtpRequest
import com.example.data.remote.SupabaseApiService
import com.example.data.remote.SupabaseConfig
import com.example.data.remote.UpsertProfileRequest
import com.example.data.remote.VerifyPhoneOtpRequest
import com.example.domain.model.AppLanguage
import com.example.domain.model.AuthSession
import com.example.domain.model.ServiceCategory
import com.example.domain.model.UserProfile
import com.example.domain.model.UserRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

sealed class RepositoryResult<out T> {
    data class Success<T>(val data: T) : RepositoryResult<T>()
    data class Error(val messageEn: String, val messageHi: String) : RepositoryResult<Nothing>()
}

class MadadgarRepository(
    private val categoryDao: CategoryDao,
    private val profileDao: ProfileDao,
    private val prefsStore: SessionPreferencesDataStore
) {
    private val api: SupabaseApiService? by lazy {
        if (SupabaseConfig.isConfigured) {
            SupabaseApiService.create(SupabaseConfig.url)
        } else {
            null
        }
    }

    val isLiveSupabaseConfigured: Boolean
        get() = SupabaseConfig.isConfigured

    val sessionPrefsFlow: Flow<StoredSessionPreferences> = prefsStore.preferencesFlow

    val categoriesFlow: Flow<List<ServiceCategory>> = categoryDao.observeCategories().map { list ->
        list.map {
            ServiceCategory(
                id = it.id,
                slug = it.slug,
                nameEn = it.nameEn,
                nameHi = it.nameHi,
                descriptionEn = it.descriptionEn,
                descriptionHi = it.descriptionHi,
                iconKey = it.iconKey,
                sortOrder = it.sortOrder
            )
        }
    }

    val currentProfileFlow: Flow<UserProfile?> = profileDao.observeCurrentProfile().map { entity ->
        entity?.let {
            UserProfile(
                id = it.id,
                phoneE164 = it.phoneE164,
                fullName = it.fullName,
                role = UserRole.fromDb(it.roleDb),
                preferredLanguage = AppLanguage.fromCode(it.preferredLanguageCode),
                city = it.city,
                dpdpConsentAcceptedAt = it.dpdpConsentAcceptedAt,
                isBanned = it.isBanned
            )
        }
    }

    suspend fun seedInitialCategoriesIfEmpty() {
        if (categoryDao.count() == 0) {
            categoryDao.upsertAll(
                Phase1SeedCatalog.defaultCategories.map {
                    CategoryEntity(
                        id = it.id,
                        slug = it.slug,
                        nameEn = it.nameEn,
                        nameHi = it.nameHi,
                        descriptionEn = it.descriptionEn,
                        descriptionHi = it.descriptionHi,
                        iconKey = it.iconKey,
                        sortOrder = it.sortOrder
                    )
                }
            )
        }
    }

    suspend fun refreshCategoriesFromSupabase(accessToken: String?) {
        val service = api ?: return
        val bearer = "Bearer ${accessToken ?: SupabaseConfig.anonKey}"
        runCatching {
            val response = service.getActiveCategories(
                apiKey = SupabaseConfig.anonKey,
                bearerToken = bearer
            )
            if (response.isSuccessful) {
                val remote = response.body().orEmpty()
                if (remote.isNotEmpty()) {
                    categoryDao.upsertAll(
                        remote.map {
                            CategoryEntity(
                                id = it.id,
                                slug = it.slug,
                                nameEn = it.nameEn,
                                nameHi = it.nameHi,
                                descriptionEn = it.descriptionEn,
                                descriptionHi = it.descriptionHi,
                                iconKey = it.iconKey,
                                sortOrder = it.sortOrder
                            )
                        }
                    )
                }
            }
        }
    }

    suspend fun setLanguage(language: AppLanguage) {
        prefsStore.setLanguage(language)
        val cached = profileDao.getCurrentProfile()
        if (cached != null) {
            profileDao.upsertProfile(cached.copy(preferredLanguageCode = language.code))
        }
    }

    suspend fun setDarkModeOverride(dark: Boolean?) {
        prefsStore.setDarkModeOverride(dark)
    }

    suspend fun markOnboardingCompleted() {
        prefsStore.markOnboardingCompleted()
    }

    suspend fun acceptDpdpConsent(): String {
        val iso = currentUtcIso8601()
        prefsStore.recordDpdpConsent(iso)
        return iso
    }

    suspend fun sendPhoneOtp(phoneE164: String): RepositoryResult<Boolean> {
        val service = api
        if (service == null) {
            return RepositoryResult.Success(true)
        }
        return try {
            val response = service.sendPhoneOtp(
                apiKey = SupabaseConfig.anonKey,
                body = SendPhoneOtpRequest(phone = phoneE164)
            )
            if (response.isSuccessful) {
                RepositoryResult.Success(false)
            } else {
                RepositoryResult.Error(
                    messageEn = "Could not send OTP (HTTP ${response.code()}). Check Supabase SMS provider settings.",
                    messageHi = "OTP भेजा नहीं जा सका (HTTP ${response.code()})। कृपया Supabase SMS सेटिंग जांचें।"
                )
            }
        } catch (e: Exception) {
            RepositoryResult.Error(
                messageEn = "Network error while sending OTP: ${e.localizedMessage ?: "Retry"}",
                messageHi = "OTP भेजते समय नेटवर्क त्रुटि: कृपया पुनः प्रयास करें।"
            )
        }
    }

    suspend fun verifyPhoneOtp(
        phoneE164: String,
        otp: String
    ): RepositoryResult<AuthSession> {
        val service = api
        if (service == null) {
            // Sandbox local preview session when Supabase secrets are not yet configured
            val sandboxSession = AuthSession(
                userId = UUID.nameUUIDFromBytes(phoneE164.toByteArray()).toString(),
                accessToken = "sandbox_local_session",
                refreshToken = "",
                phoneE164 = phoneE164,
                isSandboxSession = true
            )
            prefsStore.saveSession(sandboxSession)
            return RepositoryResult.Success(sandboxSession)
        }

        return try {
            val response = service.verifyPhoneOtp(
                apiKey = SupabaseConfig.anonKey,
                body = VerifyPhoneOtpRequest(phone = phoneE164, token = otp)
            )
            val body = response.body()
            if (response.isSuccessful && body != null) {
                val session = AuthSession(
                    userId = body.user.id,
                    accessToken = body.accessToken,
                    refreshToken = body.refreshToken.orEmpty(),
                    phoneE164 = body.user.phone ?: phoneE164,
                    isSandboxSession = false
                )
                prefsStore.saveSession(session)
                fetchAndCacheRemoteProfile(session)
                refreshCategoriesFromSupabase(session.accessToken)
                RepositoryResult.Success(session)
            } else {
                RepositoryResult.Error(
                    messageEn = "Invalid or expired OTP (HTTP ${response.code()}).",
                    messageHi = "अमान्य या समाप्त OTP (HTTP ${response.code()})। कृपया दोबारा प्रयास करें।"
                )
            }
        } catch (e: Exception) {
            RepositoryResult.Error(
                messageEn = "Verification failed: ${e.localizedMessage ?: "Network error"}",
                messageHi = "सत्यापन विफल: कृपया इंटरनेट कनेक्शन जांचें।"
            )
        }
    }

    private suspend fun fetchAndCacheRemoteProfile(session: AuthSession) {
        val service = api ?: return
        runCatching {
            val res = service.getProfile(
                apiKey = SupabaseConfig.anonKey,
                bearerToken = "Bearer ${session.accessToken}",
                idFilter = "eq.${session.userId}"
            )
            val remote = res.body()?.firstOrNull()
            if (res.isSuccessful && remote != null && remote.fullName.isNotBlank()) {
                profileDao.upsertProfile(
                    ProfileEntity(
                        id = remote.id,
                        phoneE164 = remote.phone ?: session.phoneE164,
                        fullName = remote.fullName,
                        roleDb = remote.role,
                        preferredLanguageCode = remote.preferredLanguage,
                        city = remote.city,
                        dpdpConsentAcceptedAt = remote.dpdpConsentAcceptedAt,
                        isBanned = remote.isBanned
                    )
                )
            }
        }
    }

    suspend fun saveProfile(
        session: AuthSession,
        fullName: String,
        role: UserRole,
        city: String,
        language: AppLanguage,
        dpdpConsentIso: String?
    ): RepositoryResult<UserProfile> {
        val entity = ProfileEntity(
            id = session.userId,
            phoneE164 = session.phoneE164,
            fullName = fullName.trim(),
            roleDb = role.dbValue,
            preferredLanguageCode = language.code,
            city = city.trim(),
            dpdpConsentAcceptedAt = dpdpConsentIso ?: currentUtcIso8601(),
            isBanned = false
        )

        val service = api
        if (service != null && !session.isSandboxSession) {
            try {
                val res = service.upsertProfile(
                    apiKey = SupabaseConfig.anonKey,
                    bearerToken = "Bearer ${session.accessToken}",
                    body = UpsertProfileRequest(
                        id = entity.id,
                        phone = entity.phoneE164,
                        fullName = entity.fullName,
                        role = entity.roleDb,
                        preferredLanguage = entity.preferredLanguageCode,
                        city = entity.city,
                        dpdpConsentAcceptedAt = entity.dpdpConsentAcceptedAt
                    )
                )
                if (!res.isSuccessful) {
                    return RepositoryResult.Error(
                        messageEn = "Could not save profile to Supabase (HTTP ${res.code()}).",
                        messageHi = "प्रोफ़ाइल सर्वर पर सेव नहीं हो सकी (HTTP ${res.code()})।"
                    )
                }
            } catch (e: Exception) {
                return RepositoryResult.Error(
                    messageEn = "Network error saving profile: ${e.localizedMessage ?: "Retry"}",
                    messageHi = "प्रोफ़ाइल सेव करते समय नेटवर्क त्रुटि।"
                )
            }
        }

        profileDao.upsertProfile(entity)
        prefsStore.setLanguage(language)
        return RepositoryResult.Success(
            UserProfile(
                id = entity.id,
                phoneE164 = entity.phoneE164,
                fullName = entity.fullName,
                role = role,
                preferredLanguage = language,
                city = entity.city,
                dpdpConsentAcceptedAt = entity.dpdpConsentAcceptedAt,
                isBanned = false
            )
        )
    }

    suspend fun signOut(session: AuthSession?) {
        if (session != null && !session.isSandboxSession) {
            runCatching {
                api?.logout(
                    apiKey = SupabaseConfig.anonKey,
                    bearerToken = "Bearer ${session.accessToken}"
                )
            }
        }
        profileDao.clearAll()
        prefsStore.clearSessionOnly()
    }

    suspend fun deleteAccountForDpdp(session: AuthSession?): RepositoryResult<Unit> {
        val service = api
        if (session != null && !session.isSandboxSession && service != null) {
            try {
                val res = service.deleteMyAccountData(
                    apiKey = SupabaseConfig.anonKey,
                    bearerToken = "Bearer ${session.accessToken}"
                )
                if (!res.isSuccessful) {
                    return RepositoryResult.Error(
                        messageEn = "Account deletion blocked (HTTP ${res.code()}). Ensure no active escrow jobs or disputes remain.",
                        messageHi = "खाता हटाना रोका गया (HTTP ${res.code()})। सुनिश्चित करें कि कोई सक्रिय एस्क्रो काम या विवाद लंबित न हो।"
                    )
                }
            } catch (e: Exception) {
                return RepositoryResult.Error(
                    messageEn = "Unable to delete account right now: ${e.localizedMessage ?: "Retry"}",
                    messageHi = "अभी खाता हटाया नहीं जा सका। कृपया पुनः प्रयास करें।"
                )
            }
        }
        profileDao.clearAll()
        prefsStore.wipeAllUserDataForDpdpDeletion()
        return RepositoryResult.Success(Unit)
    }

    private fun currentUtcIso8601(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date())
    }
}
