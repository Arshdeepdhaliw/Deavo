package com.example.domain.service

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class EscrowBreakdown(
    val grossAmountPaise: Long,
    val commissionRateBps: Int,
    val commissionPaise: Long,
    val gstRateBps: Int,
    val gstOnCommissionPaise: Long,
    val workerNetPaise: Long
)

data class CancellationRefundBreakdown(
    val grossAmountPaise: Long,
    val refundToCustomerPaise: Long,
    val visitFeeToWorkerPaise: Long
)

object EscrowCalculator {
    const val DEFAULT_COMMISSION_BPS = 1500 // 15.00%
    const val GST_ON_COMMISSION_BPS = 1800 // 18.00% GST on platform commission
    private const val MAX_CUSTOMER_CANCEL_FEE_PAISE = 15_000L // Rs 150 cap

    fun calculateSplit(
        grossAmountPaise: Long,
        commissionRateBps: Int = DEFAULT_COMMISSION_BPS,
        gstOnCommissionBps: Int = GST_ON_COMMISSION_BPS
    ): EscrowBreakdown {
        require(grossAmountPaise > 0) { "Gross amount must be positive" }
        require(commissionRateBps in 0..5000) { "Commission bps out of range" }
        require(gstOnCommissionBps in 0..3000) { "GST bps out of range" }

        val commissionPaise = (grossAmountPaise * commissionRateBps) / 10_000L
        val gstOnCommissionPaise = (commissionPaise * gstOnCommissionBps) / 10_000L
        val workerNetPaise = grossAmountPaise - commissionPaise - gstOnCommissionPaise

        return EscrowBreakdown(
            grossAmountPaise = grossAmountPaise,
            commissionRateBps = commissionRateBps,
            commissionPaise = commissionPaise,
            gstRateBps = gstOnCommissionBps,
            gstOnCommissionPaise = gstOnCommissionPaise,
            workerNetPaise = workerNetPaise
        )
    }

    fun calculateCancellationRefund(
        grossAmountPaise: Long,
        cancelledByCustomerAfterHire: Boolean
    ): CancellationRefundBreakdown {
        require(grossAmountPaise >= 0) { "Gross amount cannot be negative" }
        if (!cancelledByCustomerAfterHire) {
            return CancellationRefundBreakdown(
                grossAmountPaise = grossAmountPaise,
                refundToCustomerPaise = grossAmountPaise,
                visitFeeToWorkerPaise = 0L
            )
        }
        val tenPercent = (grossAmountPaise * 1000L) / 10_000L
        val feePaise = min(tenPercent, MAX_CUSTOMER_CANCEL_FEE_PAISE)
        return CancellationRefundBreakdown(
            grossAmountPaise = grossAmountPaise,
            refundToCustomerPaise = (grossAmountPaise - feePaise).coerceAtLeast(0L),
            visitFeeToWorkerPaise = feePaise
        )
    }

    fun isAutoReleaseDue(
        workerDoneAtMillis: Long?,
        nowMillis: Long,
        autoReleaseHours: Int = 48
    ): Boolean {
        if (workerDoneAtMillis == null) return false
        val windowMillis = autoReleaseHours * 3_600_000L
        return nowMillis - workerDoneAtMillis >= windowMillis
    }

    fun formatInrFromPaise(paise: Long): String {
        val rupees = paise / 100.0
        val formatter = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
        formatter.maximumFractionDigits = if (paise % 100L == 0L) 0 else 2
        formatter.minimumFractionDigits = if (paise % 100L == 0L) 0 else 2
        return formatter.format(rupees)
    }
}

object GeoDistanceCalculator {
    private const val EARTH_RADIUS_KM = 6371.0

    fun haversineKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return EARTH_RADIUS_KM * c
    }
}

object ContactPrivacyGuard {
    private val INDIAN_PHONE_IN_TEXT = Regex("(\\+?91[-\\s]?)?[6-9]\\d{9}|\\d{5}[-\\s]\\d{5}")
    private val UPI_HANDLE_IN_TEXT = Regex("[a-zA-Z0-9._-]+@[a-zA-Z]{2,}")

    data class RedactionResult(
        val sanitizedBody: String,
        val wasRedacted: Boolean
    )

    fun sanitizeChatMessage(raw: String, isJobHiredOrLater: Boolean): RedactionResult {
        if (isJobHiredOrLater) {
            return RedactionResult(sanitizedBody = raw.trim(), wasRedacted = false)
        }
        var redacted = false
        var output = raw.trim()
        if (INDIAN_PHONE_IN_TEXT.containsMatchIn(output)) {
            output = INDIAN_PHONE_IN_TEXT.replace(output, "[Phone Hidden Until Hire]")
            redacted = true
        }
        if (UPI_HANDLE_IN_TEXT.containsMatchIn(output)) {
            output = UPI_HANDLE_IN_TEXT.replace(output, "[Pay In-App Only]")
            redacted = true
        }
        return RedactionResult(sanitizedBody = output, wasRedacted = redacted)
    }
}
