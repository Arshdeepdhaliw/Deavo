package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.presentation.screens.DpdpConsentScreen
import com.example.presentation.screens.JobChatScreen
import com.example.presentation.screens.JobDetailAndOffersScreen
import com.example.presentation.screens.NotificationsScreen
import com.example.presentation.screens.OnboardingScreen
import com.example.presentation.screens.Phase1HomeHubScreen
import com.example.presentation.screens.PhoneAuthScreen
import com.example.presentation.screens.PostJobScreen
import com.example.presentation.screens.ProfileSetupScreen
import com.example.presentation.state.MadadgarViewModel
import com.example.presentation.state.MarketplaceViewModel
import com.example.presentation.strings.MadadgarStrings
import com.example.ui.theme.MadadgarTheme

object MadadgarRoutes {
    const val ONBOARDING = "onboarding"
    const val DPDP_CONSENT = "dpdp_consent"
    const val PHONE_AUTH = "phone_auth"
    const val PROFILE_SETUP = "profile_setup"
    const val HOME_HUB = "home_hub"
    const val POST_JOB = "post_job?categoryId={categoryId}"
    const val JOB_DETAIL = "job_detail/{jobId}"
    const val JOB_CHAT = "job_chat/{jobId}"
    const val NOTIFICATIONS = "notifications"

    fun postJob(categoryId: String? = null) =
        if (categoryId != null) "post_job?categoryId=$categoryId" else "post_job"

    fun jobDetail(jobId: String) = "job_detail/$jobId"
    fun jobChat(jobId: String) = "job_chat/$jobId"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as MadadgarApplication
        setContent {
            val authViewModel: MadadgarViewModel = viewModel(
                factory = MadadgarViewModel.Factory(app.repository)
            )
            val marketplaceViewModel: MarketplaceViewModel = viewModel(
                factory = MarketplaceViewModel.Factory(app.marketplaceRepository)
            )
            MadadgarRoot(
                viewModel = authViewModel,
                marketplaceViewModel = marketplaceViewModel
            )
        }
    }
}

