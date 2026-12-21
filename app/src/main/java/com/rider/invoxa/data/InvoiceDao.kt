package com.rider.invoxa.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class InvoiceWithItems(
    @androidx.room.Embedded val invoice: Invoice,
    @androidx.room.Relation(
        parentColumn = "id",
        entityColumn = "invoiceId"
    )
    val items: List<InvoiceItem>
)

@Dao
interface InvoiceDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(invoice: Invoice): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertItems(items: List<InvoiceItem>)

    @Update
    suspend fun update(invoice: Invoice)

    @Delete
    suspend fun delete(invoice: Invoice)

    @Query("SELECT * FROM invoices ORDER BY issueDate DESC, id DESC")
    fun observeAll(): Flow<List<Invoice>>

    @Query("SELECT * FROM invoices WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): Invoice?

    @Transaction
    @Query("SELECT * FROM invoices WHERE id = :id LIMIT 1")
    suspend fun getWithItems(id: Long): InvoiceWithItems?

    @Query("""
        SELECT * FROM invoices
        WHERE invoiceNumber LIKE '%' || :query || '%'
        ORDER BY issueDate DESC
    """)
    fun search(query: String): Flow<List<Invoice>>

    @Query("SELECT COUNT(*) FROM invoices")
    fun observeCount(): Flow<Int>
}
