package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class SendPhoneOtpRequest(
    @Json(name = "phone") val phone: String
)

@JsonClass(generateAdapter = true)
data class VerifyPhoneOtpRequest(
    @Json(name = "phone") val phone: String,
    @Json(name = "token") val token: String,
    @Json(name = "type") val type: String = "sms"
)

@JsonClass(generateAdapter = true)
data class SupabaseAuthUserDto(
    @Json(name = "id") val id: String,
    @Json(name = "phone") val phone: String? = null
)

@JsonClass(generateAdapter = true)
data class SupabaseVerifyOtpResponse(
    @Json(name = "access_token") val accessToken: String,
    @Json(name = "refresh_token") val refreshToken: String? = null,
    @Json(name = "user") val user: SupabaseAuthUserDto
)

@JsonClass(generateAdapter = true)
data class SupabaseCategoryDto(
    @Json(name = "id") val id: String,
    @Json(name = "slug") val slug: String,
    @Json(name = "name_en") val nameEn: String,
    @Json(name = "name_hi") val nameHi: String,
    @Json(name = "description_en") val descriptionEn: String = "",
    @Json(name = "description_hi") val descriptionHi: String = "",
    @Json(name = "icon_key") val iconKey: String,
    @Json(name = "sort_order") val sortOrder: Int = 0
)

@JsonClass(generateAdapter = true)
data class SupabaseProfileDto(
    @Json(name = "id") val id: String,
    @Json(name = "phone") val phone: String? = null,
    @Json(name = "full_name") val fullName: String = "",
    @Json(name = "role") val role: String = "customer",
    @Json(name = "preferred_language") val preferredLanguage: String = "en",
    @Json(name = "city") val city: String = "",
    @Json(name = "dpdp_consent_accepted_at") val dpdpConsentAcceptedAt: String? = null,
    @Json(name = "is_banned") val isBanned: Boolean = false
)

@JsonClass(generateAdapter = true)
data class UpsertProfileRequest(
    @Json(name = "id") val id: String,
    @Json(name = "phone") val phone: String,
    @Json(name = "full_name") val fullName: String,
    @Json(name = "role") val role: String,
    @Json(name = "preferred_language") val preferredLanguage: String,
    @Json(name = "city") val city: String,
    @Json(name = "dpdp_consent_accepted_at") val dpdpConsentAcceptedAt: String?
)
