package com.example.presentation.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppLanguage
import com.example.domain.model.GovtIdType
import com.example.domain.model.JobOffer
import com.example.domain.model.JobReview
import com.example.domain.model.JobStatus
import com.example.domain.model.ServiceCategory
import com.example.domain.model.ServiceJob
import com.example.domain.model.UserProfile
import com.example.domain.model.VerificationStatus
import com.example.domain.model.WorkerPayout
import com.example.domain.model.WorkerProfile
import com.example.domain.service.EscrowCalculator
import com.example.domain.service.GeoDistanceCalculator
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkerWorkspaceContent(
    language: AppLanguage,
    currentUser: UserProfile,
    workerProfile: WorkerProfile?,
    categories: List<ServiceCategory>,
    allJobs: List<ServiceJob>,
    allOffers: List<JobOffer>,
    workerReviews: List<JobReview>,
    workerPayouts: List<WorkerPayout>,
    onSubmitKyc: (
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
    ) -> Unit,
    onSendOffer: (ServiceJob, WorkerProfile, Long, Int, String) -> Unit,
    onOpenJobDetail: (ServiceJob) -> Unit,
    onRequestPayout: (WorkerProfile, Long, String) -> Unit
) {
    val isHi = language == AppLanguage.HI
    var workerSubTab by rememberSaveable { mutableIntStateOf(0) } // 0: Feed, 1: Active, 2: Wallet & KYC
    var offerTargetJob by remember { mutableStateOf<ServiceJob?>(null) }
    var showWithdrawDialog by remember { mutableStateOf(false) }

    offerTargetJob?.let { targetJob ->
        if (workerProfile != null) {
            SendOfferDialog(
                isHi = isHi,
                job = targetJob,
                onDismiss = { offerTargetJob = null },
                onSubmit = { rupees, mins, note ->
                    offerTargetJob = null
                    onSendOffer(targetJob, workerProfile, rupees, mins, note)
                }
            )
        }
    }

    if (showWithdrawDialog && workerProfile != null) {
        WithdrawPayoutDialog(
            isHi = isHi,
            worker = workerProfile,
            onDismiss = { showWithdrawDialog = false },
            onWithdraw = { rupees, destType ->
                showWithdrawDialog = false
                onRequestPayout(workerProfile, rupees, destType)
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Sub-navigation chips
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = workerSubTab == 0,
                    onClick = { workerSubTab = 0 },
                    label = { Text(if (isHi) "नज़दीकी काम" else "Job Feed") }
                )
                FilterChip(
                    selected = workerSubTab == 1,
                    onClick = { workerSubTab = 1 },
                    label = { Text(if (isHi) "मेरे काम" else "My Jobs") }
                )
                FilterChip(
                    selected = workerSubTab == 2,
                    onClick = { workerSubTab = 2 },
                    label = { Text(if (isHi) "वॉलेट व KYC" else "Wallet & KYC") }
                )
            }
        }

        // KYC Status Banner
        item {
            WorkerKycStatusBanner(isHi = isHi, workerProfile = workerProfile)
        }

        if (workerProfile == null || workerProfile.verificationStatus == VerificationStatus.REJECTED || workerSubTab == 2) {
            if (workerProfile == null || workerProfile.verificationStatus == VerificationStatus.REJECTED) {
                item {
                    WorkerKycFormCard(
                        isHi = isHi,
                        currentUser = currentUser,
                        categories = categories,
                        onSubmitKyc = onSubmitKyc
                    )
                }
            }
        }

        if (workerSubTab == 0 && workerProfile != null) {
            val nearbyMatchingJobs = allJobs.filter { job ->
                val skillMatch = workerProfile.skills.isEmpty() || workerProfile.skills.contains(job.categorySlug)
                val distKm = GeoDistanceCalculator.haversineKm(
                    workerProfile.serviceLat,
                    workerProfile.serviceLng,
                    job.lat,
                    job.lng
                )
                job.status == JobStatus.OPEN &&
                    job.customerId != currentUser.id &&
                    skillMatch &&
                    distKm <= workerProfile.serviceRadiusKm.coerceAtLeast(25)
            }

            if (nearbyMatchingJobs.isEmpty()) {
                item {
                    Text(
                        text = if (isHi) "आपके कौशल और क्षेत्र में अभी कोई नया काम नहीं है।" else "No open jobs matching your skills and radius right now.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(nearbyMatchingJobs, key = { it.id }) { job ->
                    val distKm = GeoDistanceCalculator.haversineKm(
                        workerProfile.serviceLat,
                        workerProfile.serviceLng,
                        job.lat,
                        job.lng
                    )
                    val alreadyOffered = allOffers.any { it.jobId == job.id && it.workerId == workerProfile.id }
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(job.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                Text(
                                    text = "${"%.1f".format(distKm)} km",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(job.description, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                            Text(
                                text = "${job.addressText} • ${job.preferredTimeSlot}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = { offerTargetJob = job },
                                enabled = workerProfile.verificationStatus == VerificationStatus.APPROVED && !alreadyOffered,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("send_offer_${job.id}")
                            ) {
                                Text(
                                    when {
                                        alreadyOffered -> if (isHi) "ऑफ़र भेजा जा चुका है" else "Offer Sent"
                                        workerProfile.verificationStatus != VerificationStatus.APPROVED ->
                                            if (isHi) "ऑफ़र भेजने के लिए KYC स्वीकृति आवश्यक" else "Admin KYC Approval Required to Bid"
                                        else -> if (isHi) "₹ ऑफ़र भेजें" else "Send Price Offer (₹)"
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (workerSubTab == 1 && workerProfile != null) {
            val myAssignedJobs = allJobs.filter { it.hiredWorkerId == workerProfile.id }
            if (myAssignedJobs.isEmpty()) {
                item {
                    Text(
                        text = if (isHi) "अभी कोई सक्रिय या पूरा किया गया काम नहीं है।" else "No hired or completed jobs yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(myAssignedJobs, key = { it.id }) { job ->
                    Surface(
                        onClick = { onOpenJobDetail(job) },
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(job.title, style = MaterialTheme.typography.titleMedium)
                                Text(job.status.dbValue.uppercase(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                            Text(
                                text = "${job.customerName} • ${job.agreedAmountPaise?.let { EscrowCalculator.formatInrFromPaise(it) } ?: ""}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }

        if (workerSubTab == 2 && workerProfile != null) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (isHi) "कमाई वॉलेट" else "Earnings Wallet", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = EscrowCalculator.formatInrFromPaise(workerProfile.walletBalancePaise),
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = "UPI: ${workerProfile.upiId.ifBlank { "Not set" }} • Bank: ${workerProfile.bankAccountMasked.ifBlank { "Not set" }}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "★ ${"%.1f".format(workerProfile.avgRating)} (${workerProfile.totalReviews} reviews) • ${workerProfile.completedJobsCount} completed jobs",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Button(
                            onClick = { showWithdrawDialog = true },
                            enabled = workerProfile.walletBalancePaise >= 10_000L,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("withdraw_payout_button")
                        ) {
                            Text(if (isHi) "बैंक / UPI में निकालें" else "Withdraw to Bank / UPI")
                        }
                    }
                }
            }

            if (workerPayouts.isNotEmpty()) {
                item {
                    Text(if (isHi) "भुगतान इतिहास" else "Payout History", style = MaterialTheme.typography.titleMedium)
                }
                items(workerPayouts, key = { it.id }) { payout ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(EscrowCalculator.formatInrFromPaise(payout.amountPaise), style = MaterialTheme.typography.titleSmall)
                                Text("${payout.destinationType.uppercase()} • ${payout.destinationMasked}", style = MaterialTheme.typography.bodySmall)
                            }
                            Text(payout.status.dbValue.uppercase(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary)
                        }
                    }
                }
            }

            if (workerReviews.isNotEmpty()) {
                item {
                    Text(if (isHi) "ग्राहक समीक्षाएं" else "Customer Reviews", style = MaterialTheme.typography.titleMedium)
                }
                items(workerReviews, key = { it.id }) { review ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Star, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("${review.rating}/5 • ${review.reviewerName}", style = MaterialTheme.typography.titleSmall)
                            }
                            if (review.comment.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(review.comment, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkerKycStatusBanner(isHi: Boolean, workerProfile: WorkerProfile?) {
    val (bg, icon, title, subtitle) = when (workerProfile?.verificationStatus) {
        VerificationStatus.APPROVED -> listOf(
            MaterialTheme.colorScheme.tertiaryContainer,
            Icons.Rounded.Verified,
            if (isHi) "सत्यापित मददगार ✓" else "ID-Verified Partner ✓",
            "${workerProfile.govtIdType.labelEn} (•••• ${workerProfile.govtIdLast4}) • ${workerProfile.serviceRadiusKm} km radius"
        )
        VerificationStatus.PENDING -> listOf(
            MaterialTheme.colorScheme.secondaryContainer,
            Icons.Rounded.HourglassTop,
            if (isHi) "एडमिन KYC सत्यापन लंबित" else "KYC Pending Admin Approval",
            if (isHi) "स्वीकृति मिलने तक आप ऑफ़र नहीं भेज सकते। एडमिन टैब से अनुमोदन का परीक्षण करें।" else "Only ID-verified workers can bid. Switch to Admin mode to test approving your KYC."
        )
        else -> listOf(
            MaterialTheme.colorScheme.primaryContainer,
            Icons.Rounded.Badge,
            if (isHi) "मददगार KYC पंजीकरण पूरा करें" else "Complete Worker KYC Verification",
            workerProfile?.rejectionReason ?: if (isHi) "आधार / पैन / डीएल और सेल्फ़ी अपलोड करें।" else "Upload Aadhaar, PAN, or Driving Licence + Selfie to start earning."
        )
    }

    @Suppress("UNCHECKED_CAST")
    Surface(
        shape = MaterialTheme.shapes.large,
        color = bg as androidx.compose.ui.graphics.Color,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
            Icon(icon as androidx.compose.ui.graphics.vector.ImageVector, contentDescription = null)
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(title as String, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(2.dp))
                Text(subtitle as String, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorkerKycFormCard(
    isHi: Boolean,
    currentUser: UserProfile,
    categories: List<ServiceCategory>,
    onSubmitKyc: (GovtIdType, String, String, String, List<String>, String, Double, Double, Int, String, String) -> Unit
) {
    var idType by rememberSaveable { mutableStateOf(GovtIdType.AADHAAR) }
    var last4 by rememberSaveable { mutableStateOf("") }
    var docUri by rememberSaveable { mutableStateOf("") }
    var selfieUri by rememberSaveable { mutableStateOf("") }
    var selectedSkills by rememberSaveable { mutableStateOf(setOf("ac-repair", "electrician")) }
    var areaLabel by rememberSaveable { mutableStateOf(currentUser.city.ifBlank { "Bengaluru" }) }
    var radiusKm by rememberSaveable { mutableFloatStateOf(15f) }
    var upiId by rememberSaveable { mutableStateOf("") }
    var bankMasked by rememberSaveable { mutableStateOf("") }
    var errorMsg by rememberSaveable { mutableStateOf<String?>(null) }

    val idPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) docUri = uri.toString()
    }
    val selfiePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) selfieUri = uri.toString()
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(if (isHi) "सरकारी पहचान और कौशल" else "Govt ID & Service Area", style = MaterialTheme.typography.titleMedium)

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GovtIdType.entries.forEach { type ->
                    FilterChip(
                        selected = idType == type,
                        onClick = { idType = type },
                        label = { Text(if (isHi) type.labelHi else type.labelEn) }
                    )
                }
            }

            OutlinedTextField(
                value = last4,
                onValueChange = { last4 = it.filter { c -> c.isLetterOrDigit() }.take(4).uppercase() },
                label = { Text(if (isHi) "आईडी के अंतिम 4 अक्षर/अंक" else "ID Last 4 Characters") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("worker_id_last4_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { idPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(if (docUri.isNotBlank()) Icons.Rounded.CheckCircle else Icons.Rounded.Badge, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (docUri.isNotBlank()) "ID Selected ✓" else "Upload Govt ID")
                }
                OutlinedButton(
                    onClick = { selfiePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(if (selfieUri.isNotBlank()) Icons.Rounded.CheckCircle else Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (selfieUri.isNotBlank()) "Selfie ✓" else "Upload Selfie")
                }
            }

            Text(if (isHi) "आपके कौशल" else "Select Your Skills", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                categories.forEach { cat ->
                    val chosen = selectedSkills.contains(cat.slug)
                    FilterChip(
                        selected = chosen,
                        onClick = {
                            selectedSkills = if (chosen) selectedSkills - cat.slug else selectedSkills + cat.slug
                        },
                        label = { Text(cat.localizedName(if (isHi) AppLanguage.HI else AppLanguage.EN)) }
                    )
                }
            }

            OutlinedTextField(
                value = areaLabel,
                onValueChange = { areaLabel = it },
                label = { Text(if (isHi) "सेवा क्षेत्र" else "Service Locality") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = if (isHi) "सेवा दायरा: ${radiusKm.roundToInt()} किमी" else "Service Radius: ${radiusKm.roundToInt()} km",
                style = MaterialTheme.typography.labelLarge
            )
            Slider(value = radiusKm, onValueChange = { radiusKm = it }, valueRange = 3f..40f)

            OutlinedTextField(
                value = upiId,
                onValueChange = { upiId = it },
                label = { Text("UPI ID (for Payouts)") },
                placeholder = { Text("name@okicici") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = bankMasked,
                onValueChange = { bankMasked = it },
                label = { Text("Bank Account / IFSC Summary") },
                placeholder = { Text("SBI •••• 1234") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (!errorMsg.isNullOrBlank()) {
                Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    when {
                        last4.length != 4 -> errorMsg = "Enter the last 4 characters of your Govt ID"
                        selectedSkills.isEmpty() -> errorMsg = "Select at least one service skill"
                        upiId.isBlank() && bankMasked.isBlank() -> errorMsg = "Enter a UPI ID or bank account for payouts"
                        else -> onSubmitKyc(
                            idType,
                            last4,
                            docUri.ifBlank { "uploaded_govt_id" },
                            selfieUri.ifBlank { "uploaded_selfie" },
                            selectedSkills.toList(),
                            areaLabel,
                            12.9716,
                            77.5946,
                            radiusKm.roundToInt(),
                            upiId,
                            bankMasked
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("submit_worker_kyc_button")
            ) {
                Text(if (isHi) "सत्यापन के लिए सबमिट करें" else "Submit KYC for Admin Approval")
            }
        }
    }
}

@Composable
private fun SendOfferDialog(
    isHi: Boolean,
    job: ServiceJob,
    onDismiss: () -> Unit,
    onSubmit: (Long, Int, String) -> Unit
) {
    var priceRupees by remember { mutableStateOf("650") }
    var etaMins by remember { mutableStateOf("45") }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isHi) "ऑफ़र भेजें (${job.title})" else "Send Quote (${job.title})") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = priceRupees,
                    onValueChange = { priceRupees = it.filter { c -> c.isDigit() } },
                    label = { Text("Quote Amount (₹ INR)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                OutlinedTextField(
                    value = etaMins,
                    onValueChange = { etaMins = it.filter { c -> c.isDigit() } },
                    label = { Text("Estimated Duration (mins)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note to Customer") },
                    minLines = 2
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = priceRupees.toLongOrNull() ?: 0L
                    val mins = etaMins.toIntOrNull() ?: 45
                    if (amt > 0) onSubmit(amt, mins.coerceIn(15, 1440), note)
                },
                modifier = Modifier.testTag("confirm_send_offer_button")
            ) {
                Text(if (isHi) "ऑफ़र भेजें" else "Send Offer")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun WithdrawPayoutDialog(
    isHi: Boolean,
    worker: WorkerProfile,
    onDismiss: () -> Unit,
    onWithdraw: (Long, String) -> Unit
) {
    val maxRupees = worker.walletBalancePaise / 100L
    var amountRupees by remember { mutableStateOf(maxRupees.toString()) }
    var destType by remember { mutableStateOf(if (worker.upiId.isNotBlank()) "upi" else "bank") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isHi) "वॉलेट से निकासी" else "Withdraw via Razorpay Route") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Available: ${EscrowCalculator.formatInrFromPaise(worker.walletBalancePaise)}")
                OutlinedTextField(
                    value = amountRupees,
                    onValueChange = { amountRupees = it.filter { c -> c.isDigit() } },
                    label = { Text("Amount (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = destType == "upi",
                        onClick = { destType = "upi" },
                        label = { Text("UPI") }
                    )
                    FilterChip(
                        selected = destType == "bank",
                        onClick = { destType = "bank" },
                        label = { Text("Bank IMPS") }
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val amt = amountRupees.toLongOrNull() ?: 0L
                if (amt in 1..maxRupees) onWithdraw(amt, destType)
            }) {
                Text(if (isHi) "निकासी करें" else "Withdraw")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
