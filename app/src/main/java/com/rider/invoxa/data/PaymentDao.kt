package com.rider.invoxa.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface PaymentDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(payment: Payment): Long

    @Query("SELECT * FROM payments WHERE invoiceId = :invoiceId ORDER BY paidAt DESC, id DESC")
    suspend fun getForInvoice(invoiceId: Long): List<Payment>

    @Query("SELECT * FROM payments WHERE method = 'Razorpay' AND note = :note LIMIT 1")
    suspend fun findRazorpayPaymentByNote(note: String): Payment?

    @androidx.room.Upsert
    suspend fun restoreAll(payments: List<Payment>)

    @Query("DELETE FROM payments")
    suspend fun deleteAll()
}
