package com.rider.invoxa.data

import androidx.room.withTransaction

/**
 * Creates an invoice draft from a delivery challan after the user has reviewed
 * and entered selling prices in InvoiceEditor. The invoice and conversion link
 * are committed together. Only inventory products explicitly linked in the
 * invoice editor have stock deducted.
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
        require(invoice.invoiceNumber.isNotBlank() && invoice.subtotalPaise >= 0L && invoice.taxPaise >= 0L && invoice.discountPaise >= 0L && invoice.paidPaise == 0L) { "Invalid invoice totals from delivery challan" }
        require(items.all { it.description.isNotBlank() && it.quantity.isFinite() && it.quantity > 0.0 && it.unitPricePaise >= 0L && it.lineTotalPaise >= 0L }) {
            "Invalid invoice item from delivery challan"
        }
        require(items.all { item -> runCatching { java.math.BigDecimal.valueOf(item.quantity).multiply(java.math.BigDecimal.valueOf(item.unitPricePaise)).setScale(0, java.math.RoundingMode.HALF_UP).longValueExact() == item.lineTotalPaise }.getOrDefault(false) }) { "Invoice line total does not match quantity and unit price" }
        val subtotal = items.fold(0L) { sum, item -> Math.addExact(sum, item.lineTotalPaise) }
        require(subtotal == invoice.subtotalPaise && Math.subtractExact(Math.addExact(subtotal, invoice.taxPaise), invoice.discountPaise) == invoice.totalPaise) { "Invoice totals do not match challan invoice items" }
        items.filter { it.productId != null }.groupBy { it.productId!! }.forEach { (productId, rows) ->
            val product = db.productDao().getById(productId) ?: error("Selected inventory product not found")
            val quantity = rows.sumOf { it.quantity }
            require(quantity.isFinite() && product.stockQuantity >= quantity) { "Insufficient stock for ${product.name}" }
            db.productDao().update(product.copy(stockQuantity = product.stockQuantity - quantity, updatedAt = System.currentTimeMillis()))
        }
        sourceItems.zip(items).forEach { (source, target) ->
            require((source.description == target.description || target.productId != null) && source.quantity == target.quantity) {
                "Invoice draft no longer matches delivery challan items"
            }
        }
        val invoiceId = db.invoiceDao().insertInvoiceWithItems(invoice, items)
        dao.updateChallan(challan.copy(convertedInvoiceId = invoiceId))
        invoiceId
    }
}
