package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.A2DataSnapshot
import com.example.data.A2Repository
import com.example.data.AuthHelper
import com.example.data.CloudA2Repository
import com.example.data.FOUNDER_EMAIL
import com.example.data.PlatformSalesConfig
import com.example.data.UserCompanyMembership
import com.example.data.friendlyCloudErrorAr
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CloudSessionState(
    val isCheckingAuth: Boolean = true,
    val isSigningIn: Boolean = false,
    val currentUser: FirebaseUser? = null,
    val isLoadingCompanies: Boolean = false,
    val hasLoadedCompaniesOnce: Boolean = false,
    val companies: List<UserCompanyMembership> = emptyList(),
    val activeCompanyId: String? = null,
    val showOnboarding: Boolean = false,
    val isSubmittingCompany: Boolean = false,
    val progressMessage: String = "",
    val errorMessage: String? = null,
    val localSnapshot: A2DataSnapshot? = null,
    val canCreateNewCompany: Boolean = true,
    val platformSalesConfig: PlatformSalesConfig = PlatformSalesConfig()
) {
    val activeCompany: UserCompanyMembership?
        get() = companies.firstOrNull { it.companyId == activeCompanyId }
            ?: companies.firstOrNull { it.isActive }
    val hasLocalDataToMigrate: Boolean
        get() = localSnapshot != null && (localSnapshot.products.isNotEmpty() || localSnapshot.invoices.isNotEmpty())
}

