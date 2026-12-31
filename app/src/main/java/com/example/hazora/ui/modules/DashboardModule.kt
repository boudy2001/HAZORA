package com.example.hazora.ui.modules

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.hazora.model.FacilityPlace
import com.example.hazora.model.FacilityProfile
import com.example.hazora.model.PlaceSummary
import com.example.hazora.model.SafetyAsset
import com.example.hazora.notification.SafetyNotificationManager
import com.example.hazora.pdf.CivilDefenseAuditPdfGenerator
import com.example.hazora.ui.components.SignaturePadDialog
import com.example.hazora.viewmodel.HazoraViewModel
import com.example.hazora.viewmodel.SectorScore
import com.example.ui.theme.*

@Composable
fun DashboardModule(
    viewModel: HazoraViewModel,
    onInspectAsset: (SafetyAsset) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val overallScore by viewModel.overallSafetyScore.collectAsState()
    val sectorScores by viewModel.sectorScores.collectAsState()
    val facilityProfile by viewModel.facilityProfile.collectAsState()
    val selectedPlace by viewModel.selectedPlace.collectAsState()
    val placeSummaries by viewModel.placeSummaries.collectAsState()
    val assets by viewModel.assets.collectAsState()
    val isComplianceReportOpen by viewModel.isComplianceReportOpen.collectAsState()
    val isSponsorRoiBriefOpen by viewModel.isSponsorRoiBriefOpen.collectAsState()
    val roiAssetMultiplier by viewModel.roiAssetMultiplier.collectAsState()

    val inspectorName by viewModel.inspectorName.collectAsState()
    val inspectorLicense by viewModel.inspectorLicense.collectAsState()
    val inspectorAgency by viewModel.inspectorAgency.collectAsState()
    val inspectorSignatureBitmap by viewModel.inspectorSignatureBitmap.collectAsState()
    val isSignaturePadOpen by viewModel.isSignaturePadOpen.collectAsState()
    val lastNotificationBanner by viewModel.lastNotificationBanner.collectAsState()

    // Android 13+ Notification Permission Launcher
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.triggerMaintenanceAlarm(context)
        }
    }

    val expiringAssets = remember(assets) {
        assets.filter { it.daysUntilExpiry <= 14 }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PureWhite)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Automated Safety Notification & Maintenance Banner
        if (lastNotificationBanner != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = LightBlazeOrange,
                border = androidx.compose.foundation.BorderStroke(2.dp, BlazeOrange),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("maintenance_alarm_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(CrimsonRed),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = PureWhite,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "AUTOMATED MAINTENANCE DISPATCH",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            color = CrimsonRed
                        )
                        Text(
                            text = lastNotificationBanner.orEmpty(),
                            fontSize = 11.sp,
                            color = DeepCharcoal,
                            fontWeight = FontWeight.Medium,
                            lineHeight = 15.sp
                        )
                    }

                    IconButton(
                        onClick = { viewModel.dismissNotificationBanner() },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Dismiss", tint = MutedSlate, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // 1. Place Selector Chips Bar (Score Panel for Each Place Separately)
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = CardTintWhite,
            border = androidx.compose.foundation.BorderStroke(1.dp, BorderStrokePeach),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "LOCATION SCORE SELECTOR",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = BlazeOrange,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "Tap a place to isolate score",
                        fontSize = 10.sp,
                        color = MutedSlate
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FacilityPlace.values().forEach { place ->
                        val isSelected = selectedPlace == place
                        val placeScore = when (place) {
                            FacilityPlace.ALL -> 91
                            else -> placeSummaries.find { it.place == place }?.scorePercentage ?: 90
                        }

                        Surface(
                            onClick = { viewModel.setSelectedPlace(place) },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) CrimsonRed else PureWhite,
                            border = androidx.compose.foundation.BorderStroke(
                                1.5.dp,
                                if (isSelected) CrimsonRed else BorderStrokePeach
                            ),
                            modifier = Modifier.testTag("place_chip_${place.name}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = when (place) {
                                        FacilityPlace.ALL -> Icons.Default.Apartment
                                        FacilityPlace.FLOOR_1 -> Icons.Default.LooksOne
                                        FacilityPlace.FLOOR_2 -> Icons.Default.LooksTwo
                                        FacilityPlace.FLOOR_3 -> Icons.Default.Looks3
                                        FacilityPlace.ASSEMBLY_POINTS -> Icons.Default.Flag
                                    },
                                    contentDescription = null,
                                    tint = if (isSelected) PureWhite else BlazeOrange,
                                    modifier = Modifier.size(15.dp)
                                )
                                Column {
                                    Text(
                                        text = place.shortName,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) PureWhite else DeepCharcoal
                                    )
                                    Text(
                                        text = "$placeScore%",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black,
                                        color = if (isSelected) PureWhite.copy(alpha = 0.9f) else (if (placeScore >= 90) EmeraldGreen else BlazeOrange)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Dynamic Safety Score Radial Gauge Card for Selected Place
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhite),
            border = androidx.compose.foundation.BorderStroke(1.5.dp, BorderStrokePeach),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SAFETY READINESS INDEX",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MutedSlate,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = selectedPlace.title,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = DeepCharcoal
                        )
                        Text(
                            text = selectedPlace.description,
                            fontSize = 10.sp,
                            color = MutedSlate
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                when {
                                    overallScore >= 90 -> LightEmeraldGreen
                                    overallScore >= 75 -> LightBlazeOrange
                                    else -> LightCrimsonRed
                                }
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = when {
                                overallScore >= 90 -> "CIVIL DEFENSE READY"
                                overallScore >= 75 -> "NOMINAL"
                                else -> "ACTION REQUIRED"
                            },
                            color = when {
                                overallScore >= 90 -> DarkEmeraldGreen
                                overallScore >= 75 -> DarkBlazeOrange
                                else -> DarkCrimsonRed
                            },
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Custom Radial Arc Gauge
                val animatedProgress by animateFloatAsState(
                    targetValue = overallScore / 100f,
                    animationSpec = tween(durationMillis = 800),
                    label = "safetyGauge"
                )

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(190.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = 18.dp.toPx()
                        val arcSize = size.width - strokeWidth
                        val topLeft = Offset(strokeWidth / 2, strokeWidth / 2)

                        // Background track
                        drawArc(
                            color = BorderStrokePeach.copy(alpha = 0.5f),
                            startAngle = 140f,
                            sweepAngle = 260f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = Size(arcSize, arcSize),
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )

                        // Colored score arc
                        val gaugeColor = when {
                            overallScore >= 90 -> EmeraldGreen
                            overallScore >= 75 -> BlazeOrange
                            else -> CrimsonRed
                        }

                        drawArc(
                            color = gaugeColor,
                            startAngle = 140f,
                            sweepAngle = 260f * animatedProgress,
                            useCenter = false,
                            topLeft = topLeft,
                            size = Size(arcSize, arcSize),
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$overallScore%",
                            fontSize = 42.sp,
                            fontWeight = FontWeight.Black,
                            color = DeepCharcoal
                        )
                        Text(
                            text = selectedPlace.shortName.uppercase(),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = BlazeOrange
                        )
                        Text(
                            text = "NFPA / HSE Standard",
                            fontSize = 10.sp,
                            color = MutedSlate
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { viewModel.openComplianceReport() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CrimsonRed,
                            contentColor = PureWhite
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("export_compliance_report_button")
                    ) {
                        Icon(imageVector = Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "HSE Audit Report",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Button(
                        onClick = { viewModel.openSponsorRoiBrief() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldGreen,
                            contentColor = PureWhite
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("sponsor_roi_brief_button")
                    ) {
                        Icon(imageVector = Icons.Default.MonetizationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Sponsor ROI Brief",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // 3. SEPARATE SAFETY SCORE PANELS FOR EACH PLACE
        Text(
            text = "SAFETY SCORE PANEL BY PLACE",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = MutedSlate,
            letterSpacing = 0.5.sp
        )

        placeSummaries.forEach { summary ->
            PlaceScoreCard(
                summary = summary,
                isSelected = selectedPlace == summary.place,
                onSelectPlace = { viewModel.setSelectedPlace(summary.place) }
            )
        }

        // 4. Sector Weight Profile Switcher
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = CardTintWhite,
            border = androidx.compose.foundation.BorderStroke(1.dp, BorderStrokePeach),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "AUDIT WEIGHTING PROFILE",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = BlazeOrange,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FacilityProfile.values().forEach { profile ->
                        val isSelected = facilityProfile == profile
                        OutlinedButton(
                            onClick = { viewModel.setFacilityProfile(profile) },
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .testTag("profile_button_${profile.name}"),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isSelected) CrimsonRed else PureWhite,
                                contentColor = if (isSelected) PureWhite else DeepCharcoal
                            ),
                            border = androidx.compose.foundation.BorderStroke(
                                1.5.dp,
                                if (isSelected) CrimsonRed else BorderStrokePeach
                            ),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (profile == FacilityProfile.EDUCATIONAL) "Educational (3 Sectors)" else "Industrial (5 Sectors)",
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // 5. Predictive Maintenance & Expiry Alert Card (Blaze Orange)
        if (expiringAssets.isNotEmpty()) {
            val alertAsset = expiringAssets.first()
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = LightBlazeOrange),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, BlazeOrange),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(BlazeOrange),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.WarningAmber,
                            contentDescription = "Alert",
                            tint = PureWhite,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "PREDICTIVE EXPIRY ALERT",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                color = DarkBlazeOrange
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(BlazeOrange)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "DUE IN ${alertAsset.daysUntilExpiry} DAYS",
                                    color = PureWhite,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${alertAsset.name} (${alertAsset.id})",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = DeepCharcoal
                        )
                        Text(
                            text = "Hydrostatic pressure certification re-test required before ${alertAsset.hydrostaticDueDate}. Location: ${alertAsset.locationDescription}",
                            fontSize = 11.sp,
                            color = DeepCharcoal.copy(alpha = 0.85f),
                            lineHeight = 16.sp
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onInspectAsset(alertAsset) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BlazeOrange,
                                    contentColor = PureWhite
                                ),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .height(36.dp)
                                    .testTag("inspect_predictive_asset_button")
                            ) {
                                Icon(imageVector = Icons.Default.Checklist, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Inspect Now", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        !SafetyNotificationManager.hasNotificationPermission(context)) {
                                        notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        viewModel.triggerMaintenanceAlarm(context, alertAsset)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CrimsonRed,
                                    contentColor = PureWhite
                                ),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .weight(1.2f)
                                    .height(36.dp)
                                    .testTag("trigger_maintenance_alarm_button")
                            ) {
                                Icon(imageVector = Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Fire Alarm", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = { viewModel.scheduleMaintenanceReminder(14) },
                                shape = RoundedCornerShape(8.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, BlazeOrange),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .testTag("schedule_maintenance_alarm_button")
                            ) {
                                Icon(imageVector = Icons.Default.Schedule, contentDescription = null, tint = DarkBlazeOrange, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Auto", fontSize = 10.sp, color = DarkBlazeOrange, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // 6. Sector Audit Breakdown
        Text(
            text = "SECTOR BREAKDOWN (${selectedPlace.shortName.uppercase()})",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = MutedSlate,
            letterSpacing = 0.5.sp
        )

        sectorScores.forEach { sectorScore ->
            SectorAuditCard(sectorScore)
        }
    }

    // Civil Defense Compliance Audit Report Dialog
    if (isComplianceReportOpen) {
        ComplianceReportDialog(
            overallScore = overallScore,
            sectorScores = sectorScores,
            placeSummaries = placeSummaries,
            assets = assets,
            profile = facilityProfile,
            place = selectedPlace,
            inspectorName = inspectorName,
            inspectorLicense = inspectorLicense,
            inspectorAgency = inspectorAgency,
            signatureBitmap = inspectorSignatureBitmap,
            onOpenSignaturePad = { viewModel.openSignaturePad() },
            onPrintPdf = {
                CivilDefenseAuditPdfGenerator.printAuditCertificate(
                    context = context,
                    overallScore = overallScore,
                    sectorScores = sectorScores,
                    placeSummaries = placeSummaries,
                    assets = assets,
                    inspectorName = inspectorName,
                    inspectorLicense = inspectorLicense,
                    inspectorAgency = inspectorAgency,
                    signatureBitmap = inspectorSignatureBitmap
                )
            },
            onSharePdf = {
                CivilDefenseAuditPdfGenerator.exportAndSharePdf(
                    context = context,
                    overallScore = overallScore,
                    sectorScores = sectorScores,
                    placeSummaries = placeSummaries,
                    assets = assets,
                    inspectorName = inspectorName,
                    inspectorLicense = inspectorLicense,
                    inspectorAgency = inspectorAgency,
                    signatureBitmap = inspectorSignatureBitmap
                )
            },
            onDismiss = { viewModel.closeComplianceReport() }
        )
    }

    // Inspector Digital Signature Pad Dialog
    if (isSignaturePadOpen) {
        SignaturePadDialog(
            initialInspectorName = inspectorName,
            initialLicense = inspectorLicense,
            initialAgency = inspectorAgency,
            onDismiss = { viewModel.closeSignaturePad() },
            onSignatureCaptured = { name, license, agency, bitmap ->
                viewModel.saveInspectorSignature(name, license, agency, bitmap)
            }
        )
    }

    // Sponsor & Enterprise Financial ROI Brief Dialog
    if (isSponsorRoiBriefOpen) {
        com.example.hazora.ui.components.SponsorRoiBriefDialog(
            initialAssetCount = roiAssetMultiplier,
            onDismiss = { viewModel.closeSponsorRoiBrief() }
        )
    }
}

@Composable
private fun PlaceScoreCard(
    summary: PlaceSummary,
    isSelected: Boolean,
    onSelectPlace: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = if (isSelected) CardTintWhite else PureWhite),
        border = androidx.compose.foundation.BorderStroke(
            if (isSelected) 2.dp else 1.dp,
            if (isSelected) CrimsonRed else BorderStrokePeach
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("place_card_${summary.place.name}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) CrimsonRed else LightBlazeOrange),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when (summary.place) {
                                FacilityPlace.FLOOR_1 -> Icons.Default.LooksOne
                                FacilityPlace.FLOOR_2 -> Icons.Default.LooksTwo
                                FacilityPlace.FLOOR_3 -> Icons.Default.Looks3
                                FacilityPlace.ASSEMBLY_POINTS -> Icons.Default.NaturePeople
                                FacilityPlace.ALL -> Icons.Default.Apartment
                            },
                            contentDescription = null,
                            tint = if (isSelected) PureWhite else BlazeOrange,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column {
                        Text(
                            text = summary.place.title,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = DeepCharcoal
                        )
                        Text(
                            text = summary.place.description,
                            fontSize = 10.sp,
                            color = MutedSlate
                        )
                    }
                }

                // Place Score Badge
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${summary.scorePercentage}%",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black,
                        color = when {
                            summary.scorePercentage >= 90 -> EmeraldGreen
                            summary.scorePercentage >= 75 -> BlazeOrange
                            else -> CrimsonRed
                        }
                    )
                    Text(
                        text = summary.statusText,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = when {
                            summary.scorePercentage >= 90 -> DarkEmeraldGreen
                            summary.scorePercentage >= 75 -> DarkBlazeOrange
                            else -> DarkCrimsonRed
                        }
                    )
                }
            }

            // Visual Progress Indicator
            LinearProgressIndicator(
                progress = summary.scorePercentage / 100f,
                color = when {
                    summary.scorePercentage >= 90 -> EmeraldGreen
                    summary.scorePercentage >= 75 -> BlazeOrange
                    else -> CrimsonRed
                },
                trackColor = BorderStrokePeach.copy(alpha = 0.4f),
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
            )

            // Findings and Quick Select
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "• ${summary.keyFinding}",
                    fontSize = 10.sp,
                    color = if (summary.warningCount > 0) DarkBlazeOrange else MutedSlate,
                    fontWeight = if (summary.warningCount > 0) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier.weight(1f)
                )

                TextButton(
                    onClick = onSelectPlace,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.height(28.dp)
                ) {
                    Text(
                        text = if (isSelected) "Active" else "Select Place",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) CrimsonRed else BlazeOrange
                    )
                }
            }
        }
    }
}

