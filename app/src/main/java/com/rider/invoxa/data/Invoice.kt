package com.rider.invoxa.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "invoices",
    foreignKeys = [
        ForeignKey(
            entity = Customer::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("customerId"), Index(value = ["invoiceNumber"], unique = true)]
)
data class Invoice(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val invoiceNumber: String,
    val customerId: Long? = null,
    val issueDate: Long = System.currentTimeMillis(),
    val dueDate: Long? = null,
    val subtotalPaise: Long = 0,
    val taxPaise: Long = 0,
    val discountPaise: Long = 0,
    val totalPaise: Long = 0,
    val notes: String = "",
    val status: String = "UNPAID",
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "0") val paidPaise: Long = 0
)
