package com.example.presentation.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.example.domain.model.AdminRevenueSummary
import com.example.domain.model.AppLanguage
import com.example.domain.model.DisputeStatus
import com.example.domain.model.EscrowLedgerEntry
import com.example.domain.model.JobDispute
import com.example.domain.model.PlatformSettings
import com.example.domain.model.ServiceCategory
import com.example.domain.model.ServiceJob
import com.example.domain.model.VerificationStatus
import com.example.domain.model.WorkerProfile
import com.example.domain.service.EscrowCalculator
import kotlin.math.roundToInt

@Composable
fun AdminConsoleContent(
    language: AppLanguage,
    summary: AdminRevenueSummary,
    settings: PlatformSettings,
    workers: List<WorkerProfile>,
    disputes: List<JobDispute>,
    allJobs: List<ServiceJob>,
    categories: List<ServiceCategory>,
    ledgerEntries: List<EscrowLedgerEntry>,
    onUpdateCommission: (Double) -> Unit,
    onDecideWorkerKyc: (workerId: String, approve: Boolean, reason: String?) -> Unit,
    onResolveDispute: (JobDispute, refundCustomer: Boolean, note: String) -> Unit,
    onAddCategory: (nameEn: String, nameHi: String, descEn: String, iconKey: String) -> Unit,
    onOpenJobDetail: (ServiceJob) -> Unit
) {
    val isHi = language == AppLanguage.HI
    var adminTab by rememberSaveable { mutableIntStateOf(0) } // 0: Revenue & KYC, 1: Disputes & Jobs, 2: Categories & Ledger
    var commissionSlider by remember(settings.commissionRateBps) {
        mutableFloatStateOf(settings.commissionRateBps / 100f)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = adminTab == 0,
                    onClick = { adminTab = 0 },
                    label = { Text(if (isHi) "राजस्व व KYC" else "Revenue & KYC") }
                )
                FilterChip(
                    selected = adminTab == 1,
                    onClick = { adminTab = 1 },
                    label = { Text(if (isHi) "विवाद व काम" else "Disputes & Jobs") }
                )
                FilterChip(
                    selected = adminTab == 2,
                    onClick = { adminTab = 2 },
                    label = { Text(if (isHi) "श्रेणियाँ व लेज़र" else "Categories & Ledger") }
                )
            }
        }

        if (adminTab == 0) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        AdminMetricCard("GMV", EscrowCalculator.formatInrFromPaise(summary.totalGmvPaise), Modifier.weight(1f))
                        AdminMetricCard("Escrow Held", EscrowCalculator.formatInrFromPaise(summary.activeEscrowPaise), Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        AdminMetricCard("Commission", EscrowCalculator.formatInrFromPaise(summary.commissionEarnedPaise), Modifier.weight(1f))
                        AdminMetricCard("18% GST", EscrowCalculator.formatInrFromPaise(summary.gstCollectedPaise), Modifier.weight(1f))
                    }
                }
            }

            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Platform Commission: ${commissionSlider.roundToInt()}% (+18% GST on commission)",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Slider(
                            value = commissionSlider,
                            onValueChange = { commissionSlider = it },
                            valueRange = 5f..30f
                        )
                        Button(
                            onClick = { onUpdateCommission(commissionSlider.roundToInt().toDouble()) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Text(if (isHi) "कमीशन दर सेव करें" else "Update Commission %")
                        }
                    }
                }
            }

            val pendingWorkers = workers.filter { it.verificationStatus == VerificationStatus.PENDING }
            item {
                Text(
                    text = if (isHi) "लंबित KYC आवेदन (${pendingWorkers.size})" else "Pending Worker KYC Approvals (${pendingWorkers.size})",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            items(pendingWorkers, key = { it.id }) { worker ->
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth().testTag("admin_kyc_card_${worker.id}")
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${worker.fullName} • ${worker.city}", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${worker.govtIdType.labelEn} (•••• ${worker.govtIdLast4}) • Skills: ${worker.skills.joinToString()}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { onDecideWorkerKyc(worker.id, true, null) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("approve_worker_${worker.id}")
                            ) {
                                Text(if (isHi) "स्वीकृत करें" else "Approve")
                            }
                            OutlinedButton(
                                onClick = { onDecideWorkerKyc(worker.id, false, "Unclear ID document") },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Text(if (isHi) "अस्वीकार" else "Reject")
                            }
                        }
                    }
                }
            }
        }

        if (adminTab == 1) {
            val openDisputes = disputes.filter { it.status == DisputeStatus.OPEN || it.status == DisputeStatus.UNDER_REVIEW }
            item {
                Text("Open Disputes (${openDisputes.size})", style = MaterialTheme.typography.titleMedium)
            }
            items(openDisputes, key = { it.id }) { dispute ->
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(dispute.jobTitle, style = MaterialTheme.typography.titleMedium)
                        Text("Raised by ${dispute.raisedByName}: ${dispute.reason}", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { onResolveDispute(dispute, true, "Refunded to customer by Admin") },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Text("Refund Customer")
                            }
                            OutlinedButton(
                                onClick = { onResolveDispute(dispute, false, "Released to worker by Admin") },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Text("Release ₹")
                            }
                        }
                    }
                }
            }

            item {
                Text("All Marketplace Jobs (${allJobs.size})", style = MaterialTheme.typography.titleMedium)
            }
            items(allJobs, key = { it.id }) { job ->
                Surface(
                    onClick = { onOpenJobDetail(job) },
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(job.title, style = MaterialTheme.typography.titleSmall)
                            Text("${job.customerName} • ${job.addressText}", style = MaterialTheme.typography.bodySmall)
                        }
                        Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.primaryContainer) {
                            Text(
                                text = job.status.dbValue.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        if (adminTab == 2) {
            item {
                var newCatEn by remember { mutableStateOf("") }
                var newCatHi by remember { mutableStateOf("") }
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Add New Service Category (${categories.size} active)", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = newCatEn,
                            onValueChange = { newCatEn = it },
                            label = { Text("Category Name (English)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = newCatHi,
                            onValueChange = { newCatHi = it },
                            label = { Text("Category Name (Hindi)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                if (newCatEn.trim().length >= 3) {
                                    onAddCategory(newCatEn, newCatHi, "Verified doorstep specialists", "build")
                                    newCatEn = ""
                                    newCatHi = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Text("Add Category")
                        }
                    }
                }
            }

            item {
                Text("Immutable Escrow Ledger (${ledgerEntries.size})", style = MaterialTheme.typography.titleMedium)
            }
            items(ledgerEntries, key = { it.id }) { entry ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.entryType.dbValue.uppercase(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Text(entry.note, style = MaterialTheme.typography.bodySmall)
                        }
                        Text(EscrowCalculator.formatInrFromPaise(entry.amountPaise), style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminMetricCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
    }
}
