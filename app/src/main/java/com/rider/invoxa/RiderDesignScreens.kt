package com.rider.invoxa

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import com.rider.invoxa.data.Customer
import com.rider.invoxa.data.Invoice
import com.rider.invoxa.data.Product

private val MaterialTheme.colorScheme.background = Color(0xFF080F22)
private val MaterialTheme.colorScheme.surface = Color(0xFF121E3B)
private val MaterialTheme.colorScheme.outlineVariant = Color(0xFF1B2A4C)
private val MaterialTheme.colorScheme.onSurfaceVariant = Color(0xFFA5B4D0)
private val MaterialTheme.colorScheme.primary = Color(0xFF258BFF)
private val MaterialTheme.colorScheme.secondary = Color(0xFF9B5CFF)
private val Color(0xFF16845B) = Color(0xFF21D995)
private val Color(0xFFB7791F) = Color(0xFFF5B942)
private val MaterialTheme.colorScheme.error = Color(0xFFFF647C)

private fun rbMoney(paise: Long): String =
    "₹" + String.format(java.util.Locale("en", "IN"), "%,.0f", paise / 100.0)

@Composable
private fun RbRoot(content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Box(Modifier.fillMaxWidth().height(220.dp).background(Brush.radialGradient(listOf(Color(0x44258BFF), Color.Transparent))))
        Column(Modifier.fillMaxSize().padding(start = 18.dp, end = 18.dp, top = 15.dp, bottom = 7.dp), content = content)
    }
}

@Composable
private fun RbHeader(title: String, subtitle: String = "", onProfile: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().height(54.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary))), contentAlignment = Alignment.Center) {
            Text("R", color = MaterialTheme.colorScheme.onSurface, fontSize = 24.sp, fontWeight = FontWeight.Black)
        }
        Column(Modifier.weight(1f).padding(start = 10.dp)) {
            Text(title, color = MaterialTheme.colorScheme.onSurface, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            if (subtitle.isNotBlank()) Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
        }
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(MaterialTheme.colorScheme.surface).border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(13.dp)).clickable(onClick = onProfile), contentAlignment = Alignment.Center) {
            Text("♙", color = MaterialTheme.colorScheme.onSurface, fontSize = 21.sp)
        }
    }
}

@Composable
private fun RbCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(modifier, shape = RoundedCornerShape(19.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), content = content)
}

@Composable
private fun RbDock(active: String, onHome: () -> Unit, onInvoices: () -> Unit, onCreate: () -> Unit, onCustomers: () -> Unit, onMore: () -> Unit) {
    Surface(Modifier.fillMaxWidth().padding(vertical = 4.dp), shape = RoundedCornerShape(23.dp), color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), shadowElevation = 9.dp) {
        Row(Modifier.fillMaxWidth().height(66.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf(Triple("⌂", "Home", onHome), Triple("▤", "Invoices", onInvoices)).forEach { item ->
                Column(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(14.dp)).clickable { item.third() },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text(item.first, color = if (active == item.second) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 21.sp)
                    Text(item.second, color = if (active == item.second) Color.White else MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp)
                }
            }
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Box(Modifier.size(49.dp).clip(RoundedCornerShape(17.dp)).background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary))).clickable(onClick = onCreate), contentAlignment = Alignment.Center) {
                    Text("+", color = MaterialTheme.colorScheme.onSurface, fontSize = 29.sp)
                }
            }
            listOf(Triple("♙", "Customers", onCustomers), Triple("▦", "More", onMore)).forEach { item ->
                Column(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(14.dp)).clickable { item.third() },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text(item.first, color = if (active == item.second) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 21.sp)
                    Text(item.second, color = if (active == item.second) Color.White else MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp)
                }
            }
        }
    }
}

@Composable
private fun RbMetric(icon: String, label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    RbCard(modifier) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(37.dp).clip(RoundedCornerShape(12.dp)).background(accent.copy(alpha = .14f)), contentAlignment = Alignment.Center) {
                Text(icon, color = accent, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            }
            Column(Modifier.weight(1f).padding(start = 9.dp)) {
                Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                Text(value, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun RowScope.RbHeroStat(label: String, amount: String, accent: Color) {
    Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(Color(0x263B65B8)).padding(8.dp)) {
        Text(amount, color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Text(label, color = accent, fontSize = 9.sp)
    }
}

@Composable
private fun RbQuickTile(icon: String, label: String, accent: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.clip(RoundedCornerShape(15.dp)).background(MaterialTheme.colorScheme.surface).border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(15.dp))
        .clickable(onClick = onClick).padding(vertical = 11.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(35.dp).clip(RoundedCornerShape(11.dp)).background(accent.copy(alpha = .15f)), contentAlignment = Alignment.Center) {
            Text(icon, color = accent, fontSize = 19.sp)
        }
        Text(label, color = MaterialTheme.colorScheme.onSurface, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 6.dp))
    }
}


