package com.inventory.stockpulse.util

import java.text.NumberFormat
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

object Formatters {
    private val currencyFormat: NumberFormat =
        NumberFormat.getCurrencyInstance(Locale("en", "IN")).apply {
            maximumFractionDigits = 2
            minimumFractionDigits = 0
        }

    private val shortDateFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a")
    private val dateOnlyFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy")

    fun currency(amount: Double): String = currencyFormat.format(amount)

    fun compactCurrency(amount: Double): String = when {
        amount >= 10_000_000 -> String.format(Locale.US, "₹%.1fCr", amount / 10_000_000.0)
        amount >= 100_000 -> String.format(Locale.US, "₹%.1fL", amount / 100_000.0)
        amount >= 1_000 -> String.format(Locale.US, "₹%.1fk", amount / 1_000.0)
        else -> currency(amount)
    }

    fun formatDateTime(iso: String?): String {
        if (iso.isNullOrBlank()) return "—"
        return runCatching {
            OffsetDateTime.parse(iso).toLocalDateTime().format(shortDateFormatter)
        }.getOrElse {
            iso.take(16).replace("T", " ")
        }
    }

    fun formatDateOnly(iso: String?): String {
        if (iso.isNullOrBlank()) return "—"
        return runCatching {
            OffsetDateTime.parse(iso).toLocalDate().format(dateOnlyFormatter)
        }.getOrElse { iso.take(10) }
    }
}
