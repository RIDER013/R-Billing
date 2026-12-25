package com.rider.invoxa.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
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

    @Upsert
    suspend fun restoreInvoices(invoices: List<Invoice>)

    @Upsert
    suspend fun restoreItems(items: List<InvoiceItem>)

    @Query("DELETE FROM invoices")
    suspend fun deleteAll()

    @Query("DELETE FROM invoice_items WHERE invoiceId = :invoiceId")
    suspend fun deleteItemsForInvoice(invoiceId: Long)

    @Transaction
    suspend fun insertInvoiceWithItems(invoice: Invoice, items: List<InvoiceItem>): Long {
        require(items.isNotEmpty()) { "Invoice must contain at least one item" }
        val invoiceId = insert(invoice)
        insertItems(items.map { it.copy(id = 0, invoiceId = invoiceId) })
        return invoiceId
    }

    @Transaction
    suspend fun updateInvoiceWithItems(invoice: Invoice, items: List<InvoiceItem>) {
        require(items.isNotEmpty()) { "Invoice must contain at least one item" }
        update(invoice)
        deleteItemsForInvoice(invoice.id)
        insertItems(items.map { it.copy(id = 0, invoiceId = invoice.id) })
    }

    @Update
    suspend fun update(invoice: Invoice)

    @Delete
    suspend fun delete(invoice: Invoice)

    @Query("SELECT * FROM invoices ORDER BY issueDate DESC, id DESC")
    fun observeAll(): Flow<List<Invoice>>

    @Transaction
    @Query("SELECT * FROM invoices ORDER BY issueDate DESC, id DESC")
    fun observeAllWithItems(): Flow<List<InvoiceWithItems>>

    @Query("SELECT * FROM invoices WHERE customerId = :customerId ORDER BY issueDate DESC, id DESC")
    fun observeForCustomer(customerId: Long): Flow<List<Invoice>>

    @Query("SELECT * FROM invoices WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): Invoice?

    @Transaction
    @Query("SELECT * FROM invoices WHERE id = :id LIMIT 1")
    suspend fun getWithItems(id: Long): InvoiceWithItems?

    @Query("""
        SELECT invoices.* FROM invoices
        LEFT JOIN customers ON customers.id = invoices.customerId
        WHERE invoices.invoiceNumber LIKE '%' || :query || '%'
           OR customers.name LIKE '%' || :query || '%'
        ORDER BY invoices.issueDate DESC, invoices.id DESC
    """)
    fun search(query: String): Flow<List<Invoice>>

    @Query("SELECT COUNT(*) FROM invoices")
    fun observeCount(): Flow<Int>

    @Query("SELECT COALESCE(SUM(totalPaise), 0) FROM invoices")
    fun observeTotalPaise(): Flow<Long>

    @Query("SELECT COALESCE(SUM(paidPaise), 0) FROM invoices")
    fun observePaidPaise(): Flow<Long>

    @Query("SELECT COALESCE(SUM(MAX(totalPaise - paidPaise, 0)), 0) FROM invoices")
    fun observeOutstandingPaise(): Flow<Long>
}
