package com.rider.invoxa.data

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.PrimaryKey

@Entity(tableName = "products")
data class Product(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val sku: String = "",
    val unit: String = "pcs",
    val stockQuantity: Double = 0.0,
    val lowStockThreshold: Double = 5.0,
    val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "''") val barcode: String = ""
)
