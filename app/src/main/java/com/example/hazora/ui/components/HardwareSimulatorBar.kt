package com.example.hazora.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*

data class TestPayloadItem(
    val label: String,
    val subtext: String,
    val icon: ImageVector,
    val isWarning: Boolean,
    val payload: String
)

@Composable
fun HardwareSimulatorBar(
    onSelectPayload: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var isExpanded by remember { mutableStateOf(false) }

    val payloads = remember {
        listOf(
            TestPayloadItem(
                label = "CO2 Extinguisher (FL 2)",
                subtext = "ID_014 • PASS",
                icon = Icons.Default.FireExtinguisher,
                isWarning = false,
                payload = "HAZORA|ASSET|EXT_CO2|BLDG_1|FL_2|ID_014|PASS|2026-10-24"
            ),
            TestPayloadItem(
                label = "Water Extinguisher (FL 1)",
                subtext = "ID_008 • PASS",
                icon = Icons.Default.WaterDrop,
                isWarning = false,
                payload = "HAZORA|ASSET|EXT_WATER|BLDG_1|FL_1|ID_008|PASS|2026-10-24"
            ),
            TestPayloadItem(
                label = "Dry Powder (FL 3)",
                subtext = "ID_021 • Expiring in 9d",
                icon = Icons.Default.Warning,
                isWarning = true,
                payload = "HAZORA|ASSET|EXT_POWDER|BLDG_1|FL_3|ID_021|WARN|2026-05-10"
            ),
            TestPayloadItem(
                label = "Fire Hose Cabinet (FL 2)",
                subtext = "ID_003 • 90 PSI",
                icon = Icons.Default.Shower,
                isWarning = false,
                payload = "HAZORA|ASSET|HOSE_REEL|BLDG_1|FL_2|ID_003|PASS|2026-10-24"
            ),
            TestPayloadItem(
                label = "Smoke Detector (FL 1)",
                subtext = "ID_088 • Optical Loop",
                icon = Icons.Default.Sensors,
                isWarning = false,
                payload = "HAZORA|ASSET|SENSOR_SMOKE|BLDG_1|FL_1|ID_088|PASS|2026-10-24"
            ),
            TestPayloadItem(
                label = "Corridor Zone Tag (FL 2)",
                subtext = "CORRIDOR_B • Exit B",
                icon = Icons.Default.Navigation,
                isWarning = false,
                payload = "HAZORA|ZONE|CORRIDOR_B|BLDG_1|FL_2|EXIT_B|ACTIVE|2026-10-24"
            ),
            TestPayloadItem(
                label = "Assembly Point Tag",
                subtext = "AP_01 • Outdoor Zone 1",
                icon = Icons.Default.Flag,
                isWarning = false,
                payload = "HAZORA|MUSTER|POINT_A|OUTDOOR|ZONE_1|AP_01|ACTIVE|2026-10-24"
            )
        )
    }

    Surface(
        color = CardTintWhite,
        tonalElevation = 1.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Nfc,
                        contentDescription = "NFC Tap Simulator",
                        tint = BlazeOrange,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Simulate QR / Anti-Metal NFC Hardware Tap",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = DeepCharcoal
                    )
                }

                TextButton(
                    onClick = { isExpanded = !isExpanded },
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                    modifier = Modifier.height(24.dp)
                ) {
                    Text(
                        text = if (isExpanded) "Hide Chips" else "Show 7 Tags",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = CrimsonRed
                    )
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = CrimsonRed,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    payloads.forEach { item ->
                        Surface(
                            onClick = { onSelectPayload(item.payload) },
                            shape = RoundedCornerShape(8.dp),
                            color = if (item.isWarning) LightBlazeOrange else PureWhite,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (item.isWarning) BlazeOrange else BorderStrokePeach
                            ),
                            modifier = Modifier.testTag("tag_chip_${item.label}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.label,
                                    tint = if (item.isWarning) BlazeOrange else CrimsonRed,
                                    modifier = Modifier.size(16.dp)
                                )
                                Column {
                                    Text(
                                        text = item.label,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = DeepCharcoal
                                    )
                                    Text(
                                        text = item.subtext,
                                        fontSize = 9.sp,
                                        color = if (item.isWarning) DarkBlazeOrange else MutedSlate
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
