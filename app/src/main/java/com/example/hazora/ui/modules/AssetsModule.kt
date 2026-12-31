package com.example.hazora.ui.modules

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.hazora.model.InspectionRecord
import com.example.hazora.model.InspectionStatus
import com.example.hazora.model.SafetyAsset
import com.example.hazora.viewmodel.HazoraViewModel
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun AssetsModule(
    viewModel: HazoraViewModel,
    inspectionHistory: List<InspectionRecord>,
    canEdit: Boolean,
    onInspectAsset: (SafetyAsset) -> Unit,
    onAddAssetCloud: (name: String, subtype: String, floorId: String, location: String, pressurePsi: Int, expiryDate: String) -> Unit,
    onDeleteAssetCloud: (String) -> Unit,
    onOpenTagStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val assets by viewModel.assets.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    var selectedStatus by remember { mutableStateOf<InspectionStatus?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var historyForAsset by remember { mutableStateOf<SafetyAsset?>(null) }

    val filteredAssets by remember(assets, searchQuery, selectedStatus) {
        derivedStateOf {
            assets.filter { asset ->
                val matchesStatus = selectedStatus == null || asset.status == selectedStatus
                val q = searchQuery.trim().lowercase()
                val matchesQuery = q.isEmpty() ||
                    asset.id.lowercase().contains(q) ||
                    asset.name.lowercase().contains(q) ||
                    asset.locationDescription.lowercase().contains(q) ||
                    asset.floorId.lowercase().contains(q)
                matchesStatus && matchesQuery
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.assets_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalIconButton(
                    onClick = onOpenTagStudio,
                    modifier = Modifier.testTag("assets_open_tag_studio_button")
                ) {
                    Icon(Icons.Default.Nfc, contentDescription = stringResource(R.string.drawer_tag_studio))
                }
                if (canEdit) {
                    Button(
                        onClick = { showAddDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("assets_add_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.assets_add))
                    }
                }
            }
        }

        // Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(stringResource(R.string.assets_search_hint)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("assets_search_input")
        )

        // Status Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedStatus == null,
                onClick = { selectedStatus = null },
                label = { Text("${stringResource(R.string.status_all)} (${assets.size})") }
            )
            listOf(InspectionStatus.PASS, InspectionStatus.WARN, InspectionStatus.FAIL).forEach { st ->
                val count = assets.count { it.status == st }
                val label = when (st) {
                    InspectionStatus.PASS -> stringResource(R.string.status_pass)
                    InspectionStatus.WARN -> stringResource(R.string.status_warn)
                    else -> stringResource(R.string.status_fail)
                }
                FilterChip(
                    selected = selectedStatus == st,
                    onClick = { selectedStatus = if (selectedStatus == st) null else st },
                    label = { Text("$label ($count)") }
                )
            }
        }

        // List or Empty State
        if (filteredAssets.isEmpty()) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Inventory2,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(48.dp)
                    )
                    Text(
                        text = stringResource(R.string.assets_empty_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.assets_empty_tip),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 84.dp)
            ) {
                items(filteredAssets, key = { it.id }) { asset ->
                    AssetInventoryCard(
                        asset = asset,
                        historyCount = inspectionHistory.count { it.assetId == asset.id },
                        canDelete = canEdit,
                        onInspect = { onInspectAsset(asset) },
                        onPrintLabel = { viewModel.openPrintLabelModal(asset) },
                        onViewHistory = { historyForAsset = asset },
                        onDelete = {
                            viewModel.removeLocalAsset(asset.id)
                            onDeleteAssetCloud(asset.id)
                        }
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        AddAssetDialog(
            onDismiss = { showAddDialog = false },
            onSave = { name, subtype, floorId, location, pressurePsi, expiryDate ->
                viewModel.addLocalAsset(name, subtype, floorId, location, pressurePsi, expiryDate)
                onAddAssetCloud(name, subtype, floorId, location, pressurePsi, expiryDate)
                showAddDialog = false
            }
        )
    }

    historyForAsset?.let { asset ->
        val matching = inspectionHistory.filter { it.assetId == asset.id }
        AlertDialog(
            onDismissRequest = { historyForAsset = null },
            title = { Text("${asset.name} • ${stringResource(R.string.assets_history)}") },
            text = {
                if (matching.isEmpty()) {
                    Text(
                        "No cloud inspection history recorded yet for ${asset.id}. Complete an inspection in the Scan tab to create an immutable audit log.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        matching.take(8).forEach { rec ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("${rec.status} • ${rec.inspectorName}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    Text(rec.checklistSummary, style = MaterialTheme.typography.bodyMedium)
                                    if (rec.notes.isNotBlank()) Text(rec.notes, style = MaterialTheme.typography.labelSmall)
                                    if (rec.photoSha256.isNotBlank()) {
                                        Text(
                                            text = "SHA-256: ${rec.photoSha256.take(18)}…",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.tertiary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { historyForAsset = null }) {
                    Text(stringResource(R.string.action_close))
                }
            }
        )
    }
}

@Composable
private fun AssetInventoryCard(
    asset: SafetyAsset,
    historyCount: Int,
    canDelete: Boolean,
    onInspect: () -> Unit,
    onPrintLabel: () -> Unit,
    onViewHistory: () -> Unit,
    onDelete: () -> Unit
) {
    val badgeContainer = when (asset.status) {
        InspectionStatus.PASS -> MaterialTheme.colorScheme.tertiaryContainer
        InspectionStatus.WARN -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.primaryContainer
    }
    val badgeContent = when (asset.status) {
        InspectionStatus.PASS -> MaterialTheme.colorScheme.onTertiaryContainer
        InspectionStatus.WARN -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onPrimaryContainer
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth().testTag("asset_card_${asset.id}")
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = asset.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${asset.id} • ${asset.floorId} • ${asset.locationDescription}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = badgeContainer
                ) {
                    Text(
                        text = asset.status.name,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeContent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("PSI: ${asset.pressurePsi}", fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Due: ${asset.hydrostaticDueDate}", fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (asset.daysUntilExpiry <= 14) {
                    Text("${asset.daysUntilExpiry}d left", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onInspect,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.FactCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.assets_inspect), fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = onPrintLabel,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.assets_print_label), fontSize = 12.sp)
                }
                IconButton(onClick = onViewHistory) {
                    BadgedBox(
                        badge = {
                            if (historyCount > 0) {
                                Badge { Text(historyCount.toString()) }
                            }
                        }
                    ) {
                        Icon(Icons.Default.History, contentDescription = stringResource(R.string.assets_history))
                    }
                }
                if (canDelete) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete asset", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun AddAssetDialog(
    onDismiss: () -> Unit,
    onSave: (name: String, subtype: String, floorId: String, location: String, pressurePsi: Int, expiryDate: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var subtype by remember { mutableStateOf("EXT_CO2") }
    var floorId by remember { mutableStateOf("FL_1") }
    var location by remember { mutableStateOf("") }
    var pressure by remember { mutableStateOf("195") }
    var expiry by remember { mutableStateOf("2027-12-31") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.assets_add)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Equipment Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("add_asset_name_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("EXT_CO2", "EXT_WATER", "EXT_POWDER", "HOSE_REEL", "SENSOR_SMOKE", "EYEWASH_STATION").forEach { st ->
                        FilterChip(selected = subtype == st, onClick = { subtype = st }, label = { Text(st, fontSize = 10.sp) })
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("FL_1", "FL_2", "FL_3", "OUTDOOR").forEach { fl ->
                        FilterChip(selected = floorId == fl, onClick = { floorId = fl }, label = { Text(fl, fontSize = 10.sp) })
                    }
                }
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("Location / Room") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pressure,
                        onValueChange = { pressure = it.filter { ch -> ch.isDigit() } },
                        label = { Text("PSI") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = expiry,
                        onValueChange = { expiry = it },
                        label = { Text("Expiry Date") },
                        singleLine = true,
                        modifier = Modifier.weight(1.4f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name.trim().ifBlank { "Safety Asset" },
                        subtype,
                        floorId,
                        location.trim().ifBlank { floorId },
                        pressure.toIntOrNull() ?: 195,
                        expiry.trim().ifBlank { "2027-12-31" }
                    )
                },
                enabled = name.trim().length >= 2,
                modifier = Modifier.testTag("save_new_asset_button")
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
