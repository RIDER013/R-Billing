package com.rider.invoxa

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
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

private val RB_BG = Color(0xFF080F22)
private val RB_CARD = Color(0xFF121E3B)
private val RB_BORDER = Color(0xFF1B2A4C)
private val RB_MUTED = Color(0xFFA5B4D0)
private val RB_BLUE = Color(0xFF258BFF)
private val RB_PURPLE = Color(0xFF9B5CFF)
private val RB_GREEN = Color(0xFF21D995)
private val RB_AMBER = Color(0xFFF5B942)
private val RB_RED = Color(0xFFFF647C)

private fun rbMoney(paise: Long): String = "₹" + String.format(java.util.Locale("en", "IN"), "%,.0f", paise / 100.0)

@Composable
private fun RbDesignRoot(content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize().background(RB_BG)) {
        Box(Modifier.fillMaxWidth().height(220.dp).background(Brush.radialGradient(listOf(Color(0x44258BFF), Color.Transparent))))
        Column(Modifier.fillMaxSize().padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 8.dp), content = content)
    }
}

@Composable
private fun RbDesignTitle(title: String) {
    Row(Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(title, color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
        if (title == "R-Billing") Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFF172544)), contentAlignment = Alignment.Center) { Text("♧", color = Color.White, fontSize = 22.sp) }
    }
}

@Composable
private fun RbDesignCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(modifier, shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = RB_CARD), border = androidx.compose.foundation.BorderStroke(1.dp, RB_BORDER), content = content)
}

@Composable
private fun RbDesignDock(active: String, onHome: () -> Unit, onInvoices: () -> Unit, onCreate: () -> Unit, onCustomers: () -> Unit, onMore: () -> Unit) {
    Surface(Modifier.fillMaxWidth().padding(vertical = 4.dp), shape = RoundedCornerShape(24.dp), color = RB_CARD, border = androidx.compose.foundation.BorderStroke(1.dp, RB_BORDER), shadowElevation = 10.dp) {
        Row(Modifier.fillMaxWidth().height(68.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly) {
            listOf(Triple("⌂", "Home", onHome), Triple("▤", "Invoices", onInvoices)).forEach { item ->
                Column(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(16.dp)).clickable { item.third() }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) { Text(item.first, color = if (active == item.second) Color.White else RB_MUTED, fontSize = 22.sp) }
            }
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Box(Modifier.size(56.dp).clip(RoundedCornerShape(20.dp)).background(Brush.linearGradient(listOf(RB_BLUE, RB_PURPLE))).clickable(onClick = onCreate), contentAlignment = Alignment.Center) { Text("+", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Light) }
            }
            listOf(Triple("♙", "Customers", onCustomers), Triple("▦", "More", onMore)).forEach { item ->
                Column(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(16.dp)).clickable { item.third() }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) { Text(item.first, color = if (active == item.second) Color.White else RB_MUTED, fontSize = 22.sp) }
            }
        }
    }
}

