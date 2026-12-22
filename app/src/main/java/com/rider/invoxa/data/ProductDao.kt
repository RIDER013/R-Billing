package com.rider.invoxa.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

data class ProductSalesSummary(
    val productId: Long,
    val soldQuantity: Double
)

@Dao
interface ProductDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(product: Product): Long

    @Update
    suspend fun update(product: Product)

    @Delete
    suspend fun delete(product: Product)

    @Upsert
    suspend fun restoreAll(products: List<Product>)

    @Query("DELETE FROM products")
    suspend fun deleteAll()

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): Product?

    @Query("SELECT COUNT(*) FROM invoice_items WHERE productId = :productId")
    suspend fun countInvoiceItemReferences(productId: Long): Int

    @Query("SELECT COUNT(*) FROM purchase_items WHERE productId = :productId")
    suspend fun countPurchaseItemReferences(productId: Long): Int

    @Query("SELECT * FROM products ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<Product>>

    @Query("SELECT COUNT(*) FROM products WHERE stockQuantity <= lowStockThreshold")
    fun observeLowStockCount(): Flow<Int>

    @Query("SELECT productId, COALESCE(SUM(quantity), 0.0) AS soldQuantity FROM invoice_items WHERE productId IS NOT NULL GROUP BY productId")
    fun observeSalesSummary(): Flow<List<ProductSalesSummary>>
}
