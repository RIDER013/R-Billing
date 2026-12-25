package com.rider.invoxa

import androidx.compose.animation.core.*

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import com.rider.invoxa.data.Customer
import com.rider.invoxa.data.Invoice
import com.rider.invoxa.data.InvoiceWithItems
import com.rider.invoxa.data.Product

private fun rbMoney(paise: Long): String =
    "₹" + String.format(java.util.Locale("en", "IN"), "%,.0f", paise / 100.0)


@Composable
private fun RbAssetIcon(name: String, tint: Color, size: androidx.compose.ui.unit.Dp = 22.dp) {
    val drawable = when (name) {
        "home" -> R.drawable.ic_home
        "invoice" -> R.drawable.ic_invoice
        "new_invoice" -> R.drawable.ic_new_invoice
        "customer" -> R.drawable.ic_customer
        "more" -> R.drawable.ic_more
        "payment" -> R.drawable.ic_payment
        "item" -> R.drawable.ic_item
        "search" -> R.drawable.ic_search
        "alerts" -> R.drawable.ic_alerts
        "assistant" -> R.drawable.ic_assistant
        "backup" -> R.drawable.ic_backup
        "challans" -> R.drawable.ic_challans
        "purchases" -> R.drawable.ic_purchases
        "user" -> R.drawable.ic_user
        "back" -> R.drawable.ic_back
        "less" -> R.drawable.ic_less
        else -> R.drawable.ic_chevron_right
    }
    Image(painter = painterResource(drawable), contentDescription = null,
        colorFilter = ColorFilter.tint(tint), modifier = Modifier.size(size))
}

@Composable
private fun RbRoot(content: @Composable ColumnScope.() -> Unit) {
    val dayMode = MaterialTheme.colorScheme.background.red > 0.5f
    val rootBrush = if (dayMode) Brush.linearGradient(
        listOf(Color(0xFFB9BBBE), Color(0xFFEEEFF0), Color(0xFFC6C8CB), Color(0xFFF4F4F5), Color(0xFFBDBFC2))
    ) else Brush.linearGradient(
        listOf(Color(0xFF050506), Color(0xFF1B1B1F), Color(0xFF08080A), Color(0xFF17171A), Color(0xFF040405))
    )
    Box(Modifier.fillMaxSize().background(rootBrush)) {
        Image(
            painter = painterResource(R.drawable.rb_brushed_grain),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize()
        )
        Image(
            painter = painterResource(if (dayMode) R.drawable.rb_engraving_day else R.drawable.rb_engraving_night),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.align(Alignment.TopCenter).offset(y = (-90).dp).size(520.dp)
        )
        Box(Modifier.fillMaxSize().padding(8.dp).border(
            1.dp, if (dayMode) Color(0x88333338) else Color(0x887F8086), RoundedCornerShape(14.dp)
        ))
        Box(Modifier.fillMaxSize().padding(13.dp).border(
            1.dp, if (dayMode) Color(0x40333338) else Color(0x407F8086), RoundedCornerShape(10.dp)
        ))
        Column(Modifier.fillMaxSize().padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 7.dp), content = content)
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
            RbAssetIcon("user", MaterialTheme.colorScheme.onSurface, 21.dp)
        }
    }
}

@Composable
private fun RbCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val dayMode = MaterialTheme.colorScheme.background.red > 0.5f
    val metallic = if (dayMode) Brush.linearGradient(
        listOf(Color(0xFFFDFDFD), Color(0xFFD8D9DC), Color(0xFFF5F5F6), Color(0xFFC9CACE))
    ) else Brush.linearGradient(
        listOf(Color(0xFF303035), Color(0xFF0C0C0E), Color(0xFF1E1E22), Color(0xFF08080A))
    )
    Card(
        modifier = modifier.shadow(10.dp, RoundedCornerShape(12.dp)).clip(RoundedCornerShape(12.dp)).background(metallic),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = androidx.compose.foundation.BorderStroke(1.dp, if (dayMode) Color(0x88333338) else Color(0x887F8086)),
        content = content
    )
}

