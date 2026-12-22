package com.rider.invoxa.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "expenses", indices = [Index("expenseDate"), Index("category")])
data class Expense(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String = "Other",
    val amountPaise: Long,
    val expenseDate: Long = System.currentTimeMillis(),
    val paymentMethod: String = "Cash",
    val note: String = ""
)
