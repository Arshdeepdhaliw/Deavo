package com.example.presentation.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.repository.MarketplaceRepository
import com.example.domain.model.AdminRevenueSummary
import com.example.domain.model.AppNotification
import com.example.domain.model.ChatMessage
import com.example.domain.model.DisputeStatus
import com.example.domain.model.EscrowLedgerEntry
import com.example.domain.model.EscrowPayment
import com.example.domain.model.GovtIdType
import com.example.domain.model.JobDispute
import com.example.domain.model.JobOffer
import com.example.domain.model.JobReview
import com.example.domain.model.PaymentMode
import com.example.domain.model.PaymentStatus
import com.example.domain.model.PlatformSettings
import com.example.domain.model.ServiceCategory
import com.example.domain.model.ServiceJob
import com.example.domain.model.UserProfile
import com.example.domain.model.UserRole
import com.example.domain.model.VerificationStatus
import com.example.domain.model.WorkerPayout
import com.example.domain.model.WorkerProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MarketplaceUiState(
    val activeWorkspaceRole: UserRole = UserRole.CUSTOMER,
    val jobs: List<ServiceJob> = emptyList(),
    val offers: List<JobOffer> = emptyList(),
    val workers: List<WorkerProfile> = emptyList(),
    val payments: List<EscrowPayment> = emptyList(),
    val ledgerEntries: List<EscrowLedgerEntry> = emptyList(),
    val messages: List<ChatMessage> = emptyList(),
    val reviews: List<JobReview> = emptyList(),
    val disputes: List<JobDispute> = emptyList(),
    val notifications: List<AppNotification> = emptyList(),
    val payouts: List<WorkerPayout> = emptyList(),
    val platformSettings: PlatformSettings = PlatformSettings(),
    val actionBannerMessage: String? = null
) {
    val unreadNotificationCount: Int
        get() = notifications.count { !it.isRead }

    val adminSummary: AdminRevenueSummary
        get() = AdminRevenueSummary(
            totalGmvPaise = payments.filter { it.status != PaymentStatus.REFUNDED }.sumOf { it.grossAmountPaise },
            activeEscrowPaise = payments.filter { it.status == PaymentStatus.HELD_IN_ESCROW }.sumOf { it.grossAmountPaise },
            commissionEarnedPaise = payments.filter { it.status == PaymentStatus.RELEASED || it.status == PaymentStatus.CASH_SETTLED }.sumOf { it.commissionPaise },
            gstCollectedPaise = payments.filter { it.status == PaymentStatus.RELEASED || it.status == PaymentStatus.CASH_SETTLED }.sumOf { it.gstOnCommissionPaise },
            openDisputesCount = disputes.count { it.status == DisputeStatus.OPEN || it.status == DisputeStatus.UNDER_REVIEW },
            pendingWorkersCount = workers.count { it.verificationStatus == VerificationStatus.PENDING }
        )
}

private data class CoreMarketplaceBatch(
    val jobs: List<ServiceJob>,
    val offers: List<JobOffer>,
    val workers: List<WorkerProfile>,
    val payments: List<EscrowPayment>,
    val ledger: List<EscrowLedgerEntry>
)

private data class AuxMarketplaceBatch(
    val messages: List<ChatMessage>,
    val reviews: List<JobReview>,
    val disputes: List<JobDispute>,
    val notifications: List<AppNotification>,
    val payouts: List<WorkerPayout>
)

