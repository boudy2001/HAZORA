package com.example.hazora.ui.modules

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.hazora.viewmodel.HazoraViewModel
import com.example.ui.theme.*

enum class MapFloorZone(val id: String, val title: String, val hazardLevel: String, val hazardColor: Color) {
    LEFT_WING("ZONE_LEFT", "West Wing (Rooms 201-204)", "MODERATE RISK", WarningAmber),
    CENTRAL_CORRIDOR("ZONE_CENTER", "Central Corridor B", "LOW RISK / EGRESS", EmeraldGreen),
    RIGHT_WING("ZONE_RIGHT", "Server Lab & Battery Room", "HIGH RISK (480V)", CrimsonRed)
}

@Composable
fun EscapeMapModule(
    viewModel: HazoraViewModel,
    modifier: Modifier = Modifier
) {
    val locationZone by viewModel.currentZoneLocation.collectAsState()
    val isPrimaryExitBlocked by viewModel.isPrimaryExitBlocked.collectAsState()
    val isSosTrappedActive by viewModel.isSosTrappedActive.collectAsState()
    val strobeToggle by viewModel.strobeToggle.collectAsState()

    var showTriageModal by remember { mutableStateOf(false) }

    // Multi-touch Zoom & Pan State
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    // Hazard Risk Heatmap Toggle
    var showRiskHeatmap by remember { mutableStateOf(false) }

    // Selected Zone Inspection
    var selectedZone by remember { mutableStateOf<MapFloorZone?>(null) }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(PureWhite)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header Location Card (Zero-Hardware Positioning)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CardTintWhite,
                border = androidx.compose.foundation.BorderStroke(1.dp, BorderStrokePeach),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.GpsFixed, contentDescription = null, tint = BlazeOrange, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "ZERO-HARDWARE INDOOR POSITION",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = BlazeOrange
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = locationZone,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = DeepCharcoal
                        )
                        Text(
                            text = if (isPrimaryExitBlocked) "⚠️ ROUTE REROUTED: Proceeding to Secondary Exit A" else "✅ NOMINAL: Follow Green Primary Path to Exit B",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isPrimaryExitBlocked) BlazeOrange else EmeraldGreen
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (isPrimaryExitBlocked) BlazeOrange else EmeraldGreen)
                            .padding(8.dp)
                    ) {
                        Icon(
                            imageVector = if (isPrimaryExitBlocked) Icons.Default.AltRoute else Icons.Default.DirectionsWalk,
                            contentDescription = null,
                            tint = PureWhite,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Layer Switcher: Standard Egress vs Hazard Risk Heatmap
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = !showRiskHeatmap,
                    onClick = { showRiskHeatmap = false },
                    label = { Text("Standard Egress Routes", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    leadingIcon = {
                        Icon(Icons.Default.Navigation, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldGreen,
                        selectedLabelColor = PureWhite,
                        selectedLeadingIconColor = PureWhite
                    ),
                    modifier = Modifier.weight(1f).testTag("filter_egress_routes")
                )

                FilterChip(
                    selected = showRiskHeatmap,
                    onClick = { showRiskHeatmap = true },
                    label = { Text("Hazard Risk Heatmap", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    leadingIcon = {
                        Icon(Icons.Default.LocalFireDepartment, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CrimsonRed,
                        selectedLabelColor = PureWhite,
                        selectedLeadingIconColor = PureWhite
                    ),
                    modifier = Modifier.weight(1f).testTag("filter_risk_heatmap")
                )
            }

            // 1. Interactive Architectural Floor Map Canvas with Pinch-Zoom & Pan
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = if (showRiskHeatmap) Color(0xFF1E212B) else PureWhite),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, if (showRiskHeatmap) CrimsonRed.copy(alpha = 0.5f) else BorderStrokePeach),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(320.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .testTag("interactive_floor_map_card")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                scale = (scale * zoom).coerceIn(1.0f, 3.5f)
                                if (scale > 1.0f) {
                                    val maxOffsetX = 200f * (scale - 1f)
                                    val maxOffsetY = 150f * (scale - 1f)
                                    offset = Offset(
                                        x = (offset.x + pan.x).coerceIn(-maxOffsetX, maxOffsetX),
                                        y = (offset.y + pan.y).coerceIn(-maxOffsetY, maxOffsetY)
                                    )
                                } else {
                                    offset = Offset.Zero
                                }
                            }
                        }
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onDoubleTap = {
                                    if (scale > 1.2f) {
                                        scale = 1.0f
                                        offset = Offset.Zero
                                    } else {
                                        scale = 2.0f
                                    }
                                }
                            )
                        }
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offset.x
                                translationY = offset.y
                            }
                    ) {
                        val w = size.width
                        val h = size.height

                        val roomBgColor = if (showRiskHeatmap) Color(0xFF282C37) else Color(0xFFF3F4F6)
                        val strokeColor = if (showRiskHeatmap) Color(0xFF3F4452) else BorderStrokePeach

                        // Left Wing: Rooms 201-204 & West Stairwell (Exit A)
                        val leftWingSelected = selectedZone == MapFloorZone.LEFT_WING
                        drawRect(
                            color = if (leftWingSelected) WarningAmber.copy(alpha = 0.25f) else roomBgColor,
                            topLeft = Offset(w * 0.05f, h * 0.15f),
                            size = Size(w * 0.25f, h * 0.7f)
                        )
                        drawRect(
                            color = if (leftWingSelected) WarningAmber else strokeColor,
                            topLeft = Offset(w * 0.05f, h * 0.15f),
                            size = Size(w * 0.25f, h * 0.7f),
                            style = Stroke(width = if (leftWingSelected) 3.5.dp.toPx() else 2.dp.toPx())
                        )

                        // Central Hall & Corridor B
                        val centerSelected = selectedZone == MapFloorZone.CENTRAL_CORRIDOR
                        drawRect(
                            color = if (centerSelected) EmeraldGreen.copy(alpha = 0.2f) else (if (showRiskHeatmap) Color(0xFF222631) else Color(0xFFFAFAFA)),
                            topLeft = Offset(w * 0.32f, h * 0.35f),
                            size = Size(w * 0.36f, h * 0.3f)
                        )
                        drawRect(
                            color = if (centerSelected) EmeraldGreen else strokeColor,
                            topLeft = Offset(w * 0.32f, h * 0.35f),
                            size = Size(w * 0.36f, h * 0.3f),
                            style = Stroke(width = if (centerSelected) 3.5.dp.toPx() else 2.dp.toPx())
                        )

                        // Right Wing: Server Lab & East Stairwell (Exit B)
                        val rightWingSelected = selectedZone == MapFloorZone.RIGHT_WING
                        drawRect(
                            color = if (rightWingSelected) CrimsonRed.copy(alpha = 0.25f) else roomBgColor,
                            topLeft = Offset(w * 0.70f, h * 0.15f),
                            size = Size(w * 0.25f, h * 0.7f)
                        )
                        drawRect(
                            color = if (rightWingSelected) CrimsonRed else strokeColor,
                            topLeft = Offset(w * 0.70f, h * 0.15f),
                            size = Size(w * 0.25f, h * 0.7f),
                            style = Stroke(width = if (rightWingSelected) 3.5.dp.toPx() else 2.dp.toPx())
                        )

                        // --- HAZARD RISK HEATMAP OVERLAY ---
                        if (showRiskHeatmap) {
                            // High Hazard Thermal Heatmap (Right Wing: 480V Li-Ion Battery Lab)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        CrimsonRed.copy(alpha = 0.70f),
                                        WarningAmber.copy(alpha = 0.45f),
                                        Color.Transparent
                                    ),
                                    center = Offset(w * 0.82f, h * 0.50f),
                                    radius = w * 0.22f
                                ),
                                radius = w * 0.22f,
                                center = Offset(w * 0.82f, h * 0.50f)
                            )

                            // Moderate Hazard Thermal Heatmap (Left Wing: Chemical Room 204)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        WarningAmber.copy(alpha = 0.60f),
                                        LightBlazeOrange.copy(alpha = 0.30f),
                                        Color.Transparent
                                    ),
                                    center = Offset(w * 0.17f, h * 0.50f),
                                    radius = w * 0.18f
                                ),
                                radius = w * 0.18f,
                                center = Offset(w * 0.17f, h * 0.50f)
                            )

                            // Safe Egress Zone Glow (West Stairwell Exit A)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        EmeraldGreen.copy(alpha = 0.50f),
                                        LightEmeraldGreen.copy(alpha = 0.20f),
                                        Color.Transparent
                                    ),
                                    center = Offset(w * 0.18f, h * 0.25f),
                                    radius = w * 0.15f
                                ),
                                radius = w * 0.15f,
                                center = Offset(w * 0.18f, h * 0.25f)
                            )
                        }

                        // --- Egress Routes ---
                        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 12f), 0f)

                        if (!isPrimaryExitBlocked) {
                            // Primary Escape Path: User (Center) to East Exit B (Green)
                            drawLine(
                                color = EmeraldGreen,
                                start = Offset(w * 0.48f, h * 0.50f),
                                end = Offset(w * 0.82f, h * 0.25f),
                                strokeWidth = 5.dp.toPx(),
                                pathEffect = dashEffect
                            )
                        } else {
                            // Blocked marker at Exit B (Red X)
                            drawLine(
                                color = CrimsonRed,
                                start = Offset(w * 0.72f, h * 0.40f),
                                end = Offset(w * 0.86f, h * 0.60f),
                                strokeWidth = 6.dp.toPx()
                            )
                            drawLine(
                                color = CrimsonRed,
                                start = Offset(w * 0.86f, h * 0.40f),
                                end = Offset(w * 0.72f, h * 0.60f),
                                strokeWidth = 6.dp.toPx()
                            )

                            // Dynamic Reroute Path: User (Center) to West Exit A (Blaze Orange)
                            drawLine(
                                color = BlazeOrange,
                                start = Offset(w * 0.48f, h * 0.50f),
                                end = Offset(w * 0.18f, h * 0.25f),
                                strokeWidth = 6.dp.toPx(),
                                pathEffect = dashEffect
                            )
                        }

                        // User Position Marker (Center Corridor B)
                        drawCircle(
                            color = CrimsonRed.copy(alpha = 0.25f),
                            radius = 20.dp.toPx(),
                            center = Offset(w * 0.48f, h * 0.50f)
                        )
                        drawCircle(
                            color = CrimsonRed,
                            radius = 8.dp.toPx(),
                            center = Offset(w * 0.48f, h * 0.50f)
                        )

                        // Exit A Marker
                        drawCircle(
                            color = if (isPrimaryExitBlocked) BlazeOrange else EmeraldGreen,
                            radius = 12.dp.toPx(),
                            center = Offset(w * 0.18f, h * 0.25f)
                        )

                        // Exit B Marker
                        drawCircle(
                            color = if (isPrimaryExitBlocked) CrimsonRed else EmeraldGreen,
                            radius = 12.dp.toPx(),
                            center = Offset(w * 0.82f, h * 0.25f)
                        )
                    }

                    // Map Labels Overlay
                    Text(
                        text = "EXIT A (WEST)",
                        color = if (isPrimaryExitBlocked) BlazeOrange else EmeraldGreen,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(start = 14.dp, top = 14.dp)
                    )

                    Text(
                        text = if (isPrimaryExitBlocked) "EXIT B BLOCKED" else "PRIMARY EXIT B",
                        color = if (isPrimaryExitBlocked) CrimsonRed else EmeraldGreen,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(end = 14.dp, top = 14.dp)
                    )

                    Text(
                        text = "YOU ARE HERE",
                        color = CrimsonRed,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .offset(y = 28.dp)
                    )

                    // Floating Zoom HUD Controls (Top Right)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = PureWhite.copy(alpha = 0.95f),
                        shadowElevation = 4.dp,
                        border = androidx.compose.foundation.BorderStroke(1.dp, BorderStrokePeach),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(4.dp)
                        ) {
                            IconButton(
                                onClick = { scale = (scale - 0.4f).coerceIn(1.0f, 3.5f) },
                                modifier = Modifier.size(32.dp).testTag("zoom_out_button")
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Zoom Out", modifier = Modifier.size(18.dp), tint = DeepCharcoal)
                            }

                            Text(
                                text = "${(scale * 100).toInt()}%",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = DeepCharcoal,
                                modifier = Modifier
                                    .clickable {
                                        scale = 1.0f
                                        offset = Offset.Zero
                                    }
                                    .padding(horizontal = 4.dp)
                            )

                            IconButton(
                                onClick = { scale = (scale + 0.4f).coerceIn(1.0f, 3.5f) },
                                modifier = Modifier.size(32.dp).testTag("zoom_in_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Zoom In", modifier = Modifier.size(18.dp), tint = DeepCharcoal)
                            }

                            IconButton(
                                onClick = {
                                    scale = 1.0f
                                    offset = Offset.Zero
                                },
                                modifier = Modifier.size(32.dp).testTag("zoom_reset_button")
                            ) {
                                Icon(Icons.Default.FilterCenterFocus, contentDescription = "Reset Zoom", modifier = Modifier.size(18.dp), tint = BlazeOrange)
                            }
                        }
                    }
                }
            }

            // Zone Selection Chips
            Text(
                text = "INSPECT FACILITY ZONES & HAZARDS:",
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MutedSlate,
                letterSpacing = 0.5.sp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MapFloorZone.values().forEach { zone ->
                    val isSelected = selectedZone == zone
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) zone.hazardColor.copy(alpha = 0.15f) else CardTintWhite,
                        border = androidx.compose.foundation.BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) zone.hazardColor else BorderStrokePeach
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                selectedZone = if (selectedZone == zone) null else zone
                            }
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = when (zone) {
                                    MapFloorZone.LEFT_WING -> "West Wing"
                                    MapFloorZone.CENTRAL_CORRIDOR -> "Corridor B"
                                    MapFloorZone.RIGHT_WING -> "Server Lab"
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = DeepCharcoal
                            )
                            Text(
                                text = zone.hazardLevel,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = zone.hazardColor
                            )
                        }
                    }
                }
            }

            // Zone Inspection Detail Card (When Zone Selected)
            if (selectedZone != null) {
                val zone = selectedZone!!
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CardTintWhite,
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, zone.hazardColor),
                    modifier = Modifier.fillMaxWidth().testTag("zone_detail_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.Info, contentDescription = null, tint = zone.hazardColor, modifier = Modifier.size(18.dp))
                                Text(text = zone.title, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = DeepCharcoal)
                            }
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = zone.hazardColor
                            ) {
                                Text(
                                    text = zone.hazardLevel,
                                    color = PureWhite,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Text(
                            text = when (zone) {
                                MapFloorZone.LEFT_WING -> "Stationed Assets: Extinguisher ID_021 (CO2), Smoke Detector SEN_03, First-Aid Kit.\nEgress: Take West Stairwell A (Distance: 12 meters)."
                                MapFloorZone.CENTRAL_CORRIDOR -> "Stationed Assets: Emergency Hose Reel H_01, Automated Exit Sign Strobe.\nEgress: Direct corridor path to East Exit B or West Exit A."
                                MapFloorZone.RIGHT_WING -> "Stationed Assets: High-Capacity CO2 Flooding System, Heat Sensors.\nHazard: 480V Li-Ion battery racks. Immediate evacuation recommended in alarm."
                            },
                            fontSize = 11.sp,
                            color = MutedSlate,
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            // 2. Dynamic Emergency CTAs (Red & Orange)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Primary Exit Blocked! Dynamic Reroute Button
                Button(
                    onClick = { viewModel.togglePrimaryExitBlocked() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isPrimaryExitBlocked) EmeraldGreen else BlazeOrange,
                        contentColor = PureWhite
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("dynamic_reroute_button")
                ) {
                    Icon(
                        imageVector = if (isPrimaryExitBlocked) Icons.Default.Restore else Icons.Default.Block,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isPrimaryExitBlocked) "Restore Exit B" else "Exit B Blocked! Reroute",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }

                // SOS Trapped Emergency Beacon Button
                Button(
                    onClick = { viewModel.toggleSosTrapped() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSosTrappedActive) DeepCharcoal else CrimsonRed,
                        contentColor = PureWhite
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("sos_trapped_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Sos,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isSosTrappedActive) "Cancel Siren & SOS" else "SOS I Am Trapped!",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // 3. Offline Pocket First-Aid Triage Cards Button
            Button(
                onClick = { showTriageModal = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = PureWhite,
                    contentColor = CrimsonRed
                ),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, CrimsonRed),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .testTag("open_triage_cards_button")
            ) {
                Icon(imageVector = Icons.Default.MedicalServices, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "3 Offline Pocket First-Aid Triage Cards",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // SOS Distress Visual Screen Strobe (Red / White Flash Overlay)
        if (isSosTrappedActive) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(if (strobeToggle) CrimsonRed.copy(alpha = 0.85f) else PureWhite.copy(alpha = 0.85f)),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = androidx.compose.foundation.BorderStroke(2.dp, CrimsonRed),
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .padding(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Warning, contentDescription = null, tint = CrimsonRed, modifier = Modifier.size(48.dp))
                        Text(
                            text = "DISTRESS BEACON BROADCASTING",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            color = CrimsonRed
                        )
                        Text(
                            text = "Offline packet: SOS_TRAPPED | Floor 2 Corridor B | Beacon ID_MARCUS\nWardens alerted on local mesh network.",
                            fontSize = 11.sp,
                            color = DeepCharcoal,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = { viewModel.toggleSosTrapped() },
                            colors = ButtonDefaults.buttonColors(containerColor = DeepCharcoal)
                        ) {
                            Text("Disarm Beacon & Siren")
                        }
                    }
                }
            }
        }
    }

    // 3 Pocket First-Aid Triage Cards Dialog
    if (showTriageModal) {
        PocketTriageCardsDialog(onDismiss = { showTriageModal = false })
    }
}

