package com.example.presentation.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.repository.MadadgarRepository
import com.example.data.repository.Phase1SeedCatalog
import com.example.data.repository.RepositoryResult
import com.example.domain.model.AppLanguage
import com.example.domain.model.AuthSession
import com.example.domain.model.DpdpConsentState
import com.example.domain.model.SchemaTableSpec
import com.example.domain.model.ServiceCategory
import com.example.domain.model.UserProfile
import com.example.domain.model.UserRole
import com.example.domain.validation.InputValidators
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AuthStep {
    PHONE_ENTRY,
    OTP_VERIFICATION
}

data class MadadgarUiState(
    val isLoading: Boolean = true,
    val isBusy: Boolean = false,
    val language: AppLanguage = AppLanguage.EN,
    val darkModeOverride: Boolean? = null,
    val onboardingCompleted: Boolean = false,
    val dpdpConsent: DpdpConsentState = DpdpConsentState(),
    val authSession: AuthSession? = null,
    val currentProfile: UserProfile? = null,
    val categories: List<ServiceCategory> = emptyList(),
    val schemaTables: List<SchemaTableSpec> = Phase1SeedCatalog.phase1SchemaTables,
    val isLiveSupabaseConfigured: Boolean = false,
    val phoneDigits: String = "",
    val otpCode: String = "",
    val authStep: AuthStep = AuthStep.PHONE_ENTRY,
    val resendCooldownSeconds: Int = 0,
    val errorMessage: String? = null,
    val infoMessage: String? = null
)

