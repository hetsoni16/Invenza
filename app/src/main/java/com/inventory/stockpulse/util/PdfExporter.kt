package com.inventory.stockpulse.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import com.inventory.stockpulse.data.model.Product
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

object PdfExporter {
    private const val PAGE_WIDTH = 595  // A4 width in points (72 dpi)
    private const val PAGE_HEIGHT = 842 // A4 height in points
    private const val MARGIN = 36f
    private val stampFormatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmm")
    private val displayStamp = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a")

    fun exportInventoryPdf(
        context: Context,
        products: List<Product>,
        categoryNames: Map<String, String>
    ): File {
        val doc = PdfDocument()
        val titlePaint = Paint().apply {
            color = Color.parseColor("#1E1B4B")
            textSize = 18f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val subtitlePaint = Paint().apply {
            color = Color.parseColor("#64748B")
            textSize = 10f
            isAntiAlias = true
        }
        val headerBgPaint = Paint().apply {
            color = Color.parseColor("#4F46E5")
        }
        val headerTextPaint = Paint().apply {
            color = Color.WHITE
            textSize = 9.5f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val cellPaint = Paint().apply {
            color = Color.parseColor("#1E293B")
            textSize = 9f
            isAntiAlias = true
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#E2E8F0")
            strokeWidth = 0.8f
        }
        val summaryBgPaint = Paint().apply {
            color = Color.parseColor("#EEF2FF")
        }

        var pageNumber = 1
        var pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
        var page = doc.startPage(pageInfo)
        var canvas = page.canvas
        var y = MARGIN

        fun drawHeader() {
            canvas.drawText("StockPulse — Inventory Valuation Report", MARGIN, y + 16f, titlePaint)
            y += 26f
            canvas.drawText(
                "Generated on ${LocalDateTime.now().format(displayStamp)}   |   Total SKUs: ${products.size}",
                MARGIN,
                y + 10f,
                subtitlePaint
            )
            y += 22f
            canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 36f, summaryBgPaint)
            val totalUnits = products.sumOf { it.quantity }
            val totalValue = products.sumOf { it.totalRetailValue }
            val lowStock = products.count { it.quantity <= it.reorderLevel }
            canvas.drawText("Total Units: $totalUnits", MARGIN + 12f, y + 22f, cellPaint.apply { isFakeBoldText = true })
            canvas.drawText("Retail Value: ${Formatters.currency(totalValue)}", MARGIN + 170f, y + 22f, cellPaint)
            canvas.drawText("Low / Out of Stock: $lowStock", MARGIN + 370f, y + 22f, cellPaint)
            cellPaint.isFakeBoldText = false
            y += 50f
        }

        fun drawTableHeader(c: Canvas, topY: Float): Float {
            c.drawRect(MARGIN, topY, PAGE_WIDTH - MARGIN, topY + 22f, headerBgPaint)
            c.drawText("SKU", MARGIN + 6f, topY + 14f, headerTextPaint)
            c.drawText("Product Name", MARGIN + 66f, topY + 14f, headerTextPaint)
            c.drawText("Category", MARGIN + 240f, topY + 14f, headerTextPaint)
            c.drawText("Qty", MARGIN + 345f, topY + 14f, headerTextPaint)
            c.drawText("Price", MARGIN + 390f, topY + 14f, headerTextPaint)
            c.drawText("Status", MARGIN + 455f, topY + 14f, headerTextPaint)
            return topY + 22f
        }

        drawHeader()
        y = drawTableHeader(canvas, y)

        products.forEach { product ->
            if (y > PAGE_HEIGHT - 60f) {
                canvas.drawText("Page $pageNumber", PAGE_WIDTH - MARGIN - 42f, PAGE_HEIGHT - 20f, subtitlePaint)
                doc.finishPage(page)
                pageNumber++
                pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                page = doc.startPage(pageInfo)
                canvas = page.canvas
                y = drawTableHeader(canvas, MARGIN)
            }

            val rowY = y + 14f
            canvas.drawText(product.sku.take(10), MARGIN + 6f, rowY, cellPaint)
            canvas.drawText(product.name.take(30), MARGIN + 66f, rowY, cellPaint)
            canvas.drawText((categoryNames[product.categoryId] ?: "—").take(16), MARGIN + 240f, rowY, cellPaint)
            canvas.drawText("${product.quantity} ${product.unit}".take(8), MARGIN + 345f, rowY, cellPaint)
            canvas.drawText(Formatters.currency(product.unitPrice), MARGIN + 390f, rowY, cellPaint)
            canvas.drawText(product.stockStatus.label, MARGIN + 455f, rowY, cellPaint)
            y += 20f
            canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
        }

        canvas.drawText("Page $pageNumber", PAGE_WIDTH - MARGIN - 42f, PAGE_HEIGHT - 20f, subtitlePaint)
        doc.finishPage(page)

        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "stockpulse_report_${LocalDateTime.now().format(stampFormatter)}.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }
}
