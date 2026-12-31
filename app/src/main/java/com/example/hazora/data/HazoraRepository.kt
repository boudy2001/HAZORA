package com.example.hazora.data

import com.example.hazora.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HazoraRepository {

    private val _assets = MutableStateFlow<List<SafetyAsset>>(initialAssets())
    val assets: StateFlow<List<SafetyAsset>> = _assets.asStateFlow()

    private val _occupants = MutableStateFlow<List<Occupant>>(initialOccupants())
    val occupants: StateFlow<List<Occupant>> = _occupants.asStateFlow()

    private val _nearMisses = MutableStateFlow<List<NearMissReport>>(initialNearMisses())
    val nearMisses: StateFlow<List<NearMissReport>> = _nearMisses.asStateFlow()

    private val _distressAlerts = MutableStateFlow<List<DistressAlert>>(emptyList())
    val distressAlerts: StateFlow<List<DistressAlert>> = _distressAlerts.asStateFlow()

    private val _pendingSyncCount = MutableStateFlow(3)
    val pendingSyncCount: StateFlow<Int> = _pendingSyncCount.asStateFlow()

    private val _lastSyncTimestamp = MutableStateFlow<String?>("2026-10-31 08:30 Offline Mode")
    val lastSyncTimestamp: StateFlow<String?> = _lastSyncTimestamp.asStateFlow()

    // 1. Tag Inspection Update & Proof-of-Presence Write-Back
    fun submitInspection(
        assetId: String,
        checklist: InspectionChecklist,
        inspectorId: String = "WARDEN_07"
    ): Boolean {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val isAllPassed = checklist.isPressureGaugeGreen &&
                checklist.isSafetyPinIntact &&
                checklist.isNozzleClear &&
                checklist.isHydrostaticValid &&
                checklist.isClearAccess

        val newStatus = if (isAllPassed) InspectionStatus.PASS else InspectionStatus.WARN

        _assets.update { list ->
            list.map { asset ->
                if (asset.id == assetId) {
                    val updatedPayload = HazoraTagPayload.buildPayload(
                        category = TagCategory.ASSET,
                        subtype = asset.subtype,
                        buildingId = asset.buildingId,
                        floorId = asset.floorId,
                        targetId = asset.id,
                        status = newStatus,
                        date = today
                    )
                    asset.copy(
                        status = newStatus,
                        lastInspectionDate = today,
                        tagPayload = updatedPayload,
                        daysUntilExpiry = if (newStatus == InspectionStatus.PASS) 180 else asset.daysUntilExpiry
                    )
                } else asset
            }
        }

        _pendingSyncCount.update { it + 1 }
        return true
    }

    // 2. Occupant Muster Roll-Call Actions
    fun markOccupantSafe(occupantId: String, method: String) {
        val timeNow = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        _occupants.update { list ->
            list.map { occ ->
                if (occ.id == occupantId) {
                    occ.copy(isSafe = true, checkInTime = timeNow, verifiedMethod = method)
                } else occ
            }
        }
        _pendingSyncCount.update { it + 1 }
    }

    fun markOccupantMissing(occupantId: String) {
        _occupants.update { list ->
            list.map { occ ->
                if (occ.id == occupantId) {
                    occ.copy(isSafe = false, checkInTime = null, verifiedMethod = null)
                } else occ
            }
        }
    }

    fun resetAllDrillRollCall() {
        _occupants.update { list ->
            list.map { it.copy(isSafe = false, checkInTime = null, verifiedMethod = null) }
        }
    }

    fun applyBatchSync(safeIds: List<String>, sourceWarden: String) {
        val timeNow = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        _occupants.update { list ->
            list.map { occ ->
                if (occ.id in safeIds && !occ.isSafe) {
                    occ.copy(isSafe = true, checkInTime = timeNow, verifiedMethod = "Batch QR ($sourceWarden)")
                } else occ
            }
        }
        _pendingSyncCount.update { it + safeIds.size }
    }

    // 3. Visitor Registration & Checkout
    fun registerVisitor(name: String, phone: String, hostDept: String, hasPeep: Boolean, peepNote: String): Occupant {
        val count = _occupants.value.count { it.role == "Visitor" } + 1
        val newVisitor = Occupant(
            id = "VIS_${100 + count}",
            name = name,
            role = "Visitor",
            assignedZone = "Floor 2 ($hostDept)",
            hasPeepMobility = hasPeep,
            peepDetails = if (hasPeep) peepNote.ifEmpty { "Assisted evacuation escort required" } else "",
            isSafe = false
        )
        _occupants.update { it + newVisitor }
        _pendingSyncCount.update { it + 1 }
        return newVisitor
    }

    fun checkoutVisitor(visitorId: String) {
        _occupants.update { list ->
            list.filterNot { it.id == visitorId }
        }
        _pendingSyncCount.update { it + 1 }
    }

    // 4. Near-Miss Hazard Logging
    fun reportNearMiss(category: String, description: String, locationZone: String, risk: String) {
        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
        val newReport = NearMissReport(
            id = "NM-${System.currentTimeMillis() % 10000}",
            timestamp = timestamp,
            locationZone = locationZone,
            category = category,
            description = description,
            riskLevel = risk,
            isSynced = false
        )
        _nearMisses.update { listOf(newReport) + it }
        _pendingSyncCount.update { it + 1 }
    }

    // 5. Trapped SOS Alert Broadcast
    fun broadcastDistress(floorLocation: String, senderName: String, triageNote: String) {
        val timestamp = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        val alert = DistressAlert(
            id = "SOS-${System.currentTimeMillis() % 1000}",
            timestamp = timestamp,
            senderName = senderName,
            floorLocation = floorLocation,
            status = "CRITICAL",
            triageNote = triageNote
        )
        _distressAlerts.update { listOf(alert) + it }
        _pendingSyncCount.update { it + 1 }
    }

    // 6. Simulate Cloud Sync
    fun simulateCloudSync() {
        _pendingSyncCount.value = 0
        _lastSyncTimestamp.value = "Synced via Offline Mesh Relay at ${SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())}"
    }

    // 7. Asset CRUD & Cloud Hydration
    fun addAsset(asset: SafetyAsset) {
        _assets.update { list -> listOf(asset) + list.filterNot { it.id == asset.id } }
        _pendingSyncCount.update { it + 1 }
    }

    fun removeAsset(assetId: String) {
        _assets.update { list -> list.filterNot { it.id == assetId } }
        _pendingSyncCount.update { it + 1 }
    }

    fun replaceAssets(cloudAssets: List<SafetyAsset>) {
        if (cloudAssets.isNotEmpty()) {
            _assets.value = cloudAssets
            _pendingSyncCount.value = 0
            _lastSyncTimestamp.value = "Cloud Synced at ${SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())}"
        }
    }

    companion object {
        private fun initialAssets(): List<SafetyAsset> = listOf(
            SafetyAsset(
                id = "ID_014",
                tagPayload = "HAZORA|ASSET|EXT_CO2|BLDG_1|FL_2|ID_014|PASS|2026-10-24",
                name = "5kg Carbon Dioxide (CO2) Extinguisher",
                subtype = "EXT_CO2",
                locationDescription = "Building 1 • Floor 2 • Corridor East (near Server Lab)",
                buildingId = "BLDG_1",
                floorId = "FL_2",
                status = InspectionStatus.PASS,
                lastInspectionDate = "2026-10-24",
                expiryDate = "2027-04-24",
                daysUntilExpiry = 175,
                allowedFireClasses = listOf(
                    "Class B: Flammable Liquids (Solvents, Fuel, Grease)",
                    "Class C: Flammable Gases (Methane, Propane)",
                    "Electrical Hazard: Energized Switchboards, Server Racks & Computers"
                ),
                fatalHazards = listOf(
                    "ASPHYXIATION HAZARD: Displaces oxygen rapidly in small enclosed rooms!",
                    "FROSTBITE RISK: Discharge horn drops below -70°C; hold insulated handle only!",
                    "NEVER USE ON: Metal fires (Class D) or deep-seated cooking fat without foam"
                ),
                passSteps = listOf(
                    "PULL the safety locking pin and break tamper seal.",
                    "AIM the non-conductive discharge horn at the base of the fire.",
                    "SQUEEZE the operating lever smoothly while standing 2-3 meters back.",
                    "SWEEP the horn firmly side-to-side across the burning liquid base."
                ),
                operationalInstructions = "Optimal for electrical and sensitive IT infrastructure. Leaves zero residue. Vent room immediately after discharge.",
                pressurePsi = 850,
                hydrostaticDueDate = "2028-10-15"
            ),
            SafetyAsset(
                id = "ID_008",
                tagPayload = "HAZORA|ASSET|EXT_WATER|BLDG_1|FL_1|ID_008|PASS|2026-10-24",
                name = "9-Liter Pressurized Water Extinguisher",
                subtype = "EXT_WATER",
                locationDescription = "Building 1 • Floor 1 • Main Reception & Admin Lobby",
                buildingId = "BLDG_1",
                floorId = "FL_1",
                status = InspectionStatus.PASS,
                lastInspectionDate = "2026-10-24",
                expiryDate = "2027-03-12",
                daysUntilExpiry = 132,
                allowedFireClasses = listOf(
                    "Class A: Ordinary Combustibles (Paper, Timber, Textiles, Cardboard)"
                ),
                fatalHazards = listOf(
                    "ELECTROCUTION HAZARD: Conducts lethal high voltage! NEVER use on energized circuits!",
                    "EXPLOSION SPREAD: Liquid boiling splatter if used on burning oil/grease pans!"
                ),
                passSteps = listOf(
                    "PULL pin to release lever locking mechanism.",
                    "AIM spray nozzle at the glowing embers / base of materials.",
                    "SQUEEZE handle continuously to maintain full jet stream.",
                    "SWEEP across burning wood or furniture until completely saturated."
                ),
                operationalInstructions = "Cooling agent designed for deep embers. Always check ceiling panels for hidden ignition.",
                pressurePsi = 195,
                hydrostaticDueDate = "2027-08-20"
            ),
            SafetyAsset(
                id = "ID_021",
                tagPayload = "HAZORA|ASSET|EXT_POWDER|BLDG_1|FL_3|ID_021|WARN|2026-05-10",
                name = "6kg ABC Multi-Purpose Dry Powder Extinguisher",
                subtype = "EXT_POWDER",
                locationDescription = "Building 1 • Floor 3 • Organic Chemistry Laboratory Wing",
                buildingId = "BLDG_1",
                floorId = "FL_3",
                status = InspectionStatus.WARN,
                lastInspectionDate = "2026-05-10",
                expiryDate = "2026-11-09",
                daysUntilExpiry = 9, // Alert! Expiring in 9 days
                allowedFireClasses = listOf(
                    "Class A: Wood, Paper & Textiles",
                    "Class B: Chemical Solvents & Fuel",
                    "Class C: Flammable Gases",
                    "Electrical: Electrical equipment up to 1000V"
                ),
                fatalHazards = listOf(
                    "CORROSIVE PARTICULATE: Destroys sensitive optical instruments and PC motherboards!",
                    "SEVERE INHALATION: Creates choking cloud reducing visibility to near zero indoors."
                ),
                passSteps = listOf(
                    "PULL the plastic safety clip and pull out the pin.",
                    "AIM the nozzle directly toward the leading flame edge.",
                    "SQUEEZE top lever; test short burst before advancing.",
                    "SWEEP broad cloud across the fuel surface to smother oxygen supply."
                ),
                operationalInstructions = "URGENT PREDICTIVE MAINTENANCE: Hydrostatic re-certification due in 9 days (2026-11-09). Replace or re-certify immediately.",
                pressurePsi = 170,
                hydrostaticDueDate = "2026-11-09"
            ),
            SafetyAsset(
                id = "ID_003",
                tagPayload = "HAZORA|ASSET|HOSE_REEL|BLDG_1|FL_2|ID_003|PASS|2026-10-24",
                name = "Continuous Flow 30m Fire Hose Reel Station",
                subtype = "HOSE_REEL",
                locationDescription = "Building 1 • Floor 2 • Central Staircase Egress Vestibule",
                buildingId = "BLDG_1",
                floorId = "FL_2",
                status = InspectionStatus.PASS,
                lastInspectionDate = "2026-10-24",
                expiryDate = "2027-05-01",
                daysUntilExpiry = 182,
                allowedFireClasses = listOf(
                    "Class A: High-volume structural cooling for wood, ceilings, and egress defense"
                ),
                fatalHazards = listOf(
                    "HIGH VOLTAGE ARREST: Ensure Floor 2 electrical breaker is tripped before deployment!",
                    "RECOIL INJURY: Operating at 85+ PSI requires two responders for stability."
                ),
                passSteps = listOf(
                    "ROTATE master isolation valve counter-clockwise 3 full turns.",
                    "PULL hose line smoothly toward the hazard zone with nozzle closed.",
                    "TURN nozzle selector to jet or wide fog shield pattern.",
                    "DIRECT fog shield to push toxic thermal gases back through ventilation."
                ),
                operationalInstructions = "Tested at 90 PSI dynamic flow. Cabinet glass breaker hammer checked.",
                pressurePsi = 90,
                hydrostaticDueDate = "2028-01-10"
            ),
            SafetyAsset(
                id = "ID_088",
                tagPayload = "HAZORA|ASSET|SENSOR_SMOKE|BLDG_1|FL_1|ID_088|PASS|2026-10-24",
                name = "Intelligent Addressable Optical Smoke Detector",
                subtype = "SENSOR_SMOKE",
                locationDescription = "Building 1 • Floor 1 • Core Telecommunications Server Room",
                buildingId = "BLDG_1",
                floorId = "FL_1",
                status = InspectionStatus.PASS,
                lastInspectionDate = "2026-10-24",
                expiryDate = "2027-04-15",
                daysUntilExpiry = 166,
                allowedFireClasses = listOf(
                    "Pre-combustion smoldering detection (PVC, cable insulation, lithium thermal events)"
                ),
                fatalHazards = listOf(
                    "SENSITIVITY LOSS: Never paint or cover optical chamber with plastic dust caps!"
                ),
                passSteps = listOf(
                    "VERIFY pulsating green polling heartbeat LED every 4 seconds.",
                    "APPLY test aerosol or magnet test reed switch for 3 seconds.",
                    "CONFIRM master FACP panel triggers Zone 1 Alarm in under 2.5 seconds.",
                    "RESET addressable loop controller once chamber is cleared."
                ),
                operationalInstructions = "Cleaned with dry micro-compressed air during last quarterly HSE cycle.",
                pressurePsi = 0,
                hydrostaticDueDate = "2029-06-30"
            ),
            SafetyAsset(
                id = "ID_045",
                tagPayload = "HAZORA|ASSET|EYEWASH_STATION|BLDG_1|FL_3|ID_045|PASS|2026-10-24",
                name = "Gravity-Fed Emergency Eye Wash & Drench Shower",
                subtype = "EYEWASH_STATION",
                locationDescription = "Building 1 • Floor 3 • Chemical Synthesis Lab 3B",
                buildingId = "BLDG_1",
                floorId = "FL_3",
                status = InspectionStatus.PASS,
                lastInspectionDate = "2026-10-24",
                expiryDate = "2027-01-15",
                daysUntilExpiry = 76,
                allowedFireClasses = listOf(
                    "Chemical splash decontamination (Acids, Bases, Thermal Corrosives)"
                ),
                fatalHazards = listOf(
                    "CONTAMINATED WATER: Purge weekly to prevent bacterial growth and eye infection!"
                ),
                passSteps = listOf(
                    "PUSH the high-visibility yellow paddle firmly.",
                    "HOLD eyelids wide open with clean fingers.",
                    "FLUSH continuously for a minimum of 15 minutes.",
                    "SEEK immediate medical triage while continuing gentle saline rinse."
                ),
                operationalInstructions = "Meets ANSI Z358.1. Flow rate measured at 20 GPM continuous.",
                pressurePsi = 45,
                hydrostaticDueDate = "2027-10-15"
            )
        )

        private fun initialOccupants(): List<Occupant> = listOf(
            // PEEP Priority Mobility Occupants (Pinned at Top in Orange)
            Occupant(
                id = "EMP_204",
                name = "Marcus Vance",
                role = "Employee",
                assignedZone = "Floor 2 • Room 204",
                hasPeepMobility = true,
                peepDetails = "Wheelchair mobility impairment. Evacuation chair in East Stairwell required.",
                isSafe = false
            ),
            Occupant(
                id = "STU_310",
                name = "Elena Rostova",
                role = "Student",
                assignedZone = "Floor 3 • Chemistry Lab 3B",
                hasPeepMobility = true,
                peepDetails = "Visual impairment. Assigned buddy: Sarah Lin (Lab Tech). Guide dog present.",
                isSafe = false
            ),
            Occupant(
                id = "EMP_118",
                name = "Devante Cole",
                role = "Employee",
                assignedZone = "Floor 2 • Central Library",
                hasPeepMobility = true,
                peepDetails = "Post-knee surgery with crutches. Cannot negotiate rapid stair descent unassisted.",
                isSafe = false
            ),

            // Standard Occupants
            Occupant(
                id = "EMP_001",
                name = "Dr. Aris Thorne",
                role = "Faculty / Lead Warden",
                assignedZone = "Floor 3 • Faculty Offices",
                hasPeepMobility = false,
                isSafe = true,
                checkInTime = "08:14:22",
                verifiedMethod = "Warden Reverse Scan"
            ),
            Occupant(
                id = "EMP_012",
                name = "Sarah Lin",
                role = "Employee",
                assignedZone = "Floor 3 • Chemistry Lab 3B",
                hasPeepMobility = false,
                isSafe = true,
                checkInTime = "08:15:01",
                verifiedMethod = "Visual Physical ID"
            ),
            Occupant(
                id = "STU_042",
                name = "Jason Miller",
                role = "Student",
                assignedZone = "Floor 1 • Lecture Hall A",
                hasPeepMobility = false,
                isSafe = false
            ),
            Occupant(
                id = "STU_043",
                name = "Chloe Bennett",
                role = "Student",
                assignedZone = "Floor 1 • Lecture Hall A",
                hasPeepMobility = false,
                isSafe = false
            ),
            Occupant(
                id = "VIS_101",
                name = "Tariq Al-Mansoor",
                role = "Visitor",
                assignedZone = "Floor 2 • Admin Suite",
                hasPeepMobility = false,
                isSafe = false
            ),
            Occupant(
                id = "EMP_089",
                name = "Maya Patel",
                role = "Employee",
                assignedZone = "Floor 2 • Finance Dept",
                hasPeepMobility = false,
                isSafe = false
            ),
            Occupant(
                id = "EMP_034",
                name = "Kenji Sato",
                role = "Employee",
                assignedZone = "Floor 1 • Server Room",
                hasPeepMobility = false,
                isSafe = false
            ),
            Occupant(
                id = "EMP_002",
                name = "Aisha Morales",
                role = "Safety Warden",
                assignedZone = "Floor 1 • Security Post",
                hasPeepMobility = false,
                isSafe = true,
                checkInTime = "08:12:09",
                verifiedMethod = "NFC Badge Tap"
            ),
            Occupant(
                id = "EMP_055",
                name = "Liam Gallagher",
                role = "Facilities",
                assignedZone = "Floor 2 • Maintenance Corridor",
                hasPeepMobility = false,
                isSafe = false
            )
        )

        private fun initialNearMisses(): List<NearMissReport> = listOf(
            NearMissReport(
                id = "NM-402",
                timestamp = "2026-10-30 14:15",
                locationZone = "Floor 2 • Corridor B",
                category = "Blocked Egress",
                description = "Empty pallet and delivery boxes obstructing secondary fire exit door Exit B.",
                riskLevel = "High",
                isSynced = true
            ),
            NearMissReport(
                id = "NM-401",
                timestamp = "2026-10-28 09:30",
                locationZone = "Floor 3 • Chemistry Lab 3B",
                category = "Chemical Storage",
                description = "Acid solvent cabinet latch not fully locking; secondary containment tray dry.",
                riskLevel = "Medium",
                isSynced = true
            )
        )
    }
}