@Composable
fun RiderDesignHomeScreen(
    billed: Long, paid: Long, outstanding: Long, overdue: Long,
    invoices: List<Invoice>, customers: List<Customer>, products: List<Product>, lowStockCount: Int,
    onInvoices: () -> Unit, onCreate: () -> Unit, onCustomers: () -> Unit, onMore: () -> Unit,
    onPayment: () -> Unit, onItems: () -> Unit, onInvoiceClick: (Invoice) -> Unit
) {
    val due = (outstanding - overdue).coerceAtLeast(0L)
    RbDesignRoot {
        RbDesignTitle("R-Billing")
        Column(Modifier.weight(1f).fillMaxWidth().padding(top = 10.dp).verticalScroll(rememberScrollState())) {
            RbDesignCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Box(Modifier.size(176.dp).align(Alignment.CenterHorizontally), contentAlignment = Alignment.Center) {
                        Canvas(Modifier.fillMaxSize()) {
                            val stroke = 16.dp.toPx()
                            drawArc(RB_BORDER, -90f, 360f, false, style = Stroke(stroke, cap = StrokeCap.Round))
                            val total = billed.coerceAtLeast(1L).toFloat()
                            val receivedSweep = (paid.toFloat() / total * 360f).coerceIn(0f, 360f)
                            val dueSweep = (due.toFloat() / total * 360f).coerceIn(0f, 360f - receivedSweep)
                            val overdueSweep = (overdue.toFloat() / total * 360f).coerceIn(0f, 360f - receivedSweep - dueSweep)
                            drawArc(RB_GREEN, -90f, receivedSweep, false, style = Stroke(stroke, cap = StrokeCap.Round))
                            drawArc(RB_AMBER, -90f + receivedSweep, dueSweep, false, style = Stroke(stroke, cap = StrokeCap.Round))
                            drawArc(RB_RED, -90f + receivedSweep + dueSweep, overdueSweep, false, style = Stroke(stroke, cap = StrokeCap.Round))
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Billed", color = RB_MUTED, fontSize = 12.sp)
                            Text(rbMoney(billed), color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                        listOf(Triple(paid, "Received", RB_GREEN), Triple(due, "Due", RB_AMBER), Triple(overdue, "Overdue", RB_RED)).forEach { stat ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(7.dp).clip(RoundedCornerShape(50)).background(stat.third))
                                    Spacer(Modifier.width(5.dp))
                                    Text(rbMoney(stat.first), color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                }
                                Text(stat.second, color = RB_MUTED, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                listOf(Triple("▤", "Invoice", onCreate), Triple("▣", "Payment", onPayment), Triple("♙", "Customer", onCustomers), Triple("◇", "Item", onItems)).forEach { action ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable(onClick = action.third)) {
                        Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFF172544)), contentAlignment = Alignment.Center) { Text(action.first, color = Color.White, fontSize = 22.sp) }
                        Text(action.second, color = RB_MUTED, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            RbDesignCard(Modifier.fillMaxWidth()) {
                Column {
                    invoices.take(6).forEachIndexed { index, invoice ->
                        val customer = customers.firstOrNull { it.id == invoice.customerId }
                        val status = invoiceDisplayStatus(invoice)
                        val dot = when (status) { "PAID" -> RB_GREEN; "OVERDUE" -> RB_RED; else -> RB_AMBER }
                        Row(Modifier.fillMaxWidth().clickable { onInvoiceClick(invoice) }.padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(RB_BORDER), contentAlignment = Alignment.Center) { Text(customer?.name?.take(2)?.uppercase() ?: "WC", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp) }
                            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                Text(customer?.name ?: "Walk-in customer", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                Text(invoice.invoiceNumber, color = RB_MUTED, fontSize = 11.sp)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(rbMoney(invoice.totalPaise), color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Box(Modifier.padding(top = 5.dp).size(8.dp).clip(RoundedCornerShape(50)).background(dot))
                            }
                        }
                        if (index != invoices.take(6).lastIndex) Box(Modifier.fillMaxWidth().height(1.dp).background(RB_BORDER))
                    }
                    if (invoices.isEmpty()) Text("No invoices yet", color = RB_MUTED, modifier = Modifier.padding(18.dp))
                }
            }
            Text("Customers  ${customers.size}   •   Products  ${products.size}   •   Low stock  $lowStockCount", color = RB_MUTED, fontSize = 11.sp, modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
        }
        RbDesignDock("Home", onHome = {}, onInvoices = onInvoices, onCreate = onCreate, onCustomers = onCustomers, onMore = onMore)
    }
}

@Composable
fun RiderDesignMoreScreen(
    onNavigate: (String) -> Unit, onHome: () -> Unit, onInvoices: () -> Unit, onCreate: () -> Unit,
    onCustomers: () -> Unit, onMore: () -> Unit, onExport: () -> Unit, onRestore: () -> Unit
) {
    RbDesignRoot {
        RbDesignTitle("More")
        Column(Modifier.weight(1f).fillMaxWidth().padding(top = 10.dp)) {
            val tiles = listOf(
                Triple("◇", "Stock", "Inventory"), Triple("♙", "Suppliers", "Suppliers"),
                Triple("▤", "Purchases", "Purchases"), Triple("₹", "Expenses", "Expenses"),
                Triple("▧", "Quotes", "Quotes"), Triple("⇢", "Challans", "Challans"),
                Triple("✧", "Assistant", "Assistant"), Triple("☁", "Backup", "Backup"),
                Triple("♙", "Profile", "Profile")
            )
            Column(Modifier.weight(1f)) {
                tiles.chunked(3).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { tile ->
                            RbDesignCard(Modifier.weight(1f).height(104.dp).clickable { onNavigate(tile.third) }) {
                                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                    Text(tile.first, color = RB_BLUE, fontSize = 25.sp)
                                    Spacer(Modifier.height(9.dp))
                                    Text(tile.second, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                }
                            }
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                    Spacer(Modifier.height(10.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                    OutlinedButton(onClick = onExport, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) { Text("Export backup") }
                    OutlinedButton(onClick = onRestore, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) { Text("Restore backup") }
                }
            }
        }
        RbDesignDock("More", onHome, onInvoices, onCreate, onCustomers, onMore)
    }
}
