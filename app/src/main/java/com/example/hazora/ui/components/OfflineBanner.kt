package com.example.hazora.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*

@Composable
fun OfflineBanner(
    isOnline: Boolean,
    pendingSyncCount: Int,
    lastSyncTimestamp: String?,
    onToggleNetworkMode: () -> Unit,
    onSimulateSync: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = DeepCharcoal,
        contentColor = PureWhite,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left Status Pill: Online Cloud vs Offline Local DB
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    onClick = onToggleNetworkMode,
                    shape = RoundedCornerShape(4.dp),
                    color = if (isOnline) DarkEmeraldGreen.copy(alpha = 0.35f) else BlazeOrange.copy(alpha = 0.25f),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (isOnline) EmeraldGreen else BlazeOrange
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (isOnline) EmeraldGreen else BlazeOrange)
                        )
                        Icon(
                            imageVector = if (isOnline) Icons.Default.CloudQueue else Icons.Default.WifiOff,
                            contentDescription = if (isOnline) "Cloud Online" else "Offline Local",
                            tint = if (isOnline) EmeraldGreen else BlazeOrange,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = if (isOnline) "CLOUD LIVE" else "100% OFFLINE",
                            color = if (isOnline) EmeraldGreen else BlazeOrange,
                            fontWeight = FontWeight.Black,
                            fontSize = 9.sp,
                            letterSpacing = 0.5.sp
                        )
                    }
                }

                Text(
                    text = if (isOnline) "• Auto-Sync Active (HQ)" else "• Local DB • $pendingSyncCount Queued",
                    color = PureWhite.copy(alpha = 0.9f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }

            // Right Action: Toggle Mode or Force Sync
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Mode Toggle Button
                TextButton(
                    onClick = onToggleNetworkMode,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                    modifier = Modifier
                        .height(26.dp)
                        .testTag("toggle_network_mode_button")
                ) {
                    Text(
                        text = if (isOnline) "Test Offline" else "Go Online",
                        color = if (isOnline) BlazeOrange else EmeraldGreen,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Sync action button
                Button(
                    onClick = onSimulateSync,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isOnline) EmeraldGreen else BlazeOrange,
                        contentColor = PureWhite
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .height(26.dp)
                        .testTag("simulate_sync_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Sync,
                        contentDescription = "Sync",
                        modifier = Modifier.size(11.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = if (isOnline) "Sync HQ" else "Sync",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