class CloudSessionViewModel(
    private val appContext: Context,
    private val cloudRepo: CloudA2Repository,
    private val localRepo: A2Repository
) : ViewModel() {

    private val auth: FirebaseAuth = Firebase.auth
    private val _state = MutableStateFlow(CloudSessionState())
    val state: StateFlow<CloudSessionState> = _state.asStateFlow()

    private val sessionPrefs = appContext.getSharedPreferences("dentstock_session_prefs", Context.MODE_PRIVATE)
    private var membershipsJob: Job? = null
    private var salesConfigJob: Job? = null

    private fun readSavedCompanyId(uid: String): String? =
        sessionPrefs.getString("last_active_company_$uid", null)?.takeIf { it.isNotBlank() }

    private fun saveActiveCompanyId(uid: String, companyId: String) {
        sessionPrefs.edit().putString("last_active_company_$uid", companyId).apply()
    }

    private val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        val user = firebaseAuth.currentUser
        val prevUid = _state.value.currentUser?.uid
        if (user?.uid != prevUid) {
            _state.update {
                it.copy(
                    currentUser = user,
                    isCheckingAuth = false,
                    isLoadingCompanies = user != null,
                    hasLoadedCompaniesOnce = false,
                    companies = if (user == null) emptyList() else emptyList(),
                    activeCompanyId = if (user == null) null else readSavedCompanyId(user.uid),
                    showOnboarding = false,
                    errorMessage = null
                )
            }
            if (user != null) {
                observeMemberships(user.uid)
                observeSalesConfig()
            } else {
                membershipsJob?.cancel()
                salesConfigJob?.cancel()
            }
        } else if (_state.value.isCheckingAuth) {
            _state.update { it.copy(currentUser = user, isCheckingAuth = false) }
        }
    }

    init {
        auth.addAuthStateListener(authListener)
        loadLocalSnapshotForMigration()
        val existing = auth.currentUser
        if (existing != null) {
            _state.update {
                it.copy(
                    currentUser = existing,
                    isCheckingAuth = false,
                    isLoadingCompanies = true,
                    hasLoadedCompaniesOnce = false,
                    activeCompanyId = readSavedCompanyId(existing.uid),
                    showOnboarding = false
                )
            }
            observeMemberships(existing.uid)
            observeSalesConfig()
        } else {
            _state.update { it.copy(isCheckingAuth = false) }
        }
    }

    private fun loadLocalSnapshotForMigration() {
        viewModelScope.launch {
            try {
                val snap = localRepo.loadSnapshot()
                _state.update { it.copy(localSnapshot = snap) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Local snapshot is optional for migration
            }
        }
    }

    fun tryAutoSignIn(activityContext: Context) {
        if (auth.currentUser != null || _state.value.isSigningIn) return
        viewModelScope.launch {
            val user = AuthHelper.attemptAutoSignIn(activityContext)
            if (user != null) {
                _state.update { it.copy(currentUser = user, isCheckingAuth = false, errorMessage = null) }
            }
        }
    }

    fun signInWithGoogle(activityContext: Context) {
        if (_state.value.isSigningIn) return
        viewModelScope.launch {
            _state.update { it.copy(isSigningIn = true, errorMessage = null) }
            val result = AuthHelper.signInWithGoogle(activityContext)
            result.onSuccess { user ->
                _state.update {
                    it.copy(
                        isSigningIn = false,
                        currentUser = user,
                        isLoadingCompanies = true,
                        hasLoadedCompaniesOnce = false,
                        activeCompanyId = readSavedCompanyId(user.uid),
                        showOnboarding = false,
                        errorMessage = null
                    )
                }
            }.onFailure { err ->
                val isCancel = err is androidx.credentials.exceptions.GetCredentialCancellationException
                _state.update {
                    it.copy(
                        isSigningIn = false,
                        errorMessage = if (isCancel) null else friendlyCloudErrorAr(err)
                    )
                }
            }
        }
    }

    fun signOut(activityContext: Context) {
        membershipsJob?.cancel()
        viewModelScope.launch {
            AuthHelper.signOut(activityContext)
            _state.update {
                CloudSessionState(
                    isCheckingAuth = false,
                    currentUser = null,
                    localSnapshot = it.localSnapshot
                )
            }
        }
    }

    private fun observeSalesConfig() {
        salesConfigJob?.cancel()
        salesConfigJob = viewModelScope.launch {
            cloudRepo.observePlatformSalesConfig().collect { cfg ->
                _state.update { it.copy(platformSalesConfig = cfg) }
            }
        }
    }

    fun refreshCreateCompanyQuota() {
        val user = _state.value.currentUser ?: return
        val ownedIds = _state.value.companies.filter { it.ceoUid == user.uid }.map { it.companyId }
        val isFounder = user.isEmailVerified && user.email.orEmpty().equals(FOUNDER_EMAIL, ignoreCase = true)
        viewModelScope.launch {
            if (ownedIds.isNotEmpty()) {
                cloudRepo.ensureOwnerAccountRecord(
                    uid = user.uid,
                    email = user.email.orEmpty(),
                    primaryCompanyId = ownedIds.first()
                )
            }
            val allowed = cloudRepo.canUserCreateAnotherCompany(
                uid = user.uid,
                isPlatformFounder = isFounder,
                knownOwnedCompanyIds = ownedIds
            )
            _state.update { it.copy(canCreateNewCompany = allowed) }
        }
    }

    private fun observeMemberships(uid: String) {
        membershipsJob?.cancel()
        _state.update { it.copy(isLoadingCompanies = true, errorMessage = null) }
        membershipsJob = viewModelScope.launch {
            cloudRepo.observeUserCompanies(uid)
                .catch { err ->
                    _state.update {
                        it.copy(
                            isLoadingCompanies = false,
                            hasLoadedCompaniesOnce = true,
                            errorMessage = friendlyCloudErrorAr(err)
                        )
                    }
                }
                .collect { list ->
                    _state.update { current ->
                        val activeList = list.filter { it.isActive }
                        val savedId = readSavedCompanyId(uid)
                        val keptId = (current.activeCompanyId ?: savedId)?.takeIf { id ->
                            activeList.any { it.companyId == id }
                        }
                        val nextActive = keptId ?: activeList.firstOrNull()?.companyId
                        if (nextActive != null) {
                            saveActiveCompanyId(uid, nextActive)
                        }
                        val nextShowOnboarding = when {
                            activeList.isEmpty() -> true
                            !current.hasLoadedCompaniesOnce -> false
                            else -> current.showOnboarding
                        }
                        current.copy(
                            isLoadingCompanies = false,
                            hasLoadedCompaniesOnce = true,
                            companies = list,
                            activeCompanyId = nextActive,
                            showOnboarding = nextShowOnboarding
                        )
                    }
                    refreshCreateCompanyQuota()
                }
        }
    }

    fun selectCompany(companyId: String) {
        _state.value.currentUser?.uid?.let { saveActiveCompanyId(it, companyId) }
        _state.update { it.copy(activeCompanyId = companyId, showOnboarding = false, errorMessage = null) }
    }

    fun openAddCompanyOnboarding() {
        _state.update { it.copy(showOnboarding = true, errorMessage = null) }
    }

    fun closeOnboardingIfPossible() {
        if (_state.value.companies.any { it.isActive }) {
            _state.update { it.copy(showOnboarding = false, errorMessage = null) }
        }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    fun createCompany(
        companyName: String,
        uploadLocalData: Boolean,
        logoDataUrl: String = "",
        primaryColorHex: String = "",
        accentColorHex: String = "",
        bankakAccountNumber: String = "",
        bankakAccountName: String = ""
    ) {
        val user = _state.value.currentUser ?: return
        val snapshotToUpload = if (uploadLocalData) _state.value.localSnapshot else null
        val isPlatformFounder = user.isEmailVerified && user.email.orEmpty().equals(FOUNDER_EMAIL, ignoreCase = true)
        viewModelScope.launch {
            _state.update {
                it.copy(
                    isSubmittingCompany = true,
                    progressMessage = "جاري إنشاء الشركة...",
                    errorMessage = null
                )
            }
            val result = cloudRepo.createCompanyWithOptionalMigration(
                uid = user.uid,
                displayName = user.displayName,
                email = user.email,
                companyName = companyName,
                localSnapshot = snapshotToUpload,
                logoDataUrl = logoDataUrl,
                primaryColorHex = primaryColorHex,
                accentColorHex = accentColorHex,
                bankakAccountNumber = bankakAccountNumber,
                bankakAccountName = bankakAccountName,
                isPlatformFounder = isPlatformFounder,
                onProgress = { msg -> _state.update { it.copy(progressMessage = msg) } }
            )
            result.onSuccess { membership ->
                _state.update { current ->
                    val merged = (current.companies.filterNot { it.companyId == membership.companyId } + membership)
                    current.copy(
                        isSubmittingCompany = false,
                        progressMessage = "",
                        companies = merged,
                        activeCompanyId = membership.companyId,
                        showOnboarding = false,
                        errorMessage = null,
                        canCreateNewCompany = isPlatformFounder
                    )
                }
                refreshCreateCompanyQuota()
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        isSubmittingCompany = false,
                        progressMessage = "",
                        errorMessage = friendlyCloudErrorAr(err)
                    )
                }
            }
        }
    }

    fun joinCompany(inviteCode: String) {
        val user = _state.value.currentUser ?: return
        viewModelScope.launch {
            _state.update {
                it.copy(
                    isSubmittingCompany = true,
                    progressMessage = "جاري التحقق من كود الشركة...",
                    errorMessage = null
                )
            }
            val result = cloudRepo.joinCompanyByInviteCode(
                uid = user.uid,
                displayName = user.displayName,
                email = user.email,
                rawCode = inviteCode
            )
            result.onSuccess { membership ->
                _state.update { current ->
                    val merged = (current.companies.filterNot { it.companyId == membership.companyId } + membership)
                    current.copy(
                        isSubmittingCompany = false,
                        progressMessage = "",
                        companies = merged,
                        activeCompanyId = membership.companyId,
                        showOnboarding = false,
                        errorMessage = null
                    )
                }
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        isSubmittingCompany = false,
                        progressMessage = "",
                        errorMessage = friendlyCloudErrorAr(err)
                    )
                }
            }
        }
    }

    override fun onCleared() {
        auth.removeAuthStateListener(authListener)
        membershipsJob?.cancel()
        salesConfigJob?.cancel()
        super.onCleared()
    }

    companion object {
        fun provideFactory(
            context: Context,
            cloudRepo: CloudA2Repository,
            localRepo: A2Repository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return CloudSessionViewModel(context.applicationContext, cloudRepo, localRepo) as T
            }
        }
    }
}
