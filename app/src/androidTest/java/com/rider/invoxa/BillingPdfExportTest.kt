package com.rider.invoxa

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rider.invoxa.data.Invoice
import com.rider.invoxa.data.InvoiceItem
import com.rider.invoxa.data.InvoiceWithItems
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class BillingPdfExportTest {
    @Test
    fun invoicePdfIsWrittenAndHasPdfHeader() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val invoice = Invoice(
            invoiceNumber = "RB-PDF-EMU-001",
            subtotalPaise = 10000,
            taxPaise = 1800,
            discountPaise = 0,
            totalPaise = 11800
        )
        val item = InvoiceItem(
            invoiceId = 1,
            description = "PDF instrumentation test item",
            quantity = 1.0,
            unitPricePaise = 10000,
            lineTotalPaise = 10000
        )

        // sharePdf writes the document before opening Android's share chooser.
        runCatching {
            sharePdf(context, InvoiceWithItems(invoice, listOf(item)), "Test customer",
                "RIDER Test", "Nashik", "9000000000", "27ABCDE1234F1Z5")
        }

        val pdf = File(context.cacheDir, "shared_invoices/RB-PDF-EMU-001.pdf")
        assertTrue("Invoice PDF must be generated", pdf.isFile && pdf.length() > 100)
        val header = pdf.inputStream().use { input ->
            ByteArray(4).also { buffer -> assertEquals(4, input.read(buffer)) }.decodeToString()
        }
        assertEquals("%PDF", header)
    }
}
