package com.example.hazora.ui.components

import android.graphics.Bitmap
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.*

@Composable
fun SignaturePadDialog(
    initialInspectorName: String = "Eng. Tariq Al-Mansoor",
    initialLicense: String = "CD-HSE-99420-A",
    initialAgency: String = "Civil Defense & Fire Safety Directorate",
    onDismiss: () -> Unit,
    onSignatureCaptured: (name: String, license: String, agency: String, signatureBitmap: Bitmap?) -> Unit
) {
    var inspectorName by remember { mutableStateOf(initialInspectorName) }
    var licenseNumber by remember { mutableStateOf(initialLicense) }
    var agencyName by remember { mutableStateOf(initialAgency) }

    // Multi-stroke drawing state
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    var currentStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var canvasSize by remember { mutableStateOf(IntSize(600, 260)) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .padding(12.dp)
                .clip(RoundedCornerShape(18.dp)),
            color = PureWhite,
            border = androidx.compose.foundation.BorderStroke(2.dp, CrimsonRed),
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header with Badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = CrimsonRed,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Draw,
                                    contentDescription = null,
                                    tint = PureWhite,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "HSE INSPECTOR DIGITAL SIGNATURE",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black,
                                color = CrimsonRed
                            )
                            Text(
                                text = "NFPA / Civil Defense Legal Chain-of-Custody",
                                fontSize = 10.sp,
                                color = MutedSlate
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = DeepCharcoal)
                    }
                }

                // Inspector Metadata Fields
                OutlinedTextField(
                    value = inspectorName,
                    onValueChange = { inspectorName = it },
                    label = { Text("Lead Inspector Full Name") },
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = CrimsonRed) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CrimsonRed,
                        focusedLabelColor = CrimsonRed
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("inspector_name_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = licenseNumber,
                        onValueChange = { licenseNumber = it },
                        label = { Text("HSE Certification / License #") },
                        leadingIcon = { Icon(Icons.Default.Badge, contentDescription = null, tint = BlazeOrange) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BlazeOrange,
                            focusedLabelColor = BlazeOrange
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("inspector_license_input")
                    )

                    OutlinedTextField(
                        value = agencyName,
                        onValueChange = { agencyName = it },
                        label = { Text("Regulatory Agency") },
                        leadingIcon = { Icon(Icons.Default.AccountBalance, contentDescription = null, tint = DeepCharcoal) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = DeepCharcoal,
                            focusedLabelColor = DeepCharcoal
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }

                // Drawing Canvas Instructions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "TOUCH SIGNATURE PAD (DRAW SIGNATURE BELOW):",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = DeepCharcoal
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(
                            onClick = {
                                if (strokes.isNotEmpty()) {
                                    strokes.removeAt(strokes.lastIndex)
                                }
                            },
                            enabled = strokes.isNotEmpty(),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Icon(Icons.Default.Undo, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Undo", fontSize = 11.sp)
                        }

                        TextButton(
                            onClick = {
                                strokes.clear()
                                currentStroke = emptyList()
                            },
                            enabled = strokes.isNotEmpty() || currentStroke.isNotEmpty(),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(14.dp), tint = CrimsonRed)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Clear", fontSize = 11.sp, color = CrimsonRed)
                        }
                    }
                }

                // Touch Drawing Surface
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(CardTintWhite)
                        .border(1.5.dp, BorderStrokePeach, RoundedCornerShape(12.dp))
                        .onSizeChanged { canvasSize = it }
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    currentStroke = listOf(offset)
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    currentStroke = currentStroke + change.position
                                },
                                onDragEnd = {
                                    if (currentStroke.isNotEmpty()) {
                                        strokes.add(currentStroke)
                                        currentStroke = emptyList()
                                    }
                                },
                                onDragCancel = {
                                    currentStroke = emptyList()
                                }
                            )
                        }
                        .testTag("signature_drawing_canvas")
                ) {
                    // Guidance baseline for signature
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val lineY = size.height * 0.78f
                        drawLine(
                            color = BorderStrokePeach,
                            start = Offset(24f, lineY),
                            end = Offset(size.width - 24f, lineY),
                            strokeWidth = 2f
                        )

                        // Render committed strokes
                        strokes.forEach { strokeList ->
                            if (strokeList.size > 1) {
                                val path = Path().apply {
                                    moveTo(strokeList.first().x, strokeList.first().y)
                                    for (i in 1 until strokeList.size) {
                                        lineTo(strokeList[i].x, strokeList[i].y)
                                    }
                                }
                                drawPath(
                                    path = path,
                                    color = DeepCharcoal,
                                    style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                            } else if (strokeList.size == 1) {
                                drawCircle(
                                    color = DeepCharcoal,
                                    radius = 3f,
                                    center = strokeList.first()
                                )
                            }
                        }

                        // Render active drawing stroke
                        if (currentStroke.size > 1) {
                            val path = Path().apply {
                                moveTo(currentStroke.first().x, currentStroke.first().y)
                                for (i in 1 until currentStroke.size) {
                                    lineTo(currentStroke[i].x, currentStroke[i].y)
                                }
                            }
                            drawPath(
                                path = path,
                                color = CrimsonRed,
                                style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }
                    }

                    if (strokes.isEmpty() && currentStroke.isEmpty()) {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.Gesture,
                                contentDescription = null,
                                tint = MutedSlate.copy(alpha = 0.5f),
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Sign with finger or stylus here",
                                fontSize = 12.sp,
                                color = MutedSlate
                            )
                            Text(
                                text = "X ________________________________________",
                                fontSize = 11.sp,
                                color = MutedSlate.copy(alpha = 0.4f),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Legal Disclaimer
                Text(
                    text = "By signing and stamping, I certify that I have conducted a hands-on physical audit of all safety assets in Building 1, verified hydrostatic tags, and logged findings in the HAZORA offline cryptographically sealed ledger.",
                    fontSize = 10.sp,
                    color = MutedSlate,
                    lineHeight = 14.sp
                )

                // Actions: Cancel & Certify
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel", color = DeepCharcoal)
                    }

                    Button(
                        onClick = {
                            val bitmap = generateSignatureBitmap(strokes, canvasSize)
                            onSignatureCaptured(inspectorName, licenseNumber, agencyName, bitmap)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CrimsonRed,
                            contentColor = PureWhite
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1.5f)
                            .testTag("apply_signature_button")
                    ) {
                        Icon(imageVector = Icons.Default.Verified, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Accept & Stamp Audit", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/**
 * Converts user's vector strokes into an Android Bitmap to embed in the PDF
 */
private fun generateSignatureBitmap(strokes: List<List<Offset>>, size: IntSize): Bitmap? {
    if (strokes.isEmpty() || size.width <= 0 || size.height <= 0) return null

    val targetWidth = size.width.coerceAtLeast(400)
    val targetHeight = size.height.coerceAtLeast(160)

    val bitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)

    val paint = AndroidPaint().apply {
        isAntiAlias = true
        color = android.graphics.Color.rgb(17, 24, 39) // Deep Charcoal ink
        style = AndroidPaint.Style.STROKE
        strokeWidth = 6f
        strokeCap = AndroidPaint.Cap.ROUND
        strokeJoin = AndroidPaint.Join.ROUND
    }

    strokes.forEach { strokeList ->
        if (strokeList.size > 1) {
            val path = AndroidPath().apply {
                moveTo(strokeList.first().x, strokeList.first().y)
                for (i in 1 until strokeList.size) {
                    lineTo(strokeList[i].x, strokeList[i].y)
                }
            }
            canvas.drawPath(path, paint)
        } else if (strokeList.size == 1) {
            canvas.drawCircle(strokeList.first().x, strokeList.first().y, 3f, paint)
        }
    }

    return bitmap
}
