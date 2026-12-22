package com.rider.invoxa.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "quotations",
    foreignKeys = [ForeignKey(entity = Customer::class, parentColumns = ["id"], childColumns = ["customerId"], onDelete = ForeignKey.SET_NULL)],
    indices = [Index("customerId"), Index(value = ["quotationNumber"], unique = true)]
)
data class Quotation(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val quotationNumber: String,
    val customerId: Long? = null,
    val issueDate: Long = System.currentTimeMillis(),
    val validUntil: Long? = null,
    val subtotalPaise: Long = 0,
    val taxPaise: Long = 0,
    val discountPaise: Long = 0,
    val totalPaise: Long = 0,
    val notes: String = "",
    val convertedInvoiceId: Long? = null
)
