package com.example.hazora.ui.components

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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.hazora.model.*
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun OrgManagementDialog(
    currentUid: String,
    activeOrg: Organization?,
    sites: List<Site>,
    activeSiteId: String?,
    isArabic: Boolean,
    onSelectSite: (String) -> Unit,
    onCreateSite: (name: String, address: String) -> Unit,
    onAddMember: (memberUid: String, role: OrgRole) -> Unit,
    onUpdateIndustry: (IndustryProfile) -> Unit,
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var newSiteName by remember { mutableStateOf("") }
    var newSiteAddress by remember { mutableStateOf("") }
    var inviteUid by remember { mutableStateOf("") }
    var inviteRole by remember { mutableStateOf(OrgRole.INSPECTOR) }
    var copiedFeedback by remember { mutableStateOf(false) }

    val userRole = OrgRole.safeValueOf(activeOrg?.memberRoles?.get(currentUid))
    val isAdmin = activeOrg?.ownerUid == currentUid || userRole == OrgRole.ADMIN

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.CorporateFare, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(stringResource(R.string.drawer_org_sites), style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Active Org & Your Role
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(activeOrg?.name ?: "HAZORA Workspace", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(
                            text = if (isArabic) "دورك: ${userRole.labelAr}" else "Your Role: ${userRole.labelEn}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "UID: ${currentUid.take(16)}…",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(currentUid))
                                    copiedFeedback = true
                                }
                            ) {
                                Text(if (copiedFeedback) "Copied" else "Copy", fontSize = 11.sp)
                            }
                        }
                    }
                }

                // Sites Switcher
                Text("Sites & Buildings (${sites.size}/${activeOrg?.siteLimit ?: 10})", style = MaterialTheme.typography.labelLarge)
                sites.forEach { site ->
                    val selected = site.id == activeSiteId
                    Surface(
                        onClick = { onSelectSite(site.id) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Apartment, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(site.name, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                if (site.address.isNotBlank()) {
                                    Text(site.address, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            if (selected) {
                                Icon(Icons.Default.CheckCircle, contentDescription = "Active", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }

                if (isAdmin) {
                    HorizontalDivider()
                    Text("Add New Site", style = MaterialTheme.typography.labelLarge)
                    OutlinedTextField(
                        value = newSiteName,
                        onValueChange = { newSiteName = it },
                        label = { Text("Site Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newSiteAddress,
                        onValueChange = { newSiteAddress = it },
                        label = { Text("Address") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onCreateSite(newSiteName.trim(), newSiteAddress.trim())
                            newSiteName = ""
                            newSiteAddress = ""
                        },
                        enabled = newSiteName.trim().length >= 2,
                        modifier = Modifier.fillMaxWidth().testTag("create_new_site_button")
                    ) {
                        Icon(Icons.Default.AddBusiness, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Create Site")
                    }

                    HorizontalDivider()
                    Text("Industry Profile", style = MaterialTheme.typography.labelLarge)
                    val currentInd = IndustryProfile.safeValueOf(activeOrg?.industryProfile)
                    IndustryProfile.entries.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            pair.forEach { ind ->
                                FilterChip(
                                    selected = currentInd == ind,
                                    onClick = { onUpdateIndustry(ind) },
                                    label = { Text(if (isArabic) ind.displayNameAr else ind.displayNameEn, maxLines = 1, fontSize = 11.sp) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    HorizontalDivider()
                    Text("Add Team Member by UID (${activeOrg?.memberUids?.size ?: 1}/${activeOrg?.seatLimit ?: 75})", style = MaterialTheme.typography.labelLarge)
                    OutlinedTextField(
                        value = inviteUid,
                        onValueChange = { inviteUid = it },
                        label = { Text("Collaborator User UID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(OrgRole.MANAGER, OrgRole.INSPECTOR, OrgRole.VIEWER).forEach { role ->
                            FilterChip(
                                selected = inviteRole == role,
                                onClick = { inviteRole = role },
                                label = { Text(role.name, fontSize = 10.sp) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            onAddMember(inviteUid.trim(), inviteRole)
                            inviteUid = ""
                        },
                        enabled = inviteUid.trim().length >= 4,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Grant Role Access")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close))
            }
        }
    )
}

@Composable
fun PlanEntitlementsDialog(
    activeOrg: Organization?,
    sitesCount: Int,
    onDismiss: () -> Unit
) {
    val activeTier = SaasPlanTier.safeValueOf(activeOrg?.planTier)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Text(stringResource(R.string.drawer_plan_tier), style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Active Seats: ${activeOrg?.memberUids?.size ?: 1} / ${activeTier.seatLimit} • Sites: $sitesCount / ${activeTier.siteLimit}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                SaasPlanTier.entries.forEach { tier ->
                    val isCurrent = tier == activeTier
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isCurrent) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        border = androidx.compose.foundation.BorderStroke(
                            if (isCurrent) 2.dp else 1.dp,
                            if (isCurrent) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(tier.displayName, fontWeight = FontWeight.Bold)
                                Text("$${tier.monthlyPriceUsd}/mo", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                            Text(
                                "Up to ${tier.seatLimit} seats • ${tier.siteLimit} sites • Offline NFC/QR + PDF Certificates",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            if (isCurrent) {
                                Text("CURRENT PLAN", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                            }
                        }
                    }
                }
                Text(
                    "Plan tier changes and invoicing are managed through your enterprise billing contract.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close))
            }
        }
    )
}
