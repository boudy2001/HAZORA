package com.example.hazora.ui.modules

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.hazora.model.Occupant
import com.example.hazora.ui.components.QrCodeCanvas
import com.example.hazora.viewmodel.HazoraViewModel
import com.example.ui.theme.*

@Composable
fun VisitorGateModule(
    viewModel: HazoraViewModel,
    modifier: Modifier = Modifier
) {
    val occupants by viewModel.occupants.collectAsState()
    val nearMisses by viewModel.nearMisses.collectAsState()
    val currentLocation by viewModel.currentZoneLocation.collectAsState()

    val activeVisitors = remember(occupants) {
        occupants.filter { it.role == "Visitor" }
    }

    // Visitor form state
    var visitorName by remember { mutableStateOf("") }
    var visitorPhone by remember { mutableStateOf("") }
    var hostDepartment by remember { mutableStateOf("Admin Suite") }
    var visitorHasPeep by remember { mutableStateOf(false) }
    var visitorPeepNote by remember { mutableStateOf("") }
    var createdVisitorPass by remember { mutableStateOf<Occupant?>(null) }

    // Near-Miss form state
    var nearMissCategory by remember { mutableStateOf("Blocked Egress") }
    var nearMissDescription by remember { mutableStateOf("") }
    var nearMissRisk by remember { mutableStateOf("Medium") }
    var showNearMissSuccess by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PureWhite)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Module Header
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
                    Icon(Icons.Default.Badge, contentDescription = null, tint = BlazeOrange)
                    Text(
                        text = "SMART VISITOR GATE & NEAR-MISS AUDIT",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        color = CrimsonRed
                    )
                }
                Text(
                    text = "Zero-install emergency passes for external guests and instant offline reporting of safety hazards.",
                    fontSize = 11.sp,
                    color = MutedSlate
                )
            }
        }

        // 1. Zero-Install Visitor Registration Form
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
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "REGISTER VISITOR / TEMPORARY CONTRACTOR",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = BlazeOrange
                )

                OutlinedTextField(
                    value = visitorName,
                    onValueChange = { visitorName = it },
                    label = { Text("Full Name", fontSize = 11.sp) },
                    placeholder = { Text("e.g. David Zhao", fontSize = 11.sp) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("visitor_name_input"),
                    singleLine = true
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = visitorPhone,
                        onValueChange = { visitorPhone = it },
                        label = { Text("Mobile Phone", fontSize = 11.sp) },
                        placeholder = { Text("+1 (555) 019-2831", fontSize = 11.sp) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("visitor_phone_input"),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = hostDepartment,
                        onValueChange = { hostDepartment = it },
                        label = { Text("Host Department", fontSize = 11.sp) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("visitor_dept_input"),
                        singleLine = true
                    )
                }

                // PEEP Mobility Flag
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (visitorHasPeep) LightBlazeOrange else CardTintWhite,
                    border = androidx.compose.foundation.BorderStroke(1.dp, if (visitorHasPeep) BlazeOrange else BorderStrokePeach),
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
                                text = "Require PEEP Mobility Assistance?",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = DeepCharcoal
                            )
                            Text(
                                text = "Pins visitor to top of Missing Persons list during evacuation",
                                fontSize = 9.sp,
                                color = MutedSlate
                            )
                        }
                        Switch(
                            checked = visitorHasPeep,
                            onCheckedChange = { visitorHasPeep = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = BlazeOrange, checkedTrackColor = LightBlazeOrange)
                        )
                    }
                }

                if (visitorHasPeep) {
                    OutlinedTextField(
                        value = visitorPeepNote,
                        onValueChange = { visitorPeepNote = it },
                        label = { Text("Mobility Note / Equipment Required", fontSize = 11.sp) },
                        placeholder = { Text("e.g. Uses motorized scooter; stair escort required", fontSize = 11.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }

                Button(
                    onClick = {
                        if (visitorName.isNotBlank()) {
                            viewModel.registerVisitor(
                                name = visitorName.trim(),
                                phone = visitorPhone.trim(),
                                host = hostDepartment.trim(),
                                hasPeep = visitorHasPeep,
                                note = visitorPeepNote.trim()
                            )
                            createdVisitorPass = Occupant(
                                id = "VIS_${System.currentTimeMillis() % 1000}",
                                name = visitorName.trim(),
                                role = "Visitor",
                                assignedZone = "Floor 2 ($hostDepartment)",
                                hasPeepMobility = visitorHasPeep,
                                isSafe = false
                            )
                            visitorName = ""
                            visitorPhone = ""
                            visitorHasPeep = false
                            visitorPeepNote = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("generate_visitor_pass_button")
                ) {
                    Icon(Icons.Default.QrCode, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Issue Zero-Install Pass & Add to Headcount", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // 2. Active Checked-in Visitors List & 1-Tap Checkout
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhite),
            border = androidx.compose.foundation.BorderStroke(1.dp, BorderStrokePeach),
            modifier = Modifier.fillMaxWidth()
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
                    Text(
                        text = "CURRENTLY IN BUILDING (${activeVisitors.size} VISITORS)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MutedSlate
                    )
                    Text(
                        text = "1-Tap Checkout removes from roll-call",
                        fontSize = 9.sp,
                        color = MutedSlate
                    )
                }

                if (activeVisitors.isEmpty()) {
                    Text(
                        text = "No outside visitors currently registered in Building 1.",
                        fontSize = 11.sp,
                        color = MutedSlate,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }

                activeVisitors.forEach { visitor ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = CardTintWhite,
                        border = androidx.compose.foundation.BorderStroke(1.dp, BorderStrokePeach),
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
                                        text = visitor.name,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = DeepCharcoal
                                    )
                                    if (visitor.hasPeepMobility) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(BlazeOrange)
                                                .padding(horizontal = 4.dp, vertical = 1.dp)
                                        ) {
                                            Text("PEEP", color = PureWhite, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                Text(
                                    text = "${visitor.id} • ${visitor.assignedZone}",
                                    fontSize = 10.sp,
                                    color = MutedSlate
                                )
                            }

                            // 1-Tap Check-out Button
                            OutlinedButton(
                                onClick = { viewModel.checkoutVisitor(visitor.id) },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonRed),
                                border = androidx.compose.foundation.BorderStroke(1.dp, CrimsonRed),
                                shape = RoundedCornerShape(6.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier
                                    .height(32.dp)
                                    .testTag("checkout_${visitor.id}")
                            ) {
                                Text("Check Out", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // 3. Offline Near-Miss Hazard Reporter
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
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.ReportProblem, contentDescription = null, tint = BlazeOrange, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "OFFLINE NEAR-MISS HAZARD REPORTER",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        color = CrimsonRed
                    )
                }

                Text(
                    text = "Report physical hazards, blocked corridors, or leaking extinguishers immediately into the offline sync queue.",
                    fontSize = 10.sp,
                    color = MutedSlate
                )

                // Location Auto-fill from nearest tag
                Surface(
                    color = CardTintWhite,
                    shape = RoundedCornerShape(6.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, BorderStrokePeach),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Place, contentDescription = null, tint = BlazeOrange, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Auto-filled Location: $currentLocation",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = DeepCharcoal
                        )
                    }
                }

                // Hazard Category Picker
                Text("Hazard Category:", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MutedSlate)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Blocked Egress", "Electrical / Wire", "Chemical Spill").forEach { cat ->
                        val isSelected = nearMissCategory == cat
                        Surface(
                            onClick = { nearMissCategory = cat },
                            color = if (isSelected) BlazeOrange else CardTintWhite,
                            shape = RoundedCornerShape(6.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, if (isSelected) BlazeOrange else BorderStrokePeach),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = cat,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) PureWhite else DeepCharcoal,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 6.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = nearMissDescription,
                    onValueChange = { nearMissDescription = it },
                    label = { Text("Incident Description", fontSize = 11.sp) },
                    placeholder = { Text("e.g. Pallet propping open Exit B fire door", fontSize = 11.sp) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(90.dp)
                        .testTag("near_miss_desc_field"),
                    maxLines = 3
                )

                // Photo placeholder simulation
                Surface(
                    color = CardTintWhite,
                    shape = RoundedCornerShape(8.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, BorderStrokePeach),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Default.AddAPhoto, contentDescription = null, tint = MutedSlate, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Photo Attachment (Zero-Permission PhotoPicker Ready)", fontSize = 10.sp, color = MutedSlate)
                    }
                }

                Button(
                    onClick = {
                        if (nearMissDescription.isNotBlank()) {
                            viewModel.reportNearMiss(
                                category = nearMissCategory,
                                desc = nearMissDescription.trim(),
                                zone = currentLocation,
                                risk = nearMissRisk
                            )
                            nearMissDescription = ""
                            showNearMissSuccess = true
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BlazeOrange),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("submit_near_miss_button")
                ) {
                    Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save to Offline HSE Queue", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                if (showNearMissSuccess) {
                    Text(
                        text = "✅ Incident logged! Stored locally and pending sync to HSE database.",
                        color = EmeraldGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    // Modal: Issued Visitor Pass Preview
    createdVisitorPass?.let { pass ->
        AlertDialog(
            onDismissRequest = { createdVisitorPass = null },
            title = {
                Text("Emergency Visitor Pass Activated", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("${pass.name} (${pass.id})", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = CrimsonRed)
                    Text("Zone: ${pass.assignedZone}", fontSize = 11.sp, color = MutedSlate)
                    QrCodeCanvas(
                        content = "HAZORA|VISITOR|PASS_TEMP|BLDG_1|FL_2|${pass.id}|PASS|2026-10-31",
                        size = 150.dp,
                        qrColor = DeepCharcoal
                    )
                    Text("Visitor can show this QR at any assembly muster point for instant zero-connection check-in.", fontSize = 10.sp, color = MutedSlate, textAlign = TextAlign.Center)
                }
            },
            confirmButton = {
                Button(
                    onClick = { createdVisitorPass = null },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed)
                ) {
                    Text("Done")
                }
            }
        )
    }
}
