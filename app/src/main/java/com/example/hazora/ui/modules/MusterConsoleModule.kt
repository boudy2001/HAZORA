package com.example.hazora.ui.modules

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.hazora.model.Occupant
import com.example.hazora.ui.components.QrCodeCanvas
import com.example.hazora.viewmodel.HazoraViewModel
import com.example.ui.theme.*

@Composable
fun MusterConsoleModule(
    viewModel: HazoraViewModel,
    modifier: Modifier = Modifier
) {
    val occupants by viewModel.occupants.collectAsState()
    val isDrillRunning by viewModel.isDrillRunning.collectAsState()
    val elapsedSeconds by viewModel.drillElapsedSeconds.collectAsState()
    val isBatchSyncQrOpen by viewModel.isBatchSyncQrOpen.collectAsState()

    var showReverseScanDialog by remember { mutableStateOf(false) }
    var showSmsPingDialog by remember { mutableStateOf(false) }
    var selectedOccupantForSms by remember { mutableStateOf<Occupant?>(null) }

    val safeCount = remember(occupants) { occupants.count { it.isSafe } }
    val totalCount = remember(occupants) { occupants.size }
    val missingCount = totalCount - safeCount

    val missingPeepList = remember(occupants) {
        occupants.filter { !it.isSafe && it.hasPeepMobility }
    }
    val missingStandardList = remember(occupants) {
        occupants.filter { !it.isSafe && !it.hasPeepMobility }
    }
    val safeList = remember(occupants) {
        occupants.filter { it.isSafe }
    }

    // Baseline calculation: 4m 30s = 270 seconds
    val baselineSeconds = 270
    val timeImprovementPct = remember(elapsedSeconds) {
        if (elapsedSeconds == 0) 0
        else (((baselineSeconds - elapsedSeconds).toFloat() / baselineSeconds) * 100).toInt()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PureWhite)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Master Drill Stopwatch Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhite),
            border = androidx.compose.foundation.BorderStroke(1.5.dp, BorderStrokePeach),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "MASTER EVACUATION DRILL CONSOLE",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = BlazeOrange
                        )
                        Text(
                            text = "Target: Under 4m 30s Baseline",
                            fontSize = 12.sp,
                            color = MutedSlate
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isDrillRunning) LightCrimsonRed else LightEmeraldGreen)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (isDrillRunning) "DRILL LIVE" else "READY TO INITIATE",
                            color = if (isDrillRunning) CrimsonRed else DarkEmeraldGreen,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Stopwatch Display
                val minutes = elapsedSeconds / 60
                val seconds = elapsedSeconds % 60
                val formattedTime = String.format("%02d:%02d", minutes, seconds)

                Text(
                    text = formattedTime,
                    fontSize = 46.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    color = if (isDrillRunning) CrimsonRed else DeepCharcoal
                )

                // Comparison against 4m 30s benchmark
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Benchmark: 04:30",
                        fontSize = 11.sp,
                        color = MutedSlate
                    )
                    Text(
                        text = "•",
                        fontSize = 11.sp,
                        color = MutedSlate
                    )
                    Text(
                        text = if (isDrillRunning && timeImprovementPct > 0) "+$timeImprovementPct% Speed Improvement" else "Targeting ≥ 20% Speedup",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (timeImprovementPct >= 20) EmeraldGreen else BlazeOrange
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { viewModel.toggleDrillTimer() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isDrillRunning) DeepCharcoal else CrimsonRed,
                            contentColor = PureWhite
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("trigger_drill_button")
                    ) {
                        Icon(
                            imageVector = if (isDrillRunning) Icons.Default.Stop else Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isDrillRunning) "Halt Drill" else "Trigger Emergency Drill",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = { viewModel.resetDrillTimer() },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MutedSlate),
                        border = androidx.compose.foundation.BorderStroke(1.dp, BorderStrokePeach),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Reset", fontSize = 11.sp)
                    }
                }
            }
        }

        // 2. 5 Disconnected User Bypass & Sync Action Bar
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = CardTintWhite,
            border = androidx.compose.foundation.BorderStroke(1.dp, BorderStrokePeach),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "5 DISCONNECTED ROLL-CALL & SYNC MODES",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = BlazeOrange
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Mode 1: Warden Reverse Scan
                    Button(
                        onClick = { showReverseScanDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .testTag("warden_reverse_scan_button")
                    ) {
                        Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reverse Scan", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }

                    // Mode 3: Warden-to-Warden Batch Sync QR
                    Button(
                        onClick = { viewModel.openBatchSyncQr() },
                        colors = ButtonDefaults.buttonColors(containerColor = BlazeOrange),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .testTag("batch_sync_qr_button")
                    ) {
                        Icon(Icons.Default.QrCode, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Batch Sync QR", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Mode 4 & Mode 5 Live Status Pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Mode 4: BLE Data-Mule Auto-Relay Indicator
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.BluetoothSearching, contentDescription = null, tint = EmeraldGreen, modifier = Modifier.size(14.dp))
                        Text(
                            text = "BLE Data-Mule: 4 peers in 50m",
                            fontSize = 10.sp,
                            color = DarkEmeraldGreen,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Mode 5: SMS Micro-Ping Generator
                    TextButton(
                        onClick = {
                            selectedOccupantForSms = missingStandardList.firstOrNull() ?: missingPeepList.firstOrNull()
                            showSmsPingDialog = true
                        },
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                        modifier = Modifier.height(24.dp)
                    ) {
                        Icon(Icons.Default.Sms, contentDescription = null, tint = BlazeOrange, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("SMS Micro-Ping", fontSize = 10.sp, color = BlazeOrange, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 3. Roll-Call Summary Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "MUSTER HEADCOUNT",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MutedSlate
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(LightEmeraldGreen)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text("$safeCount SAFE", color = DarkEmeraldGreen, fontSize = 11.sp, fontWeight = FontWeight.Black)
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(LightCrimsonRed)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text("$missingCount MISSING", color = DarkCrimsonRed, fontSize = 11.sp, fontWeight = FontWeight.Black)
                }
            }
        }

        // 4. Missing Persons Red List Header & Container
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhite),
            border = androidx.compose.foundation.BorderStroke(1.5.dp, CrimsonRed),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Crimson Red Container Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CrimsonRed)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.PersonSearch, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "MISSING PERSONS RED LIST (${missingCount})",
                                color = PureWhite,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                        Text(
                            text = "Unaccounted",
                            color = PureWhite.copy(alpha = 0.85f),
                            fontSize = 11.sp
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (missingPeepList.isEmpty() && missingStandardList.isEmpty()) {
                        Text(
                            text = "✅ 100% ACCOUNTED FOR! ALL BUILDING OCCUPANTS ARE SAFE.",
                            color = EmeraldGreen,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        )
                    }

                    // PEEP Priority Mobility Occupants (Pinned at top in Blaze Orange)
                    if (missingPeepList.isNotEmpty()) {
                        Text(
                            text = "⚡ PEEP MOBILITY ASSISTANCE PRIORITY (MUST EVACUATE FIRST)",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            color = BlazeOrange
                        )
                        missingPeepList.forEach { peep ->
                            OccupantMissingItem(
                                occupant = peep,
                                isPeep = true,
                                onVerifySafe = { viewModel.markOccupantSafe(peep.id, "Visual Override") }
                            )
                        }
                    }

                    // Standard Missing Occupants
                    if (missingStandardList.isNotEmpty()) {
                        Text(
                            text = "STANDARD OCCUPANTS AWAITING CHECK-IN",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MutedSlate
                        )
                        missingStandardList.forEach { occ ->
                            OccupantMissingItem(
                                occupant = occ,
                                isPeep = false,
                                onVerifySafe = { viewModel.markOccupantSafe(occ.id, "Visual Override") }
                            )
                        }
                    }
                }
            }
        }

        // 5. Accounted Safe List Accordion
        if (safeList.isNotEmpty()) {
            var isSafeExpanded by remember { mutableStateOf(false) }
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = CardTintWhite),
                border = androidx.compose.foundation.BorderStroke(1.dp, EmeraldGreen),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldGreen, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "ACCOUNTED SAFE ($safeCount)",
                                color = DarkEmeraldGreen,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        TextButton(
                            onClick = { isSafeExpanded = !isSafeExpanded },
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text(
                                text = if (isSafeExpanded) "Hide Roster" else "Show Roster",
                                fontSize = 11.sp,
                                color = DarkEmeraldGreen
                            )
                        }
                    }

                    AnimatedVisibility(visible = isSafeExpanded) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            safeList.forEach { safeOcc ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(LightEmeraldGreen, RoundedCornerShape(6.dp))
                                        .padding(8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(safeOcc.name, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = DeepCharcoal)
                                        Text("${safeOcc.role} • ${safeOcc.assignedZone}", fontSize = 9.sp, color = MutedSlate)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("SAFE at ${safeOcc.checkInTime ?: "Now"}", fontSize = 10.sp, color = DarkEmeraldGreen, fontWeight = FontWeight.Bold)
                                        Text("via ${safeOcc.verifiedMethod ?: "Scan"}", fontSize = 8.sp, color = MutedSlate)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal 1: Warden Reverse Scanner Simulation
    if (showReverseScanDialog) {
        AlertDialog(
            onDismissRequest = { showReverseScanDialog = false },
            title = {
                Text("Warden Reverse Badge Scanner", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Scan occupant offline QR emergency pass or tap student/staff NFC card to register safe arrival:",
                        fontSize = 11.sp,
                        color = MutedSlate
                    )
                    missingPeepList.firstOrNull()?.let { p ->
                        Button(
                            onClick = {
                                viewModel.markOccupantSafe(p.id, "Reverse Scan")
                                showReverseScanDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BlazeOrange),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Simulate Scan: ${p.name} (PEEP)", fontSize = 11.sp)
                        }
                    }
                    missingStandardList.take(2).forEach { s ->
                        Button(
                            onClick = {
                                viewModel.markOccupantSafe(s.id, "Reverse Scan")
                                showReverseScanDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Simulate Scan: ${s.name} (${s.role})", fontSize = 11.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showReverseScanDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    // Modal 3: Warden-to-Warden Batch Sync QR
    if (isBatchSyncQrOpen) {
        val safeIds = safeList.map { it.id }.take(6)
        val batchSyncPayload = "HAZORA|BATCH_SYNC|AP_02|COUNT_${safeIds.size}|" + safeIds.joinToString(",")

        AlertDialog(
            onDismissRequest = { viewModel.closeBatchSyncQr() },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.QrCode2, contentDescription = null, tint = BlazeOrange)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Warden-to-Warden Batch Sync QR", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Hold this QR in front of the Lead Warden's phone to instantly merge checked-in occupants without cell/WiFi connection.",
                        fontSize = 11.sp,
                        color = MutedSlate,
                        textAlign = TextAlign.Center
                    )
                    QrCodeCanvas(
                        content = batchSyncPayload,
                        size = 180.dp,
                        qrColor = DeepCharcoal
                    )
                    Text(
                        text = "Encodes ${safeIds.size} checked-in occupants at Assembly Point B",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = BlazeOrange
                    )

                    Button(
                        onClick = {
                            // Simulate receiving and merging batch from another warden
                            viewModel.mergeBatchSync(listOf("EMP_204", "STU_042", "VIS_101"))
                            viewModel.closeBatchSyncQr()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BlazeOrange),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Simulate Merge Incoming Batch", fontSize = 11.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.closeBatchSyncQr() }) {
                    Text("Done")
                }
            }
        )
    }

    // Modal 5: SMS Micro-Ping Dialog
    if (showSmsPingDialog && selectedOccupantForSms != null) {
        val occ = selectedOccupantForSms!!
        val smsPayload = "HAZORA_SAFE|${occ.id}|AP_01|TIME_${System.currentTimeMillis() % 10000}"

        AlertDialog(
            onDismissRequest = { showSmsPingDialog = false },
            title = {
                Text("SMS Micro-Ping Fallback", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Cellular fallback packet for off-site emergency gateways:",
                        fontSize = 11.sp,
                        color = MutedSlate
                    )
                    Surface(
                        color = CardTintWhite,
                        border = androidx.compose.foundation.BorderStroke(1.dp, BorderStrokePeach),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = smsPayload,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = CrimsonRed,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    Text(
                        text = "When internet is fully severed, this 32-character SMS micro-packet can be broadcasted via cellular SMS to the off-site Civil Defense dispatch number.",
                        fontSize = 10.sp,
                        color = MutedSlate
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.markOccupantSafe(occ.id, "SMS Micro-Ping")
                        showSmsPingDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BlazeOrange)
                ) {
                    Text("Simulate SMS Sent & Verified")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSmsPingDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun OccupantMissingItem(
    occupant: Occupant,
    isPeep: Boolean,
    onVerifySafe: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isPeep) LightBlazeOrange else PureWhite,
        border = androidx.compose.foundation.BorderStroke(
            1.5.dp,
            if (isPeep) BlazeOrange else BorderStrokePeach
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = occupant.name,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = DeepCharcoal
                    )
                    if (isPeep) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(BlazeOrange)
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "PEEP MOBILITY",
                                color = PureWhite,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
                Text(
                    text = "${occupant.role} • Last Known Zone: ${occupant.assignedZone}",
                    fontSize = 10.sp,
                    color = MutedSlate
                )
                if (isPeep && occupant.peepDetails.isNotBlank()) {
                    Text(
                        text = "Plan: ${occupant.peepDetails}",
                        fontSize = 9.sp,
                        color = DarkBlazeOrange,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Mode 2: Manual Visual Override Button
            Button(
                onClick = onVerifySafe,
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldGreen,
                    contentColor = PureWhite
                ),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier
                    .height(34.dp)
                    .testTag("verify_safe_${occupant.id}")
            ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(13.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Verify Safe",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
