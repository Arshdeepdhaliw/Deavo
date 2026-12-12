package com.example.domain.model

enum class GovtIdType(val dbValue: String, val labelEn: String, val labelHi: String) {
    AADHAAR("aadhaar", "Aadhaar Card", "आधार कार्ड"),
    PAN("pan", "PAN Card", "पैन कार्ड"),
    DRIVING_LICENCE("driving_licence", "Driving Licence", "ड्राइविंग लाइसेंस");

    companion object {
        fun fromDb(value: String?): GovtIdType =
            entries.firstOrNull { it.dbValue == value } ?: AADHAAR
    }
}

enum class PaymentMode(val dbValue: String, val labelEn: String, val labelHi: String) {
    RAZORPAY_ESCROW("razorpay_escrow", "UPI / Card (Escrow)", "UPI / कार्ड (एस्क्रो)"),
    CASH_ON_JOB("cash_on_job", "Cash on Job", "काम पर नकद (Cash)");

    companion object {
        fun fromDb(value: String?): PaymentMode =
            entries.firstOrNull { it.dbValue == value } ?: RAZORPAY_ESCROW
    }
}

enum class PaymentStatus(val dbValue: String) {
    CREATED("created"),
    AUTHORIZED("authorized"),
    HELD_IN_ESCROW("held_in_escrow"),
    RELEASED("released"),
    REFUNDED("refunded"),
    CASH_PENDING("cash_pending"),
    CASH_SETTLED("cash_settled");

    companion object {
        fun fromDb(value: String?): PaymentStatus =
            entries.firstOrNull { it.dbValue == value } ?: CREATED
    }
}

enum class LedgerEntryType(val dbValue: String) {
    HOLD("hold"),
    RELEASE("release"),
    AUTO_RELEASE("auto_release"),
    COMMISSION_DEDUCT("commission_deduct"),
    GST_DEDUCT("gst_deduct"),
    REFUND("refund");

    companion object {
        fun fromDb(value: String?): LedgerEntryType =
            entries.firstOrNull { it.dbValue == value } ?: HOLD
    }
}

enum class OfferStatus(val dbValue: String) {
    PENDING("pending"),
    ACCEPTED("accepted"),
    REJECTED("rejected"),
    WITHDRAWN("withdrawn");

    companion object {
        fun fromDb(value: String?): OfferStatus =
            entries.firstOrNull { it.dbValue == value } ?: PENDING
    }
}

enum class DisputeStatus(val dbValue: String) {
    OPEN("open"),
    UNDER_REVIEW("under_review"),
    RESOLVED_REFUND("resolved_refund"),
    RESOLVED_RELEASE("resolved_release");

    companion object {
        fun fromDb(value: String?): DisputeStatus =
            entries.firstOrNull { it.dbValue == value } ?: OPEN
    }
}

enum class PayoutStatus(val dbValue: String) {
    REQUESTED("requested"),
    PROCESSING("processing"),
    PROCESSED("processed"),
    FAILED("failed");

    companion object {
        fun fromDb(value: String?): PayoutStatus =
            entries.firstOrNull { it.dbValue == value } ?: REQUESTED
    }
}

data class WorkerProfile(
    val id: String,
    val fullName: String,
    val city: String,
    val phoneE164: String,
    val govtIdType: GovtIdType,
    val govtIdLast4: String,
    val govtIdDocUri: String,
    val selfieUri: String,
    val verificationStatus: VerificationStatus,
    val rejectionReason: String? = null,
    val skills: List<String>,
    val serviceAreaLabel: String,
    val serviceLat: Double,
    val serviceLng: Double,
    val serviceRadiusKm: Int,
    val upiId: String,
    val bankAccountMasked: String,
    val avgRating: Double,
    val totalReviews: Int,
    val completedJobsCount: Int,
    val walletBalancePaise: Long
)

data class ServiceJob(
    val id: String,
    val customerId: String,
    val customerName: String,
    val customerPhoneE164: String,
    val categoryId: String,
    val categorySlug: String,
    val title: String,
    val description: String,
    val photoUris: List<String>,
    val addressText: String,
    val lat: Double,
    val lng: Double,
    val preferredTimeSlot: String,
    val status: JobStatus,
    val hiredWorkerId: String? = null,
    val hiredWorkerName: String? = null,
    val agreedAmountPaise: Long? = null,
    val paymentMode: PaymentMode? = null,
    val workerDoneAtMillis: Long? = null,
    val autoReleaseAtMillis: Long? = null,
    val completedAtMillis: Long? = null,
    val createdAtMillis: Long
)

data class JobOffer(
    val id: String,
    val jobId: String,
    val workerId: String,
    val workerName: String,
    val workerRating: Double,
    val workerCompletedJobs: Int,
    val isWorkerVerified: Boolean,
    val amountPaise: Long,
    val estimatedDurationMins: Int,
    val note: String,
    val status: OfferStatus,
    val createdAtMillis: Long
)

data class EscrowPayment(
    val id: String,
    val jobId: String,
    val customerId: String,
    val workerId: String,
    val paymentMode: PaymentMode,
    val razorpayOrderId: String?,
    val razorpayPaymentId: String?,
    val grossAmountPaise: Long,
    val commissionRateBps: Int,
    val commissionPaise: Long,
    val gstRateBps: Int,
    val gstOnCommissionPaise: Long,
    val workerNetPaise: Long,
    val status: PaymentStatus,
    val createdAtMillis: Long,
    val releasedAtMillis: Long? = null,
    val refundedAtMillis: Long? = null
)

data class EscrowLedgerEntry(
    val id: String,
    val paymentId: String,
    val jobId: String,
    val entryType: LedgerEntryType,
    val amountPaise: Long,
    val note: String,
    val createdAtMillis: Long
)

data class JobReview(
    val id: String,
    val jobId: String,
    val reviewerId: String,
    val reviewerName: String,
    val workerId: String,
    val rating: Int,
    val comment: String,
    val createdAtMillis: Long
)

data class ChatMessage(
    val id: String,
    val jobId: String,
    val senderId: String,
    val senderName: String,
    val body: String,
    val containsRedactedContact: Boolean,
    val createdAtMillis: Long
)

data class JobDispute(
    val id: String,
    val jobId: String,
    val jobTitle: String,
    val raisedById: String,
    val raisedByName: String,
    val reason: String,
    val status: DisputeStatus,
    val resolutionNote: String? = null,
    val createdAtMillis: Long
)

data class AppNotification(
    val id: String,
    val userId: String,
    val type: String,
    val titleEn: String,
    val titleHi: String,
    val bodyEn: String,
    val bodyHi: String,
    val jobId: String? = null,
    val isRead: Boolean = false,
    val createdAtMillis: Long
)

data class WorkerPayout(
    val id: String,
    val workerId: String,
    val amountPaise: Long,
    val destinationType: String,
    val destinationMasked: String,
    val razorpayPayoutId: String?,
    val status: PayoutStatus,
    val createdAtMillis: Long
)

data class PlatformSettings(
    val commissionRateBps: Int = 1500,
    val gstOnCommissionBps: Int = 1800,
    val autoReleaseHours: Int = 48
)

data class AdminRevenueSummary(
    val totalGmvPaise: Long,
    val activeEscrowPaise: Long,
    val commissionEarnedPaise: Long,
    val gstCollectedPaise: Long,
    val openDisputesCount: Int,
    val pendingWorkersCount: Int
)