@Composable
fun RiderWelcomeScreen(
    busy: Boolean,
    message: String,
    googleEnabled: Boolean,
    onGoogle: () -> Unit,
    onOffline: () -> Unit
) {
    RbRoot {
        Spacer(Modifier.weight(1f))
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(82.dp).clip(RoundedCornerShape(25.dp))
                    .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary))),
                contentAlignment = Alignment.Center
            ) {
                Text("R", color = MaterialTheme.colorScheme.onSurface, fontSize = 48.sp, fontWeight = FontWeight.Black)
            }
            Spacer(Modifier.height(25.dp))
            Text("Welcome to R-Billing", color = MaterialTheme.colorScheme.onSurface, fontSize = 27.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text("Sign in to sync your billing data across devices.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            Spacer(Modifier.height(30.dp))
            Button(
                onClick = onGoogle,
                enabled = googleEnabled,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("G", color = MaterialTheme.colorScheme.onSurface, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.width(12.dp))
                Text("Continue with Google", color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = onOffline,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Text("Continue without signing in", color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
            if (busy) {
                Spacer(Modifier.height(16.dp))
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
            if (message.isNotBlank()) {
                Spacer(Modifier.height(16.dp))
                Text(message, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.weight(1f))
    }
}

@Composable
fun RiderDesignHomeScreen(
    billed: Long, paid: Long, outstanding: Long, overdue: Long,
    invoices: List<Invoice>, customers: List<Customer>, products: List<Product>, lowStockCount: Int,
    onInvoices: () -> Unit, onCreate: () -> Unit, onCustomers: () -> Unit, onMore: () -> Unit,
    onPayment: () -> Unit, onItems: () -> Unit, onInvoiceClick: (Invoice) -> Unit,
    onProfile: () -> Unit = {}
) {
    val due = (outstanding - overdue).coerceAtLeast(0L)
    RbRoot {
        RbHeader("R-Billing", "", onProfile)
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
            Spacer(Modifier.height(10.dp))
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(23.dp), colors = CardDefaults.cardColors(containerColor = Color.Transparent)) {
                Box(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF1767D8), Color(0xFF7048D5), Color(0xFF243E91)))).padding(16.dp)) {
                    Column {
                        Text("TOTAL BILLED", color = Color(0xFFD9E8FF), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(rbMoney(billed), color = MaterialTheme.colorScheme.onSurface, fontSize = 29.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Your business at a glance", color = Color(0xFFD9E8FF), fontSize = 10.sp)
                        Spacer(Modifier.height(13.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            RbHeroStat("Received", rbMoney(paid), Color(0xFF16845B))
                            RbHeroStat("Due", rbMoney(due), Color(0xFFB7791F))
                            RbHeroStat("Overdue", rbMoney(overdue), Color(0xFFFFB0BD))
                        }
                    }
                    Box(Modifier.align(Alignment.TopEnd).size(66.dp).clip(RoundedCornerShape(20.dp)).background(Color(0x22FFFFFF)), contentAlignment = Alignment.Center) {
                        Text("₹✓", color = MaterialTheme.colorScheme.onSurface, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RbMetric("♙", "Customers", customers.size.toString(), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                RbMetric("▤", "Invoices", invoices.size.toString(), MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RbMetric("₹", "Total billed", rbMoney(billed), Color(0xFF16845B), Modifier.weight(1f))
                RbMetric("✓", "Received", rbMoney(paid), Color(0xFFB7791F), Modifier.weight(1f))
            }
            Spacer(Modifier.height(15.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Quick Actions", color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onMore, contentPadding = PaddingValues(0.dp)) { Text("View All →", color = MaterialTheme.colorScheme.primary, fontSize = 11.sp) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                RbQuickTile("♙+", "Customer", MaterialTheme.colorScheme.primary, onCustomers, Modifier.weight(1f))
                RbQuickTile("▤+", "Invoice", MaterialTheme.colorScheme.secondary, onCreate, Modifier.weight(1f))
                RbQuickTile("₹", "Payment", Color(0xFF16845B), onPayment, Modifier.weight(1f))
                RbQuickTile("◇", "Inventory", Color(0xFFB7791F), onItems, Modifier.weight(1f))
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Recent Invoices", color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onInvoices, contentPadding = PaddingValues(0.dp)) { Text("See all →", color = MaterialTheme.colorScheme.primary, fontSize = 11.sp) }
            }
            RbCard(Modifier.fillMaxWidth()) {
                Column {
                    invoices.take(5).forEachIndexed { index, invoice ->
                        val customer = customers.firstOrNull { it.id == invoice.customerId }
                        val status = invoiceDisplayStatus(invoice)
                        val accent = when (status) { "PAID" -> Color(0xFF16845B); "OVERDUE" -> MaterialTheme.colorScheme.error; else -> Color(0xFFB7791F) }
                        Row(Modifier.fillMaxWidth().clickable { onInvoiceClick(invoice) }.padding(horizontal = 12.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.outlineVariant), contentAlignment = Alignment.Center) {
                                Text(customer?.name?.take(2)?.uppercase() ?: "WC", color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                                Text(customer?.name ?: "Walk-in customer", color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Text(invoice.invoiceNumber, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(rbMoney(invoice.totalPaise), color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text(status, color = accent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        if (index < invoices.take(5).lastIndex) Divider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    if (invoices.isEmpty()) Text("No invoices yet", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(17.dp))
                }
            }
            Text("RIDER Smart Assistant • " + lowStockCount + " low-stock alerts", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, modifier = Modifier.padding(top = 10.dp, bottom = 5.dp))
        }
        RbDock("Home", {}, onInvoices, onCreate, onCustomers, onMore)
    }
}

@Composable
fun RiderDesignInvoicesScreen(
    invoices: List<Invoice>, customers: List<Customer>, customerFilterId: Long?, query: String, onQueryChange: (String) -> Unit,
    onEdit: (Invoice) -> Unit, onDuplicate: (Invoice) -> Unit, onRemind: (Invoice, String) -> Unit,
    onShare: (Invoice, String) -> Unit, onPayment: (Invoice) -> Unit, onHistory: (Invoice) -> Unit,
    onPdf: (Invoice, String) -> Unit, onDelete: (Invoice) -> Unit, onCreate: () -> Unit,
    onHome: () -> Unit, onCustomers: () -> Unit, onMore: () -> Unit
) {
    var filter by rememberSaveable { androidx.compose.runtime.mutableStateOf("All") }
    var searchVisible by rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    val shown = invoices.filter { invoice ->
        val name = customers.firstOrNull { it.id == invoice.customerId }?.name.orEmpty()
        val status = invoiceDisplayStatus(invoice)
        (customerFilterId == null || invoice.customerId == customerFilterId) && (invoice.invoiceNumber.contains(query, true) || name.contains(query, true))
    }.filter { invoice ->
        when (filter) { "Paid" -> invoiceDisplayStatus(invoice) == "PAID"; "Due" -> invoiceDisplayStatus(invoice) != "PAID"; else -> true }
    }
    RbRoot {
        Row(Modifier.fillMaxWidth().height(53.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Invoices", color = MaterialTheme.colorScheme.onSurface, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Text(invoices.size.toString() + " billing records", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
            }
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(MaterialTheme.colorScheme.surface).border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(13.dp)).clickable { searchVisible = !searchVisible }, contentAlignment = Alignment.Center) {
                Text("⌕", color = MaterialTheme.colorScheme.onSurface, fontSize = 25.sp)
            }
            Spacer(Modifier.width(8.dp))
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary))).clickable(onClick = onCreate), contentAlignment = Alignment.Center) {
                Text("+", color = MaterialTheme.colorScheme.onSurface, fontSize = 25.sp)
            }
        }
        if (searchVisible) OutlinedTextField(value = query, onValueChange = onQueryChange, modifier = Modifier.fillMaxWidth().padding(top = 7.dp), placeholder = { Text("Search invoice or customer") }, singleLine = true, shape = RoundedCornerShape(13.dp))
        Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf("All", "Due", "Paid").forEach { value ->
                val selected = filter == value
                Box(Modifier.clip(RoundedCornerShape(12.dp)).background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface).border(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)).clickable { filter = value }.padding(horizontal = 18.dp, vertical = 9.dp)) {
                    Text(value, color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.weight(1f))
            Text(shown.size.toString() + " shown", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
        }
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            shown.forEach { invoice ->
                val customerName = customers.firstOrNull { it.id == invoice.customerId }?.name ?: "Walk-in customer"
                val status = invoiceDisplayStatus(invoice)
                val accent = when (status) { "PAID" -> Color(0xFF16845B); "OVERDUE" -> MaterialTheme.colorScheme.error; else -> Color(0xFFB7791F) }
                RbCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(41.dp).clip(RoundedCornerShape(13.dp)).background(MaterialTheme.colorScheme.outlineVariant), contentAlignment = Alignment.Center) {
                                Text(customerName.take(2).uppercase(), color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                                Text(customerName, color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Text(invoice.invoiceNumber, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(rbMoney(invoice.totalPaise), color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                Text(status, color = accent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Received  " + rbMoney(invoice.paidPaise), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                            Text("Balance  " + rbMoney((invoice.totalPaise - invoice.paidPaise).coerceAtLeast(0L)), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                        }
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 3.dp), horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                            TextButton(onClick = { onEdit(invoice) }) { Text("Edit") }
                            TextButton(onClick = { onDuplicate(invoice) }) { Text("Duplicate") }
                            TextButton(onClick = { onRemind(invoice, customerName) }) { Text("Remind") }
                            TextButton(onClick = { onShare(invoice, customerName) }) { Text("Share") }
                            TextButton(onClick = { onPayment(invoice) }) { Text("Payment") }
                            TextButton(onClick = { onHistory(invoice) }) { Text("History") }
                            TextButton(onClick = { onPdf(invoice, customerName) }) { Text("PDF") }
                            TextButton(onClick = { onDelete(invoice) }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                        }
                    }
                }
            }
            if (shown.isEmpty()) Text("No invoices found", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(18.dp))
        }
        RbDock("Invoices", onHome, {}, onCreate, onCustomers, onMore)
    }
}

@Composable
fun RiderDesignMoreScreen(
    onNavigate: (String) -> Unit, onHome: () -> Unit, onInvoices: () -> Unit, onCreate: () -> Unit,
    onCustomers: () -> Unit, onMore: () -> Unit, onExport: () -> Unit, onRestore: () -> Unit,
    nightMode: Boolean, onNightModeChange: (Boolean) -> Unit
) {
    RbRoot {
        RbHeader("More", "Business tools & settings")
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(top = 10.dp)) {
            Text("BUSINESS MANAGEMENT", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            val tiles = listOf(
                Triple("◇", "Inventory", "Inventory"), Triple("♙", "Suppliers", "Suppliers"), Triple("▤", "Purchases", "Purchases"),
                Triple("₹", "Expenses", "Expenses"), Triple("▧", "Quotes", "Quotes"), Triple("⇢", "Challans", "Challans"),
                Triple("✧", "Assistant", "Assistant"), Triple("☁", "Backup", "Backup"), Triple("♙", "Profile", "Profile")
            )
            tiles.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { tile ->
                        RbCard(Modifier.weight(1f).height(101.dp).clickable { onNavigate(tile.third) }) {
                            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                Box(Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(MaterialTheme.colorScheme.primary.copy(alpha = .15f)), contentAlignment = Alignment.Center) {
                                    Text(tile.first, color = MaterialTheme.colorScheme.primary, fontSize = 22.sp)
                                }
                                Text(tile.second, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, modifier = Modifier.padding(top = 7.dp))
                            }
                        }
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
                Spacer(Modifier.height(8.dp))
            }
            Text("APPEARANCE", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp, bottom = 7.dp))
            RbCard(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(if (nightMode) "Platinum Night" else "Day Mode", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Text(if (nightMode) "Dark interface" else "Light interface", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                    }
                    Switch(checked = nightMode, onCheckedChange = onNightModeChange)
                }
            }
            Text("DATA & BACKUP", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp, bottom = 7.dp))
            RbCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(13.dp)) {
                    Text("Keep your business data safe", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Text("Export or restore an offline backup file.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, modifier = Modifier.padding(top = 3.dp))
                    Row(Modifier.fillMaxWidth().padding(top = 9.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onExport, modifier = Modifier.weight(1f), shape = RoundedCornerShape(13.dp)) { Text("Export backup", fontSize = 11.sp) }
                        OutlinedButton(onClick = onRestore, modifier = Modifier.weight(1f), shape = RoundedCornerShape(13.dp)) { Text("Restore backup", fontSize = 11.sp) }
                    }
                }
            }
        }
        RbDock("More", onHome, onInvoices, onCreate, onCustomers, onMore)
    }
}

@Composable
fun RiderDesignAssistantScreen(
    outstanding: String, pendingCount: Int, lowStockCount: Int, messages: List<Pair<Boolean, String>>,
    prompt: String, onPromptChange: (String) -> Unit, onSend: () -> Unit, onQuickQuestion: (String) -> Unit,
    followUps: List<Invoice>, customers: List<Customer>, lowStock: List<Product>,
    onRemind: (Invoice, String) -> Unit, onBack: () -> Unit
) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(horizontal = 16.dp, vertical = 13.dp)) {
        Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack, contentPadding = PaddingValues(horizontal = 4.dp)) { Text("‹", color = MaterialTheme.colorScheme.onSurface, fontSize = 27.sp) }
            Column(Modifier.weight(1f)) {
                Text("RIDER Assistant", color = MaterialTheme.colorScheme.onSurface, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text("●  Offline business assistant", color = Color(0xFF16845B), fontSize = 10.sp)
            }
            Text("OFFLINE", color = Color(0xFF16845B), fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surface).padding(8.dp))
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RbCard(Modifier.weight(1f)) {
                Column(Modifier.padding(11.dp)) {
                    Text("Due", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                    Text(outstanding, color = MaterialTheme.colorScheme.onSurface, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text(pendingCount.toString() + " invoices", color = Color(0xFFB7791F), fontSize = 9.sp)
                }
            }
            RbCard(Modifier.weight(1f)) {
                Column(Modifier.padding(11.dp)) {
                    Text("Stock", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                    Text(lowStockCount.toString(), color = MaterialTheme.colorScheme.onSurface, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("items low", color = MaterialTheme.colorScheme.error, fontSize = 9.sp)
                }
            }
        }
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(top = 12.dp)) {
            if (messages.isEmpty()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) { RbAssistantBubble("Hi! Ask about dues, sales, invoices or stock.", false) }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { RbAssistantBubble("What should I check today?", true) }
            } else {
                messages.forEach { message ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (message.first) Arrangement.End else Arrangement.Start) {
                        RbAssistantBubble(message.second, message.first)
                    }
                }
            }
            Text("QUICK QUESTIONS", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp, bottom = 6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                listOf("Remind", "Stock", "Sales").forEach { label ->
                    Box(Modifier.clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surface).border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)).clickable { onQuickQuestion(label) }.padding(horizontal = 14.dp, vertical = 9.dp)) {
                        Text(label, color = MaterialTheme.colorScheme.primary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Text("PAYMENT FOLLOW-UPS", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 14.dp, bottom = 6.dp))
            followUps.forEach { invoice ->
                val customerName = customers.firstOrNull { it.id == invoice.customerId }?.name ?: "Customer"
                RbCard(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                    Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(customerName, color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Text(invoice.invoiceNumber + " • " + rbMoney((invoice.totalPaise - invoice.paidPaise).coerceAtLeast(0L)), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                        }
                        TextButton(onClick = { onRemind(invoice, customerName) }) { Text("Remind", color = MaterialTheme.colorScheme.primary, fontSize = 11.sp) }
                    }
                }
            }
            if (followUps.isEmpty()) Text("No upcoming payment reminders.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
            Text("STOCK ALERTS", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 9.dp, bottom = 5.dp))
            lowStock.forEach { product -> Text(product.name + ": " + product.stockQuantity + " " + product.unit + " left", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, modifier = Modifier.padding(vertical = 3.dp)) }
            if (lowStock.isEmpty()) Text("No low-stock alerts.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
            Spacer(Modifier.height(10.dp))
        }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(25.dp)).background(MaterialTheme.colorScheme.surface).border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(25.dp)).padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = prompt, onValueChange = onPromptChange, modifier = Modifier.weight(1f), placeholder = { Text("Ask about your business…", fontSize = 12.sp) }, singleLine = true, shape = RoundedCornerShape(22.dp))
            Spacer(Modifier.width(5.dp))
            Button(onClick = onSend, shape = RoundedCornerShape(50), contentPadding = PaddingValues(horizontal = 15.dp, vertical = 13.dp)) { Text("➤", fontSize = 17.sp) }
        }
    }
}

@Composable
private fun RbAssistantBubble(message: String, user: Boolean) {
    Card(Modifier.padding(bottom = 8.dp).widthIn(max = 300.dp),
        shape = if (user) RoundedCornerShape(18.dp, 18.dp, 5.dp, 18.dp) else RoundedCornerShape(18.dp, 18.dp, 18.dp, 5.dp),
        colors = CardDefaults.cardColors(containerColor = if (user) Color(0xFF315FBD) else MaterialTheme.colorScheme.surface),
        border = if (user) null else androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Text(message, color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp, modifier = Modifier.padding(12.dp))
    }
}