@Composable
fun MadadgarRoot(
    viewModel: MadadgarViewModel,
    marketplaceViewModel: MarketplaceViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val marketplaceState by marketplaceViewModel.uiState.collectAsStateWithLifecycle()
    val useDark = uiState.darkModeOverride ?: isSystemInDarkTheme()
    val strings = MadadgarStrings.of(uiState.language)
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.currentProfile?.id) {
        val prof = uiState.currentProfile
        if (prof != null) {
            marketplaceViewModel.initializeForProfile(prof)
        }
    }

    LaunchedEffect(uiState.infoMessage, marketplaceState.actionBannerMessage) {
        val msg = uiState.infoMessage ?: marketplaceState.actionBannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessages()
            marketplaceViewModel.clearBanner()
        }
    }

    MadadgarTheme(darkTheme = useDark) {
        if (uiState.isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            val baseRoute = when {
                !uiState.onboardingCompleted -> MadadgarRoutes.ONBOARDING
                uiState.dpdpConsent.acceptedTimestampIso == null -> MadadgarRoutes.DPDP_CONSENT
                uiState.authSession == null -> MadadgarRoutes.PHONE_AUTH
                uiState.currentProfile == null -> MadadgarRoutes.PROFILE_SETUP
                else -> MadadgarRoutes.HOME_HUB
            }

            val navController = rememberNavController()

            LaunchedEffect(baseRoute) {
                val currentRoute = navController.currentBackStackEntry?.destination?.route
                val isAuthGateRoute = currentRoute in setOf(
                    MadadgarRoutes.ONBOARDING,
                    MadadgarRoutes.DPDP_CONSENT,
                    MadadgarRoutes.PHONE_AUTH,
                    MadadgarRoutes.PROFILE_SETUP
                )
                if (baseRoute != MadadgarRoutes.HOME_HUB && currentRoute != baseRoute) {
                    navController.navigate(baseRoute) {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                } else if (baseRoute == MadadgarRoutes.HOME_HUB && (currentRoute == null || isAuthGateRoute)) {
                    navController.navigate(MadadgarRoutes.HOME_HUB) {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }

            Scaffold(
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = baseRoute,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    composable(MadadgarRoutes.ONBOARDING) {
                        OnboardingScreen(
                            language = uiState.language,
                            strings = strings,
                            onToggleLanguage = viewModel::toggleLanguage,
                            onFinishOnboarding = viewModel::completeOnboarding
                        )
                    }
                    composable(MadadgarRoutes.DPDP_CONSENT) {
                        DpdpConsentScreen(
                            language = uiState.language,
                            strings = strings,
                            consentState = uiState.dpdpConsent,
                            onToggleLanguage = viewModel::toggleLanguage,
                            onUpdateConsent = viewModel::updateDpdpConsent,
                            onAcceptAndContinue = viewModel::acceptDpdpAndProceed
                        )
                    }
                    composable(MadadgarRoutes.PHONE_AUTH) {
                        PhoneAuthScreen(
                            language = uiState.language,
                            strings = strings,
                            phoneDigits = uiState.phoneDigits,
                            otpCode = uiState.otpCode,
                            authStep = uiState.authStep,
                            resendCooldownSeconds = uiState.resendCooldownSeconds,
                            isBusy = uiState.isBusy,
                            isLiveSupabase = uiState.isLiveSupabaseConfigured,
                            errorMessage = uiState.errorMessage,
                            onToggleLanguage = viewModel::toggleLanguage,
                            onPhoneDigitsChanged = viewModel::onPhoneDigitsChanged,
                            onOtpChanged = viewModel::onOtpChanged,
                            onSendOtp = { viewModel.sendOtp(strings.invalidPhoneError) },
                            onVerifyOtp = { viewModel.verifyOtp(strings.invalidOtpError) },
                            onChangeNumber = viewModel::resetToPhoneEntry
                        )
                    }
                    composable(MadadgarRoutes.PROFILE_SETUP) {
                        ProfileSetupScreen(
                            language = uiState.language,
                            strings = strings,
                            isBusy = uiState.isBusy,
                            errorMessage = uiState.errorMessage,
                            onToggleLanguage = viewModel::toggleLanguage,
                            onSaveProfile = { name, role, city ->
                                viewModel.saveProfile(
                                    fullName = name,
                                    role = role,
                                    city = city,
                                    invalidNameMsg = strings.invalidNameError,
                                    invalidCityMsg = strings.invalidCityError
                                )
                            }
                        )
                    }
                    composable(MadadgarRoutes.HOME_HUB) {
                        val profile = uiState.currentProfile
                        if (profile != null) {
                            Phase1HomeHubScreen(
                                language = uiState.language,
                                strings = strings,
                                profile = profile,
                                categories = uiState.categories,
                                schemaTables = uiState.schemaTables,
                                marketplaceState = marketplaceState,
                                darkModeOverride = uiState.darkModeOverride,
                                isLiveSupabase = uiState.isLiveSupabaseConfigured,
                                isSandboxSession = uiState.authSession?.isSandboxSession ?: false,
                                onToggleLanguage = viewModel::toggleLanguage,
                                onSetDarkModeOverride = viewModel::setDarkModeOverride,
                                onSwitchWorkspaceRole = marketplaceViewModel::switchWorkspaceRole,
                                onOpenPostJob = { catId ->
                                    navController.navigate(MadadgarRoutes.postJob(catId))
                                },
                                onOpenJobDetail = { job ->
                                    navController.navigate(MadadgarRoutes.jobDetail(job.id))
                                },
                                onOpenNotifications = {
                                    navController.navigate(MadadgarRoutes.NOTIFICATIONS)
                                },
                                onSubmitWorkerKyc = { type, last4, doc, selfie, skills, area, lat, lng, radius, upi, bank ->
                                    marketplaceViewModel.submitWorkerKyc(
                                        profile, type, last4, doc, selfie, skills, area, lat, lng, radius, upi, bank
                                    )
                                },
                                onSendWorkerOffer = marketplaceViewModel::sendOffer,
                                onRequestWorkerPayout = marketplaceViewModel::requestPayout,
                                onAdminUpdateCommission = marketplaceViewModel::adminUpdateCommissionPercent,
                                onAdminDecideKyc = marketplaceViewModel::adminDecideWorkerKyc,
                                onAdminResolveDispute = marketplaceViewModel::adminResolveDispute,
                                onAdminAddCategory = marketplaceViewModel::adminAddCategory,
                                onSignOut = viewModel::signOut,
                                onDeleteAccount = viewModel::deleteAccountDpdp
                            )
                        }
                    }
                    composable(
                        route = MadadgarRoutes.POST_JOB,
                        arguments = listOf(navArgument("categoryId") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        })
                    ) { backStackEntry ->
                        val profile = uiState.currentProfile ?: return@composable
                        val initialCatId = backStackEntry.arguments?.getString("categoryId")
                        PostJobScreen(
                            language = uiState.language,
                            categories = uiState.categories,
                            initialCategoryId = initialCatId,
                            defaultCity = profile.city,
                            onBack = { navController.popBackStack() },
                            onSubmitJob = { cat, title, desc, photos, address, lat, lng, slot ->
                                marketplaceViewModel.postJob(
                                    customer = profile,
                                    category = cat,
                                    title = title,
                                    description = desc,
                                    photoUris = photos,
                                    addressText = address,
                                    lat = lat,
                                    lng = lng,
                                    preferredTimeSlot = slot,
                                    onCreated = { createdJob ->
                                        navController.popBackStack()
                                        navController.navigate(MadadgarRoutes.jobDetail(createdJob.id))
                                    }
                                )
                            }
                        )
                    }
                    composable(
                        route = MadadgarRoutes.JOB_DETAIL,
                        arguments = listOf(navArgument("jobId") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val profile = uiState.currentProfile ?: return@composable
                        val jobId = backStackEntry.arguments?.getString("jobId") ?: return@composable
                        val job = marketplaceState.jobs.firstOrNull { it.id == jobId }
                        if (job != null) {
                            JobDetailAndOffersScreen(
                                language = uiState.language,
                                job = job,
                                offers = marketplaceState.offers.filter { it.jobId == job.id },
                                payment = marketplaceState.payments.firstOrNull { it.jobId == job.id },
                                existingReview = marketplaceState.reviews.firstOrNull { it.jobId == job.id },
                                hiredWorker = marketplaceState.workers.firstOrNull { it.id == job.hiredWorkerId },
                                currentUser = profile,
                                platformSettings = marketplaceState.platformSettings,
                                onBack = { navController.popBackStack() },
                                onOpenChat = { target ->
                                    navController.navigate(MadadgarRoutes.jobChat(target.id))
                                },
                                onHireAndPay = { offer, mode ->
                                    marketplaceViewModel.hireOfferAndPay(job, offer, mode)
                                },
                                onMarkWorkerDone = { marketplaceViewModel.markWorkerDone(job) },
                                onConfirmCompletion = { marketplaceViewModel.confirmCompletion(job) },
                                onCancelJob = { marketplaceViewModel.cancelJob(job, byCustomer = true) },
                                onRaiseDispute = { reason -> marketplaceViewModel.raiseDispute(job, profile, reason) },
                                onSubmitReview = { rating, comment ->
                                    marketplaceViewModel.submitReview(job, profile, rating, comment)
                                }
                            )
                        }
                    }
                    composable(
                        route = MadadgarRoutes.JOB_CHAT,
                        arguments = listOf(navArgument("jobId") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val profile = uiState.currentProfile ?: return@composable
                        val jobId = backStackEntry.arguments?.getString("jobId") ?: return@composable
                        val job = marketplaceState.jobs.firstOrNull { it.id == jobId }
                        if (job != null) {
                            JobChatScreen(
                                language = uiState.language,
                                job = job,
                                currentUser = profile,
                                messages = marketplaceState.messages.filter { it.jobId == job.id },
                                onBack = { navController.popBackStack() },
                                onSendMessage = { body ->
                                    marketplaceViewModel.sendChatMessage(job, profile, body)
                                }
                            )
                        }
                    }
                    composable(MadadgarRoutes.NOTIFICATIONS) {
                        val profile = uiState.currentProfile ?: return@composable
                        NotificationsScreen(
                            language = uiState.language,
                            notifications = marketplaceState.notifications,
                            onBack = { navController.popBackStack() },
                            onMarkAllRead = { marketplaceViewModel.markNotificationsRead(profile.id) }
                        )
                    }
                }
            }
        }
    }
}
