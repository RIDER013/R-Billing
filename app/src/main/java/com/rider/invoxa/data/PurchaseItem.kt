package com.rider.invoxa.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "purchase_items",
    foreignKeys = [ForeignKey(entity = PurchaseInvoice::class, parentColumns = ["id"], childColumns = ["purchaseInvoiceId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("purchaseInvoiceId"), Index("productId")]
)
data class PurchaseItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val purchaseInvoiceId: Long,
    val productId: Long? = null,
    val description: String,
    val quantity: Double,
    val unitPricePaise: Long,
    val lineTotalPaise: Long
)