class MarketplaceViewModel(
    private val repository: MarketplaceRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MarketplaceUiState())
    val uiState: StateFlow<MarketplaceUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val coreFlow = combine(
                repository.jobsFlow,
                repository.offersFlow,
                repository.workersFlow,
                repository.paymentsFlow,
                repository.ledgerFlow
            ) { jobs, offers, workers, payments, ledger ->
                CoreMarketplaceBatch(jobs, offers, workers, payments, ledger)
            }

            val auxFlow = combine(
                repository.messagesFlow,
                repository.reviewsFlow,
                repository.disputesFlow,
                repository.notificationsFlow,
                repository.payoutsFlow
            ) { messages, reviews, disputes, notifications, payouts ->
                AuxMarketplaceBatch(messages, reviews, disputes, notifications, payouts)
            }

            combine(coreFlow, auxFlow, repository.settingsFlow) { core, aux, settings ->
                Triple(core, aux, settings)
            }.collect { (core, aux, settings) ->
                _uiState.update { current ->
                    current.copy(
                        jobs = core.jobs,
                        offers = core.offers,
                        workers = core.workers,
                        payments = core.payments,
                        ledgerEntries = core.ledger,
                        messages = aux.messages,
                        reviews = aux.reviews,
                        disputes = aux.disputes,
                        notifications = aux.notifications,
                        payouts = aux.payouts,
                        platformSettings = settings
                    )
                }
            }
        }
    }

    fun initializeForProfile(profile: UserProfile) {
        _uiState.update { it.copy(activeWorkspaceRole = profile.role) }
        viewModelScope.launch {
            repository.seedMarketplaceSandboxIfEmpty(profile)
        }
    }

    fun switchWorkspaceRole(role: UserRole) {
        _uiState.update { it.copy(activeWorkspaceRole = role) }
    }

    fun clearBanner() {
        _uiState.update { it.copy(actionBannerMessage = null) }
    }

    fun postJob(
        customer: UserProfile,
        category: ServiceCategory,
        title: String,
        description: String,
        photoUris: List<String>,
        addressText: String,
        lat: Double,
        lng: Double,
        preferredTimeSlot: String,
        onCreated: (ServiceJob) -> Unit
    ) {
        viewModelScope.launch {
            val created = repository.postCustomerJob(
                customer = customer,
                category = category,
                title = title,
                description = description,
                photoUris = photoUris,
                addressText = addressText,
                lat = lat,
                lng = lng,
                preferredTimeSlot = preferredTimeSlot
            )
            onCreated(created)
        }
    }

    fun hireOfferAndPay(job: ServiceJob, offer: JobOffer, paymentMode: PaymentMode) {
        viewModelScope.launch {
            val allOffers = _uiState.value.offers.filter { it.jobId == job.id }
            repository.hireOfferAndPay(job, offer, allOffers, paymentMode)
            _uiState.update {
                it.copy(
                    actionBannerMessage = if (paymentMode == PaymentMode.RAZORPAY_ESCROW) {
                        "Escrow payment held safely via Razorpay"
                    } else {
                        "Worker hired with Cash on Job"
                    }
                )
            }
        }
    }

    fun markWorkerDone(job: ServiceJob) {
        viewModelScope.launch {
            repository.markWorkerDone(job)
            _uiState.update { it.copy(actionBannerMessage = "Marked done — waiting for customer confirmation") }
        }
    }

    fun confirmCompletion(job: ServiceJob) {
        viewModelScope.launch {
            repository.confirmJobCompletionAndRelease(job)
            _uiState.update { it.copy(actionBannerMessage = "Completion confirmed & payment released") }
        }
    }

    fun cancelJob(job: ServiceJob, byCustomer: Boolean) {
        viewModelScope.launch {
            repository.cancelJobWithRefund(job, byCustomer)
            _uiState.update { it.copy(actionBannerMessage = "Job cancelled and escrow refund processed") }
        }
    }

    fun raiseDispute(job: ServiceJob, user: UserProfile, reason: String) {
        viewModelScope.launch {
            repository.raiseDispute(job, user, reason)
            _uiState.update { it.copy(actionBannerMessage = "Dispute opened — auto-release paused for Admin review") }
        }
    }

    fun submitReview(job: ServiceJob, reviewer: UserProfile, rating: Int, comment: String) {
        viewModelScope.launch {
            repository.submitReview(job, reviewer, rating, comment)
            _uiState.update { it.copy(actionBannerMessage = "Thank you for rating your Madadgar!") }
        }
    }

    fun submitWorkerKyc(
        profile: UserProfile,
        govtIdType: GovtIdType,
        last4: String,
        docUri: String,
        selfieUri: String,
        skills: List<String>,
        areaLabel: String,
        lat: Double,
        lng: Double,
        radiusKm: Int,
        upiId: String,
        bankMasked: String
    ) {
        viewModelScope.launch {
            repository.registerOrUpdateWorkerKyc(
                profile = profile,
                govtIdType = govtIdType,
                govtIdLast4 = last4,
                govtIdDocUri = docUri,
                selfieUri = selfieUri,
                skills = skills,
                serviceAreaLabel = areaLabel,
                serviceLat = lat,
                serviceLng = lng,
                serviceRadiusKm = radiusKm,
                upiId = upiId,
                bankAccountMasked = bankMasked
            )
            _uiState.update { it.copy(actionBannerMessage = "KYC submitted for Admin approval") }
        }
    }

    fun sendOffer(
        job: ServiceJob,
        worker: WorkerProfile,
        amountRupees: Long,
        etaMinutes: Int,
        note: String
    ) {
        viewModelScope.launch {
            val result = repository.sendWorkerOffer(
                job = job,
                worker = worker,
                amountPaise = amountRupees * 100L,
                estimatedMinutes = etaMinutes,
                note = note
            )
            _uiState.update {
                it.copy(
                    actionBannerMessage = if (result.isSuccess) {
                        "Offer sent to ${job.customerName}"
                    } else {
                        result.exceptionOrNull()?.message ?: "Could not send offer"
                    }
                )
            }
        }
    }

    fun requestPayout(worker: WorkerProfile, amountRupees: Long, destinationType: String) {
        viewModelScope.launch {
            val result = repository.requestWorkerPayout(worker, amountRupees * 100L, destinationType)
            _uiState.update {
                it.copy(
                    actionBannerMessage = if (result.isSuccess) {
                        "Razorpay Route payout initiated"
                    } else {
                        result.exceptionOrNull()?.message ?: "Payout failed"
                    }
                )
            }
        }
    }

    fun sendChatMessage(job: ServiceJob, sender: UserProfile, body: String) {
        viewModelScope.launch {
            repository.sendChatMessage(job, sender, body)
        }
    }

    fun markNotificationsRead(userId: String) {
        viewModelScope.launch {
            repository.markNotificationsRead(userId)
        }
    }

    fun adminDecideWorkerKyc(workerId: String, approve: Boolean, reason: String?) {
        viewModelScope.launch {
            repository.adminDecideWorkerKyc(workerId, approve, reason)
            _uiState.update {
                it.copy(actionBannerMessage = if (approve) "Worker approved" else "Worker KYC rejected")
            }
        }
    }

    fun adminUpdateCommissionPercent(percent: Double) {
        viewModelScope.launch {
            repository.adminUpdateCommissionPercent(percent)
            _uiState.update { it.copy(actionBannerMessage = "Commission updated to $percent%") }
        }
    }

    fun adminResolveDispute(dispute: JobDispute, refundCustomer: Boolean, note: String) {
        viewModelScope.launch {
            val job = _uiState.value.jobs.firstOrNull { it.id == dispute.jobId }
            repository.adminResolveDispute(dispute, job, refundCustomer, note)
            _uiState.update {
                it.copy(
                    actionBannerMessage = if (refundCustomer) {
                        "Dispute resolved with customer refund"
                    } else {
                        "Dispute resolved & escrow released to worker"
                    }
                )
            }
        }
    }

    fun adminAddCategory(nameEn: String, nameHi: String, descEn: String, iconKey: String) {
        viewModelScope.launch {
            repository.adminAddCategory(nameEn, nameHi, descEn, iconKey)
            _uiState.update { it.copy(actionBannerMessage = "Category '$nameEn' added") }
        }
    }

    class Factory(private val repository: MarketplaceRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MarketplaceViewModel(repository) as T
        }
    }
}
