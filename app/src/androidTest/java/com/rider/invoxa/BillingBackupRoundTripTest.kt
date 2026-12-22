package com.rider.invoxa

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.rider.invoxa.data.*
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BillingBackupRoundTripTest {
    @Test
    fun invoiceDueDateIsNotOverdueUntilFollowingLocalDay() {
        val dueDate = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
            .apply { isLenient = false }
            .parse("2026-12-22")!!.time
        val endOfDueDay = java.util.Calendar.getInstance().apply {
            timeInMillis = dueDate
            set(java.util.Calendar.HOUR_OF_DAY, 23)
            set(java.util.Calendar.MINUTE, 59)
            set(java.util.Calendar.SECOND, 59)
            set(java.util.Calendar.MILLISECOND, 999)
        }.timeInMillis
        val nextDayStart = java.util.Calendar.getInstance().apply {
            timeInMillis = dueDate
            add(java.util.Calendar.DAY_OF_MONTH, 1)
        }.timeInMillis
        val invoice = Invoice(invoiceNumber = "RB-DUE-TEST", dueDate = dueDate, totalPaise = 10000)
        assertEquals("UNPAID", invoiceDisplayStatus(invoice, endOfDueDay))
        assertEquals("OVERDUE", invoiceDisplayStatus(invoice, nextDayStart))
        assertEquals("PARTIAL", invoiceDisplayStatus(invoice.copy(paidPaise = 1L), nextDayStart))
        assertEquals("PAID", invoiceDisplayStatus(invoice.copy(paidPaise = 10000L), nextDayStart))
    }

    @Test
    fun completeBackupRestoresAllBusinessRecordsAndRejectsInvalidDataAtomically() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        try {
            val customerId = db.customerDao().insert(
                Customer(name = "Backup customer", phone = "9000000011", email = "backup@example.test")
            )
            val productId = db.productDao().insert(
                Product(name = "Backup product", sku = "BACKUP-01", stockQuantity = 8.0, lowStockThreshold = 2.0, barcode = "8900000000011")
            )
            val invoiceId = saveInvoiceWithInventory(
                db,
                Invoice(
                    invoiceNumber = "RB-BACKUP-001",
                    customerId = customerId,
                    subtotalPaise = 20000,
                    taxPaise = 3600,
                    discountPaise = 1000,
                    totalPaise = 22600
                ),
                listOf(
                    InvoiceItem(
                        invoiceId = 0,
                        description = "Backup product",
                        quantity = 2.0,
                        unitPricePaise = 10000,
                        lineTotalPaise = 20000,
                        productId = productId
                    )
                )
            )
            db.paymentDao().insert(Payment(invoiceId = invoiceId, amountPaise = 5000, method = "UPI", note = "Backup payment"))
            val savedInvoice = db.invoiceDao().getById(invoiceId)!!
            db.invoiceDao().update(savedInvoice.copy(paidPaise = 5000, status = "PARTIAL"))

            val ops = db.businessOperationsDao()
            val supplierId = ops.insertSupplier(Supplier(name = "Backup supplier", phone = "9000000022"))
            val purchaseId = savePurchaseWithInventory(
                db,
                PurchaseInvoice(
                    purchaseNumber = "PUR-BACKUP-001",
                    supplierId = supplierId,
                    subtotalPaise = 4000,
                    totalPaise = 4000
                ),
                listOf(
                    PurchaseItem(
                        purchaseInvoiceId = 0,
                        productId = productId,
                        description = "Backup product",
                        quantity = 1.0,
                        unitPricePaise = 4000,
                        lineTotalPaise = 4000
                    )
                )
            )
            val expenseId = ops.insertExpense(Expense(title = "Backup rent", category = "Office", amountPaise = 25000))
            val quotationId = ops.addQuotationWithItems(
                Quotation(quotationNumber = "QT-BACKUP-001", customerId = customerId, subtotalPaise = 10000, totalPaise = 10000),
                listOf(QuotationItem(quotationId = 0, description = "Service", quantity = 1.0, unitPricePaise = 10000, lineTotalPaise = 10000))
            )
            val challanId = ops.addChallanWithItems(
                DeliveryChallan(challanNumber = "DC-BACKUP-001", customerId = customerId),
                listOf(DeliveryChallanItem(challanId = 0, description = "Delivered item", quantity = 1.0))
            )
            assertTrue(purchaseId > 0L)
            assertTrue(expenseId > 0L)
            assertTrue(quotationId > 0L)
            assertTrue(challanId > 0L)

            val backup = createBackup(context, db)
            assertTrue(backup.contains("r-billing-backup-v1"))

            db.customerDao().insert(Customer(name = "Stale record"))
            db.productDao().update(db.productDao().getById(productId)!!.copy(stockQuantity = 99.0))
            restoreBackup(context, db, backup)

            assertEquals(1, db.customerDao().observeAll().first().size)
            assertEquals("Backup customer", db.customerDao().getById(customerId)?.name)
            assertFalse(db.customerDao().observeAll().first().any { it.name == "Stale record" })
            assertEquals(7.0, db.productDao().getById(productId)!!.stockQuantity, 0.0001)
            val restoredInvoice = db.invoiceDao().getWithItems(invoiceId)
            assertNotNull(restoredInvoice)
            assertEquals(1, restoredInvoice!!.items.size)
            assertEquals(22600L, restoredInvoice.invoice.totalPaise)
            assertEquals(5000L, restoredInvoice.invoice.paidPaise)
            assertEquals(5000L, db.paymentDao().getForInvoice(invoiceId).sumOf { it.amountPaise })
            assertEquals("Backup supplier", ops.observeSuppliers().first().single().name)
            assertEquals(1, ops.observePurchases().first().size)
            assertEquals(1, ops.observeExpenses().first().size)
            assertEquals(25000L, ops.observeExpenseTotalPaise().first())
            assertEquals(1, ops.observeQuotations().first().size)
            assertEquals(1, ops.getQuotationItems(quotationId).size)
            assertEquals(1, ops.observeChallans().first().size)
            assertEquals(1, ops.getChallanItems(challanId).size)

            val invalidBackup = """{"format":"r-billing-backup-v1","customers":[{"id":1,"name":""}],"invoices":[]}"""
            val rejected = runCatching { restoreBackup(context, db, invalidBackup) }
            assertTrue(rejected.isFailure)
            assertEquals("Backup customer", db.customerDao().getById(customerId)?.name)
            assertNotNull(db.invoiceDao().getById(invoiceId))
        } finally {
            db.close()
        }
    }
}
