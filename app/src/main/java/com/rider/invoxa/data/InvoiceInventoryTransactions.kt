package com.rider.invoxa.data

import androidx.room.withTransaction

/**
 * Saves an invoice and applies the inventory delta atomically.
 * Previous linked quantities are returned before new quantities are deducted.
 */
suspend fun saveInvoiceWithInventory(db: AppDatabase, invoice: Invoice, items: List<InvoiceItem>): Long {
    require(items.isNotEmpty()) { "Invoice must contain at least one item" }
    require(items.all { it.quantity.isFinite() && it.quantity > 0.0 }) { "Invalid invoice quantity" }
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
        db.invoiceDao().delete(data.invoice)
    }
}
