package com.rider.invoxa.data

import androidx.room.withTransaction

/**
 * Replaces a purchase and its inventory effect in one Room transaction.
 * The previous received quantities are reversed before the replacement quantities are applied.
 */
suspend fun updatePurchaseWithInventory(
    db: AppDatabase,
    purchase: PurchaseInvoice,
    items: List<PurchaseItem>
) {
    require(purchase.id > 0L && items.isNotEmpty()) { "Purchase and items are required" }
    require(purchase.purchaseNumber.isNotBlank()) { "Purchase number is required" }
    require(items.all { it.description.isNotBlank() && it.quantity.isFinite() && it.quantity > 0.0 && it.unitPricePaise >= 0L && it.lineTotalPaise >= 0L }) {
        "Invalid purchase item"
    }
    val subtotal = items.fold(0L) { total, item -> Math.addExact(total, item.lineTotalPaise) }
    require(items.all { item -> runCatching { java.math.BigDecimal.valueOf(item.quantity).multiply(java.math.BigDecimal.valueOf(item.unitPricePaise)).setScale(0, java.math.RoundingMode.HALF_UP).longValueExact() == item.lineTotalPaise }.getOrDefault(false) }) { "Purchase line total does not match quantity and unit cost" }
    require(subtotal == purchase.subtotalPaise) { "Purchase subtotal does not match its items" }
    require(Math.subtractExact(Math.addExact(purchase.subtotalPaise, purchase.taxPaise), purchase.discountPaise) == purchase.totalPaise) {
        "Purchase total does not match subtotal, tax and discount"
    }
    require(purchase.subtotalPaise >= 0L && purchase.taxPaise >= 0L && purchase.discountPaise >= 0L) { "Invalid purchase amounts" }
    require(purchase.paidPaise in 0L..purchase.totalPaise) { "Invalid purchase paid amount" }

    db.withTransaction {
        val dao = db.businessOperationsDao()
        val previous = dao.getPurchaseItems(purchase.id)
        previous.filter { it.productId != null }.groupBy { it.productId!! }.forEach { (id, rows) ->
            val product = db.productDao().getById(id) ?: error("Previously linked purchase product missing")
            val quantity = rows.sumOf { it.quantity }
            require(quantity.isFinite() && product.stockQuantity >= quantity) { "Stock too low to safely edit this purchase" }
            db.productDao().update(product.copy(stockQuantity = product.stockQuantity - quantity, updatedAt = System.currentTimeMillis()))
        }
        items.filter { it.productId != null }.groupBy { it.productId!! }.forEach { (id, rows) ->
            val product = db.productDao().getById(id) ?: error("Replacement purchase product not found")
            val quantity = rows.sumOf { it.quantity }
            val next = product.stockQuantity + quantity
            require(quantity.isFinite() && next.isFinite() && next >= product.stockQuantity) { "Stock quantity overflow" }
            db.productDao().update(product.copy(stockQuantity = next, updatedAt = System.currentTimeMillis()))
        }
        dao.updatePurchaseWithItems(purchase, items)
    }
}
