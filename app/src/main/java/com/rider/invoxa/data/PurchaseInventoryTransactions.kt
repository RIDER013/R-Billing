package com.rider.invoxa.data

import androidx.room.withTransaction

/**
 * Persists a purchase and adds received quantities to inventory atomically.
 */
suspend fun savePurchaseWithInventory(
    db: AppDatabase,
    purchase: PurchaseInvoice,
    items: List<PurchaseItem>
): Long {
    require(items.isNotEmpty()) { "Purchase must contain at least one item" }
    require(purchase.purchaseNumber.isNotBlank()) { "Purchase number is required" }
    require(items.all { it.description.isNotBlank() && it.quantity.isFinite() && it.quantity > 0.0 && it.unitPricePaise >= 0L && it.lineTotalPaise >= 0L }) {
        "Invalid purchase item"
    }
    val calculatedSubtotal = items.fold(0L) { total, item -> Math.addExact(total, item.lineTotalPaise) }
    require(items.all { item -> runCatching { java.math.BigDecimal.valueOf(item.quantity).multiply(java.math.BigDecimal.valueOf(item.unitPricePaise)).setScale(0, java.math.RoundingMode.HALF_UP).longValueExact() == item.lineTotalPaise }.getOrDefault(false) }) { "Purchase line total does not match quantity and unit cost" }
    require(calculatedSubtotal == purchase.subtotalPaise) { "Purchase subtotal does not match its items" }
    require(Math.subtractExact(Math.addExact(purchase.subtotalPaise, purchase.taxPaise), purchase.discountPaise) == purchase.totalPaise) {
        "Purchase total does not match subtotal, tax and discount"
    }
    require(purchase.subtotalPaise >= 0L && purchase.taxPaise >= 0L && purchase.discountPaise >= 0L) { "Invalid purchase amounts" }
    require(purchase.paidPaise in 0L..purchase.totalPaise) { "Invalid purchase paid amount" }

    return db.withTransaction {
        items.filter { it.productId != null }.groupBy { it.productId!! }.forEach { (productId, rows) ->
            val product = db.productDao().getById(productId) ?: error("Purchase product not found")
            val received = rows.sumOf { it.quantity }
            val updated = product.stockQuantity + received
            require(received.isFinite() && updated.isFinite() && updated >= product.stockQuantity) { "Stock quantity overflow" }
            db.productDao().update(product.copy(stockQuantity = updated, updatedAt = System.currentTimeMillis()))
        }
        db.businessOperationsDao().addPurchaseWithItems(purchase, items)
    }
}

/**
 * Deletes a purchase only when its received stock can be safely reversed.
 */
suspend fun deletePurchaseAndRestoreInventory(db: AppDatabase, purchaseId: Long) {
    db.withTransaction {
        val rows = db.businessOperationsDao().getPurchaseItems(purchaseId)
        rows.filter { it.productId != null }.groupBy { it.productId!! }.forEach { (productId, items) ->
            val product = db.productDao().getById(productId) ?: error("Purchase product missing; cannot reverse stock")
            val received = items.sumOf { it.quantity }
            require(received.isFinite() && product.stockQuantity >= received) {
                "Current stock is lower than purchase quantity; purchase cannot be deleted safely"
            }
            db.productDao().update(product.copy(stockQuantity = product.stockQuantity - received, updatedAt = System.currentTimeMillis()))
        }
        db.businessOperationsDao().deletePurchase(purchaseId)
    }
}
