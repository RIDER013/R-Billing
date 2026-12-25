package com.rider.invoxa

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.room.withTransaction
import com.rider.invoxa.data.*
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.tasks.await
import com.razorpay.Checkout
import com.razorpay.PaymentData
import com.razorpay.PaymentResultWithDataListener
import java.net.HttpURLConnection
import java.net.URL
import java.io.OutputStreamWriter
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class Screen { WELCOME, HOME, MORE, CUSTOMERS, CUSTOMER_FORM, INVOICES, INVOICE_FORM, BUSINESS, INVENTORY, PRODUCT_FORM, ASSISTANT, OPERATIONS, CLOUD }
private data class DraftItem(val description: String = "", val quantity: String = "1", val price: String = "", val productId: Long? = null)

class MainActivity : ComponentActivity(), PaymentResultWithDataListener {
    private var pendingRazorpayInvoiceId: Long? = null
    private var pendingRazorpayAmountPaise: Long = 0L

    fun beginRazorpayPayment(invoiceId: Long, amountPaise: Long, customerName: String = "", customerEmail: String = "", customerPhone: String = "") {
        lifecycleScope.launch {
            try {
                require(amountPaise >= 100L) { "Minimum online payment is ₹1.00" }
                val user = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
                    ?: error("Sign in to your Firebase account before collecting online payments.")
                val token = user.getIdToken(false).await().token ?: error("Could not get Firebase login token")
                val order = postRazorpayApi("/razorpay/orders", token,
                    JSONObject().put("amountPaise", amountPaise).put("invoiceId", invoiceId.toString()))
                val orderId = order.getString("orderId")
                val keyId = order.getString("keyId")
                require(order.getLong("amount") == amountPaise && order.optString("currency") == "INR") {
                    "Payment server returned an order with a different amount or currency."
                }
                pendingRazorpayInvoiceId = invoiceId
                pendingRazorpayAmountPaise = amountPaise
                val options = JSONObject()
                    .put("key", keyId)
                    .put("order_id", orderId)
                    .put("amount", order.getLong("amount").toString())
                    .put("currency", order.optString("currency", "INR"))
                    .put("name", "R-Billing")
                    .put("description", "Invoice payment #$invoiceId")
                val prefill = JSONObject()
                if (customerName.isNotBlank()) prefill.put("name", customerName)
                if (customerEmail.isNotBlank()) prefill.put("email", customerEmail)
                if (customerPhone.isNotBlank()) prefill.put("contact", customerPhone)
                options.put("prefill", prefill)
                Checkout().open(this@MainActivity, options)
            } catch (error: Exception) {
                pendingRazorpayInvoiceId = null
                pendingRazorpayAmountPaise = 0L
                android.widget.Toast.makeText(this@MainActivity,
                    "Online payment could not start: ${error.localizedMessage}", android.widget.Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onPaymentSuccess(paymentId: String?, paymentData: PaymentData?) {
        val invoiceId = pendingRazorpayInvoiceId
        val amount = pendingRazorpayAmountPaise
        val data = paymentData?.data
        val orderId = data?.optString("razorpay_order_id").orEmpty()
        val signature = data?.optString("razorpay_signature").orEmpty()
        pendingRazorpayInvoiceId = null
        pendingRazorpayAmountPaise = 0L
        lifecycleScope.launch {
            try {
                require(paymentId.orEmpty().isNotBlank() && orderId.isNotBlank() && signature.isNotBlank()) {
                    "Payment response is incomplete; invoice was not marked paid."
                }
                val user = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
                    ?: error("Sign in again to verify this payment.")
                val token = user.getIdToken(false).await().token ?: error("Could not get Firebase login token")
                val verified = postRazorpayApi("/razorpay/verify", token,
                    JSONObject().put("razorpay_order_id", orderId)
                        .put("razorpay_payment_id", paymentId)
                        .put("razorpay_signature", signature))
                require(verified.optBoolean("verified") && verified.optString("status") == "captured") {
                    "Payment is not server-verified as captured. Do not record it as received."
                }
                val verifiedInvoiceId = verified.optString("invoiceId").toLongOrNull()
                    ?: error("Verified payment response did not include a valid invoice ID.")
                val verifiedAmountPaise = verified.optLong("amountPaise", -1L)
                require(verifiedAmountPaise > 0L) { "Server-verified payment amount is invalid." }
                if (invoiceId != null) require(verifiedInvoiceId == invoiceId) {
                    "Server-verified payment belongs to a different invoice."
                }
                if (amount > 0L) require(verifiedAmountPaise == amount) {
                    "Server-verified payment amount differs from the pending checkout amount."
                }
                val db = com.rider.invoxa.data.AppDatabase.getInstance(applicationContext)
                db.withTransaction {
                    val paymentNote = "Verified online payment ID: $paymentId"
                    // The Worker verification endpoint is idempotent. Avoid recording the same
                    // captured Razorpay payment twice if the checkout callback is replayed.
                    if (db.paymentDao().findRazorpayPaymentByNote(paymentNote) == null) {
                        val invoice = db.invoiceDao().getById(verifiedInvoiceId) ?: error("Invoice no longer exists")
                        val balance = (invoice.totalPaise - invoice.paidPaise).coerceAtLeast(0L)
                        require(verifiedAmountPaise <= balance) { "Invoice balance changed; payment needs manual reconciliation." }
                        val paid = Math.addExact(invoice.paidPaise, verifiedAmountPaise)
                        db.paymentDao().insert(com.rider.invoxa.data.Payment(
                            invoiceId = verifiedInvoiceId, amountPaise = verifiedAmountPaise, method = "Razorpay",
                            note = paymentNote
                        ))
                        db.invoiceDao().update(invoice.copy(paidPaise = paid,
                            status = if (paid >= invoice.totalPaise) "PAID" else "PARTIAL"))
                    }
                }
                android.widget.Toast.makeText(this@MainActivity, "Razorpay payment verified and recorded.", android.widget.Toast.LENGTH_LONG).show()
            } catch (error: Exception) {
                android.widget.Toast.makeText(this@MainActivity,
                    "Payment callback received but not recorded: ${error.localizedMessage}", android.widget.Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onPaymentError(code: Int, description: String?, paymentData: PaymentData?) {
        pendingRazorpayInvoiceId = null
        pendingRazorpayAmountPaise = 0L
        android.widget.Toast.makeText(this, "Online payment not completed: ${description ?: "Unknown error"}", android.widget.Toast.LENGTH_LONG).show()
    }

    private suspend fun postRazorpayApi(path: String, token: String, body: JSONObject): JSONObject =
        withContext(Dispatchers.IO) {
            val connection = (URL(BuildConfig.R_BILLING_API_BASE_URL.trimEnd('/') + path).openConnection() as HttpURLConnection)
            try {
                connection.requestMethod = "POST"
                connection.connectTimeout = 20000
                connection.readTimeout = 20000
                connection.doOutput = true
                connection.setRequestProperty("Authorization", "Bearer $token")
                connection.setRequestProperty("Content-Type", "application/json")
                OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { it.write(body.toString()) }
                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val response = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                val json = if (response.isBlank()) JSONObject() else JSONObject(response)
                if (code !in 200..299) error(json.optString("error", "Payment server returned HTTP $code"))
                json
            } finally { connection.disconnect() }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val db = AppDatabase.getInstance(applicationContext)
        Checkout.preload(applicationContext)
        SyncScheduler.schedule(this)
        setContent { MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFF258BFF), secondary = Color(0xFFB35CFF), tertiary = Color(0xFF21D995), background = Color(0xFF070D20), surface = Color(0xFF141D3A), onPrimary = Color.White, onBackground = Color(0xFFF4F6FF), onSurface = Color(0xFFF4F6FF))) { BillingApp(db) } }
    }

    override fun onResume() {
        super.onResume()
        if (com.google.firebase.auth.FirebaseAuth.getInstance().currentUser != null) {
            SyncScheduler.requestNow(this)
        }
    }
}

@Composable
private fun BillingApp(db: AppDatabase) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val entryPrefs = remember { context.getSharedPreferences("app_entry", 0) }
    val appearancePrefs = remember { context.getSharedPreferences("appearance", 0) }
    var nightMode by remember { mutableStateOf(appearancePrefs.getBoolean("night_mode", true)) }
    LaunchedEffect(nightMode) { appearancePrefs.edit().putBoolean("night_mode", nightMode).apply() }
    var screen by rememberSaveable { mutableStateOf(if (com.google.firebase.auth.FirebaseAuth.getInstance().currentUser != null || entryPrefs.getBoolean("choice_made", false)) Screen.HOME.name else Screen.WELCOME.name) }
    var showRoyalSplash by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) { delay(1900); showRoyalSplash = false }
    var operationsTab by rememberSaveable { mutableStateOf("Suppliers") }
    var customerToEdit by rememberSaveable { mutableStateOf<Long?>(null) }
    var invoiceToEdit by rememberSaveable { mutableStateOf<Long?>(null) }
    var invoiceDraft by remember { mutableStateOf<Invoice?>(null) }
    var pendingChallanConversionId by rememberSaveable { mutableStateOf<Long?>(null) }
    var invoiceReturnScreen by rememberSaveable { mutableStateOf(Screen.INVOICES.name) }
    var duplicateItems by remember { mutableStateOf<List<InvoiceItem>>(emptyList()) }
    var productToEdit by rememberSaveable { mutableStateOf<Long?>(null) }
    var historyCustomerId by rememberSaveable { mutableStateOf<Long?>(null) }
    var customerQuery by rememberSaveable { mutableStateOf("") }
    var invoiceQuery by rememberSaveable { mutableStateOf("") }
    var paymentInvoice by remember { mutableStateOf<Invoice?>(null) }
    var paymentHistoryInvoice by remember { mutableStateOf<Invoice?>(null) }
    var paymentText by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf("Cash") }
    var paymentNote by remember { mutableStateOf("") }
    var paymentMethodMenu by remember { mutableStateOf(false) }
    var businessName by rememberSaveable { mutableStateOf(context.getSharedPreferences("business_profile", 0).getString("name", "").orEmpty()) }
    var businessAddress by rememberSaveable { mutableStateOf(context.getSharedPreferences("business_profile", 0).getString("address", "").orEmpty()) }
    var businessPhone by rememberSaveable { mutableStateOf(context.getSharedPreferences("business_profile", 0).getString("phone", "").orEmpty()) }
    var businessGstin by rememberSaveable { mutableStateOf(context.getSharedPreferences("business_profile", 0).getString("gstin", "").orEmpty()) }

    val customers by db.customerDao().observeAll().collectAsState(initial = emptyList())
    val invoices by db.invoiceDao().observeAll().collectAsState(initial = emptyList())
    val invoiceDetails by db.invoiceDao().observeAllWithItems().collectAsState(initial = emptyList())
    val products by db.productDao().observeAll().collectAsState(initial = emptyList())
    val lowStockCount by db.productDao().observeLowStockCount().collectAsState(initial = 0)
    val productSales by db.productDao().observeSalesSummary().collectAsState(initial = emptyList())
    val count by db.invoiceDao().observeCount().collectAsState(initial = 0)
    val billed by db.invoiceDao().observeTotalPaise().collectAsState(initial = 0L)
    val paid by db.invoiceDao().observePaidPaise().collectAsState(initial = 0L)
    val outstanding by db.invoiceDao().observeOutstandingPaise().collectAsState(initial = 0L)
    val operationsDao = db.businessOperationsDao()
    val suppliers by operationsDao.observeSuppliers().collectAsState(initial = emptyList())
    val purchases by operationsDao.observePurchases().collectAsState(initial = emptyList())
    val expenses by operationsDao.observeExpenses().collectAsState(initial = emptyList())
    val quotations by operationsDao.observeQuotations().collectAsState(initial = emptyList())
    val challans by operationsDao.observeChallans().collectAsState(initial = emptyList())
    val purchaseItems by operationsDao.observeAllPurchaseItems().collectAsState(initial = emptyList())
    val quotationItems by operationsDao.observeAllQuotationItems().collectAsState(initial = emptyList())
    val challanItems by operationsDao.observeAllChallanItems().collectAsState(initial = emptyList())

    var backupPayload by remember { mutableStateOf("") }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) runCatching {
            context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(backupPayload) }
                ?: error("Cannot write backup file")
        }.onSuccess { Toast.makeText(context, "Backup exported", Toast.LENGTH_LONG).show() }
            .onFailure { Toast.makeText(context, "Backup failed: ${it.message}", Toast.LENGTH_LONG).show() }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: error("Cannot read backup")
                restoreBackup(context, db, raw)
            }
                .onSuccess { Toast.makeText(context, "Backup imported", Toast.LENGTH_LONG).show() }
                .onFailure { Toast.makeText(context, "Restore failed: ${it.message}", Toast.LENGTH_LONG).show() }
        }
    }

    val appColorScheme = if (nightMode) darkColorScheme(
        primary = Color(0xFFE4E5E8), secondary = Color(0xFFB9BBC0),
        tertiary = Color(0xFF43C293), background = Color(0xFF08080A),
        surface = Color(0xFF1B1B1F), onBackground = Color(0xFFF1F1F3),
        onSurface = Color(0xFFF1F1F3), surfaceVariant = Color(0xFF2B2B30),
        onSurfaceVariant = Color(0xFFA9AAB0), outline = Color(0xFF77787E),
        outlineVariant = Color(0xFF45464C), error = Color(0xFFE8707F)
    ) else lightColorScheme(
        primary = Color(0xFF141416), secondary = Color(0xFF4B4C51),
        tertiary = Color(0xFF16805A), background = Color(0xFFC6C8CB),
        surface = Color(0xFFE6E7E9), onBackground = Color(0xFF141416),
        onSurface = Color(0xFF141416), surfaceVariant = Color(0xFFD2D3D6),
        onSurfaceVariant = Color(0xFF4B4C51), outline = Color(0xFF85878D),
        outlineVariant = Color(0xFFB8BAC0), error = Color(0xFFB32D43)
    )
    val interFont = FontFamily(Font(R.font.inter_variable, FontWeight.Normal), Font(R.font.inter_variable, FontWeight.Bold))
    val cinzelFont = FontFamily(Font(R.font.cinzel_variable, FontWeight.Normal), Font(R.font.cinzel_variable, FontWeight.Bold))
    val spaceGroteskFont = FontFamily(Font(R.font.space_grotesk_variable, FontWeight.Normal), Font(R.font.space_grotesk_variable, FontWeight.Bold))
    val rbTypography = Typography().copy(
        displayLarge = TextStyle(fontFamily = spaceGroteskFont),
        displayMedium = TextStyle(fontFamily = spaceGroteskFont),
        displaySmall = TextStyle(fontFamily = spaceGroteskFont),
        headlineLarge = TextStyle(fontFamily = cinzelFont),
        headlineMedium = TextStyle(fontFamily = cinzelFont),
        headlineSmall = TextStyle(fontFamily = cinzelFont),
        titleLarge = TextStyle(fontFamily = cinzelFont),
        titleMedium = TextStyle(fontFamily = cinzelFont),
        titleSmall = TextStyle(fontFamily = cinzelFont),
        bodyLarge = TextStyle(fontFamily = interFont),
        bodyMedium = TextStyle(fontFamily = interFont),
        bodySmall = TextStyle(fontFamily = interFont),
        labelLarge = TextStyle(fontFamily = cinzelFont),
        labelMedium = TextStyle(fontFamily = cinzelFont),
        labelSmall = TextStyle(fontFamily = cinzelFont)
    )
    MaterialTheme(colorScheme = appColorScheme, typography = rbTypography) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            if (showRoyalSplash) {
                RiderRoyalSplashScreen()
            } else when (Screen.valueOf(screen)) {
                Screen.WELCOME -> CloudAccountScreen(
                    context = context, db = db, isFirstLaunch = true,
                    onBack = { entryPrefs.edit().putBoolean("choice_made", true).apply(); screen = Screen.HOME.name },
                    onContinueOffline = { entryPrefs.edit().putBoolean("choice_made", true).apply(); screen = Screen.HOME.name }
                )
                Screen.HOME -> {
                    val overduePaise = invoices.filter { invoiceDisplayStatus(it) == "OVERDUE" }
                        .sumOf { (it.totalPaise - it.paidPaise).coerceAtLeast(0L) }
                    RiderDesignHomeScreen(
                        billed = billed, paid = paid, outstanding = outstanding, overdue = overduePaise,
                        invoices = invoices, invoiceDetails = invoiceDetails, customers = customers, products = products, lowStockCount = lowStockCount,
                        onInvoices = { screen = Screen.INVOICES.name },
                        onCreate = {
                            invoiceReturnScreen = Screen.HOME.name; invoiceToEdit = null
                            invoiceDraft = null; duplicateItems = emptyList(); screen = Screen.INVOICE_FORM.name
                        },
                        onCustomers = { screen = Screen.CUSTOMERS.name },
                        onMore = { screen = Screen.MORE.name },
                        onPayment = { screen = Screen.INVOICES.name },
                        onItems = { screen = Screen.INVENTORY.name },
                        onInvoiceClick = { paymentHistoryInvoice = it },
                        onProfile = { screen = Screen.CLOUD.name }
                    )
                }
                Screen.INVOICES -> {
                    RiderDesignInvoicesScreen(
                        invoices = invoices, invoiceDetails = invoiceDetails, customers = customers, customerFilterId = historyCustomerId, query = invoiceQuery,
                        onQueryChange = { invoiceQuery = it },
                        onEdit = { invoice ->
                            invoiceReturnScreen = Screen.INVOICES.name
                            invoiceToEdit = invoice.id
                            invoiceDraft = null
                            duplicateItems = emptyList()
                            screen = Screen.INVOICE_FORM.name
                        },
                        onDuplicate = { invoice ->
                            scope.launch {
                                runCatching { db.invoiceDao().getWithItems(invoice.id) ?: error("Invoice not found") }
                                    .onSuccess { data ->
                                        invoiceDraft = data.invoice.copy(id = 0L, invoiceNumber = "", issueDate = System.currentTimeMillis(), status = "UNPAID", paidPaise = 0L)
                                        duplicateItems = data.items.map { it.copy(id = 0L, invoiceId = 0L) }
                                        invoiceToEdit = null
                                        invoiceReturnScreen = Screen.INVOICES.name
                                        screen = Screen.INVOICE_FORM.name
                                    }
                                    .onFailure { Toast.makeText(context, "Duplicate failed: " + it.message, Toast.LENGTH_LONG).show() }
                            }
                        },
                        onRemind = { invoice, customerName -> sharePaymentReminder(context, customerName, invoice) },
                        onShare = { invoice, customerName -> shareInvoiceDetails(context, customerName, invoice) },
                        onPayment = { invoice -> paymentInvoice = invoice; paymentText = ""; paymentMethod = "Cash"; paymentNote = "" },
                        onHistory = { invoice -> paymentHistoryInvoice = invoice },
                        onPdf = { invoice, customerName ->
                            scope.launch {
                                runCatching { db.invoiceDao().getWithItems(invoice.id)?.let { sharePdf(context, it, customerName, businessName, businessAddress, businessPhone, businessGstin) } }
                                    .onFailure { Toast.makeText(context, "PDF failed: " + it.message, Toast.LENGTH_LONG).show() }
                            }
                        },
                        onDelete = { invoice ->
                            scope.launch {
                                runCatching { deleteInvoiceAndRestoreInventory(db, invoice.id) }
                                    .onFailure { Toast.makeText(context, it.message, Toast.LENGTH_LONG).show() }
                            }
                        },
                        onCreate = {
                            invoiceReturnScreen = Screen.INVOICES.name
                            invoiceToEdit = null
                            invoiceDraft = null
                            duplicateItems = emptyList()
                            screen = Screen.INVOICE_FORM.name
                        },
                        onHome = { screen = Screen.HOME.name },
                        onCustomers = { screen = Screen.CUSTOMERS.name },
                        onMore = { screen = Screen.MORE.name }
                    )
                }
                Screen.MORE -> {
                    RiderDesignMoreScreen(
                        nightMode = nightMode,
                        onNightModeChange = { nightMode = it },
                        onNavigate = { destination ->
                            when (destination) {
                                "Inventory" -> screen = Screen.INVENTORY.name
                                "Assistant" -> screen = Screen.ASSISTANT.name
                                "Backup" -> screen = Screen.CLOUD.name
                                "Profile" -> screen = Screen.BUSINESS.name
                                else -> {
                                    operationsTab = when (destination) {
                                        "Purchases" -> "Purchases"; "Expenses" -> "Expenses"
                                        "Quotes" -> "Quotes"; "Challans" -> "Challans"; else -> "Suppliers"
                                    }
                                    screen = Screen.OPERATIONS.name
                                }
                            }
                        },
                        onHome = { screen = Screen.HOME.name },
                        onInvoices = { screen = Screen.INVOICES.name },
                        onCreate = {
                            invoiceReturnScreen = Screen.MORE.name; invoiceToEdit = null
                            invoiceDraft = null; duplicateItems = emptyList(); screen = Screen.INVOICE_FORM.name
                        },
                        onCustomers = { screen = Screen.CUSTOMERS.name },
                        onMore = { screen = Screen.MORE.name },
                        onExport = {
                            scope.launch {
                                runCatching { backupPayload = createBackup(context, db); exportLauncher.launch("r-billing-backup.json") }
                                    .onFailure { Toast.makeText(context, "Backup failed: " + it.message, Toast.LENGTH_LONG).show() }
                            }
                        },
                        onRestore = { importLauncher.launch(arrayOf("application/json", "text/*")) }
                    )
                }
                Screen.CUSTOMERS -> {
                    RiderDesignCustomersScreen(
                        customers = customers,
                        onAdd = { customerToEdit = null; screen = Screen.CUSTOMER_FORM.name },
                        onEdit = { customerToEdit = it.id; screen = Screen.CUSTOMER_FORM.name },
                        onHistory = { customer ->
                            historyCustomerId = customer.id
                            screen = Screen.INVOICES.name
                            invoiceQuery = customer.name
                        },
                        onDelete = { customer ->
                            scope.launch {
                                runCatching { db.customerDao().delete(customer) }
                                    .onFailure { Toast.makeText(context, it.message, Toast.LENGTH_LONG).show() }
                            }
                        },
                        onHome = { screen = Screen.HOME.name },
                        onInvoices = { screen = Screen.INVOICES.name },
                        onCreate = {
                            invoiceReturnScreen = Screen.CUSTOMERS.name
                            invoiceToEdit = null; invoiceDraft = null; duplicateItems = emptyList()
                            screen = Screen.INVOICE_FORM.name
                        },
                        onMore = { screen = Screen.MORE.name }
                    )
                }
                Screen.CUSTOMER_FORM -> {
                    CustomerEditor(customers.firstOrNull { it.id == customerToEdit }, onCancel = { screen = Screen.CUSTOMERS.name }) { customer ->
                        scope.launch {
                            runCatching { if (customer.id == 0L) db.customerDao().insert(customer) else db.customerDao().update(customer) }
                                .onSuccess { screen = Screen.CUSTOMERS.name }
                                .onFailure { Toast.makeText(context, it.message, Toast.LENGTH_LONG).show() }
                        }
                    }
                }
                Screen.INVOICE_FORM -> {
                    InvoiceEditor(customers = customers, products = products, existing = invoiceDraft ?: invoices.firstOrNull { it.id == invoiceToEdit },
                        initialItems = duplicateItems, loadItems = { id -> db.invoiceDao().getWithItems(id)?.items.orEmpty() },
                        onCancel = { pendingChallanConversionId = null; invoiceDraft = null; duplicateItems = emptyList(); screen = invoiceReturnScreen },
                        onSave = { invoice, items ->
                            scope.launch {
                                runCatching { pendingChallanConversionId?.let { saveInvoiceFromChallan(db, it, invoice, items) } ?: saveInvoiceWithInventory(db, invoice, items) }
                                    .onSuccess { pendingChallanConversionId = null; invoiceDraft = null; duplicateItems = emptyList(); screen = Screen.INVOICES.name }
                                    .onFailure { Toast.makeText(context, "Save failed: " + it.message, Toast.LENGTH_LONG).show() }
                            }
                        },
                        onSaveCustomer = { customer, onSaved ->
                            scope.launch {
                                runCatching {
                                    if (customer.id == 0L) db.customerDao().insert(customer)
                                    else { db.customerDao().update(customer); customer.id }
                                }.onSuccess(onSaved)
                                    .onFailure { Toast.makeText(context, "Customer save failed: " + it.message, Toast.LENGTH_LONG).show() }
                            }
                        })
                }
                Screen.INVENTORY -> {
                    InventoryScreen(products = products, salesSummary = productSales, lowStockCount = lowStockCount,
                        onAdd = { productToEdit = null; screen = Screen.PRODUCT_FORM.name }, onEdit = { productToEdit = it.id; screen = Screen.PRODUCT_FORM.name },
                        onDelete = { product ->
                            scope.launch {
                                runCatching {
                                    require(db.productDao().countInvoiceItemReferences(product.id) == 0) { "This product is used in invoice history. Keep it for accurate records." }
                                    require(db.productDao().countPurchaseItemReferences(product.id) == 0) { "This product is used in purchase history. Keep it for accurate records." }
                                    db.productDao().delete(product)
                                }.onFailure { Toast.makeText(context, it.message, Toast.LENGTH_LONG).show() }
                            }
                        }, onBack = { screen = Screen.MORE.name })
                }
                Screen.PRODUCT_FORM -> {
                    ProductEditor(products.firstOrNull { it.id == productToEdit }, onCancel = { screen = Screen.INVENTORY.name }) { product ->
                        scope.launch {
                            runCatching { if (product.id == 0L) db.productDao().insert(product) else db.productDao().update(product) }
                                .onSuccess { screen = Screen.INVENTORY.name }
                                .onFailure { Toast.makeText(context, "Product save failed: " + it.message, Toast.LENGTH_LONG).show() }
                        }
                    }
                }
                Screen.OPERATIONS -> {
                    OperationsScreen(suppliers, purchases, expenses, quotations, challans, invoices, customers, products,
                        initialTab = operationsTab,
                        onBack = { screen = Screen.MORE.name },
                        onAddSupplier = { v -> scope.launch { runCatching { operationsDao.insertSupplier(v) }.onFailure { Toast.makeText(context, it.message, Toast.LENGTH_LONG).show() } } },
                        onUpdateSupplier = { v -> scope.launch { runCatching { operationsDao.updateSupplier(v) }.onFailure { Toast.makeText(context, it.message, Toast.LENGTH_LONG).show() } } },
                        onDeleteSupplier = { v -> scope.launch { runCatching { operationsDao.deleteSupplier(v) }.onFailure { Toast.makeText(context, it.message, Toast.LENGTH_LONG).show() } } },
                        onAddExpense = { v -> scope.launch { runCatching { operationsDao.insertExpense(v) }.onFailure { Toast.makeText(context, it.message, Toast.LENGTH_LONG).show() } } },
                        onUpdateExpense = { v -> scope.launch { runCatching { operationsDao.updateExpense(v) }.onFailure { Toast.makeText(context, it.message, Toast.LENGTH_LONG).show() } } },
                        onDeleteExpense = { v -> scope.launch { runCatching { operationsDao.deleteExpense(v) }.onFailure { Toast.makeText(context, it.message, Toast.LENGTH_LONG).show() } } },
                        onDeletePurchase = { v -> scope.launch { runCatching { deletePurchaseAndRestoreInventory(db, v.id) }.onFailure { Toast.makeText(context, "Delete purchase: " + it.message, Toast.LENGTH_LONG).show() } } },
                        onDeleteQuotation = { v -> scope.launch { runCatching { operationsDao.deleteQuotation(v.id) }.onFailure { Toast.makeText(context, it.message, Toast.LENGTH_LONG).show() } } },
                        onDeleteChallan = { v -> scope.launch { runCatching { operationsDao.deleteChallan(v.id) }.onFailure { Toast.makeText(context, it.message, Toast.LENGTH_LONG).show() } } },
                        onAddPurchase = { v, rows -> scope.launch { runCatching { savePurchaseWithInventory(db, v, rows) }.onFailure { Toast.makeText(context, "Purchase: " + it.message, Toast.LENGTH_LONG).show() } } },
                        onAddQuotation = { v, rows -> scope.launch { runCatching { operationsDao.addQuotationWithItems(v, rows) }.onFailure { Toast.makeText(context, it.message, Toast.LENGTH_LONG).show() } } },
                        onConvertQuotation = { quote -> scope.launch { runCatching { convertQuotationToInvoice(db, quote.id) }.onFailure { Toast.makeText(context, "Convert quotation: " + it.message, Toast.LENGTH_LONG).show() } } },
                        onAddChallan = { v, rows -> scope.launch { runCatching { operationsDao.addChallanWithItems(v, rows) }.onFailure { Toast.makeText(context, it.message, Toast.LENGTH_LONG).show() } } },
                        onConvertChallan = { challan ->
                            val rows = challanItems.filter { it.challanId == challan.id }
                            if (rows.isNotEmpty()) {
                                pendingChallanConversionId = challan.id; invoiceReturnScreen = Screen.OPERATIONS.name
                                invoiceDraft = Invoice(id = 0L, invoiceNumber = "", customerId = challan.customerId, issueDate = System.currentTimeMillis(), dueDate = null, subtotalPaise = 0L, taxPaise = 0L, discountPaise = 0L, totalPaise = 0L, notes = "Created from delivery challan " + challan.challanNumber, status = "UNPAID", createdAt = System.currentTimeMillis(), paidPaise = 0L)
                                duplicateItems = rows.map { InvoiceItem(invoiceId = 0L, description = it.description, quantity = it.quantity, unitPricePaise = 0L, lineTotalPaise = 0L, productId = null) }
                                screen = Screen.INVOICE_FORM.name
                            } else Toast.makeText(context, "Challan has no items", Toast.LENGTH_LONG).show()
                        },
                        purchaseItems = purchaseItems, quotationItems = quotationItems, challanItems = challanItems,
                        onUpdatePurchase = { v, rows -> scope.launch { runCatching { updatePurchaseWithInventory(db, v, rows) }.onFailure { Toast.makeText(context, "Purchase update: " + it.message, Toast.LENGTH_LONG).show() } } },
                        onUpdateQuotation = { v, rows -> scope.launch { runCatching { operationsDao.updateQuotationWithItems(v, rows) }.onFailure { Toast.makeText(context, "Quotation update: " + it.message, Toast.LENGTH_LONG).show() } } },
                        onUpdateChallan = { v, rows -> scope.launch { runCatching { operationsDao.updateChallanWithItems(v, rows) }.onFailure { Toast.makeText(context, "Challan update: " + it.message, Toast.LENGTH_LONG).show() } } })
                }
                Screen.ASSISTANT -> RiderAssistantScreen(invoices, customers, products,
                    onRemind = { invoice, customerName -> sharePaymentReminder(context, customerName, invoice) }, onBack = { screen = Screen.MORE.name })
                Screen.BUSINESS -> {
                    Column(Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState())) {
                        Text("PLATINUM PROFILE", color = MaterialTheme.colorScheme.primary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                        Spacer(Modifier.height(5.dp))
                        Text("Business profile", color = MaterialTheme.colorScheme.onSurface, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(businessName, { businessName = it }, label = { Text("Business name") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(businessAddress, { businessAddress = it }, label = { Text("Business address") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(businessPhone, { businessPhone = it }, label = { Text("Business phone") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(businessGstin, { businessGstin = it }, label = { Text("GSTIN") }, modifier = Modifier.fillMaxWidth())
                        Button(onClick = {
                            context.getSharedPreferences("business_profile", 0).edit()
                                .putString("name", businessName).putString("address", businessAddress)
                                .putString("phone", businessPhone).putString("gstin", businessGstin).apply()
                            Toast.makeText(context, "Business profile saved", Toast.LENGTH_SHORT).show()
                            screen = Screen.MORE.name
                        }, modifier = Modifier.fillMaxWidth()) { Text("Save profile") }
                        TextButton(onClick = { screen = Screen.MORE.name }) { Text("Back") }
                    }
                }
                Screen.CLOUD -> CloudAccountScreen(context = context, db = db, isFirstLaunch = false, onBack = { screen = Screen.HOME.name }, onContinueOffline = { screen = Screen.HOME.name })
            }
        }
    }

    paymentHistoryInvoice?.let { invoice ->
        PaymentHistoryDialog(invoice = invoice, db = db, onDismiss = { paymentHistoryInvoice = null })
    }

    paymentInvoice?.let { invoice ->
        AlertDialog(
            onDismissRequest = { paymentInvoice = null },
            title = { Text("Record payment") },
            text = {
                Column {
                    Text("Balance: ${rupees((invoice.totalPaise - invoice.paidPaise).coerceAtLeast(0))}")
                    OutlinedTextField(paymentText, { paymentText = it }, label = { Text("Amount received (₹)") })
                    Spacer(Modifier.height(8.dp))
                    Box {
                        OutlinedButton(onClick = { paymentMethodMenu = true }, modifier = Modifier.fillMaxWidth()) {
                            Text("Payment method: $paymentMethod")
                        }
                        DropdownMenu(paymentMethodMenu, { paymentMethodMenu = false }) {
                            listOf("Cash", "UPI", "Bank transfer", "Card", "Cheque", "Other").forEach { method ->
                                DropdownMenuItem(text = { Text(method) }, onClick = {
                                    paymentMethod = method
                                    paymentMethodMenu = false
                                })
                            }
                        }
                    }
                    OutlinedTextField(paymentNote, { paymentNote = it }, label = { Text("Note (optional)") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Column {
                    TextButton(onClick = {
                        val amount = money(paymentText)
                        val balance = (invoice.totalPaise - invoice.paidPaise).coerceAtLeast(0)
                        if (amount == null || amount <= 0 || amount > balance) {
                            Toast.makeText(context, "Enter a valid amount within balance", Toast.LENGTH_LONG).show()
                        } else scope.launch {
                            runCatching {
                                db.withTransaction {
                                    val current = db.invoiceDao().getById(invoice.id) ?: error("Invoice no longer exists")
                                    val currentBalance = (current.totalPaise - current.paidPaise).coerceAtLeast(0L)
                                    require(amount <= currentBalance) { "Payment exceeds the latest invoice balance" }
                                    val newPaid = Math.addExact(current.paidPaise, amount)
                                    db.paymentDao().insert(Payment(invoiceId = current.id, amountPaise = amount, method = paymentMethod, note = paymentNote.trim()))
                                    db.invoiceDao().update(current.copy(paidPaise = newPaid, status = if (newPaid >= current.totalPaise) "PAID" else "PARTIAL"))
                                }
                            }.onSuccess { paymentInvoice = null }
                                .onFailure { Toast.makeText(context, "Payment failed: ${it.message}", Toast.LENGTH_LONG).show() }
                        }
                    }) { Text("Save offline payment") }
                    TextButton(onClick = {
                        val amount = money(paymentText)
                        val balance = (invoice.totalPaise - invoice.paidPaise).coerceAtLeast(0L)
                        if (amount == null || amount <= 0L || amount > balance) {
                            Toast.makeText(context, "Enter a valid amount within balance", Toast.LENGTH_LONG).show()
                        } else {
                            val activity = context as? MainActivity
                            if (activity == null) Toast.makeText(context, "Online checkout is unavailable here.", Toast.LENGTH_LONG).show()
                            else {
                                activity.beginRazorpayPayment(invoice.id, amount)
                                paymentInvoice = null
                            }
                        }
                    }) { Text("Pay online with Razorpay") }
                }
            },
            dismissButton = { TextButton(onClick = { paymentInvoice = null }) { Text("Cancel") } }
        )
    }
}


@Composable
private fun RbAmountLegend(label: String, amount: Long, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(7.dp).clip(RoundedCornerShape(50)).background(color))
            Text("  " + rupees(amount), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
        }
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
    }
}

@Composable
private fun RbQuickAction(icon: String, label: String, onClick: () -> Unit) {
    Column(Modifier.clickable(onClick = onClick).padding(horizontal = 5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
            Text(icon, color = MaterialTheme.colorScheme.onSurface, fontSize = 22.sp)
        }
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, modifier = Modifier.padding(top = 5.dp))
    }
}

@Composable
private fun RiderBottomDock(active: Screen, onNavigate: (Screen) -> Unit, onCreate: () -> Unit) {
    Surface(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp), shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface, border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), shadowElevation = 8.dp) {
        Row(Modifier.fillMaxWidth().height(66.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly) {
            listOf(Triple("⌂", "Home", Screen.HOME), Triple("▤", "Invoices", Screen.INVOICES)).forEach { item ->
                Column(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(15.dp)).clickable { onNavigate(item.third) },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text(item.first, color = if (active == item.third) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 21.sp)
                    Text(item.second, color = if (active == item.third) Color.White else MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp)
                }
            }
            Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                Box(Modifier.size(50.dp).clip(RoundedCornerShape(18.dp)).background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFF258BFF), Color(0xFF9B5CFF)))).clickable(onClick = onCreate), contentAlignment = Alignment.Center) {
                    Text("+", color = Color.White, fontSize = 29.sp, fontWeight = FontWeight.Light)
                }
            }
            listOf(Triple("♙", "Customers", Screen.CUSTOMERS), Triple("▦", "More", Screen.MORE)).forEach { item ->
                Column(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(15.dp)).clickable { onNavigate(item.third) },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text(item.first, color = if (active == item.third) Color.White else MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 21.sp)
                    Text(item.second, color = if (active == item.third) Color.White else MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp)
                }
            }
        }
    }
}


