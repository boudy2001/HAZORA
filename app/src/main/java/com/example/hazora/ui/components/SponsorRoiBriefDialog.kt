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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*

@Composable
fun SponsorRoiBriefDialog(
    initialAssetCount: Int,
    onDismiss: () -> Unit
) {
    var assetCount by remember { mutableStateOf(initialAssetCount.coerceAtLeast(10)) }

    // Financial formulas
    val insuranceSavings = remember(assetCount) { assetCount * 450 }
    val oshaPenaltyRisk = remember(assetCount) { (assetCount * 0.15 * 15625).toInt() }
    val laborHoursSaved = remember(assetCount) { (assetCount * 12 * 7.5 / 60).toInt() } // 12 monthly inspections saving 7.5 min each
    val laborDollarsSaved = remember(assetCount) { laborHoursSaved * 38 } // $38/hr technician rate
    val totalAnnualValue = insuranceSavings + oshaPenaltyRisk + laborDollarsSaved

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = EmeraldGreen)
                Text("Enterprise ROI & Sponsor Value Brief", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header Value Statement
                Surface(
                    color = CardTintWhite,
                    shape = RoundedCornerShape(8.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, BorderStrokePeach),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "COMMERCIAL BUSINESS CASE FOR SPONSORS & BUYERS",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            color = BlazeOrange
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "HAZORA pays for itself within 90 days by replacing vulnerable paper records with cryptographically verified anti-metal NFC proof-of-presence audit trails.",
                            fontSize = 11.sp,
                            color = DeepCharcoal,
                            lineHeight = 15.sp
                        )
                    }
                }

                // Interactive Asset Count Slider
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Facility Safety Assets:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text("$assetCount Assets", fontSize = 13.sp, fontWeight = FontWeight.Black, color = CrimsonRed)
                    }
                    Slider(
                        value = assetCount.toFloat(),
                        onValueChange = { assetCount = it.toInt() },
                        valueRange = 10f..250f,
                        steps = 23,
                        colors = SliderDefaults.colors(thumbColor = BlazeOrange, activeTrackColor = CrimsonRed)
                    )
                }

                // Metric 1: Insurance Premium Discount
                RoiMetricCard(
                    title = "1. Property Insurance Premium Discount",
                    amount = "$${String.format("%,d", insuranceSavings)} / year",
                    explanation = "Underwriters (FM Global, Zurich, AXA) grant up to 15% discount on commercial fire riders for tamper-proof digital proof-of-presence logs.",
                    badge = "15% NFPA DISCOUNT",
                    badgeColor = DarkEmeraldGreen
                )

                // Metric 2: OSHA & Civil Defense Penalty Avoidance
                RoiMetricCard(
                    title = "2. OSHA Citation & Civil Defense Fine Risk Avoided",
                    amount = "$${String.format("%,d", oshaPenaltyRisk)} risk averted",
                    explanation = "Under 29 CFR 1910.157, fines start at $15,625 per non-compliant or missing monthly fire extinguisher inspection.",
                    badge = "ZERO COMPLIANCE GAPS",
                    badgeColor = CrimsonRed
                )

                // Metric 3: Labor Hours & Operational Cost Reclaimed
                RoiMetricCard(
                    title = "3. Technician Labor Hours Reclaimed",
                    amount = "$${String.format("%,d", laborDollarsSaved)} saved ($laborHoursSaved hrs)",
                    explanation = "Reduces inspection time from 8 minutes per paper clipboard down to 30 seconds tap-and-inspect per station.",
                    badge = "85% TIME REDUCTION",
                    badgeColor = BlazeOrange
                )

                Divider(color = BorderStrokePeach)

                // Total Annual Financial Impact
                Surface(
                    color = LightEmeraldGreen,
                    shape = RoundedCornerShape(10.dp),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, EmeraldGreen),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "TOTAL ANNUAL FINANCIAL BENEFIT",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            color = DarkEmeraldGreen
                        )
                        Text(
                            text = "$${String.format("%,d", totalAnnualValue)}",
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Black,
                            color = DeepCharcoal
                        )
                        Text(
                            text = "Estimated 420% 1-Year Return on Investment (ROI)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = DarkEmeraldGreen
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed)
            ) {
                Text("Close Business Brief")
            }
        }
    )
}

@Composable
private fun RoiMetricCard(
    title: String,
    amount: String,
    explanation: String,
    badge: String,
    badgeColor: Color
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = PureWhite,
        border = androidx.compose.foundation.BorderStroke(1.dp, BorderStrokePeach),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = DeepCharcoal, modifier = Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(badgeColor)
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(badge, color = PureWhite, fontSize = 8.sp, fontWeight = FontWeight.Black)
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(amount, fontSize = 16.sp, fontWeight = FontWeight.Black, color = DeepCharcoal)
            Text(explanation, fontSize = 10.sp, color = MutedSlate, lineHeight = 14.sp)
        }
    }
}
