package com.example.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class A2DatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, "a2_dental_supply.db", null, 2) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE settings (key TEXT PRIMARY KEY, value REAL)")
        db.execSQL("INSERT INTO settings VALUES ('exchange_rate', 112.50)")

        db.execSQL("CREATE TABLE customers (name TEXT PRIMARY KEY)")
        listOf(
            "د. أسامة العوض",
            "د. خالد المصطفى",
            "مجمع الفيروز الطبي",
            "د. مروة طارق"
        ).forEach { name ->
            db.execSQL("INSERT INTO customers VALUES (?)", arrayOf(name))
        }

        db.execSQL(
            """
            CREATE TABLE products (
                code TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                category TEXT NOT NULL,
                manual_qty INTEGER NOT NULL,
                reorder_level INTEGER NOT NULL,
                cost_egp REAL NOT NULL,
                sell_sdg REAL NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE invoices (
                seq INTEGER PRIMARY KEY AUTOINCREMENT,
                invoice_no TEXT UNIQUE NOT NULL,
                date TEXT NOT NULL,
                customer_name TEXT NOT NULL,
                payment_status TEXT NOT NULL,
                discount_sdg REAL NOT NULL,
                exchange_rate REAL NOT NULL,
                invoice_type TEXT NOT NULL DEFAULT 'FINAL'
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE invoice_lines (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                invoice_no TEXT NOT NULL,
                product_code TEXT NOT NULL,
                product_name TEXT NOT NULL,
                qty INTEGER NOT NULL,
                unit_sell_sdg REAL NOT NULL,
                unit_cost_sdg REAL NOT NULL
            )
            """.trimIndent()
        )

        seedProducts(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE invoices ADD COLUMN invoice_type TEXT NOT NULL DEFAULT 'FINAL'")
        }
    }

    private fun seedProducts(db: SQLiteDatabase) {
        data class Seed(
            val code: String,
            val name: String,
            val cat: String,
            val qty: Int,
            val reorder: Int,
            val egp: Double,
            val sdg: Double
        )
        val items = listOf(
            Seed("A2-001", "Alvogel gel", "Surgical & Pharma", 3, 2, 45.0, 12000.0),
            Seed("A2-002", "Articulating paper", "Accessories", 2, 2, 12.0, 3000.0),
            Seed("A2-003", "Acid etching", "Restorative", 18, 3, 22.0, 12000.0),
            Seed("A2-004", "Alginate", "Impression", 1, 2, 140.0, 45000.0),
            Seed("A2-005", "Anesthesia (Topical)", "Anesthesia", 3, 2, 48.0, 12000.0),
            Seed("A2-006", "Anesthesia (Carpule)", "Anesthesia", 0, 5, 550.0, 145000.0),
            Seed("A2-007", "Bond Medental", "Restorative", 9, 3, 250.0, 45000.0),
            Seed("A2-008", "Bond Any", "Restorative", 2, 2, 385.0, 65000.0),
            Seed("A2-009", "Bond Brush / Micro brush", "Accessories", 15, 5, 30.0, 10000.0),
            Seed("A2-010", "Bur white stone", "Burs & Rotary", 0, 5, 15.0, 5000.0),
            Seed("A2-011", "Bur Endo Z", "Burs & Rotary", 6, 2, 35.0, 7000.0),
            Seed("A2-012", "Composite Prime", "Restorative", 10, 3, 262.0, 45000.0),
            Seed("A2-013", "Composite Ruby", "Restorative", 5, 3, 145.0, 25000.0),
            Seed("A2-014", "Core build-up Charm", "Restorative", 0, 2, 692.5, 115000.0),
            Seed("A2-015", "Calcium hydroxide powder", "Endodontics", 3, 2, 32.0, 20000.0),
            Seed("A2-016", "Dental Floss", "Accessories", 5, 2, 28.0, 8000.0),
            Seed("A2-017", "Dycal Chemical", "Endodontics", 0, 2, 590.0, 100000.0),
            Seed("A2-018", "Dycal Base-it", "Endodontics", 2, 2, 590.0, 100000.0),
            Seed("A2-019", "Dycal Urbical / LC", "Endodontics", 2, 2, 305.0, 60000.0),
            Seed("A2-020", "EDTA", "Endodontics", 9, 3, 68.0, 15000.0),
            Seed("A2-021", "Eugenol", "Endodontics", 1, 2, 70.0, 17000.0),
            Seed("A2-022", "Farmacrosol", "Endodontics", 2, 2, 75.0, 18000.0),
            Seed("A2-023", "Flowable Ruby", "Restorative", 1, 2, 165.0, 28000.0),
            Seed("A2-024", "Flowable Maxfill", "Restorative", 3, 2, 105.0, 20000.0),
            Seed("A2-025", "Flowable Hi Fill", "Restorative", 9, 3, 105.0, 20000.0),
            Seed("A2-026", "Fiber Post", "Endodontics", 9, 3, 85.0, 30000.0),
            Seed("A2-027", "Metal Post", "Endodontics", 2, 2, 50.0, 15000.0),
            Seed("A2-028", "GIC 2", "Restorative", 0, 2, 350.0, 80000.0),
            Seed("A2-029", "Gates Glidden", "Endodontics", 2, 2, 165.0, 30000.0),
            Seed("A2-030", "Gutta Percha F123", "Endodontics", 4, 2, 105.0, 20000.0),
            Seed("A2-031", "Gutta Percha F2", "Endodontics", 1, 2, 95.0, 18000.0),
            Seed("A2-032", "Gutta Percha 15-40", "Endodontics", 3, 2, 95.0, 20000.0),
            Seed("A2-033", "Gutta Percha 45-80", "Endodontics", 5, 2, 95.0, 20000.0),
            Seed("A2-034", "Gutta Percha 25.4", "Endodontics", 4, 2, 108.0, 20000.0),
            Seed("A2-035", "Gutta Percha 25.6", "Endodontics", 5, 2, 108.0, 20000.0),
            Seed("A2-036", "Gutta Percha 30.4", "Endodontics", 4, 2, 108.0, 20000.0),
            Seed("A2-037", "Gutta Percha 35.4", "Endodontics", 2, 2, 108.0, 20000.0),
            Seed("A2-038", "Gutta Percha Solvent", "Endodontics", 4, 2, 64.0, 15000.0),
            Seed("A2-039", "Handpiece Oil", "Equipment & Care", 2, 2, 130.0, 45000.0),
            Seed("A2-040", "Irrigation Needle Box", "Disposables", 1, 2, 310.0, 64650.0),
            Seed("A2-041", "K-Files #6", "Endodontics", 4, 2, 55.0, 12000.0),
            Seed("A2-042", "K-Files #8", "Endodontics", 4, 2, 55.0, 12000.0),
            Seed("A2-043", "K-Files #10", "Endodontics", 9, 3, 55.0, 12000.0),
            Seed("A2-044", "K-Files #20", "Endodontics", 2, 2, 55.0, 12000.0),
            Seed("A2-045", "K-Files #25", "Endodontics", 3, 2, 55.0, 12000.0),
            Seed("A2-046", "K-Files 15-40", "Endodontics", 4, 2, 55.0, 12000.0),
            Seed("A2-047", "K-Files 45-80", "Endodontics", 10, 3, 55.0, 12000.0),
            Seed("A2-048", "Kit Bleaching", "Cosmetic", 1, 1, 600.0, 120000.0),
            Seed("A2-049", "Matrix Band", "Restorative", 2, 2, 80.0, 20000.0),
            Seed("A2-050", "MTA", "Endodontics", 12, 3, 30.0, 12000.0),
            Seed("A2-051", "Needle Dental", "Disposables", 3, 2, 170.0, 35000.0),
            Seed("A2-052", "Paper Points 15-40", "Endodontics", 11, 3, 107.0, 20000.0),
            Seed("A2-053", "Paper Points 45-80", "Endodontics", 5, 2, 107.0, 20000.0),
            Seed("A2-054", "Paper Points F2", "Endodontics", 1, 2, 100.0, 20000.0),
            Seed("A2-055", "Paper Points F3", "Endodontics", 1, 2, 100.0, 20000.0),
            Seed("A2-056", "Paper Points 25.4", "Endodontics", 2, 2, 67.0, 18000.0),
            Seed("A2-057", "Paper Points 25.6", "Endodontics", 3, 2, 67.0, 18000.0),
            Seed("A2-058", "Paper Points 30.4", "Endodontics", 1, 2, 67.0, 18000.0),
            Seed("A2-059", "Paper Points 35.4", "Endodontics", 4, 2, 67.0, 18000.0),
            Seed("A2-060", "Pouch Sterilization", "Disposables", 1, 2, 25.0, 30000.0),
            Seed("A2-061", "Polishing Paste", "Restorative", 4, 2, 60.0, 20000.0),
            Seed("A2-062", "Polishing Strips", "Restorative", 1, 2, 120.0, 22000.0),
            Seed("A2-063", "Polishing Disc", "Restorative", 3, 3, 130.0, 22000.0),
            Seed("A2-064", "Retraction Cord", "Restorative", 2, 2, 90.0, 25000.0),
            Seed("A2-065", "Rotary Files Pieps Gold", "Endodontics", 3, 2, 285.0, 50000.0),
            Seed("A2-066", "Rotary Files 3M Gold", "Endodontics", 2, 2, 285.0, 50000.0),
            Seed("A2-067", "Rubber Dam Sheets", "Restorative", 2, 2, 270.0, 60000.0),
            Seed("A2-068", "Sealer Sealmate", "Endodontics", 4, 2, 635.0, 105000.0),
            Seed("A2-069", "Silicon Polishers", "Restorative", 1, 2, 110.0, 22000.0),
            Seed("A2-070", "Spreader", "Endodontics", 2, 2, 55.0, 12000.0),
            Seed("A2-071", "Suction Tips", "Disposables", 2, 2, 92.0, 20000.0),
            Seed("A2-072", "Saddle Matrix", "Restorative", 1, 2, 230.0, 40000.0),
            Seed("A2-073", "Sectional Matrix", "Restorative", 1, 2, 205.0, 35000.0),
            Seed("A2-074", "TF Files", "Endodontics", 1, 2, 85.0, 18000.0),
            Seed("A2-075", "Wedges", "Restorative", 2, 2, 145.0, 30000.0),
            Seed("A2-076", "Wrap Dental", "Disposables", 0, 2, 130.0, 35000.0),
            Seed("A2-077", "ZOE Powder", "Endodontics", 3, 2, 400.0, 70000.0),
            Seed("A2-078", "ZOE Power & Liquid", "Endodontics", 1, 2, 450.0, 80000.0)
        )
        db.beginTransaction()
        try {
            for (item in items) {
                val cv = ContentValues().apply {
                    put("code", item.code)
                    put("name", item.name)
                    put("category", item.cat)
                    put("manual_qty", item.qty)
                    put("reorder_level", item.reorder)
                    put("cost_egp", item.egp)
                    put("sell_sdg", item.sdg)
                }
                db.insert("products", null, cv)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun getExchangeRate(): Double {
        readableDatabase.rawQuery("SELECT value FROM settings WHERE key='exchange_rate'", null).use {
            return if (it.moveToFirst()) it.getDouble(0) else 112.50
        }
    }

    fun updateExchangeRate(rate: Double) {
        val cv = ContentValues().apply {
            put("key", "exchange_rate")
            put("value", rate)
        }
        writableDatabase.insertWithOnConflict("settings", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getCustomers(): List<String> {
        val list = mutableListOf<String>()
        readableDatabase.rawQuery("SELECT name FROM customers ORDER BY rowid ASC", null).use {
            while (it.moveToNext()) list.add(it.getString(0))
        }
        return list
    }

    fun addCustomer(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val cv = ContentValues().apply { put("name", trimmed) }
        writableDatabase.insertWithOnConflict("customers", null, cv, SQLiteDatabase.CONFLICT_IGNORE)
    }

    fun getProducts(): List<Product> {
        val sql = """
            SELECT p.code, p.name, p.category, p.manual_qty,
                   COALESCE((
                       SELECT SUM(il.qty)
                       FROM invoice_lines il
                       INNER JOIN invoices i ON i.invoice_no = il.invoice_no
                       WHERE il.product_code = p.code AND i.invoice_type = 'FINAL'
                   ), 0) AS sold_qty,
                   p.reorder_level, p.cost_egp, p.sell_sdg
            FROM products p
            ORDER BY p.code ASC
        """.trimIndent()
        val list = mutableListOf<Product>()
        readableDatabase.rawQuery(sql, null).use { c ->
            while (c.moveToNext()) {
                list.add(
                    Product(
                        code = c.getString(0),
                        name = c.getString(1),
                        category = c.getString(2),
                        manualQty = c.getInt(3),
                        soldQty = c.getInt(4),
                        reorderLevel = c.getInt(5),
                        costEgp = c.getDouble(6),
                        sellSdg = c.getDouble(7)
                    )
                )
            }
        }
        return list
    }

    fun saveOrUpdateProduct(
        code: String,
        name: String,
        category: String,
        manualQty: Int,
        reorderLevel: Int,
        costEgp: Double,
        sellSdg: Double
    ) {
        val cv = ContentValues().apply {
            put("code", code.trim())
            put("name", name.trim())
            put("category", category.trim())
            put("manual_qty", manualQty.coerceAtLeast(0))
            put("reorder_level", reorderLevel.coerceAtLeast(0))
            put("cost_egp", costEgp.coerceAtLeast(0.0))
            put("sell_sdg", sellSdg.coerceAtLeast(0.0))
        }
        writableDatabase.insertWithOnConflict("products", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    private fun generateNextInvoiceNo(db: SQLiteDatabase, invoiceType: String): String {
        val prefix = if (invoiceType == InvoiceTypes.PROFORMA) "PRF" else "INV"
        var maxNum = 0
        db.rawQuery(
            "SELECT invoice_no FROM invoices WHERE invoice_type = ?",
            arrayOf(invoiceType)
        ).use { c ->
            while (c.moveToNext()) {
                val no = c.getString(0)
                val parsed = no.substringAfter('-', "").toIntOrNull()
                if (parsed != null && parsed > maxNum) maxNum = parsed
            }
        }
        return String.format(Locale.US, "%s-%04d", prefix, maxNum + 1)
    }

    fun createInvoice(
        customerName: String,
        paymentStatus: String,
        discountSdg: Double,
        exchangeRate: Double,
        cart: List<CartItem>,
        invoiceType: String = InvoiceTypes.FINAL
    ): String {
        val db = writableDatabase
        val invoiceNo = generateNextInvoiceNo(db, invoiceType)
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

        db.beginTransaction()
        try {
            val invCv = ContentValues().apply {
                put("invoice_no", invoiceNo)
                put("date", today)
                put("customer_name", customerName)
                put("payment_status", paymentStatus)
                put("discount_sdg", discountSdg.coerceAtLeast(0.0))
                put("exchange_rate", exchangeRate)
                put("invoice_type", invoiceType)
            }
            db.insertOrThrow("invoices", null, invCv)

            for (item in cart) {
                val lineCv = ContentValues().apply {
                    put("invoice_no", invoiceNo)
                    put("product_code", item.product.code)
                    put("product_name", item.product.name)
                    put("qty", item.qty)
                    put("unit_sell_sdg", item.product.sellSdg)
                    put("unit_cost_sdg", item.product.costSdg(exchangeRate))
                }
                db.insertOrThrow("invoice_lines", null, lineCv)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return invoiceNo
    }

    fun convertProformaToFinal(
        proformaInvoiceNo: String,
        paymentStatus: String
    ): ConvertProformaResult {
        val db = writableDatabase
        db.beginTransaction()
        try {
            // Confirm proforma exists
            var exists = false
            db.rawQuery(
                "SELECT invoice_type FROM invoices WHERE invoice_no = ?",
                arrayOf(proformaInvoiceNo)
            ).use { c ->
                if (c.moveToFirst() && c.getString(0) == InvoiceTypes.PROFORMA) {
                    exists = true
                }
            }
            if (!exists) return ConvertProformaResult.NotFound(proformaInvoiceNo)

            // Validate available stock for every line before deducting
            val linesToCheck = mutableListOf<Pair<String, Pair<String, Int>>>()
            db.rawQuery(
                "SELECT product_code, product_name, qty FROM invoice_lines WHERE invoice_no = ?",
                arrayOf(proformaInvoiceNo)
            ).use { lc ->
                while (lc.moveToNext()) {
                    linesToCheck.add(lc.getString(0) to (lc.getString(1) to lc.getInt(2)))
                }
            }

            for ((code, nameAndQty) in linesToCheck) {
                val (prodName, neededQty) = nameAndQty
                var available = 0
                db.rawQuery(
                    """
                    SELECT p.manual_qty - COALESCE((
                        SELECT SUM(il.qty)
                        FROM invoice_lines il
                        INNER JOIN invoices i ON i.invoice_no = il.invoice_no
                        WHERE il.product_code = p.code AND i.invoice_type = 'FINAL'
                    ), 0)
                    FROM products p
                    WHERE p.code = ?
                    """.trimIndent(),
                    arrayOf(code)
                ).use { qc ->
                    if (qc.moveToFirst()) available = qc.getInt(0)
                }
                if (available < neededQty) {
                    return ConvertProformaResult.InsufficientStock(
                        "الكمية غير كافية من $prodName (المطلوب: $neededQty | المتوفر: ${available.coerceAtLeast(0)})"
                    )
                }
            }

            val newInvoiceNo = generateNextInvoiceNo(db, InvoiceTypes.FINAL)
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

            val invCv = ContentValues().apply {
                put("invoice_no", newInvoiceNo)
                put("date", today)
                put("payment_status", paymentStatus)
                put("invoice_type", InvoiceTypes.FINAL)
            }
            db.update("invoices", invCv, "invoice_no = ?", arrayOf(proformaInvoiceNo))

            val lineCv = ContentValues().apply { put("invoice_no", newInvoiceNo) }
            db.update("invoice_lines", lineCv, "invoice_no = ?", arrayOf(proformaInvoiceNo))

            db.setTransactionSuccessful()
            return ConvertProformaResult.Success(newInvoiceNo)
        } finally {
            db.endTransaction()
        }
    }

    fun deleteInvoice(invoiceNo: String) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("invoice_lines", "invoice_no = ?", arrayOf(invoiceNo))
            db.delete("invoices", "invoice_no = ?", arrayOf(invoiceNo))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun updateInvoicePaymentStatus(invoiceNo: String, newStatus: String) {
        val cv = ContentValues().apply { put("payment_status", newStatus) }
        writableDatabase.update("invoices", cv, "invoice_no = ?", arrayOf(invoiceNo))
    }

    fun getInvoices(): List<Invoice> {
        val invoices = mutableListOf<Invoice>()
        val db = readableDatabase
        db.rawQuery(
            "SELECT invoice_no, date, customer_name, payment_status, discount_sdg, exchange_rate, invoice_type FROM invoices ORDER BY seq DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                val invNo = c.getString(0)
                val lines = mutableListOf<InvoiceLine>()
                db.rawQuery(
                    "SELECT product_code, product_name, qty, unit_sell_sdg, unit_cost_sdg FROM invoice_lines WHERE invoice_no=?",
                    arrayOf(invNo)
                ).use { lc ->
                    while (lc.moveToNext()) {
                        lines.add(
                            InvoiceLine(
                                code = lc.getString(0),
                                name = lc.getString(1),
                                qty = lc.getInt(2),
                                unitSellSdg = lc.getDouble(3),
                                unitCostSdg = lc.getDouble(4)
                            )
                        )
                    }
                }
                invoices.add(
                    Invoice(
                        invoiceNo = invNo,
                        date = c.getString(1),
                        customerName = c.getString(2),
                        paymentStatus = c.getString(3),
                        discountSdg = c.getDouble(4),
                        exchangeRateSnapshot = c.getDouble(5),
                        invoiceType = c.getString(6) ?: InvoiceTypes.FINAL,
                        lines = lines
                    )
                )
            }
        }
        return invoices
    }
}
