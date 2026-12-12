package com.example.domain.model

enum class AppLanguage(val code: String, val displayLabel: String) {
    EN("en", "English"),
    HI("hi", "हिन्दी");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: EN
    }
}

enum class UserRole(val dbValue: String) {
    CUSTOMER("customer"),
    WORKER("worker"),
    ADMIN("admin");

    companion object {
        fun fromDb(value: String?): UserRole =
            entries.firstOrNull { it.dbValue.equals(value, ignoreCase = true) } ?: CUSTOMER
    }
}

enum class JobStatus(val dbValue: String) {
    OPEN("open"),
    HIRED("hired"),
    WORKER_DONE("worker_done"),
    COMPLETED("completed"),
    DISPUTED("disputed"),
    CANCELLED("cancelled")
}

enum class VerificationStatus(val dbValue: String) {
    PENDING("pending"),
    APPROVED("approved"),
    REJECTED("rejected")
}

data class ServiceCategory(
    val id: String,
    val slug: String,
    val nameEn: String,
    val nameHi: String,
    val descriptionEn: String,
    val descriptionHi: String,
    val iconKey: String,
    val sortOrder: Int
) {
    fun localizedName(language: AppLanguage): String =
        if (language == AppLanguage.HI) nameHi else nameEn

    fun localizedDescription(language: AppLanguage): String =
        if (language == AppLanguage.HI) descriptionHi else descriptionEn
}

data class UserProfile(
    val id: String,
    val phoneE164: String,
    val fullName: String,
    val role: UserRole,
    val preferredLanguage: AppLanguage,
    val city: String,
    val dpdpConsentAcceptedAt: String?,
    val isBanned: Boolean = false
)

data class DpdpConsentState(
    val profileAndPhoneAccepted: Boolean = false,
    val locationAccepted: Boolean = false,
    val verificationDisclosureAccepted: Boolean = false,
    val acceptedTimestampIso: String? = null
) {
    val allRequiredAccepted: Boolean
        get() = profileAndPhoneAccepted && locationAccepted && verificationDisclosureAccepted
}

data class AuthSession(
    val userId: String,
    val accessToken: String,
    val refreshToken: String,
    val phoneE164: String,
    val isSandboxSession: Boolean
)

data class SchemaTableSpec(
    val tableName: String,
    val purposeEn: String,
    val purposeHi: String,
    val rlsRuleSummaryEn: String,
    val rlsRuleSummaryHi: String
)
