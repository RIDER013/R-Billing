package com.rider.invoxa

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.rider.invoxa.data.AppDatabase
import com.rider.invoxa.data.Customer
import com.rider.invoxa.data.Invoice
import com.rider.invoxa.data.InvoiceItem
import com.rider.invoxa.data.InvoiceWithItems
import kotlinx.coroutines.launch
import java.io.File
import java.text.NumberFormat
import java.util.Locale

private enum class AppScreen { HOME, CUSTOMERS, CUSTOMER_FORM, INVOICES, INVOICE_FORM }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val database = AppDatabase.getInstance(applicationContext)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme()) {
                RBillingApp(database)
            }
        }
    }
}

@Composable
private fun RBillingApp(database: AppDatabase) {
    var screen by rememberSaveable { mutableStateOf(AppScreen.HOME.name) }
    var editingCustomerId by rememberSaveable { mutableStateOf<Long?>(null) }
    val customers by database.customerDao().observeAll().collectAsState(initial = emptyList())
    val invoices by database.invoiceDao().observeAll().collectAsState(initial = emptyList())
    val invoiceCount by database.invoiceDao().observeCount().collectAsState(initial = 0)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
            Text("RIDER", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text("R-Billing", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(16.dp))
            when (AppScreen.valueOf(screen)) {
                AppScreen.HOME -> {
                    Text("Offline billing workspace", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(12.dp))
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text("Customers: ${customers.size}")
                            Text("Invoices: $invoiceCount")
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { screen = AppScreen.CUSTOMERS.name }, modifier = Modifier.fillMaxWidth()) { Text("Manage customers") }
                    Button(onClick = { screen = AppScreen.INVOICES.name }, modifier = Modifier.fillMaxWidth()) { Text("View invoices") }
                    Button(onClick = { screen = AppScreen.INVOICE_FORM.name }, modifier = Modifier.fillMaxWidth()) { Text("Create invoice") }
                }
                AppScreen.CUSTOMERS -> {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Customers", style = MaterialTheme.typography.titleLarge)
                        TextButton(onClick = { editingCustomerId = null; screen = AppScreen.CUSTOMER_FORM.name }) { Text("Add") }
                    }
                    LazyColumn(Modifier.weight(1f)) {
                        items(customers, key = { it.id }) { customer ->
                            Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                Column(Modifier.padding(12.dp)) {
                                    Text(customer.name, style = MaterialTheme.typography.titleMedium)
                                    if (customer.phone.isNotBlank()) Text(customer.phone)
                                    if (customer.email.isNotBlank()) Text(customer.email)
                                    Row {
                                        TextButton(onClick = { editingCustomerId = customer.id; screen = AppScreen.CUSTOMER_FORM.name }) { Text("Edit") }
                                        TextButton(onClick = { scope.launch { database.customerDao().delete(customer) } }) { Text("Delete") }
                                    }
                                }
                            }
                        }
                    }
                    TextButton(onClick = { screen = AppScreen.HOME.name }) { Text("Back") }
                }
                AppScreen.CUSTOMER_FORM -> {
                    CustomerForm(
                        existing = customers.firstOrNull { it.id == editingCustomerId },
                        onSave = { customer ->
                            scope.launch {
                                if (customer.id == 0L) database.customerDao().insert(customer)
                                else database.customerDao().update(customer)
                                screen = AppScreen.CUSTOMERS.name
                            }
                        },
                        onCancel = { screen = AppScreen.CUSTOMERS.name }
                    )
                }
                AppScreen.INVOICES -> {
                    Text("Invoices", style = MaterialTheme.typography.titleLarge)
                    LazyColumn(Modifier.weight(1f)) {
                        items(invoices, key = { it.id }) { invoice ->
                            val customer = customers.firstOrNull { it.id == invoice.customerId }
                            Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                Column(Modifier.padding(12.dp)) {
                                    Text(invoice.invoiceNumber, style = MaterialTheme.typography.titleMedium)
                                    Text(customer?.name ?: "Walk-in customer")
                                    Text("Total: ${formatRupees(invoice.totalPaise)}")
                                    Text("Status: ${invoice.status}")
                                    TextButton(onClick = { scope.launch { runCatching { val data = database.invoiceDao().getWithItems(invoice.id) ?: error("Invoice data not found"); shareInvoicePdf(context, data, customer?.name ?: "Walk-in customer") }.onFailure { Toast.makeText(context, "PDF share failed: " + (it.message ?: "Unknown error"), Toast.LENGTH_LONG).show() } } }) { Text("Share PDF") }
                                }
                            }
                        }
                    }
                    Row {
                        TextButton(onClick = { screen = AppScreen.HOME.name }) { Text("Back") }
                        Spacer(Modifier.weight(1f))
                        Button(onClick = { screen = AppScreen.INVOICE_FORM.name }) { Text("Create invoice") }
                    }
                }
                AppScreen.INVOICE_FORM -> {
                    InvoiceForm(
                        customers = customers,
                        onSave = { invoice, item ->
                            scope.launch {
                                runCatching { database.invoiceDao().insertInvoiceWithItems(invoice, listOf(item)) }
                                    .onSuccess { screen = AppScreen.INVOICES.name }
                                    .onFailure { Toast.makeText(context, "Invoice save failed: " + (it.message ?: "Unknown error"), Toast.LENGTH_LONG).show() }
                            }
                        },
                        onCancel = { screen = AppScreen.INVOICES.name }
                    )
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.CustomerForm(
    existing: Customer?,
    onSave: (Customer) -> Unit,
    onCancel: () -> Unit
) {
    var name by rememberSaveable(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var phone by rememberSaveable(existing?.id) { mutableStateOf(existing?.phone.orEmpty()) }
    var email by rememberSaveable(existing?.id) { mutableStateOf(existing?.email.orEmpty()) }
    var address by rememberSaveable(existing?.id) { mutableStateOf(existing?.address.orEmpty()) }
    var taxNumber by rememberSaveable(existing?.id) { mutableStateOf(existing?.taxNumber.orEmpty()) }

    Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
        Text(if (existing == null) "Add customer" else "Edit customer", style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(name, { name = it }, label = { Text("Customer name *") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(phone, { phone = it }, label = { Text("Phone") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(email, { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(address, { address = it }, label = { Text("Address") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(taxNumber, { taxNumber = it }, label = { Text("Tax number") }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = {
                onSave(Customer(id = existing?.id ?: 0L, name = name.trim(), phone = phone.trim(), email = email.trim(), address = address.trim(), taxNumber = taxNumber.trim(), createdAt = existing?.createdAt ?: System.currentTimeMillis()))
            },
            enabled = name.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) { Text("Save customer") }
        TextButton(onClick = onCancel) { Text("Cancel") }
    }
}

@Composable
private fun ColumnScope.InvoiceForm(
    customers: List<Customer>,
    onSave: (Invoice, InvoiceItem) -> Unit,
    onCancel: () -> Unit
) {
    var selectedCustomerId by rememberSaveable { mutableStateOf<Long?>(null) }
    var customerMenu by remember { mutableStateOf(false) }
    var description by rememberSaveable { mutableStateOf("") }
    var quantityText by rememberSaveable { mutableStateOf("1") }
    var priceText by rememberSaveable { mutableStateOf("") }
    var taxText by rememberSaveable { mutableStateOf("0") }
    var discountText by rememberSaveable { mutableStateOf("0") }

    val quantity = quantityText.toDoubleOrNull()?.takeIf { it > 0 } ?: 0.0
    val unitPaise = ((priceText.toDoubleOrNull() ?: 0.0) * 100).toLong().coerceAtLeast(0)
    val subtotal = (quantity * unitPaise).toLong()
    val taxRate = (taxText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100.0)
    val discount = ((discountText.toDoubleOrNull() ?: 0.0) * 100).toLong().coerceAtLeast(0)
    val tax = (subtotal * taxRate / 100.0).toLong()
    val maxDiscount = subtotal + tax
    val discountValid = discount <= maxDiscount
    val total = (subtotal + tax - discount).coerceAtLeast(0)
    val selectedCustomer = customers.firstOrNull { it.id == selectedCustomerId }

    Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
        Text("Create invoice", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = { customerMenu = true }, modifier = Modifier.fillMaxWidth()) {
            Text(selectedCustomer?.name ?: "Select customer (optional)")
        }
        DropdownMenu(expanded = customerMenu, onDismissRequest = { customerMenu = false }) {
            DropdownMenuItem(text = { Text("Walk-in customer") }, onClick = { selectedCustomerId = null; customerMenu = false })
            customers.forEach { customer ->
                DropdownMenuItem(text = { Text(customer.name) }, onClick = { selectedCustomerId = customer.id; customerMenu = false })
            }
        }
        OutlinedTextField(description, { description = it }, label = { Text("Item description *") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(quantityText, { quantityText = it }, label = { Text("Quantity") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(priceText, { priceText = it }, label = { Text("Unit price (₹)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(taxText, { taxText = it }, label = { Text("Tax (%)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(discountText, { discountText = it }, label = { Text("Discount (₹)") }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        Text("Subtotal: ${formatRupees(subtotal)}")
        Text("Tax: ${formatRupees(tax)}")
        Text("Total: ${formatRupees(total)}", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = {
                val number = "RB-${System.currentTimeMillis()}"
                val invoice = Invoice(
                    invoiceNumber = number,
                    customerId = selectedCustomerId,
                    subtotalPaise = subtotal,
                    taxPaise = tax,
                    discountPaise = discount,
                    totalPaise = total
                )
                val item = InvoiceItem(
                    invoiceId = 0,
                    description = description.trim(),
                    quantity = quantity,
                    unitPricePaise = unitPaise,
                    lineTotalPaise = subtotal
                )
                onSave(invoice, item)
            },
            enabled = description.isNotBlank() && quantity > 0 && priceText.toDoubleOrNull()?.let { it.isFinite() && it >= 0 } == true && discountText.toDoubleOrNull()?.let { it.isFinite() && it >= 0 } == true && taxText.toDoubleOrNull()?.let { it.isFinite() && it in 0.0..100.0 } == true && discountValid,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Save invoice") }
        TextButton(onClick = onCancel) { Text("Cancel") }
    }
}

private fun formatRupees(paise: Long): String =
    NumberFormat.getCurrencyInstance(Locale("en", "IN")).format(paise / 100.0)

private fun shareInvoicePdf(context: Context, data: InvoiceWithItems, customerName: String) {
    val directory = File(context.cacheDir, "shared_invoices").apply {
        if (!exists() && !mkdirs()) error("Could not create invoice cache directory")
    }
    val safeName = data.invoice.invoiceNumber.replace(Regex("[^A-Za-z0-9._-]"), "_")
    val file = File(directory, "$safeName.pdf")
    val document = PdfDocument()
    try {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        var pageNumber = 0
        var page: PdfDocument.Page? = null
        var canvas: android.graphics.Canvas? = null
        var y = 55f
        fun startPage() {
            pageNumber += 1
            val info = PdfDocument.PageInfo.Builder(595, 842, pageNumber).create()
            page = document.startPage(info)
            canvas = page!!.canvas
            y = 55f
        }
        fun finishCurrentPage() {
            page?.let { document.finishPage(it) }
            page = null
            canvas = null
        }
        fun line(value: String, size: Float = 16f, bold: Boolean = false) {
            if (page == null) startPage()
            if (y + size + 16f > 800f) { finishCurrentPage(); startPage() }
            paint.textSize = size
            paint.isFakeBoldText = bold
            canvas!!.drawText(value.take(75), 40f, y, paint)
            y += size + 12f
        }
        startPage()
        line("R-Billing Invoice", 24f, true)
        line("Invoice: ${data.invoice.invoiceNumber}", 14f)
        line("Customer: $customerName", 14f)
        line("Date: ${java.text.DateFormat.getDateInstance().format(java.util.Date(data.invoice.issueDate))}", 14f)
        y += 12f
        line("Items", 18f, true)
        data.items.forEach { item -> line("${item.description}  x ${item.quantity}  Rs. ${formatRupees(item.lineTotalPaise)}", 12f) }
        y += 16f
        line("Subtotal: ${formatRupees(data.invoice.subtotalPaise)}", 14f)
        line("Tax: ${formatRupees(data.invoice.taxPaise)}", 14f)
        line("Discount: ${formatRupees(data.invoice.discountPaise)}", 14f)
        line("Total: ${formatRupees(data.invoice.totalPaise)}", 20f, true)
        finishCurrentPage()
        file.outputStream().use { output -> document.writeTo(output) }
    } finally { document.close() }
    check(file.exists() && file.length() > 0L) { "Invoice PDF was not created" }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Share invoice"))
}
