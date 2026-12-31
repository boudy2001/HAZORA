package com.example.hazora.data

import android.content.Context
import com.example.R
import com.example.hazora.model.*
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class HazoraFirestoreRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        createConfiguredFirestore(context.applicationContext)
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun safeDocId(prefix: String): String {
        val raw = "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(10)}"
        return raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
    }

    fun observeUserProfile(): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fe = extractFirestoreError(error)
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fe ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun upsertUserPreferences(
        displayName: String,
        email: String,
        photoUrl: String?,
        activeOrgId: String? = null,
        preferredLanguage: String? = null,
        darkModeEnabled: Boolean? = null,
        demoModeEnabled: Boolean? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to displayName.ifBlank { "Safety Officer" }.take(120),
                    "email" to email.take(200).ifBlank { null },
                    "photoUrl" to photoUrl?.take(500),
                    "activeOrgId" to activeOrgId?.take(128),
                    "preferredLanguage" to (preferredLanguage ?: "en"),
                    "darkModeEnabled" to (darkModeEnabled ?: false),
                    "demoModeEnabled" to (demoModeEnabled ?: false),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (activeOrgId != null) updates["activeOrgId"] = activeOrgId.take(128)
                if (preferredLanguage != null) updates["preferredLanguage"] = preferredLanguage
                if (darkModeEnabled != null) updates["darkModeEnabled"] = darkModeEnabled
                if (demoModeEnabled != null) updates["demoModeEnabled"] = demoModeEnabled
                if (displayName.isNotBlank()) updates["displayName"] = displayName.take(120)
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeOrganizations(): Flow<List<Organization>> = flow {
        val uid = requireUserId()
        val path = "organizations"
        emitAll(
            db.collection(path)
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Organization::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fe = extractFirestoreError(error)
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createOrganizationWithInitialSite(
        orgName: String,
        industry: IndustryProfile,
        siteName: String,
        siteAddress: String
    ): Result<Pair<String, String>> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val orgId = safeDocId("org")
        val siteId = safeDocId("site")
        val orgRef = db.collection("organizations").document(orgId)
        return try {
            val cleanOrg = orgName.trim().take(120)
            val cleanSite = siteName.trim().take(120)
            require(cleanOrg.length >= 2) { "Organization name must be at least 2 characters." }
            require(cleanSite.length >= 2) { "Site name must be at least 2 characters." }

            val orgPayload = mapOf(
                "ownerUid" to uid,
                "name" to cleanOrg,
                "industryProfile" to industry.name,
                "planTier" to SaasPlanTier.PRO.name,
                "seatLimit" to SaasPlanTier.PRO.seatLimit,
                "siteLimit" to SaasPlanTier.PRO.siteLimit,
                "memberUids" to listOf(uid),
                "memberRoles" to mapOf(uid to OrgRole.ADMIN.name),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            orgRef.set(orgPayload).await()

            val siteRef = orgRef.collection("sites").document(siteId)
            val sitePayload = mapOf(
                "orgId" to orgId,
                "ownerUid" to uid,
                "name" to cleanSite,
                "address" to siteAddress.trim().take(240),
                "floors" to listOf("FL_1", "FL_2", "FL_3", "OUTDOOR"),
                "memberUids" to listOf(uid),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            siteRef.set(sitePayload).await()

            // Update user's activeOrgId
            db.collection("users").document(uid)
                .update(mapOf("activeOrgId" to orgId, "updatedAt" to FieldValue.serverTimestamp()))
                .await()

            Result.success(orgId to siteId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, orgRef.path)
            Result.failure(e)
        }
    }

    fun observeSites(orgId: String): Flow<List<Site>> = flow {
        val uid = requireUserId()
        require(orgId.isNotBlank())
        val path = "organizations/$orgId/sites"
        emitAll(
            db.collection("organizations").document(orgId).collection("sites")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap -> snap.toObjects(Site::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fe = extractFirestoreError(error)
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun createSite(orgId: String, name: String, address: String, memberUids: List<String>): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val siteId = safeDocId("site")
        val path = "organizations/$orgId/sites/$siteId"
        return try {
            val cleanName = name.trim().take(120)
            require(cleanName.length >= 2) { "Site name too short." }
            val members = (memberUids + uid).distinct().take(50)
            db.document(path).set(
                mapOf(
                    "orgId" to orgId,
                    "ownerUid" to uid,
                    "name" to cleanName,
                    "address" to address.trim().take(240),
                    "floors" to listOf("FL_1", "FL_2", "FL_3", "OUTDOOR"),
                    "memberUids" to members,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(siteId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeAssets(orgId: String): Flow<List<SafetyAssetCloudRecord>> = flow {
        val uid = requireUserId()
        require(orgId.isNotBlank())
        val path = "organizations/$orgId/assets"
        emitAll(
            db.collection("organizations").document(orgId).collection("assets")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap -> snap.toObjects(SafetyAssetCloudRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fe = extractFirestoreError(error)
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun upsertAsset(orgId: String, siteId: String, asset: SafetyAsset, memberUids: List<String>): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanId = asset.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { safeDocId("asset") }
        val docRef = db.collection("organizations").document(orgId).collection("assets").document(cleanId)
        return try {
            val members = (memberUids + uid).distinct().take(50)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = mapOf(
                    "orgId" to orgId,
                    "siteId" to siteId,
                    "floorId" to asset.floorId.take(40),
                    "name" to asset.name.take(140),
                    "subtype" to asset.subtype.take(60),
                    "locationDescription" to asset.locationDescription.take(240),
                    "tagPayload" to asset.tagPayload.take(300),
                    "status" to asset.status.name,
                    "lastInspectionDate" to asset.lastInspectionDate.take(32),
                    "expiryDate" to asset.expiryDate.take(32),
                    "hydrostaticDueDate" to asset.hydrostaticDueDate.take(32),
                    "daysUntilExpiry" to asset.daysUntilExpiry.coerceIn(-3650, 3650),
                    "pressurePsi" to asset.pressurePsi.coerceIn(0, 5000),
                    "allowedFireClasses" to asset.allowedFireClasses.take(10),
                    "fatalHazards" to asset.fatalHazards.take(10),
                    "passSteps" to asset.passSteps.take(10),
                    "operationalInstructions" to asset.operationalInstructions.take(600),
                    "memberUids" to members,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val update = mapOf(
                    "siteId" to siteId,
                    "floorId" to asset.floorId.take(40),
                    "name" to asset.name.take(140),
                    "subtype" to asset.subtype.take(60),
                    "locationDescription" to asset.locationDescription.take(240),
                    "tagPayload" to asset.tagPayload.take(300),
                    "status" to asset.status.name,
                    "lastInspectionDate" to asset.lastInspectionDate.take(32),
                    "expiryDate" to asset.expiryDate.take(32),
                    "hydrostaticDueDate" to asset.hydrostaticDueDate.take(32),
                    "daysUntilExpiry" to asset.daysUntilExpiry.coerceIn(-3650, 3650),
                    "pressurePsi" to asset.pressurePsi.coerceIn(0, 5000),
                    "memberUids" to members,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(update).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteAsset(orgId: String, assetId: String): Result<Unit> {
        val docRef = db.collection("organizations").document(orgId).collection("assets").document(assetId)
        return try {
            requireUserId()
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    fun observeInspections(orgId: String): Flow<List<InspectionRecord>> = flow {
        val uid = requireUserId()
        require(orgId.isNotBlank())
        val path = "organizations/$orgId/inspections"
        emitAll(
            db.collection("organizations").document(orgId).collection("inspections")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap -> snap.toObjects(InspectionRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fe = extractFirestoreError(error)
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun recordInspection(
        orgId: String,
        siteId: String,
        assetId: String,
        inspectorName: String,
        status: InspectionStatus,
        checklistSummary: String,
        notes: String,
        photoLocalPath: String? = null,
        photoSha256: String? = null,
        memberUids: List<String> = emptyList()
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val inspId = safeDocId("insp")
        val path = "organizations/$orgId/inspections/$inspId"
        return try {
            val members = (memberUids + uid).distinct().take(50)
            val cleanStatus = if (status == InspectionStatus.FAIL || status == InspectionStatus.WARN) status.name else "PASS"
            val payload = mapOf(
                "orgId" to orgId,
                "siteId" to siteId,
                "assetId" to assetId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_"),
                "inspectorUid" to uid,
                "inspectorName" to inspectorName.ifBlank { "Safety Inspector" }.take(120),
                "status" to cleanStatus,
                "checklistSummary" to checklistSummary.take(500),
                "notes" to notes.take(1000).ifBlank { null },
                "photoLocalPath" to photoLocalPath?.take(500),
                "photoSha256" to photoSha256?.take(128),
                "memberUids" to members,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.document(path).set(payload).await()

            // Also update the asset's latest status if it exists
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val assetRef = db.collection("organizations").document(orgId).collection("assets")
                .document(assetId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_"))
            if (assetRef.get().await().exists()) {
                val updates = mutableMapOf<String, Any>(
                    "status" to status.name,
                    "lastInspectionDate" to today,
                    "lastInspectorName" to inspectorName.take(120),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (status == InspectionStatus.PASS) updates["daysUntilExpiry"] = 180
                if (!photoLocalPath.isNullOrBlank()) updates["lastPhotoLocalPath"] = photoLocalPath.take(500)
                if (!photoSha256.isNullOrBlank()) updates["lastPhotoSha256"] = photoSha256.take(128)
                assetRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordNearMiss(
        orgId: String,
        siteId: String,
        reporterName: String,
        locationZone: String,
        category: String,
        description: String,
        riskLevel: String,
        photoLocalPath: String? = null,
        photoSha256: String? = null,
        memberUids: List<String> = emptyList()
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val repId = safeDocId("nm")
        val path = "organizations/$orgId/nearMisses/$repId"
        return try {
            val members = (memberUids + uid).distinct().take(50)
            val normRisk = when (riskLevel.uppercase(Locale.US)) {
                "HIGH" -> "HIGH"
                "LOW" -> "LOW"
                else -> "MEDIUM"
            }
            val payload = mapOf(
                "orgId" to orgId,
                "siteId" to siteId,
                "reporterUid" to uid,
                "reporterName" to reporterName.ifBlank { "Warden" }.take(120),
                "locationZone" to locationZone.take(120),
                "category" to category.take(80),
                "description" to description.ifBlank { "Field hazard report" }.take(1000),
                "riskLevel" to normRisk,
                "syncedFlag" to true,
                "photoLocalPath" to photoLocalPath?.take(500),
                "photoSha256" to photoSha256?.take(128),
                "memberUids" to members,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.document(path).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addMemberByUid(
        orgId: String,
        newMemberUid: String,
        role: OrgRole
    ): Result<Unit> {
        val docRef = db.collection("organizations").document(orgId)
        return try {
            requireUserId()
            val cleanUid = newMemberUid.trim()
            require(cleanUid.matches(Regex("^[a-zA-Z0-9_\\-]{4,128}$"))) { "Invalid Member UID format." }
            docRef.update(
                mapOf(
                    "memberUids" to FieldValue.arrayUnion(cleanUid),
                    "memberRoles.$cleanUid" to role.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateOrganizationIndustry(orgId: String, industry: IndustryProfile): Result<Unit> {
        val docRef = db.collection("organizations").document(orgId)
        return try {
            requireUserId()
            docRef.update(
                mapOf(
                    "industryProfile" to industry.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    companion object {
        private fun extractFirestoreError(error: Throwable): FirebaseFirestoreException? =
            generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()

        private fun createConfiguredFirestore(context: Context): FirebaseFirestore {
            val dbId = context.getString(R.string.firestore_database_id)
            val firestore = FirebaseFirestore.getInstance(dbId)
            try {
                // Offline-first persistent disk cache for emergencies
                val settings = FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(
                        PersistentCacheSettings.newBuilder()
                            .setSizeBytes(50L * 1024L * 1024L)
                            .build()
                    )
                    .build()
                firestore.firestoreSettings = settings
            } catch (_: IllegalStateException) {
                // Already initialized with settings
            }
            return firestore
        }
    }
}
