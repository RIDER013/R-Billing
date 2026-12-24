package com.rider.invoxa

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.ui.platform.LocalContext
import android.content.Context
import android.content.Intent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rider.invoxa.data.*
import java.math.BigDecimal
import java.math.RoundingMode

private data class OperationLineDraft(val description: String = "", val quantity: String = "1", val unitPrice: String = "", val productId: Long? = null, val unit: String = "pcs")

private fun parsePaise(value: String): Long? = value.toBigDecimalOrNull()?.takeIf { it.signum() >= 0 }?.multiply(BigDecimal(100))?.setScale(0, RoundingMode.HALF_UP)?.let { runCatching { it.longValueExact() }.getOrNull() }
private fun parseLineTotal(quantity: Double, unitPricePaise: Long): Long? = runCatching { BigDecimal.valueOf(quantity).multiply(BigDecimal.valueOf(unitPricePaise)).setScale(0, RoundingMode.HALF_UP).longValueExact() }.getOrNull()
private fun parseOperationDate(value: String): Long? = runCatching { SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }.parse(value)?.time }.getOrNull()
private fun shareOperationText(context: Context, title: String, body: String) {
    context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_SUBJECT, title); putExtra(Intent.EXTRA_TEXT, body) }, title))
}

@Composable
internal fun OperationsScreen(
    suppliers: List<Supplier>, purchases: List<PurchaseInvoice>, expenses: List<Expense>,
    quotations: List<Quotation>, challans: List<DeliveryChallan>, invoices: List<Invoice>, customers: List<Customer>, products: List<Product>,
    initialTab: String = "Suppliers", onBack: () -> Unit, onAddSupplier: (Supplier) -> Unit, onUpdateSupplier: (Supplier) -> Unit, onDeleteSupplier: (Supplier) -> Unit,
    onAddExpense: (Expense) -> Unit, onUpdateExpense: (Expense) -> Unit, onDeleteExpense: (Expense) -> Unit,
    onDeletePurchase: (PurchaseInvoice) -> Unit, onDeleteQuotation: (Quotation) -> Unit, onDeleteChallan: (DeliveryChallan) -> Unit,
    onAddPurchase: (PurchaseInvoice, List<PurchaseItem>) -> Unit,
    onAddQuotation: (Quotation, List<QuotationItem>) -> Unit,
    onConvertQuotation: (Quotation) -> Unit,
    onAddChallan: (DeliveryChallan, List<DeliveryChallanItem>) -> Unit,
    onConvertChallan: (DeliveryChallan) -> Unit,
    purchaseItems: List<PurchaseItem>, quotationItems: List<QuotationItem>, challanItems: List<DeliveryChallanItem>,
    onUpdatePurchase: (PurchaseInvoice, List<PurchaseItem>) -> Unit,
    onUpdateQuotation: (Quotation, List<QuotationItem>) -> Unit,
    onUpdateChallan: (DeliveryChallan, List<DeliveryChallanItem>) -> Unit
) {
    var tab by rememberSaveable { mutableStateOf(initialTab) }
    var supplierEditId by remember { mutableStateOf<Long?>(null) }; var supplierName by remember { mutableStateOf("") }; var supplierPhone by remember { mutableStateOf("") }; var supplierEmail by remember { mutableStateOf("") }; var supplierAddress by remember { mutableStateOf("") }; var supplierGstin by remember { mutableStateOf("") }
    val context = LocalContext.current
    var expenseEditId by remember { mutableStateOf<Long?>(null) }; var expenseName by remember { mutableStateOf("") }; var expenseCategory by remember { mutableStateOf("General") }; var expenseAmount by remember { mutableStateOf("") }; var expenseDate by remember { mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())) }; var expensePaymentMethod by remember { mutableStateOf("Cash") }; var expenseNote by remember { mutableStateOf("") }
    var purchaseEditId by remember { mutableStateOf<Long?>(null) }; var purchaseNo by remember { mutableStateOf("PUR-${System.currentTimeMillis()}") }; var purchaseSupplierId by remember { mutableStateOf<Long?>(null) }; var purchaseLines by remember { mutableStateOf(listOf(OperationLineDraft())) }; var purchaseMenuIndex by remember { mutableStateOf<Int?>(null) }; var purchaseTax by remember { mutableStateOf("0") }; var purchaseDiscount by remember { mutableStateOf("0") }; var purchasePaid by remember { mutableStateOf("0") }; var purchaseDate by remember { mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())) }; var purchaseNotes by remember { mutableStateOf("") }
    var quoteEditId by remember { mutableStateOf<Long?>(null) }; var quoteNo by remember { mutableStateOf("QT-${System.currentTimeMillis()}") }; var quoteCustomerId by remember { mutableStateOf<Long?>(null) }; var quoteLines by remember { mutableStateOf(listOf(OperationLineDraft())) }; var quoteTax by remember { mutableStateOf("0") }; var quoteDiscount by remember { mutableStateOf("0") }; var quoteNotes by remember { mutableStateOf("") }; var quoteValidUntil by remember { mutableStateOf("") }
    var challanEditId by remember { mutableStateOf<Long?>(null) }; var challanNo by remember { mutableStateOf("DC-${System.currentTimeMillis()}") }; var challanCustomerId by remember { mutableStateOf<Long?>(null) }; var challanReference by remember { mutableStateOf("") }; var challanNotes by remember { mutableStateOf("") }; var challanLines by remember { mutableStateOf(listOf(OperationLineDraft())) }; var reportFrom by remember { mutableStateOf("") }; var reportTo by remember { mutableStateOf("") }
    val operationsScrollState = rememberScrollState()
    LaunchedEffect(initialTab) { tab = initialTab; operationsScrollState.scrollTo(0) }
    LaunchedEffect(tab) { operationsScrollState.scrollTo(0) }
    Column(Modifier.fillMaxSize().verticalScroll(operationsScrollState).padding(16.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(Modifier.padding(16.dp)) {
                Text("Business Operations", color = MaterialTheme.colorScheme.onSurface, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Text("Suppliers • Purchases • Expenses • Reports", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
        }
        Spacer(Modifier.height(12.dp))
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(listOf("Suppliers", "Purchases", "Expenses"), listOf("Quotes", "Challans", "Reports")).forEach { group ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    group.forEach { t ->
                        Box(
                            Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                                .background(if (tab == t) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface)
                                .clickable { tab = t }
                                .padding(horizontal = 5.dp, vertical = 11.dp),
                            contentAlignment = androidx.compose.ui.Alignment.Center
                        ) {
                            Text(t, color = if (tab == t) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 12.sp, fontWeight = if (tab == t) FontWeight.Bold else FontWeight.Medium)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        when (tab) {
            "Suppliers" -> {
                OutlinedTextField(supplierName, { supplierName = it }, label = { Text("Supplier name") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(supplierPhone, { supplierPhone = it }, label = { Text("Phone") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(supplierEmail, { supplierEmail = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(supplierAddress, { supplierAddress = it }, label = { Text("Address") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(supplierGstin, { supplierGstin = it }, label = { Text("GSTIN") }, modifier = Modifier.fillMaxWidth())
                Button(onClick = {
                    val current = suppliers.firstOrNull { it.id == supplierEditId }
                    val value = Supplier(id=current?.id ?: 0L,name=supplierName.trim(),phone=supplierPhone.trim(),email=supplierEmail.trim(),address=supplierAddress.trim(),gstin=supplierGstin.trim(),createdAt=current?.createdAt ?: System.currentTimeMillis())
                    if (current == null) onAddSupplier(value) else onUpdateSupplier(value)
                    supplierEditId=null; supplierName=""; supplierPhone=""; supplierEmail=""; supplierAddress=""; supplierGstin=""
                }, enabled=supplierName.isNotBlank(), modifier=Modifier.fillMaxWidth()) { Text(if(supplierEditId==null) "Add supplier" else "Update supplier") }
                LazyColumn(Modifier.heightIn(max = 360.dp)) { items(suppliers, key={it.id}) { supplier -> ListItem(headlineContent={Text(supplier.name)}, supportingContent={Text("${supplier.phone}  ${supplier.gstin}")}, trailingContent={Row { TextButton(onClick={supplierEditId=supplier.id;supplierName=supplier.name;supplierPhone=supplier.phone;supplierEmail=supplier.email;supplierAddress=supplier.address;supplierGstin=supplier.gstin}){Text("Edit")}; TextButton(onClick={onDeleteSupplier(supplier)}){Text("Delete")} }}) } }
            }
            "Expenses" -> {
                OutlinedTextField(expenseName,{expenseName=it},label={Text("Expense title")},modifier=Modifier.fillMaxWidth())
                OutlinedTextField(expenseCategory,{expenseCategory=it},label={Text("Category")},modifier=Modifier.fillMaxWidth())
                OutlinedTextField(expenseAmount,{expenseAmount=it},label={Text("Amount ₹")},modifier=Modifier.fillMaxWidth())
                OutlinedTextField(expenseDate,{expenseDate=it},label={Text("Expense date (yyyy-MM-dd)")},modifier=Modifier.fillMaxWidth())
                OutlinedTextField(expensePaymentMethod,{expensePaymentMethod=it},label={Text("Payment method")},modifier=Modifier.fillMaxWidth())
                OutlinedTextField(expenseNote,{expenseNote=it},label={Text("Note (optional)")},modifier=Modifier.fillMaxWidth())
                val parsedExpenseDate = parseOperationDate(expenseDate)
                val amount = expenseAmount.toBigDecimalOrNull()?.takeIf{it.signum()>0}?.multiply(BigDecimal(100))?.setScale(0,RoundingMode.HALF_UP)?.let{runCatching{it.longValueExact()}.getOrNull()}
                Button(onClick={
                    val current = expenses.firstOrNull { it.id == expenseEditId }
                    val value = Expense(id=current?.id ?: 0L,title=expenseName.trim(),category=expenseCategory.trim().ifBlank { "General" },amountPaise=amount!!,expenseDate=parsedExpenseDate!!,paymentMethod=expensePaymentMethod.trim().ifBlank { "Cash" },note=expenseNote.trim())
                    if(current==null) onAddExpense(value) else onUpdateExpense(value)
                    expenseEditId=null; expenseName=""; expenseAmount=""; expenseDate=SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()); expensePaymentMethod="Cash"; expenseNote=""
                },enabled=expenseName.isNotBlank()&&amount!=null&&parsedExpenseDate!=null&&expensePaymentMethod.isNotBlank(),modifier=Modifier.fillMaxWidth()){Text(if(expenseEditId==null) "Save expense" else "Update expense")}
                Text("Total expenses: ₹${"%.2f".format(expenses.sumOf{it.amountPaise}/100.0)}")
                LazyColumn(Modifier.heightIn(max = 360.dp)){items(expenses,key={it.id}){e->ListItem(headlineContent={Text(e.title)},supportingContent={Text("${e.category} • ₹${"%.2f".format(e.amountPaise/100.0)} • ${SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(e.expenseDate))} • ${e.paymentMethod}${if(e.note.isBlank()) "" else " • ${e.note}"}")},trailingContent={Row { TextButton(onClick={expenseEditId=e.id;expenseName=e.title;expenseCategory=e.category;expenseAmount=(e.amountPaise/100.0).toString();expenseDate=SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(e.expenseDate));expensePaymentMethod=e.paymentMethod;expenseNote=e.note}){Text("Edit")};TextButton(onClick={onDeleteExpense(e)}){Text("Delete")} }})}}
            }
            "Purchases" -> {
                OutlinedTextField(purchaseNo,{purchaseNo=it},label={Text("Purchase number")},modifier=Modifier.fillMaxWidth())
                OutlinedTextField(purchaseDate,{purchaseDate=it},label={Text("Purchase date (yyyy-MM-dd)")},modifier=Modifier.fillMaxWidth())
                OutlinedTextField(purchaseNotes,{purchaseNotes=it},label={Text("Purchase notes (optional)")},modifier=Modifier.fillMaxWidth())
                var supplierMenu by remember { mutableStateOf(false) }
                OutlinedButton(onClick={supplierMenu=true},modifier=Modifier.fillMaxWidth()){Text(suppliers.firstOrNull{it.id==purchaseSupplierId}?.name?: "Select supplier (optional)")}
                DropdownMenu(supplierMenu,{supplierMenu=false}) {
                    DropdownMenuItem(text={Text("No supplier")},onClick={purchaseSupplierId=null;supplierMenu=false})
                    suppliers.forEach { supplier -> DropdownMenuItem(text={Text(supplier.name)},onClick={purchaseSupplierId=supplier.id;supplierMenu=false}) }
                }
                Column(Modifier.fillMaxWidth().heightIn(max=280.dp)) {
                    purchaseLines.forEachIndexed { index, line ->
                        Text("Purchase item ${index + 1}", style=MaterialTheme.typography.labelLarge)
                        OutlinedButton(onClick={purchaseMenuIndex=index},modifier=Modifier.fillMaxWidth()){Text(products.firstOrNull{it.id==line.productId}?.name?: "Link inventory product (optional)")}
                        DropdownMenu(purchaseMenuIndex==index,{purchaseMenuIndex=null}) {
                            products.forEach { p -> DropdownMenuItem(text={Text(p.name)},onClick={purchaseLines=purchaseLines.mapIndexed{ i, old -> if(i==index) old.copy(productId=p.id,description=p.name) else old };purchaseMenuIndex=null}) }
                        }
                        OutlinedTextField(line.description,{v->purchaseLines=purchaseLines.mapIndexed{i,old->if(i==index)old.copy(description=v)else old}},label={Text("Item description")},modifier=Modifier.fillMaxWidth())
                        OutlinedTextField(line.quantity,{v->purchaseLines=purchaseLines.mapIndexed{i,old->if(i==index)old.copy(quantity=v)else old}},label={Text("Quantity received")},modifier=Modifier.fillMaxWidth())
                        OutlinedTextField(line.unitPrice,{v->purchaseLines=purchaseLines.mapIndexed{i,old->if(i==index)old.copy(unitPrice=v)else old}},label={Text("Unit cost ₹")},modifier=Modifier.fillMaxWidth())
                        if(purchaseLines.size>1) TextButton(onClick={purchaseLines=purchaseLines.filterIndexed{i,_->i!=index}}){Text("Remove item")}
                    }
                }
                OutlinedButton(onClick={purchaseLines=purchaseLines+OperationLineDraft()},modifier=Modifier.fillMaxWidth()){Text("Add purchase item")}
                OutlinedTextField(purchaseTax,{purchaseTax=it},label={Text("Purchase GST ₹")},modifier=Modifier.fillMaxWidth())
                OutlinedTextField(purchaseDiscount,{purchaseDiscount=it},label={Text("Discount ₹")},modifier=Modifier.fillMaxWidth())
                OutlinedTextField(purchasePaid,{purchasePaid=it},label={Text("Amount paid ₹")},modifier=Modifier.fillMaxWidth())
                val purchaseRows = purchaseLines.mapNotNull { line ->
                    val q=line.quantity.toDoubleOrNull()?.takeIf{it>0&&it.isFinite()}
                    val p=parsePaise(line.unitPrice)
                    val total=if(q!=null&&p!=null)parseLineTotal(q,p)else null
                    if(line.description.isBlank()||q==null||p==null||total==null)null else PurchaseItem(purchaseInvoiceId=0,productId=line.productId,description=line.description.trim(),quantity=q,unitPricePaise=p,lineTotalPaise=total)
                }
                val subtotal=if(purchaseRows.size==purchaseLines.size)runCatching{purchaseRows.fold(0L){sum,row->Math.addExact(sum,row.lineTotalPaise)}}.getOrNull()else null
                val tax=parsePaise(purchaseTax);val discount=parsePaise(purchaseDiscount);val paid=parsePaise(purchasePaid);val parsedPurchaseDate=parseOperationDate(purchaseDate)
                val total=if(subtotal!=null&&tax!=null&&discount!=null)runCatching{Math.subtractExact(Math.addExact(subtotal,tax),discount)}.getOrNull()?.takeIf{it>=0}else null
                Button(onClick={val current=purchases.firstOrNull{it.id==purchaseEditId};val value=PurchaseInvoice(id=current?.id?:0L,purchaseNumber=purchaseNo.trim(),supplierId=purchaseSupplierId,purchaseDate=parsedPurchaseDate!!,subtotalPaise=subtotal!!,taxPaise=tax!!,discountPaise=discount!!,totalPaise=total!!,paidPaise=paid!!,notes=purchaseNotes.trim(),createdAt=current?.createdAt?:System.currentTimeMillis());if(current==null)onAddPurchase(value,purchaseRows)else onUpdatePurchase(value,purchaseRows);purchaseEditId=null;purchaseNo="PUR-${System.currentTimeMillis()}";purchaseSupplierId=null;purchaseLines=listOf(OperationLineDraft());purchaseTax="0";purchaseDiscount="0";purchasePaid="0";purchaseDate=SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date());purchaseNotes=""},enabled=purchaseNo.isNotBlank()&&purchaseLines.isNotEmpty()&&purchaseRows.size==purchaseLines.size&&subtotal!=null&&tax!=null&&discount!=null&&total!=null&&paid!=null&&paid<=total&&parsedPurchaseDate!=null,modifier=Modifier.fillMaxWidth()){Text(if(purchaseEditId==null) "Save purchase + update stock" else "Update purchase + stock")}
                LazyColumn(Modifier.heightIn(max = 360.dp)){items(purchases,key={it.id}){p->ListItem(headlineContent={Text(p.purchaseNumber)},supportingContent={Text("${SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(p.purchaseDate))} • ${suppliers.firstOrNull{it.id==p.supplierId}?.name?:"No supplier"} • Total ₹${"%.2f".format(p.totalPaise/100.0)} • Paid ₹${"%.2f".format(p.paidPaise/100.0)} • Due ₹${"%.2f".format((p.totalPaise-p.paidPaise).coerceAtLeast(0)/100.0)}${if(p.notes.isBlank()) "" else " • ${p.notes}"} • Items: ${purchaseItems.filter { it.purchaseInvoiceId == p.id }.joinToString(", ") { it.description }}")},trailingContent={Row { TextButton(onClick={purchaseEditId=p.id;purchaseNo=p.purchaseNumber;purchaseSupplierId=p.supplierId;purchaseDate=SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(p.purchaseDate));purchaseNotes=p.notes;purchaseLines=purchaseItems.filter{it.purchaseInvoiceId==p.id}.map{OperationLineDraft(it.description,it.quantity.toString(),(it.unitPricePaise/100.0).toString(),it.productId)}.ifEmpty{listOf(OperationLineDraft())};purchaseTax=(p.taxPaise/100.0).toString();purchaseDiscount=(p.discountPaise/100.0).toString();purchasePaid=(p.paidPaise/100.0).toString()}){Text("Edit")};TextButton(onClick={shareOperationText(context, "Purchase ${p.purchaseNumber}", buildString { appendLine("Purchase: ${p.purchaseNumber}"); appendLine("Supplier: ${suppliers.firstOrNull { it.id == p.supplierId }?.name ?: "No supplier"}"); appendLine("Date: ${SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(p.purchaseDate))}"); purchaseItems.filter { it.purchaseInvoiceId == p.id }.forEach { appendLine("${it.description} | ${it.quantity} × ₹${"%.2f".format(it.unitPricePaise / 100.0)} = ₹${"%.2f".format(it.lineTotalPaise / 100.0)}") }; appendLine("Subtotal: ₹${"%.2f".format(p.subtotalPaise / 100.0)}"); appendLine("GST: ₹${"%.2f".format(p.taxPaise / 100.0)}"); appendLine("Discount: ₹${"%.2f".format(p.discountPaise / 100.0)}"); appendLine("Total: ₹${"%.2f".format(p.totalPaise / 100.0)}"); appendLine("Paid: ₹${"%.2f".format(p.paidPaise / 100.0)}"); appendLine("Due: ₹${"%.2f".format((p.totalPaise-p.paidPaise).coerceAtLeast(0) / 100.0)}"); if(p.notes.isNotBlank()) appendLine("Notes: ${p.notes}") })}){Text("Share")} ; TextButton(onClick={onDeletePurchase(p)}){Text("Delete")} }})}}
            }
            "Quotes" -> {
                OutlinedTextField(quoteNo,{quoteNo=it},label={Text("Quotation number")},modifier=Modifier.fillMaxWidth())
                var customerMenu by remember { mutableStateOf(false) }
                OutlinedButton(onClick={customerMenu=true},modifier=Modifier.fillMaxWidth()){Text(customers.firstOrNull{it.id==quoteCustomerId}?.name?: "Select customer")}
                DropdownMenu(customerMenu,{customerMenu=false}){customers.forEach{c->DropdownMenuItem(text={Text(c.name)},onClick={quoteCustomerId=c.id;customerMenu=false})}}
                Column(Modifier.fillMaxWidth().heightIn(max=280.dp).verticalScroll(rememberScrollState())) {
                    quoteLines.forEachIndexed { index, line ->
                        Text("Quotation item ${index + 1}", style=MaterialTheme.typography.labelLarge)
                        OutlinedTextField(line.description,{v->quoteLines=quoteLines.mapIndexed{i,old->if(i==index)old.copy(description=v)else old}},label={Text("Item description")},modifier=Modifier.fillMaxWidth())
                        OutlinedTextField(line.quantity,{v->quoteLines=quoteLines.mapIndexed{i,old->if(i==index)old.copy(quantity=v)else old}},label={Text("Quantity")},modifier=Modifier.fillMaxWidth())
                        OutlinedTextField(line.unitPrice,{v->quoteLines=quoteLines.mapIndexed{i,old->if(i==index)old.copy(unitPrice=v)else old}},label={Text("Unit price ₹")},modifier=Modifier.fillMaxWidth())
                        if(quoteLines.size>1) TextButton(onClick={quoteLines=quoteLines.filterIndexed{i,_->i!=index}}){Text("Remove item")}
                    }
                }
                OutlinedButton(onClick={quoteLines=quoteLines+OperationLineDraft()},modifier=Modifier.fillMaxWidth()){Text("Add quotation item")}
                OutlinedTextField(quoteTax,{quoteTax=it},label={Text("GST ₹")},modifier=Modifier.fillMaxWidth())
                OutlinedTextField(quoteDiscount,{quoteDiscount=it},label={Text("Discount ₹")},modifier=Modifier.fillMaxWidth())
                OutlinedTextField(quoteValidUntil,{quoteValidUntil=it},label={Text("Valid until (yyyy-MM-dd, optional)")},modifier=Modifier.fillMaxWidth())
                OutlinedTextField(quoteNotes,{quoteNotes=it},label={Text("Quotation notes")},modifier=Modifier.fillMaxWidth())
                val quoteRows=quoteLines.mapNotNull{line->
                    val q=line.quantity.toDoubleOrNull()?.takeIf{it>0&&it.isFinite()};val p=parsePaise(line.unitPrice);val total=if(q!=null&&p!=null)parseLineTotal(q,p)else null
                    if(line.description.isBlank()||q==null||p==null||total==null)null else QuotationItem(quotationId=0,description=line.description.trim(),quantity=q,unitPricePaise=p,lineTotalPaise=total)
                }
                val subtotal=if(quoteRows.size==quoteLines.size)runCatching{quoteRows.fold(0L){sum,row->Math.addExact(sum,row.lineTotalPaise)}}.getOrNull()else null
                val tax=parsePaise(quoteTax);val discount=parsePaise(quoteDiscount)
                val total=if(subtotal!=null&&tax!=null&&discount!=null)runCatching{Math.subtractExact(Math.addExact(subtotal,tax),discount)}.getOrNull()?.takeIf{it>=0}else null
                val parsedQuoteValidUntil=if(quoteValidUntil.isBlank())null else parseOperationDate(quoteValidUntil)
                Button(onClick={val current=quotations.firstOrNull{it.id==quoteEditId};val value=Quotation(id=current?.id?:0L,quotationNumber=quoteNo.trim(),customerId=quoteCustomerId,issueDate=current?.issueDate?:System.currentTimeMillis(),validUntil=parsedQuoteValidUntil,subtotalPaise=subtotal!!,taxPaise=tax!!,discountPaise=discount!!,totalPaise=total!!,notes=quoteNotes.trim(),convertedInvoiceId=current?.convertedInvoiceId);if(current==null)onAddQuotation(value,quoteRows)else onUpdateQuotation(value,quoteRows);quoteEditId=null;quoteNo="QT-${System.currentTimeMillis()}";quoteCustomerId=null;quoteLines=listOf(OperationLineDraft());quoteTax="0";quoteDiscount="0";quoteNotes="";quoteValidUntil=""},enabled=quoteNo.isNotBlank()&& (quoteValidUntil.isBlank() || parsedQuoteValidUntil!=null)&&quoteLines.isNotEmpty()&&quoteRows.size==quoteLines.size&&subtotal!=null&&tax!=null&&discount!=null&&total!=null,modifier=Modifier.fillMaxWidth()){Text(if(quoteEditId==null) "Save quotation" else "Update quotation")}
                LazyColumn(Modifier.heightIn(max = 360.dp)){items(quotations,key={it.id}){q->ListItem(headlineContent={Text(q.quotationNumber)},supportingContent={Text("${customers.firstOrNull{it.id==q.customerId}?.name?:"No customer"} • ₹${"%.2f".format(q.totalPaise/100.0)}${q.validUntil?.let{" • Valid until ${SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(it))}"}.orEmpty()} • ${if(q.convertedInvoiceId==null) "Not converted" else "Converted to invoice #${q.convertedInvoiceId}"} • Items: ${quotationItems.filter { it.quotationId == q.id }.joinToString(", ") { it.description }}")},trailingContent={Row { if(q.convertedInvoiceId==null) { TextButton(onClick={quoteEditId=q.id;quoteNo=q.quotationNumber;quoteCustomerId=q.customerId;quoteLines=quotationItems.filter{it.quotationId==q.id}.map{OperationLineDraft(it.description,it.quantity.toString(),(it.unitPricePaise/100.0).toString())}.ifEmpty{listOf(OperationLineDraft())};quoteTax=(q.taxPaise/100.0).toString();quoteDiscount=(q.discountPaise/100.0).toString();quoteNotes=q.notes;quoteValidUntil=q.validUntil?.let{SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(it))}.orEmpty()}){Text("Edit")}; TextButton(onClick={onConvertQuotation(q)}){Text("Convert")} }; TextButton(onClick={shareOperationText(context, "Quotation ${q.quotationNumber}", buildString { appendLine("Quotation: ${q.quotationNumber}"); appendLine("Customer: ${customers.firstOrNull { it.id == q.customerId }?.name ?: "Customer not selected"}"); appendLine("Date: ${SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(q.issueDate))}"); q.validUntil?.let { appendLine("Valid until: ${SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(it))}") }; quotationItems.filter { it.quotationId == q.id }.forEach { appendLine("${it.description} | ${it.quantity} × ₹${"%.2f".format(it.unitPricePaise / 100.0)} = ₹${"%.2f".format(it.lineTotalPaise / 100.0)}") }; appendLine("Subtotal: ₹${"%.2f".format(q.subtotalPaise / 100.0)}"); appendLine("GST: ₹${"%.2f".format(q.taxPaise / 100.0)}"); appendLine("Discount: ₹${"%.2f".format(q.discountPaise / 100.0)}"); appendLine("Total: ₹${"%.2f".format(q.totalPaise / 100.0)}"); if (q.notes.isNotBlank()) appendLine("Notes: ${q.notes}") })}){Text("Share")} ; TextButton(onClick={onDeleteQuotation(q)}){Text("Delete")} }})}}
            }
            "Challans" -> {
                OutlinedTextField(challanNo,{challanNo=it},label={Text("Delivery challan number")},modifier=Modifier.fillMaxWidth())
                OutlinedTextField(challanReference,{challanReference=it},label={Text("Reference / order number")},modifier=Modifier.fillMaxWidth())
                OutlinedTextField(challanNotes,{challanNotes=it},label={Text("Challan notes")},modifier=Modifier.fillMaxWidth())
                var customerMenu by remember { mutableStateOf(false) }
                OutlinedButton(onClick={customerMenu=true},modifier=Modifier.fillMaxWidth()){Text(customers.firstOrNull{it.id==challanCustomerId}?.name?: "Select customer")}
                DropdownMenu(customerMenu,{customerMenu=false}){customers.forEach{c->DropdownMenuItem(text={Text(c.name)},onClick={challanCustomerId=c.id;customerMenu=false})}}
                Column(Modifier.fillMaxWidth().heightIn(max=280.dp).verticalScroll(rememberScrollState())) {
                    challanLines.forEachIndexed { index, line ->
                        Text("Challan item ${index + 1}", style=MaterialTheme.typography.labelLarge)
                        OutlinedTextField(line.description,{v->challanLines=challanLines.mapIndexed{i,old->if(i==index)old.copy(description=v)else old}},label={Text("Item description")},modifier=Modifier.fillMaxWidth())
                        OutlinedTextField(line.quantity,{v->challanLines=challanLines.mapIndexed{i,old->if(i==index)old.copy(quantity=v)else old}},label={Text("Quantity")},modifier=Modifier.fillMaxWidth())
                        OutlinedTextField(line.unit,{v->challanLines=challanLines.mapIndexed{i,old->if(i==index)old.copy(unit=v)else old}},label={Text("Unit")},modifier=Modifier.fillMaxWidth())
                        if(challanLines.size>1) TextButton(onClick={challanLines=challanLines.filterIndexed{i,_->i!=index}}){Text("Remove item")}
                    }
                }
                OutlinedButton(onClick={challanLines=challanLines+OperationLineDraft()},modifier=Modifier.fillMaxWidth()){Text("Add challan item")}
                val challanRows=challanLines.mapNotNull{line->val q=line.quantity.toDoubleOrNull()?.takeIf{it>0&&it.isFinite()};if(line.description.isBlank()||q==null)null else DeliveryChallanItem(challanId=0,description=line.description.trim(),quantity=q,unit=line.unit.trim().ifBlank{"pcs"})}
                Button(onClick={val current=challans.firstOrNull{it.id==challanEditId};val value=DeliveryChallan(id=current?.id?:0L,challanNumber=challanNo.trim(),customerId=challanCustomerId,challanDate=current?.challanDate?:System.currentTimeMillis(),reference=challanReference.trim(),notes=challanNotes.trim(),convertedInvoiceId=current?.convertedInvoiceId);if(current==null)onAddChallan(value,challanRows)else onUpdateChallan(value,challanRows);challanEditId=null;challanNo="DC-${System.currentTimeMillis()}";challanCustomerId=null;challanReference="";challanNotes="";challanLines=listOf(OperationLineDraft())},enabled=challanNo.isNotBlank()&&challanRows.size==challanLines.size&&challanRows.isNotEmpty(),modifier=Modifier.fillMaxWidth()){Text(if(challanEditId==null) "Save delivery challan" else "Update delivery challan")}
                LazyColumn(Modifier.heightIn(max = 360.dp)){items(challans,key={it.id}){c->ListItem(headlineContent={Text(c.challanNumber)},supportingContent={Text("${customers.firstOrNull{it.id==c.customerId}?.name?:"No customer"}${if(c.reference.isBlank()) "" else " • Ref: ${c.reference}"}${if(c.notes.isBlank()) "" else " • ${c.notes}"}${if(c.convertedInvoiceId==null) " • Not invoiced" else " • Invoice #${c.convertedInvoiceId}"} • Items: ${challanItems.filter { it.challanId == c.id }.joinToString(", ") { it.description }}")},trailingContent={Row { if(c.convertedInvoiceId==null) { TextButton(onClick={challanEditId=c.id;challanNo=c.challanNumber;challanCustomerId=c.customerId;challanReference=c.reference;challanNotes=c.notes;challanLines=challanItems.filter{it.challanId==c.id}.map{OperationLineDraft(it.description,it.quantity.toString(),unit=it.unit)}.ifEmpty{listOf(OperationLineDraft())}}){Text("Edit")}; TextButton(onClick={onConvertChallan(c)}){Text("Create invoice")} } else { Text("Invoice #${c.convertedInvoiceId}") }; TextButton(onClick={shareOperationText(context, "Delivery challan ${c.challanNumber}", buildString { appendLine("Delivery Challan: ${c.challanNumber}"); appendLine("Customer: ${customers.firstOrNull { it.id == c.customerId }?.name ?: "Customer not selected"}"); appendLine("Date: ${SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(c.challanDate))}"); if (c.reference.isNotBlank()) appendLine("Reference: ${c.reference}"); challanItems.filter { it.challanId == c.id }.forEach { appendLine("${it.description} | ${it.quantity} ${it.unit}") }; if (c.notes.isNotBlank()) appendLine("Notes: ${c.notes}") })}){Text("Share")} ; if(c.convertedInvoiceId==null) TextButton(onClick={onDeleteChallan(c)}){Text("Delete")} }})}}
            }
            "Reports" -> {
                val fromMillis = if (reportFrom.isBlank()) null else parseOperationDate(reportFrom)
                val toMillis = if (reportTo.isBlank()) null else parseOperationDate(reportTo)?.plus(86_400_000L)
                val rangeValid = (reportFrom.isBlank() || fromMillis != null) && (reportTo.isBlank() || toMillis != null) && (fromMillis == null || toMillis == null || fromMillis < toMillis)
                val filteredInvoices = if (!rangeValid) emptyList() else invoices.filter { (fromMillis == null || it.issueDate >= fromMillis) && (toMillis == null || it.issueDate < toMillis) }
                val filteredPurchases = if (!rangeValid) emptyList() else purchases.filter { (fromMillis == null || it.purchaseDate >= fromMillis) && (toMillis == null || it.purchaseDate < toMillis) }
                val filteredExpenses = if (!rangeValid) emptyList() else expenses.filter { (fromMillis == null || it.expenseDate >= fromMillis) && (toMillis == null || it.expenseDate < toMillis) }
                val salesTotal = filteredInvoices.sumOf { it.totalPaise }
                val salesTax = filteredInvoices.sumOf { it.taxPaise }
                val received = filteredInvoices.sumOf { it.paidPaise }
                val purchaseTotal = filteredPurchases.sumOf { it.totalPaise }
                val purchaseTax = filteredPurchases.sumOf { it.taxPaise }
                val purchasePaid = filteredPurchases.sumOf { it.paidPaise }
                val expenseTotal = filteredExpenses.sumOf { it.amountPaise }
                Column(Modifier.fillMaxWidth()) {
                    Text("Business summary • ${if (reportFrom.isBlank() && reportTo.isBlank()) "All time" else "Selected dates"}", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(reportFrom,{reportFrom=it},label={Text("From date (yyyy-MM-dd)")},modifier=Modifier.fillMaxWidth())
                    OutlinedTextField(reportTo,{reportTo=it},label={Text("To date (yyyy-MM-dd)")},modifier=Modifier.fillMaxWidth())
                    if (!rangeValid) Text("Enter valid dates and make sure the From date is not after the To date.", color=MaterialTheme.colorScheme.error)
                    Text("Invoices: ${filteredInvoices.size} • Purchases: ${filteredPurchases.size} • Expenses: ${filteredExpenses.size}")
                    listOf(
                        "Invoices" to invoices.size.toString(),
                        "Sales total" to "₹${"%.2f".format(salesTotal / 100.0)}",
                        "Payments received" to "₹${"%.2f".format(received / 100.0)}",
                        "Outstanding" to "₹${"%.2f".format((salesTotal - received).coerceAtLeast(0) / 100.0)}",
                        "Sales GST recorded" to "₹${"%.2f".format(salesTax / 100.0)}",
                        "Purchases total" to "₹${"%.2f".format(purchaseTotal / 100.0)}",
                        "Purchase payments" to "₹${"%.2f".format(purchasePaid / 100.0)}",
                        "Purchase due" to "₹${"%.2f".format((purchaseTotal - purchasePaid).coerceAtLeast(0) / 100.0)}",
                        "Purchase GST recorded" to "₹${"%.2f".format(purchaseTax / 100.0)}",
                        "Expenses total" to "₹${"%.2f".format(expenseTotal / 100.0)}",
                        "GST difference (sales − purchases)" to "₹${"%.2f".format((salesTax - purchaseTax) / 100.0)}"
                    ).forEach { (label, value) ->
                        ListItem(headlineContent = { Text(label) }, trailingContent = { Text(value, style = MaterialTheme.typography.titleSmall) })
                    }
                    TextButton(onClick={shareOperationText(context, "R-Billing business report", buildString { appendLine("R-Billing Business Report"); appendLine("Period: ${if (reportFrom.isBlank() && reportTo.isBlank()) "All time" else "${reportFrom.ifBlank { "Beginning" }} to ${reportTo.ifBlank { "No end date" }}"}"); appendLine("Invoices: ${filteredInvoices.size}"); appendLine("Sales total: ₹${"%.2f".format(salesTotal / 100.0)}"); appendLine("Payments received (filtered invoices): ₹${"%.2f".format(received / 100.0)}"); appendLine("Outstanding: ₹${"%.2f".format((salesTotal - received).coerceAtLeast(0) / 100.0)}"); appendLine("Sales GST: ₹${"%.2f".format(salesTax / 100.0)}"); appendLine("Purchases: ₹${"%.2f".format(purchaseTotal / 100.0)}"); appendLine("Purchase GST: ₹${"%.2f".format(purchaseTax / 100.0)}"); appendLine("Expenses: ₹${"%.2f".format(expenseTotal / 100.0)}"); appendLine("GST difference: ₹${"%.2f".format((salesTax - purchaseTax) / 100.0)}"); appendLine("Operational summary only; not an official GST return.") })}) { Text("Share report") }
                    Text("These are recorded totals, not a filed GST return or tax advice.", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        TextButton(onClick=onBack){Text("Back to home")}
    }
}
