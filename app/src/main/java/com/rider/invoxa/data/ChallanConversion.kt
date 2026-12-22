package com.rider.invoxa.data

import androidx.room.withTransaction

/**
 * Creates an invoice draft from a delivery challan after the user has reviewed
 * and entered selling prices in InvoiceEditor. The invoice and conversion link
 * are committed together; challan quantities are not treated as stock changes.
 */
suspend fun saveInvoiceFromChallan(
    db: AppDatabase,
    challanId: Long,
    invoice: Invoice,
    items: List<InvoiceItem>
): Long {
    require(invoice.id == 0L) { "A challan conversion must create a new invoice" }
    require(items.isNotEmpty()) { "Invoice must contain at least one item" }
    return db.withTransaction {
        val dao = db.businessOperationsDao()
        val challan = dao.getChallanById(challanId) ?: error("Delivery challan not found")
        require(challan.convertedInvoiceId == null) { "Delivery challan is already converted" }
        require(invoice.customerId == challan.customerId) { "Invoice customer does not match delivery challan" }
        val sourceItems = dao.getChallanItems(challanId)
        require(sourceItems.isNotEmpty() && sourceItems.size == items.size) { "Delivery challan items do not match invoice draft" }
        require(items.all { it.description.isNotBlank() && it.quantity.isFinite() && it.quantity > 0.0 && it.unitPricePaise >= 0L && it.lineTotalPaise >= 0L }) {
            "Invalid invoice item from delivery challan"
        }
        items.filter { it.productId != null }.groupBy { it.productId!! }.forEach { (productId, rows) ->
            val product = db.productDao().getById(productId) ?: error("Selected inventory product not found")
            val quantity = rows.sumOf { it.quantity }
            require(quantity.isFinite() && product.stockQuantity >= quantity) { "Insufficient stock for ${product.name}" }
            db.productDao().update(product.copy(stockQuantity = product.stockQuantity - quantity, updatedAt = System.currentTimeMillis()))
        }
        sourceItems.zip(items).forEach { (source, target) ->
            require(source.description == target.description && source.quantity == target.quantity) {
                "Invoice draft no longer matches delivery challan items"
            }
        }
        val invoiceId = db.invoiceDao().insertInvoiceWithItems(invoice, items)
        dao.updateChallan(challan.copy(convertedInvoiceId = invoiceId))
        invoiceId
    }
}
