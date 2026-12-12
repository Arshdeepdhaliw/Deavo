package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "jobs_cache")
data class JobEntity(
    @PrimaryKey val id: String,
    val customerId: String,
    val customerName: String,
    val customerPhoneE164: String,
    val categoryId: String,
    val categorySlug: String,
    val title: String,
    val description: String,
    val photoUrisJoined: String,
    val addressText: String,
    val lat: Double,
    val lng: Double,
    val preferredTimeSlot: String,
    val statusDb: String,
    val hiredWorkerId: String?,
    val hiredWorkerName: String?,
    val agreedAmountPaise: Long?,
    val paymentModeDb: String?,
    val workerDoneAtMillis: Long?,
    val autoReleaseAtMillis: Long?,
    val completedAtMillis: Long?,
    val createdAtMillis: Long
)

@Entity(tableName = "offers_cache")
data class OfferEntity(
    @PrimaryKey val id: String,
    val jobId: String,
    val workerId: String,
    val workerName: String,
    val workerRating: Double,
    val workerCompletedJobs: Int,
    val isWorkerVerified: Boolean,
    val amountPaise: Long,
    val estimatedDurationMins: Int,
    val note: String,
    val statusDb: String,
    val createdAtMillis: Long
)

@Entity(tableName = "workers_cache")
data class WorkerEntity(
    @PrimaryKey val id: String,
    val fullName: String,
    val city: String,
    val phoneE164: String,
    val govtIdTypeDb: String,
    val govtIdLast4: String,
    val govtIdDocUri: String,
    val selfieUri: String,
    val verificationStatusDb: String,
    val rejectionReason: String?,
    val skillsJoined: String,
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

@Entity(tableName = "payments_cache")
data class PaymentEntity(
    @PrimaryKey val id: String,
    val jobId: String,
    val customerId: String,
    val workerId: String,
    val paymentModeDb: String,
    val razorpayOrderId: String?,
    val razorpayPaymentId: String?,
    val grossAmountPaise: Long,
    val commissionRateBps: Int,
    val commissionPaise: Long,
    val gstRateBps: Int,
    val gstOnCommissionPaise: Long,
    val workerNetPaise: Long,
    val statusDb: String,
    val createdAtMillis: Long,
    val releasedAtMillis: Long?,
    val refundedAtMillis: Long?
)

@Entity(tableName = "ledger_cache")
data class EscrowLedgerEntity(
    @PrimaryKey val id: String,
    val paymentId: String,
    val jobId: String,
    val entryTypeDb: String,
    val amountPaise: Long,
    val note: String,
    val createdAtMillis: Long
)

@Entity(tableName = "messages_cache")
data class MessageEntity(
    @PrimaryKey val id: String,
    val jobId: String,
    val senderId: String,
    val senderName: String,
    val body: String,
    val containsRedactedContact: Boolean,
    val createdAtMillis: Long
)

@Entity(tableName = "reviews_cache")
data class ReviewEntity(
    @PrimaryKey val id: String,
    val jobId: String,
    val reviewerId: String,
    val reviewerName: String,
    val workerId: String,
    val rating: Int,
    val comment: String,
    val createdAtMillis: Long
)

@Entity(tableName = "disputes_cache")
data class DisputeEntity(
    @PrimaryKey val id: String,
    val jobId: String,
    val jobTitle: String,
    val raisedById: String,
    val raisedByName: String,
    val reason: String,
    val statusDb: String,
    val resolutionNote: String?,
    val createdAtMillis: Long
)

@Entity(tableName = "notifications_cache")
data class NotificationEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val type: String,
    val titleEn: String,
    val titleHi: String,
    val bodyEn: String,
    val bodyHi: String,
    val jobId: String?,
    val isRead: Boolean,
    val createdAtMillis: Long
)

@Entity(tableName = "payouts_cache")
data class PayoutEntity(
    @PrimaryKey val id: String,
    val workerId: String,
    val amountPaise: Long,
    val destinationType: String,
    val destinationMasked: String,
    val razorpayPayoutId: String?,
    val statusDb: String,
    val createdAtMillis: Long
)

@Entity(tableName = "platform_settings_cache")
data class PlatformSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val commissionRateBps: Int = 1500,
    val gstOnCommissionBps: Int = 1800,
    val autoReleaseHours: Int = 48
)

@Dao
interface MarketplaceDao {
    @Query("SELECT * FROM jobs_cache ORDER BY createdAtMillis DESC")
    fun observeJobs(): Flow<List<JobEntity>>

    @Query("SELECT COUNT(*) FROM jobs_cache")
    suspend fun jobsCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJob(job: JobEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJobs(jobs: List<JobEntity>)

    @Query("SELECT * FROM offers_cache ORDER BY createdAtMillis DESC")
    fun observeOffers(): Flow<List<OfferEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOffer(offer: OfferEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOffers(offers: List<OfferEntity>)

    @Query("SELECT * FROM workers_cache")
    fun observeWorkers(): Flow<List<WorkerEntity>>

    @Query("SELECT * FROM workers_cache WHERE id = :workerId LIMIT 1")
    suspend fun getWorkerById(workerId: String): WorkerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorker(worker: WorkerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorkers(workers: List<WorkerEntity>)

    @Query("SELECT * FROM payments_cache ORDER BY createdAtMillis DESC")
    fun observePayments(): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments_cache WHERE jobId = :jobId LIMIT 1")
    suspend fun getPaymentByJobId(jobId: String): PaymentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPayment(payment: PaymentEntity)

    @Query("SELECT * FROM ledger_cache ORDER BY createdAtMillis DESC")
    fun observeLedger(): Flow<List<EscrowLedgerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLedgerEntry(entry: EscrowLedgerEntity)

    @Query("SELECT * FROM messages_cache ORDER BY createdAtMillis ASC")
    fun observeMessages(): Flow<List<MessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(msg: MessageEntity)

    @Query("SELECT * FROM reviews_cache ORDER BY createdAtMillis DESC")
    fun observeReviews(): Flow<List<ReviewEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReview(review: ReviewEntity)

    @Query("SELECT * FROM disputes_cache ORDER BY createdAtMillis DESC")
    fun observeDisputes(): Flow<List<DisputeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDispute(dispute: DisputeEntity)

    @Query("SELECT * FROM notifications_cache ORDER BY createdAtMillis DESC")
    fun observeNotifications(): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: NotificationEntity)

    @Query("UPDATE notifications_cache SET isRead = 1 WHERE userId = :userId OR userId = 'ALL'")
    suspend fun markAllNotificationsRead(userId: String)

    @Query("SELECT * FROM payouts_cache ORDER BY createdAtMillis DESC")
    fun observePayouts(): Flow<List<PayoutEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayout(payout: PayoutEntity)

    @Query("SELECT * FROM platform_settings_cache WHERE id = 1 LIMIT 1")
    fun observePlatformSettings(): Flow<PlatformSettingsEntity?>

    @Query("SELECT * FROM platform_settings_cache WHERE id = 1 LIMIT 1")
    suspend fun getPlatformSettings(): PlatformSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlatformSettings(settings: PlatformSettingsEntity)
}
