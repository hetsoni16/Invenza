package com.inventory.stockpulse.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.inventory.stockpulse.data.model.Product
import com.inventory.stockpulse.data.model.StockMovement
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

object CsvExporter {
    private val stampFormatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmm")

    fun exportProductsCsv(
        context: Context,
        products: List<Product>,
        categoryNames: Map<String, String>,
        supplierNames: Map<String, String>
    ): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "stockpulse_inventory_${LocalDateTime.now().format(stampFormatter)}.csv")
        file.bufferedWriter().use { writer ->
            writer.appendLine("SKU,Barcode,Name,Category,Supplier,Quantity,Unit,Reorder Level,Cost Price,Unit Price,Retail Value,Status,Location")
            products.forEach { p ->
                writer.appendLine(
                    listOf(
                        csv(p.sku),
                        csv(p.barcode.orEmpty()),
                        csv(p.name),
                        csv(categoryNames[p.categoryId] ?: "Uncategorized"),
                        csv(supplierNames[p.supplierId] ?: ""),
                        p.quantity.toString(),
                        csv(p.unit),
                        p.reorderLevel.toString(),
                        p.costPrice.toString(),
                        p.unitPrice.toString(),
                        p.totalRetailValue.toString(),
                        csv(p.stockStatus.label),
                        csv(p.locationBin.orEmpty())
                    ).joinToString(",")
                )
            }
        }
        return file
    }

    fun exportMovementsCsv(
        context: Context,
        movements: List<StockMovement>,
        productNames: Map<String, String>
    ): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "stockpulse_movements_${LocalDateTime.now().format(stampFormatter)}.csv")
        file.bufferedWriter().use { writer ->
            writer.appendLine("Date,Product,Type,Delta,Previous Qty,New Qty,Reason")
            movements.forEach { m ->
                writer.appendLine(
                    listOf(
                        csv(Formatters.formatDateTime(m.createdAt)),
                        csv(productNames[m.productId] ?: m.productId),
                        csv(m.movementType.label),
                        m.quantityDelta.toString(),
                        m.previousQty.toString(),
                        m.newQty.toString(),
                        csv(m.reason)
                    ).joinToString(",")
                )
            }
        }
        return file
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    private fun csv(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }
}
