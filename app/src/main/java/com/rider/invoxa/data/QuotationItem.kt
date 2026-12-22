package com.rider.invoxa.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "quotation_items",
    foreignKeys = [ForeignKey(entity = Quotation::class, parentColumns = ["id"], childColumns = ["quotationId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("quotationId")]
)
data class QuotationItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val quotationId: Long,
    val description: String,
    val quantity: Double,
    val unitPricePaise: Long,
    val lineTotalPaise: Long
)
