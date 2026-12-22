package com.rider.invoxa.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "delivery_challans",
    foreignKeys = [ForeignKey(entity = Customer::class, parentColumns = ["id"], childColumns = ["customerId"], onDelete = ForeignKey.SET_NULL)],
    indices = [Index("customerId"), Index(value = ["challanNumber"], unique = true)]
)
data class DeliveryChallan(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val challanNumber: String,
    val customerId: Long? = null,
    val challanDate: Long = System.currentTimeMillis(),
    val reference: String = "",
    val notes: String = "",
    val convertedInvoiceId: Long? = null
)