@Composable
private fun RbDock(active: String, onHome: () -> Unit, onInvoices: () -> Unit, onCreate: () -> Unit, onCustomers: () -> Unit, onMore: () -> Unit) {
    val dayMode = MaterialTheme.colorScheme.background.red > 0.5f
    val silver = Color(0xFFE8E9EC)
    Surface(
        Modifier.fillMaxWidth().padding(horizontal = 0.dp, vertical = 4.dp),
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF111114),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF77787E)),
        shadowElevation = 14.dp
    ) {
        Row(Modifier.fillMaxWidth().height(70.dp).padding(horizontal = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf(Triple("home", "Home", onHome), Triple("invoice", "Invoices", onInvoices)).forEach { item ->
                Box(Modifier.weight(1f).fillMaxHeight().padding(vertical = 5.dp).clip(RoundedCornerShape(50))
                    .background(if (active == item.second) silver else Color.Transparent)
                    .clickable { item.third() }, contentAlignment = Alignment.Center) {
                    RbAssetIcon(item.first, if (active == item.second) Color(0xFF141416) else Color(0xFFB5B6BB), 23.dp)
                }
            }
            Box(Modifier.weight(1.15f), contentAlignment = Alignment.Center) {
                Box(Modifier.size(58.dp).clip(RoundedCornerShape(50))
                    .background(if (dayMode) Brush.linearGradient(listOf(Color(0xFF3A3A3E), Color(0xFF08080A), Color(0xFF2B2B2F))) else Brush.linearGradient(listOf(Color(0xFFFFFFFF), Color(0xFFB9BBC0), Color(0xFFF4F4F5))))
                    .border(2.dp, Color(0xFFE8E8EA), RoundedCornerShape(50))
                    .clickable(onClick = onCreate), contentAlignment = Alignment.Center) {
                    Text("+", color = if (dayMode) Color.White else Color(0xFF111114), fontSize = 34.sp, fontWeight = FontWeight.Light)
                }
            }
            listOf(Triple("customer", "Customers", onCustomers), Triple("more", "More", onMore)).forEach { item ->
                Box(Modifier.weight(1f).fillMaxHeight().padding(vertical = 5.dp).clip(RoundedCornerShape(50))
                    .background(if (active == item.second) silver else Color.Transparent)
                    .clickable { item.third() }, contentAlignment = Alignment.Center) {
                    RbAssetIcon(item.first, if (active == item.second) Color(0xFF141416) else Color(0xFFB5B6BB), 22.dp)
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
    val dayMode = MaterialTheme.colorScheme.background.red > 0.5f
    val gold = Color(0xFFC9A45C)
    val panelBrush = if (dayMode) Brush.linearGradient(listOf(Color(0xFFF9F9FA), Color(0xFFD0D1D5), Color(0xFFF1F1F2)))
        else Brush.linearGradient(listOf(Color(0xFF29292E), Color(0xFF08080A), Color(0xFF202024)))
    val ink = if (dayMode) Color(0xFF151518) else Color(0xFFF4F4F5)
    RbRoot {
        Spacer(Modifier.weight(1f))
        Column(Modifier.fillMaxWidth().shadow(18.dp, RoundedCornerShape(26.dp))
            .clip(RoundedCornerShape(26.dp)).background(panelBrush)
            .border(1.2.dp, gold.copy(alpha = .8f), RoundedCornerShape(26.dp))
            .padding(horizontal = 23.dp, vertical = 27.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Text("RIDER  •  BUSINESS SUITE", color = gold, fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold, letterSpacing = 2.sp)
            Spacer(Modifier.height(15.dp))
            Box(Modifier.size(91.dp).clip(RoundedCornerShape(27.dp))
                .background(if (dayMode) Brush.linearGradient(listOf(Color(0xFF303035), Color(0xFF08080A)))
                    else Brush.linearGradient(listOf(Color(0xFFFDFDFD), Color(0xFFB9BBC0), Color(0xFFECECEE))))
                .border(1.5.dp, gold, RoundedCornerShape(27.dp)), contentAlignment = Alignment.Center) {
                Text("R", color = if (dayMode) Color.White else Color(0xFF111114),
                    fontSize = 53.sp, fontWeight = FontWeight.Black,
                    fontFamily = MaterialTheme.typography.headlineLarge.fontFamily)
            }
            Spacer(Modifier.height(17.dp))
            Text("R-BILLING", color = ink, fontSize = 28.sp, fontWeight = FontWeight.Black,
                letterSpacing = 3.2.sp, fontFamily = MaterialTheme.typography.headlineLarge.fontFamily)
            Spacer(Modifier.height(6.dp))
            Text("ROYAL BUSINESS MANAGEMENT", color = ink.copy(alpha = .68f),
                fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
            Spacer(Modifier.height(20.dp))
            Divider(color = gold.copy(alpha = .55f))
            Spacer(Modifier.height(19.dp))
            Text("Welcome back", color = ink, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(7.dp))
            Text("Sign in to securely sync your billing data across devices.",
                color = ink.copy(alpha = .72f), fontSize = 11.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            Spacer(Modifier.height(23.dp))
            Button(onClick = onGoogle, enabled = googleEnabled && !busy,
                modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = if (dayMode) Color(0xFF171719) else Color(0xFFE8E8EA))) {
                Text("G", color = if (dayMode) Color.White else Color(0xFF171719),
                    fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.width(12.dp))
                Text("Continue with Google", color = if (dayMode) Color.White else Color(0xFF171719),
                    fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(11.dp))
            OutlinedButton(onClick = onOffline, enabled = !busy,
                modifier = Modifier.fillMaxWidth().height(53.dp), shape = RoundedCornerShape(14.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, gold)) {
                Text("Continue without signing in", color = ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
            if (busy) {
                Spacer(Modifier.height(15.dp))
                CircularProgressIndicator(color = gold)
            }
            if (message.isNotBlank()) {
                Spacer(Modifier.height(14.dp))
                Text(message, color = MaterialTheme.colorScheme.error, fontSize = 11.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
        Spacer(Modifier.weight(1f))
        Text("YOUR BUSINESS. YOUR CONTROL.", modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp,
            fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
    }
}

@Composable
fun RiderRoyalSplashScreen() {
    val transition = rememberInfiniteTransition(label = "royal-splash")
    val pulse by transition.animateFloat(initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(1450), repeatMode = RepeatMode.Reverse),
        label = "royal-splash-pulse")
    val gold = Color(0xFFD5B36A)
    Box(Modifier.fillMaxSize().background(
        Brush.linearGradient(listOf(Color(0xFF030304), Color(0xFF17130C), Color(0xFF050506)))
    ).padding(22.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxSize().border(1.dp, gold.copy(alpha = .55f), RoundedCornerShape(25.dp))
            .padding(12.dp).border(1.dp, gold.copy(alpha = .2f), RoundedCornerShape(19.dp)))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("R I D E R", color = gold.copy(alpha = .8f), fontSize = 10.sp,
                fontWeight = FontWeight.Bold, letterSpacing = 4.sp)
            Spacer(Modifier.height(28.dp))
            Box(Modifier.size((94f + pulse * 5f).dp).clip(RoundedCornerShape(29.dp))
                .background(Brush.linearGradient(listOf(Color(0xFFFFE9A9), Color(0xFF9B7534), Color(0xFFE8D092))))
                .border(1.5.dp, Color(0xFFFFE8A3), RoundedCornerShape(29.dp)),
                contentAlignment = Alignment.Center) {
                Box(Modifier.fillMaxSize().padding(5.dp).clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF24201A), Color(0xFF050506)))),
                    contentAlignment = Alignment.Center) {
                    Text("R", color = gold, fontSize = 61.sp, fontWeight = FontWeight.Black,
                        fontFamily = MaterialTheme.typography.headlineLarge.fontFamily)
                }
            }
            Spacer(Modifier.height(26.dp))
            Text("R-BILLING", color = Color(0xFFF4E6C4), fontSize = 29.sp,
                fontWeight = FontWeight.Black, letterSpacing = 4.sp,
                fontFamily = MaterialTheme.typography.headlineLarge.fontFamily)
            Spacer(Modifier.height(8.dp))
            Text("ROYAL BUSINESS MANAGEMENT", color = gold.copy(alpha = .82f),
                fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Spacer(Modifier.height(35.dp))
            Box(Modifier.width(94.dp).height(1.dp).background(
                Brush.horizontalGradient(listOf(Color.Transparent, gold, Color.Transparent))))
            Spacer(Modifier.height(15.dp))
            Text("YOUR BUSINESS. YOUR CONTROL.", color = Color(0xFFB8B0A0),
                fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.7.sp)
        }
    }
}

@Composable
fun RiderDesignHomeScreen(
    billed: Long, paid: Long, outstanding: Long, overdue: Long,
    invoices: List<Invoice>, invoiceDetails: List<InvoiceWithItems>, customers: List<Customer>, products: List<Product>, lowStockCount: Int,
    onInvoices: () -> Unit, onCreate: () -> Unit, onCustomers: () -> Unit, onMore: () -> Unit,
    onPayment: () -> Unit, onItems: () -> Unit, onInvoiceClick: (Invoice) -> Unit,
    onProfile: () -> Unit = {}
) {
    val due = (outstanding - overdue).coerceAtLeast(0L)
    val total = billed.coerceAtLeast(1L)
    val dayMode = MaterialTheme.colorScheme.background.red > 0.5f
    val medallionBrush = if (dayMode) Brush.linearGradient(listOf(Color(0xFF080809), Color(0xFF303035), Color(0xFF09090A)))
        else Brush.linearGradient(listOf(Color(0xFFFDFDFD), Color(0xFFD8D9DC), Color(0xFFF5F5F6)))
    val medallionInk = if (dayMode) Color(0xFFF1F1F2) else Color(0xFF111114)
    RbRoot {
        Row(Modifier.fillMaxWidth().height(58.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(50))
                    .background(medallionBrush)
                    .border(1.5.dp, Color(0xFFE5E6E8), RoundedCornerShape(50)),
                contentAlignment = Alignment.Center
            ) {
                Text("R", color = medallionInk, fontSize = 23.sp, fontWeight = FontWeight.SemiBold)
            }
            Text(
                "R-BILLING", color = MaterialTheme.colorScheme.onSurface, fontSize = 23.sp,
                fontWeight = FontWeight.Bold, fontFamily = MaterialTheme.typography.headlineSmall.fontFamily, letterSpacing = 2.sp,
                modifier = Modifier.padding(start = 10.dp).weight(1f)
            )
            Box(
                Modifier.size(42.dp).clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(50))
                    .clickable(onClick = onProfile),
                contentAlignment = Alignment.Center
            ) {
                RbAssetIcon("user", MaterialTheme.colorScheme.onSurface, 22.dp)
            }
        }
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
            val cardBrush = if (dayMode) Brush.linearGradient(
                listOf(Color(0xFF3A3A3E), Color(0xFF0C0C0E), Color(0xFF1D1D20), Color(0xFF050506), Color(0xFF2B2B2F))
            ) else Brush.linearGradient(
                listOf(Color(0xFFA9ABB0), Color(0xFFFBFBFC), Color(0xFFB4B6BB), Color(0xFFF1F2F4), Color(0xFF94969C))
            )
            val cardInk = if (dayMode) Color(0xFFF1F1F3) else Color(0xFF111114)
            val sweepProgress by rememberInfiniteTransition(label = "metallic-sweep")
                .animateFloat(
                    initialValue = -0.28f,
                    targetValue = 1.28f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 5000, easing = LinearEasing)
                    ),
                    label = "metallic-sweep-progress"
                )
            Box(
                Modifier.fillMaxWidth().padding(top = 16.dp).height(214.dp)
                    .shadow(18.dp, RoundedCornerShape(16.dp))
                    .clip(RoundedCornerShape(16.dp)).background(cardBrush)
                    .border(1.dp, if (dayMode) Color(0x99FFFFFF) else Color(0xAAFFFFFF), RoundedCornerShape(16.dp)).drawWithContent {
                        drawContent()
                        if (!dayMode) {
                            val sweepX = size.width * sweepProgress
                            val sweepWidth = size.width * 0.22f
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0f),
                                        Color.White.copy(alpha = 0.17f),
                                        Color.White.copy(alpha = 0f)
                                    ),
                                    start = androidx.compose.ui.geometry.Offset(sweepX - sweepWidth, 0f),
                                    end = androidx.compose.ui.geometry.Offset(sweepX + sweepWidth, size.height)
                                ),
                                topLeft = androidx.compose.ui.geometry.Offset(sweepX - sweepWidth, 0f),
                                size = androidx.compose.ui.geometry.Size(sweepWidth * 2f, size.height)
                            )
                        }
                    }
            ) {
                Image(
                    painter = painterResource(R.drawable.rb_brushed_grain),
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.matchParentSize()
                )
                Image(
                    painter = painterResource(if (dayMode) R.drawable.rb_engraving_card_day else R.drawable.rb_engraving_card_night),
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.align(Alignment.TopStart).offset(x = 190.dp, y = (-90).dp).size(340.dp)
                )
                Column(Modifier.fillMaxSize().padding(horizontal = 23.dp, vertical = 18.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("R-BILLING", color = cardInk, fontSize = 17.sp, fontWeight = FontWeight.Black, fontFamily = MaterialTheme.typography.titleLarge.fontFamily, letterSpacing = 3.sp)
                    Spacer(Modifier.weight(1f))
                    Spacer(Modifier.width(1.dp))
                }
                Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(44.dp, 33.dp).clip(RoundedCornerShape(6.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFFF5F5F6), Color(0xFF97989D), Color(0xFFE4E4E6))))
                        .border(1.dp, Color(0xFF77787E), RoundedCornerShape(6.dp)))
                    Spacer(Modifier.weight(1f))
                    Column(horizontalAlignment = Alignment.End) {
                        Text("BILLED", color = cardInk.copy(alpha = .72f), fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = MaterialTheme.typography.labelSmall.fontFamily, letterSpacing = 2.sp)
                        Text(rbMoney(billed), color = cardInk, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                    listOf(Triple(paid, "RECEIVED", Color(0xFF43C293)), Triple(due, "DUE", Color(0xFFE3B25A)), Triple(overdue, "OVERDUE", Color(0xFFE8707F))).forEach { stat ->
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(7.dp).clip(RoundedCornerShape(50)).background(stat.third))
                                Text(rbMoney(stat.first), color = cardInk, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 5.dp))
                            }
                            Text(stat.second, color = cardInk.copy(alpha = .72f), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp, modifier = Modifier.padding(top = 3.dp))
                        }
                    }
                }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 15.dp), horizontalArrangement = Arrangement.SpaceAround) {
                listOf(Triple("new_invoice", "Invoice", onCreate), Triple("payment", "Payment", onPayment), Triple("customer", "Customer", onCustomers), Triple("item", "Item", onItems)).forEach { action ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { action.third() }) {
                        Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surface).border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                            RbAssetIcon(action.first, MaterialTheme.colorScheme.onSurface, 22.dp)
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
                        Row(Modifier.fillMaxWidth().clickable { onInvoiceClick(invoice) }.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.size(40.dp).clip(RoundedCornerShape(50))
                                    .background(medallionBrush)
                                    .border(1.dp, Color(0xFFBFC0C4), RoundedCornerShape(50)),
                                contentAlignment = Alignment.Center
                            ) {
                                val productName = invoiceDetails.firstOrNull { it.invoice.id == invoice.id }?.items?.firstOrNull()?.description.orEmpty()
                                Text(
                                    (customer?.name ?: productName).split(" ").mapNotNull { it.firstOrNull() }.take(2).joinToString("").ifBlank { "•" },
                                    color = medallionInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold
                                )
                            }
                            Column(Modifier.weight(1f).padding(start = 11.dp)) {
                                customer?.let { Text(it.name, color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                                Text(invoiceDetails.firstOrNull { it.invoice.id == invoice.id }?.items?.firstOrNull()?.description.orEmpty(), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, maxLines = 1)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(rbMoney(invoice.totalPaise), color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                val status = invoiceDisplayStatus(invoice)
                                Box(
                                    Modifier.padding(top = 5.dp).size(8.dp).clip(RoundedCornerShape(50))
                                        .background(when (status) {
                                            "PAID" -> Color(0xFF16805A)
                                            "OVERDUE" -> Color(0xFFB32D43)
                                            else -> Color(0xFFA56D0C)
                                        })
                                )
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
fun RiderDesignCustomersScreen(
    customers: List<Customer>,
    onAdd: () -> Unit,
    onEdit: (Customer) -> Unit,
    onHistory: (Customer) -> Unit,
    onDelete: (Customer) -> Unit,
    onHome: () -> Unit,
    onInvoices: () -> Unit,
    onCreate: () -> Unit,
    onMore: () -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    val dayMode = MaterialTheme.colorScheme.background.red > 0.5f
    val shown = customers.filter {
        it.name.contains(query, true) || it.phone.contains(query, true) || it.email.contains(query, true)
    }
    val metalBrush = if (dayMode) Brush.linearGradient(listOf(Color(0xFF343438), Color(0xFF09090B), Color(0xFF29292E)))
        else Brush.linearGradient(listOf(Color(0xFFFDFDFD), Color(0xFFC8C9CD), Color(0xFFF5F5F6)))
    val metalInk = if (dayMode) Color(0xFFF4F4F5) else Color(0xFF17171A)
    val gold = Color(0xFFC9A45C)

    RbRoot {
        Row(Modifier.fillMaxWidth().height(54.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("CUSTOMERS", color = MaterialTheme.colorScheme.onSurface, fontSize = 21.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp,
                    fontFamily = MaterialTheme.typography.headlineSmall.fontFamily)
                Text("RIDER CLIENT DIRECTORY", color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
            }
            Box(Modifier.clip(RoundedCornerShape(12.dp)).background(metalBrush)
                .border(1.dp, gold.copy(alpha = .8f), RoundedCornerShape(12.dp))
                .clickable(onClick = onAdd).padding(horizontal = 15.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center) {
                Text("+  ADD CUSTOMER", color = metalInk, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
        Box(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 12.dp)
            .shadow(12.dp, RoundedCornerShape(17.dp)).clip(RoundedCornerShape(17.dp))
            .background(metalBrush).border(1.dp, gold.copy(alpha = .65f), RoundedCornerShape(17.dp))) {
            Image(painter = painterResource(R.drawable.rb_brushed_grain), contentDescription = null,
                contentScale = ContentScale.FillBounds, modifier = Modifier.matchParentSize().clip(RoundedCornerShape(17.dp)))
            Row(Modifier.fillMaxWidth().padding(horizontal = 17.dp, vertical = 15.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("CUSTOMER VAULT", color = metalInk.copy(alpha = .75f), fontSize = 9.sp,
                        fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp)
                    Text(customers.size.toString().padStart(2, '0'), color = metalInk, fontSize = 34.sp,
                        fontWeight = FontWeight.Black, fontFamily = MaterialTheme.typography.displaySmall.fontFamily)
                    Text("REGISTERED CLIENTS", color = metalInk.copy(alpha = .7f), fontSize = 8.sp,
                        fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
                }
                Box(Modifier.size(54.dp).clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = if (dayMode) .22f else .08f))
                    .border(1.dp, gold.copy(alpha = .7f), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center) {
                    RbAssetIcon("customer", metalInk, 29.dp)
                }
            }
        }
        OutlinedTextField(
            value = query, onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            placeholder = { Text("Search name, phone or email", fontSize = 12.sp) },
            leadingIcon = { RbAssetIcon("search", MaterialTheme.colorScheme.onSurfaceVariant, 19.dp) },
            singleLine = true, shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                focusedBorderColor = gold
            )
        )
        Row(Modifier.fillMaxWidth().padding(bottom = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("CLIENT RECORDS", color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
            Spacer(Modifier.weight(1f))
            Text("${shown.size} MATCHING", color = gold, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(bottom = 8.dp)) {
            items(shown, key = { it.id }) { customer ->
                Box(Modifier.fillMaxWidth().padding(vertical = 5.dp)
                    .shadow(9.dp, RoundedCornerShape(15.dp)).clip(RoundedCornerShape(15.dp))
                    .background(metalBrush).border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(15.dp))) {
                    Image(painter = painterResource(R.drawable.rb_brushed_grain), contentDescription = null,
                        contentScale = ContentScale.FillBounds, modifier = Modifier.matchParentSize().clip(RoundedCornerShape(15.dp)))
                    Column {
                        Row(Modifier.fillMaxWidth().clickable { onEdit(customer) }.padding(horizontal = 13.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(47.dp).clip(RoundedCornerShape(14.dp))
                                .background(if (dayMode) Brush.linearGradient(listOf(Color(0xFFE8E8EA), Color(0xFF8F9095), Color.White))
                                    else Brush.linearGradient(listOf(Color(0xFF39393E), Color(0xFF09090B), Color(0xFF29292E))))
                                .border(1.dp, gold.copy(alpha = .85f), RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center) {
                                Text(customer.name.trim().firstOrNull()?.uppercase() ?: "C",
                                    color = if (dayMode) Color(0xFF17171A) else Color.White,
                                    fontSize = 20.sp, fontWeight = FontWeight.Black)
                            }
                            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                Text(customer.name, color = metalInk, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                if (customer.phone.isNotBlank()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("PHONE  ", color = metalInk.copy(alpha = .62f), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                        Text(customer.phone, color = metalInk, fontSize = 10.sp)
                                    }
                                }
                                if (customer.email.isNotBlank()) Text(customer.email, color = metalInk.copy(alpha = .72f), fontSize = 9.sp, maxLines = 1)
                                if (customer.phone.isBlank() && customer.email.isBlank()) {
                                    Text("CLIENT PROFILE", color = metalInk.copy(alpha = .65f), fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                                }
                            }
                            RbAssetIcon("less", gold, 17.dp)
                        }
                        Divider(color = gold.copy(alpha = .45f))
                        Row(Modifier.fillMaxWidth().padding(horizontal = 5.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { onEdit(customer) }) {
                                Text("EDIT DETAILS", color = metalInk, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                            TextButton(onClick = { onHistory(customer) }) {
                                Text("INVOICE HISTORY", color = metalInk, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                            TextButton(onClick = { onDelete(customer) },
                                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                                Text("DELETE", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            if (shown.isEmpty()) {
                item {
                    Column(Modifier.fillMaxWidth().padding(vertical = 38.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        RbAssetIcon("customer", MaterialTheme.colorScheme.onSurfaceVariant, 40.dp)
                        Spacer(Modifier.height(12.dp))
                        Text(if (query.isBlank()) "Your customer vault is empty" else "No matching customer",
                            color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text(if (query.isBlank()) "Add a client to build your directory." else "Try another name, phone or email.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                        if (query.isBlank()) TextButton(onClick = onAdd) { Text("ADD FIRST CUSTOMER") }
                    }
                }
            }
        }
        RbDock("Customers", onHome, onInvoices, onCreate, {}, onMore)
    }
}

@Composable
fun RiderDesignInvoicesScreen(
    invoices: List<Invoice>, invoiceDetails: List<InvoiceWithItems>, customers: List<Customer>, customerFilterId: Long?, query: String, onQueryChange: (String) -> Unit,
    onEdit: (Invoice) -> Unit, onDuplicate: (Invoice) -> Unit, onRemind: (Invoice, String) -> Unit,
    onShare: (Invoice, String) -> Unit, onPayment: (Invoice) -> Unit, onHistory: (Invoice) -> Unit,
    onPdf: (Invoice, String) -> Unit, onDelete: (Invoice) -> Unit, onCreate: () -> Unit,
    onHome: () -> Unit, onCustomers: () -> Unit, onMore: () -> Unit
) {
    var filter by rememberSaveable { mutableStateOf("All") }
    var searchVisible by rememberSaveable { mutableStateOf(false) }
    val dayMode = MaterialTheme.colorScheme.background.red > 0.5f
    val medallionBrush = if (dayMode) Brush.linearGradient(listOf(Color(0xFF080809), Color(0xFF303035), Color(0xFF09090A)))
        else Brush.linearGradient(listOf(Color(0xFFFDFDFD), Color(0xFFD8D9DC), Color(0xFFF5F5F6)))
    val medallionInk = if (dayMode) Color(0xFFF1F1F2) else Color(0xFF111114)
    val shown = invoices.filter { invoice ->
        val name = customers.firstOrNull { it.id == invoice.customerId }?.name.orEmpty()
        (customerFilterId == null || invoice.customerId == customerFilterId) &&
            (invoice.invoiceNumber.contains(query, true) || name.contains(query, true))
    }.filter { invoice ->
        when (filter) { "Paid" -> invoiceDisplayStatus(invoice) == "PAID"; "Due" -> invoiceDisplayStatus(invoice) != "PAID"; else -> true }
    }
    RbRoot {
        Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("INVOICES", color = MaterialTheme.colorScheme.onSurface, fontSize = 21.sp, fontWeight = FontWeight.Bold, fontFamily = MaterialTheme.typography.headlineSmall.fontFamily, modifier = Modifier.weight(1f))
            Box(
                Modifier.size(40.dp).clip(RoundedCornerShape(50))
                    .background(if (dayMode) Brush.linearGradient(listOf(Color(0xFFFDFDFD), Color(0xFFD8D9DC), Color(0xFFF5F5F6)))
                        else Brush.linearGradient(listOf(Color(0xFF303035), Color(0xFF0C0C0E), Color(0xFF1E1E22))))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(50))
                    .clickable { searchVisible = !searchVisible },
                contentAlignment = Alignment.Center
            ) {
                RbAssetIcon("search", if (dayMode) Color(0xFF111114) else Color(0xFFF1F1F3), 21.dp)
            }
        }
        if (searchVisible) OutlinedTextField(value = query, onValueChange = onQueryChange, modifier = Modifier.fillMaxWidth().padding(top = 6.dp), placeholder = { Text("Search invoice or customer") }, singleLine = true, shape = RoundedCornerShape(13.dp))
        Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("All", "Due", "Paid").forEach { value ->
                val selected = filter == value
                val selectedBrush = if (dayMode) Brush.linearGradient(listOf(Color(0xFF38383C), Color(0xFF080809), Color(0xFF252529)))
                    else Brush.linearGradient(listOf(Color(0xFFFDFDFD), Color(0xFFD8D9DC), Color(0xFFF5F5F6)))
                val idleBrush = if (dayMode) Brush.linearGradient(listOf(Color(0xFFFDFDFD), Color(0xFFD8D9DC), Color(0xFFF5F5F6)))
                    else Brush.linearGradient(listOf(Color(0xFF303035), Color(0xFF111114)))
                Box(
                    Modifier.clip(RoundedCornerShape(12.dp))
                        .background(if (selected) selectedBrush else idleBrush)
                        .border(1.dp, if (selected) Color(0xFFE5E6E8) else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                        .clickable { filter = value }
                        .padding(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    Text(value, color = if (selected && dayMode) Color.White else MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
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
                            Box(
                                Modifier.size(44.dp).clip(RoundedCornerShape(50))
                                    .background(medallionBrush)
                                    .border(1.dp, Color(0xFFBFC0C4), RoundedCornerShape(50)),
                                contentAlignment = Alignment.Center
                            ) {
                                val productName = invoiceDetails.firstOrNull { it.invoice.id == invoice.id }?.items?.firstOrNull()?.description.orEmpty()
                                Text(
                                    (customers.firstOrNull { it.id == invoice.customerId }?.name ?: productName).split(" ").mapNotNull { it.firstOrNull() }.take(2).joinToString("").ifBlank { "•" },
                                    color = medallionInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold
                                )
                            }
                            Column(Modifier.weight(1f).padding(start = 11.dp)) {
                                customers.firstOrNull { it.id == invoice.customerId }?.let { Text(it.name, color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                                Text(invoiceDetails.firstOrNull { it.invoice.id == invoice.id }?.items?.firstOrNull()?.description.orEmpty(), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, maxLines = 1)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(rbMoney(invoice.totalPaise), color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Box(
                                    Modifier.padding(top = 5.dp).size(8.dp).clip(RoundedCornerShape(50))
                                        .background(when (status) {
                                            "PAID" -> Color(0xFF16805A)
                                            "OVERDUE" -> Color(0xFFB32D43)
                                            else -> Color(0xFFA56D0C)
                                        })
                                )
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
            Text("MORE", color = MaterialTheme.colorScheme.onSurface, fontSize = 21.sp, fontWeight = FontWeight.Bold, fontFamily = MaterialTheme.typography.headlineSmall.fontFamily, modifier = Modifier.weight(1f))
            TextButton(onClick = { onNightModeChange(!nightMode) }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
                Text(if (nightMode) "Day Mode" else "Night Mode", color = MaterialTheme.colorScheme.primary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
            val tiles = listOf(
                Triple("item", "Stock", "Inventory"), Triple("customer", "Suppliers", "Suppliers"), Triple("purchases", "Purchases", "Purchases"),
                Triple("payment", "Expenses", "Expenses"), Triple("invoice", "Quotes", "Quotes"), Triple("challans", "Challans", "Challans"),
                Triple("assistant", "Assistant", "Assistant"), Triple("backup", "Backup", "Backup"), Triple("user", "Profile", "Profile")
            )
            tiles.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { tile ->
                        Column(
                            Modifier.weight(1f).height(104.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.Transparent)
                                .border(1.2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                                .clickable { onNavigate(tile.third) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            RbAssetIcon(tile.first, MaterialTheme.colorScheme.onSurface, 24.dp)
                            Text(
                                tile.second, color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold, fontSize = 13.sp,
                                modifier = Modifier.padding(top = 10.dp)
                            )
                        }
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
    val dayMode = MaterialTheme.colorScheme.background.red > 0.5f
    RbRoot {
        Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(36.dp).clip(RoundedCornerShape(50))
                    .background(if (dayMode) Brush.linearGradient(listOf(Color(0xFFFDFDFD), Color(0xFFD8D9DC), Color(0xFFF5F5F6)))
                        else Brush.linearGradient(listOf(Color(0xFF303035), Color(0xFF0C0C0E), Color(0xFF1E1E22))))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(50))
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                RbAssetIcon("back", if (dayMode) Color(0xFF111114) else Color(0xFFF1F1F3), 20.dp)
            }
            Column(Modifier.weight(1f).padding(start = 5.dp)) {
                Text("ASSISTANT", color = MaterialTheme.colorScheme.onSurface, fontSize = 20.sp, fontWeight = FontWeight.Bold, fontFamily = MaterialTheme.typography.headlineSmall.fontFamily)
            }
            Text("●  Offline", color = Color(0xFF21A978), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
        }
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(top = 8.dp, bottom = 12.dp)) {
            if (messages.isEmpty()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { RbAssistantBubble("Due?", true) }
                Card(
                    Modifier.fillMaxWidth(.82f).padding(bottom = 10.dp),
                    shape = RoundedCornerShape(18.dp, 18.dp, 18.dp, 6.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(Modifier.fillMaxWidth().padding(14.dp)) {
                        Text(outstanding, color = MaterialTheme.colorScheme.onSurface, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                        Text("$pendingCount invoices pending", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                        Box(Modifier.fillMaxWidth().padding(top = 10.dp).height(6.dp).clip(RoundedCornerShape(5.dp)).background(MaterialTheme.colorScheme.outlineVariant)) {
                            Box(Modifier.fillMaxWidth(.28f).fillMaxHeight().clip(RoundedCornerShape(5.dp)).background(Color(0xFFE3B25A)))
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { RbAssistantBubble("Stock?", true) }
                Card(
                    Modifier.fillMaxWidth(.82f),
                    shape = RoundedCornerShape(18.dp, 18.dp, 18.dp, 6.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).clip(RoundedCornerShape(50)).background(Color(0xFFE3B25A)))
                        Text("$lowStockCount items low", color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, modifier = Modifier.padding(start = 8.dp))
                    }
                }
            } else {
                messages.forEach { message ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (message.first) Arrangement.End else Arrangement.Start) {
                        RbAssistantBubble(message.second, message.first)
                    }
                }
            }
            Text("QUICK QUESTIONS", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 15.dp, bottom = 8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Remind", "Stock", "Sales").forEach { label ->
                    Box(Modifier.clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surface).border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)).clickable { onQuickQuestion(label) }.padding(horizontal = 16.dp, vertical = 10.dp)) {
                        Text(label, color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(MaterialTheme.colorScheme.surface).border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(30.dp)).padding(start = 16.dp, end = 7.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = prompt, onValueChange = onPromptChange, modifier = Modifier.weight(1f), placeholder = { Text("Ask…", fontSize = 13.sp) }, singleLine = true, shape = RoundedCornerShape(24.dp))
            Spacer(Modifier.width(7.dp))
            Button(onClick = onSend, shape = RoundedCornerShape(50), contentPadding = PaddingValues(horizontal = 15.dp, vertical = 12.dp)) { Text("➤", fontSize = 17.sp) }
        }
    }
}

@Composable
private fun RbAssistantBubble(message: String, user: Boolean) {
    val dayMode = MaterialTheme.colorScheme.background.red > 0.5f
    val userBrush = if (dayMode) {
        Brush.linearGradient(listOf(Color(0xFF303035), Color(0xFF080809), Color(0xFF242428)))
    } else {
        Brush.linearGradient(listOf(Color(0xFFFDFDFD), Color(0xFFD8D9DC), Color(0xFFF5F5F6)))
    }
    Card(
        Modifier.padding(bottom = 8.dp).widthIn(max = 300.dp)
            .then(if (user) Modifier.background(userBrush, RoundedCornerShape(18.dp, 18.dp, 5.dp, 18.dp)) else Modifier),
        shape = if (user) RoundedCornerShape(18.dp, 18.dp, 5.dp, 18.dp) else RoundedCornerShape(18.dp, 18.dp, 18.dp, 5.dp),
        colors = CardDefaults.cardColors(containerColor = if (user) Color.Transparent else MaterialTheme.colorScheme.surface),
        border = if (user) androidx.compose.foundation.BorderStroke(1.dp, if (dayMode) Color(0xFF4A4A50) else Color(0xFFE5E6E8))
            else androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Text(
            message,
            color = if (user && dayMode) Color.White else MaterialTheme.colorScheme.onSurface,
            fontSize = 13.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        )
    }
}
