package com.rider.invoxa

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rider.invoxa.data.AppDatabase
import com.rider.invoxa.data.Customer
import com.rider.invoxa.data.Invoice
import com.rider.invoxa.data.InvoiceItem
import com.rider.invoxa.data.Payment
import com.rider.invoxa.data.Product
import com.rider.invoxa.data.saveInvoiceWithInventory
import com.rider.invoxa.data.deleteInvoiceAndRestoreInventory
import com.rider.invoxa.data.savePurchaseWithInventory
import com.rider.invoxa.data.deletePurchaseAndRestoreInventory
import com.rider.invoxa.data.updatePurchaseWithInventory
import com.rider.invoxa.data.saveInvoiceFromChallan
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BillingDatabaseFeatureTest {

    @Test
    fun customerInvoicePaymentDuplicateInventoryAndDashboardFlows() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        try {
            // Invoice status is derived from payments and due date.
            val overdueInvoice = Invoice(invoiceNumber = "RB-QA-STATUS", totalPaise = 10000, dueDate = System.currentTimeMillis() - 86_400_000L)
            assertEquals("OVERDUE", invoiceDisplayStatus(overdueInvoice))
            assertEquals("PARTIAL", invoiceDisplayStatus(overdueInvoice.copy(paidPaise = 1000)))
            assertEquals("PAID", invoiceDisplayStatus(overdueInvoice.copy(paidPaise = 10000)))

            // Customer create, search, update and delete.
            val customerId = db.customerDao().insert(
                Customer(name = "RIDER QA Customer", phone = "9000000001", email = "qa@example.test")
            )
            assertEquals("RIDER QA Customer", db.customerDao().getById(customerId)?.name)
            assertEquals(1, db.customerDao().search("9000000001").first().size)
            db.customerDao().update(Customer(id = customerId, name = "RIDER QA Updated", phone = "9000000001"))
            assertEquals("RIDER QA Updated", db.customerDao().getById(customerId)?.name)

            // Product is linked to an invoice line so history references can be verified.
            val productId = db.productDao().insert(
                Product(name = "QA product", sku = "QA-001", stockQuantity = 10.0, lowStockThreshold = 5.0)
            )

            // Multi-item invoice, persisted item rows and total/payment aggregates.
            val invoiceId = saveInvoiceWithInventory(
                db,
                Invoice(
                    invoiceNumber = "RB-QA-001",
                    customerId = customerId,
                    subtotalPaise = 30000,
                    taxPaise = 5400,
                    discountPaise = 1000,
                    totalPaise = 34400
                ),
                listOf(
                    InvoiceItem(invoiceId = 0, description = "QA item A", quantity = 2.0, unitPricePaise = 10000, lineTotalPaise = 20000, productId = productId),
                    InvoiceItem(invoiceId = 0, description = "QA item B", quantity = 1.0, unitPricePaise = 10000, lineTotalPaise = 10000)
                )
            )
            val saved = db.invoiceDao().getWithItems(invoiceId)
            assertNotNull(saved)
            assertEquals(2, saved!!.items.size)
            assertEquals(34400L, saved.invoice.totalPaise)
            assertEquals(8.0, db.productDao().getById(productId)!!.stockQuantity, 0.0001)
            assertEquals(2.0, db.productDao().observeSalesSummary().first().single { it.productId == productId }.soldQuantity, 0.0001)

            // Stock is deducted on create, restored/reapplied on edit, and restored on delete.
            saveInvoiceWithInventory(
                db,
                saved.invoice.copy(notes = "Stock-adjusted edit"),
                listOf(InvoiceItem(invoiceId = invoiceId, description = "QA product", quantity = 3.0, unitPricePaise = 10000, lineTotalPaise = 30000, productId = productId))
            )
            assertEquals(7.0, db.productDao().getById(productId)!!.stockQuantity, 0.0001)
            assertEquals(3.0, db.productDao().observeSalesSummary().first().single { it.productId == productId }.soldQuantity, 0.0001)

            db.invoiceDao().update(saved.invoice.copy(paidPaise = 12000, status = "PARTIAL"))
            assertEquals(12000L, db.invoiceDao().observePaidPaise().first())
            assertEquals(22400L, db.invoiceDao().observeOutstandingPaise().first())
            db.invoiceDao().update(saved.invoice.copy(paidPaise = 34400, status = "PAID"))
            assertEquals(0L, db.invoiceDao().observeOutstandingPaise().first())

            // Duplicate invoice uses a fresh primary key and invoice number.
            val duplicateId = db.invoiceDao().insertInvoiceWithItems(
                saved.invoice.copy(id = 0, invoiceNumber = "RB-QA-002", paidPaise = 0, status = "UNPAID"),
                saved.items.map { it.copy(id = 0, invoiceId = 0) }
            )
            assertNotNull(db.invoiceDao().getWithItems(duplicateId))
            assertEquals(2, db.invoiceDao().observeCount().first())

            // Invoice update replaces item rows; delete cascades item rows.
            val duplicate = db.invoiceDao().getWithItems(duplicateId)!!
            db.invoiceDao().updateInvoiceWithItems(
                duplicate.invoice.copy(notes = "Updated by emulator test"),
                listOf(InvoiceItem(invoiceId = duplicateId, description = "Replacement", quantity = 3.0, unitPricePaise = 500, lineTotalPaise = 1500))
            )
            assertEquals("Replacement", db.invoiceDao().getWithItems(duplicateId)!!.items.single().description)
            db.invoiceDao().delete(duplicate.invoice)
            assertNull(db.invoiceDao().getWithItems(duplicateId))

            // Inventory link integrity and low-stock alert count.
            assertEquals(0, db.productDao().observeLowStockCount().first())
            assertEquals(1, db.productDao().countInvoiceItemReferences(productId))
            val paymentId = db.paymentDao().insert(Payment(invoiceId = invoiceId, amountPaise = 12000, paidAt = 1_800_000_000_000L, method = "Cash", note = "First part"))
            db.paymentDao().insert(Payment(invoiceId = invoiceId, amountPaise = 22400, paidAt = 1_800_000_100_000L, method = "UPI", note = "Final part"))
            val paymentRows = db.paymentDao().getForInvoice(invoiceId)
            assertEquals(2, paymentRows.size)
            assertEquals(34400L, paymentRows.sumOf { it.amountPaise })
            assertEquals(paymentId, paymentRows.last().id)
            assertEquals("Cash", paymentRows.last().method)
            assertEquals("First part", paymentRows.last().note)
            db.productDao().update(Product(id = productId, name = "QA product", sku = "QA-001", stockQuantity = 12.0, lowStockThreshold = 5.0))
            assertEquals(0, db.productDao().observeLowStockCount().first())
            assertEquals(1, db.productDao().countInvoiceItemReferences(productId))
            deleteInvoiceAndRestoreInventory(db, invoiceId)
            assertNull(db.invoiceDao().getWithItems(invoiceId))
            assertEquals(15.0, db.productDao().getById(productId)!!.stockQuantity, 0.0001)
            assertEquals(0, db.productDao().observeSalesSummary().first().size)
            assertEquals(0, db.paymentDao().getForInvoice(invoiceId).size)

            // Customer deletion must preserve invoice and clear its customer link.
            db.customerDao().delete(db.customerDao().getById(customerId)!!)
            assertNull(db.customerDao().getById(customerId))
            assertNull(db.invoiceDao().getById(invoiceId)?.customerId)

            // Full-replacement restore primitives remove records absent from a backup.
            db.invoiceDao().deleteAll()
            db.paymentDao().deleteAll()
            db.customerDao().deleteAll()
            db.productDao().deleteAll()
            assertEquals(0, db.invoiceDao().observeCount().first())
            assertEquals(0, db.customerDao().observeAll().first().size)
            assertEquals(0, db.productDao().observeAll().first().size)
            assertEquals(0, db.paymentDao().getForInvoice(invoiceId).size)
        } finally {
            db.close()
        }
    }
    @Test
    fun businessOperationsModulesPersistAndRestore() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val customerId = db.customerDao().insert(Customer(name = "Operations customer"))
            val productId = db.productDao().insert(Product(name = "Operations stock", stockQuantity = 4.0, barcode = "8901234567890"))
            assertEquals("8901234567890", db.productDao().getById(productId)?.barcode)
            val ops = db.businessOperationsDao()

            val supplierId = ops.insertSupplier(com.rider.invoxa.data.Supplier(name = "RIDER Supplier", phone = "9000000000"))
            val expenseId = ops.insertExpense(com.rider.invoxa.data.Expense(title = "Rent", category = "Office", amountPaise = 250000))
            val purchaseId = savePurchaseWithInventory(
                db,
                com.rider.invoxa.data.PurchaseInvoice(purchaseNumber = "PUR-QA-001", supplierId = supplierId, subtotalPaise = 60000, taxPaise = 9000, discountPaise = 1000, totalPaise = 68000, paidPaise = 25000),
                listOf(
                    com.rider.invoxa.data.PurchaseItem(purchaseInvoiceId = 0, productId = productId, description = "Operations stock", quantity = 2.0, unitPricePaise = 25000, lineTotalPaise = 50000),
                    com.rider.invoxa.data.PurchaseItem(purchaseInvoiceId = 0, description = "Packing", quantity = 1.0, unitPricePaise = 10000, lineTotalPaise = 10000)
                )
            )
            assertEquals(6.0, db.productDao().getById(productId)!!.stockQuantity, 0.0001)
            val quotationId = ops.addQuotationWithItems(
                com.rider.invoxa.data.Quotation(quotationNumber = "QT-QA-001", customerId = customerId, subtotalPaise = 100000, taxPaise = 18000, discountPaise = 5000, totalPaise = 113000),
                listOf(
                    com.rider.invoxa.data.QuotationItem(quotationId = 0, description = "Service", quantity = 3.0, unitPricePaise = 30000, lineTotalPaise = 90000),
                    com.rider.invoxa.data.QuotationItem(quotationId = 0, description = "Support", quantity = 1.0, unitPricePaise = 10000, lineTotalPaise = 10000)
                )
            )
            val challanId = ops.addChallanWithItems(
                com.rider.invoxa.data.DeliveryChallan(challanNumber = "DC-QA-001", customerId = customerId),
                listOf(
                    com.rider.invoxa.data.DeliveryChallanItem(challanId = 0, description = "Delivered goods", quantity = 2.0),
                    com.rider.invoxa.data.DeliveryChallanItem(challanId = 0, description = "Accessories", quantity = 1.0)
                )
            )

            assertEquals(1, ops.observeSuppliers().first().size)
            assertEquals(1, ops.observePurchases().first().size)
            assertEquals(68000L, ops.observePurchaseTotalPaise().first())
            assertEquals(25000L, ops.observePurchases().first().first().paidPaise)
            assertEquals(1, ops.observeExpenses().first().size)
            assertEquals(250000L, ops.observeExpenseTotalPaise().first())
            assertEquals(1, ops.observeQuotations().first().size)
            assertEquals(1, ops.observeChallans().first().size)
            ops.updateSupplier(com.rider.invoxa.data.Supplier(id = supplierId, name = "RIDER Supplier Updated", phone = "9000000000"))
            ops.updateExpense(com.rider.invoxa.data.Expense(id = expenseId, title = "Rent Updated", category = "Office", amountPaise = 260000))
            assertEquals("RIDER Supplier Updated", ops.observeSuppliers().first().first().name)
            assertEquals(260000L, ops.observeExpenseTotalPaise().first())
            assertEquals(2, ops.getQuotationItems(quotationId).size)
            assertEquals("Service", ops.getQuotationItems(quotationId).first().description)
            val convertedInvoiceId = com.rider.invoxa.data.convertQuotationToInvoice(db, quotationId)
            assertEquals("Service", db.invoiceDao().getWithItems(convertedInvoiceId)!!.items.first().description)
            assertEquals(convertedInvoiceId, ops.getQuotationById(quotationId)?.convertedInvoiceId)
            val convertedEditBlocked = runCatching {
                ops.updateQuotationWithItems(
                    ops.getQuotationById(quotationId)!!.copy(notes = "Must not change after conversion"),
                    ops.getQuotationItems(quotationId)
                )
            }
            assertTrue(convertedEditBlocked.isFailure)
            assertEquals(113000L, db.invoiceDao().getById(convertedInvoiceId)?.totalPaise)
            assertEquals(2, db.invoiceDao().getWithItems(convertedInvoiceId)!!.items.size)
            ops.clearQuotationInvoiceReferences(convertedInvoiceId)
            assertNull(ops.getQuotationById(quotationId)?.convertedInvoiceId)
            assertEquals(2, ops.getChallanItems(challanId).size)
            assertEquals("Delivered goods", ops.getChallanItems(challanId).first().description)
            val challanInvoiceId = saveInvoiceFromChallan(
                db,
                challanId,
                Invoice(invoiceNumber = "RB-CHALLAN-QA", customerId = customerId, subtotalPaise = 5000, totalPaise = 5000, notes = "Converted from challan"),
                listOf(
                    InvoiceItem(invoiceId = 0, description = "Delivered goods", quantity = 2.0, unitPricePaise = 2000, lineTotalPaise = 4000),
                    InvoiceItem(invoiceId = 0, description = "Accessories", quantity = 1.0, unitPricePaise = 1000, lineTotalPaise = 1000)
                )
            )
            assertEquals(challanInvoiceId, ops.getChallanById(challanId)?.convertedInvoiceId)
            val convertedChallanEdit = runCatching {
                ops.updateChallanWithItems(ops.getChallanById(challanId)!!.copy(reference = "Cannot edit converted challan"), ops.getChallanItems(challanId))
            }
            assertTrue(convertedChallanEdit.isFailure)
            assertEquals(5000L, db.invoiceDao().getById(challanInvoiceId)?.totalPaise)
            val duplicateChallanConversion = runCatching {
                saveInvoiceFromChallan(db, challanId, Invoice(invoiceNumber = "RB-CHALLAN-DUP", customerId = customerId), listOf(InvoiceItem(invoiceId = 0, description = "Delivered goods", quantity = 2.0, unitPricePaise = 0, lineTotalPaise = 0), InvoiceItem(invoiceId = 0, description = "Accessories", quantity = 1.0, unitPricePaise = 0, lineTotalPaise = 0)))
            }
            assertTrue(duplicateChallanConversion.isFailure)
            deleteInvoiceAndRestoreInventory(db, challanInvoiceId)
            assertNull(ops.getChallanById(challanId)?.convertedInvoiceId)
            assertNull(db.invoiceDao().getById(challanInvoiceId))
            assertEquals(2, ops.getPurchaseItems(purchaseId).size)
            assertEquals("Operations stock", ops.getPurchaseItems(purchaseId).first().description)
            deletePurchaseAndRestoreInventory(db, purchaseId)
            assertEquals(4.0, db.productDao().getById(productId)!!.stockQuantity, 0.0001)

            ops.deleteAllPurchaseItems(); ops.deleteAllPurchases()
            ops.deleteAllQuotationItems(); ops.deleteAllQuotations()
            ops.deleteAllChallanItems(); ops.deleteAllChallans()
            ops.deleteAllExpenses(); ops.deleteAllSuppliers()
            assertEquals(0, ops.observeSuppliers().first().size)
            assertEquals(0, ops.observePurchases().first().size)
            assertEquals(0, ops.observeExpenses().first().size)
            assertEquals(0, ops.observeQuotations().first().size)
            assertEquals(0, ops.observeChallans().first().size)

            ops.restoreSuppliers(listOf(com.rider.invoxa.data.Supplier(id = supplierId, name = "RIDER Supplier")))
            ops.restoreExpenses(listOf(com.rider.invoxa.data.Expense(id = expenseId, title = "Rent", amountPaise = 250000)))
            assertEquals("RIDER Supplier", ops.observeSuppliers().first().first().name)
            assertEquals(250000L, ops.observeExpenseTotalPaise().first())
        } finally {
            db.close()
        }
    }


    @Test
    fun purchaseQuotationAndChallanEditTransactionsStayConsistent() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val ops = db.businessOperationsDao()
            val productId = db.productDao().insert(Product(name = "Edit stock", stockQuantity = 10.0))
            val customerId = db.customerDao().insert(Customer(name = "Edit customer"))
            val supplierId = ops.insertSupplier(com.rider.invoxa.data.Supplier(name = "Edit supplier"))

            val purchaseId = savePurchaseWithInventory(
                db,
                com.rider.invoxa.data.PurchaseInvoice(
                    purchaseNumber = "PUR-EDIT-001", supplierId = supplierId,
                    subtotalPaise = 2000, totalPaise = 2000
                ),
                listOf(com.rider.invoxa.data.PurchaseItem(
                    purchaseInvoiceId = 0, productId = productId, description = "Old stock",
                    quantity = 2.0, unitPricePaise = 1000, lineTotalPaise = 2000
                ))
            )
            assertEquals(12.0, db.productDao().getById(productId)!!.stockQuantity, 0.0001)

            updatePurchaseWithInventory(
                db,
                ops.observePurchases().first().single().copy(
                    subtotalPaise = 4500, totalPaise = 4500, paidPaise = 1000
                ),
                listOf(com.rider.invoxa.data.PurchaseItem(
                    purchaseInvoiceId = purchaseId, productId = productId, description = "Updated stock",
                    quantity = 3.0, unitPricePaise = 1500, lineTotalPaise = 4500
                ))
            )
            assertEquals(13.0, db.productDao().getById(productId)!!.stockQuantity, 0.0001)
            assertEquals("Updated stock", ops.getPurchaseItems(purchaseId).single().description)

            // If the old received quantity can no longer be reversed, the edit must fail
            // without changing the purchase rows or applying any replacement stock.
            db.productDao().update(db.productDao().getById(productId)!!.copy(stockQuantity = 1.0))
            val rejectedPurchaseEdit = runCatching {
                updatePurchaseWithInventory(
                    db,
                    ops.observePurchases().first().single().copy(subtotalPaise = 6000, totalPaise = 6000),
                    listOf(com.rider.invoxa.data.PurchaseItem(
                        purchaseInvoiceId = purchaseId, productId = productId, description = "Unsafe replacement",
                        quantity = 4.0, unitPricePaise = 1500, lineTotalPaise = 6000
                    ))
                )
            }
            assertTrue(rejectedPurchaseEdit.isFailure)
            assertEquals("Updated stock", ops.getPurchaseItems(purchaseId).single().description)
            assertEquals(1.0, db.productDao().getById(productId)!!.stockQuantity, 0.0001)

            val quotationId = ops.addQuotationWithItems(
                com.rider.invoxa.data.Quotation(
                    quotationNumber = "QT-EDIT-001", customerId = customerId,
                    subtotalPaise = 1000, totalPaise = 1000
                ),
                listOf(com.rider.invoxa.data.QuotationItem(
                    quotationId = 0, description = "Old quote", quantity = 1.0,
                    unitPricePaise = 1000, lineTotalPaise = 1000
                ))
            )
            ops.updateQuotationWithItems(
                ops.getQuotationById(quotationId)!!.copy(subtotalPaise = 2400, totalPaise = 2400),
                listOf(com.rider.invoxa.data.QuotationItem(
                    quotationId = quotationId, description = "Updated quote", quantity = 2.0,
                    unitPricePaise = 1200, lineTotalPaise = 2400
                ))
            )
            assertEquals("Updated quote", ops.getQuotationItems(quotationId).single().description)
            assertEquals(2400L, ops.getQuotationById(quotationId)!!.totalPaise)

            val challanId = ops.addChallanWithItems(
                com.rider.invoxa.data.DeliveryChallan(challanNumber = "DC-EDIT-001", customerId = customerId),
                listOf(com.rider.invoxa.data.DeliveryChallanItem(
                    challanId = 0, description = "Old delivery", quantity = 1.0
                ))
            )
            val originalChallan = ops.observeChallans().first().single()
            ops.updateChallanWithItems(
                originalChallan.copy(reference = "UPDATED-REF"),
                listOf(com.rider.invoxa.data.DeliveryChallanItem(
                    challanId = challanId, description = "Updated delivery", quantity = 4.0, unit = "box"
                ))
            )
            assertEquals("UPDATED-REF", ops.observeChallans().first().single().reference)
            assertEquals("Updated delivery", ops.getChallanItems(challanId).single().description)
            assertEquals(4.0, ops.getChallanItems(challanId).single().quantity, 0.0001)
        } finally {
            db.close()
        }
    }

}
