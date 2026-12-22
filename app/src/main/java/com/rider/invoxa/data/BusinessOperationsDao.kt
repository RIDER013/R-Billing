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

@Dao
interface BusinessOperationsDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSupplier(value: Supplier): Long
    @Update suspend fun updateSupplier(value: Supplier)
    @Delete suspend fun deleteSupplier(value: Supplier)
    @Query("SELECT * FROM suppliers ORDER BY name COLLATE NOCASE")
    fun observeSuppliers(): Flow<List<Supplier>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPurchase(value: PurchaseInvoice): Long
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPurchaseItems(values: List<PurchaseItem>)
    @Update suspend fun updatePurchase(value: PurchaseInvoice)
    @Query("DELETE FROM purchase_invoices WHERE id = :id") suspend fun deletePurchase(id: Long)
    @Query("DELETE FROM purchase_items WHERE purchaseInvoiceId = :id")
    suspend fun deletePurchaseItems(id: Long)
    @Query("SELECT * FROM purchase_invoices ORDER BY purchaseDate DESC, id DESC")
    fun observePurchases(): Flow<List<PurchaseInvoice>>
    @Query("SELECT * FROM purchase_items WHERE purchaseInvoiceId = :id")
    suspend fun getPurchaseItems(id: Long): List<PurchaseItem>
    @Query("SELECT * FROM purchase_items")
    fun observeAllPurchaseItems(): Flow<List<PurchaseItem>>
    @Query("SELECT COALESCE(SUM(totalPaise), 0) FROM purchase_invoices")
    fun observePurchaseTotalPaise(): Flow<Long>
    @Query("SELECT COALESCE(SUM(amountPaise), 0) FROM expenses")
    fun observeExpenseTotalPaise(): Flow<Long>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertExpense(value: Expense): Long
    @Update suspend fun updateExpense(value: Expense)
    @Delete suspend fun deleteExpense(value: Expense)
    @Query("SELECT * FROM expenses ORDER BY expenseDate DESC, id DESC")
    fun observeExpenses(): Flow<List<Expense>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertQuotation(value: Quotation): Long
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertQuotationItems(values: List<QuotationItem>)
    @Query("SELECT * FROM quotations ORDER BY issueDate DESC, id DESC")
    fun observeQuotations(): Flow<List<Quotation>>
    @Query("DELETE FROM quotation_items WHERE quotationId = :id") suspend fun deleteQuotationItems(id: Long)
    @Query("SELECT * FROM quotations WHERE id = :id LIMIT 1") suspend fun getQuotationById(id: Long): Quotation?
    @Query("SELECT * FROM quotation_items WHERE quotationId = :id")
    suspend fun getQuotationItems(id: Long): List<QuotationItem>
    @Query("SELECT * FROM quotation_items")
    fun observeAllQuotationItems(): Flow<List<QuotationItem>>
    @Update suspend fun updateQuotation(value: Quotation)
    @Query("DELETE FROM quotations WHERE id = :id") suspend fun deleteQuotation(id: Long)
    @Query("UPDATE quotations SET convertedInvoiceId = NULL WHERE convertedInvoiceId = :invoiceId") suspend fun clearQuotationInvoiceReferences(invoiceId: Long)
    @Query("UPDATE delivery_challans SET convertedInvoiceId = NULL WHERE convertedInvoiceId = :invoiceId") suspend fun clearChallanInvoiceReferences(invoiceId: Long)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertChallan(value: DeliveryChallan): Long
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertChallanItems(values: List<DeliveryChallanItem>)
    @Query("DELETE FROM delivery_challan_items WHERE challanId = :id") suspend fun deleteChallanItems(id: Long)
    @Update suspend fun updateChallan(value: DeliveryChallan)
    @Query("SELECT * FROM delivery_challans ORDER BY challanDate DESC, id DESC")
    fun observeChallans(): Flow<List<DeliveryChallan>>
    @Query("SELECT * FROM delivery_challans WHERE id = :id LIMIT 1")
    suspend fun getChallanById(id: Long): DeliveryChallan?
    @Query("SELECT * FROM delivery_challan_items WHERE challanId = :id")
    suspend fun getChallanItems(id: Long): List<DeliveryChallanItem>
    @Query("SELECT * FROM delivery_challan_items")
    fun observeAllChallanItems(): Flow<List<DeliveryChallanItem>>
    @Query("DELETE FROM delivery_challans WHERE id = :id") suspend fun deleteChallan(id: Long)

    @Upsert suspend fun restoreSuppliers(values: List<Supplier>)
    @Upsert suspend fun restorePurchases(values: List<PurchaseInvoice>)
    @Upsert suspend fun restorePurchaseItems(values: List<PurchaseItem>)
    @Upsert suspend fun restoreExpenses(values: List<Expense>)
    @Upsert suspend fun restoreQuotations(values: List<Quotation>)
    @Upsert suspend fun restoreQuotationItems(values: List<QuotationItem>)
    @Upsert suspend fun restoreChallans(values: List<DeliveryChallan>)
    @Upsert suspend fun restoreChallanItems(values: List<DeliveryChallanItem>)

    @Query("DELETE FROM purchase_items") suspend fun deleteAllPurchaseItems()
    @Query("DELETE FROM purchase_invoices") suspend fun deleteAllPurchases()
    @Query("DELETE FROM expenses") suspend fun deleteAllExpenses()
    @Query("DELETE FROM quotation_items") suspend fun deleteAllQuotationItems()
    @Query("DELETE FROM quotations") suspend fun deleteAllQuotations()
    @Query("DELETE FROM delivery_challan_items") suspend fun deleteAllChallanItems()
    @Query("DELETE FROM delivery_challans") suspend fun deleteAllChallans()
    @Query("DELETE FROM suppliers") suspend fun deleteAllSuppliers()

    @Transaction
    suspend fun updatePurchaseWithItems(invoice: PurchaseInvoice, items: List<PurchaseItem>) {
        require(invoice.id > 0L && items.isNotEmpty()) { "Purchase and items are required" }
        updatePurchase(invoice)
        deletePurchaseItems(invoice.id)
        insertPurchaseItems(items.map { it.copy(id = 0, purchaseInvoiceId = invoice.id) })
    }

    @Transaction
    suspend fun updateQuotationWithItems(value: Quotation, items: List<QuotationItem>) {
        require(value.id > 0L && value.convertedInvoiceId == null && items.isNotEmpty()) { "Only an unconverted quotation with items can be edited" }
        updateQuotation(value)
        deleteQuotationItems(value.id)
        insertQuotationItems(items.map { it.copy(id = 0, quotationId = value.id) })
    }

    @Transaction
    suspend fun updateChallanWithItems(value: DeliveryChallan, items: List<DeliveryChallanItem>) {
        require(value.id > 0L && value.convertedInvoiceId == null && items.isNotEmpty()) { "Only an unconverted challan with items can be edited" }
        updateChallan(value)
        deleteChallanItems(value.id)
        insertChallanItems(items.map { it.copy(id = 0, challanId = value.id) })
    }

    @Transaction
    suspend fun addPurchaseWithItems(invoice: PurchaseInvoice, items: List<PurchaseItem>): Long {
        require(items.isNotEmpty()) { "Purchase must contain at least one item" }
        val id = insertPurchase(invoice)
        insertPurchaseItems(items.map { it.copy(id = 0, purchaseInvoiceId = id) })
        return id
    }

    @Transaction
    suspend fun addQuotationWithItems(value: Quotation, items: List<QuotationItem>): Long {
        require(items.isNotEmpty()) { "Quotation must contain at least one item" }
        val id = insertQuotation(value)
        insertQuotationItems(items.map { it.copy(id = 0, quotationId = id) })
        return id
    }

    @Transaction
    suspend fun addChallanWithItems(value: DeliveryChallan, items: List<DeliveryChallanItem>): Long {
        require(items.isNotEmpty()) { "Delivery challan must contain at least one item" }
        val id = insertChallan(value)
        insertChallanItems(items.map { it.copy(id = 0, challanId = id) })
        return id
    }
}
