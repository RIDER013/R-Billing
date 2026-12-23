package com.rider.invoxa

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.rider.invoxa.data.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30])
class BillingRobolectricFeatureTest {
    private lateinit var context: Context
    private lateinit var db: AppDatabase

    @Before fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries().build()
    }

    @After fun tearDown() { db.close() }

    @Test fun customerSupplierExpenseAndPaymentFlowsPersist() = runBlocking {
        val customerId = db.customerDao().insert(Customer(name = "RIDER Customer", phone = "9000000001"))
        db.customerDao().update(db.customerDao().getById(customerId)!!.copy(email = "qa@example.test"))
        assertEquals("qa@example.test", db.customerDao().getById(customerId)?.email)

        val ops = db.businessOperationsDao()
        val supplierId = ops.insertSupplier(Supplier(name = "RIDER Supplier", gstin = "27ABCDE1234F1Z5"))
        assertEquals("RIDER Supplier", ops.observeSuppliers().first().single().name)
        val expenseId = ops.insertExpense(Expense(title = "Office rent", category = "Office", amountPaise = 125000))
        assertEquals(125000L, ops.observeExpenseTotalPaise().first())
        ops.updateExpense(Expense(id = expenseId, title = "Office rent", category = "Office", amountPaise = 130000))
        assertEquals(130000L, ops.observeExpenseTotalPaise().first())

        val invoiceId = db.invoiceDao().insertInvoiceWithItems(
            Invoice(invoiceNumber = "RB-ROBO-001", customerId = customerId,
                subtotalPaise = 100000, taxPaise = 18000, discountPaise = 5000,
                totalPaise = 113000, paidPaise = 30000, status = "PARTIAL"),
            listOf(InvoiceItem(invoiceId = 0, description = "Service", quantity = 2.0,
                unitPricePaise = 50000, lineTotalPaise = 100000))
        )
        db.paymentDao().insert(Payment(invoiceId = invoiceId, amountPaise = 30000, method = "UPI"))
        assertEquals(1, db.paymentDao().getForInvoice(invoiceId).size)
        assertEquals(30000L, db.invoiceDao().observePaidPaise().first())
        assertEquals(83000L, db.invoiceDao().observeOutstandingPaise().first())
        assertEquals(supplierId, ops.observeSuppliers().first().single().id)
    }

    @Test fun quotationConvertsToInvoiceAndRejectsSecondConversion() = runBlocking {
        val customerId = db.customerDao().insert(Customer(name = "Quote customer"))
        val ops = db.businessOperationsDao()
        val quoteId = ops.addQuotationWithItems(
            Quotation(quotationNumber = "QT-ROBO-001", customerId = customerId,
                subtotalPaise = 50000, taxPaise = 9000, discountPaise = 4000, totalPaise = 55000),
            listOf(QuotationItem(quotationId = 0, description = "Consulting", quantity = 1.0,
                unitPricePaise = 50000, lineTotalPaise = 50000))
        )
        val invoiceId = convertQuotationToInvoice(db, quoteId)
        val invoice = db.invoiceDao().getWithItems(invoiceId)!!
        assertEquals(55000L, invoice.invoice.totalPaise)
        assertEquals("Consulting", invoice.items.single().description)
        assertEquals(invoiceId, ops.getQuotationById(quoteId)?.convertedInvoiceId)
        assertTrue(runCatching { convertQuotationToInvoice(db, quoteId) }.isFailure)
    }

    @Test fun backupRestoreRoundTripPreservesCoreBusinessData() = runBlocking {
        val customerId = db.customerDao().insert(Customer(name = "Backup customer", phone = "9000000002"))
        val invoiceId = db.invoiceDao().insertInvoiceWithItems(
            Invoice(invoiceNumber = "RB-BACKUP-001", customerId = customerId,
                subtotalPaise = 25000, taxPaise = 4500, discountPaise = 0, totalPaise = 29500,
                paidPaise = 5000, status = "PARTIAL"),
            listOf(InvoiceItem(invoiceId = 0, description = "Backup item", quantity = 1.0,
                unitPricePaise = 25000, lineTotalPaise = 25000))
        )
        db.paymentDao().insert(Payment(invoiceId = invoiceId, amountPaise = 5000, method = "Cash"))
        db.businessOperationsDao().insertExpense(Expense(title = "Backup expense", amountPaise = 7000))

        val raw = createBackup(context, db)
        assertEquals("r-billing-backup-v1", JSONObject(raw).getString("format"))

        val restored = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries().build()
        try {
            restoreBackup(context, restored, raw)
            assertEquals("Backup customer", restored.customerDao().getById(customerId)?.name)
            val restoredInvoice = restored.invoiceDao().getWithItems(invoiceId)!!
            assertEquals(29500L, restoredInvoice.invoice.totalPaise)
            assertEquals("Backup item", restoredInvoice.items.single().description)
            assertEquals(1, restored.paymentDao().getForInvoice(invoiceId).size)
            assertEquals(7000L, restored.businessOperationsDao().observeExpenseTotalPaise().first())
        } finally { restored.close() }
    }

    @Test fun pdfExportWritesReadablePdfDocument() {
        val invoice = Invoice(invoiceNumber = "RB-PDF-001", subtotalPaise = 10000,
            taxPaise = 1800, discountPaise = 0, totalPaise = 11800)
        val item = InvoiceItem(invoiceId = 1, description = "PDF test item", quantity = 1.0,
            unitPricePaise = 10000, lineTotalPaise = 10000)
        runCatching {
            sharePdf(context, InvoiceWithItems(invoice, listOf(item)), "Test customer",
                "RIDER Test", "Nashik", "9000000000", "27ABCDE1234F1Z5")
        }
        val pdf = java.io.File(context.cacheDir, "shared_invoices/RB-PDF-001.pdf")
        assertTrue("PDF file should be generated", pdf.isFile && pdf.length() > 100)
        assertEquals("%PDF", pdf.inputStream().bufferedReader().readLine()?.take(4))
    }

    @Test fun invalidInvoiceArithmeticIsRejectedBeforePersistence() = runBlocking {
        val invalid = runCatching {
            saveInvoiceWithInventory(
                db,
                Invoice(invoiceNumber = "RB-BAD-001", subtotalPaise = 1000, taxPaise = 180,
                    discountPaise = 0, totalPaise = 999),
                listOf(InvoiceItem(invoiceId = 0, description = "Mismatch", quantity = 1.0,
                    unitPricePaise = 1000, lineTotalPaise = 1000))
            )
        }
        assertTrue(invalid.isFailure)
        assertEquals(0, db.invoiceDao().observeCount().first())
    }
}
