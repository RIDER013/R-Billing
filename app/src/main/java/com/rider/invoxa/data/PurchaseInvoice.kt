package com.rider.invoxa.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "purchase_invoices",
    foreignKeys = [ForeignKey(entity = Supplier::class, parentColumns = ["id"], childColumns = ["supplierId"], onDelete = ForeignKey.SET_NULL)],
    indices = [Index("supplierId"), Index(value = ["purchaseNumber"], unique = true)]
)
data class PurchaseInvoice(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val purchaseNumber: String,
    val supplierId: Long? = null,
    val purchaseDate: Long = System.currentTimeMillis(),
    val subtotalPaise: Long = 0,
    val taxPaise: Long = 0,
    val discountPaise: Long = 0,
    val totalPaise: Long = 0,
    val paidPaise: Long = 0,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
