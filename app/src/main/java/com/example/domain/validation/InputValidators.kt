package com.example.domain.validation

object InputValidators {
    private val INDIAN_MOBILE_REGEX = Regex("^[6-9]\\d{9}$")
    private val OTP_REGEX = Regex("^\\d{6}$")

    fun normalizeIndianDigits(raw: String): String =
        raw.filter { it.isDigit() }.take(10)

    fun isValidIndianMobile(digits10: String): Boolean =
        INDIAN_MOBILE_REGEX.matches(digits10)

    fun formatE164(digits10: String): String = "+91$digits10"

    fun maskPhone(phoneE164: String): String {
        val clean = phoneE164.filter { it.isDigit() }
        return if (clean.length >= 10) {
            "+91 ••••• ${clean.takeLast(4)}"
        } else {
            phoneE164
        }
    }

    fun isValidOtp(otp: String): Boolean = OTP_REGEX.matches(otp.trim())

    fun isValidFullName(name: String): Boolean = name.trim().length in 2..60

    fun isValidCity(city: String): Boolean = city.trim().length in 2..40
}
