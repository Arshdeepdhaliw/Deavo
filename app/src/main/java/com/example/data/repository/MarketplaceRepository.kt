package com.example.data.repository

import com.example.data.local.CategoryDao
import com.example.data.local.CategoryEntity
import com.example.data.local.DisputeEntity
import com.example.data.local.EscrowLedgerEntity
import com.example.data.local.JobEntity
import com.example.data.local.MarketplaceDao
import com.example.data.local.MessageEntity
import com.example.data.local.NotificationEntity
import com.example.data.local.OfferEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.PayoutEntity
import com.example.data.local.PlatformSettingsEntity
import com.example.data.local.ReviewEntity
import com.example.data.local.WorkerEntity
import com.example.domain.model.AppNotification
import com.example.domain.model.ChatMessage
import com.example.domain.model.DisputeStatus
import com.example.domain.model.EscrowLedgerEntry
import com.example.domain.model.EscrowPayment
import com.example.domain.model.GovtIdType
import com.example.domain.model.JobDispute
import com.example.domain.model.JobOffer
import com.example.domain.model.JobReview
import com.example.domain.model.JobStatus
import com.example.domain.model.LedgerEntryType
import com.example.domain.model.OfferStatus
import com.example.domain.model.PaymentMode
import com.example.domain.model.PaymentStatus
import com.example.domain.model.PayoutStatus
import com.example.domain.model.PlatformSettings
import com.example.domain.model.ServiceCategory
import com.example.domain.model.ServiceJob
import com.example.domain.model.UserProfile
import com.example.domain.model.VerificationStatus
import com.example.domain.model.WorkerPayout
import com.example.domain.model.WorkerProfile
import com.example.domain.service.CashOnJobPaymentService
import com.example.domain.service.ContactPrivacyGuard
import com.example.domain.service.EscrowCalculator
import com.example.domain.service.PaymentService
import com.example.domain.service.RazorpayEscrowPaymentService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class MarketplaceRepository(
    private val dao: MarketplaceDao,
    private val categoryDao: CategoryDao
) {
    private val razorpayService: PaymentService = RazorpayEscrowPaymentService()
    private val cashService: PaymentService = CashOnJobPaymentService()

    val jobsFlow: Flow<List<ServiceJob>> = dao.observeJobs().map { list -> list.map { it.toDomain() } }
    val offersFlow: Flow<List<JobOffer>> = dao.observeOffers().map { list -> list.map { it.toDomain() } }
    val workersFlow: Flow<List<WorkerProfile>> = dao.observeWorkers().map { list -> list.map { it.toDomain() } }
    val paymentsFlow: Flow<List<EscrowPayment>> = dao.observePayments().map { list -> list.map { it.toDomain() } }
    val ledgerFlow: Flow<List<EscrowLedgerEntry>> = dao.observeLedger().map { list -> list.map { it.toDomain() } }
    val messagesFlow: Flow<List<ChatMessage>> = dao.observeMessages().map { list -> list.map { it.toDomain() } }
    val reviewsFlow: Flow<List<JobReview>> = dao.observeReviews().map { list -> list.map { it.toDomain() } }
    val disputesFlow: Flow<List<JobDispute>> = dao.observeDisputes().map { list -> list.map { it.toDomain() } }
    val notificationsFlow: Flow<List<AppNotification>> = dao.observeNotifications().map { list -> list.map { it.toDomain() } }
    val payoutsFlow: Flow<List<WorkerPayout>> = dao.observePayouts().map { list -> list.map { it.toDomain() } }
    val settingsFlow: Flow<PlatformSettings> = dao.observePlatformSettings().map {
        PlatformSettings(
            commissionRateBps = it?.commissionRateBps ?: 1500,
            gstOnCommissionBps = it?.gstOnCommissionBps ?: 1800,
            autoReleaseHours = it?.autoReleaseHours ?: 48
        )
    }

    suspend fun seedMarketplaceSandboxIfEmpty(currentProfile: UserProfile?) {
        if (dao.getPlatformSettings() == null) {
            dao.upsertPlatformSettings(PlatformSettingsEntity())
        }
        if (dao.jobsCount() > 0) return

        val now = System.currentTimeMillis()

        // Seed verified nearby technicians & one pending KYC applicant for Admin testing
        val sampleWorkers = listOf(
            WorkerEntity(
                id = "worker-rajesh-01",
                fullName = "Rajesh Sharma",
                city = currentProfile?.city?.ifBlank { "Bengaluru" } ?: "Bengaluru",
                phoneE164 = "+919845011223",
                govtIdTypeDb = GovtIdType.AADHAAR.dbValue,
                govtIdLast4 = "4821",
                govtIdDocUri = "kyc_aadhaar_rajesh",
                selfieUri = "kyc_selfie_rajesh",
                verificationStatusDb = VerificationStatus.APPROVED.dbValue,
                rejectionReason = null,
                skillsJoined = "ac-repair,fan-repair,electrician",
                serviceAreaLabel = "Indiranagar & Koramangala",
                serviceLat = 12.9716,
                serviceLng = 77.5946,
                serviceRadiusKm = 15,
                upiId = "rajesh.sharma@okicici",
                bankAccountMasked = "HDFC •••• 7821",
                avgRating = 4.85,
                totalReviews = 34,
                completedJobsCount = 42,
                walletBalancePaise = 245_000L
            ),
            WorkerEntity(
                id = "worker-imran-02",
                fullName = "Imran Khan",
                city = currentProfile?.city?.ifBlank { "Bengaluru" } ?: "Bengaluru",
                phoneE164 = "+919900144556",
                govtIdTypeDb = GovtIdType.DRIVING_LICENCE.dbValue,
                govtIdLast4 = "9034",
                govtIdDocUri = "kyc_dl_imran",
                selfieUri = "kyc_selfie_imran",
                verificationStatusDb = VerificationStatus.APPROVED.dbValue,
                rejectionReason = null,
                skillsJoined = "car-repair,bike-repair",
                serviceAreaLabel = "HSR Layout & Whitefield",
                serviceLat = 12.9352,
                serviceLng = 77.6245,
                serviceRadiusKm = 20,
                upiId = "imran.auto@ybl",
                bankAccountMasked = "SBI •••• 3319",
                avgRating = 4.72,
                totalReviews = 19,
                completedJobsCount = 25,
                walletBalancePaise = 182_000L
            ),
            WorkerEntity(
                id = "worker-suresh-pending",
                fullName = "Suresh Yadav",
                city = "Jaipur",
                phoneE164 = "+919784522110",
                govtIdTypeDb = GovtIdType.PAN.dbValue,
                govtIdLast4 = "619F",
                govtIdDocUri = "kyc_pan_suresh",
                selfieUri = "kyc_selfie_suresh",
                verificationStatusDb = VerificationStatus.PENDING.dbValue,
                rejectionReason = null,
                skillsJoined = "plumber,electrician",
                serviceAreaLabel = "Malviya Nagar, Jaipur",
                serviceLat = 26.8549,
                serviceLng = 75.8243,
                serviceRadiusKm = 12,
                upiId = "suresh.plumb@okaxis",
                bankAccountMasked = "ICICI •••• 1190",
                avgRating = 0.0,
                totalReviews = 0,
                completedJobsCount = 0,
                walletBalancePaise = 0L
            )
        )
        dao.upsertWorkers(sampleWorkers)

        // Seed sample open jobs so Worker feed has realistic nearby requests immediately
        val sampleJobs = listOf(
            JobEntity(
                id = "job-sample-ac",
                customerId = "cust-anita-01",
                customerName = "Anita Nair",
                customerPhoneE164 = "+919880123456",
                categoryId = "cat-ac-repair",
                categorySlug = "ac-repair",
                title = "Split AC not cooling & water dripping",
                description = "1.5 Ton Voltas Split AC blowing warm air since morning and indoor unit leaking water.",
                photoUrisJoined = "",
                addressText = "4th Cross, Indiranagar, Bengaluru",
                lat = 12.9784,
                lng = 77.6408,
                preferredTimeSlot = "Today, 4:00 PM – 6:00 PM",
                statusDb = JobStatus.OPEN.dbValue,
                hiredWorkerId = null,
                hiredWorkerName = null,
                agreedAmountPaise = null,
                paymentModeDb = null,
                workerDoneAtMillis = null,
                autoReleaseAtMillis = null,
                completedAtMillis = null,
                createdAtMillis = now - 3_600_000L
            ),
            JobEntity(
                id = "job-sample-bike",
                customerId = "cust-vikram-02",
                customerName = "Vikram Mehta",
                customerPhoneE164 = "+919820765432",
                categoryId = "cat-bike-repair",
                categorySlug = "bike-repair",
                title = "Activa 6G self-start & battery check",
                description = "Scooter not starting with self-start button, kick-start works after 5 tries.",
                photoUrisJoined = "",
                addressText = "Sector 2, HSR Layout, Bengaluru",
                lat = 12.9121,
                lng = 77.6446,
                preferredTimeSlot = "Tomorrow, 9:00 AM – 11:00 AM",
                statusDb = JobStatus.OPEN.dbValue,
                hiredWorkerId = null,
                hiredWorkerName = null,
                agreedAmountPaise = null,
                paymentModeDb = null,
                workerDoneAtMillis = null,
                autoReleaseAtMillis = null,
                completedAtMillis = null,
                createdAtMillis = now - 1_800_000L
            )
        )
        dao.upsertJobs(sampleJobs)

        dao.upsertOffers(
            listOf(
                OfferEntity(
                    id = "offer-sample-1",
                    jobId = "job-sample-ac",
                    workerId = "worker-rajesh-01",
                    workerName = "Rajesh Sharma",
                    workerRating = 4.85,
                    workerCompletedJobs = 42,
                    isWorkerVerified = true,
                    amountPaise = 85_000L,
                    estimatedDurationMins = 60,
                    note = "Will inspect drain pipe & gas pressure. Jet wash included.",
                    statusDb = OfferStatus.PENDING.dbValue,
                    createdAtMillis = now - 2_400_000L
                )
            )
        )
    }

    suspend fun postCustomerJob(
        customer: UserProfile,
        category: ServiceCategory,
        title: String,
        description: String,
        photoUris: List<String>,
        addressText: String,
        lat: Double,
        lng: Double,
        preferredTimeSlot: String
    ): ServiceJob {
        val jobId = "job-${UUID.randomUUID().toString().take(8)}"
        val now = System.currentTimeMillis()
        val entity = JobEntity(
            id = jobId,
            customerId = customer.id,
            customerName = customer.fullName,
            customerPhoneE164 = customer.phoneE164,
            categoryId = category.id,
            categorySlug = category.slug,
            title = title.trim(),
            description = description.trim(),
            photoUrisJoined = photoUris.take(3).joinToString("|"),
            addressText = addressText.trim(),
            lat = lat,
            lng = lng,
            preferredTimeSlot = preferredTimeSlot,
            statusDb = JobStatus.OPEN.dbValue,
            hiredWorkerId = null,
            hiredWorkerName = null,
            agreedAmountPaise = null,
            paymentModeDb = null,
            workerDoneAtMillis = null,
            autoReleaseAtMillis = null,
            completedAtMillis = null,
            createdAtMillis = now
        )
        dao.upsertJob(entity)

        // Seed 2 realistic verified worker offers on the newly posted job if none exist yet so customer can immediately test Offer Comparison + Razorpay Escrow
        val matchingWorkers = listOf(
            Triple("worker-rajesh-01", "Rajesh Sharma", 65_000L),
            Triple("worker-imran-02", "Imran Khan", 78_000L)
        )
        matchingWorkers.forEachIndexed { idx, (wId, wName, amt) ->
            dao.upsertOffer(
                OfferEntity(
                    id = "offer-${UUID.randomUUID().toString().take(8)}",
                    jobId = jobId,
                    workerId = wId,
                    workerName = wName,
                    workerRating = if (idx == 0) 4.85 else 4.72,
                    workerCompletedJobs = if (idx == 0) 42 else 25,
                    isWorkerVerified = true,
                    amountPaise = amt,
                    estimatedDurationMins = 45 + (idx * 15),
                    note = if (idx == 0) "Available nearby within 30 mins. Genuine spare check included." else "Can visit in your chosen slot with full toolkit.",
                    statusDb = OfferStatus.PENDING.dbValue,
                    createdAtMillis = now + idx
                )
            )
        }

        dao.insertNotification(
            NotificationEntity(
                id = UUID.randomUUID().toString(),
                userId = customer.id,
                type = "new_offer",
                titleEn = "2 Verified Offers Received",
                titleHi = "2 सत्यापित ऑफ़र प्राप्त हुए",
                bodyEn = "Technicians sent ₹ quotes for '${title.trim()}'. Compare & hire safely.",
                bodyHi = "'${title.trim()}' के लिए तकनीशियनों ने ₹ कोट भेजे हैं। तुलना करके चुनें।",
                jobId = jobId,
                isRead = false,
                createdAtMillis = now
            )
        )
        return entity.toDomain()
    }

    suspend fun registerOrUpdateWorkerKyc(
        profile: UserProfile,
        govtIdType: GovtIdType,
        govtIdLast4: String,
        govtIdDocUri: String,
        selfieUri: String,
        skills: List<String>,
        serviceAreaLabel: String,
        serviceLat: Double,
        serviceLng: Double,
        serviceRadiusKm: Int,
        upiId: String,
        bankAccountMasked: String
    ): WorkerProfile {
        val existing = dao.getWorkerById(profile.id)
        val entity = WorkerEntity(
            id = profile.id,
            fullName = profile.fullName,
            city = profile.city,
            phoneE164 = profile.phoneE164,
            govtIdTypeDb = govtIdType.dbValue,
            govtIdLast4 = govtIdLast4.take(4),
            govtIdDocUri = govtIdDocUri,
            selfieUri = selfieUri,
            verificationStatusDb = VerificationStatus.PENDING.dbValue,
            rejectionReason = null,
            skillsJoined = skills.joinToString(","),
            serviceAreaLabel = serviceAreaLabel.trim(),
            serviceLat = serviceLat,
            serviceLng = serviceLng,
            serviceRadiusKm = serviceRadiusKm.coerceIn(1, 50),
            upiId = upiId.trim(),
            bankAccountMasked = bankAccountMasked.trim(),
            avgRating = existing?.avgRating ?: 0.0,
            totalReviews = existing?.totalReviews ?: 0,
            completedJobsCount = existing?.completedJobsCount ?: 0,
            walletBalancePaise = existing?.walletBalancePaise ?: 0L
        )
        dao.upsertWorker(entity)
        return entity.toDomain()
    }

    suspend fun sendWorkerOffer(
        job: ServiceJob,
        worker: WorkerProfile,
        amountPaise: Long,
        estimatedMinutes: Int,
        note: String
    ): Result<JobOffer> {
        if (worker.verificationStatus != VerificationStatus.APPROVED) {
            return Result.failure(IllegalStateException("Only ID-verified workers can send offers"))
        }
        if (job.status != JobStatus.OPEN) {
            return Result.failure(IllegalStateException("Job is no longer open"))
        }
        val entity = OfferEntity(
            id = "offer-${UUID.randomUUID().toString().take(8)}",
            jobId = job.id,
            workerId = worker.id,
            workerName = worker.fullName,
            workerRating = if (worker.avgRating > 0) worker.avgRating else 5.0,
            workerCompletedJobs = worker.completedJobsCount,
            isWorkerVerified = true,
            amountPaise = amountPaise,
            estimatedDurationMins = estimatedMinutes,
            note = note.trim(),
            statusDb = OfferStatus.PENDING.dbValue,
            createdAtMillis = System.currentTimeMillis()
        )
        dao.upsertOffer(entity)
        dao.insertNotification(
            NotificationEntity(
                id = UUID.randomUUID().toString(),
                userId = job.customerId,
                type = "new_offer",
                titleEn = "New Offer from ${worker.fullName}",
                titleHi = "${worker.fullName} से नया ऑफ़र",
                bodyEn = "Quoted ${EscrowCalculator.formatInrFromPaise(amountPaise)} for ${job.title}.",
                bodyHi = "${job.title} के लिए ${EscrowCalculator.formatInrFromPaise(amountPaise)} का प्रस्ताव।",
                jobId = job.id,
                isRead = false,
                createdAtMillis = System.currentTimeMillis()
            )
        )
        return Result.success(entity.toDomain())
    }

    suspend fun hireOfferAndPay(
        job: ServiceJob,
        offer: JobOffer,
        allOffersForJob: List<JobOffer>,
        paymentMode: PaymentMode
    ): EscrowPayment {
        val settings = dao.getPlatformSettings() ?: PlatformSettingsEntity()
        val service = if (paymentMode == PaymentMode.RAZORPAY_ESCROW) razorpayService else cashService
        val checkout = service.createCheckoutOrder(job.id, offer.amountPaise)
        val payment = service.confirmAndHoldEscrow(
            jobId = job.id,
            customerId = job.customerId,
            workerId = offer.workerId,
            amountPaise = offer.amountPaise,
            commissionRateBps = settings.commissionRateBps,
            gstRateBps = settings.gstOnCommissionBps,
            orderId = checkout.orderId,
            paymentId = if (paymentMode == PaymentMode.RAZORPAY_ESCROW) "pay_rzp_${UUID.randomUUID().toString().take(8)}" else null
        )

        dao.upsertPayment(payment.toEntity())

        if (paymentMode == PaymentMode.RAZORPAY_ESCROW) {
            dao.insertLedgerEntry(
                EscrowLedgerEntity(
                    id = UUID.randomUUID().toString(),
                    paymentId = payment.id,
                    jobId = job.id,
                    entryTypeDb = LedgerEntryType.HOLD.dbValue,
                    amountPaise = payment.grossAmountPaise,
                    note = "Escrow held at hire (${checkout.orderId})",
                    createdAtMillis = System.currentTimeMillis()
                )
            )
        }

        // One worker per job: accept chosen offer, reject others
        allOffersForJob.forEach { other ->
            val nextStatus = if (other.id == offer.id) OfferStatus.ACCEPTED else OfferStatus.REJECTED
            dao.upsertOffer(other.copy(status = nextStatus).toEntity())
        }

        dao.upsertJob(
            job.copy(
                status = JobStatus.HIRED,
                hiredWorkerId = offer.workerId,
                hiredWorkerName = offer.workerName,
                agreedAmountPaise = offer.amountPaise,
                paymentMode = paymentMode
            ).toEntity()
        )

        dao.insertNotification(
            NotificationEntity(
                id = UUID.randomUUID().toString(),
                userId = offer.workerId,
                type = "hired",
                titleEn = "You Have Been Hired!",
                titleHi = "आपको काम के लिए चुना गया है!",
                bodyEn = "${job.customerName} hired you for '${job.title}' (${EscrowCalculator.formatInrFromPaise(offer.amountPaise)}).",
                bodyHi = "${job.customerName} ने '${job.title}' (${EscrowCalculator.formatInrFromPaise(offer.amountPaise)}) के लिए चुना।",
                jobId = job.id,
                isRead = false,
                createdAtMillis = System.currentTimeMillis()
            )
        )
        return payment
    }

    suspend fun markWorkerDone(job: ServiceJob) {
        val now = System.currentTimeMillis()
        val settings = dao.getPlatformSettings() ?: PlatformSettingsEntity()
        val autoReleaseAt = now + (settings.autoReleaseHours * 3_600_000L)
        dao.upsertJob(
            job.copy(
                status = JobStatus.WORKER_DONE,
                workerDoneAtMillis = now,
                autoReleaseAtMillis = autoReleaseAt
            ).toEntity()
        )
        dao.insertNotification(
            NotificationEntity(
                id = UUID.randomUUID().toString(),
                userId = job.customerId,
                type = "job_done",
                titleEn = "Work Marked Complete — Confirm to Release ₹",
                titleHi = "काम पूरा चिह्नित — भुगतान जारी करने की पुष्टि करें",
                bodyEn = "Please verify '${job.title}'. Escrow auto-releases in ${settings.autoReleaseHours}h if no dispute is raised.",
                bodyHi = "कृपया '${job.title}' की जांच करें। कोई विवाद न होने पर ${settings.autoReleaseHours} घंटे में भुगतान जारी होगा।",
                jobId = job.id,
                isRead = false,
                createdAtMillis = now
            )
        )
    }

    suspend fun confirmJobCompletionAndRelease(job: ServiceJob, isAutoRelease: Boolean = false) {
        val now = System.currentTimeMillis()
        val payment = dao.getPaymentByJobId(job.id)
        if (payment != null && (payment.statusDb == PaymentStatus.HELD_IN_ESCROW.dbValue || payment.statusDb == PaymentStatus.CASH_PENDING.dbValue)) {
            val nextStatus = if (payment.paymentModeDb == PaymentMode.CASH_ON_JOB.dbValue) {
                PaymentStatus.CASH_SETTLED.dbValue
            } else {
                PaymentStatus.RELEASED.dbValue
            }
            dao.upsertPayment(payment.copy(statusDb = nextStatus, releasedAtMillis = now))

            val entryType = if (isAutoRelease) LedgerEntryType.AUTO_RELEASE else LedgerEntryType.RELEASE
            dao.insertLedgerEntry(
                EscrowLedgerEntity(
                    id = UUID.randomUUID().toString(),
                    paymentId = payment.id,
                    jobId = job.id,
                    entryTypeDb = entryType.dbValue,
                    amountPaise = payment.workerNetPaise,
                    note = "Released net payout to worker",
                    createdAtMillis = now
                )
            )
            dao.insertLedgerEntry(
                EscrowLedgerEntity(
                    id = UUID.randomUUID().toString(),
                    paymentId = payment.id,
                    jobId = job.id,
                    entryTypeDb = LedgerEntryType.COMMISSION_DEDUCT.dbValue,
                    amountPaise = payment.commissionPaise,
                    note = "Platform commission (${payment.commissionRateBps / 100.0}%)",
                    createdAtMillis = now + 1
                )
            )
            dao.insertLedgerEntry(
                EscrowLedgerEntity(
                    id = UUID.randomUUID().toString(),
                    paymentId = payment.id,
                    jobId = job.id,
                    entryTypeDb = LedgerEntryType.GST_DEDUCT.dbValue,
                    amountPaise = payment.gstOnCommissionPaise,
                    note = "18% GST on platform commission",
                    createdAtMillis = now + 2
                )
            )

            val worker = dao.getWorkerById(payment.workerId)
            if (worker != null) {
                val walletDelta = if (payment.paymentModeDb == PaymentMode.RAZORPAY_ESCROW.dbValue) {
                    payment.workerNetPaise
                } else {
                    0L
                }
                dao.upsertWorker(
                    worker.copy(
                        walletBalancePaise = worker.walletBalancePaise + walletDelta,
                        completedJobsCount = worker.completedJobsCount + 1
                    )
                )
            }

            dao.insertNotification(
                NotificationEntity(
                    id = UUID.randomUUID().toString(),
                    userId = payment.workerId,
                    type = "payment_released",
                    titleEn = "Payment Released: ${EscrowCalculator.formatInrFromPaise(payment.workerNetPaise)}",
                    titleHi = "भुगतान जारी: ${EscrowCalculator.formatInrFromPaise(payment.workerNetPaise)}",
                    bodyEn = "Customer confirmed '${job.title}'. Net earnings credited.",
                    bodyHi = "ग्राहक ने '${job.title}' की पुष्टि की। शुद्ध आय जोड़ी गई।",
                    jobId = job.id,
                    isRead = false,
                    createdAtMillis = now
                )
            )
        }

        dao.upsertJob(
            job.copy(
                status = JobStatus.COMPLETED,
                completedAtMillis = now
            ).toEntity()
        )
    }

    suspend fun cancelJobWithRefund(job: ServiceJob, cancelledByCustomer: Boolean) {
        val now = System.currentTimeMillis()
        val payment = dao.getPaymentByJobId(job.id)
        if (payment != null && payment.statusDb == PaymentStatus.HELD_IN_ESCROW.dbValue) {
            val refund = EscrowCalculator.calculateCancellationRefund(
                grossAmountPaise = payment.grossAmountPaise,
                cancelledByCustomerAfterHire = cancelledByCustomer && job.status != JobStatus.OPEN
            )
            dao.upsertPayment(
                payment.copy(
                    statusDb = PaymentStatus.REFUNDED.dbValue,
                    refundedAtMillis = now
                )
            )
            dao.insertLedgerEntry(
                EscrowLedgerEntity(
                    id = UUID.randomUUID().toString(),
                    paymentId = payment.id,
                    jobId = job.id,
                    entryTypeDb = LedgerEntryType.REFUND.dbValue,
                    amountPaise = refund.refundToCustomerPaise,
                    note = "Cancellation refund to customer (Visit fee: ${EscrowCalculator.formatInrFromPaise(refund.visitFeeToWorkerPaise)})",
                    createdAtMillis = now
                )
            )
            if (refund.visitFeeToWorkerPaise > 0L) {
                val worker = dao.getWorkerById(payment.workerId)
                if (worker != null) {
                    dao.upsertWorker(worker.copy(walletBalancePaise = worker.walletBalancePaise + refund.visitFeeToWorkerPaise))
                }
            }
        }
        dao.upsertJob(job.copy(status = JobStatus.CANCELLED).toEntity())
    }

    suspend fun raiseDispute(job: ServiceJob, raisedBy: UserProfile, reason: String) {
        val now = System.currentTimeMillis()
        dao.upsertJob(job.copy(status = JobStatus.DISPUTED).toEntity())
        dao.upsertDispute(
            DisputeEntity(
                id = UUID.randomUUID().toString(),
                jobId = job.id,
                jobTitle = job.title,
                raisedById = raisedBy.id,
                raisedByName = raisedBy.fullName,
                reason = reason.trim(),
                statusDb = DisputeStatus.OPEN.dbValue,
                resolutionNote = null,
                createdAtMillis = now
            )
        )
    }

    suspend fun submitReview(job: ServiceJob, reviewer: UserProfile, rating: Int, comment: String) {
        val workerId = job.hiredWorkerId ?: return
        if (job.status != JobStatus.COMPLETED) return
        val now = System.currentTimeMillis()
        dao.insertReview(
            ReviewEntity(
                id = UUID.randomUUID().toString(),
                jobId = job.id,
                reviewerId = reviewer.id,
                reviewerName = reviewer.fullName,
                workerId = workerId,
                rating = rating.coerceIn(1, 5),
                comment = comment.trim(),
                createdAtMillis = now
            )
        )
        val worker = dao.getWorkerById(workerId)
        if (worker != null) {
            val newTotal = worker.totalReviews + 1
            val newAvg = ((worker.avgRating * worker.totalReviews) + rating) / newTotal
            dao.upsertWorker(worker.copy(avgRating = newAvg, totalReviews = newTotal))
        }
    }

    suspend fun sendChatMessage(job: ServiceJob, sender: UserProfile, rawBody: String) {
        val isHiredOrLater = job.status in setOf(
            JobStatus.HIRED,
            JobStatus.WORKER_DONE,
            JobStatus.COMPLETED,
            JobStatus.DISPUTED
        )
        val sanitized = ContactPrivacyGuard.sanitizeChatMessage(rawBody, isHiredOrLater)
        if (sanitized.sanitizedBody.isBlank()) return
        dao.insertMessage(
            MessageEntity(
                id = UUID.randomUUID().toString(),
                jobId = job.id,
                senderId = sender.id,
                senderName = sender.fullName,
                body = sanitized.sanitizedBody,
                containsRedactedContact = sanitized.wasRedacted,
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun requestWorkerPayout(
        worker: WorkerProfile,
        amountPaise: Long,
        destinationType: String
    ): Result<WorkerPayout> {
        if (amountPaise <= 0 || amountPaise > worker.walletBalancePaise) {
            return Result.failure(IllegalArgumentException("Insufficient wallet balance"))
        }
        val destMasked = if (destinationType == "upi") worker.upiId else worker.bankAccountMasked
        val payout = razorpayService.createRoutePayout(
            workerId = worker.id,
            amountPaise = amountPaise,
            destinationType = destinationType,
            destinationMasked = destMasked
        )
        dao.insertPayout(
            PayoutEntity(
                id = payout.id,
                workerId = payout.workerId,
                amountPaise = payout.amountPaise,
                destinationType = payout.destinationType,
                destinationMasked = payout.destinationMasked,
                razorpayPayoutId = payout.razorpayPayoutId,
                statusDb = payout.status.dbValue,
                createdAtMillis = payout.createdAtMillis
            )
        )
        val entity = dao.getWorkerById(worker.id)
        if (entity != null) {
            dao.upsertWorker(entity.copy(walletBalancePaise = entity.walletBalancePaise - amountPaise))
        }
        return Result.success(payout)
    }

    suspend fun markNotificationsRead(userId: String) {
        dao.markAllNotificationsRead(userId)
    }

    // ---- Admin Operations ----

    suspend fun adminDecideWorkerKyc(workerId: String, approve: Boolean, rejectionReason: String?) {
        val worker = dao.getWorkerById(workerId) ?: return
        dao.upsertWorker(
            worker.copy(
                verificationStatusDb = if (approve) VerificationStatus.APPROVED.dbValue else VerificationStatus.REJECTED.dbValue,
                rejectionReason = if (approve) null else rejectionReason?.ifBlank { "Document unclear" }
            )
        )
        dao.insertNotification(
            NotificationEntity(
                id = UUID.randomUUID().toString(),
                userId = workerId,
                type = "kyc_decision",
                titleEn = if (approve) "KYC Approved! Start Bidding" else "KYC Needs Attention",
                titleHi = if (approve) "KYC स्वीकृत! अब ऑफ़र भेजें" else "KYC अस्वीकृत — पुनः जांचें",
                bodyEn = if (approve) "Your Govt ID is verified. You can now send quotes on nearby jobs." else (rejectionReason ?: "Please re-upload clear Govt ID and selfie."),
                bodyHi = if (approve) "आपकी सरकारी आईडी सत्यापित हो गई है। अब आप नज़दीकी कामों पर ऑफ़र भेज सकते हैं।" else (rejectionReason ?: "कृपया स्पष्ट आईडी और सेल्फ़ी दोबारा अपलोड करें।"),
                jobId = null,
                isRead = false,
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun adminUpdateCommissionPercent(percent: Double) {
        val bps = (percent * 100).toInt().coerceIn(0, 5000)
        val current = dao.getPlatformSettings() ?: PlatformSettingsEntity()
        dao.upsertPlatformSettings(current.copy(commissionRateBps = bps))
    }

    suspend fun adminResolveDispute(dispute: JobDispute, job: ServiceJob?, refundCustomer: Boolean, note: String) {
        val now = System.currentTimeMillis()
        val nextDisputeStatus = if (refundCustomer) DisputeStatus.RESOLVED_REFUND else DisputeStatus.RESOLVED_RELEASE
        dao.upsertDispute(
            DisputeEntity(
                id = dispute.id,
                jobId = dispute.jobId,
                jobTitle = dispute.jobTitle,
                raisedById = dispute.raisedById,
                raisedByName = dispute.raisedByName,
                reason = dispute.reason,
                statusDb = nextDisputeStatus.dbValue,
                resolutionNote = note.ifBlank { "Resolved by Madadgar Admin" },
                createdAtMillis = dispute.createdAtMillis
            )
        )
        if (job != null) {
            if (refundCustomer) {
                cancelJobWithRefund(job, cancelledByCustomer = false)
            } else {
                confirmJobCompletionAndRelease(job, isAutoRelease = false)
            }
        }
    }

    suspend fun adminAddCategory(nameEn: String, nameHi: String, descEn: String, iconKey: String) {
        val slug = nameEn.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')
        categoryDao.upsertAll(
            listOf(
                CategoryEntity(
                    id = "cat-$slug-${UUID.randomUUID().toString().take(4)}",
                    slug = slug,
                    nameEn = nameEn.trim(),
                    nameHi = nameHi.trim().ifBlank { nameEn.trim() },
                    descriptionEn = descEn.trim(),
                    descriptionHi = descEn.trim(),
                    iconKey = iconKey,
                    sortOrder = 99
                )
            )
        )
    }

    // ---- Entity <-> Domain Mappers ----

    private fun JobEntity.toDomain() = ServiceJob(
        id = id,
        customerId = customerId,
        customerName = customerName,
        customerPhoneE164 = customerPhoneE164,
        categoryId = categoryId,
        categorySlug = categorySlug,
        title = title,
        description = description,
        photoUris = photoUrisJoined.split("|").filter { it.isNotBlank() },
        addressText = addressText,
        lat = lat,
        lng = lng,
        preferredTimeSlot = preferredTimeSlot,
        status = JobStatus.entries.firstOrNull { it.dbValue == statusDb } ?: JobStatus.OPEN,
        hiredWorkerId = hiredWorkerId,
        hiredWorkerName = hiredWorkerName,
        agreedAmountPaise = agreedAmountPaise,
        paymentMode = paymentModeDb?.let { PaymentMode.fromDb(it) },
        workerDoneAtMillis = workerDoneAtMillis,
        autoReleaseAtMillis = autoReleaseAtMillis,
        completedAtMillis = completedAtMillis,
        createdAtMillis = createdAtMillis
    )

    private fun ServiceJob.toEntity() = JobEntity(
        id = id,
        customerId = customerId,
        customerName = customerName,
        customerPhoneE164 = customerPhoneE164,
        categoryId = categoryId,
        categorySlug = categorySlug,
        title = title,
        description = description,
        photoUrisJoined = photoUris.joinToString("|"),
        addressText = addressText,
        lat = lat,
        lng = lng,
        preferredTimeSlot = preferredTimeSlot,
        statusDb = status.dbValue,
        hiredWorkerId = hiredWorkerId,
        hiredWorkerName = hiredWorkerName,
        agreedAmountPaise = agreedAmountPaise,
        paymentModeDb = paymentMode?.dbValue,
        workerDoneAtMillis = workerDoneAtMillis,
        autoReleaseAtMillis = autoReleaseAtMillis,
        completedAtMillis = completedAtMillis,
        createdAtMillis = createdAtMillis
    )

    private fun OfferEntity.toDomain() = JobOffer(
        id = id,
        jobId = jobId,
        workerId = workerId,
        workerName = workerName,
        workerRating = workerRating,
        workerCompletedJobs = workerCompletedJobs,
        isWorkerVerified = isWorkerVerified,
        amountPaise = amountPaise,
        estimatedDurationMins = estimatedDurationMins,
        note = note,
        status = OfferStatus.fromDb(statusDb),
        createdAtMillis = createdAtMillis
    )

    private fun JobOffer.toEntity() = OfferEntity(
        id = id,
        jobId = jobId,
        workerId = workerId,
        workerName = workerName,
        workerRating = workerRating,
        workerCompletedJobs = workerCompletedJobs,
        isWorkerVerified = isWorkerVerified,
        amountPaise = amountPaise,
        estimatedDurationMins = estimatedDurationMins,
        note = note,
        statusDb = status.dbValue,
        createdAtMillis = createdAtMillis
    )

    private fun WorkerEntity.toDomain() = WorkerProfile(
        id = id,
        fullName = fullName,
        city = city,
        phoneE164 = phoneE164,
        govtIdType = GovtIdType.fromDb(govtIdTypeDb),
        govtIdLast4 = govtIdLast4,
        govtIdDocUri = govtIdDocUri,
        selfieUri = selfieUri,
        verificationStatus = VerificationStatus.entries.firstOrNull { it.dbValue == verificationStatusDb } ?: VerificationStatus.PENDING,
        rejectionReason = rejectionReason,
        skills = skillsJoined.split(",").filter { it.isNotBlank() },
        serviceAreaLabel = serviceAreaLabel,
        serviceLat = serviceLat,
        serviceLng = serviceLng,
        serviceRadiusKm = serviceRadiusKm,
        upiId = upiId,
        bankAccountMasked = bankAccountMasked,
        avgRating = avgRating,
        totalReviews = totalReviews,
        completedJobsCount = completedJobsCount,
        walletBalancePaise = walletBalancePaise
    )

    private fun PaymentEntity.toDomain() = EscrowPayment(
        id = id,
        jobId = jobId,
        customerId = customerId,
        workerId = workerId,
        paymentMode = PaymentMode.fromDb(paymentModeDb),
        razorpayOrderId = razorpayOrderId,
        razorpayPaymentId = razorpayPaymentId,
        grossAmountPaise = grossAmountPaise,
        commissionRateBps = commissionRateBps,
        commissionPaise = commissionPaise,
        gstRateBps = gstRateBps,
        gstOnCommissionPaise = gstOnCommissionPaise,
        workerNetPaise = workerNetPaise,
        status = PaymentStatus.fromDb(statusDb),
        createdAtMillis = createdAtMillis,
        releasedAtMillis = releasedAtMillis,
        refundedAtMillis = refundedAtMillis
    )

    private fun EscrowPayment.toEntity() = PaymentEntity(
        id = id,
        jobId = jobId,
        customerId = customerId,
        workerId = workerId,
        paymentModeDb = paymentMode.dbValue,
        razorpayOrderId = razorpayOrderId,
        razorpayPaymentId = razorpayPaymentId,
        grossAmountPaise = grossAmountPaise,
        commissionRateBps = commissionRateBps,
        commissionPaise = commissionPaise,
        gstRateBps = gstRateBps,
        gstOnCommissionPaise = gstOnCommissionPaise,
        workerNetPaise = workerNetPaise,
        statusDb = status.dbValue,
        createdAtMillis = createdAtMillis,
        releasedAtMillis = releasedAtMillis,
        refundedAtMillis = refundedAtMillis
    )

    private fun EscrowLedgerEntity.toDomain() = EscrowLedgerEntry(
        id = id,
        paymentId = paymentId,
        jobId = jobId,
        entryType = LedgerEntryType.fromDb(entryTypeDb),
        amountPaise = amountPaise,
        note = note,
        createdAtMillis = createdAtMillis
    )

    private fun MessageEntity.toDomain() = ChatMessage(
        id = id,
        jobId = jobId,
        senderId = senderId,
        senderName = senderName,
        body = body,
        containsRedactedContact = containsRedactedContact,
        createdAtMillis = createdAtMillis
    )

    private fun ReviewEntity.toDomain() = JobReview(
        id = id,
        jobId = jobId,
        reviewerId = reviewerId,
        reviewerName = reviewerName,
        workerId = workerId,
        rating = rating,
        comment = comment,
        createdAtMillis = createdAtMillis
    )

    private fun DisputeEntity.toDomain() = JobDispute(
        id = id,
        jobId = jobId,
        jobTitle = jobTitle,
        raisedById = raisedById,
        raisedByName = raisedByName,
        reason = reason,
        status = DisputeStatus.fromDb(statusDb),
        resolutionNote = resolutionNote,
        createdAtMillis = createdAtMillis
    )

    private fun NotificationEntity.toDomain() = AppNotification(
        id = id,
        userId = userId,
        type = type,
        titleEn = titleEn,
        titleHi = titleHi,
        bodyEn = bodyEn,
        bodyHi = bodyHi,
        jobId = jobId,
        isRead = isRead,
        createdAtMillis = createdAtMillis
    )

    private fun PayoutEntity.toDomain() = WorkerPayout(
        id = id,
        workerId = workerId,
        amountPaise = amountPaise,
        destinationType = destinationType,
        destinationMasked = destinationMasked,
        razorpayPayoutId = razorpayPayoutId,
        status = PayoutStatus.fromDb(statusDb),
        createdAtMillis = createdAtMillis
    )
}
