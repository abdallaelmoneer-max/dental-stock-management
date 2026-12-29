package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.A2DatabaseHelper
import com.example.data.A2Repository
import com.example.data.CartItem
import com.example.data.ConvertProformaResult
import com.example.data.InvoiceTypes
import com.example.data.PaymentMethods
import com.example.ui.A2ViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("DMS - Dental Management", appName)
    }

    @Test
    fun `proforma invoice does not deduct stock until converted to final`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = A2DatabaseHelper(context)
        val bond = db.getProducts().first { it.code == "A2-007" }
        val initialQty = bond.currentQty
        assertTrue(initialQty >= 2)

        val proformaNo = db.createInvoice(
            customerName = "د. أسامة العوض",
            paymentStatus = PaymentMethods.CASH,
            discountSdg = 0.0,
            exchangeRate = 112.50,
            cart = listOf(CartItem(bond, 2)),
            invoiceType = InvoiceTypes.PROFORMA
        )
        assertEquals("PRF-0001", proformaNo)

        val afterProforma = db.getProducts().first { it.code == "A2-007" }
        assertEquals(initialQty, afterProforma.currentQty)
        assertEquals(0, afterProforma.soldQty)

        val convertResult = db.convertProformaToFinal(proformaNo, PaymentMethods.BANKAK)
        assertTrue(convertResult is ConvertProformaResult.Success)
        val finalNo = (convertResult as ConvertProformaResult.Success).newInvoiceNo
        assertEquals("INV-0001", finalNo)

        val afterConvert = db.getProducts().first { it.code == "A2-007" }
        assertEquals(initialQty - 2, afterConvert.currentQty)
        assertEquals(2, afterConvert.soldQty)

        val saved = db.getInvoices().first { it.invoiceNo == finalNo }
        assertEquals(InvoiceTypes.FINAL, saved.invoiceType)
        assertEquals(PaymentMethods.BANKAK, saved.paymentStatus)
    }

    @Test
    fun `database seeds 78 products and deducts stock on final invoice creation`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = A2DatabaseHelper(context)
        val products = db.getProducts()
        assertEquals(78, products.size)
        assertEquals(112.50, db.getExchangeRate(), 0.001)

        val bond = products.first { it.code == "A2-007" }
        val initialQty = bond.currentQty
        assertTrue(initialQty >= 2)

        val invNo = db.createInvoice(
            customerName = "د. أسامة العوض",
            paymentStatus = PaymentMethods.CASH,
            discountSdg = 5000.0,
            exchangeRate = 112.50,
            cart = listOf(CartItem(bond, 2)),
            invoiceType = InvoiceTypes.FINAL
        )
        assertEquals("INV-0001", invNo)

        val updatedBond = db.getProducts().first { it.code == "A2-007" }
        assertEquals(initialQty - 2, updatedBond.currentQty)
        assertEquals(2, updatedBond.soldQty)

        val invoices = db.getInvoices()
        assertEquals(1, invoices.size)
        assertEquals(85000.0, invoices.first().netTotalSdg, 0.01)
    }

    @Test
    fun `setCartItemQuantity clamps in final mode allows unlimited in proforma and removes on zero`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = A2DatabaseHelper(context)
        val repo = A2Repository(db)
        val vm = A2ViewModel(repo)
        val product = db.getProducts().first { it.currentQty > 0 }

        // FINAL mode clamps to stock
        vm.setInvoiceType(InvoiceTypes.FINAL)
        vm.setCartItemQuantity(product, product.currentQty + 50)
        assertEquals(product.currentQty, vm.uiState.value.cart.first { it.product.code == product.code }.qty)

        // Zero removes item
        vm.setCartItemQuantity(product, 0)
        assertTrue(vm.uiState.value.cart.none { it.product.code == product.code })

        // PROFORMA mode allows arbitrary large typed quantity
        vm.setInvoiceType(InvoiceTypes.PROFORMA)
        vm.setCartItemQuantity(product, product.currentQty + 50)
        assertEquals(product.currentQty + 50, vm.uiState.value.cart.first { it.product.code == product.code }.qty)
    }
}
