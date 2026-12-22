package com.rider.invoxa.data

import androidx.room.withTransaction

/**
 * Converts a quotation to an invoice and stores the conversion link atomically.
 * Quotation lines are copied as non-inventory invoice lines because quotation
 * items do not carry product IDs.
 */
suspend fun convertQuotationToInvoice(db: AppDatabase, quotationId: Long): Long {
    return db.withTransaction {
        val dao = db.businessOperationsDao()
        val quotation = dao.getQuotationById(quotationId) ?: error("Quotation not found")
        require(quotation.convertedInvoiceId == null) { "Quotation already converted" }
        require(quotation.totalPaise >= 0L && quotation.taxPaise >= 0L && quotation.discountPaise >= 0L) { "Invalid quotation totals" }
        val sourceItems = dao.getQuotationItems(quotation.id)
        require(sourceItems.isNotEmpty()) { "Quotation has no items" }
        val invoice = Invoice(
            invoiceNumber = "RB-QT-${System.currentTimeMillis()}",
            customerId = quotation.customerId,
            issueDate = System.currentTimeMillis(),
            subtotalPaise = quotation.subtotalPaise,
            taxPaise = quotation.taxPaise,
            discountPaise = quotation.discountPaise,
            totalPaise = quotation.totalPaise,
            notes = quotation.notes,
            status = "UNPAID",
            createdAt = System.currentTimeMillis(),
            paidPaise = 0L
        )
        val invoiceItems = sourceItems.map { item ->
            InvoiceItem(
                invoiceId = 0L,
                description = item.description,
                quantity = item.quantity,
                unitPricePaise = item.unitPricePaise,
                lineTotalPaise = item.lineTotalPaise,
                productId = null
            )
        }
        val id = db.invoiceDao().insertInvoiceWithItems(invoice, invoiceItems)
        dao.updateQuotation(quotation.copy(convertedInvoiceId = id))
        id
    }
}
