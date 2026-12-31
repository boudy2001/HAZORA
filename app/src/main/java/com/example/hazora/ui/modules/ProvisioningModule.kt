package com.example.hazora.ui.modules

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import com.example.hazora.model.InspectionStatus
import com.example.hazora.model.TagCategory
import com.example.hazora.ui.components.QrCodeCanvas
import com.example.hazora.viewmodel.HazoraViewModel
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProvisioningModule(
    viewModel: HazoraViewModel,
    modifier: Modifier = Modifier
) {
    val category by viewModel.provisionCategory.collectAsState()
    val subtype by viewModel.provisionSubtype.collectAsState()
    val building by viewModel.provisionBuilding.collectAsState()
    val floor by viewModel.provisionFloor.collectAsState()
    val targetId by viewModel.provisionTargetId.collectAsState()
    val isNfcWriting by viewModel.isNfcWritingSheetOpen.collectAsState()
    val nfcSuccess by viewModel.nfcWriteSuccess.collectAsState()

    val isHardwareNfcAvailable by viewModel.isHardwareNfcAvailable.collectAsState()
    val isHardwareNfcEnabled by viewModel.isHardwareNfcEnabled.collectAsState()
    val isNfcWriteModeActive by viewModel.isNfcWriteModeActive.collectAsState()
    val lastNfcStatusMessage by viewModel.lastNfcStatusMessage.collectAsState()

    var showNfpaPrintDialog by remember { mutableStateOf(false) }
    var lockAntiTamper by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf(category) }
    var currentSubtype by remember { mutableStateOf(subtype) }
    var currentBuilding by remember { mutableStateOf(building) }
    var currentFloor by remember { mutableStateOf(floor) }
    var currentTargetId by remember { mutableStateOf(targetId) }

    val fullPayload = remember(selectedCategory, currentSubtype, currentBuilding, currentFloor, currentTargetId) {
        "HAZORA|${selectedCategory.name}|$currentSubtype|$currentBuilding|$currentFloor|$currentTargetId|PASS|2026-10-31"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PureWhite)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Studio Header
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = CardTintWhite,
            border = androidx.compose.foundation.BorderStroke(1.dp, BorderStrokePeach),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(imageVector = Icons.Default.Nfc, contentDescription = null, tint = BlazeOrange)
                    Text(
                        text = "DUAL TAG PROVISIONING STUDIO",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        color = CrimsonRed
                    )
                }
                Text(
                    text = "Program Anti-Metal NFC chips (NDEF Text) and render calibrated high-contrast QR codes for field deployment.",
                    fontSize = 11.sp,
                    color = MutedSlate
                )
            }
        }

        // 1. Tag Configuration Builder Form
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhite),
            border = androidx.compose.foundation.BorderStroke(1.dp, BorderStrokePeach),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "1. SELECT TAG CATEGORY",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = BlazeOrange
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TagCategory.values().forEach { cat ->
                        val isSelected = selectedCategory == cat
                        OutlinedButton(
                            onClick = {
                                selectedCategory = cat
                                when (cat) {
                                    TagCategory.ASSET -> currentSubtype = "EXT_CO2"
                                    TagCategory.ZONE -> currentSubtype = "CORRIDOR_WEST"
                                    TagCategory.MUSTER -> currentSubtype = "POINT_A"
                                    TagCategory.VISITOR -> currentSubtype = "PASS_TEMP"
                                }
                                viewModel.setProvisionDetails(cat, currentSubtype, currentBuilding, currentFloor, currentTargetId)
                            },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isSelected) BlazeOrange else PureWhite,
                                contentColor = if (isSelected) PureWhite else DeepCharcoal
                            ),
                            border = androidx.compose.foundation.BorderStroke(
                                1.5.dp,
                                if (isSelected) BlazeOrange else BorderStrokePeach
                            ),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .testTag("cat_button_${cat.name}")
                        ) {
                            Text(cat.name, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Divider(color = BorderStrokePeach)

                // Subtype, Building, Floor & ID fields
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = currentSubtype,
                        onValueChange = {
                            currentSubtype = it
                            viewModel.setProvisionDetails(selectedCategory, it, currentBuilding, currentFloor, currentTargetId)
                        },
                        label = { Text("Subtype", fontSize = 10.sp) },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = currentTargetId,
                        onValueChange = {
                            currentTargetId = it
                            viewModel.setProvisionDetails(selectedCategory, currentSubtype, currentBuilding, currentFloor, it)
                        },
                        label = { Text("Tag ID", fontSize = 10.sp) },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = currentBuilding,
                        onValueChange = {
                            currentBuilding = it
                            viewModel.setProvisionDetails(selectedCategory, currentSubtype, it, currentFloor, currentTargetId)
                        },
                        label = { Text("Building", fontSize = 10.sp) },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = currentFloor,
                        onValueChange = {
                            currentFloor = it
                            viewModel.setProvisionDetails(selectedCategory, currentSubtype, currentBuilding, it, currentTargetId)
                        },
                        label = { Text("Floor", fontSize = 10.sp) },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }
            }
        }

        // 2. Generated Payload & Real-Time QR Code
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhite),
            border = androidx.compose.foundation.BorderStroke(1.5.dp, BorderStrokePeach),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "STANDARDIZED NDEF / QR MATRIX",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MutedSlate
                )

                // Native Jetpack Compose QR Code
                QrCodeCanvas(
                    content = fullPayload,
                    size = 170.dp,
                    qrColor = DeepCharcoal
                )

                Surface(
                    color = CardTintWhite,
                    shape = RoundedCornerShape(8.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, BorderStrokePeach),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = fullPayload,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        color = CrimsonRed,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(10.dp),
                        textAlign = TextAlign.Center
                    )
                }

                // Anti-Tamper Write-Protect Switch
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (lockAntiTamper) LightCrimsonRed else CardTintWhite,
                    border = androidx.compose.foundation.BorderStroke(1.dp, if (lockAntiTamper) CrimsonRed else BorderStrokePeach),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = if (lockAntiTamper) CrimsonRed else BlazeOrange, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Anti-Tamper Lock Sector (Make Read-Only)",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DeepCharcoal
                                )
                            }
                            Text(
                                text = "Irreversibly seals the physical NFC tag so field inspection logs cannot be altered.",
                                fontSize = 9.sp,
                                color = MutedSlate
                            )
                        }
                        Switch(
                            checked = lockAntiTamper,
                            onCheckedChange = { lockAntiTamper = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = CrimsonRed, checkedTrackColor = LightCrimsonRed)
                        )
                    }
                }

                // Dual Programming Actions
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Button 1: Hardware NFC Antenna Write
                        Button(
                            onClick = { viewModel.startNfcWriteMode(fullPayload, lockAntiTamper) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BlazeOrange,
                                contentColor = PureWhite
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("hardware_nfc_write_button")
                        ) {
                            Icon(imageVector = Icons.Default.Nfc, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Physical NFC Tag", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        // Button 2: Simulate Virtual Tag Write
                        OutlinedButton(
                            onClick = { viewModel.simulateNfcWrite() },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = DeepCharcoal),
                            border = androidx.compose.foundation.BorderStroke(1.dp, BorderStrokePeach),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("program_nfc_button")
                        ) {
                            Icon(imageVector = Icons.Default.Contactless, contentDescription = null, modifier = Modifier.size(16.dp), tint = MutedSlate)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Virtual NFC Test", fontSize = 11.sp)
                        }
                    }

                    // Button 3: Print NFPA Equipment Label (Android PrintManager Spooler)
                    Button(
                        onClick = { showNfpaPrintDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CrimsonRed,
                            contentColor = PureWhite
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("export_sticker_button")
                    ) {
                        Icon(imageVector = Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Print NFPA 704 Equipment Label (Android Spooler)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    // NFC Writing Bottom Sheet (Hardware Antenna & Virtual Simulation)
    if (isNfcWriting) {
        ModalBottomSheet(
            onDismissRequest = { viewModel.cancelNfcWriteMode() },
            containerColor = PureWhite
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon(
                    imageVector = if (nfcSuccess) Icons.Default.CheckCircle else Icons.Default.Nfc,
                    contentDescription = null,
                    tint = if (nfcSuccess) EmeraldGreen else BlazeOrange,
                    modifier = Modifier.size(56.dp)
                )

                Text(
                    text = if (nfcSuccess) "TAG SUCCESSFULLY WRITTEN!" else if (isNfcWriteModeActive) "APPROACH PHYSICAL NFC TAG" else "SIMULATING VIRTUAL NFC WRITE",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                    color = if (nfcSuccess) EmeraldGreen else DeepCharcoal,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = if (nfcSuccess) "NDEF payload sealed with anti-tamper checksum." else lastNfcStatusMessage ?: "Hold phone antenna against anti-metal tag on equipment...",
                    fontSize = 12.sp,
                    color = MutedSlate,
                    textAlign = TextAlign.Center
                )

                if (lockAntiTamper) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(LightCrimsonRed)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text("🔒 Anti-Tamper Lock Active (Tag will be made Read-Only)", color = DarkCrimsonRed, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }

                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth(0.7f)
                        .height(6.dp),
                    color = if (nfcSuccess) EmeraldGreen else BlazeOrange
                )

                TextButton(onClick = { viewModel.cancelNfcWriteMode() }) {
                    Text("Cancel Operation", color = MutedSlate)
                }

                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }

    // NFPA Equipment Label Printable Dialog
    if (showNfpaPrintDialog) {
        val sampleAsset = com.example.hazora.model.SafetyAsset(
            id = currentTargetId,
            tagPayload = fullPayload,
            name = when (currentSubtype) {
                "EXT_CO2" -> "5kg Carbon Dioxide (CO2) Extinguisher"
                "EXT_WATER" -> "9-Liter Pressurized Water Extinguisher"
                "EXT_POWDER" -> "6kg ABC Multi-Purpose Dry Powder"
                "HOSE_REEL" -> "30m Fire Hose Reel Station"
                "SENSOR_SMOKE" -> "Optical Photoelectric Smoke Detector"
                "EYEWASH_STATION" -> "Emergency Eye Wash & Drench Station"
                else -> "Civil Defense Life-Safety Equipment"
            },
            subtype = currentSubtype,
            locationDescription = "Building $currentBuilding • Floor $currentFloor",
            buildingId = currentBuilding,
            floorId = currentFloor,
            status = com.example.hazora.model.InspectionStatus.PASS,
            lastInspectionDate = "2026-10-31",
            expiryDate = "2027-04-30",
            daysUntilExpiry = 180,
            allowedFireClasses = listOf("Class A", "Class B", "Electrical"),
            fatalHazards = listOf("Refer to HSE guidelines on reverse"),
            passSteps = listOf("Pull Pin", "Aim Nozzle", "Squeeze Lever", "Sweep Base"),
            operationalInstructions = "Complies with NFPA 10 and Civil Defense standards.",
            pressurePsi = 195,
            hydrostaticDueDate = "2027-10-31"
        )

        val rating = viewModel.getNfpaRatingForAsset(sampleAsset)

        com.example.hazora.ui.components.PrintEquipmentLabelDialog(
            asset = sampleAsset,
            nfpaRating = rating,
            onDismiss = { showNfpaPrintDialog = false },
            onProgramNfc = { payload -> viewModel.startNfcWriteMode(payload, lockAntiTamper) }
        )
    }
}
