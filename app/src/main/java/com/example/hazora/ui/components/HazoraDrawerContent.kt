package com.example.hazora.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.hazora.viewmodel.HazoraTab
import com.example.ui.theme.*

@Composable
fun HazoraDrawerContent(
    isOnline: Boolean,
    overallScore: Int,
    pendingSyncCount: Int,
    onSelectTab: (HazoraTab) -> Unit,
    onOpenComplianceReport: () -> Unit,
    onOpenSignaturePad: () -> Unit,
    onTriggerMaintenanceAlarm: () -> Unit,
    onOpenSponsorRoiBrief: () -> Unit,
    onOpenPrintLabel: () -> Unit,
    onToggleNetworkMode: () -> Unit,
    onTestAudioVoice: () -> Unit,
    onResetScenarios: () -> Unit,
    onCloseDrawer: () -> Unit,
    modifier: Modifier = Modifier
) {
    ModalDrawerSheet(
        modifier = modifier
            .widthIn(max = 330.dp)
            .fillMaxHeight(),
        drawerContainerColor = PureWhite,
        drawerTonalElevation = 8.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            // Header: Industrial Safety Command Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CrimsonRed)
                    .padding(horizontal = 20.dp, vertical = 24.dp)
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(PureWhite),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = "Safety Seal",
                                tint = CrimsonRed,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "HAZORA HSE",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black,
                                color = PureWhite,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = "Enterprise Command Center",
                                fontSize = 11.sp,
                                color = PureWhite.copy(alpha = 0.85f),
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Status Pill Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (isOnline) LightEmeraldGreen else LightBlazeOrange
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (isOnline) EmeraldGreen else BlazeOrange)
                                )
                                Text(
                                    text = if (isOnline) "CLOUD SYNC" else "OFFLINE LOCAL",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isOnline) DarkEmeraldGreen else DarkBlazeOrange
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = PureWhite.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = "FACILITY SCORE: $overallScore%",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = PureWhite,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Section 1: Official Civil Defense & Compliance
            DrawerSectionHeader(title = "COMPLIANCE & GOVERNANCE")

            DrawerMenuItem(
                icon = Icons.Default.Verified,
                iconTint = DarkEmeraldGreen,
                title = "Civil Defense Audit Certificate",
                subtitle = "Generate official signed PDF & QR stamp",
                badge = "$overallScore%",
                testTag = "drawer_item_audit_pdf",
                onClick = {
                    onCloseDrawer()
                    onOpenComplianceReport()
                }
            )

            DrawerMenuItem(
                icon = Icons.Default.Draw,
                iconTint = CrimsonRed,
                title = "Inspector Digital Signature",
                subtitle = "Bézier vector pad for HSE attestation",
                testTag = "drawer_item_signature_pad",
                onClick = {
                    onCloseDrawer()
                    onOpenSignaturePad()
                }
            )

            DrawerMenuItem(
                icon = Icons.Default.NotificationsActive,
                iconTint = BlazeOrange,
                title = "14-Day Maintenance Alarms",
                subtitle = "Equipment hydrostatic & expiry schedules",
                badge = "Alarm Active",
                badgeColor = BlazeOrange,
                testTag = "drawer_item_maintenance_alarms",
                onClick = {
                    onCloseDrawer()
                    onTriggerMaintenanceAlarm()
                }
            )

            DrawerMenuItem(
                icon = Icons.Default.MonetizationOn,
                iconTint = WarningAmber,
                title = "Corporate Sponsor ROI Pitch",
                subtitle = "Commercial cost-saving & insurance brief",
                testTag = "drawer_item_sponsor_roi",
                onClick = {
                    onCloseDrawer()
                    onOpenSponsorRoiBrief()
                }
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp, horizontal = 16.dp), color = NeutralGrayBorder)

            // Section 2: Hardware & Provisioning Tools
            DrawerSectionHeader(title = "HARDWARE & DISPATCH")

            DrawerMenuItem(
                icon = Icons.Default.Print,
                iconTint = DeepCharcoal,
                title = "NFPA Equipment Label Station",
                subtitle = "Print 2D QR badge + anti-metal NFC",
                testTag = "drawer_item_print_labels",
                onClick = {
                    onCloseDrawer()
                    onOpenPrintLabel()
                }
            )

            DrawerMenuItem(
                icon = Icons.Default.Nfc,
                iconTint = BlazeOrange,
                title = "Anti-Metal Tag Studio",
                subtitle = "Program NDEF payloads & lock byte",
                testTag = "drawer_item_tag_studio",
                onClick = {
                    onCloseDrawer()
                    onSelectTab(HazoraTab.PROVISIONING)
                }
            )

            DrawerMenuItem(
                icon = Icons.Default.Map,
                iconTint = InfoSky,
                title = "Interactive Egress Map",
                subtitle = "Pinch-zoom blueprint with risk heatmaps",
                testTag = "drawer_item_egress_map",
                onClick = {
                    onCloseDrawer()
                    onSelectTab(HazoraTab.ESCAPE_MAP)
                }
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp, horizontal = 16.dp), color = NeutralGrayBorder)

            // Section 3: System Controls & Simulation
            DrawerSectionHeader(title = "SYSTEM & SIMULATION CONTROLS")

            DrawerMenuItem(
                icon = Icons.Default.VolumeUp,
                iconTint = DeepCharcoal,
                title = "Voice Warden TTS Alert",
                subtitle = "Test audio emergency evacuation voice",
                testTag = "drawer_item_voice_alert",
                onClick = {
                    onTestAudioVoice()
                }
            )

            DrawerMenuItem(
                icon = if (isOnline) Icons.Default.CloudOff else Icons.Default.CloudDone,
                iconTint = if (isOnline) DarkBlazeOrange else DarkEmeraldGreen,
                title = if (isOnline) "Switch to Pure Offline" else "Switch to Cloud Sync",
                subtitle = if (isOnline) "Zero cloud dependency emergency mode" else "Auto-sync to Civil Defense cloud ($pendingSyncCount pending)",
                testTag = "drawer_item_toggle_network",
                onClick = {
                    onToggleNetworkMode()
                }
            )

            DrawerMenuItem(
                icon = Icons.Default.RestartAlt,
                iconTint = CrimsonRed,
                title = "Reset Emergency Scenarios",
                subtitle = "Clear blocked exits, SOS strobe & drill timer",
                testTag = "drawer_item_reset_scenario",
                onClick = {
                    onResetScenarios()
                }
            )

            Spacer(modifier = Modifier.weight(1f, fill = false))

            // Footer
            Surface(
                color = CardTintWhite,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(10.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, BorderStrokePeach)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "HAZORA v3.2 Enterprise",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = DeepCharcoal
                    )
                    Text(
                        text = "Encrypted Local Storage • NFPA 10 & 72 Certified",
                        fontSize = 10.sp,
                        color = MutedSlate
                    )
                }
            }
        }
    }
}

@Composable
private fun DrawerSectionHeader(title: String) {
    Text(
        text = title,
        fontSize = 10.sp,
        fontWeight = FontWeight.ExtraBold,
        color = MutedSlate,
        letterSpacing = 1.sp,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
    )
}

@Composable
private fun DrawerMenuItem(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    badge: String? = null,
    badgeColor: Color = EmeraldGreen,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag),
        color = Color.Transparent
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(iconTint.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = DeepCharcoal
                )
                Text(
                    text = subtitle,
                    fontSize = 10.sp,
                    color = MutedSlate,
                    maxLines = 1
                )
            }

            if (badge != null) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = badgeColor.copy(alpha = 0.12f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, badgeColor.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = badge,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}
