package com.example.hazora.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.hazora.data.HazoraFirestoreRepository
import com.example.hazora.data.PhotoEvidenceResult
import com.example.hazora.model.*
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class HazoraSaasViewModel(
    private val repository: HazoraFirestoreRepository,
    val currentUserId: String,
    val displayName: String,
    val email: String,
    val photoUrl: String?
) : ViewModel() {

    private val _userProfile = MutableStateFlow<UserProfile?>(null)
    val userProfile: StateFlow<UserProfile?> = _userProfile.asStateFlow()

    private val _orgsState = MutableStateFlow<CloudUiState<List<Organization>>>(CloudUiState.Loading)
    val orgsState: StateFlow<CloudUiState<List<Organization>>> = _orgsState.asStateFlow()

    private val _activeOrgId = MutableStateFlow<String?>(null)
    val activeOrgId: StateFlow<String?> = _activeOrgId.asStateFlow()

    private val _sites = MutableStateFlow<List<Site>>(emptyList())
    val sites: StateFlow<List<Site>> = _sites.asStateFlow()

    private val _activeSiteId = MutableStateFlow<String?>(null)
    val activeSiteId: StateFlow<String?> = _activeSiteId.asStateFlow()

    private val _cloudAssets = MutableStateFlow<List<SafetyAsset>>(emptyList())
    val cloudAssets: StateFlow<List<SafetyAsset>> = _cloudAssets.asStateFlow()

    private val _inspections = MutableStateFlow<List<InspectionRecord>>(emptyList())
    val inspections: StateFlow<List<InspectionRecord>> = _inspections.asStateFlow()

    private val _isArabic = MutableStateFlow(false)
    val isArabic: StateFlow<Boolean> = _isArabic.asStateFlow()

    private val _isDarkMode = MutableStateFlow(false)
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    private val _isDemoMode = MutableStateFlow(false)
    val isDemoMode: StateFlow<Boolean> = _isDemoMode.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    val activeOrg: StateFlow<Organization?> = combine(_orgsState, _activeOrgId) { state, id ->
        val list = (state as? CloudUiState.Success)?.data.orEmpty()
        list.firstOrNull { it.id == id } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    private var orgSubJobs: MutableList<Job> = mutableListOf()
    private var rootJobs: MutableList<Job> = mutableListOf()

    init {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            repository.upsertUserPreferences(displayName = displayName, email = email, photoUrl = photoUrl)
        }
        startRootObservers()
    }

    private fun startRootObservers() {
        rootJobs.forEach { it.cancel() }
        rootJobs.clear()

        rootJobs += viewModelScope.launch {
            repository.observeUserProfile()
                .catch { error ->
                    val fe = unwrapFirestoreError(error)
                    if (fe == null && error is CancellationException) throw error
                    _statusMessage.value = fe?.message ?: error.message
                }
                .collect { profile ->
                    if (profile != null) {
                        _userProfile.value = profile
                        _isArabic.value = profile.preferredLanguage == "ar"
                        _isDarkMode.value = profile.darkModeEnabled
                        _isDemoMode.value = profile.demoModeEnabled
                        if (_activeOrgId.value == null && profile.activeOrgId.isNotBlank()) {
                            selectOrg(profile.activeOrgId)
                        }
                    }
                }
        }

        rootJobs += viewModelScope.launch {
            repository.observeOrganizations()
                .map<List<Organization>, CloudUiState<List<Organization>>> { CloudUiState.Success(it) }
                .catch { error ->
                    val fe = unwrapFirestoreError(error)
                    if (fe == null && error is CancellationException) throw error
                    emit(CloudUiState.Error(fe?.message ?: "Failed to load organizations"))
                }
                .collect { state ->
                    _orgsState.value = state
                    if (state is CloudUiState.Success) {
                        val list = state.data
                        val chosen = list.firstOrNull { it.id == _activeOrgId.value } ?: list.firstOrNull()
                        if (chosen != null && chosen.id != _activeOrgId.value) {
                            selectOrg(chosen.id)
                        }
                    }
                }
        }
    }

    fun selectOrg(orgId: String) {
        if (orgId.isBlank() || orgId == _activeOrgId.value) return
        _activeOrgId.value = orgId
        orgSubJobs.forEach { it.cancel() }
        orgSubJobs.clear()

        orgSubJobs += viewModelScope.launch {
            repository.observeSites(orgId)
                .catch { error ->
                    val fe = unwrapFirestoreError(error)
                    if (fe == null && error is CancellationException) throw error
                }
                .collect { list ->
                    _sites.value = list
                    if (_activeSiteId.value == null || list.none { it.id == _activeSiteId.value }) {
                        _activeSiteId.value = list.firstOrNull()?.id
                    }
                }
        }

        orgSubJobs += viewModelScope.launch {
            repository.observeAssets(orgId)
                .catch { error ->
                    val fe = unwrapFirestoreError(error)
                    if (fe == null && error is CancellationException) throw error
                }
                .collect { records ->
                    _cloudAssets.value = records.map { it.toSafetyAsset() }
                }
        }

        orgSubJobs += viewModelScope.launch {
            repository.observeInspections(orgId)
                .catch { error ->
                    val fe = unwrapFirestoreError(error)
                    if (fe == null && error is CancellationException) throw error
                }
                .collect { list ->
                    _inspections.value = list
                }
        }
    }

    fun selectSite(siteId: String) {
        _activeSiteId.value = siteId
    }

    fun toggleLanguage() {
        val next = !_isArabic.value
        _isArabic.value = next
        viewModelScope.launch {
            repository.upsertUserPreferences(
                displayName = displayName,
                email = email,
                photoUrl = photoUrl,
                preferredLanguage = if (next) "ar" else "en"
            )
        }
    }

    fun toggleDarkMode() {
        val next = !_isDarkMode.value
        _isDarkMode.value = next
        viewModelScope.launch {
            repository.upsertUserPreferences(
                displayName = displayName,
                email = email,
                photoUrl = photoUrl,
                darkModeEnabled = next
            )
        }
    }

    fun toggleDemoMode() {
        val next = !_isDemoMode.value
        _isDemoMode.value = next
        viewModelScope.launch {
            repository.upsertUserPreferences(
                displayName = displayName,
                email = email,
                photoUrl = photoUrl,
                demoModeEnabled = next
            )
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun createWorkspace(
        orgName: String,
        industry: IndustryProfile,
        siteName: String,
        siteAddress: String
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            _statusMessage.value = null
            val res = repository.createOrganizationWithInitialSite(orgName, industry, siteName, siteAddress)
            _isMutating.value = false
            res.onSuccess { (orgId, siteId) ->
                _activeSiteId.value = siteId
                selectOrg(orgId)
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Failed to create workspace."
            }
        }
    }

    fun createSite(name: String, address: String) {
        val org = activeOrg.value ?: return
        viewModelScope.launch {
            val res = repository.createSite(org.id, name, address, org.memberUids)
            res.onSuccess { siteId ->
                _activeSiteId.value = siteId
                _statusMessage.value = "Site '$name' created."
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Failed to create site."
            }
        }
    }

    fun saveAsset(asset: SafetyAsset) {
        val org = activeOrg.value ?: return
        val siteId = _activeSiteId.value ?: _sites.value.firstOrNull()?.id ?: "site_default"
        viewModelScope.launch {
            val res = repository.upsertAsset(org.id, siteId, asset, org.memberUids)
            res.onFailure { err -> _statusMessage.value = err.localizedMessage }
        }
    }

    fun deleteAsset(assetId: String) {
        val org = activeOrg.value ?: return
        viewModelScope.launch {
            val res = repository.deleteAsset(org.id, assetId)
            res.onFailure { err -> _statusMessage.value = err.localizedMessage }
        }
    }

    fun recordInspection(
        asset: SafetyAsset,
        status: InspectionStatus,
        summary: String,
        notes: String,
        photo: PhotoEvidenceResult?
    ) {
        val org = activeOrg.value ?: return
        val siteId = _activeSiteId.value ?: _sites.value.firstOrNull()?.id ?: "site_default"
        viewModelScope.launch {
            val res = repository.recordInspection(
                orgId = org.id,
                siteId = siteId,
                assetId = asset.id,
                inspectorName = displayName,
                status = status,
                checklistSummary = summary,
                notes = notes,
                photoLocalPath = photo?.localPath,
                photoSha256 = photo?.sha256,
                memberUids = org.memberUids
            )
            res.onSuccess {
                _statusMessage.value = "Inspection synced to cloud audit log."
            }.onFailure { err ->
                _statusMessage.value = "Saved offline — sync pending (${err.localizedMessage ?: "offline"})"
            }
        }
    }

    fun addMember(memberUid: String, role: OrgRole) {
        val org = activeOrg.value ?: return
        viewModelScope.launch {
            val res = repository.addMemberByUid(org.id, memberUid, role)
            res.onSuccess {
                _statusMessage.value = "Team member added as ${role.labelEn}."
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Could not add member."
            }
        }
    }

    fun updateIndustry(industry: IndustryProfile) {
        val org = activeOrg.value ?: return
        viewModelScope.launch {
            repository.updateOrganizationIndustry(org.id, industry)
        }
    }

    fun cancelAllListeners() {
        orgSubJobs.forEach { it.cancel() }
        orgSubJobs.clear()
        rootJobs.forEach { it.cancel() }
        rootJobs.clear()
    }

    override fun onCleared() {
        cancelAllListeners()
        super.onCleared()
    }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
}
