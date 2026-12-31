package com.example.hazora.ui.components

import androidx.compose.foundation.background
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.hazora.viewmodel.HazoraTab
import com.example.ui.theme.*

@Composable
fun HazoraDrawerContent(
    orgName: String,
    siteName: String,
    userDisplayName: String,
    userEmail: String,
    userRoleLabel: String,
    isOnline: Boolean,
    overallScore: Int,
    pendingSyncCount: Int,
    isArabic: Boolean,
    isDarkMode: Boolean,
    isDemoMode: Boolean,
    onSelectTab: (HazoraTab) -> Unit,
    onOpenOrgManager: () -> Unit,
    onOpenPlanTier: () -> Unit,
    onOpenComplianceReport: () -> Unit,
    onOpenSignaturePad: () -> Unit,
    onTriggerMaintenanceAlarm: () -> Unit,
    onOpenSponsorRoiBrief: () -> Unit,
    onOpenPrintLabel: () -> Unit,
    onToggleLanguage: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onToggleDemoMode: () -> Unit,
    onToggleNetworkMode: () -> Unit,
    onTestAudioVoice: () -> Unit,
    onResetScenarios: () -> Unit,
    onSignOut: () -> Unit,
    onCloseDrawer: () -> Unit,
    modifier: Modifier = Modifier
) {
    ModalDrawerSheet(
        modifier = modifier
            .widthIn(max = 336.dp)
            .fillMaxHeight(),
        drawerContainerColor = MaterialTheme.colorScheme.surface,
        drawerTonalElevation = 6.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            // SaaS Workspace Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.primary)
                    .padding(horizontal = 20.dp, vertical = 22.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(PureWhite),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = "HAZORA",
                                tint = CrimsonRed,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = orgName.ifBlank { "HAZORA Workspace" },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite,
                                maxLines = 1
                            )
                            Text(
                                text = "$siteName • $userRoleLabel",
                                fontSize = 11.sp,
                                color = PureWhite.copy(alpha = 0.85f),
                                maxLines = 1
                            )
                        }
                    }

                    Text(
                        text = "$userDisplayName ($userEmail)",
                        fontSize = 11.sp,
                        color = PureWhite.copy(alpha = 0.8f),
                        maxLines = 1
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                    text = if (isOnline) stringResource(R.string.sync_online) else "${stringResource(R.string.sync_offline)} ($pendingSyncCount)",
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
                                text = "SCORE: $overallScore%",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Section 1: SaaS Workspace & Teams
            DrawerSectionHeader(title = stringResource(R.string.drawer_section_workspace))

            DrawerMenuItem(
                icon = Icons.Default.CorporateFare,
                iconTint = MaterialTheme.colorScheme.primary,
                title = stringResource(R.string.drawer_org_sites),
                subtitle = "$orgName • $siteName",
                testTag = "drawer_item_org_manager",
                onClick = { onCloseDrawer(); onOpenOrgManager() }
            )

            DrawerMenuItem(
                icon = Icons.Default.WorkspacePremium,
                iconTint = MaterialTheme.colorScheme.secondary,
                title = stringResource(R.string.drawer_plan_tier),
                subtitle = "Seats, sites & billing entitlements",
                badge = "PRO",
                badgeColor = BlazeOrange,
                testTag = "drawer_item_plan_tier",
                onClick = { onCloseDrawer(); onOpenPlanTier() }
            )

            HorizontalDivider(Modifier.padding(vertical = 8.dp, horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)

            // Section 2: Compliance & Hardware
            DrawerSectionHeader(title = stringResource(R.string.drawer_section_compliance))

            DrawerMenuItem(
                icon = Icons.Default.Nfc,
                iconTint = BlazeOrange,
                title = stringResource(R.string.drawer_tag_studio),
                subtitle = "NDEF anti-metal payloads & lock byte",
                testTag = "drawer_item_tag_studio",
                onClick = { onCloseDrawer(); onSelectTab(HazoraTab.PROVISIONING) }
            )

            DrawerMenuItem(
                icon = Icons.Default.Print,
                iconTint = MaterialTheme.colorScheme.onSurface,
                title = "NFPA Equipment Label Station",
                subtitle = "Print 2D QR badge + safety stamp",
                testTag = "drawer_item_print_labels",
                onClick = { onCloseDrawer(); onOpenPrintLabel() }
            )

            DrawerMenuItem(
                icon = Icons.Default.Verified,
                iconTint = EmeraldGreen,
                title = stringResource(R.string.drawer_audit_pdf),
                subtitle = "Signed A4 certificate & QR stamp",
                badge = "$overallScore%",
                testTag = "drawer_item_audit_pdf",
                onClick = { onCloseDrawer(); onOpenComplianceReport() }
            )

            DrawerMenuItem(
                icon = Icons.Default.Draw,
                iconTint = CrimsonRed,
                title = stringResource(R.string.drawer_signature),
                subtitle = "Lead HSE inspector attestation",
                testTag = "drawer_item_signature_pad",
                onClick = { onCloseDrawer(); onOpenSignaturePad() }
            )

            DrawerMenuItem(
                icon = Icons.Default.NotificationsActive,
                iconTint = BlazeOrange,
                title = stringResource(R.string.drawer_alarms),
                subtitle = "Dispatch expiry & hydrostatic check",
                testTag = "drawer_item_maintenance_alarms",
                onClick = { onCloseDrawer(); onTriggerMaintenanceAlarm() }
            )

            DrawerMenuItem(
                icon = Icons.Default.MonetizationOn,
                iconTint = WarningAmber,
                title = stringResource(R.string.drawer_roi_brief),
                subtitle = "Enterprise savings & insurance tier",
                testTag = "drawer_item_sponsor_roi",
                onClick = { onCloseDrawer(); onOpenSponsorRoiBrief() }
            )

            HorizontalDivider(Modifier.padding(vertical = 8.dp, horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)

            // Section 3: Preferences & System
            DrawerSectionHeader(title = stringResource(R.string.drawer_section_preferences))

            DrawerSwitchItem(
                icon = Icons.Default.Language,
                title = stringResource(R.string.drawer_language),
                checked = isArabic,
                testTag = "drawer_toggle_language",
                onToggle = onToggleLanguage
            )

            DrawerSwitchItem(
                icon = Icons.Default.DarkMode,
                title = stringResource(R.string.drawer_dark_mode),
                checked = isDarkMode,
                testTag = "drawer_toggle_dark_mode",
                onToggle = onToggleDarkMode
            )

            DrawerSwitchItem(
                icon = Icons.Default.DeveloperMode,
                title = stringResource(R.string.drawer_demo_mode),
                checked = isDemoMode,
                testTag = "drawer_toggle_demo_mode",
                onToggle = onToggleDemoMode
            )

            DrawerMenuItem(
                icon = if (isOnline) Icons.Default.CloudOff else Icons.Default.CloudDone,
                iconTint = if (isOnline) BlazeOrange else EmeraldGreen,
                title = if (isOnline) "Switch to Pure Offline" else "Restore Cloud Sync",
                subtitle = "Emergency offline queue control",
                testTag = "drawer_item_toggle_network",
                onClick = onToggleNetworkMode
            )

            DrawerMenuItem(
                icon = Icons.Default.VolumeUp,
                iconTint = MaterialTheme.colorScheme.onSurface,
                title = "Voice Warden TTS Check",
                subtitle = "Test emergency audio guidance",
                testTag = "drawer_item_voice_alert",
                onClick = onTestAudioVoice
            )

            DrawerMenuItem(
                icon = Icons.Default.RestartAlt,
                iconTint = WarningAmber,
                title = "Reset Drill Scenarios",
                subtitle = "Clear exits, SOS & stopwatch",
                testTag = "drawer_item_reset_scenario",
                onClick = onResetScenarios
            )

            DrawerMenuItem(
                icon = Icons.Default.Logout,
                iconTint = CrimsonRed,
                title = stringResource(R.string.drawer_sign_out),
                subtitle = "Clear session & return to login",
                testTag = "drawer_item_sign_out",
                onClick = { onCloseDrawer(); onSignOut() }
            )

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun DrawerSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        letterSpacing = 0.8.sp,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
    )
}

@Composable
private fun DrawerSwitchItem(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    testTag: String,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = { onToggle() })
    }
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
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(iconTint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(19.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }

            if (badge != null) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = badgeColor.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = badge,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}
