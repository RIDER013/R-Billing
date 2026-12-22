package com.rider.invoxa.data

import androidx.room.withTransaction

/**
 * Saves an invoice and applies the inventory delta atomically.
 * Previous linked quantities are returned before new quantities are deducted.
 */
suspend fun saveInvoiceWithInventory(db: AppDatabase, invoice: Invoice, items: List<InvoiceItem>): Long {
    require(items.isNotEmpty()) { "Invoice must contain at least one item" }
    require(invoice.invoiceNumber.isNotBlank()) { "Invoice number is required" }
    require(items.all { it.description.isNotBlank() && it.quantity.isFinite() && it.quantity > 0.0 && it.unitPricePaise >= 0L && it.lineTotalPaise >= 0L }) { "Invalid invoice item" }
    require(items.all { item -> runCatching { java.math.BigDecimal.valueOf(item.quantity).multiply(java.math.BigDecimal.valueOf(item.unitPricePaise)).setScale(0, java.math.RoundingMode.HALF_UP).longValueExact() == item.lineTotalPaise }.getOrDefault(false) }) { "Invoice line total does not match quantity and unit price" }
    val calculatedSubtotal = items.fold(0L) { total, item -> Math.addExact(total, item.lineTotalPaise) }
    require(invoice.subtotalPaise == calculatedSubtotal && invoice.taxPaise >= 0L && invoice.discountPaise >= 0L) { "Invalid invoice subtotal, tax or discount" }
    require(Math.subtractExact(Math.addExact(invoice.subtotalPaise, invoice.taxPaise), invoice.discountPaise) == invoice.totalPaise) { "Invoice total does not match subtotal, tax and discount" }
    require(invoice.paidPaise in 0L..invoice.totalPaise) { "Invalid invoice paid amount" }
    var savedInvoiceId = invoice.id
    db.withTransaction {
        val previousItems = if (invoice.id > 0L) db.invoiceDao().getWithItems(invoice.id)?.items.orEmpty() else emptyList()
        previousItems.filter { it.productId != null }.groupBy { it.productId!! }.forEach { (productId, rows) ->
            val product = db.productDao().getById(productId) ?: error("Previously linked product was deleted")
            val restored = rows.sumOf { it.quantity }
            val updatedStock = product.stockQuantity + restored
            require(restored.isFinite() && updatedStock.isFinite() && updatedStock >= product.stockQuantity) { "Inventory quantity overflow" }
            db.productDao().update(product.copy(stockQuantity = updatedStock, updatedAt = System.currentTimeMillis()))
        }
        items.filter { it.productId != null }.groupBy { it.productId!! }.forEach { (productId, rows) ->
            val product = db.productDao().getById(productId) ?: error("Selected product not found")
            val required = rows.sumOf { it.quantity }
            require(required.isFinite() && product.stockQuantity >= required) { "Insufficient stock for ${product.name}" }
            db.productDao().update(product.copy(stockQuantity = product.stockQuantity - required, updatedAt = System.currentTimeMillis()))
        }
        if (invoice.id == 0L) savedInvoiceId = db.invoiceDao().insertInvoiceWithItems(invoice, items)
        else db.invoiceDao().updateInvoiceWithItems(invoice, items)
    }
    return savedInvoiceId
}

suspend fun deleteInvoiceAndRestoreInventory(db: AppDatabase, invoiceId: Long) {
    db.withTransaction {
        val data = db.invoiceDao().getWithItems(invoiceId) ?: error("Invoice not found")
        data.items.filter { it.productId != null }.groupBy { it.productId!! }.forEach { (productId, rows) ->
            val product = db.productDao().getById(productId) ?: return@forEach
            val restored = rows.sumOf { it.quantity }
            val updatedStock = product.stockQuantity + restored
            require(restored.isFinite() && updatedStock.isFinite() && updatedStock >= product.stockQuantity) { "Inventory quantity overflow" }
            db.productDao().update(product.copy(stockQuantity = updatedStock, updatedAt = System.currentTimeMillis()))
        }
        db.businessOperationsDao().clearQuotationInvoiceReferences(invoiceId)
        db.businessOperationsDao().clearChallanInvoiceReferences(invoiceId)
        db.invoiceDao().delete(data.invoice)
    }
}
