package com.rider.invoxa.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "delivery_challan_items",
    foreignKeys = [ForeignKey(entity = DeliveryChallan::class, parentColumns = ["id"], childColumns = ["challanId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("challanId")]
)
data class DeliveryChallanItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val challanId: Long,
    val description: String,
    val quantity: Double,
    val unit: String = "pcs"
)
