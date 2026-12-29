package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.A2Repository
import com.example.data.AppTab
import com.example.data.CartItem
import com.example.data.ConvertProformaResult
import com.example.data.Invoice
import com.example.data.InvoiceFilters
import com.example.data.InvoiceTypes
import com.example.data.PaymentMethods
import com.example.data.Product
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class A2UiState(
    val isLoading: Boolean = true,
    val selectedTab: AppTab = AppTab.DASHBOARD,
    val previousTab: AppTab = AppTab.DASHBOARD,
    val exchangeRate: Double = 112.50,
    val products: List<Product> = emptyList(),
    val customers: List<String> = emptyList(),
    val invoices: List<Invoice> = emptyList(),
    val activeInvoiceNo: String? = null,
    val invoiceListFilter: String = InvoiceFilters.ALL,
    val inventoryStatusFilter: String = Product.STATUS_ALL,
    val selectedInvoiceType: String = InvoiceTypes.FINAL,
    val cart: List<CartItem> = emptyList(),
    val selectedCustomer: String = "",
    val paymentMethod: String = PaymentMethods.CASH,
    val discountText: String = "0"
) {
    val cartItemCount: Int get() = cart.sumOf { it.qty }
    val cartSubtotalSdg: Double get() = cart.sumOf { it.product.sellSdg * it.qty }
    val discountSdg: Double get() = discountText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val cartNetTotalSdg: Double get() = (cartSubtotalSdg - discountSdg).coerceAtLeast(0.0)
    val cartEquivalentEgp: Double
        get() = if (exchangeRate > 0) cartNetTotalSdg / exchangeRate else 0.0
    val isProformaDraft: Boolean get() = selectedInvoiceType == InvoiceTypes.PROFORMA
}

class A2ViewModel(private val repository: A2Repository) : ViewModel() {

