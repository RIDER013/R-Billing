package com.rider.invoxa

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.rider.invoxa.data.*
import java.math.BigDecimal
import java.math.RoundingMode

@Composable
internal fun OperationsScreen(
    suppliers: List<Supplier>, purchases: List<PurchaseInvoice>, expenses: List<Expense>,
    quotations: List<Quotation>, challans: List<DeliveryChallan>, invoices: List<Invoice>, customers: List<Customer>, products: List<Product>,
    onBack: () -> Unit, onAddSupplier: (Supplier) -> Unit, onUpdateSupplier: (Supplier) -> Unit, onDeleteSupplier: (Supplier) -> Unit,
    onAddExpense: (Expense) -> Unit, onUpdateExpense: (Expense) -> Unit, onDeleteExpense: (Expense) -> Unit,
    onDeletePurchase: (PurchaseInvoice) -> Unit, onDeleteQuotation: (Quotation) -> Unit, onDeleteChallan: (DeliveryChallan) -> Unit,
    onAddPurchase: (PurchaseInvoice, List<PurchaseItem>) -> Unit,
    onAddQuotation: (Quotation, List<QuotationItem>) -> Unit,
    onConvertQuotation: (Quotation) -> Unit,
    onAddChallan: (DeliveryChallan, List<DeliveryChallanItem>) -> Unit
) {
    var tab by remember { mutableStateOf("Suppliers") }
    var supplierEditId by remember { mutableStateOf<Long?>(null) }; var supplierName by remember { mutableStateOf("") }; var supplierPhone by remember { mutableStateOf("") }; var supplierEmail by remember { mutableStateOf("") }; var supplierAddress by remember { mutableStateOf("") }; var supplierGstin by remember { mutableStateOf("") }
    var expenseEditId by remember { mutableStateOf<Long?>(null) }; var expenseName by remember { mutableStateOf("") }; var expenseCategory by remember { mutableStateOf("General") }; var expenseAmount by remember { mutableStateOf("") }
    var purchaseNo by remember { mutableStateOf("PUR-${System.currentTimeMillis()}") }; var purchaseSupplierId by remember { mutableStateOf<Long?>(null) }; var purchaseProductId by remember { mutableStateOf<Long?>(null) }; var purchaseQty by remember { mutableStateOf("1") }; var purchasePrice by remember { mutableStateOf("") }; var purchaseTax by remember { mutableStateOf("0") }; var purchaseDiscount by remember { mutableStateOf("0") }; var purchasePaid by remember { mutableStateOf("0") }
    var quoteNo by remember { mutableStateOf("QT-${System.currentTimeMillis()}") }; var quoteCustomerId by remember { mutableStateOf<Long?>(null) }; var quoteDesc by remember { mutableStateOf("") }; var quoteQty by remember { mutableStateOf("1") }; var quotePrice by remember { mutableStateOf("") }; var quoteTax by remember { mutableStateOf("0") }; var quoteDiscount by remember { mutableStateOf("0") }
    var challanNo by remember { mutableStateOf("DC-${System.currentTimeMillis()}") }; var challanCustomerId by remember { mutableStateOf<Long?>(null) }; var challanDesc by remember { mutableStateOf("") }; var challanQty by remember { mutableStateOf("1") }
    Column(Modifier.fillMaxSize()) {
        Text("Business Operations", style = MaterialTheme.typography.titleLarge)
        Column(Modifier.fillMaxWidth()) {
            listOf(listOf("Suppliers", "Purchases", "Expenses"), listOf("Quotes", "Challans", "Reports")).forEach { group ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    group.forEach { t -> TextButton(onClick = { tab = t }) { Text(if (tab == t) "• $t" else t) } }
                }
            }
        }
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
                LazyColumn(Modifier.weight(1f)) { items(suppliers, key={it.id}) { supplier -> ListItem(headlineContent={Text(supplier.name)}, supportingContent={Text("${supplier.phone}  ${supplier.gstin}")}, trailingContent={Row { TextButton(onClick={supplierEditId=supplier.id;supplierName=supplier.name;supplierPhone=supplier.phone;supplierEmail=supplier.email;supplierAddress=supplier.address;supplierGstin=supplier.gstin}){Text("Edit")}; TextButton(onClick={onDeleteSupplier(supplier)}){Text("Delete")} }}) } }
            }
            "Expenses" -> {
                OutlinedTextField(expenseName,{expenseName=it},label={Text("Expense title")},modifier=Modifier.fillMaxWidth())
                OutlinedTextField(expenseCategory,{expenseCategory=it},label={Text("Category")},modifier=Modifier.fillMaxWidth())
                OutlinedTextField(expenseAmount,{expenseAmount=it},label={Text("Amount ₹")},modifier=Modifier.fillMaxWidth())
                val amount = expenseAmount.toBigDecimalOrNull()?.takeIf{it.signum()>0}?.multiply(BigDecimal(100))?.setScale(0,RoundingMode.HALF_UP)?.let{runCatching{it.longValueExact()}.getOrNull()}
                Button(onClick={
                    val current = expenses.firstOrNull { it.id == expenseEditId }
                    val value = Expense(id=current?.id ?: 0L,title=expenseName.trim(),category=expenseCategory.trim().ifBlank { "General" },amountPaise=amount!!,expenseDate=current?.expenseDate ?: System.currentTimeMillis(),paymentMethod=current?.paymentMethod ?: "Cash",note=current?.note.orEmpty())
                    if(current==null) onAddExpense(value) else onUpdateExpense(value)
                    expenseEditId=null; expenseName=""; expenseAmount=""
                },enabled=expenseName.isNotBlank()&&amount!=null,modifier=Modifier.fillMaxWidth()){Text(if(expenseEditId==null) "Save expense" else "Update expense")}
                Text("Total expenses: ₹${"%.2f".format(expenses.sumOf{it.amountPaise}/100.0)}")
                LazyColumn(Modifier.weight(1f)){items(expenses,key={it.id}){e->ListItem(headlineContent={Text(e.title)},supportingContent={Text("${e.category} • ₹${"%.2f".format(e.amountPaise/100.0)}")},trailingContent={Row { TextButton(onClick={expenseEditId=e.id;expenseName=e.title;expenseCategory=e.category;expenseAmount=(e.amountPaise/100.0).toString()}){Text("Edit")};TextButton(onClick={onDeleteExpense(e)}){Text("Delete")} }})}}
            }
            "Purchases" -> {
                OutlinedTextField(purchaseNo,{purchaseNo=it},label={Text("Purchase number")},modifier=Modifier.fillMaxWidth())
                var supplierMenu by remember { mutableStateOf(false) }
                OutlinedButton(onClick={supplierMenu=true},modifier=Modifier.fillMaxWidth()){Text(suppliers.firstOrNull{it.id==purchaseSupplierId}?.name?: "Select supplier (optional)")}
                DropdownMenu(supplierMenu,{supplierMenu=false}) {
                    DropdownMenuItem(text={Text("No supplier")},onClick={purchaseSupplierId=null;supplierMenu=false})
                    suppliers.forEach { supplier -> DropdownMenuItem(text={Text(supplier.name)},onClick={purchaseSupplierId=supplier.id;supplierMenu=false}) }
                }
                var productMenu by remember { mutableStateOf(false) }
                OutlinedButton(onClick={productMenu=true},modifier=Modifier.fillMaxWidth()){Text(products.firstOrNull{it.id==purchaseProductId}?.name?: "Select inventory product")}
                DropdownMenu(productMenu,{productMenu=false}){products.forEach{p->DropdownMenuItem(text={Text("${p.name} • Stock ${p.stockQuantity}")},onClick={purchaseProductId=p.id;productMenu=false})}}
                OutlinedTextField(purchaseQty,{purchaseQty=it},label={Text("Quantity received")},modifier=Modifier.fillMaxWidth())
                OutlinedTextField(purchasePrice,{purchasePrice=it},label={Text("Unit cost ₹")},modifier=Modifier.fillMaxWidth())
                OutlinedTextField(purchaseTax,{purchaseTax=it},label={Text("Purchase GST ₹")},modifier=Modifier.fillMaxWidth())
                OutlinedTextField(purchaseDiscount,{purchaseDiscount=it},label={Text("Discount ₹")},modifier=Modifier.fillMaxWidth())
                OutlinedTextField(purchasePaid,{purchasePaid=it},label={Text("Amount paid ₹")},modifier=Modifier.fillMaxWidth())
                val qty=purchaseQty.toDoubleOrNull()?.takeIf{it>0&&it.isFinite()}
                val price=purchasePrice.toBigDecimalOrNull()?.takeIf{it.signum()>=0}?.multiply(BigDecimal(100))?.setScale(0,RoundingMode.HALF_UP)?.let{runCatching{it.longValueExact()}.getOrNull()}
                val tax=purchaseTax.toBigDecimalOrNull()?.takeIf{it.signum()>=0}?.multiply(BigDecimal(100))?.setScale(0,RoundingMode.HALF_UP)?.let{runCatching{it.longValueExact()}.getOrNull()}
                val discount=purchaseDiscount.toBigDecimalOrNull()?.takeIf{it.signum()>=0}?.multiply(BigDecimal(100))?.setScale(0,RoundingMode.HALF_UP)?.let{runCatching{it.longValueExact()}.getOrNull()}
                val paid=purchasePaid.toBigDecimalOrNull()?.takeIf{it.signum()>=0}?.multiply(BigDecimal(100))?.setScale(0,RoundingMode.HALF_UP)?.let{runCatching{it.longValueExact()}.getOrNull()}
                val subtotal=if(qty!=null&&price!=null) runCatching{BigDecimal.valueOf(qty).multiply(BigDecimal.valueOf(price)).setScale(0,RoundingMode.HALF_UP).longValueExact()}.getOrNull() else null
                val total=if(subtotal!=null&&tax!=null&&discount!=null) runCatching{Math.subtractExact(Math.addExact(subtotal,tax),discount)}.getOrNull()?.takeIf{it>=0} else null
                Button(onClick={onAddPurchase(PurchaseInvoice(purchaseNumber=purchaseNo.trim(),supplierId=purchaseSupplierId,subtotalPaise=subtotal!!,taxPaise=tax!!,discountPaise=discount!!,totalPaise=total!!,paidPaise=paid!!),listOf(PurchaseItem(purchaseInvoiceId=0,productId=purchaseProductId,description=products.firstOrNull{it.id==purchaseProductId}?.name?: "Purchase item",quantity=qty!!,unitPricePaise=price!!,lineTotalPaise=subtotal)));purchaseNo="PUR-${System.currentTimeMillis()}";purchaseQty="1";purchasePrice="";purchaseTax="0";purchaseDiscount="0";purchasePaid="0"},enabled=purchaseNo.isNotBlank()&&qty!=null&&price!=null&&subtotal!=null&&tax!=null&&discount!=null&&total!=null&&paid!=null&&paid<=total,modifier=Modifier.fillMaxWidth()){Text("Save purchase + update stock")}
                LazyColumn(Modifier.weight(1f)){items(purchases,key={it.id}){p->ListItem(headlineContent={Text(p.purchaseNumber)},supportingContent={Text("Total ₹${"%.2f".format(p.totalPaise/100.0)} • Paid ₹${"%.2f".format(p.paidPaise/100.0)} • Due ₹${"%.2f".format((p.totalPaise-p.paidPaise).coerceAtLeast(0)/100.0)}")},trailingContent={TextButton(onClick={onDeletePurchase(p)}){Text("Delete")}})}}
            }
            "Quotes" -> {
                OutlinedTextField(quoteNo,{quoteNo=it},label={Text("Quotation number")},modifier=Modifier.fillMaxWidth())
                var customerMenu by remember { mutableStateOf(false) }
                OutlinedButton(onClick={customerMenu=true},modifier=Modifier.fillMaxWidth()){Text(customers.firstOrNull{it.id==quoteCustomerId}?.name?: "Select customer")}
                DropdownMenu(customerMenu,{customerMenu=false}){customers.forEach{c->DropdownMenuItem(text={Text(c.name)},onClick={quoteCustomerId=c.id;customerMenu=false})}}
                OutlinedTextField(quoteDesc,{quoteDesc=it},label={Text("Item description")},modifier=Modifier.fillMaxWidth())
                OutlinedTextField(quoteQty,{quoteQty=it},label={Text("Quantity")},modifier=Modifier.fillMaxWidth())
                OutlinedTextField(quotePrice,{quotePrice=it},label={Text("Unit price ₹")},modifier=Modifier.fillMaxWidth())
                OutlinedTextField(quoteTax,{quoteTax=it},label={Text("GST ₹")},modifier=Modifier.fillMaxWidth())
                OutlinedTextField(quoteDiscount,{quoteDiscount=it},label={Text("Discount ₹")},modifier=Modifier.fillMaxWidth())
                val qty=quoteQty.toDoubleOrNull()?.takeIf{it>0&&it.isFinite()}
                val price=quotePrice.toBigDecimalOrNull()?.takeIf{it.signum()>=0}?.multiply(BigDecimal(100))?.setScale(0,RoundingMode.HALF_UP)?.let{runCatching{it.longValueExact()}.getOrNull()}
                val subtotal=if(qty!=null&&price!=null) runCatching{BigDecimal.valueOf(qty).multiply(BigDecimal.valueOf(price)).setScale(0,RoundingMode.HALF_UP).longValueExact()}.getOrNull() else null
                val tax=quoteTax.toBigDecimalOrNull()?.takeIf{it.signum()>=0}?.multiply(BigDecimal(100))?.setScale(0,RoundingMode.HALF_UP)?.let{runCatching{it.longValueExact()}.getOrNull()}
                val discount=quoteDiscount.toBigDecimalOrNull()?.takeIf{it.signum()>=0}?.multiply(BigDecimal(100))?.setScale(0,RoundingMode.HALF_UP)?.let{runCatching{it.longValueExact()}.getOrNull()}
                val total=if(subtotal!=null&&tax!=null&&discount!=null) runCatching{Math.subtractExact(Math.addExact(subtotal,tax),discount)}.getOrNull()?.takeIf{it>=0} else null
                Button(onClick={onAddQuotation(Quotation(quotationNumber=quoteNo.trim(),customerId=quoteCustomerId,subtotalPaise=subtotal!!,taxPaise=tax!!,discountPaise=discount!!,totalPaise=total!!),listOf(QuotationItem(quotationId=0,description=quoteDesc.trim(),quantity=qty!!,unitPricePaise=price!!,lineTotalPaise=subtotal)));quoteNo="QT-${System.currentTimeMillis()}";quoteDesc="";quotePrice="";quoteTax="0";quoteDiscount="0"},enabled=quoteNo.isNotBlank()&&quoteDesc.isNotBlank()&&qty!=null&&price!=null&&subtotal!=null&&tax!=null&&discount!=null&&total!=null,modifier=Modifier.fillMaxWidth()){Text("Save quotation")}
                LazyColumn(Modifier.weight(1f)){items(quotations,key={it.id}){q->ListItem(headlineContent={Text(q.quotationNumber)},supportingContent={Text("₹${"%.2f".format(q.totalPaise/100.0)} • ${if(q.convertedInvoiceId==null) "Not converted" else "Converted to invoice #${q.convertedInvoiceId}"}")},trailingContent={Row { if(q.convertedInvoiceId==null) TextButton(onClick={onConvertQuotation(q)}){Text("Convert")}; TextButton(onClick={onDeleteQuotation(q)}){Text("Delete")} }})}}
            }
            "Reports" -> {
                val salesTotal = invoices.sumOf { it.totalPaise }
                val salesTax = invoices.sumOf { it.taxPaise }
                val received = invoices.sumOf { it.paidPaise }
                val purchaseTotal = purchases.sumOf { it.totalPaise }
                val purchaseTax = purchases.sumOf { it.taxPaise }
                val purchasePaid = purchases.sumOf { it.paidPaise }
                val expenseTotal = expenses.sumOf { it.amountPaise }
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                    Text("Business summary • All time", style = MaterialTheme.typography.titleMedium)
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
                    Text("These are recorded totals, not a filed GST return or tax advice.", style = MaterialTheme.typography.bodySmall)
                }
            }
            "Challans" -> {
                OutlinedTextField(challanNo,{challanNo=it},label={Text("Delivery challan number")},modifier=Modifier.fillMaxWidth())
                var customerMenu by remember { mutableStateOf(false) }
                OutlinedButton(onClick={customerMenu=true},modifier=Modifier.fillMaxWidth()){Text(customers.firstOrNull{it.id==challanCustomerId}?.name?: "Select customer")}
                DropdownMenu(customerMenu,{customerMenu=false}){customers.forEach{c->DropdownMenuItem(text={Text(c.name)},onClick={challanCustomerId=c.id;customerMenu=false})}}
                OutlinedTextField(challanDesc,{challanDesc=it},label={Text("Item description")},modifier=Modifier.fillMaxWidth())
                OutlinedTextField(challanQty,{challanQty=it},label={Text("Quantity")},modifier=Modifier.fillMaxWidth())
                val qty=challanQty.toDoubleOrNull()?.takeIf{it>0&&it.isFinite()}
                Button(onClick={onAddChallan(DeliveryChallan(challanNumber=challanNo.trim(),customerId=challanCustomerId),listOf(DeliveryChallanItem(challanId=0,description=challanDesc.trim(),quantity=qty!!)));challanNo="DC-${System.currentTimeMillis()}";challanDesc=""},enabled=challanNo.isNotBlank()&&challanDesc.isNotBlank()&&qty!=null,modifier=Modifier.fillMaxWidth()){Text("Save delivery challan")}
                LazyColumn(Modifier.weight(1f)){items(challans,key={it.id}){c->ListItem(headlineContent={Text(c.challanNumber)},supportingContent={Text("Delivery challan")},trailingContent={TextButton(onClick={onDeleteChallan(c)}){Text("Delete")}})}}
            }
        }
        TextButton(onClick=onBack){Text("Back to home")}
    }
}
