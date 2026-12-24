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

private fun rbMoney(paise: Long): String =
    "₹" + String.format(java.util.Locale("en", "IN"), "%,.0f", paise / 100.0)

@Composable
private fun RbRoot(content: @Composable ColumnScope.() -> Unit) {
    val platinum = MaterialTheme.colorScheme.background.red > 0.5f
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        if (platinum) {
            Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFFB9BBBE), Color(0xFFEEEFF0), Color(0xFFC6C8CB), Color(0xFFF4F4F5)))))
        } else {
            Box(Modifier.fillMaxWidth().height(220.dp).background(Brush.radialGradient(listOf(Color(0x44258BFF), Color.Transparent))))
        }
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
                    Text(item.second, color = if (active == item.second) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp)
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
    val total = billed.coerceAtLeast(1L)
    RbRoot {
        Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary))), contentAlignment = Alignment.Center) {
                Text("R", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Black)
            }
            Text("R-Billing", color = MaterialTheme.colorScheme.onSurface, fontSize = 21.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 10.dp).weight(1f))
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(MaterialTheme.colorScheme.surface).border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(13.dp)).clickable(onClick = onProfile), contentAlignment = Alignment.Center) {
                Text("♙", color = MaterialTheme.colorScheme.onSurface, fontSize = 21.sp)
            }
        }
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
            RbCard(Modifier.fillMaxWidth().padding(top = 16.dp)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(176.dp), contentAlignment = Alignment.Center) {
                        Canvas(Modifier.fillMaxSize()) {
                            val sw = 13.dp.toPx()
                            val arcSize = androidx.compose.ui.geometry.Size(size.width - sw, size.height - sw)
                            val topLeft = androidx.compose.ui.geometry.Offset(sw / 2f, sw / 2f)
                            drawArc(MaterialTheme.colorScheme.outlineVariant, -90f, 360f, false, topLeft, arcSize, style = Stroke(sw, cap = StrokeCap.Round))
                            var angle = -90f
                            val segments = listOf(
                                paid.toFloat() / total.toFloat() to Color(0xFF21D995),
                                due.toFloat() / total.toFloat() to Color(0xFFF5B942),
                                overdue.toFloat() / total.toFloat() to Color(0xFFFF647C)
                            )
                            segments.forEach { (fraction, color) ->
                                val sweep = (fraction.coerceIn(0f, 1f) * 360f).coerceAtMost(360f - (angle + 90f).coerceAtLeast(0f))
                                if (sweep > 0f) drawArc(color, angle, sweep, false, topLeft, arcSize, style = Stroke(sw, cap = StrokeCap.Round))
                                angle += sweep
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Billed", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                            Text(rbMoney(billed), color = MaterialTheme.colorScheme.onSurface, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.SpaceAround) {
                        listOf(Triple(paid, "Received", Color(0xFF21D995)), Triple(due, "Due", Color(0xFFF5B942)), Triple(overdue, "Overdue", Color(0xFFFF647C))).forEach { item ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(rbMoney(item.first), color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(7.dp).clip(RoundedCornerShape(50)).background(item.third))
                                    Text(item.second, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, modifier = Modifier.padding(start = 4.dp))
                                }
                            }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 15.dp), horizontalArrangement = Arrangement.SpaceAround) {
                listOf(Triple("▤", "Invoice", onCreate), Triple("₹", "Payment", onPayment), Triple("♙", "Customer", onCustomers), Triple("◇", "Item", onItems)).forEach { action ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { action.third() }) {
                        Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surface).border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                            Text(action.first, color = MaterialTheme.colorScheme.onSurface, fontSize = 22.sp)
                        }
                        Text(action.second, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, modifier = Modifier.padding(top = 6.dp))
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Recent Invoices", color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onInvoices, contentPadding = PaddingValues(0.dp)) { Text("See all →", fontSize = 11.sp) }
            }
            RbCard(Modifier.fillMaxWidth()) {
                Column {
                    invoices.take(3).forEachIndexed { index, invoice ->
                        val customer = customers.firstOrNull { it.id == invoice.customerId }
                        Row(Modifier.fillMaxWidth().clickable { onInvoiceClick(invoice) }.padding(horizontal = 13.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
                                Text(customer?.name?.split(" ")?.mapNotNull { it.firstOrNull() }?.take(2)?.joinToString("") ?: "WC", color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            Column(Modifier.weight(1f).padding(start = 11.dp)) {
                                Text(customer?.name ?: "Walk-in customer", color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Text(invoice.invoiceNumber, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(rbMoney(invoice.totalPaise), color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                val status = invoiceDisplayStatus(invoice)
                                Text(status, color = when (status) { "PAID" -> Color(0xFF21B981); "OVERDUE" -> MaterialTheme.colorScheme.error; else -> Color(0xFFC28A25) }, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        if (index < invoices.take(3).lastIndex) Divider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    if (invoices.isEmpty()) Text("No invoices yet", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(16.dp))
                }
            }
            Text("RIDER Smart Assistant  •  $lowStockCount low-stock alerts", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, modifier = Modifier.padding(top = 10.dp, bottom = 8.dp))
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
    var filter by rememberSaveable { mutableStateOf("All") }
    var searchVisible by rememberSaveable { mutableStateOf(false) }
    val shown = invoices.filter { invoice ->
        val name = customers.firstOrNull { it.id == invoice.customerId }?.name.orEmpty()
        (customerFilterId == null || invoice.customerId == customerFilterId) &&
            (invoice.invoiceNumber.contains(query, true) || name.contains(query, true))
    }.filter { invoice ->
        when (filter) { "Paid" -> invoiceDisplayStatus(invoice) == "PAID"; "Due" -> invoiceDisplayStatus(invoice) != "PAID"; else -> true }
    }
    RbRoot {
        Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Invoices", color = MaterialTheme.colorScheme.onSurface, fontSize = 21.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            TextButton(onClick = { searchVisible = !searchVisible }, contentPadding = PaddingValues(6.dp)) { Text("⌕", fontSize = 25.sp, color = MaterialTheme.colorScheme.onSurface) }
        }
        if (searchVisible) OutlinedTextField(value = query, onValueChange = onQueryChange, modifier = Modifier.fillMaxWidth().padding(top = 6.dp), placeholder = { Text("Search invoice or customer") }, singleLine = true, shape = RoundedCornerShape(13.dp))
        Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("All", "Due", "Paid").forEach { value ->
                val selected = filter == value
                Box(Modifier.clip(RoundedCornerShape(12.dp)).background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface).border(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)).clickable { filter = value }.padding(horizontal = 17.dp, vertical = 9.dp)) {
                    Text(value, color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
            RbCard(Modifier.fillMaxWidth()) {
                Column {
                    shown.forEachIndexed { index, invoice ->
                        val customerName = customers.firstOrNull { it.id == invoice.customerId }?.name ?: "Walk-in customer"
                        val status = invoiceDisplayStatus(invoice)
                        var menuExpanded by remember(invoice.id) { mutableStateOf(false) }
                        Row(Modifier.fillMaxWidth().clickable { onHistory(invoice) }.padding(horizontal = 13.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
                                Text(customerName.split(" ").mapNotNull { it.firstOrNull() }.take(2).joinToString(""), color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            Column(Modifier.weight(1f).padding(start = 11.dp)) {
                                Text(customerName, color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Text(invoice.invoiceNumber, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(rbMoney(invoice.totalPaise), color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Text(status, color = when (status) { "PAID" -> Color(0xFF21B981); "OVERDUE" -> MaterialTheme.colorScheme.error; else -> Color(0xFFC28A25) }, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                            Box {
                                TextButton(onClick = { menuExpanded = true }, contentPadding = PaddingValues(start = 7.dp, end = 0.dp)) { Text("⋮", color = MaterialTheme.colorScheme.onSurface, fontSize = 20.sp) }
                                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                                    DropdownMenuItem(text = { Text("Edit") }, onClick = { menuExpanded = false; onEdit(invoice) })
                                    DropdownMenuItem(text = { Text("Duplicate") }, onClick = { menuExpanded = false; onDuplicate(invoice) })
                                    DropdownMenuItem(text = { Text("Remind") }, onClick = { menuExpanded = false; onRemind(invoice, customerName) })
                                    DropdownMenuItem(text = { Text("Share") }, onClick = { menuExpanded = false; onShare(invoice, customerName) })
                                    DropdownMenuItem(text = { Text("Payment") }, onClick = { menuExpanded = false; onPayment(invoice) })
                                    DropdownMenuItem(text = { Text("PDF") }, onClick = { menuExpanded = false; onPdf(invoice, customerName) })
                                    DropdownMenuItem(text = { Text("Delete", color = MaterialTheme.colorScheme.error) }, onClick = { menuExpanded = false; onDelete(invoice) })
                                }
                            }
                        }
                        if (index < shown.lastIndex) Divider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    if (shown.isEmpty()) Text("No invoices found", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(18.dp))
                }
            }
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
        Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("More", color = MaterialTheme.colorScheme.onSurface, fontSize = 21.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            TextButton(onClick = { onNightModeChange(!nightMode) }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
                Text(if (nightMode) "Platinum" else "Day Mode", color = MaterialTheme.colorScheme.primary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
            val tiles = listOf(
                Triple("◇", "Stock", "Inventory"), Triple("♙", "Suppliers", "Suppliers"), Triple("▤", "Purchases", "Purchases"),
                Triple("₹", "Expenses", "Expenses"), Triple("▧", "Quotes", "Quotes"), Triple("⇢", "Challans", "Challans"),
                Triple("✧", "Assistant", "Assistant"), Triple("☁", "Backup", "Backup"), Triple("♙", "Profile", "Profile")
            )
            tiles.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { tile ->
                        RbCard(Modifier.weight(1f).height(104.dp).clickable { onNavigate(tile.third) }) {
                            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
                                    Text(tile.first, color = MaterialTheme.colorScheme.primary, fontSize = 22.sp)
                                }
                                Text(tile.second, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, modifier = Modifier.padding(top = 9.dp))
                            }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onExport, modifier = Modifier.weight(1f), shape = RoundedCornerShape(13.dp)) { Text("Export backup", fontSize = 11.sp) }
                OutlinedButton(onClick = onRestore, modifier = Modifier.weight(1f), shape = RoundedCornerShape(13.dp)) { Text("Restore backup", fontSize = 11.sp) }
            }
            Text(if (nightMode) "Platinum Night • Metallic finish" else "Day Mode • Deep navy finish", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, modifier = Modifier.padding(top = 10.dp, bottom = 8.dp))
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
