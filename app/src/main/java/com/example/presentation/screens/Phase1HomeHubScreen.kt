package com.example.presentation.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.AppLanguage
import com.example.domain.model.GovtIdType
import com.example.domain.model.JobDispute
import com.example.domain.model.JobOffer
import com.example.domain.model.JobStatus
import com.example.domain.model.SchemaTableSpec
import com.example.domain.model.ServiceCategory
import com.example.domain.model.ServiceJob
import com.example.domain.model.UserProfile
import com.example.domain.model.UserRole
import com.example.domain.model.WorkerProfile
import com.example.domain.service.EscrowCalculator
import com.example.domain.validation.InputValidators
import com.example.presentation.components.EnvironmentStatusBanner
import com.example.presentation.components.LanguageTogglePill
import com.example.presentation.components.PrivacyPolicyDialog
import com.example.presentation.components.categoryIconFor
import com.example.presentation.state.MarketplaceUiState
import com.example.presentation.strings.AppStrings

@Composable
fun Phase1HomeHubScreen(
    language: AppLanguage,
    strings: AppStrings,
    profile: UserProfile,
    categories: List<ServiceCategory>,
    schemaTables: List<SchemaTableSpec>,
    marketplaceState: MarketplaceUiState,
    darkModeOverride: Boolean?,
    isLiveSupabase: Boolean,
    isSandboxSession: Boolean,
    onToggleLanguage: () -> Unit,
    onSetDarkModeOverride: (Boolean?) -> Unit,
    onSwitchWorkspaceRole: (UserRole) -> Unit,
    onOpenPostJob: (categoryId: String?) -> Unit,
    onOpenJobDetail: (ServiceJob) -> Unit,
    onOpenNotifications: () -> Unit,
    onSubmitWorkerKyc: (GovtIdType, String, String, String, List<String>, String, Double, Double, Int, String, String) -> Unit,
    onSendWorkerOffer: (ServiceJob, WorkerProfile, Long, Int, String) -> Unit,
    onRequestWorkerPayout: (WorkerProfile, Long, String) -> Unit,
    onAdminUpdateCommission: (Double) -> Unit,
    onAdminDecideKyc: (String, Boolean, String?) -> Unit,
    onAdminResolveDispute: (JobDispute, Boolean, String) -> Unit,
    onAdminAddCategory: (String, String, String, String) -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val isHi = language == AppLanguage.HI
    val activeRole = marketplaceState.activeWorkspaceRole

    if (selectedTab != 0) {
        BackHandler { selectedTab = 0 }
    }

    if (showPrivacyDialog) {
        PrivacyPolicyDialog(
            strings = strings,
            onDismiss = { showPrivacyDialog = false }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(strings.deleteConfirmTitle) },
            text = { Text(strings.deleteConfirmBody) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAccount()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_dpdp_delete_button")
                ) {
                    Text(strings.confirmDelete)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (selectedTab == 0 && activeRole == UserRole.CUSTOMER) {
                ExtendedFloatingActionButton(
                    onClick = { onOpenPostJob(null) },
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text(if (isHi) "काम पोस्ट करें" else "Post Problem") },
                    modifier = Modifier.testTag("fab_post_job")
                )
            }
        },
        bottomBar = {
            NavigationBar(windowInsets = WindowInsets.navigationBars) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = {
                        Icon(
                            imageVector = if (selectedTab == 0) Icons.Rounded.Home else Icons.Outlined.Home,
                            contentDescription = strings.navHome
                        )
                    },
                    label = { Text(strings.navHome) },
                    modifier = Modifier.testTag("nav_home_tab")
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = {
                        Icon(
                            imageVector = if (selectedTab == 1) Icons.Rounded.Work else Icons.Outlined.WorkOutline,
                            contentDescription = "Jobs"
                        )
                    },
                    label = { Text(if (isHi) "मेरे काम" else "Jobs") },
                    modifier = Modifier.testTag("nav_jobs_tab")
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = {
                        Icon(
                            imageVector = if (selectedTab == 2) Icons.Rounded.Storage else Icons.Outlined.Storage,
                            contentDescription = strings.navSchema
                        )
                    },
                    label = { Text(strings.navSchema) },
                    modifier = Modifier.testTag("nav_schema_tab")
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = {
                        Icon(
                            imageVector = if (selectedTab == 3) Icons.Rounded.Person else Icons.Outlined.Person,
                            contentDescription = strings.navAccount
                        )
                    },
                    label = { Text(strings.navAccount) },
                    modifier = Modifier.testTag("nav_account_tab")
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .windowInsetsPadding(WindowInsets.statusBars),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 700.dp)
                    .fillMaxSize()
            ) {
                // Persistent Workspace Top Bar (Role Switcher + Notifications + EN/HI)
                if (selectedTab == 0) {
                    WorkspaceTopBar(
                        language = language,
                        strings = strings,
                        profile = profile,
                        activeRole = activeRole,
                        unreadCount = marketplaceState.unreadNotificationCount,
                        onSwitchRole = onSwitchWorkspaceRole,
                        onOpenNotifications = onOpenNotifications,
                        onToggleLanguage = onToggleLanguage
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when (selectedTab) {
                        0 -> when (activeRole) {
                            UserRole.CUSTOMER -> CustomerHomeTabContent(
                                language = language,
                                strings = strings,
                                profile = profile,
                                categories = categories,
                                customerJobs = marketplaceState.jobs.filter { it.customerId == profile.id },
                                allOffers = marketplaceState.offers,
                                isLiveSupabase = isLiveSupabase,
                                isSandboxSession = isSandboxSession,
                                onCategoryClick = { cat -> onOpenPostJob(cat.id) },
                                onOpenJobDetail = onOpenJobDetail
                            )
                            UserRole.WORKER -> WorkerWorkspaceContent(
                                language = language,
                                currentUser = profile,
                                workerProfile = marketplaceState.workers.firstOrNull { it.id == profile.id },
                                categories = categories,
                                allJobs = marketplaceState.jobs,
                                allOffers = marketplaceState.offers,
                                workerReviews = marketplaceState.reviews.filter { it.workerId == profile.id },
                                workerPayouts = marketplaceState.payouts.filter { it.workerId == profile.id },
                                onSubmitKyc = onSubmitWorkerKyc,
                                onSendOffer = onSendWorkerOffer,
                                onOpenJobDetail = onOpenJobDetail,
                                onRequestPayout = onRequestWorkerPayout
                            )
                            UserRole.ADMIN -> AdminConsoleContent(
                                language = language,
                                summary = marketplaceState.adminSummary,
                                settings = marketplaceState.platformSettings,
                                workers = marketplaceState.workers,
                                disputes = marketplaceState.disputes,
                                allJobs = marketplaceState.jobs,
                                categories = categories,
                                ledgerEntries = marketplaceState.ledgerEntries,
                                onUpdateCommission = onAdminUpdateCommission,
                                onDecideWorkerKyc = onAdminDecideKyc,
                                onResolveDispute = onAdminResolveDispute,
                                onAddCategory = onAdminAddCategory,
                                onOpenJobDetail = onOpenJobDetail
                            )
                        }
                        1 -> JobHistoryTabContent(
                            language = language,
                            profile = profile,
                            allJobs = marketplaceState.jobs,
                            allOffers = marketplaceState.offers,
                            onOpenJobDetail = onOpenJobDetail
                        )
                        2 -> SchemaRlsTabContent(
                            language = language,
                            strings = strings,
                            schemaTables = schemaTables,
                            onToggleLanguage = onToggleLanguage
                        )
                        else -> AccountDpdpTabContent(
                            language = language,
                            strings = strings,
                            profile = profile,
                            darkModeOverride = darkModeOverride,
                            onToggleLanguage = onToggleLanguage,
                            onSetDarkModeOverride = onSetDarkModeOverride,
                            onOpenPrivacyPolicy = { showPrivacyDialog = true },
                            onSignOut = onSignOut,
                            onRequestDeleteAccount = { showDeleteConfirm = true }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkspaceTopBar(
    language: AppLanguage,
    strings: AppStrings,
    profile: UserProfile,
    activeRole: UserRole,
    unreadCount: Int,
    onSwitchRole: (UserRole) -> Unit,
    onOpenNotifications: () -> Unit,
    onToggleLanguage: () -> Unit
) {
    val isHi = language == AppLanguage.HI
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.welcomeBack(profile.fullName.ifBlank { strings.appName }),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = profile.city.ifBlank { "India" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onOpenNotifications,
                    modifier = Modifier.testTag("notifications_bell_button")
                ) {
                    BadgedBox(
                        badge = {
                            if (unreadCount > 0) {
                                Badge { Text(unreadCount.toString()) }
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.Notifications, contentDescription = "Notifications")
                    }
                }
                LanguageTogglePill(
                    currentLanguage = language,
                    onToggle = onToggleLanguage
                )
            }
        }

        // Workspace Role Switcher for seamless Customer / Worker / Admin flows
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = activeRole == UserRole.CUSTOMER,
                onClick = { onSwitchRole(UserRole.CUSTOMER) },
                label = { Text(if (isHi) "ग्राहक" else "Customer") },
                modifier = Modifier.testTag("switch_role_customer")
            )
            FilterChip(
                selected = activeRole == UserRole.WORKER,
                onClick = { onSwitchRole(UserRole.WORKER) },
                label = { Text(if (isHi) "मददगार" else "Worker") },
                modifier = Modifier.testTag("switch_role_worker")
            )
            FilterChip(
                selected = activeRole == UserRole.ADMIN,
                onClick = { onSwitchRole(UserRole.ADMIN) },
                label = { Text(if (isHi) "एडमिन" else "Admin") },
                modifier = Modifier.testTag("switch_role_admin")
            )
        }
    }
}

@Composable
private fun CustomerHomeTabContent(
    language: AppLanguage,
    strings: AppStrings,
    profile: UserProfile,
    categories: List<ServiceCategory>,
    customerJobs: List<ServiceJob>,
    allOffers: List<JobOffer>,
    isLiveSupabase: Boolean,
    isSandboxSession: Boolean,
    onCategoryClick: (ServiceCategory) -> Unit,
    onOpenJobDetail: (ServiceJob) -> Unit
) {
    val isHi = language == AppLanguage.HI

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (!isLiveSupabase || isSandboxSession) {
            item {
                EnvironmentStatusBanner(
                    isLiveSupabase = false,
                    strings = strings
                )
            }
        }

        item {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_madadgar),
                        contentDescription = strings.tagline,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(144.dp)
                            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    )
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = if (isHi) "सत्यापित मददगार • एस्क्रो सुरक्षित भुगतान" else "Verified Technicians • Escrow-Protected ₹ Payments",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isHi) "किसी भी श्रेणी पर टैप करके समस्या पोस्ट करें और ऑफ़र प्राप्त करें।" else "Tap any service category below to post your problem and compare quotes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (customerJobs.isNotEmpty()) {
            item {
                Text(
                    text = if (isHi) "आपके सक्रिय अनुरोध (${customerJobs.size})" else "Your Recent Requests (${customerJobs.size})",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            items(customerJobs.take(3), key = { it.id }) { job ->
                val offersCount = allOffers.count { it.jobId == job.id }
                JobSummaryCard(
                    job = job,
                    offersCount = offersCount,
                    onClick = { onOpenJobDetail(job) }
                )
            }
        }

        item {
            Text(
                text = if (isHi) "सेवा चुनें (ऑफ़लाइन कैश्ड)" else "Choose a Service",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        items(categories.chunked(2)) { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pair.forEach { category ->
                    CategoryPreviewCard(
                        category = category,
                        language = language,
                        onClick = { onCategoryClick(category) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun JobHistoryTabContent(
    language: AppLanguage,
    profile: UserProfile,
    allJobs: List<ServiceJob>,
    allOffers: List<JobOffer>,
    onOpenJobDetail: (ServiceJob) -> Unit
) {
    val isHi = language == AppLanguage.HI
    var statusFilter by rememberSaveable { mutableIntStateOf(0) } // 0: All, 1: Active, 2: Completed
    val myJobs = allJobs.filter { it.customerId == profile.id || it.hiredWorkerId == profile.id }
    val filtered = when (statusFilter) {
        1 -> myJobs.filter { it.status in setOf(JobStatus.OPEN, JobStatus.HIRED, JobStatus.WORKER_DONE, JobStatus.DISPUTED) }
        2 -> myJobs.filter { it.status == JobStatus.COMPLETED || it.status == JobStatus.CANCELLED }
        else -> myJobs
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = if (isHi) "कार्य इतिहास" else "My Jobs & History",
                style = MaterialTheme.typography.headlineSmall
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = statusFilter == 0, onClick = { statusFilter = 0 }, label = { Text("All (${myJobs.size})") })
                FilterChip(selected = statusFilter == 1, onClick = { statusFilter = 1 }, label = { Text("Active") })
                FilterChip(selected = statusFilter == 2, onClick = { statusFilter = 2 }, label = { Text("Closed") })
            }
        }

        if (filtered.isEmpty()) {
            item {
                Text(
                    text = if (isHi) "अभी कोई कार्य नहीं है। होम से नई समस्या पोस्ट करें।" else "No jobs yet. Post a service request from Home!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items(filtered, key = { it.id }) { job ->
            JobSummaryCard(
                job = job,
                offersCount = allOffers.count { it.jobId == job.id },
                onClick = { onOpenJobDetail(job) }
            )
        }
    }
}

@Composable
private fun JobSummaryCard(
    job: ServiceJob,
    offersCount: Int,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("job_card_${job.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(job.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.primaryContainer) {
                    Text(
                        text = job.status.dbValue.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            Text(job.addressText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = if (job.agreedAmountPaise != null) {
                        "Agreed: ${EscrowCalculator.formatInrFromPaise(job.agreedAmountPaise)}"
                    } else {
                        "$offersCount offers received"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(job.preferredTimeSlot, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun CategoryPreviewCard(
    category: ServiceCategory,
    language: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = modifier
            .heightIn(min = 128.dp)
            .testTag("category_card_${category.slug}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = categoryIconFor(category.iconKey),
                        contentDescription = category.localizedName(language),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = category.localizedName(language),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = category.localizedDescription(language),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun SchemaRlsTabContent(
    language: AppLanguage,
    strings: AppStrings,
    schemaTables: List<SchemaTableSpec>,
    onToggleLanguage: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.schemaHeaderTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = strings.schemaHeaderSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                LanguageTogglePill(
                    currentLanguage = language,
                    onToggle = onToggleLanguage
                )
            }
        }

        items(schemaTables, key = { it.tableName }) { spec ->
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("schema_table_${spec.tableName}")
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = spec.tableName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = strings.rlsActiveBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (language == AppLanguage.HI) spec.purposeHi else spec.purposeEn,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (language == AppLanguage.HI) spec.rlsRuleSummaryHi else spec.rlsRuleSummaryEn,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun AccountDpdpTabContent(
    language: AppLanguage,
    strings: AppStrings,
    profile: UserProfile,
    darkModeOverride: Boolean?,
    onToggleLanguage: () -> Unit,
    onSetDarkModeOverride: (Boolean?) -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onSignOut: () -> Unit,
    onRequestDeleteAccount: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.accountTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                LanguageTogglePill(
                    currentLanguage = language,
                    onToggle = onToggleLanguage
                )
            }
        }

        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = profile.fullName,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${InputValidators.maskPhone(profile.phoneE164)} • ${profile.city}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${strings.dpdpRecordLabel}: ${profile.dpdpConsentAcceptedAt ?: "Verified"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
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
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = strings.appearanceLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = darkModeOverride == null,
                            onClick = { onSetDarkModeOverride(null) },
                            label = { Text(strings.systemTheme) }
                        )
                        FilterChip(
                            selected = darkModeOverride == false,
                            onClick = { onSetDarkModeOverride(false) },
                            label = { Text(strings.lightTheme) }
                        )
                        FilterChip(
                            selected = darkModeOverride == true,
                            onClick = { onSetDarkModeOverride(true) },
                            label = { Text(strings.darkTheme) }
                        )
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onOpenPrivacyPolicy,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("account_privacy_policy_button")
            ) {
                Icon(Icons.Rounded.Policy, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.readPrivacyPolicy)
            }
        }

        item {
            OutlinedButton(
                onClick = onSignOut,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.signOut)
            }
        }

        item {
            OutlinedButton(
                onClick = onRequestDeleteAccount,
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("delete_account_button")
            ) {
                Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.deleteAccount)
            }
        }
    }
}
