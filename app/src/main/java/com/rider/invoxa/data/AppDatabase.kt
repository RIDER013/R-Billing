package com.rider.invoxa.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        Customer::class, Invoice::class, InvoiceItem::class, Product::class, Payment::class,
        Supplier::class, PurchaseInvoice::class, PurchaseItem::class, Expense::class,
        Quotation::class, QuotationItem::class, DeliveryChallan::class, DeliveryChallanItem::class
    ],
    version = 7,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun customerDao(): CustomerDao
    abstract fun invoiceDao(): InvoiceDao
    abstract fun productDao(): ProductDao
    abstract fun paymentDao(): PaymentDao
    abstract fun businessOperationsDao(): BusinessOperationsDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE invoices ADD COLUMN paidPaise INTEGER NOT NULL DEFAULT 0")
            }
        }
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS products (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, sku TEXT NOT NULL, unit TEXT NOT NULL, stockQuantity REAL NOT NULL, lowStockThreshold REAL NOT NULL, updatedAt INTEGER NOT NULL)")
            }
        }
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS payments (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, invoiceId INTEGER NOT NULL, amountPaise INTEGER NOT NULL, paidAt INTEGER NOT NULL, method TEXT NOT NULL, note TEXT NOT NULL, FOREIGN KEY(invoiceId) REFERENCES invoices(id) ON DELETE CASCADE)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_payments_invoiceId ON payments(invoiceId)")
            }
        }
        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE invoice_items ADD COLUMN productId INTEGER")
            }
        }
        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS suppliers (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, phone TEXT NOT NULL, email TEXT NOT NULL, address TEXT NOT NULL, gstin TEXT NOT NULL, createdAt INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_suppliers_name ON suppliers(name)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_suppliers_phone ON suppliers(phone)")
                db.execSQL("CREATE TABLE IF NOT EXISTS purchase_invoices (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, purchaseNumber TEXT NOT NULL, supplierId INTEGER, purchaseDate INTEGER NOT NULL, subtotalPaise INTEGER NOT NULL, taxPaise INTEGER NOT NULL, discountPaise INTEGER NOT NULL, totalPaise INTEGER NOT NULL, paidPaise INTEGER NOT NULL, notes TEXT NOT NULL, createdAt INTEGER NOT NULL, FOREIGN KEY(supplierId) REFERENCES suppliers(id) ON DELETE SET NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_purchase_invoices_supplierId ON purchase_invoices(supplierId)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_purchase_invoices_purchaseNumber ON purchase_invoices(purchaseNumber)")
                db.execSQL("CREATE TABLE IF NOT EXISTS purchase_items (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, purchaseInvoiceId INTEGER NOT NULL, productId INTEGER, description TEXT NOT NULL, quantity REAL NOT NULL, unitPricePaise INTEGER NOT NULL, lineTotalPaise INTEGER NOT NULL, FOREIGN KEY(purchaseInvoiceId) REFERENCES purchase_invoices(id) ON DELETE CASCADE)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_purchase_items_purchaseInvoiceId ON purchase_items(purchaseInvoiceId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_purchase_items_productId ON purchase_items(productId)")
                db.execSQL("CREATE TABLE IF NOT EXISTS expenses (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL, category TEXT NOT NULL, amountPaise INTEGER NOT NULL, expenseDate INTEGER NOT NULL, paymentMethod TEXT NOT NULL, note TEXT NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_expenses_expenseDate ON expenses(expenseDate)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_expenses_category ON expenses(category)")
                db.execSQL("CREATE TABLE IF NOT EXISTS quotations (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, quotationNumber TEXT NOT NULL, customerId INTEGER, issueDate INTEGER NOT NULL, validUntil INTEGER, subtotalPaise INTEGER NOT NULL, taxPaise INTEGER NOT NULL, discountPaise INTEGER NOT NULL, totalPaise INTEGER NOT NULL, notes TEXT NOT NULL, convertedInvoiceId INTEGER, FOREIGN KEY(customerId) REFERENCES customers(id) ON DELETE SET NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_quotations_customerId ON quotations(customerId)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_quotations_quotationNumber ON quotations(quotationNumber)")
                db.execSQL("CREATE TABLE IF NOT EXISTS quotation_items (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, quotationId INTEGER NOT NULL, description TEXT NOT NULL, quantity REAL NOT NULL, unitPricePaise INTEGER NOT NULL, lineTotalPaise INTEGER NOT NULL, FOREIGN KEY(quotationId) REFERENCES quotations(id) ON DELETE CASCADE)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_quotation_items_quotationId ON quotation_items(quotationId)")
                db.execSQL("CREATE TABLE IF NOT EXISTS delivery_challans (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, challanNumber TEXT NOT NULL, customerId INTEGER, challanDate INTEGER NOT NULL, reference TEXT NOT NULL, notes TEXT NOT NULL, convertedInvoiceId INTEGER, FOREIGN KEY(customerId) REFERENCES customers(id) ON DELETE SET NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_delivery_challans_customerId ON delivery_challans(customerId)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_delivery_challans_challanNumber ON delivery_challans(challanNumber)")
                db.execSQL("CREATE TABLE IF NOT EXISTS delivery_challan_items (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, challanId INTEGER NOT NULL, description TEXT NOT NULL, quantity REAL NOT NULL, unit TEXT NOT NULL, FOREIGN KEY(challanId) REFERENCES delivery_challans(id) ON DELETE CASCADE)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_delivery_challan_items_challanId ON delivery_challan_items(challanId)")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE products ADD COLUMN barcode TEXT NOT NULL DEFAULT ''")
            }
        }

        @Volatile private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "r_billing_database")
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
                    .build().also { INSTANCE = it }
            }
    }
}
