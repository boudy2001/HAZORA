package com.example.hazora.model

/**
 * Standard Offline Tag Schema:
 * HAZORA|<CATEGORY>|<SUBTYPE>|<BUILDING_ID>|<FLOOR_ID>|<ASSET_OR_ZONE_ID>|<LAST_STATUS>|<LAST_INSPECT_DATE>
 */
data class HazoraTagPayload(
    val rawPayload: String,
    val category: TagCategory,
    val subtype: String,
    val buildingId: String,
    val floorId: String,
    val targetId: String,
    val lastStatus: InspectionStatus,
    val lastInspectDate: String
) {
    companion object {
        fun parse(raw: String): HazoraTagPayload? {
            val parts = raw.trim().split("|")
            if (parts.size < 8 || parts[0] != "HAZORA") return null
            val category = when (parts[1].uppercase()) {
                "ASSET" -> TagCategory.ASSET
                "ZONE" -> TagCategory.ZONE
                "MUSTER" -> TagCategory.MUSTER
                "VISITOR" -> TagCategory.VISITOR
                else -> TagCategory.ASSET
            }
            val status = when (parts[6].uppercase()) {
                "PASS" -> InspectionStatus.PASS
                "WARN" -> InspectionStatus.WARN
                "FAIL" -> InspectionStatus.FAIL
                "ACTIVE" -> InspectionStatus.ACTIVE
                else -> InspectionStatus.PASS
            }
            return HazoraTagPayload(
                rawPayload = raw,
                category = category,
                subtype = parts[2],
                buildingId = parts[3],
                floorId = parts[4],
                targetId = parts[5],
                lastStatus = status,
                lastInspectDate = parts[7]
            )
        }

        fun buildPayload(
            category: TagCategory,
            subtype: String,
            buildingId: String,
            floorId: String,
            targetId: String,
            status: InspectionStatus = InspectionStatus.PASS,
            date: String = "2026-10-31"
        ): String {
            return "HAZORA|${category.name}|$subtype|$buildingId|$floorId|$targetId|${status.name}|$date"
        }
    }
}

enum class TagCategory {
    ASSET, ZONE, MUSTER, VISITOR
}

enum class InspectionStatus {
    PASS, WARN, FAIL, ACTIVE
}

enum class FacilitySector(val title: String, val baseWeight: Float) {
    FIREFIGHTING("Firefighting & Alarm Systems", 0.35f),
    EGRESS("Means of Egress & Escape Routes", 0.35f),
    MEDICAL("Medical & Mechanical Readiness", 0.30f),
    HAZMAT("Hazardous Materials (HazMat)", 0.20f),
    HOUSEKEEPING("General Operations & Housekeeping", 0.15f)
}

enum class FacilityProfile(val label: String, val sectorCount: Int) {
    EDUCATIONAL("Educational / Administrative (3 Core Sectors)", 3),
    INDUSTRIAL("Industrial / Factory (All 5 Sectors)", 5)
}

enum class FacilityPlace(
    val id: String,
    val title: String,
    val shortName: String,
    val description: String
) {
    ALL("ALL", "Whole Facility (Aggregate)", "All Places", "Building 1 Floors 1-3 & Outdoor Muster"),
    FLOOR_1("FL_1", "Building 1 • Floor 1", "Floor 1", "Lobby, Reception, Server Room & Lecture Halls"),
    FLOOR_2("FL_2", "Building 1 • Floor 2", "Floor 2", "Corridor B, Admin Offices, Library & Exit B"),
    FLOOR_3("FL_3", "Building 1 • Floor 3", "Floor 3", "Chemistry Labs, Eyewash & Science Wing"),
    ASSEMBLY_POINTS("OUTDOOR", "Outdoor Assembly Points", "Muster Grounds", "Designated Safe Evacuation Zones AP_01 & AP_02")
}

data class PlaceSummary(
    val place: FacilityPlace,
    val scorePercentage: Int,
    val statusText: String,
    val assetCount: Int,
    val passedCount: Int,
    val warningCount: Int,
    val hasBlockedEgress: Boolean,
    val keyFinding: String
)

data class SafetyAsset(
    val id: String,
    val tagPayload: String,
    val name: String,
    val subtype: String,
    val locationDescription: String,
    val buildingId: String,
    val floorId: String,
    val status: InspectionStatus,
    val lastInspectionDate: String,
    val expiryDate: String,
    val daysUntilExpiry: Int,
    val allowedFireClasses: List<String>,
    val fatalHazards: List<String>,
    val passSteps: List<String>,
    val operationalInstructions: String,
    val pressurePsi: Int = 195,
    val hydrostaticDueDate: String = "2026-11-09"
)

data class Occupant(
    val id: String,
    val name: String,
    val role: String, // Employee, Student, Visitor
    val assignedZone: String,
    val hasPeepMobility: Boolean, // Personal Emergency Evacuation Plan
    val peepDetails: String = "",
    val isSafe: Boolean = false,
    val checkInTime: String? = null,
    val verifiedMethod: String? = null // Reverse QR, Visual Override, Batch Sync, NFC
)

data class InspectionChecklist(
    val assetId: String,
    val isPressureGaugeGreen: Boolean = true,
    val isSafetyPinIntact: Boolean = true,
    val isNozzleClear: Boolean = true,
    val isHydrostaticValid: Boolean = true,
    val isClearAccess: Boolean = true,
    val notes: String = ""
)

data class NearMissReport(
    val id: String,
    val timestamp: String,
    val locationZone: String,
    val category: String,
    val description: String,
    val riskLevel: String, // Low, Medium, High
    val isSynced: Boolean = false
)

data class DistressAlert(
    val id: String,
    val timestamp: String,
    val senderName: String,
    val floorLocation: String,
    val status: String,
    val triageNote: String
)
