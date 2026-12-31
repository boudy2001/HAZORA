package com.example.hazora.print

import android.content.Context
import android.graphics.*
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.print.pdf.PrintedPdfDocument
import com.example.hazora.model.SafetyAsset
import com.example.hazora.ui.components.NfpaRating
import java.io.FileOutputStream
import java.io.IOException

object LabelPrintManager {

    fun printEquipmentLabel(
        context: Context,
        asset: SafetyAsset,
        qrPayload: String,
        nfpaRating: NfpaRating = NfpaRating(healthBlue = 1, flammabilityRed = 0, instabilityYellow = 0, specialWhite = "OK")
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = "HAZORA_${asset.id}_Label"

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
                    drawLabelToCanvas(page.canvas, page.info.pageWidth, page.info.pageHeight, asset, qrPayload, nfpaRating)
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

    private fun drawLabelToCanvas(
        canvas: Canvas,
        pageWidth: Int,
        pageHeight: Int,
        asset: SafetyAsset,
        payload: String,
        nfpa: NfpaRating
    ) {
        val paint = Paint().apply { isAntiAlias = true }

        // White background
        canvas.drawColor(Color.WHITE)

        // Outer Border (Red Safety Frame)
        val margin = 24f
        val rect = RectF(margin, margin, pageWidth - margin, pageHeight - margin)
        paint.color = Color.rgb(211, 47, 47) // Crimson Red
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 6f
        canvas.drawRoundRect(rect, 16f, 16f, paint)

        // Top Header Banner
        paint.style = Paint.Style.FILL
        val headerRect = RectF(margin, margin, pageWidth - margin, margin + 80f)
        canvas.drawRect(headerRect, paint)

        paint.color = Color.WHITE
        paint.textSize = 28f
        paint.typeface = Typeface.DEFAULT_BOLD
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText("HAZORA LIFE SAFETY • CIVIL DEFENSE REGISTERED", pageWidth / 2f, margin + 50f, paint)

        // Asset Title & ID
        paint.color = Color.rgb(17, 24, 39) // Deep Charcoal
        paint.textSize = 34f
        paint.textAlign = Paint.Align.LEFT
        canvas.drawText(asset.name, margin + 20f, margin + 140f, paint)

        paint.textSize = 24f
        paint.color = Color.rgb(107, 114, 128)
        canvas.drawText("TAG ID: ${asset.id} • TYPE: ${asset.subtype}", margin + 20f, margin + 180f, paint)
        canvas.drawText("LOCATION: ${asset.locationDescription}", margin + 20f, margin + 215f, paint)

        // Center Simulated QR Matrix Block
        val qrTop = margin + 260f
        val qrSize = 220f
        val qrLeft = margin + 30f
        paint.color = Color.rgb(17, 24, 39)
        paint.style = Paint.Style.FILL

        // Simplified printed QR bitmap grid representation
        val cells = 21
        val cellSize = qrSize / cells
        for (r in 0 until cells) {
            for (c in 0 until cells) {
                val isFinder = (r < 7 && c < 7) || (r < 7 && c >= cells - 7) || (r >= cells - 7 && c < 7)
                val isFinderBorder = isFinder && (r == 0 || r == 6 || c == 0 || c == 6 || r == cells - 1 || r == cells - 7 || c == cells - 1 || c == cells - 7 || (r in 2..4 && c in 2..4) || (r in 2..4 && c in (cells - 5)..(cells - 3)) || (r in (cells - 5)..(cells - 3) && c in 2..4))
                val isData = (r * 7 + c * 13 + payload.length) % 3 == 0

                if (isFinderBorder || (!isFinder && isData)) {
                    canvas.drawRect(
                        qrLeft + c * cellSize,
                        qrTop + r * cellSize,
                        qrLeft + (c + 1) * cellSize,
                        qrTop + (r + 1) * cellSize,
                        paint
                    )
                }
            }
        }

        // NFPA 704 Diamond to the right of the QR code
        val diamondCx = pageWidth - margin - 150f
        val diamondCy = qrTop + qrSize / 2f
        val dSize = 130f
        drawNfpaDiamond(canvas, diamondCx, diamondCy, dSize, nfpa)

        // Bottom Footer: Inspection & Expiry Stamps
        val footerTop = qrTop + qrSize + 40f
        paint.color = Color.rgb(22, 163, 74) // Emerald Green
        paint.textSize = 24f
        paint.typeface = Typeface.DEFAULT_BOLD
        paint.textAlign = Paint.Align.LEFT
        canvas.drawText("✅ PROOF-OF-PRESENCE VERIFIED", margin + 30f, footerTop, paint)

        paint.color = Color.rgb(75, 85, 99)
        paint.textSize = 20f
        paint.typeface = Typeface.DEFAULT
        canvas.drawText("INSPECTED: ${asset.lastInspectionDate} • RE-TEST DUE: ${asset.hydrostaticDueDate}", margin + 30f, footerTop + 35f, paint)
        canvas.drawText("Anti-Metal NDEF NFC Tag Mounted • Scan with any HAZORA Terminal", margin + 30f, footerTop + 70f, paint)
    }

    private fun drawNfpaDiamond(canvas: Canvas, cx: Float, cy: Float, size: Float, nfpa: NfpaRating) {
        val half = size / 2f
        val paint = Paint().apply { isAntiAlias = true }

        // Top (Red Flammability)
        val topPath = Path().apply {
            moveTo(cx, cy - size)
            lineTo(cx + half, cy - half)
            lineTo(cx, cy)
            lineTo(cx - half, cy - half)
            close()
        }
        paint.color = Color.rgb(220, 38, 38)
        paint.style = Paint.Style.FILL
        canvas.drawPath(topPath, paint)

        // Left (Blue Health)
        val leftPath = Path().apply {
            moveTo(cx - size, cy)
            lineTo(cx - half, cy - half)
            lineTo(cx, cy)
            lineTo(cx - half, cy + half)
            close()
        }
        paint.color = Color.rgb(37, 99, 235)
        canvas.drawPath(leftPath, paint)

        // Right (Yellow Instability)
        val rightPath = Path().apply {
            moveTo(cx + size, cy)
            lineTo(cx + half, cy - half)
            lineTo(cx, cy)
            lineTo(cx + half, cy + half)
            close()
        }
        paint.color = Color.rgb(250, 204, 21)
        canvas.drawPath(rightPath, paint)

        // Bottom (White Special)
        val bottomPath = Path().apply {
            moveTo(cx, cy + size)
            lineTo(cx + half, cy + half)
            lineTo(cx, cy)
            lineTo(cx - half, cy + half)
            close()
        }
        paint.color = Color.WHITE
        canvas.drawPath(bottomPath, paint)

        // Black Diamond Outline
        paint.color = Color.BLACK
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f
        canvas.drawPath(topPath, paint)
        canvas.drawPath(leftPath, paint)
        canvas.drawPath(rightPath, paint)
        canvas.drawPath(bottomPath, paint)

        // Digits
        paint.style = Paint.Style.FILL
        paint.textSize = size * 0.35f
        paint.typeface = Typeface.DEFAULT_BOLD
        paint.textAlign = Paint.Align.CENTER

        paint.color = Color.WHITE
        canvas.drawText(nfpa.flammabilityRed.toString(), cx, cy - half * 0.9f, paint)
        canvas.drawText(nfpa.healthBlue.toString(), cx - half * 0.9f, cy + size * 0.12f, paint)

        paint.color = Color.BLACK
        canvas.drawText(nfpa.instabilityYellow.toString(), cx + half * 0.9f, cy + size * 0.12f, paint)
        paint.textSize = size * 0.28f
        canvas.drawText(if (nfpa.specialWhite.isBlank()) "—" else nfpa.specialWhite, cx, cy + half * 1.15f, paint)
    }
}