@Composable
private fun PaymentHistoryDialog(invoice: Invoice, db: AppDatabase, onDismiss: () -> Unit) {
    var rows by remember(invoice.id) { mutableStateOf<List<Payment>>(emptyList()) }
    var loadError by remember(invoice.id) { mutableStateOf<String?>(null) }
    LaunchedEffect(invoice.id) {
        runCatching { db.paymentDao().getForInvoice(invoice.id) }
            .onSuccess { rows = it }
            .onFailure { loadError = it.message ?: "Unable to load payment history" }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Payment history — ${invoice.invoiceNumber}") },
        text = {
            Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                Text("Total received: ${rupees(invoice.paidPaise)}")
                if (loadError != null) Text(loadError!!)
                if (rows.isEmpty() && loadError == null) Text("No payment records yet.")
                rows.forEach { payment ->
                    Divider()
                    Text("${rupees(payment.amountPaise)}  •  ${dateText(payment.paidAt)}")
                    Text("Method: ${payment.method}")
                    if (payment.note.isNotBlank()) Text(payment.note)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
private fun CustomerEditor(existing: Customer?, onCancel: () -> Unit, onSave: (Customer) -> Unit) {
    var name by rememberSaveable(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var phone by rememberSaveable(existing?.id) { mutableStateOf(existing?.phone.orEmpty()) }
    var email by rememberSaveable(existing?.id) { mutableStateOf(existing?.email.orEmpty()) }
    var address by rememberSaveable(existing?.id) { mutableStateOf(existing?.address.orEmpty()) }
    var gst by rememberSaveable(existing?.id) { mutableStateOf(existing?.taxNumber.orEmpty()) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Text(if (existing == null) "Add customer" else "Edit customer", style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(name, { name = it }, label = { Text("Name *") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(phone, { phone = it }, label = { Text("Phone") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(email, { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(address, { address = it }, label = { Text("Address") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(gst, { gst = it }, label = { Text("GST / Tax number") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = { onSave(Customer(existing?.id ?: 0L, name.trim(), phone.trim(), email.trim(), address.trim(), gst.trim(), existing?.createdAt ?: System.currentTimeMillis())) }, enabled = name.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Save customer") }
        TextButton(onClick = onCancel) { Text("Cancel") }
    }
}

@Composable
private fun InvoiceEditor(
    customers: List<Customer>,
    products: List<Product>,
    existing: Invoice?,
    loadItems: suspend (Long) -> List<InvoiceItem>,
    initialItems: List<InvoiceItem> = emptyList(),
    onCancel: () -> Unit,
    onSave: (Invoice, List<InvoiceItem>) -> Unit,
    onSaveCustomer: (Customer, (Long) -> Unit) -> Unit
) {
    var customerId by rememberSaveable(existing?.id) { mutableStateOf(existing?.customerId) }
    var menu by remember { mutableStateOf(false) }
    var customerEditorOpen by rememberSaveable { mutableStateOf(false) }
    var customerEditorId by remember { mutableStateOf<Long?>(null) }
    var customerName by rememberSaveable { mutableStateOf("") }
    var customerPhone by rememberSaveable { mutableStateOf("") }
    var customerEmail by rememberSaveable { mutableStateOf("") }
    var customerAddress by rememberSaveable { mutableStateOf("") }
    var customerGst by rememberSaveable { mutableStateOf("") }
    var taxText by rememberSaveable(existing?.id) { mutableStateOf(if (existing == null || existing.subtotalPaise == 0L) "0" else ((existing.taxPaise * 100.0) / existing.subtotalPaise).toString()) }
    var discountText by rememberSaveable(existing?.id) { mutableStateOf(if (existing == null) "0" else (existing.discountPaise / 100.0).toString()) }
    var dueText by rememberSaveable(existing?.id) { mutableStateOf(existing?.dueDate?.let { dateText(it) }.orEmpty()) }
    var notes by rememberSaveable(existing?.id) { mutableStateOf(existing?.notes.orEmpty()) }
    var items by remember(existing?.id, initialItems) { mutableStateOf(if (initialItems.isNotEmpty()) initialItems.map { DraftItem(it.description, it.quantity.toString(), (it.unitPricePaise / 100.0).toString(), it.productId) } else listOf(DraftItem())) }
    var scanMessage by remember { mutableStateOf("") }
    var editingItemIndex by rememberSaveable { mutableStateOf<Int?>(null) }
    var editingDescription by remember { mutableStateOf("") }
    var editingPrice by remember { mutableStateOf("") }
    var editingProductId by remember { mutableStateOf<Long?>(null) }
    var editingProductMenu by remember { mutableStateOf(false) }
    var showExtraDetails by rememberSaveable { mutableStateOf(false) }
    var voiceWizardOpen by rememberSaveable { mutableStateOf(false) }
    var voiceStep by rememberSaveable { mutableIntStateOf(0) }
    var voiceCustomerName by rememberSaveable { mutableStateOf("") }
    var voiceCustomerPhone by rememberSaveable { mutableStateOf("") }
    var voiceItemName by rememberSaveable { mutableStateOf("") }
    var voiceItemPrice by rememberSaveable { mutableStateOf("") }
    var voiceError by rememberSaveable { mutableStateOf("") }
    val speechLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.trim().orEmpty()
        if (result.resultCode == android.app.Activity.RESULT_OK && spoken.isNotBlank()) {
            when (spoken.lowercase(Locale.getDefault())) {
                "next", "next step", "go next" -> { voiceStep = (voiceStep + 1).coerceAtMost(3); voiceError = "" }
                "back", "previous" -> { voiceStep = (voiceStep - 1).coerceAtLeast(0); voiceError = "" }
                "done", "finish" -> {
                    if (voiceCustomerName.isNotBlank() && voiceItemName.isNotBlank() && money(voiceItemPrice) != null) {
                        val selected = customers.firstOrNull { it.id == customerId }
                        val updatedCustomer = Customer(
                            id = selected?.id ?: 0L, name = voiceCustomerName.trim(),
                            phone = voiceCustomerPhone.trim().ifBlank { selected?.phone.orEmpty() },
                            email = selected?.email.orEmpty(), address = selected?.address.orEmpty(),
                            taxNumber = selected?.taxNumber.orEmpty(), createdAt = selected?.createdAt ?: System.currentTimeMillis()
                        )
                        onSaveCustomer(updatedCustomer) { savedId ->
                            customerId = savedId
                            items = items.filterNot { it.description.isBlank() && it.price.isBlank() } + DraftItem(
                                description = voiceItemName.trim(), quantity = "1", price = voiceItemPrice.trim()
                            )
                            voiceWizardOpen = false
                        }
                    } else voiceError = "Customer name, item name and valid price are required."
                }
                else -> {
                    when (voiceStep) {
                        0 -> voiceCustomerName = spoken
                        1 -> voiceCustomerPhone = spoken
                        2 -> voiceItemName = spoken
                        3 -> voiceItemPrice = spoken.replace(Regex("[^0-9.]"), "")
                    }
                    voiceError = ""
                }
            }
        }
    }
    val barcodeScanner = rememberLauncherForActivityResult(ScanContract()) { result ->
        val code = result.contents
        if (code != null) {
            val product = products.firstOrNull { it.barcode.equals(code, true) || it.sku.equals(code, true) }
            if (product == null) scanMessage = "No product matches barcode: $code"
            else {
                items = items + DraftItem(description = product.name, quantity = "1", price = "", productId = product.id)
                scanMessage = "Added ${product.name}; enter its selling price."
            }
        }
    }
    LaunchedEffect(existing?.id) {
        if (existing != null && existing.id > 0L) {
            val old = loadItems(existing.id)
            if (old.isNotEmpty()) items = old.map { DraftItem(it.description, it.quantity.toString(), (it.unitPricePaise / 100.0).toString(), it.productId) }
        }
    }
    val amounts = items.map { d ->
        val qty = d.quantity.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0 } ?: 0.0
        val price = money(d.price) ?: 0L
        val lineTotal = runCatching { BigDecimal.valueOf(qty).multiply(BigDecimal.valueOf(price)).setScale(0, RoundingMode.HALF_UP).longValueExact() }.getOrNull() ?: -1L
        qty to lineTotal
    }
    val subtotal = runCatching { amounts.fold(0L) { sum, row -> Math.addExact(sum, row.second) } }.getOrDefault(-1L)
    val rate = taxText.toDoubleOrNull()
    val taxValid = rate != null && rate.isFinite() && rate in 0.0..100.0
    val tax = if (taxValid && subtotal >= 0L) runCatching { BigDecimal.valueOf(subtotal).multiply(BigDecimal.valueOf(rate!!)).divide(BigDecimal(100)).setScale(0, RoundingMode.HALF_UP).longValueExact() }.getOrDefault(-1L) else -1L
    val discount = money(discountText)
    val computedTotal = if (subtotal >= 0L && tax >= 0L && discount != null) runCatching { Math.subtractExact(Math.addExact(subtotal, tax), discount) }.getOrNull() else null
    val valid = items.isNotEmpty() && amounts.all { it.second >= 0L } && subtotal >= 0L && items.all { it.description.isNotBlank() && (it.quantity.toDoubleOrNull()?.let { q -> q.isFinite() && q > 0 } == true) && money(it.price) != null } &&
        taxValid && tax >= 0L && discount != null && computedTotal != null && computedTotal >= 0L &&
        customerId != null &&
        (existing == null || existing.id == 0L || computedTotal >= existing.paidPaise) &&
        (dueText.isBlank() || parseDate(dueText) != null)
    val dayMode = MaterialTheme.colorScheme.background.red > 0.5f
    val invoiceBackdrop = if (dayMode) Brush.linearGradient(listOf(Color(0xFFB9BBBE), Color(0xFFEDEDEF), Color(0xFFC6C8CB), Color(0xFFF4F4F5))) else Brush.linearGradient(listOf(Color(0xFF050506), Color(0xFF1A1A1E), Color(0xFF08080A), Color(0xFF17171A)))
    val invoiceCardBrush = if (dayMode) Brush.linearGradient(listOf(Color(0xFFFDFDFD), Color(0xFFD8D9DC), Color(0xFFF5F5F6))) else Brush.linearGradient(listOf(Color(0xFF303035), Color(0xFF0C0C0E), Color(0xFF1E1E22)))
    Box(Modifier.fillMaxSize().background(invoiceBackdrop)) {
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
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp)) {
        Row(Modifier.fillMaxWidth().height(52.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(50)).background(invoiceCardBrush).border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(50)).clickable(onClick = onCancel), contentAlignment = Alignment.Center) {
                Text("‹", color = MaterialTheme.colorScheme.onSurface, fontSize = 30.sp)
            }
            Text(if (existing == null || existing.id == 0L) "NEW INVOICE" else "EDIT INVOICE",
                color = MaterialTheme.colorScheme.onSurface, fontSize = 20.sp, fontWeight = FontWeight.Black,
                fontFamily = MaterialTheme.typography.headlineSmall.fontFamily, letterSpacing = 1.8.sp,
                modifier = Modifier.padding(start = 14.dp))
        }
        if (existing == null || existing.id == 0L) {
            Box(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 2.dp), contentAlignment = Alignment.Center) {
                FilledIconButton(
                    onClick = {
                        voiceCustomerName = customers.firstOrNull { it.id == customerId }?.name.orEmpty()
                        voiceCustomerPhone = customers.firstOrNull { it.id == customerId }?.phone.orEmpty()
                        voiceItemName = ""
                        voiceItemPrice = ""
                        voiceStep = 0
                        voiceError = ""
                        voiceWizardOpen = true
                    },
                    modifier = Modifier.size(58.dp),
                    shape = RoundedCornerShape(50),
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = if (dayMode) Color(0xFF111114) else Color(0xFFE5E6E8), contentColor = if (dayMode) Color.White else Color(0xFF111114))
                ) { Text("🎙", fontSize = 25.sp) }
            }
        }
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
            Card(Modifier.fillMaxWidth().padding(top = 16.dp).shadow(8.dp, RoundedCornerShape(14.dp)),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Column(Modifier.fillMaxWidth().padding(12.dp)) {
                    Row(Modifier.fillMaxWidth().clickable { menu = true }.padding(2.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(40.dp).clip(RoundedCornerShape(50))
                                .background(if (dayMode) Brush.linearGradient(listOf(Color(0xFF080809), Color(0xFF303035), Color(0xFF09090A))) else invoiceCardBrush)
                                .border(1.dp, Color(0xFFBFC0C4), RoundedCornerShape(50)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("♙", color = if (dayMode) Color(0xFFF1F1F2) else Color(0xFF111114), fontSize = 21.sp)
                        }
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(customers.firstOrNull { it.id == customerId }?.name ?: "Select customer",
                                color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                            Text(customers.firstOrNull { it.id == customerId }?.phone.orEmpty().ifBlank { "Customer details" },
                                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                        }
                        Text("›", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 26.sp)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = {
                            val selected = customers.firstOrNull { it.id == customerId }
                            customerEditorId = selected?.id
                            customerName = selected?.name.orEmpty()
                            customerPhone = selected?.phone.orEmpty()
                            customerEmail = selected?.email.orEmpty()
                            customerAddress = selected?.address.orEmpty()
                            customerGst = selected?.taxNumber.orEmpty()
                            customerEditorOpen = true
                        }) { Text(if (customerId == null) "+ Add customer" else "Edit details") }
                    }
                }
            }
            DropdownMenu(menu, { menu = false }) {
                customers.forEach { c -> DropdownMenuItem(text = { Text(c.name) }, onClick = { customerId = c.id; menu = false }) }
            }
            Card(Modifier.fillMaxWidth().padding(top = 12.dp).shadow(8.dp, RoundedCornerShape(14.dp)),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Column {
                    items.forEachIndexed { index, item ->
                        if (index > 0) Divider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                editingItemIndex = index
                                editingDescription = item.description
                                editingPrice = item.price
                                editingProductId = item.productId
                            }.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(item.description.ifBlank { "Item ${index + 1}" }, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                                Text(rupees(money(item.price) ?: 0L), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    Modifier.size(36.dp).clip(RoundedCornerShape(50)).background(invoiceCardBrush)
                                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(50))
                                        .clickable {
                                            val q = (item.quantity.toDoubleOrNull() ?: 1.0) - 1.0
                                            if (q > 0) items = items.toMutableList().also { it[index] = item.copy(quantity = q.toString()) }
                                        },
                                    contentAlignment = Alignment.Center
                                ) { Text("−", color = MaterialTheme.colorScheme.onSurface, fontSize = 22.sp) }
                                Text(item.quantity, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                                Box(
                                    Modifier.size(36.dp).clip(RoundedCornerShape(50)).background(invoiceCardBrush)
                                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(50))
                                        .clickable {
                                            val q = (item.quantity.toDoubleOrNull() ?: 0.0) + 1.0
                                            items = items.toMutableList().also { it[index] = item.copy(quantity = q.toString()) }
                                        },
                                    contentAlignment = Alignment.Center
                                ) { Text("+", color = MaterialTheme.colorScheme.onSurface, fontSize = 22.sp) }
                            }
                        }
                    }
                    Divider(color = MaterialTheme.colorScheme.outlineVariant)
                    TextButton(onClick = { items = items + DraftItem() }, modifier = Modifier.fillMaxWidth()) {
                        Text("+  Item", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Card(Modifier.weight(1f), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    OutlinedTextField(taxText, { taxText = it }, label = { Text("Tax %") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                }
                Card(Modifier.weight(1f), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    OutlinedTextField(discountText, { discountText = it }, label = { Text("Discount ₹") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("UNPAID" to "Unpaid", "PARTIAL" to "Part", "PAID" to "Paid").forEach { (key, label) ->
                    val active = (existing?.status ?: "UNPAID") == key
                    Box(
                        Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                            .background(
                                if (active && dayMode) Brush.linearGradient(listOf(Color(0xFF38383C), Color(0xFF080809), Color(0xFF252529)))
                                else invoiceCardBrush
                            )
                            .border(1.dp, if (active) Color(0xFFE5E6E8) else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            label,
                            color = if (active) {
                                if (dayMode) Color.White else Color(0xFF111114)
                            } else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold, fontSize = 14.sp
                        )
                    }
                }
            }
            TextButton(onClick = { showExtraDetails = !showExtraDetails }, modifier = Modifier.fillMaxWidth()) {
                Text(if (showExtraDetails) "Hide additional details" else "Additional details", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            }
            if (showExtraDetails) {
                OutlinedTextField(dueText, { dueText = it }, label = { Text("Due date (yyyy-MM-dd)") },
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp), singleLine = true)
                OutlinedTextField(notes, { notes = it }, label = { Text("Invoice notes") },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp), minLines = 2)
                OutlinedButton(onClick = { scanMessage = ""; barcodeScanner.launch(ScanOptions().setPrompt("Scan product barcode").setBeepEnabled(false).setOrientationLocked(false)) },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("Scan barcode / POS item") }
                if (scanMessage.isNotBlank()) Text(scanMessage, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, modifier = Modifier.padding(8.dp))
            }
            if (existing != null && existing.id > 0L && (computedTotal ?: 0L) < existing.paidPaise) {
                Text("Invoice total cannot be lower than payments already received.", color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(8.dp))
            }
            Spacer(Modifier.height(12.dp))
        }
        Card(Modifier.fillMaxWidth().shadow(12.dp, RoundedCornerShape(14.dp)),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Total", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                    Text(rupees((computedTotal ?: 0L).coerceAtLeast(0L)), color = MaterialTheme.colorScheme.onSurface, fontSize = 25.sp, fontWeight = FontWeight.Bold, fontFamily = MaterialTheme.typography.displaySmall.fontFamily)
                }
                Column(horizontalAlignment = Alignment.End) {
                    if (!valid) {
                        val reason = when {
                            customerId == null -> "Select a customer or add one to enable Save."
                            items.isEmpty() -> "Add at least one item."
                            items.any { it.description.isBlank() || money(it.price) == null || (it.quantity.toDoubleOrNull()?.let { q -> !q.isFinite() || q <= 0 } != false) } -> "Enter item name, valid quantity and price."
                            !taxValid -> "Enter tax between 0 and 100%."
                            discount == null -> "Enter a valid discount amount."
                            computedTotal == null || computedTotal < 0L -> "Discount cannot exceed subtotal plus tax."
                            else -> "Check invoice details before saving."
                        }
                        Text(reason, color = MaterialTheme.colorScheme.error, fontSize = 11.sp, modifier = Modifier.padding(bottom = 6.dp))
                    }
                    Button(onClick = {
                    val total = computedTotal!!
                    val inv = Invoice(
                        id = existing?.id ?: 0L,
                        invoiceNumber = existing?.takeIf { it.id > 0L }?.invoiceNumber ?: "RB-" + System.currentTimeMillis(),
                        customerId = customerId, issueDate = existing?.issueDate ?: System.currentTimeMillis(),
                        dueDate = if (dueText.isBlank()) null else parseDate(dueText),
                        subtotalPaise = subtotal, taxPaise = tax, discountPaise = discount ?: 0L, totalPaise = total,
                        notes = notes.trim(),
                        status = when { (existing?.paidPaise ?: 0L) >= total -> "PAID"; (existing?.paidPaise ?: 0L) > 0L -> "PARTIAL"; else -> "UNPAID" },
                        createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                        paidPaise = if (existing?.id == 0L) 0L else (existing?.paidPaise ?: 0L)
                    )
                    val rows = items.mapIndexed { i, d ->
                        val qty = d.quantity.toDouble()
                        val price = money(d.price)!!
                        InvoiceItem(invoiceId = inv.id, description = d.description.trim(), quantity = qty, unitPricePaise = price, lineTotalPaise = amounts[i].second, productId = d.productId)
                    }
                    onSave(inv, rows)
                }, enabled = valid, shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (dayMode) Color(0xFF111114) else Color(0xFFE5E6E8),
                        contentColor = if (dayMode) Color.White else Color(0xFF111114)
                    ),
                    modifier = Modifier.height(54.dp).widthIn(min = 116.dp)
                ) { Text("Save", fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
                }
            }
        }
        }

        if (voiceWizardOpen) {
            val voiceLabels = listOf("Customer name", "Customer phone", "Product / item name", "Selling price in rupees")
            val voiceValues = listOf(voiceCustomerName, voiceCustomerPhone, voiceItemName, voiceItemPrice)
            AlertDialog(
                onDismissRequest = { voiceWizardOpen = false },
                title = { Text("Voice invoice • Step ${voiceStep.coerceAtMost(3) + 1}/4") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(voiceLabels[voiceStep.coerceAtMost(3)], fontWeight = FontWeight.SemiBold)
                        OutlinedTextField(
                            value = voiceValues[voiceStep.coerceAtMost(3)],
                            onValueChange = { value -> when (voiceStep) { 0 -> voiceCustomerName = value; 1 -> voiceCustomerPhone = value; 2 -> voiceItemName = value; 3 -> voiceItemPrice = value } },
                            modifier = Modifier.fillMaxWidth(), singleLine = true,
                            label = { Text("Speak or type here") }
                        )
                        FilledTonalButton(onClick = {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN")
                                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak ${voiceLabels[voiceStep.coerceAtMost(3)]}, or say next")
                            }
                            runCatching { speechLauncher.launch(intent) }
                                .onFailure { voiceError = "Speech recognition is not available on this device. You can type instead." }
                        }, modifier = Modifier.fillMaxWidth()) { Text("🎙  Speak / Say Next") }
                        Text("Say the details, then say ‘next’ to continue. Say ‘done’ to finish.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                        if (voiceError.isNotBlank()) Text(voiceError, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                    }
                },
                confirmButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = { voiceStep = (voiceStep + 1).coerceAtMost(3) }) { Text(if (voiceStep == 3) "Review" else "Next") }
                        TextButton(enabled = voiceCustomerName.isNotBlank() && voiceItemName.isNotBlank() && money(voiceItemPrice) != null, onClick = {
                            val selected = customers.firstOrNull { it.id == customerId }
                            val updatedCustomer = Customer(
                                id = selected?.id ?: 0L,
                                name = voiceCustomerName.trim(),
                                phone = voiceCustomerPhone.trim().ifBlank { selected?.phone.orEmpty() },
                                email = selected?.email.orEmpty(), address = selected?.address.orEmpty(),
                                taxNumber = selected?.taxNumber.orEmpty(), createdAt = selected?.createdAt ?: System.currentTimeMillis()
                            )
                            onSaveCustomer(updatedCustomer) { savedId ->
                                customerId = savedId
                                items = items.filterNot { it.description.isBlank() && it.price.isBlank() } + DraftItem(
                                    description = voiceItemName.trim(), quantity = "1", price = voiceItemPrice.trim()
                                )
                                voiceWizardOpen = false
                            }
                        }) { Text("Done") }
                    }
                },
                dismissButton = { TextButton(onClick = { voiceWizardOpen = false }) { Text("Cancel") } }
            )
        }

        if (customerEditorOpen) {
            AlertDialog(
                onDismissRequest = { customerEditorOpen = false },
                title = { Text(if (customerEditorId == null) "Add customer" else "Edit customer details") },
                text = {
                    Column(Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                        OutlinedTextField(customerName, { customerName = it }, label = { Text("Name *") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(customerPhone, { customerPhone = it }, label = { Text("Phone") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(customerEmail, { customerEmail = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(customerAddress, { customerAddress = it }, label = { Text("Address") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(customerGst, { customerGst = it }, label = { Text("GST / Tax number") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    }
                },
                confirmButton = {
                    TextButton(enabled = customerName.isNotBlank(), onClick = {
                        val selected = customers.firstOrNull { it.id == customerEditorId }
                        val customer = Customer(
                            id = customerEditorId ?: 0L, name = customerName.trim(), phone = customerPhone.trim(),
                            email = customerEmail.trim(), address = customerAddress.trim(), taxNumber = customerGst.trim(),
                            createdAt = selected?.createdAt ?: System.currentTimeMillis()
                        )
                        onSaveCustomer(customer) { savedId -> customerId = savedId; customerEditorOpen = false }
                    }) { Text("Save customer") }
                },
                dismissButton = { TextButton(onClick = { customerEditorOpen = false }) { Text("Cancel") } }
            )
        }

        if (editingItemIndex != null) {
            AlertDialog(
                onDismissRequest = { editingItemIndex = null; editingProductMenu = false },
                title = { Text("Edit item") },
                text = {
                    Column {
                        OutlinedTextField(
                            value = editingDescription,
                            onValueChange = { editingDescription = it; editingProductId = null },
                            label = { Text("Item name") },
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = editingPrice,
                            onValueChange = { editingPrice = it },
                            label = { Text("Price ₹") },
                            modifier = Modifier.padding(top = 8.dp),
                            singleLine = true
                        )
                        TextButton(onClick = { editingProductMenu = true }) {
                            Text("Choose saved product")
                        }
                        DropdownMenu(expanded = editingProductMenu, onDismissRequest = { editingProductMenu = false }) {
                            products.forEach { product ->
                                DropdownMenuItem(
                                    text = { Text(product.name) },
                                    onClick = {
                                        editingDescription = product.name
                                        editingProductId = product.id
                                        editingProductMenu = false
                                    }
                                )
                            }
                        }
                        if (items.size > 1) {
                            TextButton(onClick = {
                                val index = editingItemIndex
                                if (index != null) items = items.toMutableList().also { if (index in it.indices) it.removeAt(index) }
                                editingItemIndex = null
                            }) {
                                Text("Remove item", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        val index = editingItemIndex
                        if (index != null && index in items.indices) {
                            items = items.toMutableList().also {
                                it[index] = it[index].copy(description = editingDescription, price = editingPrice, productId = editingProductId)
                            }
                        }
                        editingItemIndex = null
                    }) { Text("Save item") }
                },
                dismissButton = { TextButton(onClick = { editingItemIndex = null }) { Text("Cancel") } }
            )
        }
    }
}
internal fun invoiceDisplayStatus(invoice: Invoice, nowMillis: Long = System.currentTimeMillis()): String {
    if (invoice.paidPaise >= invoice.totalPaise) return "PAID"
    if (invoice.paidPaise > 0L) return "PARTIAL"
    val dueDate = invoice.dueDate ?: return "UNPAID"
    val dayAfterDue = Calendar.getInstance().apply {
        timeInMillis = dueDate
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        add(Calendar.DAY_OF_MONTH, 1)
    }.timeInMillis
    return if (nowMillis >= dayAfterDue) "OVERDUE" else "UNPAID"
}

private fun money(s: String): Long? = runCatching {
    BigDecimal(s.trim()).multiply(BigDecimal(100)).setScale(0, RoundingMode.HALF_UP).longValueExact()
}.getOrNull()?.takeIf { it >= 0 }
private fun rupees(paise: Long): String = NumberFormat.getCurrencyInstance(Locale("en", "IN")).format(paise / 100.0)
private fun dateText(ms: Long): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(ms))
private fun parseDate(s: String): Long? = runCatching {
    SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }.parse(s)?.time
}.getOrNull()

internal fun sharePdf(context: Context, data: InvoiceWithItems, customer: String, name: String, address: String, phone: String, gstin: String) {
    val folder = File(context.cacheDir, "shared_invoices").apply { mkdirs() }
    val file = File(folder, data.invoice.invoiceNumber.replace(Regex("[^A-Za-z0-9._-]"), "_") + ".pdf")
    val pdf = PdfDocument()
    try {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        var pageNumber = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNumber).create())
        var canvas = page.canvas
        var y = 52f
        fun draw(s: String, size: Float = 13f, bold: Boolean = false) {
            paint.textSize = size
            paint.isFakeBoldText = bold
            val maxWidth = 515f
            val wrapped = mutableListOf<String>()
            var line = ""
            for (word in s.split(Regex("\\s+")).filter { it.isNotEmpty() }) {
                val candidate = if (line.isEmpty()) word else "$line $word"
                if (paint.measureText(candidate) <= maxWidth) {
                    line = candidate
                } else {
                    if (line.isNotEmpty()) wrapped += line
                    line = ""
                    var chunk = ""
                    for (character in word) {
                        val next = chunk + character
                        if (chunk.isNotEmpty() && paint.measureText(next) > maxWidth) {
                            wrapped += chunk
                            chunk = character.toString()
                        } else {
                            chunk = next
                        }
                    }
                    line = chunk
                }
            }
            if (line.isNotEmpty()) wrapped += line
            if (wrapped.isEmpty()) wrapped += ""
            wrapped.forEach { row ->
                if (y + size + 12f > 790f) {
                    pdf.finishPage(page)
                    pageNumber += 1
                    page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNumber).create())
                    canvas = page.canvas
                    y = 52f
                }
                canvas.drawText(row, 40f, y, paint)
                y += size + 12f
            }
        }
        draw(if (name.isBlank()) "R-Billing" else name, 23f, true)
        if (address.isNotBlank()) draw(address)
        if (phone.isNotBlank()) draw("Phone: $phone")
        if (gstin.isNotBlank()) draw("GSTIN: $gstin")
        y += 8
        draw("TAX INVOICE", 19f, true)
        draw("Invoice: ${data.invoice.invoiceNumber}")
        draw("Customer: $customer")
        draw("Date: ${dateText(data.invoice.issueDate)}")
        data.invoice.dueDate?.let { draw("Due date: ${dateText(it)}") }
        y += 8
        draw("ITEMS", 15f, true)
        data.items.forEach { item ->
            draw("${item.description} | Qty ${item.quantity} | ${rupees(item.lineTotalPaise)}", 11f)
        }
        y += 8
        draw("Subtotal: ${rupees(data.invoice.subtotalPaise)}")
        draw("Tax: ${rupees(data.invoice.taxPaise)}")
        draw("Discount: ${rupees(data.invoice.discountPaise)}")
        draw("Total: ${rupees(data.invoice.totalPaise)}", 18f, true)
        draw("Paid: ${rupees(data.invoice.paidPaise)}")
        draw("Balance: ${rupees((data.invoice.totalPaise - data.invoice.paidPaise).coerceAtLeast(0))}")
        if (data.invoice.notes.isNotBlank()) draw("Notes: ${data.invoice.notes}")
        draw("Thank you for your business.")
        pdf.finishPage(page)
        file.outputStream().use { pdf.writeTo(it) }
    } finally { pdf.close() }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"; putExtra(Intent.EXTRA_STREAM, uri); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }, "Share invoice"))
}


private fun cloudPayloadHash(payload: String): String =
    java.security.MessageDigest.getInstance("SHA-256")
        .digest(payload.toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }

@Composable
private fun CloudAccountScreen(context: Context, db: AppDatabase, isFirstLaunch: Boolean, onBack: () -> Unit, onContinueOffline: () -> Unit) {
    val auth = remember { com.google.firebase.auth.FirebaseAuth.getInstance() }
    val firestore = remember { com.google.firebase.firestore.FirebaseFirestore.getInstance() }
    val scope = rememberCoroutineScope()
    val googleClientId = remember(context) {
        runCatching { context.getString(R.string.default_web_client_id).trim() }.getOrDefault("")
    }
    val googleSignInClient = remember(googleClientId) {
        val options = com.google.android.gms.auth.api.signin.GoogleSignInOptions.Builder(
            com.google.android.gms.auth.api.signin.GoogleSignInOptions.DEFAULT_SIGN_IN
        ).requestEmail()
        if (googleClientId.isNotBlank()) options.requestIdToken(googleClientId)
        com.google.android.gms.auth.api.signin.GoogleSignIn.getClient(context, options.build())
    }
    var currentUser by remember { mutableStateOf(auth.currentUser) }
    var busy by remember { mutableStateOf(false) }
    var conflict by remember { mutableStateOf(auth.currentUser?.uid?.let { context.getSharedPreferences("cloud_sync", 0).getBoolean("conflict_$it", false) } ?: false) }
    var status by remember { mutableStateOf("") }
    val googleSignInLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        // RESULT_CANCELED can also contain a Google OAuth configuration error.
        // Read the Sign-In task from result.data to expose its real ApiException.
        try {
            val data = result.data ?: error("Google Sign-In returned no result data (activity result ${result.resultCode}).")
            val account = com.google.android.gms.auth.api.signin.GoogleSignIn
                .getSignedInAccountFromIntent(data)
                .getResult(com.google.android.gms.common.api.ApiException::class.java)
            val idToken = account.idToken
                ?: error("Google returned no ID token. Check the Web client ID and enable Google sign-in in Firebase Authentication.")
            val credential = com.google.firebase.auth.GoogleAuthProvider.getCredential(idToken, null)
            busy = true
            status = "Signing in..."
            auth.signInWithCredential(credential).addOnCompleteListener { task ->
                busy = false
                if (task.isSuccessful) {
                    currentUser = auth.currentUser
                    conflict = false
                    context.getSharedPreferences("app_entry", 0).edit().putBoolean("choice_made", true).apply()
                    status = "Signed in successfully."
                    SyncScheduler.requestNow(context)
                    if (isFirstLaunch) onBack()
                } else {
                    val failure = task.exception
                    val code = (failure as? com.google.firebase.auth.FirebaseAuthException)?.errorCode
                    status = if (code.isNullOrBlank()) {
                        failure?.localizedMessage ?: "Firebase sign-in failed."
                    } else {
                        "Firebase sign-in failed ($code): ${failure.localizedMessage ?: "Please check Firebase Google provider settings."}"
                    }
                }
            }
        } catch (error: com.google.android.gms.common.api.ApiException) {
            val detail = com.google.android.gms.auth.api.signin.GoogleSignInStatusCodes.getStatusCodeString(error.statusCode)
            status = if (error.statusCode == com.google.android.gms.auth.api.signin.GoogleSignInStatusCodes.SIGN_IN_CANCELLED) {
                "Google sign-in was cancelled by the account picker (code ${error.statusCode}: $detail)."
            } else {
                "Google sign-in failed: $detail (code ${error.statusCode}). Check the Android OAuth client package name and SHA-1 certificate in Firebase/Google Cloud."
            }
        } catch (error: Exception) {
            status = error.localizedMessage ?: "Google sign-in failed. Please try again."
        }
    }

    suspend fun uploadLocal(userId: String, payload: String, expectedRemoteHash: String? = null) {
        require(payload.toByteArray(Charsets.UTF_8).size <= 850_000) {
            "Cloud snapshot is too large for one Firestore document. Export a local JSON backup."
        }
        val hash = cloudPayloadHash(payload)
        val ref = firestore.collection("users").document(userId).collection("backups").document("latest")
        firestore.runTransaction { transaction ->
            val current = transaction.get(ref)
            val currentPayload = current.getString("payload")
            val currentHash = current.getString("sha256")
                ?: currentPayload?.let { cloudPayloadHash(it) }
            if (expectedRemoteHash != null) {
                val expectedMatches = if (expectedRemoteHash.isEmpty()) {
                    currentPayload.isNullOrBlank()
                } else {
                    currentHash == expectedRemoteHash
                }
                check(expectedMatches) {
                    "Cloud snapshot changed on another device. Run Sync now and resolve the conflict before uploading."
                }
            }
            transaction.set(ref, mapOf(
                "format" to "r-billing-cloud-v1",
                "payload" to payload,
                "sha256" to hash,
                "revision" to com.google.firebase.firestore.FieldValue.increment(1),
                "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
            ))
            true
        }.await()
        context.getSharedPreferences("cloud_sync", 0).edit()
            .putString("last_hash_$userId", hash).putBoolean("conflict_$userId", false).apply()
    }

    suspend fun restoreRemote(userId: String, payload: String, hash: String) {
        restoreBackup(context, db, payload)
        context.getSharedPreferences("cloud_sync", 0).edit().putString("last_hash_$userId", hash).apply()
    }

    if (isFirstLaunch) {
        RiderWelcomeScreen(
            busy = busy,
            message = status.ifBlank { if (googleClientId.isBlank()) "Google sign-in setup is incomplete. Configure the Web client ID." else "" },
            googleEnabled = googleClientId.isNotBlank() && !busy,
            onGoogle = {
                status = ""
                googleSignInClient.signOut().addOnCompleteListener { googleSignInLauncher.launch(googleSignInClient.signInIntent) }
            },
            onOffline = onContinueOffline
        )
    } else {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
            if (currentUser == null) {
                Button(
                    enabled = !busy && googleClientId.isNotBlank(),
                    onClick = { status = ""; googleSignInClient.signOut().addOnCompleteListener { googleSignInLauncher.launch(googleSignInClient.signInIntent) } },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Continue with Google") }
                if (googleClientId.isBlank()) {
                    Text("Google sign-in setup is incomplete. Configure the Web client ID.", color = MaterialTheme.colorScheme.error)
                }
            } else {
                val uid = currentUser!!.uid
                val profilePhotoUrl = currentUser?.photoUrl?.toString().orEmpty()
                val profileBitmap = androidx.compose.runtime.produceState<android.graphics.Bitmap?>(initialValue = null, profilePhotoUrl) {
                    value = if (profilePhotoUrl.isBlank()) null else runCatching {
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            java.net.URL(profilePhotoUrl).openStream().use(android.graphics.BitmapFactory::decodeStream)
                        }
                    }.getOrNull()
                }.value
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 20.dp),
                    horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
                ) {
                    if (profileBitmap != null) {
                        androidx.compose.foundation.Image(
                            bitmap = profileBitmap.asImageBitmap(),
                            contentDescription = "Profile photo",
                            modifier = Modifier.size(76.dp).clip(androidx.compose.foundation.shape.CircleShape),
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop
                        )
                    } else {
                        androidx.compose.foundation.layout.Box(
                            modifier = Modifier.size(76.dp)
                                .clip(androidx.compose.foundation.shape.CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = androidx.compose.ui.Alignment.Center
                        ) {
                            Text(
                                text = currentUser?.displayName?.firstOrNull()?.uppercase() ?: "R",
                                color = MaterialTheme.colorScheme.onPrimary,
                                style = MaterialTheme.typography.headlineMedium
                            )
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    Text(currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "Google account")
                    Spacer(Modifier.height(6.dp))
                    Text(currentUser?.email.orEmpty())
                }
                if (conflict) {
                    Text("Conflict choice", style = MaterialTheme.typography.titleMedium)
                    OutlinedButton(enabled = !busy, onClick = {
                        busy = true
                        scope.launch {
                            try {
                                val payload = createBackup(context, db)
                                val latest = firestore.collection("users").document(uid).collection("backups").document("latest").get().await()
                                val latestPayload = latest.getString("payload")
                                val expectedHash = if (latestPayload.isNullOrBlank()) "" else latest.getString("sha256") ?: cloudPayloadHash(latestPayload)
                                uploadLocal(uid, payload, expectedRemoteHash = expectedHash)
                                conflict = false
                                status = "Conflict resolved: this device's records are now the cloud snapshot."
                            } catch (e: Exception) { status = e.localizedMessage ?: "Upload failed." }
                            finally { busy = false }
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text("Keep this device (upload local)") }
                    OutlinedButton(enabled = !busy, onClick = {
                        busy = true
                        scope.launch {
                            try {
                                val doc = firestore.collection("users").document(uid).collection("backups").document("latest").get().await()
                                val payload = doc.getString("payload") ?: error("Cloud snapshot is missing.")
                                val hash = doc.getString("sha256") ?: cloudPayloadHash(payload)
                                restoreRemote(uid, payload, hash)
                                conflict = false
                                status = "Conflict resolved: cloud records replaced this device's records."
                            } catch (e: Exception) { status = e.localizedMessage ?: "Cloud restore failed." }
                            finally { busy = false }
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text("Keep cloud (restore to this device)") }
                }
                OutlinedButton(enabled = !busy, onClick = {
                    busy = true
                    scope.launch {
                        try {
                            val doc = firestore.collection("users").document(uid).collection("backups").document("latest").get().await()
                            val payload = doc.getString("payload") ?: error("No cloud backup found.")
                            val hash = doc.getString("sha256") ?: cloudPayloadHash(payload)
                            restoreRemote(uid, payload, hash)
                            conflict = false
                            status = "Cloud snapshot restored. This device's current records were replaced."
                        } catch (e: Exception) { status = e.localizedMessage ?: "Cloud restore failed." }
                        finally { busy = false }
                    }
                }, modifier = Modifier.fillMaxWidth()) { Text("Restore cloud to this device") }
                OutlinedButton(enabled = !busy, onClick = {
                    auth.signOut()
                                googleSignInClient.signOut()
                    currentUser = null
                    conflict = false
                    status = "Signed out."
                }, modifier = Modifier.fillMaxWidth()) { Text("Sign out") }
            }
            Spacer(Modifier.height(12.dp))
            if (busy) CircularProgressIndicator()
            if (status.isNotBlank()) Text(status, style = MaterialTheme.typography.bodyMedium, color = if (status.contains("failed", true) || status.contains("error", true)) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(12.dp))
            OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Back") }
        }
    }
}

internal suspend fun createBackup(context: Context, db: AppDatabase): String = db.withTransaction {
    val customers = db.customerDao().observeAll()
    val invoiceRows = db.invoiceDao().observeAll()
    val customerList = customers.first()
    val invoiceList = invoiceRows.first()
    val productList = db.productDao().observeAll().first()
    val ops = db.businessOperationsDao()
    val supplierList = ops.observeSuppliers().first()
    val purchaseList = ops.observePurchases().first()
    val expenseList = ops.observeExpenses().first()
    val quotationList = ops.observeQuotations().first()
    val challanList = ops.observeChallans().first()
    val prefs = context.getSharedPreferences("business_profile", 0)
    val profile = JSONObject().put("name", prefs.getString("name", "")).put("address", prefs.getString("address", ""))
        .put("phone", prefs.getString("phone", "")).put("gstin", prefs.getString("gstin", ""))
    val root = JSONObject().put("format", "r-billing-backup-v1").put("businessProfile", profile)
    val cArray = JSONArray()
    customerList.forEach { c ->
        cArray.put(JSONObject().put("id", c.id).put("name", c.name).put("phone", c.phone).put("email", c.email)
            .put("address", c.address).put("taxNumber", c.taxNumber).put("createdAt", c.createdAt))
    }
    val pArray = JSONArray()
    productList.forEach { product ->
        pArray.put(JSONObject().put("id", product.id).put("name", product.name).put("sku", product.sku)
            .put("unit", product.unit).put("stockQuantity", product.stockQuantity)
            .put("lowStockThreshold", product.lowStockThreshold).put("updatedAt", product.updatedAt).put("barcode", product.barcode))
    }
    val iArray = JSONArray()
    invoiceList.forEach { inv ->
        val items = db.invoiceDao().getWithItems(inv.id)?.items.orEmpty()
        val rows = JSONArray()
        items.forEach { it -> rows.put(JSONObject().put("id", it.id).put("invoiceId", it.invoiceId).put("description", it.description)
            .put("quantity", it.quantity).put("unitPricePaise", it.unitPricePaise).put("lineTotalPaise", it.lineTotalPaise).put("productId", it.productId ?: JSONObject.NULL)) }
        val paymentRows = JSONArray()
        db.paymentDao().getForInvoice(inv.id).forEach { payment ->
            paymentRows.put(JSONObject().put("id", payment.id).put("invoiceId", payment.invoiceId)
                .put("amountPaise", payment.amountPaise).put("paidAt", payment.paidAt)
                .put("method", payment.method).put("note", payment.note))
        }
        iArray.put(JSONObject().put("id", inv.id).put("invoiceNumber", inv.invoiceNumber).put("customerId", inv.customerId ?: JSONObject.NULL)
            .put("issueDate", inv.issueDate).put("dueDate", inv.dueDate ?: JSONObject.NULL).put("subtotalPaise", inv.subtotalPaise)
            .put("taxPaise", inv.taxPaise).put("discountPaise", inv.discountPaise).put("totalPaise", inv.totalPaise)
            .put("notes", inv.notes).put("status", inv.status).put("createdAt", inv.createdAt)
            .put("paidPaise", inv.paidPaise).put("items", rows).put("payments", paymentRows))
    }
    val supplierArray = JSONArray()
    supplierList.forEach { v -> supplierArray.put(JSONObject().put("id",v.id).put("name",v.name).put("phone",v.phone).put("email",v.email).put("address",v.address).put("gstin",v.gstin).put("createdAt",v.createdAt)) }
    val purchaseArray = JSONArray()
    purchaseList.forEach { v ->
        val rows = JSONArray()
        ops.getPurchaseItems(v.id).forEach { item -> rows.put(JSONObject().put("id",item.id).put("purchaseInvoiceId",item.purchaseInvoiceId).put("productId",item.productId ?: JSONObject.NULL).put("description",item.description).put("quantity",item.quantity).put("unitPricePaise",item.unitPricePaise).put("lineTotalPaise",item.lineTotalPaise)) }
        purchaseArray.put(JSONObject().put("id",v.id).put("purchaseNumber",v.purchaseNumber).put("supplierId",v.supplierId ?: JSONObject.NULL).put("purchaseDate",v.purchaseDate).put("subtotalPaise",v.subtotalPaise).put("taxPaise",v.taxPaise).put("discountPaise",v.discountPaise).put("totalPaise",v.totalPaise).put("paidPaise",v.paidPaise).put("notes",v.notes).put("createdAt",v.createdAt).put("items",rows))
    }
    val expenseArray = JSONArray()
    expenseList.forEach { v -> expenseArray.put(JSONObject().put("id",v.id).put("title",v.title).put("category",v.category).put("amountPaise",v.amountPaise).put("expenseDate",v.expenseDate).put("paymentMethod",v.paymentMethod).put("note",v.note)) }
    val quotationArray = JSONArray()
    quotationList.forEach { v ->
        val rows = JSONArray()
        ops.getQuotationItems(v.id).forEach { item -> rows.put(JSONObject().put("id",item.id).put("quotationId",item.quotationId).put("description",item.description).put("quantity",item.quantity).put("unitPricePaise",item.unitPricePaise).put("lineTotalPaise",item.lineTotalPaise)) }
        quotationArray.put(JSONObject().put("id",v.id).put("quotationNumber",v.quotationNumber).put("customerId",v.customerId ?: JSONObject.NULL).put("issueDate",v.issueDate).put("validUntil",v.validUntil ?: JSONObject.NULL).put("subtotalPaise",v.subtotalPaise).put("taxPaise",v.taxPaise).put("discountPaise",v.discountPaise).put("totalPaise",v.totalPaise).put("notes",v.notes).put("convertedInvoiceId",v.convertedInvoiceId ?: JSONObject.NULL).put("items",rows))
    }
    val challanArray = JSONArray()
    challanList.forEach { v ->
        val rows = JSONArray()
        ops.getChallanItems(v.id).forEach { item -> rows.put(JSONObject().put("id",item.id).put("challanId",item.challanId).put("description",item.description).put("quantity",item.quantity).put("unit",item.unit)) }
        challanArray.put(JSONObject().put("id",v.id).put("challanNumber",v.challanNumber).put("customerId",v.customerId ?: JSONObject.NULL).put("challanDate",v.challanDate).put("reference",v.reference).put("notes",v.notes).put("convertedInvoiceId",v.convertedInvoiceId ?: JSONObject.NULL).put("items",rows))
    }
    root.put("customers", cArray).put("invoices", iArray).put("products", pArray)
        .put("suppliers",supplierArray).put("purchases",purchaseArray).put("expenses",expenseArray)
        .put("quotations",quotationArray).put("challans",challanArray).toString(2)
}

internal suspend fun restoreBackup(context: Context, db: AppDatabase, raw: String) {
    val root = JSONObject(raw)
    require(root.optString("format") == "r-billing-backup-v1") { "Unsupported backup format" }
    val customers = mutableListOf<Customer>()
    val ca = root.getJSONArray("customers")
    for (i in 0 until ca.length()) {
        val o = ca.getJSONObject(i)
        customers += Customer(o.getLong("id"), o.getString("name"), o.optString("phone"), o.optString("email"), o.optString("address"), o.optString("taxNumber"), o.optLong("createdAt"))
    }
    val products = mutableListOf<Product>()
    val productArray = root.optJSONArray("products")
    if (productArray != null) {
        for (i in 0 until productArray.length()) {
            val o = productArray.getJSONObject(i)
            products += Product(o.getLong("id"), o.getString("name"), o.optString("sku"), o.optString("unit", "pcs"),
                o.optDouble("stockQuantity"), o.optDouble("lowStockThreshold", 5.0), o.optLong("updatedAt"), o.optString("barcode"))
        }
    }
    val invoices = mutableListOf<Invoice>()
    val items = mutableListOf<InvoiceItem>()
    val payments = mutableListOf<Payment>()
    val ia = root.getJSONArray("invoices")
    for (i in 0 until ia.length()) {
        val o = ia.getJSONObject(i)
        val customerId = if (o.isNull("customerId")) null else o.getLong("customerId")
        val dueDate = if (o.isNull("dueDate")) null else o.getLong("dueDate")
        invoices += Invoice(o.getLong("id"), o.getString("invoiceNumber"), customerId, o.optLong("issueDate"),
            dueDate, o.optLong("subtotalPaise"), o.optLong("taxPaise"), o.optLong("discountPaise"), o.optLong("totalPaise"),
            o.optString("notes"), o.optString("status", "UNPAID"), o.optLong("createdAt"), o.optLong("paidPaise"))
        val arr = o.getJSONArray("items")
        for (j in 0 until arr.length()) {
            val item = arr.getJSONObject(j)
            items += InvoiceItem(item.getLong("id"), item.getLong("invoiceId"), item.getString("description"),
                item.optDouble("quantity", 1.0), item.optLong("unitPricePaise"), item.optLong("lineTotalPaise"), if (item.isNull("productId")) null else item.getLong("productId"))
        }
        val paymentArray = o.optJSONArray("payments")
        if (paymentArray != null) {
            for (j in 0 until paymentArray.length()) {
                val payment = paymentArray.getJSONObject(j)
                payments += Payment(payment.optLong("id"), payment.getLong("invoiceId"), payment.getLong("amountPaise"),
                    payment.optLong("paidAt"), payment.optString("method", "OTHER"), payment.optString("note"))
            }
        }
    }
    val suppliers = mutableListOf<Supplier>()
    root.optJSONArray("suppliers")?.let { a -> for (i in 0 until a.length()) { val o=a.getJSONObject(i); suppliers += Supplier(o.getLong("id"),o.getString("name"),o.optString("phone"),o.optString("email"),o.optString("address"),o.optString("gstin"),o.optLong("createdAt")) } }
    val purchases = mutableListOf<PurchaseInvoice>(); val purchaseItems = mutableListOf<PurchaseItem>()
    root.optJSONArray("purchases")?.let { a -> for (i in 0 until a.length()) { val o=a.getJSONObject(i); purchases += PurchaseInvoice(o.getLong("id"),o.getString("purchaseNumber"),if(o.isNull("supplierId")) null else o.getLong("supplierId"),o.optLong("purchaseDate"),o.optLong("subtotalPaise"),o.optLong("taxPaise"),o.optLong("discountPaise"),o.optLong("totalPaise"),o.optLong("paidPaise"),o.optString("notes"),o.optLong("createdAt")); val rows=o.optJSONArray("items"); if(rows!=null) for(j in 0 until rows.length()){val x=rows.getJSONObject(j);purchaseItems+=PurchaseItem(x.getLong("id"),x.getLong("purchaseInvoiceId"),if(x.isNull("productId"))null else x.getLong("productId"),x.getString("description"),x.getDouble("quantity"),x.getLong("unitPricePaise"),x.getLong("lineTotalPaise"))} } }
    val expenses = mutableListOf<Expense>()
    root.optJSONArray("expenses")?.let { a -> for(i in 0 until a.length()){val o=a.getJSONObject(i);expenses+=Expense(o.getLong("id"),o.getString("title"),o.optString("category","Other"),o.getLong("amountPaise"),o.optLong("expenseDate"),o.optString("paymentMethod","Cash"),o.optString("note"))} }
    val quotations = mutableListOf<Quotation>(); val quotationItems = mutableListOf<QuotationItem>()
    root.optJSONArray("quotations")?.let { a -> for(i in 0 until a.length()){val o=a.getJSONObject(i);quotations+=Quotation(o.getLong("id"),o.getString("quotationNumber"),if(o.isNull("customerId"))null else o.getLong("customerId"),o.optLong("issueDate"),if(o.isNull("validUntil"))null else o.getLong("validUntil"),o.optLong("subtotalPaise"),o.optLong("taxPaise"),o.optLong("discountPaise"),o.optLong("totalPaise"),o.optString("notes"),if(o.isNull("convertedInvoiceId"))null else o.getLong("convertedInvoiceId"));val rows=o.optJSONArray("items");if(rows!=null)for(j in 0 until rows.length()){val x=rows.getJSONObject(j);quotationItems+=QuotationItem(x.getLong("id"),x.getLong("quotationId"),x.getString("description"),x.getDouble("quantity"),x.getLong("unitPricePaise"),x.getLong("lineTotalPaise"))}}}
    val challans = mutableListOf<DeliveryChallan>(); val challanItems = mutableListOf<DeliveryChallanItem>()
    root.optJSONArray("challans")?.let { a -> for(i in 0 until a.length()){val o=a.getJSONObject(i);challans+=DeliveryChallan(o.getLong("id"),o.getString("challanNumber"),if(o.isNull("customerId"))null else o.getLong("customerId"),o.optLong("challanDate"),o.optString("reference"),o.optString("notes"),if(o.isNull("convertedInvoiceId"))null else o.getLong("convertedInvoiceId"));val rows=o.optJSONArray("items");if(rows!=null)for(j in 0 until rows.length()){val x=rows.getJSONObject(j);challanItems+=DeliveryChallanItem(x.getLong("id"),x.getLong("challanId"),x.getString("description"),x.getDouble("quantity"),x.optString("unit","pcs"))}}}
    require(customers.all { it.id > 0L && it.name.isNotBlank() }) { "Invalid customer in backup" }
    require(customers.map { it.id }.distinct().size == customers.size) { "Duplicate customer IDs" }
    require(products.all { it.id > 0L && it.name.isNotBlank() && it.unit.isNotBlank() && it.stockQuantity.isFinite() && it.stockQuantity >= 0.0 && it.lowStockThreshold.isFinite() && it.lowStockThreshold >= 0.0 }) { "Invalid product in backup" }
    require(products.map { it.id }.distinct().size == products.size) { "Duplicate product IDs" }
    require(invoices.all { it.id > 0L && it.invoiceNumber.isNotBlank() && it.subtotalPaise >= 0L && it.taxPaise >= 0L && it.discountPaise >= 0L && it.totalPaise >= 0L && it.paidPaise in 0L..it.totalPaise }) { "Invalid invoice in backup" }
    require(invoices.map { it.id }.distinct().size == invoices.size) { "Duplicate invoice IDs" }
    require(invoices.map { it.invoiceNumber }.distinct().size == invoices.size) { "Duplicate invoice numbers" }
    val customerIds = customers.map { it.id }.toSet()
    val invoiceIds = invoices.map { it.id }.toSet()
    val productIds = products.map { it.id }.toSet()
    require(invoices.all { it.customerId == null || it.customerId in customerIds }) { "Invoice refers to a missing customer" }
    require(items.all { it.id > 0L && it.invoiceId in invoiceIds && (it.productId == null || it.productId in productIds) && it.description.isNotBlank() && it.quantity.isFinite() && it.quantity > 0.0 && it.unitPricePaise >= 0L && it.lineTotalPaise >= 0L }) { "Invalid invoice item or missing linked product in backup" }
    require(items.map { it.id }.distinct().size == items.size) { "Duplicate invoice item IDs" }
    require(invoices.all { invoice ->
        val invoiceItems = items.filter { it.invoiceId == invoice.id }
        invoiceItems.isNotEmpty() &&
            runCatching {
                val subtotal = invoiceItems.fold(0L) { sum, item -> Math.addExact(sum, item.lineTotalPaise) }
                val computedTotal = Math.subtractExact(Math.addExact(subtotal, invoice.taxPaise), invoice.discountPaise)
                subtotal == invoice.subtotalPaise && computedTotal == invoice.totalPaise
            }.getOrDefault(false)
    }) { "Invoice totals do not match invoice line items" }
    require(items.all { item ->
        runCatching { BigDecimal.valueOf(item.quantity).multiply(BigDecimal.valueOf(item.unitPricePaise)).setScale(0, RoundingMode.HALF_UP).longValueExact() == item.lineTotalPaise }.getOrDefault(false)
    }) { "Invoice line total does not match quantity and unit price" }
    require(payments.all { it.id > 0L && it.invoiceId in invoiceIds && it.amountPaise > 0L && it.method.isNotBlank() }) { "Invalid payment in backup" }
    require(payments.map { it.id }.distinct().size == payments.size) { "Duplicate payment IDs" }
    invoices.forEach { invoice ->
        val invoicePayments = payments.filter { it.invoiceId == invoice.id }
        val recorded = invoicePayments.fold(0L) { total, payment ->
            require(payment.amountPaise <= Long.MAX_VALUE - total) { "Payment total overflow for invoice ${invoice.invoiceNumber}" }
            total + payment.amountPaise
        }
        require(recorded == invoice.paidPaise || (invoicePayments.isEmpty() && invoice.paidPaise > 0L)) {
            "Payment records do not match invoice ${invoice.invoiceNumber}"
        }
    }
    require(suppliers.all { it.id > 0L && it.name.isNotBlank() } && suppliers.map { it.id }.distinct().size == suppliers.size) { "Invalid suppliers in backup" }
    require(purchases.all { it.id > 0L && it.purchaseNumber.isNotBlank() && it.subtotalPaise >= 0L && it.taxPaise >= 0L && it.discountPaise >= 0L && it.totalPaise >= 0L && it.paidPaise in 0L..it.totalPaise && (it.supplierId == null || suppliers.any { s -> s.id == it.supplierId }) }) { "Invalid purchases in backup" }
    require(purchases.map { it.id }.distinct().size == purchases.size && purchases.map { it.purchaseNumber }.distinct().size == purchases.size) { "Duplicate purchase records" }
    require(purchaseItems.all { it.id > 0L && purchases.any { p -> p.id == it.purchaseInvoiceId } && (it.productId == null || it.productId in productIds) && it.description.isNotBlank() && it.quantity.isFinite() && it.quantity > 0 && it.unitPricePaise >= 0 && it.lineTotalPaise >= 0 }) { "Invalid purchase items" }
    require(purchaseItems.map { it.id }.distinct().size == purchaseItems.size) { "Duplicate purchase item IDs" }
    require(purchases.all { purchase ->
        val rows = purchaseItems.filter { it.purchaseInvoiceId == purchase.id }
        rows.isNotEmpty() && runCatching {
            val subtotal = rows.fold(0L) { sum, item -> Math.addExact(sum, item.lineTotalPaise) }
            val total = Math.subtractExact(Math.addExact(subtotal, purchase.taxPaise), purchase.discountPaise)
            subtotal == purchase.subtotalPaise && total == purchase.totalPaise
        }.getOrDefault(false)
    }) { "Purchase totals do not match purchase line items" }
    require(purchaseItems.all { item ->
        runCatching { BigDecimal.valueOf(item.quantity).multiply(BigDecimal.valueOf(item.unitPricePaise)).setScale(0, RoundingMode.HALF_UP).longValueExact() == item.lineTotalPaise }.getOrDefault(false)
    }) { "Purchase line total does not match quantity and unit cost" }
    require(expenses.all { it.id > 0L && it.title.isNotBlank() && it.amountPaise > 0L } && expenses.map { it.id }.distinct().size == expenses.size) { "Invalid expenses in backup" }
    require(quotations.all { it.id > 0L && it.quotationNumber.isNotBlank() && it.subtotalPaise >= 0L && it.taxPaise >= 0L && it.discountPaise >= 0L && it.totalPaise >= 0L && (it.customerId == null || it.customerId in customerIds) } && quotations.map { it.id }.distinct().size == quotations.size && quotations.map { it.quotationNumber }.distinct().size == quotations.size) { "Invalid quotations in backup" }
    require(quotations.all { it.convertedInvoiceId == null || it.convertedInvoiceId in invoiceIds }) { "Quotation refers to a missing converted invoice" }
    require(quotationItems.all { it.id > 0L && quotations.any { q -> q.id == it.quotationId } && it.description.isNotBlank() && it.quantity.isFinite() && it.quantity > 0 && it.unitPricePaise >= 0 && it.lineTotalPaise >= 0 }) { "Invalid quotation items" }
    require(quotationItems.map { it.id }.distinct().size == quotationItems.size) { "Duplicate quotation item IDs" }
    require(quotations.all { quotation ->
        val rows = quotationItems.filter { it.quotationId == quotation.id }
        rows.isNotEmpty() && runCatching {
            val subtotal = rows.fold(0L) { sum, item -> Math.addExact(sum, item.lineTotalPaise) }
            val total = Math.subtractExact(Math.addExact(subtotal, quotation.taxPaise), quotation.discountPaise)
            subtotal == quotation.subtotalPaise && total == quotation.totalPaise
        }.getOrDefault(false)
    }) { "Quotation totals do not match quotation line items" }
    require(quotationItems.all { item ->
        runCatching { BigDecimal.valueOf(item.quantity).multiply(BigDecimal.valueOf(item.unitPricePaise)).setScale(0, RoundingMode.HALF_UP).longValueExact() == item.lineTotalPaise }.getOrDefault(false)
    }) { "Quotation line total does not match quantity and unit price" }
    require(challans.all { it.id > 0L && it.challanNumber.isNotBlank() && (it.customerId == null || it.customerId in customerIds) } && challans.map { it.id }.distinct().size == challans.size && challans.map { it.challanNumber }.distinct().size == challans.size) { "Invalid delivery challans in backup" }
    require(challans.all { it.convertedInvoiceId == null || it.convertedInvoiceId in invoiceIds }) { "Delivery challan refers to a missing converted invoice" }
    require(challanItems.all { it.id > 0L && challans.any { c -> c.id == it.challanId } && it.description.isNotBlank() && it.quantity.isFinite() && it.quantity > 0 }) { "Invalid delivery challan items" }
    require(challanItems.map { it.id }.distinct().size == challanItems.size) { "Duplicate delivery challan item IDs" }
    require(challans.all { challan -> challanItems.any { it.challanId == challan.id } }) { "Delivery challan has no items" }
    db.withTransaction {
        // Restore is a full replacement, not an upsert that leaves records absent
        // from the selected backup behind.
        val ops = db.businessOperationsDao()
        ops.deleteAllPurchaseItems(); ops.deleteAllPurchases()
        ops.deleteAllQuotationItems(); ops.deleteAllQuotations()
        ops.deleteAllChallanItems(); ops.deleteAllChallans()
        ops.deleteAllExpenses(); ops.deleteAllSuppliers()
        db.invoiceDao().deleteAll()
        db.paymentDao().deleteAll()
        db.customerDao().deleteAll()
        db.productDao().deleteAll()
        db.customerDao().restoreAll(customers)
        db.productDao().restoreAll(products)
        db.invoiceDao().restoreInvoices(invoices)
        db.invoiceDao().restoreItems(items)
        db.paymentDao().restoreAll(payments)
        ops.restoreSuppliers(suppliers)
        ops.restorePurchases(purchases)
        ops.restorePurchaseItems(purchaseItems)
        ops.restoreExpenses(expenses)
        ops.restoreQuotations(quotations)
        ops.restoreQuotationItems(quotationItems)
        ops.restoreChallans(challans)
        ops.restoreChallanItems(challanItems)
    }
    // Restore the business profile only after the database replacement succeeds.
    // Older backup files may not contain this object, so leave the current profile intact.
    root.optJSONObject("businessProfile")?.let { profile ->
        context.getSharedPreferences("business_profile", 0).edit()
            .putString("name", profile.optString("name", ""))
            .putString("address", profile.optString("address", ""))
            .putString("phone", profile.optString("phone", ""))
            .putString("gstin", profile.optString("gstin", ""))
            .apply()
    }
}
