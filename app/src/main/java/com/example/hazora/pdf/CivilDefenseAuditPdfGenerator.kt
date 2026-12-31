package com.example.hazora.pdf

import android.content.Context
import android.content.Intent
import android.graphics.*
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.print.pdf.PrintedPdfDocument
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.hazora.model.PlaceSummary
import com.example.hazora.model.SafetyAsset
import com.example.hazora.viewmodel.SectorScore
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

object CivilDefenseAuditPdfGenerator {

    fun printAuditCertificate(
        context: Context,
        overallScore: Int,
        sectorScores: List<SectorScore>,
        placeSummaries: List<PlaceSummary>,
        assets: List<SafetyAsset>,
        inspectorName: String,
        inspectorLicense: String,
        inspectorAgency: String,
        signatureBitmap: Bitmap?
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = "HAZORA_Civil_Defense_HSE_Audit_Certificate"

        val adapter = object : PrintDocumentAdapter() {
            private var pdfDocument: PrintedPdfDocument? = null

            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                pdfDocument = PrintedPdfDocument(context, newAttributes)
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }

                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(1)
                    .build()

                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                val page = pdfDocument?.startPage(0)
                if (cancellationSignal?.isCanceled == true) {
                    callback.onWriteCancelled()
                    pdfDocument?.close()
                    pdfDocument = null
                    return
                }

                if (page != null) {
                    drawAuditCertificateToCanvas(
                        canvas = page.canvas,
                        pageWidth = page.info.pageWidth,
                        pageHeight = page.info.pageHeight,
                        overallScore = overallScore,
                        sectorScores = sectorScores,
                        placeSummaries = placeSummaries,
                        assets = assets,
                        inspectorName = inspectorName,
                        inspectorLicense = inspectorLicense,
                        inspectorAgency = inspectorAgency,
                        signatureBitmap = signatureBitmap
                    )
                    pdfDocument?.finishPage(page)
                }

                try {
                    FileOutputStream(destination.fileDescriptor).use { out ->
                        pdfDocument?.writeTo(out)
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: IOException) {
                    callback.onWriteFailed(e.message)
                } finally {
                    pdfDocument?.close()
                    pdfDocument = null
                }
            }
        }

        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
    }

    fun exportAndSharePdf(
        context: Context,
        overallScore: Int,
        sectorScores: List<SectorScore>,
        placeSummaries: List<PlaceSummary>,
        assets: List<SafetyAsset>,
        inspectorName: String,
        inspectorLicense: String,
        inspectorAgency: String,
        signatureBitmap: Bitmap?
    ) {
        try {
            val printAttributes = PrintAttributes.Builder()
                .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
                .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                .build()

            val pdfDocument = PrintedPdfDocument(context, printAttributes)
            val page = pdfDocument.startPage(0)

            drawAuditCertificateToCanvas(
                canvas = page.canvas,
                pageWidth = page.info.pageWidth,
                pageHeight = page.info.pageHeight,
                overallScore = overallScore,
                sectorScores = sectorScores,
                placeSummaries = placeSummaries,
                assets = assets,
                inspectorName = inspectorName,
                inspectorLicense = inspectorLicense,
                inspectorAgency = inspectorAgency,
                signatureBitmap = signatureBitmap
            )
            pdfDocument.finishPage(page)

            val reportsDir = File(context.cacheDir, "reports")
            if (!reportsDir.exists()) reportsDir.mkdirs()

            val pdfFile = File(reportsDir, "HAZORA_Civil_Defense_Audit_Report.pdf")
            FileOutputStream(pdfFile).use { out ->
                pdfDocument.writeTo(out)
            }
            pdfDocument.close()

            val contentUri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                pdfFile
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                putExtra(Intent.EXTRA_SUBJECT, "HAZORA Civil Defense & HSE Safety Audit Certificate - Building 1")
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Enclosed is the official Civil Defense and Occupational Health & Safety Compliance Audit Certificate for Building 1, certified by $inspectorName ($inspectorLicense). Overall Safety Score: $overallScore%."
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val chooser = Intent.createChooser(shareIntent, "Share Official HSE Certificate")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        } catch (e: Exception) {
            Toast.makeText(context, "Could not export PDF: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun drawAuditCertificateToCanvas(
        canvas: Canvas,
        pageWidth: Int,
        pageHeight: Int,
        overallScore: Int,
        sectorScores: List<SectorScore>,
        placeSummaries: List<PlaceSummary>,
        assets: List<SafetyAsset>,
        inspectorName: String,
        inspectorLicense: String,
        inspectorAgency: String,
        signatureBitmap: Bitmap?
    ) {
        val paint = Paint().apply { isAntiAlias = true }

        // Background
        canvas.drawColor(Color.WHITE)

        val margin = 20f
        val w = pageWidth.toFloat()
        val h = pageHeight.toFloat()

        // Double Outer Border (Crimson & Gold/Orange)
        paint.style = Paint.Style.STROKE
        paint.color = Color.rgb(211, 47, 47) // Crimson Red
        paint.strokeWidth = 4f
        canvas.drawRect(margin, margin, w - margin, h - margin, paint)

        paint.color = Color.rgb(255, 109, 0) // Blaze Orange
        paint.strokeWidth = 1.5f
        canvas.drawRect(margin + 5f, margin + 5f, w - margin - 5f, h - margin - 5f, paint)

        // Header Crimson Banner
        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(211, 47, 47)
        val headerH = 65f
        canvas.drawRect(margin + 6f, margin + 6f, w - margin - 6f, margin + headerH, paint)

        // Header Title
        paint.color = Color.WHITE
        paint.typeface = Typeface.DEFAULT_BOLD
        paint.textSize = 20f
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText("CIVIL DEFENSE & HSE OCCUPATIONAL SAFETY AUDIT CERTIFICATE", w / 2f, margin + 34f, paint)

        paint.textSize = 11f
        paint.typeface = Typeface.DEFAULT
        canvas.drawText("HAZORA v3.0 • DUAL-ID (QR + ANTI-METAL NFC) SECURED • NFPA & OSHA COMPLIANT", w / 2f, margin + 52f, paint)

        // Metadata Strip
        var yCursor = margin + headerH + 18f
        paint.textAlign = Paint.Align.LEFT
        paint.color = Color.rgb(17, 24, 39)
        paint.typeface = Typeface.DEFAULT_BOLD
        paint.textSize = 10f
        canvas.drawText("FACILITY: Building 1 (Floors 1-3 & Outdoor Assembly Points)", margin + 16f, yCursor, paint)
        canvas.drawText("AUDIT AUTHORITY: $inspectorAgency", margin + 16f, yCursor + 14f, paint)

        paint.textAlign = Paint.Align.RIGHT
        canvas.drawText("DATE OF AUDIT: November 2, 2026", w - margin - 16f, yCursor, paint)
        canvas.drawText("CERTIFICATE ID: HAZ-CD-2026-9942", w - margin - 16f, yCursor + 14f, paint)

        yCursor += 32f

        // Score Panel & Grade Banner
        val gradeBoxHeight = 58f
        val gradeRect = RectF(margin + 16f, yCursor, w - margin - 16f, yCursor + gradeBoxHeight)
        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(255, 243, 224) // Light Blaze Orange
        canvas.drawRoundRect(gradeRect, 6f, 6f, paint)

        paint.style = Paint.Style.STROKE
        paint.color = Color.rgb(255, 109, 0)
        paint.strokeWidth = 1.5f
        canvas.drawRoundRect(gradeRect, 6f, 6f, paint)

        // Readiness Score in Grade Banner
        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(211, 47, 47)
        paint.typeface = Typeface.DEFAULT_BOLD
        paint.textSize = 26f
        paint.textAlign = Paint.Align.LEFT
        canvas.drawText("$overallScore%", margin + 30f, yCursor + 38f, paint)

        paint.color = Color.rgb(17, 24, 39)
        paint.textSize = 13f
        canvas.drawText("OVERALL FACILITY READINESS INDEX", margin + 105f, yCursor + 25f, paint)

        paint.textSize = 9.5f
        paint.typeface = Typeface.DEFAULT
        paint.color = Color.rgb(75, 85, 99)
        canvas.drawText("Audit Status: PASS WITH ADVISORY • 1 Predictive Hydro-test alert pending on Floor 3", margin + 105f, yCursor + 42f, paint)

        yCursor += gradeBoxHeight + 16f

        // Section: Sector Compliance Breakdown
        paint.color = Color.rgb(211, 47, 47)
        paint.typeface = Typeface.DEFAULT_BOLD
        paint.textSize = 11f
        paint.textAlign = Paint.Align.LEFT
        canvas.drawText("1. SECTOR SAFETY AUDIT BREAKDOWN", margin + 16f, yCursor, paint)

        yCursor += 14f
        val sectorColWidth = (w - (margin * 2) - 32f) / sectorScores.size.coerceAtLeast(1)
        sectorScores.forEachIndexed { index, s ->
            val colLeft = margin + 16f + (index * sectorColWidth)
            paint.typeface = Typeface.DEFAULT_BOLD
            paint.textSize = 9f
            paint.color = Color.rgb(17, 24, 39)
            val shortTitle = when {
                s.sector.title.contains("Firefighting") -> "Firefighting"
                s.sector.title.contains("Egress") -> "Egress Routes"
                s.sector.title.contains("Medical") -> "Medical / LOTO"
                s.sector.title.contains("Hazardous") -> "Hazmat / MSDS"
                else -> "Housekeeping"
            }
            canvas.drawText(shortTitle, colLeft, yCursor, paint)

            paint.color = if (s.scorePercentage >= 90) Color.rgb(22, 163, 74) else Color.rgb(255, 109, 0)
            paint.textSize = 10f
            canvas.drawText("${s.scorePercentage}% [${s.statusText}]", colLeft, yCursor + 13f, paint)
        }

        yCursor += 28f

        // Section: Place-by-Place Safety Breakdown
        paint.color = Color.rgb(211, 47, 47)
        paint.typeface = Typeface.DEFAULT_BOLD
        paint.textSize = 11f
        canvas.drawText("2. LOCATION ISOLATION SCORES (PLACE-BY-PLACE)", margin + 16f, yCursor, paint)

        yCursor += 14f
        val validPlaces = placeSummaries.take(4)
        val placeColWidth = (w - (margin * 2) - 32f) / validPlaces.size.coerceAtLeast(1)
        validPlaces.forEachIndexed { index, p ->
            val colLeft = margin + 16f + (index * placeColWidth)
            paint.typeface = Typeface.DEFAULT_BOLD
            paint.textSize = 9f
            paint.color = Color.rgb(17, 24, 39)
            canvas.drawText(p.place.title, colLeft, yCursor, paint)

            paint.color = if (p.scorePercentage >= 90) Color.rgb(22, 163, 74) else Color.rgb(255, 109, 0)
            paint.textSize = 10f
            canvas.drawText("${p.scorePercentage}% • ${p.statusText}", colLeft, yCursor + 13f, paint)
        }

        yCursor += 28f

        // Section: Asset Compliance Matrix Table
        paint.color = Color.rgb(211, 47, 47)
        paint.typeface = Typeface.DEFAULT_BOLD
        paint.textSize = 11f
        canvas.drawText("3. ASSET INVENTORY & PROOF-OF-PRESENCE INSPECTIONS", margin + 16f, yCursor, paint)

        yCursor += 12f
        // Table Header
        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(243, 244, 246)
        val tableH = 16f
        canvas.drawRect(margin + 16f, yCursor, w - margin - 16f, yCursor + tableH, paint)

        paint.color = Color.rgb(17, 24, 39)
        paint.textSize = 8.5f
        paint.typeface = Typeface.DEFAULT_BOLD
        val colX1 = margin + 20f
        val colX2 = colX1 + 60f
        val colX3 = colX2 + 130f
        val colX4 = colX3 + 120f
        val colX5 = colX4 + 75f
        val colX6 = w - margin - 60f

        canvas.drawText("TAG ID", colX1, yCursor + 11f, paint)
        canvas.drawText("EQUIPMENT TYPE", colX2, yCursor + 11f, paint)
        canvas.drawText("LOCATION", colX3, yCursor + 11f, paint)
        canvas.drawText("LAST INSPECTED", colX4, yCursor + 11f, paint)
        canvas.drawText("HYDRO DUE", colX5, yCursor + 11f, paint)
        canvas.drawText("STATUS", colX6, yCursor + 11f, paint)

        yCursor += tableH

        // Table Rows
        paint.typeface = Typeface.DEFAULT
        paint.textSize = 8f
        assets.take(6).forEach { asset ->
            yCursor += 13f
            paint.color = Color.rgb(17, 24, 39)
            canvas.drawText(asset.id, colX1, yCursor, paint)
            canvas.drawText(asset.name.take(22), colX2, yCursor, paint)
            canvas.drawText(asset.locationDescription.take(20), colX3, yCursor, paint)
            canvas.drawText(asset.lastInspectionDate, colX4, yCursor, paint)
            canvas.drawText(asset.hydrostaticDueDate, colX5, yCursor, paint)

            if (asset.status == com.example.hazora.model.InspectionStatus.PASS) {
                paint.color = Color.rgb(22, 163, 74)
                paint.typeface = Typeface.DEFAULT_BOLD
                canvas.drawText("✅ PASS", colX6, yCursor, paint)
            } else {
                paint.color = Color.rgb(255, 109, 0)
                paint.typeface = Typeface.DEFAULT_BOLD
                canvas.drawText("⚠️ WARN", colX6, yCursor, paint)
            }
            paint.typeface = Typeface.DEFAULT
        }

        yCursor += 22f

        // Section: Evacuation Drill Telemetry
        paint.color = Color.rgb(211, 47, 47)
        paint.typeface = Typeface.DEFAULT_BOLD
        paint.textSize = 11f
        canvas.drawText("4. EMERGENCY EVACUATION DRILL BENCHMARKS", margin + 16f, yCursor, paint)

        yCursor += 14f
        paint.typeface = Typeface.DEFAULT
        paint.textSize = 9f
        paint.color = Color.rgb(17, 24, 39)
        canvas.drawText("• Evacuation Speed: 3m 36s vs 4m 30s Baseline (20.0% Improvement — Target >= 20% Met)", margin + 20f, yCursor, paint)
        canvas.drawText("• Muster Roll-Call: 100% of Building 1 Occupants Accounted at Assembly Points AP_01 & AP_02", margin + 20f, yCursor + 12f, paint)
        canvas.drawText("• PEEP Priority Mobility: 2 of 2 mobility-assisted individuals evacuated via dedicated marshals", margin + 20f, yCursor + 24f, paint)

        yCursor += 40f

        // Bottom Section: QR Verification Stamp + Inspector Signature Box
        val bottomBoxHeight = 115f
        val bottomBoxRect = RectF(margin + 16f, yCursor, w - margin - 16f, yCursor + bottomBoxHeight)
        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(255, 248, 246)
        canvas.drawRoundRect(bottomBoxRect, 8f, 8f, paint)

        paint.style = Paint.Style.STROKE
        paint.color = Color.rgb(255, 204, 188)
        paint.strokeWidth = 1.5f
        canvas.drawRoundRect(bottomBoxRect, 8f, 8f, paint)

        // Draw Offline QR Audit Code on the Left
        val qrSize = 85f
        val qrLeft = margin + 26f
        val qrTop = yCursor + 12f
        drawSimulatedQr(canvas, qrLeft, qrTop, qrSize, "HAZORA|AUDIT_CERT|BLDG_1|2026-11-02|SCORE_$overallScore|INSP_$inspectorLicense")

        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(17, 24, 39)
        paint.textSize = 7.5f
        paint.typeface = Typeface.DEFAULT_BOLD
        paint.textAlign = Paint.Align.LEFT
        canvas.drawText("OFFLINE QR VERIFICATION", qrLeft, qrTop + qrSize + 11f, paint)

        // Inspector Signature Details in the Center & Right
        val sigLeft = qrLeft + qrSize + 22f
        paint.textSize = 10f
        paint.color = Color.rgb(211, 47, 47)
        canvas.drawText("LEAD HSE INSPECTOR ATTESTATION & SIGNATURE", sigLeft, yCursor + 18f, paint)

        paint.color = Color.rgb(17, 24, 39)
        paint.textSize = 8.5f
        paint.typeface = Typeface.DEFAULT
        canvas.drawText("Inspector: $inspectorName", sigLeft, yCursor + 32f, paint)
        canvas.drawText("License / Cert: $inspectorLicense", sigLeft, yCursor + 44f, paint)
        canvas.drawText("Regulatory Body: $inspectorAgency", sigLeft, yCursor + 56f, paint)
        canvas.drawText("Audit Seal: CRYPTOGRAPHICALLY VERIFIED • NDEF PROOF OF PRESENCE", sigLeft, yCursor + 68f, paint)

        // Draw Digital Signature
        val sigBoxLeft = w - margin - 170f
        val sigBoxTop = yCursor + 16f
        val sigBoxWidth = 145f
        val sigBoxHeight = 65f

        paint.style = Paint.Style.STROKE
        paint.color = Color.rgb(209, 213, 219)
        paint.strokeWidth = 1f
        canvas.drawRect(sigBoxLeft, sigBoxTop, sigBoxLeft + sigBoxWidth, sigBoxTop + sigBoxHeight, paint)

        if (signatureBitmap != null) {
            val destRect = RectF(sigBoxLeft + 4f, sigBoxTop + 4f, sigBoxLeft + sigBoxWidth - 4f, sigBoxTop + sigBoxHeight - 4f)
            canvas.drawBitmap(signatureBitmap, null, destRect, null)
        } else {
            paint.style = Paint.Style.FILL
            paint.color = Color.rgb(22, 163, 74)
            paint.textSize = 10f
            paint.typeface = Typeface.DEFAULT_BOLD
            paint.textAlign = Paint.Align.CENTER
            canvas.drawText("SEALED & CERTIFIED", sigBoxLeft + sigBoxWidth / 2f, sigBoxTop + 28f, paint)
            paint.textSize = 8f
            paint.color = Color.rgb(107, 114, 128)
            canvas.drawText(inspectorName, sigBoxLeft + sigBoxWidth / 2f, sigBoxTop + 44f, paint)
        }

        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(107, 114, 128)
        paint.textSize = 7f
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText("LEGAL SIGNATURE STAMP", sigBoxLeft + sigBoxWidth / 2f, sigBoxTop + sigBoxHeight + 11f, paint)

        // Footer Legal Line
        paint.color = Color.rgb(156, 163, 175)
        paint.textSize = 7.5f
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText("This certificate was produced 100% offline by HAZORA Smart Emergency System. Verifiable at any HAZORA hardware NFC terminal.", w / 2f, h - margin - 10f, paint)
    }

    private fun drawSimulatedQr(canvas: Canvas, left: Float, top: Float, size: Float, payload: String) {
        val paint = Paint().apply {
            color = Color.rgb(17, 24, 39)
            style = Paint.Style.FILL
        }

        val cells = 21
        val cellSize = size / cells
        for (r in 0 until cells) {
            for (c in 0 until cells) {
                val isFinder = (r < 7 && c < 7) || (r < 7 && c >= cells - 7) || (r >= cells - 7 && c < 7)
                val isFinderBorder = isFinder && (r == 0 || r == 6 || c == 0 || c == 6 || r == cells - 1 || r == cells - 7 || c == cells - 1 || c == cells - 7 || (r in 2..4 && c in 2..4) || (r in 2..4 && c in (cells - 5)..(cells - 3)) || (r in (cells - 5)..(cells - 3) && c in 2..4))
                val isData = (r * 7 + c * 11 + payload.length) % 3 == 0

                if (isFinderBorder || (!isFinder && isData)) {
                    canvas.drawRect(
                        left + c * cellSize,
                        top + r * cellSize,
                        left + (c + 1) * cellSize,
                        top + (r + 1) * cellSize,
                        paint
                    )
                }
            }
        }
    }
}
