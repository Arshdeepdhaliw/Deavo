package com.example.presentation.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppLanguage
import com.example.domain.model.EscrowPayment
import com.example.domain.model.JobOffer
import com.example.domain.model.JobReview
import com.example.domain.model.JobStatus
import com.example.domain.model.OfferStatus
import com.example.domain.model.PaymentMode
import com.example.domain.model.PlatformSettings
import com.example.domain.model.ServiceJob
import com.example.domain.model.UserProfile
import com.example.domain.model.WorkerProfile
import com.example.domain.service.EscrowCalculator

@Composable
fun JobDetailAndOffersScreen(
    language: AppLanguage,
    job: ServiceJob,
    offers: List<JobOffer>,
    payment: EscrowPayment?,
    existingReview: JobReview?,
    hiredWorker: WorkerProfile?,
    currentUser: UserProfile,
    platformSettings: PlatformSettings,
    onBack: () -> Unit,
    onOpenChat: (ServiceJob) -> Unit,
    onHireAndPay: (JobOffer, PaymentMode) -> Unit,
    onMarkWorkerDone: () -> Unit,
    onConfirmCompletion: () -> Unit,
    onCancelJob: () -> Unit,
    onRaiseDispute: (String) -> Unit,
    onSubmitReview: (Int, String) -> Unit
) {
    BackHandler(onBack = onBack)

    var checkoutOffer by remember { mutableStateOf<JobOffer?>(null) }
    var showDisputeDialog by remember { mutableStateOf(false) }
    var showReviewDialog by remember { mutableStateOf(false) }
    val isHi = language == AppLanguage.HI
    val isCustomer = currentUser.id == job.customerId
    val isHiredWorker = currentUser.id == job.hiredWorkerId
    val isHiredOrLater = job.status in setOf(JobStatus.HIRED, JobStatus.WORKER_DONE, JobStatus.COMPLETED, JobStatus.DISPUTED)

    checkoutOffer?.let { selectedOffer ->
        EscrowCheckoutDialog(
            isHi = isHi,
            offer = selectedOffer,
            settings = platformSettings,
            onDismiss = { checkoutOffer = null },
            onConfirmPay = { mode ->
                checkoutOffer = null
                onHireAndPay(selectedOffer, mode)
            }
        )
    }

    if (showDisputeDialog) {
        var disputeReason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showDisputeDialog = false },
            title = { Text(if (isHi) "विवाद दर्ज करें" else "Raise a Dispute") },
            text = {
                OutlinedTextField(
                    value = disputeReason,
                    onValueChange = { disputeReason = it },
                    label = { Text(if (isHi) "समस्या का कारण" else "Describe the issue") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (disputeReason.trim().length >= 10) {
                            showDisputeDialog = false
                            onRaiseDispute(disputeReason)
                        }
                    }
                ) {
                    Text(if (isHi) "सबमिट करें" else "Submit Dispute")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDisputeDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showReviewDialog) {
        var rating by remember { mutableIntStateOf(5) }
        var comment by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReviewDialog = false },
            title = { Text(if (isHi) "मददगार को रेटिंग दें" else "Rate & Review Helper") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1..5).forEach { star ->
                            IconButton(onClick = { rating = star }) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = "$star stars",
                                    tint = if (star <= rating) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it },
                        label = { Text(if (isHi) "आपका अनुभव" else "Share your feedback") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    showReviewDialog = false
                    onSubmitReview(rating, comment)
                }) {
                    Text(if (isHi) "समीक्षा भेजें" else "Submit Review")
                }
            },
            dismissButton = {
                TextButton(onClick = { showReviewDialog = false }) { Text("Cancel") }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 660.dp)
                .fillMaxSize()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("job_detail_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Text(
                        text = job.title,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = { onOpenChat(job) },
                    modifier = Modifier.testTag("open_job_chat_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isHi) "चैट" else "Chat")
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Status & Lifecycle Card
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = job.status.dbValue.uppercase(),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Text(
                                    text = job.preferredTimeSlot,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Text(text = job.description, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = "Address: ${job.addressText}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            // Phone privacy rule: hidden until job is hired
                            HorizontalDivider()
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (isHiredOrLater) Icons.Rounded.Call else Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = if (isHiredOrLater) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isHiredOrLater) {
                                        val phone = if (isCustomer) hiredWorker?.phoneE164 ?: "+91 98450 11223" else job.customerPhoneE164
                                        if (isHi) "संपर्क फ़ोन अनलॉक: $phone" else "Unlocked Contact: $phone"
                                    } else {
                                        if (isHi) "हायर होने तक फ़ोन नंबर सुरक्षित व छिपा है" else "Phone numbers hidden until job is hired"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                // Escrow Breakdown Card when payment exists
                if (payment != null) {
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Payments, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "${payment.paymentMode.labelEn} • ${payment.status.dbValue.uppercase()}",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                }
                                Text(
                                    text = "Total: ${EscrowCalculator.formatInrFromPaise(payment.grossAmountPaise)} • Platform (${payment.commissionRateBps / 100}% + 18% GST): ${EscrowCalculator.formatInrFromPaise(payment.commissionPaise + payment.gstOnCommissionPaise)} • Worker Net: ${EscrowCalculator.formatInrFromPaise(payment.workerNetPaise)}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                if (job.status == JobStatus.WORKER_DONE) {
                                    Text(
                                        text = if (isHi) "कोई विवाद न होने पर ${platformSettings.autoReleaseHours} घंटे में भुगतान स्वतः जारी होगा।" else "Auto-releases in ${platformSettings.autoReleaseHours}h if no dispute is raised.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                            }
                        }
                    }
                }

                // Lifecycle Action Buttons
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (isHiredWorker && job.status == JobStatus.HIRED) {
                            Button(
                                onClick = onMarkWorkerDone,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .testTag("worker_mark_done_button")
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (isHi) "काम पूरा हुआ चिह्नित करें" else "Mark Job Done")
                            }
                        }

                        if (isCustomer && job.status == JobStatus.WORKER_DONE) {
                            Button(
                                onClick = onConfirmCompletion,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .testTag("customer_confirm_release_button")
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (isHi) "पुष्टि करें और ₹ जारी करें" else "Confirm Work & Release Payment")
                            }
                        }

                        if (isCustomer && job.status == JobStatus.COMPLETED && existingReview == null) {
                            Button(
                                onClick = { showReviewDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .testTag("rate_worker_button")
                            ) {
                                Icon(Icons.Rounded.Star, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (isHi) "मददगार को रेटिंग दें" else "Rate & Review Helper")
                            }
                        }

                        if (job.status in setOf(JobStatus.HIRED, JobStatus.WORKER_DONE)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { showDisputeDialog = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("raise_dispute_button")
                                ) {
                                    Icon(Icons.Rounded.ReportProblem, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isHi) "विवाद" else "Dispute")
                                }
                                if (isCustomer) {
                                    OutlinedButton(
                                        onClick = onCancelJob,
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("cancel_job_button")
                                    ) {
                                        Text(if (isHi) "रद्द करें" else "Cancel & Refund")
                                    }
                                }
                            }
                        }
                    }
                }

                // Offers Comparison List
                item {
                    Text(
                        text = if (isHi) "मददगारों के ऑफ़र (${offers.size})" else "Verified Helper Offers (${offers.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                items(offers, key = { it.id }) { offer ->
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (offer.status == OfferStatus.ACCEPTED) 2.dp else 1.dp,
                            color = if (offer.status == OfferStatus.ACCEPTED) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("offer_card_${offer.id}")
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(offer.workerName, style = MaterialTheme.typography.titleMedium)
                                    if (offer.isWorkerVerified) {
                                        Icon(
                                            Icons.Rounded.Verified,
                                            contentDescription = "Verified",
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = EscrowCalculator.formatInrFromPaise(offer.amountPaise),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Text(
                                text = "★ ${"%.1f".format(offer.workerRating)} (${offer.workerCompletedJobs} jobs) • ETA ${offer.estimatedDurationMins} mins",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (offer.note.isNotBlank()) {
                                Text(offer.note, style = MaterialTheme.typography.bodySmall)
                            }

                            if (isCustomer && job.status == JobStatus.OPEN && offer.status == OfferStatus.PENDING) {
                                Button(
                                    onClick = { checkoutOffer = offer },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("hire_offer_${offer.id}")
                                ) {
                                    Text(if (isHi) "चुनें और भुगतान करें" else "Hire & Pay Inside App")
                                }
                            } else if (offer.status == OfferStatus.ACCEPTED) {
                                Text(
                                    text = if (isHi) "चयनित मददगार ✓" else "Hired Partner ✓",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EscrowCheckoutDialog(
    isHi: Boolean,
    offer: JobOffer,
    settings: PlatformSettings,
    onDismiss: () -> Unit,
    onConfirmPay: (PaymentMode) -> Unit
) {
    var selectedMode by remember { mutableStateOf(PaymentMode.RAZORPAY_ESCROW) }
    val split = EscrowCalculator.calculateSplit(
        grossAmountPaise = offer.amountPaise,
        commissionRateBps = settings.commissionRateBps,
        gstOnCommissionBps = settings.gstOnCommissionBps
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isHi) "एस्क्रो चेकआउट (${offer.workerName})" else "Escrow Checkout (${offer.workerName})") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isHi) {
                        "कुल राशि: ${EscrowCalculator.formatInrFromPaise(split.grossAmountPaise)}\nकाम पूरा होने की पुष्टि तक पैसा सुरक्षित एस्क्रो में रहेगा।"
                    } else {
                        "Total Payable: ${EscrowCalculator.formatInrFromPaise(split.grossAmountPaise)}\nFunds are held in Madadgar Escrow until you confirm job completion."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                PaymentMode.entries.forEach { mode ->
                    Surface(
                        onClick = { selectedMode = mode },
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(
                            width = if (selectedMode == mode) 1.5.dp else 1.dp,
                            color = if (selectedMode == mode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = selectedMode == mode, onClick = { selectedMode = mode })
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isHi) mode.labelHi else mode.labelEn, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmPay(selectedMode) },
                modifier = Modifier.testTag("confirm_escrow_pay_button")
            ) {
                Text(
                    if (selectedMode == PaymentMode.RAZORPAY_ESCROW) {
                        if (isHi) "UPI/कार्ड से भुगतान करें" else "Pay via Razorpay Escrow"
                    } else {
                        if (isHi) "कैश ऑन जॉब चुनें" else "Confirm Cash on Job"
                    }
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (isHi) "रद्द करें" else "Cancel") }
        }
    )
}