    private val _uiState = MutableStateFlow(A2UiState())
    val uiState: StateFlow<A2UiState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        refreshAll()
    }

    fun refreshAll(
        selectInvoiceNo: String? = null,
        navigateToTab: AppTab? = null,
        invoiceFilter: String? = null
    ) {
        viewModelScope.launch {
            val snapshot = repository.loadSnapshot()
            _uiState.update { current ->
                val productMap = snapshot.products.associateBy { it.code }
                val isProforma = current.selectedInvoiceType == InvoiceTypes.PROFORMA
                val syncedCart = current.cart.mapNotNull { item ->
                    val latest = productMap[item.product.code] ?: return@mapNotNull null
                    if (isProforma) {
                        CartItem(latest, item.qty)
                    } else {
                        val clampedQty = item.qty.coerceAtMost(latest.currentQty)
                        if (clampedQty > 0) CartItem(latest, clampedQty) else null
                    }
                }
                val resolvedCustomer = when {
                    current.selectedCustomer.isNotBlank() && current.selectedCustomer in snapshot.customers ->
                        current.selectedCustomer
                    else -> snapshot.customers.firstOrNull().orEmpty()
                }
                val resolvedInvoiceNo = selectInvoiceNo
                    ?: current.activeInvoiceNo?.takeIf { no -> snapshot.invoices.any { it.invoiceNo == no } }
                    ?: snapshot.invoices.firstOrNull()?.invoiceNo

                current.copy(
                    isLoading = false,
                    selectedTab = navigateToTab ?: current.selectedTab,
                    invoiceListFilter = invoiceFilter ?: current.invoiceListFilter,
                    exchangeRate = snapshot.exchangeRate,
                    products = snapshot.products,
                    customers = snapshot.customers,
                    invoices = snapshot.invoices,
                    activeInvoiceNo = resolvedInvoiceNo,
                    cart = syncedCart,
                    selectedCustomer = resolvedCustomer
                )
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun openNewSale(invoiceType: String = InvoiceTypes.FINAL) {
        _uiState.update { current ->
            val targetPrevious = if (current.selectedTab != AppTab.NEW_SALE) {
                current.selectedTab
            } else {
                current.previousTab
            }
            val nextCart = if (invoiceType == InvoiceTypes.FINAL) {
                current.cart.mapNotNull { item ->
                    val clamped = item.qty.coerceAtMost(item.product.currentQty)
                    if (clamped > 0) item.copy(qty = clamped) else null
                }
            } else {
                current.cart
            }
            current.copy(
                previousTab = targetPrevious,
                selectedTab = AppTab.NEW_SALE,
                selectedInvoiceType = invoiceType,
                cart = nextCart
            )
        }
    }

    fun navigateBackFromNewSale() {
        _uiState.update { current ->
            val destination = if (current.previousTab == AppTab.NEW_SALE) {
                AppTab.DASHBOARD
            } else {
                current.previousTab
            }
            current.copy(selectedTab = destination)
        }
    }

    fun setInvoiceType(invoiceType: String) {
        var adjustedCount = 0
        _uiState.update { current ->
            val updatedCart = if (invoiceType == InvoiceTypes.FINAL) {
                current.cart.mapNotNull { item ->
                    val clamped = item.qty.coerceAtMost(item.product.currentQty)
                    if (clamped != item.qty) adjustedCount++
                    if (clamped > 0) item.copy(qty = clamped) else null
                }
            } else {
                current.cart
            }
            current.copy(
                selectedInvoiceType = invoiceType,
                cart = updatedCart
            )
        }
        if (adjustedCount > 0) {
            _messages.tryEmit("تم تعديل كميات بعض الأصناف لتطابق المتوفر في المخزون")
        }
    }

    fun openInventoryWithFilter(statusFilter: String) {
        _uiState.update {
            it.copy(
                selectedTab = AppTab.INVENTORY,
                inventoryStatusFilter = statusFilter
            )
        }
    }

    fun openInvoicesWithFilter(filter: String) {
        _uiState.update { state ->
            val firstMatch = when (filter) {
                InvoiceFilters.FINAL -> state.invoices.firstOrNull { it.isFinal }?.invoiceNo
                InvoiceFilters.PROFORMA -> state.invoices.firstOrNull { it.isProforma }?.invoiceNo
                else -> state.invoices.firstOrNull()?.invoiceNo
            }
            state.copy(
                selectedTab = AppTab.INVOICES,
                invoiceListFilter = filter,
                activeInvoiceNo = firstMatch ?: state.activeInvoiceNo
            )
        }
    }

    fun setInvoiceListFilter(filter: String) {
        _uiState.update { state ->
            val currentActiveValid = when (filter) {
                InvoiceFilters.FINAL -> state.invoices.any { it.invoiceNo == state.activeInvoiceNo && it.isFinal }
                InvoiceFilters.PROFORMA -> state.invoices.any { it.invoiceNo == state.activeInvoiceNo && it.isProforma }
                else -> state.invoices.any { it.invoiceNo == state.activeInvoiceNo }
            }
            val nextActive = if (currentActiveValid) {
                state.activeInvoiceNo
            } else {
                when (filter) {
                    InvoiceFilters.FINAL -> state.invoices.firstOrNull { it.isFinal }?.invoiceNo
                    InvoiceFilters.PROFORMA -> state.invoices.firstOrNull { it.isProforma }?.invoiceNo
                    else -> state.invoices.firstOrNull()?.invoiceNo
                }
            }
            state.copy(
                invoiceListFilter = filter,
                activeInvoiceNo = nextActive
            )
        }
    }

    fun setInventoryStatusFilter(statusFilter: String) {
        _uiState.update { it.copy(inventoryStatusFilter = statusFilter) }
    }

    fun selectInvoice(invoiceNo: String) {
        _uiState.update { it.copy(activeInvoiceNo = invoiceNo) }
    }

    fun updateExchangeRate(newRate: Double) {
        if (newRate <= 0) {
            _messages.tryEmit("أدخل سعر صرف صحيح أكبر من صفر")
            return
        }
        viewModelScope.launch {
            repository.updateExchangeRate(newRate)
            refreshAll()
            _messages.tryEmit("تم تحديث سعر الصرف إلى $newRate ج.س")
        }
    }

    fun addCustomer(name: String, selectAfterAdd: Boolean = false) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.addCustomer(trimmed)
            if (selectAfterAdd) {
                _uiState.update { it.copy(selectedCustomer = trimmed) }
            }
            refreshAll()
            _messages.tryEmit("تمت إضافة العميل: $trimmed")
        }
    }

    fun saveProduct(
        code: String,
        name: String,
        category: String,
        manualQty: Int,
        reorderLevel: Int,
        costEgp: Double,
        sellSdg: Double
    ) {
        viewModelScope.launch {
            repository.saveOrUpdateProduct(
                code = code,
                name = name,
                category = category,
                manualQty = manualQty,
                reorderLevel = reorderLevel,
                costEgp = costEgp,
                sellSdg = sellSdg
            )
            refreshAll()
            _messages.tryEmit("تم حفظ الصنف: $name")
        }
    }

    fun quickRestock(product: Product, addUnits: Int) {
        if (addUnits <= 0) return
        viewModelScope.launch {
            repository.saveOrUpdateProduct(
                code = product.code,
                name = product.name,
                category = product.category,
                manualQty = product.manualQty + addUnits,
                reorderLevel = product.reorderLevel,
                costEgp = product.costEgp,
                sellSdg = product.sellSdg
            )
            refreshAll()
            _messages.tryEmit("تمت إضافة +$addUnits إلى ${product.name}")
        }
    }

    fun setSelectedCustomer(customer: String) {
        _uiState.update { it.copy(selectedCustomer = customer) }
    }

    fun setPaymentMethod(method: String) {
        _uiState.update { it.copy(paymentMethod = method) }
    }

    fun setDiscountText(text: String) {
        _uiState.update { it.copy(discountText = text) }
    }

    fun incrementCartItem(product: Product) {
        val state = _uiState.value
        val currentCart = state.cart
        val existing = currentCart.find { it.product.code == product.code }
        val inCartQty = existing?.qty ?: 0
        // Proforma invoices are quotations — they do not deduct stock, so allow quoting any qty
        if (!state.isProformaDraft && product.currentQty - inCartQty <= 0) {
            _messages.tryEmit("لا توجد كمية إضافية متوفرة من ${product.name}")
            return
        }
        val updated = if (existing == null) {
            currentCart + CartItem(product, 1)
        } else {
            currentCart.map {
                if (it.product.code == product.code) it.copy(qty = it.qty + 1) else it
            }
        }
        _uiState.update { it.copy(cart = updated) }
    }

    fun decrementCartItem(productCode: String) {
        val currentCart = _uiState.value.cart
        val updated = currentCart.mapNotNull { item ->
            if (item.product.code == productCode) {
                val next = item.qty - 1
                if (next > 0) item.copy(qty = next) else null
            } else {
                item
            }
        }
        _uiState.update { it.copy(cart = updated) }
    }

    fun setCartItemQuantity(product: Product, requestedQty: Int) {
        val state = _uiState.value
        val currentCart = state.cart
        val existing = currentCart.find { it.product.code == product.code }

        if (requestedQty <= 0) {
            if (existing != null) {
                _uiState.update { s ->
                    s.copy(cart = s.cart.filterNot { it.product.code == product.code })
                }
            }
            return
        }

        val finalQty = if (state.isProformaDraft) {
            requestedQty
        } else {
            if (product.currentQty <= 0) {
                _messages.tryEmit("الصنف ${product.name} غير متوفر حالياً في المخزون")
                return
            }
            if (requestedQty > product.currentQty) {
                _messages.tryEmit("تم ضبط الكمية إلى المتوفر (${product.currentQty}) من ${product.name}")
                product.currentQty
            } else {
                requestedQty
            }
        }

        val updated = if (existing == null) {
            currentCart + CartItem(product, finalQty)
        } else {
            currentCart.map {
                if (it.product.code == product.code) it.copy(qty = finalQty) else it
            }
        }
        _uiState.update { it.copy(cart = updated) }
    }

    fun removeFromCart(productCode: String) {
        _uiState.update { state ->
            state.copy(cart = state.cart.filterNot { it.product.code == productCode })
        }
    }

    fun clearCart() {
        _uiState.update { it.copy(cart = emptyList(), discountText = "0") }
    }

    fun saveCurrentInvoice() {
        val state = _uiState.value
        if (state.cart.isEmpty()) {
            _messages.tryEmit("السلة فارغة — أضف أصنافاً أولاً")
            return
        }
        if (state.selectedCustomer.isBlank()) {
            _messages.tryEmit("اختر العميل أولاً")
            return
        }
        val type = state.selectedInvoiceType
        viewModelScope.launch {
            val invNo = repository.createInvoice(
                customerName = state.selectedCustomer,
                paymentStatus = state.paymentMethod,
                discountSdg = state.discountSdg,
                exchangeRate = state.exchangeRate,
                cart = state.cart,
                invoiceType = type
            )
            _uiState.update { it.copy(cart = emptyList(), discountText = "0") }
            val nextFilter = if (type == InvoiceTypes.PROFORMA) {
                InvoiceFilters.PROFORMA
            } else {
                InvoiceFilters.FINAL
            }
            refreshAll(
                selectInvoiceNo = invNo,
                navigateToTab = AppTab.INVOICES,
                invoiceFilter = nextFilter
            )
            val msg = if (type == InvoiceTypes.PROFORMA) {
                "تم حفظ الفاتورة المبدئية $invNo (بدون خصم من المخزون)"
            } else {
                "تم حفظ الفاتورة $invNo وخصم المخزون"
            }
            _messages.tryEmit(msg)
        }
    }

    fun convertProformaToFinal(invoiceNo: String, paymentStatus: String) {
        viewModelScope.launch {
            when (val result = repository.convertProformaToFinal(invoiceNo, paymentStatus)) {
                is ConvertProformaResult.Success -> {
                    refreshAll(
                        selectInvoiceNo = result.newInvoiceNo,
                        navigateToTab = AppTab.INVOICES,
                        invoiceFilter = InvoiceFilters.FINAL
                    )
                    _messages.tryEmit("تم تحويلها إلى فاتورة نهائية ${result.newInvoiceNo} وخصم المخزون")
                }

                is ConvertProformaResult.InsufficientStock -> {
                    _messages.tryEmit(result.message)
                }

                is ConvertProformaResult.NotFound -> {
                    _messages.tryEmit("الفاتورة المبدئية غير موجودة")
                }
            }
        }
    }

    fun loadInvoiceIntoCart(invoice: Invoice, asType: String = InvoiceTypes.PROFORMA) {
        _uiState.update { state ->
            val productMap = state.products.associateBy { it.code }
            val cartItems = invoice.lines.mapNotNull { line ->
                val prod = productMap[line.code] ?: return@mapNotNull null
                CartItem(prod, line.qty)
            }
            state.copy(
                previousTab = AppTab.INVOICES,
                selectedTab = AppTab.NEW_SALE,
                selectedInvoiceType = asType,
                selectedCustomer = invoice.customerName,
                paymentMethod = invoice.paymentStatus,
                discountText = if (invoice.discountSdg % 1.0 == 0.0) {
                    invoice.discountSdg.toInt().toString()
                } else {
                    invoice.discountSdg.toString()
                },
                cart = cartItems
            )
        }
        _messages.tryEmit("تم نسخ أصناف ${invoice.invoiceNo} إلى السلة")
    }

    fun deleteProformaInvoice(invoiceNo: String) {
        viewModelScope.launch {
            repository.deleteInvoice(invoiceNo)
            refreshAll()
            _messages.tryEmit("تم حذف الفاتورة المبدئية $invoiceNo")
        }
    }

    fun updateInvoicePaymentStatus(invoiceNo: String, newStatus: String) {
        viewModelScope.launch {
            repository.updateInvoicePaymentStatus(invoiceNo, newStatus)
            refreshAll(selectInvoiceNo = invoiceNo)
            _messages.tryEmit("تم تحديث حالة الدفع للفاتورة $invoiceNo إلى $newStatus")
        }
    }

    companion object {
        fun provideFactory(repository: A2Repository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return A2ViewModel(repository) as T
                }
            }
    }
}
