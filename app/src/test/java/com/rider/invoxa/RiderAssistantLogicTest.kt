package com.rider.invoxa

import com.rider.invoxa.data.Invoice
import com.rider.invoxa.data.Product
import org.junit.Assert.assertEquals
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Locale

class RiderAssistantLogicTest {
    @Test fun summarySeparatesOverdueDueSoonPaidAndLowStock() {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse("2026-12-23")!!.time
        val day = 24L * 60 * 60 * 1000
        val invoices = listOf(
            Invoice(id = 1, invoiceNumber = "OVERDUE", dueDate = today - day, totalPaise = 10000, paidPaise = 2000),
            Invoice(id = 2, invoiceNumber = "DUE-SOON", dueDate = today + 3 * day, totalPaise = 5000),
            Invoice(id = 3, invoiceNumber = "PAID", dueDate = today - day, totalPaise = 9000, paidPaise = 9000)
        )
        val products = listOf(
            Product(id = 1, name = "Low", stockQuantity = 2.0, lowStockThreshold = 5.0),
            Product(id = 2, name = "Healthy", stockQuantity = 10.0, lowStockThreshold = 5.0)
        )
        val result = buildAssistantSummary(invoices, products, today)
        assertEquals(listOf("OVERDUE"), result.overdue.map { it.invoiceNumber })
        assertEquals(listOf("DUE-SOON"), result.dueSoon.map { it.invoiceNumber })
        assertEquals(2, result.pending.size)
        assertEquals(13000L, result.outstandingPaise)
        assertEquals(listOf("Low"), result.lowStock.map { it.name })
    }
}