@Composable
private fun PocketTriageCardsDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Healing, contentDescription = null, tint = CrimsonRed)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Pocket First-Aid Triage", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Card 1: Smoke Inhalation
                TriageCardItem(
                    title = "CARD 1: SMOKE INHALATION",
                    tag = "AIRWAY TRIAGE",
                    tagColor = BlazeOrange,
                    steps = listOf(
                        "Immediately get victim below smoke layer (crawl on hands & knees).",
                        "Cover mouth/nose with damp cloth if available.",
                        "Loosen restrictive clothing around neck and chest.",
                        "Monitor breathing; do NOT administer liquids if semi-conscious."
                    )
                )

                // Card 2: Thermal Burns
                TriageCardItem(
                    title = "CARD 2: THERMAL BURNS",
                    tag = "BURNS & SCALDS",
                    tagColor = CrimsonRed,
                    steps = listOf(
                        "Cool burn immediately under clean running water for 10-20 minutes.",
                        "Do NOT use ice, butter, or greasy ointments.",
                        "Cover loosely with sterile non-adherent dressing or clean cling film.",
                        "Do NOT burst blistered skin."
                    )
                )

                // Card 3: Severe Bleeding
                TriageCardItem(
                    title = "CARD 3: SEVERE ARTERIAL BLEEDING",
                    tag = "HEMORRHAGE CONTROL",
                    tagColor = CrimsonRed,
                    steps = listOf(
                        "Apply direct firm pressure to wound using sterile pad or clean cloth.",
                        "Maintain continuous pressure for at least 5 minutes without peeking.",
                        "Elevate injured limb above heart level if no fractures suspected.",
                        "Apply pressure bandage; apply tourniquet 2-3 inches above wound if life-threatening."
                    )
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close Triage Cards", color = CrimsonRed, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun TriageCardItem(
    title: String,
    tag: String,
    tagColor: Color,
    steps: List<String>
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = CardTintWhite,
        border = androidx.compose.foundation.BorderStroke(1.dp, BorderStrokePeach),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = title, fontSize = 11.sp, fontWeight = FontWeight.Black, color = DeepCharcoal)
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = tagColor.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = tag,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = tagColor,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }
            }

            steps.forEachIndexed { index, step ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = "${index + 1}.",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = tagColor
                    )
                    Text(
                        text = step,
                        fontSize = 10.sp,
                        color = DeepCharcoal,
                        lineHeight = 14.sp
                    )
                }
            }
        }
    }
}
