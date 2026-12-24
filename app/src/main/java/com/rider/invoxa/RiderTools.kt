package com.rider.invoxa

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.rider.invoxa.data.Customer
import com.rider.invoxa.data.Invoice
import com.rider.invoxa.data.Product
import com.rider.invoxa.data.ProductSalesSummary
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun ProductEditor(existing: Product?, onCancel: () -> Unit, onSave: (Product) -> Unit) {
    var name by rememberSaveable(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var sku by rememberSaveable(existing?.id) { mutableStateOf(existing?.sku.orEmpty()) }
    var barcode by rememberSaveable(existing?.id) { mutableStateOf(existing?.barcode.orEmpty()) }
    var unit by rememberSaveable(existing?.id) { mutableStateOf(existing?.unit ?: "pcs") }
    var stock by rememberSaveable(existing?.id) { mutableStateOf(existing?.stockQuantity?.toString() ?: "0") }
    var threshold by rememberSaveable(existing?.id) { mutableStateOf(existing?.lowStockThreshold?.toString() ?: "5") }
    val stockValue = stock.toDoubleOrNull()
    val thresholdValue = threshold.toDoubleOrNull()
    val valid = name.isNotBlank() && stockValue != null && stockValue.isFinite() && stockValue >= 0 &&
        thresholdValue != null && thresholdValue.isFinite() && thresholdValue >= 0 && unit.isNotBlank()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Text(if (existing == null) "Add product" else "Edit product", style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(name, { name = it }, label = { Text("Product name *") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(sku, { sku = it }, label = { Text("SKU / code") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(barcode, { barcode = it }, label = { Text("Barcode") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(unit, { unit = it }, label = { Text("Unit (pcs, kg, box...)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(stock, { stock = it }, label = { Text("Current stock") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(threshold, { threshold = it }, label = { Text("Low-stock alert level") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = { onSave(Product(existing?.id ?: 0L, name.trim(), sku.trim(), unit.trim(), stockValue!!, thresholdValue!!, barcode = barcode.trim())) }, enabled = valid, modifier = Modifier.fillMaxWidth()) { Text("Save product") }
        TextButton(onClick = onCancel) { Text("Cancel") }
    }
}

@Composable
internal fun InventoryScreen(
    products: List<Product>,
    salesSummary: List<ProductSalesSummary>,
    lowStockCount: Int,
    onAdd: () -> Unit,
    onEdit: (Product) -> Unit,
    onDelete: (Product) -> Unit,
    onBack: () -> Unit
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Inventory", style = MaterialTheme.typography.titleLarge)
            TextButton(onClick = onAdd) { Text("Add product") }
        }
        Text("Low-stock products: $lowStockCount")
        Card(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
            Column(Modifier.padding(12.dp)) {
                Text("Inventory summary", style = MaterialTheme.typography.titleMedium)
                Text("Products: " + products.size)
                Text("Total stock units: " + products.sumOf { it.stockQuantity })
                Text("Products needing restock: " + products.count { it.stockQuantity <= it.lowStockThreshold })
                Text("Linked units sold: " + salesSummary.sumOf { it.soldQuantity })
                Text("Stock value is not estimated because purchase-cost data is not stored.")
            }
        }
        products.forEach { product ->
            val low = product.stockQuantity <= product.lowStockThreshold
            Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Column(Modifier.padding(10.dp)) {
                    Text(product.name, style = MaterialTheme.typography.titleMedium)
                    Text("SKU: ${product.sku.ifBlank { "—" }} • Barcode: ${product.barcode.ifBlank { "—" }}")
                    Text("Stock: ${product.stockQuantity} ${product.unit} • Alert at: ${product.lowStockThreshold}")
                    Text("Sold on invoices: ${salesSummary.firstOrNull { it.productId == product.id }?.soldQuantity ?: 0.0} ${product.unit}")
                    if (low) Text("LOW STOCK", color = MaterialTheme.colorScheme.error)
                    Row {
                        TextButton(onClick = { onEdit(product) }) { Text("Edit stock") }
                        TextButton(onClick = { onDelete(product) }) { Text("Delete") }
                    }
                }
            }
        }
        TextButton(onClick = onBack) { Text("Back") }
    }
}

internal data class AssistantSummary(
    val now: Long,
    val pending: List<Invoice>,
    val overdue: List<Invoice>,
    val dueSoon: List<Invoice>,
    val lowStock: List<Product>,
    val outstandingPaise: Long
)

internal fun buildAssistantSummary(invoices: List<Invoice>, products: List<Product>, now: Long): AssistantSummary {
    val pending = invoices.filter { it.totalPaise > it.paidPaise }
    val today = formatDate(now)
    val weekFromNow = formatDate(now + 7L * 24 * 60 * 60 * 1000)
    val overdue = pending.filter { it.dueDate != null && formatDate(it.dueDate) < today }
    val dueSoon = pending.filter { it.dueDate != null && formatDate(it.dueDate) >= today && formatDate(it.dueDate) <= weekFromNow }
    val lowStock = products.filter { it.stockQuantity <= it.lowStockThreshold }
    val outstanding = pending.sumOf { (it.totalPaise - it.paidPaise).coerceAtLeast(0L) }
    return AssistantSummary(now, pending, overdue, dueSoon, lowStock, outstanding)
}

@Composable
internal fun RiderAssistantScreen(
    invoices: List<Invoice>,
    customers: List<Customer>,
    products: List<Product>,
    onRemind: (Invoice, String) -> Unit,
    onBack: () -> Unit
) {
    val summary = buildAssistantSummary(invoices, products, System.currentTimeMillis())
    val pending = summary.pending
    val overdue = summary.overdue
    val dueSoon = summary.dueSoon
    val lowStock = summary.lowStock
    val outstanding = summary.outstandingPaise
    val billed = invoices.sumOf { it.totalPaise }
    var prompt by rememberSaveable { mutableStateOf("") }
    var messages by remember { mutableStateOf(listOf<Pair<Boolean, String>>()) }

    fun sendQuestion(value: String) {
        val question = value.trim()
        if (question.isBlank()) return
        val normalized = question.lowercase(Locale.ROOT)
        val invoiceMatch = invoices.firstOrNull { normalized.contains(it.invoiceNumber.lowercase(Locale.ROOT)) }
        val customerMatch = customers.firstOrNull { it.name.isNotBlank() && normalized.contains(it.name.lowercase(Locale.ROOT)) }
        val customerInvoices = customerMatch?.let { customer -> invoices.filter { it.customerId == customer.id } }.orEmpty()
        val paidInvoices = invoices.filter { it.totalPaise > 0L && it.paidPaise >= it.totalPaise }
        val partialInvoices = invoices.filter { it.paidPaise > 0L && it.paidPaise < it.totalPaise }
        val received = invoices.sumOf { it.paidPaise.coerceAtMost(it.totalPaise) }
        val answer = when {
            invoiceMatch != null -> {
                val customer = customers.firstOrNull { it.id == invoiceMatch.customerId }?.name ?: "Customer not linked"
                val balance = (invoiceMatch.totalPaise - invoiceMatch.paidPaise).coerceAtLeast(0L)
                "Invoice ${invoiceMatch.invoiceNumber} for $customer: total ${formatRupees(invoiceMatch.totalPaise)}, received ${formatRupees(invoiceMatch.paidPaise)}, balance ${formatRupees(balance)}. Status: ${invoiceMatch.status}."
            }
            customerMatch != null -> {
                val due = customerInvoices.sumOf { (it.totalPaise - it.paidPaise).coerceAtLeast(0L) }
                "Customer ${customerMatch.name} has ${customerInvoices.size} invoices and ${formatRupees(due)} outstanding. Paid invoices: ${customerInvoices.count { it.totalPaise > 0L && it.paidPaise >= it.totalPaise }}."
            }
            normalized.contains("overdue") || normalized.contains("late") ->
                if (overdue.isEmpty()) "There are no overdue invoices." else
                    "${overdue.size} overdue invoices: " + overdue.take(5).joinToString { "${it.invoiceNumber} (${formatRupees((it.totalPaise - it.paidPaise).coerceAtLeast(0L))})" } +
                    ". Total overdue: ${formatRupees(overdue.sumOf { (it.totalPaise - it.paidPaise).coerceAtLeast(0L) })}."
            normalized.contains("due soon") || normalized.contains("this week") || normalized.contains("next 7") ->
                "${dueSoon.size} invoices are due within the next 7 days. Amount: ${formatRupees(dueSoon.sumOf { (it.totalPaise - it.paidPaise).coerceAtLeast(0L) })}."
            normalized.contains("due") || normalized.contains("pending") || normalized.contains("outstanding") ->
                "${formatRupees(outstanding)} outstanding across ${pending.size} unpaid or partial invoices. Overdue: ${overdue.size}; due within 7 days: ${dueSoon.size}."
            normalized.contains("partial") ->
                "${partialInvoices.size} partially paid invoices. Remaining amount: ${formatRupees(partialInvoices.sumOf { (it.totalPaise - it.paidPaise).coerceAtLeast(0L) })}."
            normalized.contains("paid") || normalized.contains("received") || normalized.contains("collection") ->
                "${formatRupees(received)} received across ${paidInvoices.size} fully paid and ${partialInvoices.size} partially paid invoices."
            normalized.contains("stock") || normalized.contains("item") || normalized.contains("product") ->
                if (lowStock.isEmpty()) "All products are above their low-stock alert levels." else
                    "${lowStock.size} products need restocking: " + lowStock.take(8).joinToString { "${it.name} (${it.stockQuantity} ${it.unit} left; alert at ${it.lowStockThreshold})" } + "."
            normalized.contains("sales") || normalized.contains("billed") || normalized.contains("revenue") ->
                "Total billed amount is ${formatRupees(billed)} across ${invoices.size} invoices. Payments recorded: ${formatRupees(received)}."
            normalized.contains("remind") || normalized.contains("follow") ->
                "${overdue.size} overdue invoices and ${dueSoon.size} invoices due in the next 7 days need follow-up."
            normalized.contains("help") || normalized.contains("what can") || normalized.contains("hello") || normalized.contains("hi") ->
                "I work offline with this device's saved billing data. Ask about sales, received payments, outstanding dues, overdue invoices, due soon, stock, a customer name, or an invoice number."
            else ->
                "I couldn't match that question to a saved billing record. Try an invoice number, customer name, sales, received, outstanding, overdue, due soon, or stock. This assistant works offline with local records."
        }
        messages = messages + (true to question) + (false to answer)
        prompt = ""
    }

    Column(Modifier.fillMaxSize().background(Color(0xFF080F22)).padding(horizontal = 20.dp, vertical = 18.dp)) {
        Row(Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹", fontSize = 25.sp) }
            Text("Assistant", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(7.dp).clip(RoundedCornerShape(50)).background(Color(0xFF21D995)))
                Text("  Offline", color = Color(0xFFA5B4D0), fontSize = 12.sp)
            }
        }
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
            if (messages.isEmpty()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Card(shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 5.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF315FBD))) {
                        Text("Welcome. Ask about your billing, dues or stock.", color = Color.White, modifier = Modifier.padding(13.dp))
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.Start) {
                    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF121E3B)), border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF1B2A4C))) {
                        Column(Modifier.padding(14.dp)) {
                            Text(formatRupees(outstanding), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            Text(pending.size.toString() + " unpaid invoices", color = Color(0xFFA5B4D0), fontSize = 12.sp)
                            Spacer(Modifier.height(8.dp))
                            Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFF1B2A4C))) {
                                Box(Modifier.fillMaxWidth(if (billed > 0) (outstanding.toFloat() / billed.toFloat()).coerceIn(0f, 1f) else 0f)
                                    .height(6.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFFF5B942)))
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.Start) {
                    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF121E3B))) {
                        Text(lowStock.size.toString() + " items low on stock", color = Color(0xFFF5F7FF), modifier = Modifier.padding(13.dp))
                    }
                }
            } else {
                messages.forEach { message ->
                    Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = if (message.first) Arrangement.End else Arrangement.Start) {
                        Card(
                            shape = if (message.first) RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 5.dp)
                                else RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 5.dp, bottomEnd = 18.dp),
                            colors = CardDefaults.cardColors(containerColor = if (message.first) Color(0xFF315FBD) else Color(0xFF121E3B))
                        ) {
                            Text(message.second, color = Color.White, modifier = Modifier.padding(13.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Remind", "Stock", "Sales").forEach { quick ->
                    Box(Modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xFF1B2A4C))
                        .clickable { sendQuestion(quick) }.padding(horizontal = 14.dp, vertical = 9.dp)) {
                        Text(quick, color = Color(0xFFA5B4D0), fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Text("Payment follow-ups", color = Color.White, fontWeight = FontWeight.SemiBold)
            (overdue + dueSoon).distinctBy { it.id }.forEach { invoice ->
                val customerName = customers.firstOrNull { it.id == invoice.customerId }?.name ?: "Customer"
                Card(Modifier.fillMaxWidth().padding(top = 7.dp), shape = RoundedCornerShape(15.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF121E3B))) {
                    Row(Modifier.fillMaxWidth().padding(11.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(customerName, color = Color.White, fontWeight = FontWeight.SemiBold)
                            Text(invoice.invoiceNumber + "  •  " + formatRupees((invoice.totalPaise - invoice.paidPaise).coerceAtLeast(0L)),
                                color = Color(0xFFA5B4D0), fontSize = 11.sp)
                        }
                        TextButton(onClick = { onRemind(invoice, customerName) }) { Text("Remind") }
                    }
                }
            }
            if (overdue.isEmpty() && dueSoon.isEmpty()) Text("No upcoming payment reminders.", color = Color(0xFFA5B4D0), modifier = Modifier.padding(vertical = 8.dp))
            Text("Stock alerts", color = Color.White, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 14.dp))
            lowStock.forEach { product ->
                Text(product.name + ": " + product.stockQuantity + " " + product.unit + " left",
                    color = Color(0xFFA5B4D0), fontSize = 12.sp, modifier = Modifier.padding(top = 5.dp))
            }
            if (lowStock.isEmpty()) Text("No low-stock alerts.", color = Color(0xFFA5B4D0), modifier = Modifier.padding(top = 5.dp))
        }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(Color(0xFF121E3B)).padding(7.dp),
            verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(prompt, { prompt = it }, modifier = Modifier.weight(1f),
                placeholder = { Text("Ask…") }, singleLine = true, shape = RoundedCornerShape(24.dp))
            Spacer(Modifier.width(7.dp))
            Button(onClick = { sendQuestion(prompt) }, shape = RoundedCornerShape(50), contentPadding = PaddingValues(horizontal = 15.dp, vertical = 13.dp)) {
                Text("➤", fontSize = 18.sp)
            }
        }
    }
}

