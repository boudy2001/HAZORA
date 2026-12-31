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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.hazora.model.InspectionChecklist
import com.example.hazora.model.InspectionStatus
import com.example.hazora.model.SafetyAsset
import com.example.hazora.ui.components.QrCodeCanvas
import com.example.hazora.viewmodel.HazoraViewModel
import com.example.ui.theme.*

@Composable
fun ScannerModule(
    viewModel: HazoraViewModel,
    modifier: Modifier = Modifier
) {
    val activeAsset by viewModel.activeAsset.collectAsState()
    val isSmartCardOpen by viewModel.isSmartCardOpen.collectAsState()
    val isFlashlightOn by viewModel.isFlashlightOn.collectAsState()
    val isNfcScanning by viewModel.isNfcScanningAnimation.collectAsState()

    var customPayloadInput by remember { mutableStateOf("") }
    var activeInspectAsset by remember { mutableStateOf<SafetyAsset?>(null) }
    var showInspectionChecklist by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PureWhite)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Dual Viewfinder Simulation Screen
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (isFlashlightOn) Color(0xFF262626) else DeepCharcoal
            ),
            border = androidx.compose.foundation.BorderStroke(2.dp, if (isFlashlightOn) BlazeOrange else BorderStrokePeach),
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                // Viewfinder Reticle Corners
                Box(
                    modifier = Modifier
                        .size(190.dp)
                        .border(2.dp, if (isNfcScanning) BlazeOrange else CrimsonRed, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (isNfcScanning) Icons.Default.Nfc else Icons.Default.QrCodeScanner,
                            contentDescription = "Scanner Eye",
                            tint = if (isNfcScanning) BlazeOrange else PureWhite,
                            modifier = Modifier.size(52.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (isNfcScanning) "READING ANTI-METAL NFC..." else "ALIGN QR OR TAP NFC TAG",
                            color = PureWhite,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "Dual-ID Zero-Latency Reader",
                            color = PureWhite.copy(alpha = 0.7f),
                            fontSize = 10.sp
                        )
                    }
                }

                // Top Controls: Flashlight & Audio Voice Readout (TTS)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Flashlight button
                    FilledTonalIconButton(
                        onClick = { viewModel.toggleFlashlight() },
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = if (isFlashlightOn) BlazeOrange else PureWhite.copy(alpha = 0.2f),
                            contentColor = PureWhite
                        ),
                        modifier = Modifier.testTag("flashlight_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (isFlashlightOn) Icons.Default.FlashOn else Icons.Default.FlashOff,
                            contentDescription = "Flashlight Toggle"
                        )
                    }

                    // TTS Voice speaker button
                    FilledTonalIconButton(
                        onClick = {
                            activeAsset?.let {
                                viewModel.speak("${it.name}. Allowed fire classes: ${it.allowedFireClasses.joinToString(", ")}. Fatal hazards: ${it.fatalHazards.firstOrNull() ?: ""}")
                            } ?: viewModel.speak("No safety asset currently selected. Please scan an equipment tag.")
                        },
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = PureWhite.copy(alpha = 0.2f),
                            contentColor = PureWhite
                        ),
                        modifier = Modifier.testTag("voice_readout_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.VolumeUp,
                            contentDescription = "Voice Readout"
                        )
                    }
                }

                // Bottom Action: Trigger NFC Wave Hardware Tap
                Button(
                    onClick = {
                        viewModel.triggerNfcWave()
                        // Default to CO2 extinguisher if none selected
                        viewModel.processPayload("HAZORA|ASSET|EXT_CO2|BLDG_1|FL_2|ID_014|PASS|2026-10-24")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BlazeOrange, contentColor = PureWhite),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp)
                        .testTag("simulate_nfc_tap_button")
                ) {
                    Icon(imageVector = Icons.Default.Contactless, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Simulate NFC Touch", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // 2. Manual Raw Tag Payload Parser Input
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = CardTintWhite,
            border = androidx.compose.foundation.BorderStroke(1.dp, BorderStrokePeach),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "OFFLINE TAG PAYLOAD INJECTOR",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = BlazeOrange
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = customPayloadInput,
                        onValueChange = { customPayloadInput = it },
                        placeholder = { Text("Paste HAZORA|... tag payload", fontSize = 11.sp) },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("payload_input_field"),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CrimsonRed,
                            unfocusedBorderColor = BorderStrokePeach
                        )
                    )
                    Button(
                        onClick = {
                            if (customPayloadInput.isNotBlank()) {
                                viewModel.processPayload(customPayloadInput.trim())
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("parse_payload_button")
                    ) {
                        Text("Parse", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 3. Operational Smart Card (Opens when an asset is scanned)
        activeAsset?.let { asset ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, BorderStrokePeach),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("smart_equipment_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Header with ID & Status
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(BlazeOrange)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = asset.id,
                                        color = PureWhite,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = asset.subtype,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MutedSlate
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = asset.name,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = DeepCharcoal
                            )
                            Text(
                                text = asset.locationDescription,
                                fontSize = 12.sp,
                                color = MutedSlate
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (asset.status == InspectionStatus.PASS) LightEmeraldGreen else LightBlazeOrange)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (asset.status == InspectionStatus.PASS) "INSPECTED: PASS" else "WARNING: EXPIRING",
                                color = if (asset.status == InspectionStatus.PASS) DarkEmeraldGreen else DarkBlazeOrange,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Divider(color = BorderStrokePeach)

                    // ✅ SAFE TO USE ON (Strict Emerald Green)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = LightEmeraldGreen,
                        border = androidx.compose.foundation.BorderStroke(1.dp, EmeraldGreen),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Safe",
                                    tint = EmeraldGreen,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "SAFE TO USE ON (ALLOWED FIRE CLASSES):",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    color = DarkEmeraldGreen
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            asset.allowedFireClasses.forEach { allowed ->
                                Text(
                                    text = "• $allowed",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DeepCharcoal,
                                    modifier = Modifier.padding(vertical = 2.dp)
                                )
                            }
                        }
                    }

                    // ❌ FATAL HAZARD - DO NOT USE ON (Strict Crimson Red Banner)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = LightCrimsonRed,
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, CrimsonRed),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Dangerous,
                                    contentDescription = "Fatal Hazard",
                                    tint = CrimsonRed,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "FATAL HAZARDS - PROHIBITED CONDITIONS:",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    color = DarkCrimsonRed
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            asset.fatalHazards.forEach { hazard ->
                                Text(
                                    text = "❌ $hazard",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = DarkCrimsonRed,
                                    modifier = Modifier.padding(vertical = 2.dp)
                                )
                            }
                        }
                    }

                    // 4-Step PASS Guide
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CardTintWhite,
                        border = androidx.compose.foundation.BorderStroke(1.dp, BorderStrokePeach),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "4-STEP P.A.S.S. OPERATIONAL GUIDE",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                color = BlazeOrange
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            asset.passSteps.forEachIndexed { index, step ->
                                Row(
                                    modifier = Modifier.padding(vertical = 3.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(BlazeOrange),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${index + 1}",
                                            color = PureWhite,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = step,
                                        fontSize = 11.sp,
                                        color = DeepCharcoal,
                                        lineHeight = 15.sp
                                    )
                                }
                            }
                        }
                    }

                    // Special Instructions / Hoses / Detectors
                    Text(
                        text = "Technical Note: ${asset.operationalInstructions}",
                        fontSize = 11.sp,
                        color = MutedSlate
                    )

                    // Action Buttons: Tap-to-Inspect and Print NFPA Equipment Label
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                activeInspectAsset = asset
                                showInspectionChecklist = true
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CrimsonRed,
                                contentColor = PureWhite
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("tap_to_inspect_button")
                        ) {
                            Icon(imageVector = Icons.Default.FactCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "HSE Inspect",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Button(
                            onClick = { viewModel.openPrintLabelModal(asset) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BlazeOrange,
                                contentColor = PureWhite
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("print_asset_label_button")
                        ) {
                            Icon(imageVector = Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Print NFPA Label",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        } ?: run {
            // Placeholder when no asset scanned
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = CardTintWhite),
                border = androidx.compose.foundation.BorderStroke(1.dp, BorderStrokePeach),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.QrCode,
                        contentDescription = null,
                        tint = BlazeOrange,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "No Asset Scanned Yet",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = DeepCharcoal
                    )
                    Text(
                        text = "Tap any test chip above or tap NFC to inspect equipment and view life-safety compatibility matrices.",
                        fontSize = 11.sp,
                        color = MutedSlate,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }
    }

    // 30-Second Quick Pass/Fail Inspection Checklist Modal
    if (showInspectionChecklist && activeInspectAsset != null) {
        val asset = activeInspectAsset!!
        InspectionChecklistDialog(
            asset = asset,
            onDismiss = { showInspectionChecklist = false },
            onSubmit = { checklist ->
                viewModel.submitInspection(checklist)
                showInspectionChecklist = false
            }
        )
    }
}

@Composable
private fun InspectionChecklistDialog(
    asset: SafetyAsset,
    onDismiss: () -> Unit,
    onSubmit: (InspectionChecklist) -> Unit
) {
    var isPressureGaugeGreen by remember { mutableStateOf(asset.pressurePsi in 80..950) }
    var isSafetyPinIntact by remember { mutableStateOf(true) }
    var isNozzleClear by remember { mutableStateOf(true) }
    var isHydrostaticValid by remember { mutableStateOf(asset.daysUntilExpiry > 0) }
    var isClearAccess by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = "30-SECOND HSE INSPECTION",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = BlazeOrange
                )
                Text(
                    text = "Proof-of-Presence: ${asset.id}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = DeepCharcoal
                )
                Text(
                    text = "Building: ${asset.buildingId} • Floor: ${asset.floorId}",
                    fontSize = 11.sp,
                    color = MutedSlate
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ChecklistItem(
                    label = "1. Pressure Gauge in Green Arc",
                    subtext = "Current: ${asset.pressurePsi} PSI nominal",
                    checked = isPressureGaugeGreen,
                    onCheckedChange = { isPressureGaugeGreen = it }
                )
                ChecklistItem(
                    label = "2. Safety Pin & Tamper Seal Intact",
                    subtext = "Lock pin seated without unauthorized pull",
                    checked = isSafetyPinIntact,
                    onCheckedChange = { isSafetyPinIntact = it }
                )
                ChecklistItem(
                    label = "3. Nozzle & Discharge Horn Clear",
                    subtext = "Free of insect nests, debris, or paint obstruction",
                    checked = isNozzleClear,
                    onCheckedChange = { isNozzleClear = it }
                )
                ChecklistItem(
                    label = "4. Hydrostatic Inspection Valid",
                    subtext = "Next recertification: ${asset.hydrostaticDueDate}",
                    checked = isHydrostaticValid,
                    onCheckedChange = { isHydrostaticValid = it }
                )
                ChecklistItem(
                    label = "5. 36-Inch Clear Access Zone",
                    subtext = "No storage boxes or furniture blocking station",
                    checked = isClearAccess,
                    onCheckedChange = { isClearAccess = it }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmit(
                        InspectionChecklist(
                            assetId = asset.id,
                            isPressureGaugeGreen = isPressureGaugeGreen,
                            isSafetyPinIntact = isSafetyPinIntact,
                            isNozzleClear = isNozzleClear,
                            isHydrostaticValid = isHydrostaticValid,
                            isClearAccess = isClearAccess
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
                modifier = Modifier.testTag("submit_inspection_button")
            ) {
                Text("Verify & Write-Back Tag")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MutedSlate)
            }
        }
    )
}

@Composable
private fun ChecklistItem(
    label: String,
    subtext: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        onClick = { onCheckedChange(!checked) },
        shape = RoundedCornerShape(8.dp),
        color = if (checked) LightEmeraldGreen else LightCrimsonRed,
        border = androidx.compose.foundation.BorderStroke(1.dp, if (checked) EmeraldGreen else CrimsonRed),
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
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = DeepCharcoal
                )
                Text(
                    text = subtext,
                    fontSize = 10.sp,
                    color = MutedSlate
                )
            }
            Checkbox(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = CheckboxDefaults.colors(
                    checkedColor = EmeraldGreen,
                    uncheckedColor = CrimsonRed
                )
            )
        }
    }
}