class MadadgarViewModel(
    private val repository: MadadgarRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        MadadgarUiState(isLiveSupabaseConfigured = repository.isLiveSupabaseConfigured)
    )
    val uiState: StateFlow<MadadgarUiState> = _uiState.asStateFlow()

    private var cooldownJob: Job? = null

    init {
        viewModelScope.launch {
            repository.seedInitialCategoriesIfEmpty()
            repository.refreshCategoriesFromSupabase(null)
        }

        viewModelScope.launch {
            combine(
                repository.sessionPrefsFlow,
                repository.currentProfileFlow,
                repository.categoriesFlow
            ) { prefs, profile, categories ->
                Triple(prefs, profile, categories)
            }.collect { (prefs, profile, categories) ->
                _uiState.update { current ->
                    current.copy(
                        isLoading = false,
                        language = prefs.language,
                        darkModeOverride = prefs.darkModeOverride,
                        onboardingCompleted = prefs.onboardingCompleted,
                        dpdpConsent = if (prefs.dpdpConsentIso != null) {
                            DpdpConsentState(
                                profileAndPhoneAccepted = true,
                                locationAccepted = true,
                                verificationDisclosureAccepted = true,
                                acceptedTimestampIso = prefs.dpdpConsentIso
                            )
                        } else {
                            current.dpdpConsent
                        },
                        authSession = prefs.authSession,
                        currentProfile = profile,
                        categories = categories
                    )
                }
            }
        }
    }

    fun toggleLanguage() {
        val next = if (_uiState.value.language == AppLanguage.EN) AppLanguage.HI else AppLanguage.EN
        setLanguage(next)
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            repository.setLanguage(language)
        }
    }

    fun setDarkModeOverride(dark: Boolean?) {
        viewModelScope.launch {
            repository.setDarkModeOverride(dark)
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            repository.markOnboardingCompleted()
        }
    }

    fun updateDpdpConsent(
        profilePhone: Boolean = _uiState.value.dpdpConsent.profileAndPhoneAccepted,
        location: Boolean = _uiState.value.dpdpConsent.locationAccepted,
        verification: Boolean = _uiState.value.dpdpConsent.verificationDisclosureAccepted
    ) {
        _uiState.update { state ->
            state.copy(
                dpdpConsent = state.dpdpConsent.copy(
                    profileAndPhoneAccepted = profilePhone,
                    locationAccepted = location,
                    verificationDisclosureAccepted = verification
                )
            )
        }
    }

    fun acceptDpdpAndProceed() {
        if (!_uiState.value.dpdpConsent.allRequiredAccepted) return
        viewModelScope.launch {
            val iso = repository.acceptDpdpConsent()
            _uiState.update { state ->
                state.copy(dpdpConsent = state.dpdpConsent.copy(acceptedTimestampIso = iso))
            }
        }
    }

    fun onPhoneDigitsChanged(raw: String) {
        val digits = InputValidators.normalizeIndianDigits(raw)
        _uiState.update { it.copy(phoneDigits = digits, errorMessage = null) }
    }

    fun onOtpChanged(raw: String) {
        val digits = raw.filter { it.isDigit() }.take(6)
        _uiState.update { it.copy(otpCode = digits, errorMessage = null) }
    }

    fun sendOtp(invalidMessage: String) {
        val digits = _uiState.value.phoneDigits
        if (!InputValidators.isValidIndianMobile(digits)) {
            _uiState.update { it.copy(errorMessage = invalidMessage) }
            return
        }
        val phoneE164 = InputValidators.formatE164(digits)
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            when (val res = repository.sendPhoneOtp(phoneE164)) {
                is RepositoryResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            authStep = AuthStep.OTP_VERIFICATION,
                            otpCode = ""
                        )
                    }
                    startResendCooldown()
                }
                is RepositoryResult.Error -> {
                    val msg = if (_uiState.value.language == AppLanguage.HI) res.messageHi else res.messageEn
                    _uiState.update { it.copy(isBusy = false, errorMessage = msg) }
                }
            }
        }
    }

    fun verifyOtp(invalidOtpMessage: String) {
        val otp = _uiState.value.otpCode
        if (!InputValidators.isValidOtp(otp)) {
            _uiState.update { it.copy(errorMessage = invalidOtpMessage) }
            return
        }
        val phoneE164 = InputValidators.formatE164(_uiState.value.phoneDigits)
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            when (val res = repository.verifyPhoneOtp(phoneE164, otp)) {
                is RepositoryResult.Success -> {
                    cooldownJob?.cancel()
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            authSession = res.data,
                            resendCooldownSeconds = 0
                        )
                    }
                }
                is RepositoryResult.Error -> {
                    val msg = if (_uiState.value.language == AppLanguage.HI) res.messageHi else res.messageEn
                    _uiState.update { it.copy(isBusy = false, errorMessage = msg) }
                }
            }
        }
    }

    fun resetToPhoneEntry() {
        cooldownJob?.cancel()
        _uiState.update {
            it.copy(
                authStep = AuthStep.PHONE_ENTRY,
                otpCode = "",
                resendCooldownSeconds = 0,
                errorMessage = null
            )
        }
    }

    fun saveProfile(
        fullName: String,
        role: UserRole,
        city: String,
        invalidNameMsg: String,
        invalidCityMsg: String
    ) {
        if (!InputValidators.isValidFullName(fullName)) {
            _uiState.update { it.copy(errorMessage = invalidNameMsg) }
            return
        }
        if (!InputValidators.isValidCity(city)) {
            _uiState.update { it.copy(errorMessage = invalidCityMsg) }
            return
        }
        val session = _uiState.value.authSession ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            when (val res = repository.saveProfile(
                session = session,
                fullName = fullName,
                role = role,
                city = city,
                language = _uiState.value.language,
                dpdpConsentIso = _uiState.value.dpdpConsent.acceptedTimestampIso
            )) {
                is RepositoryResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            currentProfile = res.data
                        )
                    }
                }
                is RepositoryResult.Error -> {
                    val msg = if (_uiState.value.language == AppLanguage.HI) res.messageHi else res.messageEn
                    _uiState.update { it.copy(isBusy = false, errorMessage = msg) }
                }
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            repository.signOut(_uiState.value.authSession)
            _uiState.update {
                it.copy(
                    isBusy = false,
                    authSession = null,
                    currentProfile = null,
                    authStep = AuthStep.PHONE_ENTRY,
                    otpCode = "",
                    phoneDigits = ""
                )
            }
        }
    }

    fun deleteAccountDpdp() {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            when (val res = repository.deleteAccountForDpdp(_uiState.value.authSession)) {
                is RepositoryResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            onboardingCompleted = false,
                            dpdpConsent = DpdpConsentState(),
                            authSession = null,
                            currentProfile = null,
                            authStep = AuthStep.PHONE_ENTRY,
                            otpCode = "",
                            phoneDigits = "",
                            infoMessage = if (it.language == AppLanguage.HI) {
                                "आपका खाता और व्यक्तिगत डेटा हटा दिया गया है।"
                            } else {
                                "Your account and personal data have been erased."
                            }
                        )
                    }
                }
                is RepositoryResult.Error -> {
                    val msg = if (_uiState.value.language == AppLanguage.HI) res.messageHi else res.messageEn
                    _uiState.update { it.copy(isBusy = false, errorMessage = msg) }
                }
            }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, infoMessage = null) }
    }

    private fun startResendCooldown() {
        cooldownJob?.cancel()
        cooldownJob = viewModelScope.launch {
            for (sec in 30 downTo 1) {
                _uiState.update { it.copy(resendCooldownSeconds = sec) }
                delay(1000)
            }
            _uiState.update { it.copy(resendCooldownSeconds = 0) }
        }
    }

    class Factory(private val repository: MadadgarRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MadadgarViewModel(repository) as T
        }
    }
}
