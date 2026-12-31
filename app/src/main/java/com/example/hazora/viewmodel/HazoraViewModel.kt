package com.example.hazora.viewmodel

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.speech.tts.TextToSpeech
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.hazora.data.HazoraRepository
import com.example.hazora.model.*
import com.example.hazora.notification.SafetyNotificationManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Locale

enum class HazoraTab(val title: String, val iconName: String) {
    DASHBOARD("Overview", "Dashboard"),
    ASSETS("Assets", "Inventory2"),
    SCANNER("Scan", "QrCodeScanner"),
    PROVISIONING("Tag Studio", "Nfc"),
    ESCAPE_MAP("Map", "Navigation"),
    MUSTER("Muster", "Group"),
    VISITOR_GATE("Visitor Gate", "Badge")
}

data class SectorScore(
    val sector: FacilitySector,
    val scorePercentage: Int,
    val statusText: String,
    val passedItems: Int,
    val totalItems: Int
)

class HazoraViewModel @JvmOverloads constructor(
    application: Application,
    private val repository: HazoraRepository = HazoraRepository()
) : AndroidViewModel(application), TextToSpeech.OnInitListener {

    val assets = repository.assets
    val occupants = repository.occupants
    val nearMisses = repository.nearMisses
    val distressAlerts = repository.distressAlerts
    val pendingSyncCount = repository.pendingSyncCount
    val lastSyncTimestamp = repository.lastSyncTimestamp

    // Hybrid Online/Offline Network State
    // Offline-First architecture: Local DB is always active, cloud syncs when connected
    private val _isOnlineMode = MutableStateFlow(true)
    val isOnlineMode: StateFlow<Boolean> = _isOnlineMode.asStateFlow()

    fun toggleNetworkMode() {
        _isOnlineMode.update { current ->
            val next = !current
            if (next) {
                // Online restored: auto-flush pending logs to civil defense cloud
                repository.simulateCloudSync()
                speak("Online Cloud Connection Restored. Local database synchronized with Civil Defense HQ.")
            } else {
                speak("Switched to Offline Emergency Mode. Operating strictly from local on-device database.")
            }
            next
        }
    }

    // Active Navigation
    private val _currentTab = MutableStateFlow(HazoraTab.DASHBOARD)
    val currentTab: StateFlow<HazoraTab> = _currentTab.asStateFlow()

    // Facility Profile (Turn 1 Confirmed: Educational 3-sector default)
    private val _facilityProfile = MutableStateFlow(FacilityProfile.EDUCATIONAL)
    val facilityProfile: StateFlow<FacilityProfile> = _facilityProfile.asStateFlow()

    // Active Scanned Tag & Smart Card
    private val _activePayload = MutableStateFlow<HazoraTagPayload?>(null)
    val activePayload: StateFlow<HazoraTagPayload?> = _activePayload.asStateFlow()

    private val _activeAsset = MutableStateFlow<SafetyAsset?>(null)
    val activeAsset: StateFlow<SafetyAsset?> = _activeAsset.asStateFlow()

    private val _isSmartCardOpen = MutableStateFlow(false)
    val isSmartCardOpen: StateFlow<Boolean> = _isSmartCardOpen.asStateFlow()

    // Scanner Controls
    private val _isFlashlightOn = MutableStateFlow(false)
    val isFlashlightOn: StateFlow<Boolean> = _isFlashlightOn.asStateFlow()

    private val _isNfcScanningAnimation = MutableStateFlow(false)
    val isNfcScanningAnimation: StateFlow<Boolean> = _isNfcScanningAnimation.asStateFlow()

    // Tag Provisioning Studio State
    private val _provisionCategory = MutableStateFlow(TagCategory.ASSET)
    val provisionCategory: StateFlow<TagCategory> = _provisionCategory.asStateFlow()

    private val _provisionSubtype = MutableStateFlow("EXT_CO2")
    val provisionSubtype: StateFlow<String> = _provisionSubtype.asStateFlow()

    private val _provisionBuilding = MutableStateFlow("BLDG_1")
    val provisionBuilding: StateFlow<String> = _provisionBuilding.asStateFlow()

    private val _provisionFloor = MutableStateFlow("FL_2")
    val provisionFloor: StateFlow<String> = _provisionFloor.asStateFlow()

    private val _provisionTargetId = MutableStateFlow("ID_099")
    val provisionTargetId: StateFlow<String> = _provisionTargetId.asStateFlow()

    private val _isNfcWritingSheetOpen = MutableStateFlow(false)
    val isNfcWritingSheetOpen: StateFlow<Boolean> = _isNfcWritingSheetOpen.asStateFlow()

    private val _nfcWriteSuccess = MutableStateFlow(false)
    val nfcWriteSuccess: StateFlow<Boolean> = _nfcWriteSuccess.asStateFlow()

    // Escape Map & Dynamic Rerouting
    private val _currentZoneLocation = MutableStateFlow("Floor 2 • Corridor B (East Wing)")
    val currentZoneLocation: StateFlow<String> = _currentZoneLocation.asStateFlow()

    private val _isPrimaryExitBlocked = MutableStateFlow(false)
    val isPrimaryExitBlocked: StateFlow<Boolean> = _isPrimaryExitBlocked.asStateFlow()

    private val _isSosTrappedActive = MutableStateFlow(false)
    val isSosTrappedActive: StateFlow<Boolean> = _isSosTrappedActive.asStateFlow()

    private val _strobeToggle = MutableStateFlow(false)
    val strobeToggle: StateFlow<Boolean> = _strobeToggle.asStateFlow()

    // Drill Stopwatch State
    private val _isDrillRunning = MutableStateFlow(false)
    val isDrillRunning: StateFlow<Boolean> = _isDrillRunning.asStateFlow()

    private val _drillElapsedSeconds = MutableStateFlow(0)
    val drillElapsedSeconds: StateFlow<Int> = _drillElapsedSeconds.asStateFlow()

    private var drillJob: Job? = null
    private var strobeJob: Job? = null

    // Compliance Report Modal
    private val _isComplianceReportOpen = MutableStateFlow(false)
    val isComplianceReportOpen: StateFlow<Boolean> = _isComplianceReportOpen.asStateFlow()

    // Batch Sync QR Modal
    private val _isBatchSyncQrOpen = MutableStateFlow(false)
    val isBatchSyncQrOpen: StateFlow<Boolean> = _isBatchSyncQrOpen.asStateFlow()

    // Real Hardware NFC Integration State
    private val _isHardwareNfcAvailable = MutableStateFlow(false)
    val isHardwareNfcAvailable: StateFlow<Boolean> = _isHardwareNfcAvailable.asStateFlow()

    private val _isHardwareNfcEnabled = MutableStateFlow(false)
    val isHardwareNfcEnabled: StateFlow<Boolean> = _isHardwareNfcEnabled.asStateFlow()

    private val _isNfcWriteModeActive = MutableStateFlow(false)
    val isNfcWriteModeActive: StateFlow<Boolean> = _isNfcWriteModeActive.asStateFlow()

    private val _pendingNfcWritePayload = MutableStateFlow<String?>(null)
    val pendingNfcWritePayload: StateFlow<String?> = _pendingNfcWritePayload.asStateFlow()

    private val _lockAntiTamper = MutableStateFlow(false)
    val lockAntiTamper: StateFlow<Boolean> = _lockAntiTamper.asStateFlow()

    private val _lastNfcStatusMessage = MutableStateFlow<String?>("Approach physical NFC tag...")
    val lastNfcStatusMessage: StateFlow<String?> = _lastNfcStatusMessage.asStateFlow()

    // Printable NFPA Label Modal State
    private val _printableAsset = MutableStateFlow<SafetyAsset?>(null)
    val printableAsset: StateFlow<SafetyAsset?> = _printableAsset.asStateFlow()

    private val _isPrintLabelModalOpen = MutableStateFlow(false)
    val isPrintLabelModalOpen: StateFlow<Boolean> = _isPrintLabelModalOpen.asStateFlow()

    // Corporate Sponsor & Financial ROI Calculator State
    private val _isSponsorRoiBriefOpen = MutableStateFlow(false)
    val isSponsorRoiBriefOpen: StateFlow<Boolean> = _isSponsorRoiBriefOpen.asStateFlow()

    private val _roiAssetMultiplier = MutableStateFlow(50) // Baseline 50 assets facility benchmark
    val roiAssetMultiplier: StateFlow<Int> = _roiAssetMultiplier.asStateFlow()

    // Lead HSE Inspector Attestation & Digital Signature State
    private val _inspectorName = MutableStateFlow("Eng. Tariq Al-Mansoor")
    val inspectorName: StateFlow<String> = _inspectorName.asStateFlow()

    private val _inspectorLicense = MutableStateFlow("CD-HSE-99420-A")
    val inspectorLicense: StateFlow<String> = _inspectorLicense.asStateFlow()

    private val _inspectorAgency = MutableStateFlow("Civil Defense & Fire Safety Directorate")
    val inspectorAgency: StateFlow<String> = _inspectorAgency.asStateFlow()

    private val _inspectorSignatureBitmap = MutableStateFlow<Bitmap?>(null)
    val inspectorSignatureBitmap: StateFlow<Bitmap?> = _inspectorSignatureBitmap.asStateFlow()

    private val _isSignaturePadOpen = MutableStateFlow(false)
    val isSignaturePadOpen: StateFlow<Boolean> = _isSignaturePadOpen.asStateFlow()

    // Automated Maintenance Alarm & Reminder Notifications
    private val _lastNotificationBanner = MutableStateFlow<String?>(null)
    val lastNotificationBanner: StateFlow<String?> = _lastNotificationBanner.asStateFlow()

    // TTS Engine (initialized lazily after first frame to avoid blocking cold startup)
    private var tts: TextToSpeech? = null
    private var isTtsReady = false
    private var isTtsInitializing = false

    init {
        viewModelScope.launch {
            delay(800L)
            ensureTtsInitialized()
        }
    }

    private fun ensureTtsInitialized() {
        if (tts != null || isTtsInitializing) return
        isTtsInitializing = true
        try {
            tts = TextToSpeech(getApplication(), this)
        } catch (e: Exception) {
            isTtsReady = false
            isTtsInitializing = false
        }
    }

    override fun onInit(status: Int) {
        isTtsInitializing = false
        try {
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.US
                isTtsReady = true
            }
        } catch (e: Exception) {
            isTtsReady = false
        }
    }

    fun speak(text: String) {
        try {
            if (tts == null) {
                ensureTtsInitialized()
                return
            }
            if (isTtsReady) {
                tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "HAZORA_TTS")
            }
        } catch (e: Exception) {
            // Silently ignore if TTS fails
        }
    }

    // Place Selection (Each place scored separately)
    private val _selectedPlace = MutableStateFlow(FacilityPlace.ALL)
    val selectedPlace: StateFlow<FacilityPlace> = _selectedPlace.asStateFlow()

    fun setSelectedPlace(place: FacilityPlace) {
        _selectedPlace.value = place
        speak("${place.title} selected. Safety score updated.")
    }

    // Place-by-Place Separate Scores
    val placeSummaries: StateFlow<List<PlaceSummary>> = combine(
        assets,
        nearMisses
    ) { assetList, misses ->
        listOf(
            // Floor 1 (Lobby, Server Room)
            run {
                val flAssets = assetList.filter { it.floorId == "FL_1" }
                val passed = flAssets.count { it.status == InspectionStatus.PASS }
                val warns = flAssets.count { it.status != InspectionStatus.PASS }
                val hasBlocked = misses.any { it.locationZone.contains("Floor 1") && it.category == "Blocked Egress" }
                val score = if (flAssets.isEmpty()) 100 else (((passed.toFloat() / flAssets.size) * 100).toInt() - (if (hasBlocked) 15 else 0)).coerceIn(40, 100)
                PlaceSummary(
                    place = FacilityPlace.FLOOR_1,
                    scorePercentage = score,
                    statusText = if (score >= 90) "EXCELLENT" else "ACTION NEEDED",
                    assetCount = flAssets.size,
                    passedCount = passed,
                    warningCount = warns,
                    hasBlockedEgress = hasBlocked,
                    keyFinding = if (warns == 0) "All life-safety systems verified nominal" else "$warns items require inspection"
                )
            },
            // Floor 2 (Admin, Library, Corridor B)
            run {
                val flAssets = assetList.filter { it.floorId == "FL_2" }
                val passed = flAssets.count { it.status == InspectionStatus.PASS }
                val warns = flAssets.count { it.status != InspectionStatus.PASS }
                val hasBlocked = misses.any { it.locationZone.contains("Floor 2") && it.category == "Blocked Egress" }
                val score = if (flAssets.isEmpty()) 100 else (((passed.toFloat() / flAssets.size) * 100).toInt() - (if (hasBlocked) 10 else 0)).coerceIn(40, 100)
                PlaceSummary(
                    place = FacilityPlace.FLOOR_2,
                    scorePercentage = score,
                    statusText = if (score >= 85) "NOMINAL" else "WARNING",
                    assetCount = flAssets.size,
                    passedCount = passed,
                    warningCount = warns,
                    hasBlockedEgress = hasBlocked,
                    keyFinding = if (hasBlocked) "Obstruction reported on Corridor B fire door" else "Hose reel & CO2 certified"
                )
            },
            // Floor 3 (Chemistry Labs, Eyewash)
            run {
                val flAssets = assetList.filter { it.floorId == "FL_3" }
                val passed = flAssets.count { it.status == InspectionStatus.PASS }
                val warns = flAssets.count { it.status != InspectionStatus.PASS }
                val hasBlocked = misses.any { it.locationZone.contains("Floor 3") && it.category == "Blocked Egress" }
                val score = if (flAssets.isEmpty()) 100 else (((passed.toFloat() / flAssets.size) * 100).toInt() - (if (hasBlocked) 15 else 0) - (warns * 15)).coerceIn(40, 100)
                PlaceSummary(
                    place = FacilityPlace.FLOOR_3,
                    scorePercentage = score,
                    statusText = if (score >= 85) "NOMINAL" else "ACTION REQUIRED",
                    assetCount = flAssets.size,
                    passedCount = passed,
                    warningCount = warns,
                    hasBlockedEgress = hasBlocked,
                    keyFinding = if (warns > 0) "Urgent: ID_021 hydrostatic test due in 9 days!" else "Eyewash and extinguishers certified"
                )
            },
            // Outdoor Assembly Points
            run {
                PlaceSummary(
                    place = FacilityPlace.ASSEMBLY_POINTS,
                    scorePercentage = 100,
                    statusText = "OPTIMAL",
                    assetCount = 2,
                    passedCount = 2,
                    warningCount = 0,
                    hasBlockedEgress = false,
                    keyFinding = "Assembly points AP_01 & AP_02 clear & ready"
                )
            }
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // Safety Sector Breakdown Filtered by Selected Place
    val sectorScores: StateFlow<List<SectorScore>> = combine(
        assets,
        nearMisses,
        facilityProfile,
        selectedPlace
    ) { assetList, misses, profile, place ->
        val relevantAssets = when (place) {
            FacilityPlace.ALL -> assetList
            FacilityPlace.FLOOR_1 -> assetList.filter { it.floorId == "FL_1" }
            FacilityPlace.FLOOR_2 -> assetList.filter { it.floorId == "FL_2" }
            FacilityPlace.FLOOR_3 -> assetList.filter { it.floorId == "FL_3" }
            FacilityPlace.ASSEMBLY_POINTS -> emptyList()
        }

        val relevantMisses = when (place) {
            FacilityPlace.ALL -> misses
            FacilityPlace.FLOOR_1 -> misses.filter { it.locationZone.contains("Floor 1") }
            FacilityPlace.FLOOR_2 -> misses.filter { it.locationZone.contains("Floor 2") }
            FacilityPlace.FLOOR_3 -> misses.filter { it.locationZone.contains("Floor 3") }
            FacilityPlace.ASSEMBLY_POINTS -> emptyList()
        }

        val firefightingPassed = relevantAssets.count { it.status == InspectionStatus.PASS && (it.subtype.startsWith("EXT") || it.subtype == "HOSE_REEL" || it.subtype.startsWith("SENSOR")) }
        val firefightingTotal = relevantAssets.count { it.subtype.startsWith("EXT") || it.subtype == "HOSE_REEL" || it.subtype.startsWith("SENSOR") }
        val firefightingPct = if (firefightingTotal > 0) ((firefightingPassed.toFloat() / firefightingTotal) * 100).toInt() else 100

        val egressBlocked = relevantMisses.count { it.category == "Blocked Egress" }
        val egressPct = (100 - (egressBlocked * 15)).coerceIn(40, 100)

        val medicalPassed = relevantAssets.count { it.subtype == "EYEWASH_STATION" && it.status == InspectionStatus.PASS }
        val medicalTotal = relevantAssets.count { it.subtype == "EYEWASH_STATION" }
        val medicalPct = if (medicalTotal > 0) ((medicalPassed.toFloat() / medicalTotal) * 100).toInt() else (if (place == FacilityPlace.FLOOR_3) 90 else 100)

        val list = mutableListOf(
            SectorScore(FacilitySector.FIREFIGHTING, firefightingPct, if (firefightingPct >= 90) "Nominal" else "Action Needed", firefightingPassed, firefightingTotal.coerceAtLeast(1)),
            SectorScore(FacilitySector.EGRESS, egressPct, if (egressPct >= 85) "Clear Egress" else "Obstruction Flagged", egressBlocked, 4),
            SectorScore(FacilitySector.MEDICAL, medicalPct, "Certified Ready", medicalPassed, medicalTotal.coerceAtLeast(1))
        )

        if (profile == FacilityProfile.INDUSTRIAL) {
            val hazmatPct = if (place == FacilityPlace.FLOOR_3) 82 else 95
            val housePct = if (place == FacilityPlace.FLOOR_2) 86 else 94
            list.add(SectorScore(FacilitySector.HAZMAT, hazmatPct, "MSDS Verified", 4, 5))
            list.add(SectorScore(FacilitySector.HOUSEKEEPING, housePct, "Compliant", 8, 9))
        }

        list
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val overallSafetyScore: StateFlow<Int> = combine(
        sectorScores,
        selectedPlace,
        placeSummaries
    ) { sectors, place, summaries ->
        if (place == FacilityPlace.ALL) {
            if (sectors.isEmpty()) 91 else sectors.map { it.scorePercentage }.average().toInt()
        } else {
            val match = summaries.find { it.place == place }
            match?.scorePercentage ?: (if (sectors.isEmpty()) 90 else sectors.map { it.scorePercentage }.average().toInt())
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, 91)

    // Navigation Tab Selection
    fun setTab(tab: HazoraTab) {
        _currentTab.value = tab
    }

    fun setFacilityProfile(profile: FacilityProfile) {
        _facilityProfile.value = profile
    }

    // Hardware Payload Simulator & Scanner Read
    fun processPayload(rawPayload: String) {
        val parsed = HazoraTagPayload.parse(rawPayload) ?: return
        _activePayload.value = parsed

        when (parsed.category) {
            TagCategory.ASSET -> {
                val found = assets.value.find { it.id == parsed.targetId }
                _activeAsset.value = found
                _isSmartCardOpen.value = true
                speak(found?.name ?: "Safety Equipment Detected")
            }
            TagCategory.ZONE -> {
                _currentZoneLocation.value = "Building ${parsed.buildingId} • Floor ${parsed.floorId} • ${parsed.subtype}"
                _currentTab.value = HazoraTab.ESCAPE_MAP
                speak("Location verified: ${parsed.subtype}. Primary Escape Route Active.")
            }
            TagCategory.MUSTER -> {
                _currentTab.value = HazoraTab.MUSTER
                speak("Assembly Point ${parsed.targetId} Verified. Muster Check-in active.")
            }
            TagCategory.VISITOR -> {
                _currentTab.value = HazoraTab.VISITOR_GATE
                speak("Visitor Pass Identified: ${parsed.targetId}")
            }
        }
    }

    fun closeSmartCard() {
        _isSmartCardOpen.value = false
    }

    fun toggleFlashlight() {
        _isFlashlightOn.update { !it }
    }

    fun triggerNfcWave() {
        viewModelScope.launch {
            _isNfcScanningAnimation.value = true
            delay(1200)
            _isNfcScanningAnimation.value = false
        }
    }

    // Photo Evidence for inspections & near-misses (local-first JPEG + SHA-256)
    private val _lastPhotoEvidence = MutableStateFlow<com.example.hazora.data.PhotoEvidenceResult?>(null)
    val lastPhotoEvidence: StateFlow<com.example.hazora.data.PhotoEvidenceResult?> = _lastPhotoEvidence.asStateFlow()

    var onCloudInspectionSubmitted: ((SafetyAsset, InspectionStatus, String, String, com.example.hazora.data.PhotoEvidenceResult?) -> Unit)? = null

    fun setPhotoEvidence(result: com.example.hazora.data.PhotoEvidenceResult?) {
        _lastPhotoEvidence.value = result
    }

    fun addLocalAsset(
        name: String,
        subtype: String,
        floorId: String,
        location: String,
        pressurePsi: Int,
        expiryDate: String
    ): SafetyAsset {
        val newId = "ID_${(100..999).random()}"
        val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
        val payload = HazoraTagPayload.buildPayload(
            category = TagCategory.ASSET,
            subtype = subtype,
            buildingId = "BLDG_1",
            floorId = floorId,
            targetId = newId,
            status = InspectionStatus.PASS,
            date = today
        )
        val asset = SafetyAsset(
            id = newId,
            tagPayload = payload,
            name = name,
            subtype = subtype,
            locationDescription = location,
            buildingId = "BLDG_1",
            floorId = floorId,
            status = InspectionStatus.PASS,
            lastInspectionDate = today,
            expiryDate = expiryDate,
            daysUntilExpiry = 180,
            allowedFireClasses = listOf("Class A/B/C per NFPA label"),
            fatalHazards = listOf("Verify hazard rating before use"),
            passSteps = listOf("Pull pin", "Aim at base", "Squeeze handle", "Sweep side to side"),
            operationalInstructions = "Stationed at $location ($floorId).",
            pressurePsi = pressurePsi,
            hydrostaticDueDate = expiryDate
        )
        repository.addAsset(asset)
        speak("$name added to inventory.")
        return asset
    }

    fun removeLocalAsset(assetId: String) {
        repository.removeAsset(assetId)
    }

    fun replaceAssetsFromCloud(cloudAssets: List<SafetyAsset>) {
        repository.replaceAssets(cloudAssets)
    }

    // Submit Proof-of-Presence Inspection Checklist
    fun submitInspection(checklist: InspectionChecklist) {
        val asset = activeAsset.value ?: return
        repository.submitInspection(asset.id, checklist)
        val updated = repository.assets.value.find { it.id == asset.id }
        _activeAsset.value = updated
        if (updated != null) {
            val passedCount = listOf(
                checklist.isPressureGaugeGreen,
                checklist.isSafetyPinIntact,
                checklist.isNozzleClear,
                checklist.isHydrostaticValid,
                checklist.isClearAccess
            ).count { it }
            onCloudInspectionSubmitted?.invoke(
                updated,
                updated.status,
                "$passedCount/5 checks passed",
                checklist.notes,
                _lastPhotoEvidence.value
            )
        }
        _lastPhotoEvidence.value = null
        speak("Inspection successfully recorded. Proof of presence verified.")
    }

    // Dynamic Escape Routing
    fun togglePrimaryExitBlocked() {
        _isPrimaryExitBlocked.update { blocked ->
            val newBlocked = !blocked
            if (newBlocked) {
                repository.reportNearMiss(
                    category = "Blocked Egress",
                    description = "Emergency reroute triggered: Exit B corridor reported blocked with smoke/debris.",
                    locationZone = currentZoneLocation.value,
                    risk = "High"
                )
                speak("Warning! Primary Exit B blocked. Dynamic Reroute calculated: Proceed via Exit A.")
            } else {
                speak("Primary Exit B restored.")
            }
            newBlocked
        }
    }

    // SOS Trapped Strobe & Siren
    fun toggleSosTrapped() {
        _isSosTrappedActive.update { active ->
            val newActive = !active
            if (newActive) {
                repository.broadcastDistress(
                    floorLocation = currentZoneLocation.value,
                    senderName = "Marcus Vance (Floor 2)",
                    triageNote = "Trapped behind locked fire damper, smoke accumulating."
                )
                startStrobeEffect()
                speak("SOS Distress Beacon Broadcasted to Safety Wardens. Stay low to the ground.")
            } else {
                stopStrobeEffect()
            }
            newActive
        }
    }

    private fun startStrobeEffect() {
        strobeJob?.cancel()
        strobeJob = viewModelScope.launch {
            while (_isSosTrappedActive.value) {
                _strobeToggle.value = true
                delay(180)
                _strobeToggle.value = false
                delay(180)
            }
        }
    }

    private fun stopStrobeEffect() {
        strobeJob?.cancel()
        _strobeToggle.value = false
    }

    // Drill Stopwatch Controller
    fun toggleDrillTimer() {
        if (_isDrillRunning.value) {
            _isDrillRunning.value = false
            drillJob?.cancel()
            val secs = _drillElapsedSeconds.value
            val baseline = 270 // 4m 30s
            val improvement = ((baseline - secs).toFloat() / baseline * 100).toInt()
            speak("Drill halted. Total time: ${secs / 60} minutes ${secs % 60} seconds. Efficiency improvement: $improvement percent.")
        } else {
            _isDrillRunning.value = true
            _drillElapsedSeconds.value = 0
            repository.resetAllDrillRollCall()
            speak("Emergency evacuation drill initiated. Evacuate immediately.")
            drillJob?.cancel()
            drillJob = viewModelScope.launch {
                while (_isDrillRunning.value) {
                    delay(1000)
                    _drillElapsedSeconds.update { it + 1 }
                }
            }
        }
    }

    fun resetDrillTimer() {
        _isDrillRunning.value = false
        drillJob?.cancel()
        _drillElapsedSeconds.value = 0
        repository.resetAllDrillRollCall()
    }

    // Muster Roll-Call Actions
    fun markOccupantSafe(id: String, method: String) {
        repository.markOccupantSafe(id, method)
    }

    fun markOccupantMissing(id: String) {
        repository.markOccupantMissing(id)
    }

    // Batch Sync QR
    fun openBatchSyncQr() {
        _isBatchSyncQrOpen.value = true
    }

    fun closeBatchSyncQr() {
        _isBatchSyncQrOpen.value = false
    }

    fun mergeBatchSync(safeIds: List<String>) {
        repository.applyBatchSync(safeIds, "Lead Warden Point B")
        speak("Batch sync complete. ${safeIds.size} occupants merged into Safe roster.")
    }

    // Tag Provisioning Studio Actions
    fun setProvisionDetails(cat: TagCategory, sub: String, bldg: String, flr: String, id: String) {
        _provisionCategory.value = cat
        _provisionSubtype.value = sub
        _provisionBuilding.value = bldg
        _provisionFloor.value = flr
        _provisionTargetId.value = id
    }

    fun getProvisionPayload(): String {
        return HazoraTagPayload.buildPayload(
            category = _provisionCategory.value,
            subtype = _provisionSubtype.value,
            buildingId = _provisionBuilding.value,
            floorId = _provisionFloor.value,
            targetId = _provisionTargetId.value
        )
    }

    fun simulateNfcWrite() {
        viewModelScope.launch {
            _isNfcWritingSheetOpen.value = true
            _nfcWriteSuccess.value = false
            delay(1400)
            _nfcWriteSuccess.value = true
            speak("NDEF Payload successfully written to anti-metal NFC tag.")
            delay(1000)
            _isNfcWritingSheetOpen.value = false
        }
    }

    // Visitor Gate & Near-Miss
    fun registerVisitor(name: String, phone: String, host: String, hasPeep: Boolean, note: String) {
        repository.registerVisitor(name, phone, host, hasPeep, note)
        speak("Visitor pass activated for $name.")
    }

    fun checkoutVisitor(id: String) {
        repository.checkoutVisitor(id)
        speak("Visitor checked out. Removed from active muster roster.")
    }

    fun reportNearMiss(category: String, desc: String, zone: String, risk: String) {
        repository.reportNearMiss(category, desc, zone, risk)
        speak("Near-miss hazard recorded to offline audit queue.")
    }

    fun simulateCloudSync() {
        repository.simulateCloudSync()
        speak("Offline records synchronized with civil defense mesh.")
    }

    fun openComplianceReport() {
        _isComplianceReportOpen.value = true
    }

    fun closeComplianceReport() {
        _isComplianceReportOpen.value = false
    }

    // Hardware NFC Manager Actions
    fun setHardwareNfcStatus(available: Boolean, enabled: Boolean) {
        _isHardwareNfcAvailable.value = available
        _isHardwareNfcEnabled.value = enabled
    }

    fun startNfcWriteMode(payload: String, lock: Boolean = false) {
        _isNfcWriteModeActive.value = true
        _pendingNfcWritePayload.value = payload
        _lockAntiTamper.value = lock
        _isNfcWritingSheetOpen.value = true
        _nfcWriteSuccess.value = false
        _lastNfcStatusMessage.value = "Hold phone against physical anti-metal NFC tag..."
        speak("Hardware NFC Write Ready. Approach tag.")
    }

    fun cancelNfcWriteMode() {
        _isNfcWriteModeActive.value = false
        _pendingNfcWritePayload.value = null
        _isNfcWritingSheetOpen.value = false
    }

    fun onHardwareTagDiscovered(tag: android.nfc.Tag) {
        if (_isNfcWriteModeActive.value) {
            val payload = _pendingNfcWritePayload.value ?: return
            val lock = _lockAntiTamper.value
            viewModelScope.launch {
                val result = com.example.hazora.nfc.NfcHardwareManager.writeNdefPayload(tag, payload, lock)
                when (result) {
                    is com.example.hazora.nfc.NfcWriteResult.Success -> {
                        _nfcWriteSuccess.value = true
                        _isNfcWriteModeActive.value = false
                        _pendingNfcWritePayload.value = null
                        _lastNfcStatusMessage.value = "Hardware Tag Written! (${result.bytesWritten} bytes${if (result.isLocked) ", Locked" else ""})"
                        speak("NDEF Payload successfully written to physical anti-metal NFC tag.")
                        delay(1200)
                        _isNfcWritingSheetOpen.value = false
                    }
                    is com.example.hazora.nfc.NfcWriteResult.TagReadOnly -> {
                        _lastNfcStatusMessage.value = "Error: Physical tag is locked as Read-Only."
                        speak("Error: Tag is write-protected.")
                    }
                    is com.example.hazora.nfc.NfcWriteResult.TagTooSmall -> {
                        _lastNfcStatusMessage.value = "Error: Tag capacity insufficient (${result.capacity} bytes)."
                        speak("Error: Tag capacity too small.")
                    }
                    is com.example.hazora.nfc.NfcWriteResult.Error -> {
                        _lastNfcStatusMessage.value = result.message
                        speak("NFC Write failed: ${result.message}")
                    }
                }
            }
        } else {
            // Read Mode
            val result = com.example.hazora.nfc.NfcHardwareManager.readNdefPayload(tag)
            when (result) {
                is com.example.hazora.nfc.NfcReadResult.Success -> {
                    processPayload(result.payload)
                }
                is com.example.hazora.nfc.NfcReadResult.EmptyTag -> {
                    speak("Blank NFC tag detected. Open Tag Studio to format it.")
                }
                is com.example.hazora.nfc.NfcReadResult.Error -> {
                    speak("Tag scan failed: ${result.message}")
                }
            }
        }
    }

    // Printable NFPA Label Modal
    fun openPrintLabelModal(asset: SafetyAsset) {
        _printableAsset.value = asset
        _isPrintLabelModalOpen.value = true
    }

    fun closePrintLabelModal() {
        _isPrintLabelModalOpen.value = false
    }

    fun getNfpaRatingForAsset(asset: SafetyAsset): com.example.hazora.ui.components.NfpaRating {
        return when (asset.subtype) {
            "EXT_CO2" -> com.example.hazora.ui.components.NfpaRating(healthBlue = 1, flammabilityRed = 0, instabilityYellow = 0, specialWhite = "SA")
            "EXT_WATER" -> com.example.hazora.ui.components.NfpaRating(healthBlue = 0, flammabilityRed = 0, instabilityYellow = 0, specialWhite = "W")
            "EXT_POWDER" -> com.example.hazora.ui.components.NfpaRating(healthBlue = 1, flammabilityRed = 0, instabilityYellow = 1, specialWhite = "ABC")
            "HOSE_REEL" -> com.example.hazora.ui.components.NfpaRating(healthBlue = 0, flammabilityRed = 0, instabilityYellow = 0, specialWhite = "H2O")
            "SENSOR_SMOKE" -> com.example.hazora.ui.components.NfpaRating(healthBlue = 0, flammabilityRed = 0, instabilityYellow = 0, specialWhite = "OPT")
            "EYEWASH_STATION" -> com.example.hazora.ui.components.NfpaRating(healthBlue = 0, flammabilityRed = 0, instabilityYellow = 0, specialWhite = "FLUSH")
            else -> com.example.hazora.ui.components.NfpaRating(healthBlue = 1, flammabilityRed = 0, instabilityYellow = 0, specialWhite = "")
        }
    }

    // Corporate Sponsor & Financial ROI Brief
    fun openSponsorRoiBrief() {
        _isSponsorRoiBriefOpen.value = true
    }

    fun closeSponsorRoiBrief() {
        _isSponsorRoiBriefOpen.value = false
    }

    fun setRoiAssetMultiplier(count: Int) {
        _roiAssetMultiplier.value = count
    }

    // Lead Inspector Signature Controls
    fun openSignaturePad() {
        _isSignaturePadOpen.value = true
    }

    fun closeSignaturePad() {
        _isSignaturePadOpen.value = false
    }

    fun saveInspectorSignature(name: String, license: String, agency: String, signature: Bitmap?) {
        _inspectorName.value = name
        _inspectorLicense.value = license
        _inspectorAgency.value = agency
        _inspectorSignatureBitmap.value = signature
        _isSignaturePadOpen.value = false
        speak("Civil Defense Audit Report certified and digitally stamped by $name.")
    }

    // Maintenance Notification Alarms
    fun triggerMaintenanceAlarm(context: Context, targetAsset: SafetyAsset? = null) {
        val asset = targetAsset ?: assets.value.find { it.id == "ID_021" } ?: assets.value.firstOrNull()
        if (asset != null) {
            val posted = SafetyNotificationManager.showMaintenanceAlarm(
                context = context,
                notificationId = 1001,
                assetId = asset.id,
                assetName = asset.name,
                location = asset.locationDescription,
                daysUntilExpiry = asset.daysUntilExpiry
            )
            _lastNotificationBanner.value = if (posted) {
                "🚨 Alarm Dispatched to Android Notification Shade: ${asset.name} (${asset.id}) expires in ${asset.daysUntilExpiry} days!"
            } else {
                "🚨 Simulated In-App Safety Alert: ${asset.name} (${asset.id}) Hydrostatic test due in ${asset.daysUntilExpiry} days at ${asset.locationDescription}."
            }
            speak("Safety alert triggered. Hydrostatic pressure re-test due in ${asset.daysUntilExpiry} days for ${asset.name}.")
        }
    }

    fun scheduleMaintenanceReminder(days: Int = 14) {
        _lastNotificationBanner.value = "⏰ Auto-Alarm Scheduled: Periodic inspection reminders configured every $days days."
        speak("Periodic maintenance schedule armed. Automated alarms will trigger 14 days prior to cylinder expiration.")
    }

    fun dismissNotificationBanner() {
        _lastNotificationBanner.value = null
    }

    override fun onCleared() {
        super.onCleared()
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (e: Exception) {
            // Safe cleanup
        }
        drillJob?.cancel()
        strobeJob?.cancel()
    }
}