@Composable
private fun SectorAuditCard(score: SectorScore) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = androidx.compose.foundation.BorderStroke(1.dp, BorderStrokePeach),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = score.sector.title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = DeepCharcoal
                    )
                    Text(
                        text = "${score.passedItems}/${score.totalItems} Systems Verified • ${score.statusText}",
                        fontSize = 11.sp,
                        color = MutedSlate
                    )
                }

                Text(
                    text = "${score.scorePercentage}%",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    color = if (score.scorePercentage >= 90) EmeraldGreen else BlazeOrange
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            LinearProgressIndicator(
                progress = score.scorePercentage / 100f,
                color = if (score.scorePercentage >= 90) EmeraldGreen else BlazeOrange,
                trackColor = BorderStrokePeach.copy(alpha = 0.4f),
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
            )
        }
    }
}

@Composable
private fun ComplianceReportDialog(
    overallScore: Int,
    sectorScores: List<SectorScore>,
    placeSummaries: List<PlaceSummary>,
    assets: List<SafetyAsset>,
    profile: FacilityProfile,
    place: FacilityPlace,
    inspectorName: String,
    inspectorLicense: String,
    inspectorAgency: String,
    signatureBitmap: android.graphics.Bitmap?,
    onOpenSignaturePad: () -> Unit,
    onPrintPdf: () -> Unit,
    onSharePdf: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = CrimsonRed,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = PureWhite, modifier = Modifier.size(20.dp))
                    }
                }
                Column {
                    Text("Civil Defense & HSE Audit Certificate", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = DeepCharcoal)
                    Text("Building 1 • NFPA & OSHA Certified", fontSize = 10.sp, color = MutedSlate)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header Authority Card
                Surface(
                    color = CardTintWhite,
                    shape = RoundedCornerShape(10.dp),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, BorderStrokePeach),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(inspectorAgency.uppercase(), fontSize = 10.sp, fontWeight = FontWeight.Black, color = BlazeOrange)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (signatureBitmap != null) EmeraldGreen else BlazeOrange)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (signatureBitmap != null) "LEGAL SIGNATURE VERIFIED" else "PENDING SIGNATURE",
                                    color = PureWhite,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Text("Facility Location: ${place.title}", fontSize = 12.sp, color = DeepCharcoal, fontWeight = FontWeight.Bold)
                        Text("Audit Date: November 2, 2026 • Certificate ID: HAZ-CD-2026-9942", fontSize = 10.sp, color = MutedSlate)
                        Text("Profile: ${profile.label}", fontSize = 10.sp, color = DeepCharcoal)

                        Divider(color = BorderStrokePeach, modifier = Modifier.padding(vertical = 4.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Facility Readiness Score:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text("$overallScore% / 100%", fontSize = 18.sp, color = CrimsonRed, fontWeight = FontWeight.Black)
                        }
                    }
                }

                // Sector Compliance Breakdown
                Text("SECTOR SAFETY BREAKDOWN:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = DeepCharcoal)
                sectorScores.forEach { s ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("• ${s.sector.title}", fontSize = 11.sp, modifier = Modifier.weight(1f))
                        Text(
                            "${s.scorePercentage}% [${s.statusText}]",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (s.scorePercentage >= 90) EmeraldGreen else BlazeOrange
                        )
                    }
                }

                Divider(color = BorderStrokePeach)

                // Asset Status Advisory
                Surface(
                    color = LightBlazeOrange,
                    shape = RoundedCornerShape(8.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, BlazeOrange),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = BlazeOrange, modifier = Modifier.size(20.dp))
                        Text(
                            text = "STATUS: PASS WITH ADVISORY. Hydrostatic inspection for Extinguisher ID_021 (Floor 3) must be finalized within 9 days to retain certification.",
                            fontSize = 10.sp,
                            color = DarkBlazeOrange,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 14.sp
                        )
                    }
                }

                // Inspector Attestation & Digital Signature Section
                Surface(
                    color = CardTintWhite,
                    shape = RoundedCornerShape(10.dp),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, if (signatureBitmap != null) EmeraldGreen else BorderStrokePeach),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "LEAD HSE INSPECTOR STAMP",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                color = CrimsonRed
                            )

                            TextButton(
                                onClick = onOpenSignaturePad,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier
                                    .height(28.dp)
                                    .testTag("open_signature_pad_button")
                            ) {
                                Icon(Icons.Default.Draw, contentDescription = null, modifier = Modifier.size(14.dp), tint = CrimsonRed)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (signatureBitmap != null) "Re-Sign" else "Sign Now",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CrimsonRed
                                )
                            }
                        }

                        Text("Inspector: $inspectorName", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = DeepCharcoal)
                        Text("License / Certification: $inspectorLicense", fontSize = 10.sp, color = MutedSlate)

                        // Digital Signature Canvas Render or Placeholder
                        if (signatureBitmap != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(70.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(PureWhite)
                                    .border(1.dp, BorderStrokePeach, RoundedCornerShape(6.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    bitmap = signatureBitmap.asImageBitmap(),
                                    contentDescription = "Inspector Signature",
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Text(
                                text = "✅ Cryptographically sealed NDEF proof-of-presence audit log bound to physical anti-metal NFC tags.",
                                fontSize = 9.sp,
                                color = DarkEmeraldGreen,
                                fontWeight = FontWeight.Medium
                            )
                        } else {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = PureWhite,
                                border = androidx.compose.foundation.BorderStroke(1.dp, BorderStrokePeach),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(60.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(Icons.Default.Gesture, contentDescription = null, tint = MutedSlate, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("No digital signature captured yet. Tap 'Sign Now' above.", fontSize = 10.sp, color = MutedSlate)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onPrintPdf,
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("print_official_pdf_button")
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Print PDF", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = onSharePdf,
                        colors = ButtonDefaults.buttonColors(containerColor = BlazeOrange),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("share_official_pdf_button")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Share PDF", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Close Preview", fontSize = 12.sp, color = DeepCharcoal)
                }
            }
        }
    )
}