internal fun sharePaymentReminder(context: Context, customerName: String, invoice: Invoice) {
    val balance = (invoice.totalPaise - invoice.paidPaise).coerceAtLeast(0L)
    if (balance <= 0L) {
        Toast.makeText(context, "This invoice is already paid", Toast.LENGTH_SHORT).show()
        return
    }
    val due = invoice.dueDate?.let { " Due date: ${formatDate(it)}." }.orEmpty()
    val message = "Hello $customerName, a friendly reminder about invoice ${invoice.invoiceNumber}. Pending amount: ${formatRupees(balance)}.$due Please let us know when payment is completed. Thank you."
    context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"; putExtra(Intent.EXTRA_TEXT, message)
    }, "Share payment reminder"))
}

internal fun shareInvoiceDetails(context: Context, customerName: String, invoice: Invoice) {
    val balance = (invoice.totalPaise - invoice.paidPaise).coerceAtLeast(0L)
    val message = "R-Billing invoice ${invoice.invoiceNumber}\nCustomer: $customerName\nTotal: ${formatRupees(invoice.totalPaise)}\nPaid: ${formatRupees(invoice.paidPaise)}\nBalance: ${formatRupees(balance)}"
    context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"; putExtra(Intent.EXTRA_TEXT, message)
    }, "Share invoice details"))
}

private fun formatRupees(paise: Long): String = NumberFormat.getCurrencyInstance(Locale("en", "IN")).format(paise / 100.0)
private fun formatDate(ms: Long): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(ms))
