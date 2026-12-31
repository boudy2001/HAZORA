package com.example.hazora.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class IndustryProfile(val displayNameEn: String, val displayNameAr: String) {
    EDUCATIONAL("Educational & Campus", "تعليمي وجامعي"),
    INDUSTRIAL("Industrial & Plant", "صناعي ومصانع"),
    COMMERCIAL("Commercial & Offices", "تجاري ومكاتب"),
    HEALTHCARE("Healthcare & Hospitals", "صحي ومستشفيات");

    companion object {
        fun safeValueOf(raw: String?): IndustryProfile =
            entries.firstOrNull { it.name == raw } ?: INDUSTRIAL
    }
}

enum class SaasPlanTier(
    val displayName: String,
    val seatLimit: Int,
    val siteLimit: Int,
    val monthlyPriceUsd: Int
) {
    STARTER("Starter", 15, 2, 49),
    PRO("Pro Compliance", 75, 10, 149),
    ENTERPRISE("Enterprise Multi-Site", 500, 100, 399);

    companion object {
        fun safeValueOf(raw: String?): SaasPlanTier =
            entries.firstOrNull { it.name == raw } ?: PRO
    }
}

enum class OrgRole(val labelEn: String, val labelAr: String) {
    ADMIN("Organization Admin", "مدير المؤسسة"),
    MANAGER("Safety Manager", "مدير السلامة"),
    INSPECTOR("Field Inspector", "مفتش ميداني"),
    VIEWER("Auditor (Read-Only)", "مراجع (قراءة فقط)");

    companion object {
        fun safeValueOf(raw: String?): OrgRole =
            entries.firstOrNull { it.name == raw } ?: INSPECTOR
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val activeOrgId: String = "",
    val preferredLanguage: String = "en",
    val darkModeEnabled: Boolean = false,
    val demoModeEnabled: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Organization(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val name: String = "",
    val industryProfile: String = IndustryProfile.INDUSTRIAL.name,
    val planTier: String = SaasPlanTier.PRO.name,
    val seatLimit: Long = 75L,
    val siteLimit: Long = 10L,
    val memberUids: List<String> = emptyList(),
    val memberRoles: Map<String, String> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Site(
    @DocumentId val id: String = "",
    val orgId: String = "",
    val ownerUid: String = "",
    val name: String = "",
    val address: String = "",
    val floors: List<String> = listOf("FL_1", "FL_2", "FL_3", "OUTDOOR"),
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InspectionRecord(
    @DocumentId val id: String = "",
    val orgId: String = "",
    val siteId: String = "",
    val assetId: String = "",
    val inspectorUid: String = "",
    val inspectorName: String = "",
    val status: String = "PASS",
    val checklistSummary: String = "",
    val notes: String = "",
    val photoLocalPath: String = "",
    val photoSha256: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SafetyAssetCloudRecord(
    @DocumentId val id: String = "",
    val orgId: String = "",
    val siteId: String = "",
    val floorId: String = "FL_1",
    val name: String = "",
    val subtype: String = "EXT_CO2",
    val locationDescription: String = "",
    val tagPayload: String = "",
    val status: String = "PASS",
    val lastInspectionDate: String = "",
    val expiryDate: String = "",
    val hydrostaticDueDate: String = "",
    val daysUntilExpiry: Long = 180L,
    val pressurePsi: Long = 195L,
    val allowedFireClasses: List<String> = emptyList(),
    val fatalHazards: List<String> = emptyList(),
    val passSteps: List<String> = emptyList(),
    val operationalInstructions: String = "",
    val lastPhotoLocalPath: String = "",
    val lastPhotoSha256: String = "",
    val lastInspectorName: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toSafetyAsset(): SafetyAsset = SafetyAsset(
        id = id,
        tagPayload = tagPayload,
        name = name,
        subtype = subtype,
        locationDescription = locationDescription,
        buildingId = siteId,
        floorId = floorId,
        status = InspectionStatus.entries.firstOrNull { it.name == status } ?: InspectionStatus.PASS,
        lastInspectionDate = lastInspectionDate,
        expiryDate = expiryDate,
        daysUntilExpiry = daysUntilExpiry.toInt(),
        allowedFireClasses = allowedFireClasses,
        fatalHazards = fatalHazards,
        passSteps = passSteps,
        operationalInstructions = operationalInstructions,
        pressurePsi = pressurePsi.toInt(),
        hydrostaticDueDate = hydrostaticDueDate
    )
}

@Keep
@IgnoreExtraProperties
data class OccupantCloudRecord(
    @DocumentId val id: String = "",
    val orgId: String = "",
    val siteId: String = "",
    val name: String = "",
    val role: String = "Staff",
    val assignedZone: String = "FL_1",
    val peepMobility: Boolean = false,
    val peepDetails: String = "",
    val safeFlag: Boolean = false,
    val visitorFlag: Boolean = false,
    val checkInTime: String = "",
    val verifiedMethod: String = "",
    val hostName: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toOccupant(): Occupant = Occupant(
        id = id,
        name = name,
        role = role,
        assignedZone = assignedZone,
        hasPeepMobility = peepMobility,
        peepDetails = peepDetails,
        isSafe = safeFlag,
        checkInTime = checkInTime.ifBlank { null },
        verifiedMethod = verifiedMethod.ifBlank { null }
    )
}

sealed interface CloudUiState<out T> {
    data object Loading : CloudUiState<Nothing>
    data class Success<T>(val data: T) : CloudUiState<T>
    data class Error(val message: String) : CloudUiState<Nothing>
}
