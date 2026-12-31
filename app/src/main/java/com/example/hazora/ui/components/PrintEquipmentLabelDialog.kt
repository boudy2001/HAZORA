package com.example.hazora.ui.components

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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.hazora.model.SafetyAsset
import com.example.hazora.print.LabelPrintManager
import com.example.ui.theme.*

@Composable
fun PrintEquipmentLabelDialog(
    asset: SafetyAsset,
    nfpaRating: NfpaRating,
    onDismiss: () -> Unit,
    onProgramNfc: (String) -> Unit
) {
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Print, contentDescription = null, tint = CrimsonRed)
                Text("Print NFPA Equipment Label", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Printable Physical Sticker Preview Card
                Surface(
                    color = PureWhite,
                    shape = RoundedCornerShape(10.dp),
                    border = androidx.compose.foundation.BorderStroke(2.dp, CrimsonRed),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Top Header Bar
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(CrimsonRed, RoundedCornerShape(4.dp))
                                .padding(vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "HAZORA LIFE SAFETY • CIVIL DEFENSE REGISTERED",
                                color = PureWhite,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black
                            )
                        }

                        // Equipment Title & ID
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = asset.name,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = DeepCharcoal,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "TAG ID: ${asset.id} • TYPE: ${asset.subtype}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = BlazeOrange
                            )
                            Text(
                                text = asset.locationDescription,
                                fontSize = 9.sp,
                                color = MutedSlate,
                                textAlign = TextAlign.Center
                            )
                        }

                        Divider(color = BorderStrokePeach)

                        // Center: QR Matrix + NFPA 704 Diamond
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                QrCodeCanvas(
                                    content = asset.tagPayload,
                                    size = 120.dp,
                                    qrColor = DeepCharcoal
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text("SCANNABLE QR", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = MutedSlate)
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                NfpaDiamondCanvas(
                                    rating = nfpaRating,
                                    size = 90.dp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("NFPA 704 RATING", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = MutedSlate)
                            }
                        }

                        Divider(color = BorderStrokePeach)

                        // Bottom Verification Stamp & Expiry
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Verified, contentDescription = null, tint = EmeraldGreen, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("PROOF-OF-PRESENCE VERIFIED", fontSize = 9.sp, fontWeight = FontWeight.Black, color = DarkEmeraldGreen)
                                }
                                Text("INSPECTED: ${asset.lastInspectionDate}", fontSize = 8.sp, color = MutedSlate)
                                Text("HYDROSTATIC DUE: ${asset.hydrostaticDueDate}", fontSize = 8.sp, color = DarkBlazeOrange, fontWeight = FontWeight.Bold)
                            }

                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .border(1.dp, EmeraldGreen, CircleShape)
                                    .padding(4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("HSE\nSEAL", fontSize = 7.sp, fontWeight = FontWeight.Black, color = EmeraldGreen, textAlign = TextAlign.Center)
                            }
                        }
                    }
                }

                Text(
                    text = "Compatible with Brother, Zebra, and ESC/POS Bluetooth & Wi-Fi 58mm/80mm label printers, or standard A4/Letter paper.",
                    fontSize = 10.sp,
                    color = MutedSlate,
                    textAlign = TextAlign.Center
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    LabelPrintManager.printEquipmentLabel(context, asset, asset.tagPayload, nfpaRating)
                },
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
                modifier = Modifier.testTag("print_label_confirm_button")
            ) {
                Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Print Label (Android Spooler)")
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    onProgramNfc(asset.tagPayload)
                    onDismiss()
                }
            ) {
                Icon(Icons.Default.Nfc, contentDescription = null, modifier = Modifier.size(16.dp), tint = BlazeOrange)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Write to NFC", color = BlazeOrange, fontWeight = FontWeight.Bold)
            }
        }
    )
}
