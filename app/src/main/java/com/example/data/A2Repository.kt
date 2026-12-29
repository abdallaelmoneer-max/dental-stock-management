package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class A2DataSnapshot(
    val exchangeRate: Double,
    val products: List<Product>,
    val customers: List<String>,
    val invoices: List<Invoice>
)

class A2Repository(private val dbHelper: A2DatabaseHelper) {

    suspend fun loadSnapshot(): A2DataSnapshot = withContext(Dispatchers.IO) {
        A2DataSnapshot(
            exchangeRate = dbHelper.getExchangeRate(),
            products = dbHelper.getProducts(),
            customers = dbHelper.getCustomers(),
            invoices = dbHelper.getInvoices()
        )
    }

    suspend fun updateExchangeRate(rate: Double) = withContext(Dispatchers.IO) {
        dbHelper.updateExchangeRate(rate)
    }

    suspend fun addCustomer(name: String) = withContext(Dispatchers.IO) {
        dbHelper.addCustomer(name)
    }

    suspend fun saveOrUpdateProduct(
        code: String,
        name: String,
        category: String,
        manualQty: Int,
        reorderLevel: Int,
        costEgp: Double,
        sellSdg: Double
    ) = withContext(Dispatchers.IO) {
        dbHelper.saveOrUpdateProduct(
            code = code,
            name = name,
            category = category,
            manualQty = manualQty,
            reorderLevel = reorderLevel,
            costEgp = costEgp,
            sellSdg = sellSdg
        )
    }

    suspend fun createInvoice(
        customerName: String,
        paymentStatus: String,
        discountSdg: Double,
        exchangeRate: Double,
        cart: List<CartItem>,
        invoiceType: String = InvoiceTypes.FINAL
    ): String = withContext(Dispatchers.IO) {
        dbHelper.createInvoice(
            customerName = customerName,
            paymentStatus = paymentStatus,
            discountSdg = discountSdg,
            exchangeRate = exchangeRate,
            cart = cart,
            invoiceType = invoiceType
        )
    }

    suspend fun convertProformaToFinal(
        proformaInvoiceNo: String,
        paymentStatus: String
    ): ConvertProformaResult = withContext(Dispatchers.IO) {
        dbHelper.convertProformaToFinal(proformaInvoiceNo, paymentStatus)
    }

    suspend fun deleteInvoice(invoiceNo: String) = withContext(Dispatchers.IO) {
        dbHelper.deleteInvoice(invoiceNo)
    }

    suspend fun updateInvoicePaymentStatus(invoiceNo: String, newStatus: String) =
        withContext(Dispatchers.IO) {
            dbHelper.updateInvoicePaymentStatus(invoiceNo, newStatus)
        }
}
