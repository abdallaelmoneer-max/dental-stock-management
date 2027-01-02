package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AppTab
import com.example.data.CartItem
import com.example.data.CloudA2Repository
import com.example.data.CloudInvoice
import com.example.data.CloudInvoiceCost
import com.example.data.CloudProduct
import com.example.data.CloudProductCost
import com.example.data.CompanyDoc
import com.example.data.CompanyMember
import com.example.data.CompanyRole
import com.example.data.CurrencyCodes
import com.example.data.CustomerDebtSummary
import com.example.data.CustomerPayment
import com.example.data.CustomerRecord
import com.example.data.DEFAULT_EGP_RATE
import com.example.data.DEFAULT_EXPIRY_ALERT_DAYS
import com.example.data.DEFAULT_USD_RATE
import com.example.data.ExpiryStatus
import com.example.data.FOUNDER_EMAIL
import com.example.data.Invoice
import com.example.data.InvoiceFilters
import com.example.data.InvoiceTypes
import com.example.data.LicenseRecord
import com.example.data.PaymentMethods
import com.example.data.PlatformSalesConfig
import com.example.data.Product
import com.example.data.UserCompanyMembership
import com.example.data.fmtNum
import com.example.data.friendlyCloudErrorAr
import com.example.ui.util.ConnectivityObserver
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CloudWorkspaceState(
    val isLoading: Boolean = true,
    val selectedTab: AppTab = AppTab.DASHBOARD,
    val previousTab: AppTab = AppTab.DASHBOARD,
    val companyId: String = "",
    val companyName: String = "",
    val inviteCode: String = "",
    val logoDataUrl: String = "",
    val primaryColorHex: String = "",
    val accentColorHex: String = "",
    val bankakAccountNumber: String = "",
    val bankakAccountName: String = "",
    val isInviteCodeActive: Boolean = true,
    val userRole: String = CompanyRole.ADMIN,
    val currentUserUid: String = "",
    val currentUserEmail: String = "",
    val currentUserEmailVerified: Boolean = false,
    val currentUserName: String = "",
    val founderUid: String = "",
    val exchangeRate: Double = DEFAULT_USD_RATE,
    val egpExchangeRate: Double = DEFAULT_EGP_RATE,
    val baseCurrency: String = CurrencyCodes.USD,
    val expiryAlertDays: Int = DEFAULT_EXPIRY_ALERT_DAYS,
    val proformaCurrency: String = CurrencyCodes.USD,
    val products: List<Product> = emptyList(),
    val customers: List<String> = emptyList(),
    val customerRecords: List<CustomerRecord> = emptyList(),
    val customerPayments: List<CustomerPayment> = emptyList(),
    val customerDebts: List<CustomerDebtSummary> = emptyList(),
    val invoices: List<Invoice> = emptyList(),
    val archivedInvoices: List<Invoice> = emptyList(),
    val members: List<CompanyMember> = emptyList(),
    val activeInvoiceNo: String? = null,
    val invoiceListFilter: String = InvoiceFilters.ALL,
    val invoiceSalesmanFilterUid: String? = null,
    val inventoryStatusFilter: String = Product.STATUS_ALL,
    val selectedInvoiceType: String = InvoiceTypes.FINAL,
    val cart: List<CartItem> = emptyList(),
    val selectedCustomer: String = "",
    val paymentMethod: String = PaymentMethods.CASH,
    val discountText: String = "0",
    val initialPaidText: String = "",
    val bankakRefText: String = "",
    val isSaving: Boolean = false,
    val isOnline: Boolean = true,
    val hasPendingWrites: Boolean = false,
    val licenseRecord: LicenseRecord? = null,
    val platformSalesConfig: PlatformSalesConfig = PlatformSalesConfig(),
    val allLicenses: List<LicenseRecord> = emptyList(),
    val isLoadingAllLicenses: Boolean = false,
    val allLicensesError: String? = null,
    val companyTeams: Map<String, List<CompanyMember>> = emptyMap(),
    val isLoadingCompanyTeams: Boolean = false,
    val deletingCompanyId: String? = null
) {
    val isCeo: Boolean get() = true
    val isFounder: Boolean get() = founderUid.isNotBlank() && currentUserUid == founderUid
    val isPlatformFounder: Boolean
        get() = currentUserEmailVerified && currentUserEmail.equals(FOUNDER_EMAIL, ignoreCase = true)
    val isTrialExpiredOrLocked: Boolean
        get() = !isPlatformFounder && licenseRecord?.isExpiredOrLocked() == true
    val totalReceivablesUsd: Double
        get() = customerDebts.sumOf { it.remainingUsd }
    val debtorsCount: Int
        get() = customerDebts.count { it.hasDebt }
    val expiredProductsCount: Int
        get() = products.count { it.expiryStatus(expiryAlertDays) == ExpiryStatus.EXPIRED }
    val expiringSoonProductsCount: Int
        get() = products.count { it.expiryStatus(expiryAlertDays) == ExpiryStatus.EXPIRING_SOON }
    val isCurrentUserOwner: Boolean
        get() = founderUid.isNotBlank() && currentUserUid == founderUid

    val cartItemCount: Int get() = cart.sumOf { it.qty }
    val activeBaseRate: Double get() = CurrencyCodes.rateFor(baseCurrency, exchangeRate, egpExchangeRate)
    val cartSubtotalSdg: Double get() = cart.sumOf { it.product.sellInSdg(exchangeRate) * it.qty }
    val cartSubtotalUsd: Double get() = if (exchangeRate > 0.0) cartSubtotalSdg / exchangeRate else 0.0
    val cartSubtotalRef: Double get() = if (activeBaseRate > 0.0) cartSubtotalSdg / activeBaseRate else 0.0
    val discountSdg: Double get() = discountText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val discountUsd: Double get() = if (exchangeRate > 0.0) discountSdg / exchangeRate else 0.0
    val discountRef: Double get() = if (activeBaseRate > 0.0) discountSdg / activeBaseRate else 0.0
    val cartNetTotalSdg: Double get() = (cartSubtotalSdg - discountSdg).coerceAtLeast(0.0)
    val cartNetTotalUsd: Double get() = (cartSubtotalUsd - discountUsd).coerceAtLeast(0.0)
    val cartNetTotalRef: Double get() = (cartSubtotalRef - discountRef).coerceAtLeast(0.0)
    val cartTotalCostSdg: Double get() = cart.sumOf { it.product.costInSdg(exchangeRate, egpExchangeRate) * it.qty }
    val cartTotalCostUsd: Double get() = if (exchangeRate > 0.0) cartTotalCostSdg / exchangeRate else 0.0
    val cartNetProfitUsd: Double get() = cartNetTotalUsd - cartTotalCostUsd
    val cartNetProfitSdg: Double get() = cartNetTotalSdg - cartTotalCostSdg
    val isProformaDraft: Boolean get() = selectedInvoiceType == InvoiceTypes.PROFORMA
    val effectiveProformaCurrency: String
        get() = if (proformaCurrency == CurrencyCodes.SDG) CurrencyCodes.SDG else CurrencyCodes.USD

    fun customerPhoneFor(name: String): String =
        customerRecords.firstOrNull { it.name.equals(name, ignoreCase = true) }?.phone.orEmpty()
}

class CloudWorkspaceViewModel(
    private val cloudRepo: CloudA2Repository,
    private val connectivityObserver: ConnectivityObserver?,
    private val membership: UserCompanyMembership,
    private val userUid: String,
    private val userEmail: String,
    private val userEmailVerified: Boolean,
    private val userDisplayName: String
) : ViewModel() {

    private val companyId = membership.companyId
    private val isCeo = true
    private val ceoUid = membership.ceoUid
    private val isPlatformFounder =
        userEmailVerified && userEmail.equals(FOUNDER_EMAIL, ignoreCase = true)

    private val _uiState = MutableStateFlow(
        CloudWorkspaceState(
            companyId = companyId,
            companyName = membership.companyName,
            inviteCode = membership.inviteCode,
            userRole = CompanyRole.ADMIN,
            currentUserUid = userUid,
            currentUserEmail = userEmail,
            currentUserEmailVerified = userEmailVerified,
            currentUserName = userDisplayName.ifBlank { "أدمن" },
            founderUid = membership.ceoUid
        )
    )
    val uiState: StateFlow<CloudWorkspaceState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 6)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var rawProducts: List<CloudProduct> = emptyList()
    private var productCostDetails: Map<String, CloudProductCost> = emptyMap()
    private var rawInvoices: List<CloudInvoice> = emptyList()
    private var invoiceCosts: Map<String, CloudInvoiceCost> = emptyMap()
    private var currentCustomerRecords: List<CustomerRecord> = emptyList()
    private var currentPayments: List<CustomerPayment> = emptyList()
    private var currentRate: Double = DEFAULT_USD_RATE
    private var currentEgpRate: Double = DEFAULT_EGP_RATE
    private var currentBaseCurrency: String = CurrencyCodes.USD

    init {
        startListeners()
    }

    private fun startListeners() {
        // 0. Network connectivity & pending Firestore writes
        connectivityObserver?.let { observer ->
            viewModelScope.launch {
                observer.observeIsOnline().collect { online ->
                    _uiState.update { it.copy(isOnline = online) }
                }
            }
        }
        viewModelScope.launch {
            cloudRepo.hasPendingWrites.collect { pending ->
                _uiState.update { it.copy(hasPendingWrites = pending) }
            }
        }

        // 1. Company metadata (exchange rate, invite code, name, logo & brand colors)
        viewModelScope.launch {
            cloudRepo.observeCompany(companyId).collect { company: CompanyDoc? ->
                if (company != null) {
                    val safeRate = company.exchangeRate.takeIf { it > 0.0 } ?: DEFAULT_USD_RATE
                    val safeEgpRate = company.egpExchangeRate.takeIf { it > 0.0 } ?: DEFAULT_EGP_RATE
                    val safeBase = CurrencyCodes.normalizeForeign(company.baseCurrency)
                    currentRate = safeRate
                    currentEgpRate = safeEgpRate
                    currentBaseCurrency = safeBase
                    _uiState.update {
                        val syncedProforma = if (it.proformaCurrency == CurrencyCodes.SDG) {
                            CurrencyCodes.SDG
                        } else {
                            CurrencyCodes.USD
                        }
                        it.copy(
                            companyName = company.name.ifBlank { it.companyName },
                            inviteCode = company.inviteCode.ifBlank { it.inviteCode },
                            exchangeRate = safeRate,
                            egpExchangeRate = safeEgpRate,
                            baseCurrency = safeBase,
                            expiryAlertDays = company.expiryAlertDays.coerceIn(1, 365),
                            proformaCurrency = syncedProforma,
                            logoDataUrl = company.logoDataUrl,
                            primaryColorHex = company.primaryColorHex,
                            accentColorHex = company.accentColorHex,
                            bankakAccountNumber = company.bankakAccountNumber,
                            bankakAccountName = company.bankakAccountName
                        )
                    }
                    rebuildDerivedState()
                }
            }
        }

        // 2. Products + isolated currency costs
        viewModelScope.launch {
            combine(
                cloudRepo.observeProducts(companyId),
                cloudRepo.observeProductCostDetails(companyId)
            ) { prods, costs -> prods to costs }
                .collect { (prods, costs) ->
                    rawProducts = prods
                    productCostDetails = costs
                    rebuildDerivedState()
                }
        }

        // 3. Customers (detailed records with phones)
        viewModelScope.launch {
            cloudRepo.observeCustomersDetailed(companyId).collect { records ->
                currentCustomerRecords = records
                val names = records.map { it.name }.distinct().sorted()
                _uiState.update { current ->
                    val resolvedCustomer = when {
                        current.selectedCustomer.isNotBlank() && current.selectedCustomer in names ->
                            current.selectedCustomer
                        else -> names.firstOrNull().orEmpty()
                    }
                    current.copy(
                        customers = names,
                        customerRecords = records,
                        selectedCustomer = resolvedCustomer
                    )
                }
                rebuildDerivedState()
            }
        }

        // 4. Customer Payments Ledger (USD-anchored settlements & Bankak refs)
        viewModelScope.launch {
            cloudRepo.observeCustomerPayments(companyId).collect { payments ->
                currentPayments = payments
                _uiState.update { it.copy(customerPayments = payments) }
                rebuildDerivedState()
            }
        }

        // 5. Invoices + Cost Snapshots
        viewModelScope.launch {
            combine(
                cloudRepo.observeInvoices(companyId, userUid, isCeo = true),
                cloudRepo.observeInvoiceCosts(companyId, ceoUid)
            ) { invs, costs -> invs to costs }
                .collect { (invs, costs) ->
                    rawInvoices = invs
                    invoiceCosts = costs
                    rebuildDerivedState()
                }
        }

        // 6. Team members & invite code status
        viewModelScope.launch {
            cloudRepo.observeMembers(companyId).collect { members ->
                _uiState.update { it.copy(members = members) }
            }
        }
        if (membership.inviteCode.isNotBlank()) {
            viewModelScope.launch {
                val active = cloudRepo.getInviteCodeActive(membership.inviteCode)
                _uiState.update { it.copy(isInviteCodeActive = active) }
            }
        }

        // 7. License record & platform sales config (for trial countdown / lock gate)
        if (membership.ceoUid == userUid) {
            viewModelScope.launch {
                cloudRepo.ensureLicenseExistsForCompany(
                    companyId = companyId,
                    companyName = membership.companyName,
                    ownerUid = userUid,
                    ownerEmail = userEmail,
                    ownerName = userDisplayName
                )
                cloudRepo.ensureOwnerAccountRecord(
                    uid = userUid,
                    email = userEmail,
                    primaryCompanyId = companyId
                )
            }
        }
        viewModelScope.launch {
            cloudRepo.observeLicenseRecord(companyId).collect { record ->
                _uiState.update { it.copy(licenseRecord = record) }
            }
        }
        viewModelScope.launch {
            cloudRepo.observePlatformSalesConfig().collect { cfg ->
                _uiState.update { it.copy(platformSalesConfig = cfg) }
            }
        }

        // 8. Founder-only isolated license registry stream
        if (isPlatformFounder) {
            _uiState.update { it.copy(isLoadingAllLicenses = true, allLicensesError = null) }
            viewModelScope.launch {
                cloudRepo.observeAllLicenses().collect { result ->
                    result.onSuccess { list ->
                        _uiState.update {
                            it.copy(
                                allLicenses = list,
                                isLoadingAllLicenses = false,
                                allLicensesError = null
                            )
                        }
                        loadAllCompanyTeams(list.map { it.companyId })
                    }.onFailure { err ->
                        _uiState.update {
                            it.copy(
                                isLoadingAllLicenses = false,
                                allLicensesError = friendlyCloudErrorAr(err)
                            )
                        }
                    }
                }
            }
        }
    }

    private fun rebuildDerivedState() {
        val mappedProducts = rawProducts.map { prod ->
            val key = prod.code.ifBlank { prod.docId }
            val costDetail = productCostDetails[key]
            val costCurrency = costDetail?.effectiveCostCurrency ?: CurrencyCodes.USD
            val costAmount = costDetail?.effectiveCostAmount ?: 0.0
            val costUsd = when {
                costDetail == null -> 0.0
                costCurrency == CurrencyCodes.EGP && currentRate > 0.0 -> (costAmount * currentEgpRate) / currentRate
                else -> costDetail.effectiveCostUsd
            }
            prod.toProduct(
                costUsd = costUsd,
                liveRate = currentRate,
                costCurrency = costCurrency,
                costAmount = costAmount
            )
        }
        val productCostsUsdMap = productCostDetails.mapValues { (_, d) ->
            if (d.effectiveCostCurrency == CurrencyCodes.EGP && currentRate > 0.0) {
                (d.effectiveCostAmount * currentEgpRate) / currentRate
            } else d.effectiveCostUsd
        }
        val mappedAllInvoices = rawInvoices.map { inv ->
            inv.toInvoice(
                isCeo = isCeo,
                productCostsUsd = productCostsUsdMap,
                costSnapshot = invoiceCosts[inv.docId]
            )
        }
        val activeInvoices = mappedAllInvoices.filter { !it.isDeleted }
        val archived = mappedAllInvoices.filter { it.isDeleted }

        // Build USD-anchored customer debt summaries
        val phoneMap = currentCustomerRecords.associate { it.name.trim().lowercase() to it.phone }
        val allNames = (
            currentCustomerRecords.map { it.name.trim() } +
                activeInvoices.filter { it.isFinal && it.paymentStatus == PaymentMethods.CREDIT }.map { it.customerName.trim() } +
                currentPayments.map { it.customerName.trim() }
            ).filter { it.isNotBlank() }.distinct().sorted()

        val debtSummaries = allNames.map { name ->
            val key = name.lowercase()
            val creditInvs = activeInvoices.filter {
                it.isFinal && it.paymentStatus == PaymentMethods.CREDIT &&
                    it.customerName.trim().equals(name, ignoreCase = true)
            }
            val custPayments = currentPayments.filter {
                it.customerName.trim().equals(name, ignoreCase = true)
            }
            CustomerDebtSummary(
                customerName = name,
                phone = phoneMap[key].orEmpty(),
                totalCreditUsd = creditInvs.sumOf { it.effectiveNetTotalUsd },
                initialPaidOnCreditUsd = creditInvs.sumOf { it.paidAmountUsd },
                ledgerPaidUsd = custPayments.sumOf { it.amountUsd },
                creditInvoicesCount = creditInvs.size,
                payments = custPayments
            )
        }.sortedWith(compareByDescending<CustomerDebtSummary> { it.remainingUsd }.thenBy { it.customerName })

        _uiState.update { current ->
            val productMap = mappedProducts.associateBy { it.code }
            val isProforma = current.selectedInvoiceType == InvoiceTypes.PROFORMA
            val syncedCart = current.cart.mapNotNull { item ->
                val latest = productMap[item.product.code] ?: return@mapNotNull null
                if (isProforma) CartItem(latest, item.qty)
                else {
                    val clamped = item.qty.coerceAtMost(latest.currentQty)
                    if (clamped > 0) CartItem(latest, clamped) else null
                }
            }
            val visiblePool = if (current.invoiceListFilter == InvoiceFilters.ARCHIVE) archived else activeInvoices
            val resolvedInvoiceNo = current.activeInvoiceNo?.takeIf { no ->
                visiblePool.any { it.invoiceNo == no } || activeInvoices.any { it.invoiceNo == no }
            } ?: visiblePool.firstOrNull()?.invoiceNo

            current.copy(
                isLoading = false,
                products = mappedProducts,
                invoices = activeInvoices,
                archivedInvoices = archived,
                customerDebts = debtSummaries,
                cart = syncedCart,
                activeInvoiceNo = resolvedInvoiceNo
            )
        }
    }

    private fun nextInvoiceNo(type: String): String {
        val prefix = if (type == InvoiceTypes.PROFORMA) "PRF" else "INV"
        val existingNumbers = (_uiState.value.invoices + _uiState.value.archivedInvoices)
            .mapNotNull { inv ->
                if (inv.invoiceNo.startsWith("$prefix-")) {
                    inv.invoiceNo.removePrefix("$prefix-").takeWhile { it.isDigit() }.toIntOrNull()
                } else null
            }
        val next = (existingNumbers.maxOrNull() ?: 0) + 1
        val candidate = "$prefix-${next.toString().padStart(4, '0')}"
        val taken = (_uiState.value.invoices + _uiState.value.archivedInvoices).any { it.invoiceNo == candidate }
        return if (!taken) candidate else "$prefix-${next.toString().padStart(4, '0')}-${(10..99).random()}"
    }

    // ---------- Navigation & Filters ----------

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun openNewSale(invoiceType: String = InvoiceTypes.FINAL) {
        _uiState.update { current ->
            val targetPrevious = if (current.selectedTab != AppTab.NEW_SALE) current.selectedTab else current.previousTab
            val nextCart = if (invoiceType == InvoiceTypes.FINAL) {
                current.cart.mapNotNull { item ->
                    val clamped = item.qty.coerceAtMost(item.product.currentQty)
                    if (clamped > 0) item.copy(qty = clamped) else null
                }
            } else current.cart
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
            val dest = if (current.previousTab == AppTab.NEW_SALE) AppTab.DASHBOARD else current.previousTab
            current.copy(selectedTab = dest)
        }
    }

    fun setInvoiceType(invoiceType: String) {
        var adjusted = 0
        _uiState.update { current ->
            val updatedCart = if (invoiceType == InvoiceTypes.FINAL) {
                current.cart.mapNotNull { item ->
                    val clamped = item.qty.coerceAtMost(item.product.currentQty)
                    if (clamped != item.qty) adjusted++
                    if (clamped > 0) item.copy(qty = clamped) else null
                }
            } else current.cart
            current.copy(selectedInvoiceType = invoiceType, cart = updatedCart)
        }
        if (adjusted > 0) {
            _messages.tryEmit("تم تعديل كميات بعض الأصناف لتطابق المتوفر في المخزون")
        }
    }

    fun openInventoryWithFilter(statusFilter: String) {
        _uiState.update { it.copy(selectedTab = AppTab.INVENTORY, inventoryStatusFilter = statusFilter) }
    }

    fun setInventoryStatusFilter(statusFilter: String) {
        _uiState.update { it.copy(inventoryStatusFilter = statusFilter) }
    }

    fun openInvoicesWithFilter(filter: String) {
        _uiState.update { state ->
            val firstMatch = filteredInvoicesFor(state, filter, state.invoiceSalesmanFilterUid).firstOrNull()?.invoiceNo
            state.copy(
                selectedTab = AppTab.INVOICES,
                invoiceListFilter = filter,
                activeInvoiceNo = firstMatch
            )
        }
    }

    fun setInvoiceListFilter(filter: String) {
        _uiState.update { state ->
            val list = filteredInvoicesFor(state, filter, state.invoiceSalesmanFilterUid)
            val nextActive = state.activeInvoiceNo?.takeIf { no -> list.any { it.invoiceNo == no } }
                ?: list.firstOrNull()?.invoiceNo
            state.copy(invoiceListFilter = filter, activeInvoiceNo = nextActive)
        }
    }

    fun setInvoiceSalesmanFilter(salesmanUid: String?) {
        _uiState.update { state ->
            val list = filteredInvoicesFor(state, state.invoiceListFilter, salesmanUid)
            val nextActive = state.activeInvoiceNo?.takeIf { no -> list.any { it.invoiceNo == no } }
                ?: list.firstOrNull()?.invoiceNo
            state.copy(invoiceSalesmanFilterUid = salesmanUid, activeInvoiceNo = nextActive)
        }
    }

    private fun filteredInvoicesFor(
        state: CloudWorkspaceState,
        filter: String,
        salesmanUid: String?
    ): List<Invoice> {
        val base = when (filter) {
            InvoiceFilters.ARCHIVE -> state.archivedInvoices
            InvoiceFilters.FINAL -> state.invoices.filter { it.isFinal }
            InvoiceFilters.PROFORMA -> state.invoices.filter { it.isProforma }
            else -> state.invoices
        }
        return if (salesmanUid != null) base.filter { it.createdByUid == salesmanUid } else base
    }

    fun selectInvoice(invoiceNo: String) {
        _uiState.update { it.copy(activeInvoiceNo = invoiceNo) }
    }

    // ---------- Cart Actions ----------

    fun setSelectedCustomer(customer: String) {
        _uiState.update { it.copy(selectedCustomer = customer) }
    }

    fun setPaymentMethod(method: String) {
        _uiState.update { it.copy(paymentMethod = method) }
    }

    fun setProformaCurrency(currency: String) {
        val norm = CurrencyCodes.normalizeAny(currency)
        _uiState.update { it.copy(proformaCurrency = norm) }
    }

    fun setDiscountText(text: String) {
        _uiState.update { it.copy(discountText = text) }
    }

    fun setInitialPaidText(text: String) {
        _uiState.update { it.copy(initialPaidText = text) }
    }

    fun setBankakRefText(text: String) {
        _uiState.update { it.copy(bankakRefText = text) }
    }

    fun incrementCartItem(product: Product) {
        val state = _uiState.value
        val existing = state.cart.find { it.product.code == product.code }
        val inCartQty = existing?.qty ?: 0
        if (!state.isProformaDraft && product.currentQty - inCartQty <= 0) {
            _messages.tryEmit("لا توجد كمية إضافية متوفرة من ${product.name}")
            return
        }
        val updated = if (existing == null) {
            state.cart + CartItem(product, 1)
        } else {
            state.cart.map { if (it.product.code == product.code) it.copy(qty = it.qty + 1) else it }
        }
        _uiState.update { it.copy(cart = updated) }
    }

    fun decrementCartItem(productCode: String) {
        _uiState.update { state ->
            state.copy(
                cart = state.cart.mapNotNull { item ->
                    if (item.product.code == productCode) {
                        val next = item.qty - 1
                        if (next > 0) item.copy(qty = next) else null
                    } else item
                }
            )
        }
    }

    fun setCartItemQuantity(product: Product, requestedQty: Int) {
        val state = _uiState.value
        val existing = state.cart.find { it.product.code == product.code }
        if (requestedQty <= 0) {
            if (existing != null) {
                _uiState.update { s -> s.copy(cart = s.cart.filterNot { it.product.code == product.code }) }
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
            } else requestedQty
        }
        val updated = if (existing == null) {
            state.cart + CartItem(product, finalQty)
        } else {
            state.cart.map { if (it.product.code == product.code) it.copy(qty = finalQty) else it }
        }
        _uiState.update { it.copy(cart = updated) }
    }

    fun removeFromCart(productCode: String) {
        _uiState.update { state -> state.copy(cart = state.cart.filterNot { it.product.code == productCode }) }
    }

    fun clearCart() {
        _uiState.update { it.copy(cart = emptyList(), discountText = "0", initialPaidText = "", bankakRefText = "") }
    }

    fun loadInvoiceIntoCart(invoice: Invoice, asType: String = InvoiceTypes.PROFORMA) {
        _uiState.update { state ->
            val productMap = state.products.associateBy { it.code }
            val cartItems = invoice.lines.mapNotNull { line ->
                val prod = productMap[line.code] ?: return@mapNotNull null
                CartItem(prod, line.qty)
            }
            val safeRate = if (state.exchangeRate > 0.0) state.exchangeRate else 1.0
            val discSdg = kotlin.math.round(invoice.effectiveDiscountUsd * safeRate)
            val discText = if (discSdg <= 0.0) "0" else discSdg.toLong().toString()
            state.copy(
                previousTab = AppTab.INVOICES,
                selectedTab = AppTab.NEW_SALE,
                selectedInvoiceType = asType,
                selectedCustomer = invoice.customerName,
                paymentMethod = invoice.paymentStatus,
                discountText = discText,
                cart = cartItems
            )
        }
        _messages.tryEmit("تم نسخ أصناف ${invoice.invoiceNo} إلى السلة")
    }

    // ---------- Cloud Mutations ----------

    fun updateExchangeRate(newRate: Double) {
        if (newRate <= 0) {
            _messages.tryEmit("أدخل سعر صرف دولار صحيح أكبر من صفر")
            return
        }
        viewModelScope.launch {
            cloudRepo.updateExchangeRate(companyId, newRate)
                .onSuccess { _messages.tryEmit("تم تحديث سعر صرف الدولار إلى ${fmtNum(newRate)} ج.س/$") }
                .onFailure { _messages.tryEmit(friendlyCloudErrorAr(it)) }
        }
    }

    fun updateEgpExchangeRate(newRate: Double) {
        if (newRate <= 0) {
            _messages.tryEmit("أدخل سعر صرف جنيه مصري صحيح أكبر من صفر")
            return
        }
        viewModelScope.launch {
            cloudRepo.updateEgpExchangeRate(companyId, newRate)
                .onSuccess { _messages.tryEmit("تم تحديث سعر صرف الجنيه المصري إلى ${fmtNum(newRate)} ج.س/ج.م") }
                .onFailure { _messages.tryEmit(friendlyCloudErrorAr(it)) }
        }
    }

    fun updateBaseCurrency(newCurrency: String) {
        val norm = CurrencyCodes.normalizeForeign(newCurrency)
        viewModelScope.launch {
            cloudRepo.updateBaseCurrency(companyId, norm)
                .onSuccess {
                    _uiState.update { state ->
                        val nextProforma = if (state.proformaCurrency == CurrencyCodes.SDG) CurrencyCodes.SDG else CurrencyCodes.USD
                        state.copy(baseCurrency = norm, proformaCurrency = nextProforma)
                    }
                    _messages.tryEmit("تم اعتماد ${CurrencyCodes.labelAr(norm)} كعملة مرجعية نشطة")
                }
                .onFailure { _messages.tryEmit(friendlyCloudErrorAr(it)) }
        }
    }

    fun updateExpiryAlertDays(days: Int) {
        if (days !in 1..365) {
            _messages.tryEmit("أدخل مدة تنبيه صحيحة بين 1 و 365 يوماً")
            return
        }
        viewModelScope.launch {
            cloudRepo.updateExpiryAlertDays(companyId, days)
                .onSuccess {
                    _uiState.update { it.copy(expiryAlertDays = days) }
                    _messages.tryEmit("تم ضبط تنبيه الصلاحية على $days يوماً قبل الانتهاء")
                }
                .onFailure { _messages.tryEmit(friendlyCloudErrorAr(it)) }
        }
    }

    fun updateCompanyBranding(
        newCompanyName: String,
        logoDataUrl: String,
        primaryColorHex: String,
        accentColorHex: String,
        bankakAccountNumber: String = "",
        bankakAccountName: String = "",
        onComplete: (Boolean) -> Unit = {}
    ) {
        val state = _uiState.value
        val trimmedName = newCompanyName.trim()
        if (trimmedName.length < 2) {
            _messages.tryEmit("أدخل اسم الشركة (حرفين على الأقل)")
            onComplete(false)
            return
        }
        viewModelScope.launch {
            cloudRepo.updateCompanyBranding(
                companyId = companyId,
                inviteCode = state.inviteCode,
                updatedByUid = userUid,
                companyName = trimmedName,
                logoDataUrl = logoDataUrl,
                primaryColorHex = primaryColorHex,
                accentColorHex = accentColorHex,
                bankakAccountNumber = bankakAccountNumber,
                bankakAccountName = bankakAccountName
            ).onSuccess {
                _uiState.update {
                    it.copy(
                        companyName = trimmedName,
                        logoDataUrl = logoDataUrl,
                        primaryColorHex = primaryColorHex,
                        accentColorHex = accentColorHex,
                        bankakAccountNumber = bankakAccountNumber.trim().take(60),
                        bankakAccountName = bankakAccountName.trim().take(120)
                    )
                }
                _messages.tryEmit("تم تحديث هوية الشركة وبيانات حساب بنكك بنجاح")
                onComplete(true)
            }.onFailure { err ->
                _messages.tryEmit(friendlyCloudErrorAr(err))
                onComplete(false)
            }
        }
    }

    fun addCustomer(name: String, phone: String = "", selectAfterAdd: Boolean = false) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            cloudRepo.addCustomer(companyId, ceoUid, userUid, trimmed, phone)
                .onSuccess {
                    if (selectAfterAdd) {
                        _uiState.update { it.copy(selectedCustomer = trimmed) }
                    }
                    _messages.tryEmit("تمت إضافة العميل: $trimmed")
                }
                .onFailure { _messages.tryEmit(friendlyCloudErrorAr(it)) }
        }
    }

    fun updateCustomerPhone(customerName: String, phone: String, notes: String = "") {
        val existingDocId = _uiState.value.customerRecords
            .firstOrNull { it.name.equals(customerName, ignoreCase = true) }?.docId
        viewModelScope.launch {
            cloudRepo.updateCustomerPhone(companyId, ceoUid, userUid, customerName, existingDocId, phone, notes)
                .onSuccess { _messages.tryEmit("تم تحديث رقم واتساب $customerName") }
                .onFailure { _messages.tryEmit(friendlyCloudErrorAr(it)) }
        }
    }

    fun addCustomerPayment(
        customerName: String,
        amountInput: Double,
        currency: String,
        exchangeRateUsed: Double,
        method: String,
        bankakRef: String,
        note: String,
        onComplete: (Boolean) -> Unit = {}
    ) {
        if (amountInput <= 0.0 || exchangeRateUsed <= 0.0) {
            _messages.tryEmit("أدخل مبلغاً وسعر صرف صحيحين")
            onComplete(false)
            return
        }
        val amountUsd = if (currency == "USD") amountInput else amountInput / exchangeRateUsed
        val amountSdg = if (currency == "SDG") amountInput else amountInput * exchangeRateUsed
        viewModelScope.launch {
            cloudRepo.addCustomerPayment(
                companyId = companyId,
                ceoUid = ceoUid,
                createdByUid = userUid,
                createdByName = _uiState.value.currentUserName,
                customerName = customerName,
                amountUsd = amountUsd,
                amountSdg = amountSdg,
                paymentCurrency = currency,
                exchangeRateUsed = exchangeRateUsed,
                method = method,
                bankakRef = bankakRef,
                note = note
            ).onSuccess {
                _messages.tryEmit("تم تسجيل دفعة بقيمة ${"%.2f".format(amountUsd)}$ لـ $customerName")
                onComplete(true)
            }.onFailure {
                _messages.tryEmit(friendlyCloudErrorAr(it))
                onComplete(false)
            }
        }
    }

    fun deleteCustomerPayment(payment: CustomerPayment) {
        if (payment.docId.isBlank()) return
        viewModelScope.launch {
            cloudRepo.deleteCustomerPayment(companyId, payment.docId)
                .onSuccess { _messages.tryEmit("تم حذف الدفعة وإعادة المبلغ للدين") }
                .onFailure { _messages.tryEmit(friendlyCloudErrorAr(it)) }
        }
    }

    fun saveProduct(
        code: String,
        name: String,
        category: String,
        manualQty: Int,
        reorderLevel: Int,
        costUsd: Double,
        sellUsd: Double,
        costCurrency: String = _uiState.value.baseCurrency,
        costAmount: Double = costUsd,
        sellSdgOverride: Double? = null,
        expiryDate: String = ""
    ) {
        val existingSold = _uiState.value.products.firstOrNull { it.code == code }?.soldQty
        val state = _uiState.value
        val normCurrency = CurrencyCodes.normalizeForeign(costCurrency)
        val safeUsdRate = if (state.exchangeRate > 0.0) state.exchangeRate else DEFAULT_USD_RATE
        val safeEgpRate = if (state.egpExchangeRate > 0.0) state.egpExchangeRate else DEFAULT_EGP_RATE
        val resolvedCostUsd = if (normCurrency == CurrencyCodes.EGP) {
            (costAmount * safeEgpRate) / safeUsdRate
        } else {
            costAmount
        }
        viewModelScope.launch {
            cloudRepo.saveProduct(
                companyId = companyId,
                ceoUid = ceoUid,
                existingSoldQty = existingSold,
                code = code,
                name = name,
                category = category,
                manualQty = manualQty,
                reorderLevel = reorderLevel,
                costUsd = resolvedCostUsd,
                sellUsd = sellUsd,
                liveRate = safeUsdRate,
                costCurrency = normCurrency,
                costAmount = costAmount,
                sellSdgOverride = sellSdgOverride,
                expiryDate = expiryDate
            ).onSuccess {
                _messages.tryEmit("تم حفظ الصنف: $name")
            }.onFailure {
                _messages.tryEmit(friendlyCloudErrorAr(it))
            }
        }
    }

    fun quickRestock(product: Product, addUnits: Int) {
        if (addUnits <= 0) return
        saveProduct(
            code = product.code,
            name = product.name,
            category = product.category,
            manualQty = product.manualQty + addUnits,
            reorderLevel = product.reorderLevel,
            costUsd = product.effectiveCostUsd,
            sellUsd = product.effectiveSellUsd(_uiState.value.exchangeRate),
            costCurrency = product.effectiveCostCurrency,
            costAmount = product.effectiveCostAmount,
            sellSdgOverride = product.sellSdg,
            expiryDate = product.expiryDate
        )
    }

    fun deleteProduct(product: Product) {
        viewModelScope.launch {
            cloudRepo.deleteProduct(companyId, product.code)
                .onSuccess {
                    _uiState.update { s -> s.copy(cart = s.cart.filterNot { it.product.code == product.code }) }
                    _messages.tryEmit("تم حذف الصنف: ${product.name}")
                }
                .onFailure { _messages.tryEmit(friendlyCloudErrorAr(it)) }
        }
    }

    fun applyShippingDistribution(updates: List<com.example.ui.components.ShippingCostUpdate>) {
        if (updates.isEmpty()) return
        viewModelScope.launch {
            cloudRepo.batchUpdateProductCosts(companyId, ceoUid, updates)
                .onSuccess { count ->
                    _messages.tryEmit("تم توزيع الشحن وتحديث تكلفة $count صنف بنجاح")
                }
                .onFailure { _messages.tryEmit(friendlyCloudErrorAr(it)) }
        }
    }

    fun saveCurrentInvoice() {
        val state = _uiState.value
        if (state.isSaving) return
        if (state.cart.isEmpty()) {
            _messages.tryEmit("السلة فارغة — أضف أصنافاً أولاً")
            return
        }
        if (state.selectedCustomer.isBlank()) {
            _messages.tryEmit("اختر العميل أولاً")
            return
        }
        val type = state.selectedInvoiceType
        val isProforma = type == InvoiceTypes.PROFORMA
        val invNo = nextInvoiceNo(type)
        val safeRate = if (state.exchangeRate > 0.0) state.exchangeRate else DEFAULT_USD_RATE
        val safeEgpRate = if (state.egpExchangeRate > 0.0) state.egpExchangeRate else DEFAULT_EGP_RATE
        val resolvedRefCurrency = CurrencyCodes.normalizeForeign(state.baseCurrency)
        val resolvedPaymentStatus = if (isProforma) PaymentMethods.CASH else state.paymentMethod
        val resolvedInvoiceCurrency = when {
            isProforma -> state.effectiveProformaCurrency
            else -> CurrencyCodes.USD
        }
        val paidSdg = if (!isProforma && state.paymentMethod == PaymentMethods.CREDIT) {
            state.initialPaidText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        } else 0.0
        val paidUsd = paidSdg / safeRate
        val custPhone = state.customerPhoneFor(state.selectedCustomer)

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            val result = cloudRepo.createInvoice(
                companyId = companyId,
                ceoUid = ceoUid,
                createdByUid = userUid,
                createdByName = state.currentUserName,
                invoiceNo = invNo,
                customerName = state.selectedCustomer,
                customerPhone = custPhone,
                paymentStatus = resolvedPaymentStatus,
                discountUsd = state.discountUsd,
                exchangeRate = safeRate,
                cart = state.cart,
                invoiceType = type,
                paidAmountUsd = paidUsd,
                paidAmountSdg = paidSdg,
                bankakRef = if (isProforma) "" else state.bankakRefText,
                isOnline = state.isOnline,
                invoiceCurrency = resolvedInvoiceCurrency,
                referenceCurrency = resolvedRefCurrency,
                egpRate = safeEgpRate
            )
            result.onSuccess { createdNo ->
                val nextFilter = if (type == InvoiceTypes.PROFORMA) InvoiceFilters.PROFORMA else InvoiceFilters.FINAL
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        cart = emptyList(),
                        discountText = "0",
                        initialPaidText = "",
                        bankakRefText = "",
                        selectedTab = AppTab.INVOICES,
                        invoiceListFilter = nextFilter,
                        activeInvoiceNo = createdNo
                    )
                }
                _messages.tryEmit(
                    when {
                        !state.isOnline -> "تم حفظ $createdNo محلياً — ستتم المزامنة تلقائياً عند توفر الإنترنت"
                        type == InvoiceTypes.PROFORMA -> "تم حفظ الفاتورة المبدئية $createdNo"
                        else -> "تم حفظ الفاتورة $createdNo وخصم المخزون"
                    }
                )
            }.onFailure { err ->
                _uiState.update { it.copy(isSaving = false) }
                _messages.tryEmit(friendlyCloudErrorAr(err))
            }
        }
    }

    fun convertProformaToFinal(invoiceNo: String, paymentStatus: String, bankakRef: String = "") {
        val invoice = _uiState.value.invoices.firstOrNull { it.invoiceNo == invoiceNo } ?: return
        val newNo = nextInvoiceNo(InvoiceTypes.FINAL)
        viewModelScope.launch {
            cloudRepo.convertProformaToFinal(companyId, invoice, newNo, paymentStatus, bankakRef)
                .onSuccess { createdNo ->
                    _uiState.update {
                        it.copy(
                            selectedTab = AppTab.INVOICES,
                            invoiceListFilter = InvoiceFilters.FINAL,
                            activeInvoiceNo = createdNo
                        )
                    }
                    _messages.tryEmit("تم تحويلها إلى فاتورة نهائية $createdNo وخصم المخزون")
                }
                .onFailure { _messages.tryEmit(friendlyCloudErrorAr(it)) }
        }
    }

    fun updateInvoicePaymentStatus(invoiceNo: String, newStatus: String) {
        val invoice = _uiState.value.invoices.firstOrNull { it.invoiceNo == invoiceNo } ?: return
        if (invoice.docId.isBlank()) return
        viewModelScope.launch {
            cloudRepo.updateInvoicePaymentStatus(
                companyId = companyId,
                invoiceDocId = invoice.docId,
                newStatus = newStatus,
                referenceCurrency = CurrencyCodes.USD
            )
                .onSuccess { _messages.tryEmit("تم تحديث حالة الدفع للفاتورة $invoiceNo إلى $newStatus") }
                .onFailure { _messages.tryEmit(friendlyCloudErrorAr(it)) }
        }
    }

    fun updateInvoiceCurrency(invoiceNo: String, newCurrency: String) {
        val invoice = _uiState.value.invoices.firstOrNull { it.invoiceNo == invoiceNo } ?: return
        if (invoice.docId.isBlank()) return
        val norm = CurrencyCodes.normalizeAny(newCurrency)
        viewModelScope.launch {
            cloudRepo.updateInvoiceCurrency(companyId, invoice.docId, norm)
                .onSuccess {
                    _messages.tryEmit("تم تغيير عملة الفاتورة المبدئية إلى ${CurrencyCodes.labelAr(norm)}")
                }
                .onFailure { _messages.tryEmit(friendlyCloudErrorAr(it)) }
        }
    }

    fun softDeleteInvoice(invoice: Invoice) {
        if (invoice.docId.isBlank()) return
        viewModelScope.launch {
            cloudRepo.softDeleteInvoice(
                companyId = companyId,
                invoiceDocId = invoice.docId,
                deletedByUid = userUid,
                deletedByName = _uiState.value.currentUserName
            ).onSuccess {
                _messages.tryEmit("تم نقل الفاتورة ${invoice.invoiceNo} إلى أرشيف المحذوفات")
            }.onFailure {
                _messages.tryEmit(friendlyCloudErrorAr(it))
            }
        }
    }

    fun restoreArchivedInvoice(invoice: Invoice) {
        if (invoice.docId.isBlank()) return
        viewModelScope.launch {
            cloudRepo.restoreInvoice(companyId, invoice.docId)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            invoiceListFilter = if (invoice.isProforma) InvoiceFilters.PROFORMA else InvoiceFilters.FINAL,
                            activeInvoiceNo = invoice.invoiceNo
                        )
                    }
                    _messages.tryEmit("تمت استعادة الفاتورة ${invoice.invoiceNo} بنجاح")
                }
                .onFailure { _messages.tryEmit(friendlyCloudErrorAr(it)) }
        }
    }

    fun deleteInvoicePermanently(invoice: Invoice) {
        if (invoice.docId.isBlank()) return
        viewModelScope.launch {
            cloudRepo.deleteInvoiceAndRestoreStock(companyId, invoice)
                .onSuccess { restoredUnits ->
                    val message = if (invoice.isFinal && restoredUnits > 0) {
                        "تم حذف الفاتورة ${invoice.invoiceNo} وإرجاع $restoredUnits قطعة إلى المخزون"
                    } else {
                        "تم حذف الفاتورة ${invoice.invoiceNo} نهائياً"
                    }
                    _messages.tryEmit(message)
                }
                .onFailure { _messages.tryEmit(friendlyCloudErrorAr(it)) }
        }
    }

    fun toggleInviteCodeActive(active: Boolean) {
        val code = _uiState.value.inviteCode
        if (code.isBlank()) return
        viewModelScope.launch {
            cloudRepo.setInviteCodeActive(code, active)
                .onSuccess {
                    _uiState.update { it.copy(isInviteCodeActive = active) }
                    _messages.tryEmit(if (active) "تم تفعيل كود الدعوة" else "تم إيقاف كود الدعوة مؤقتاً")
                }
                .onFailure { _messages.tryEmit(friendlyCloudErrorAr(it)) }
        }
    }

    fun setMemberActive(member: CompanyMember, isActive: Boolean) {
        if (!_uiState.value.isFounder || member.uid == ceoUid) return
        viewModelScope.launch {
            cloudRepo.setMemberActive(companyId, member.uid, isActive)
                .onSuccess {
                    _messages.tryEmit(
                        if (isActive) "تم تفعيل حساب ${member.displayName}" else "تم إيقاف حساب ${member.displayName}"
                    )
                }
                .onFailure { _messages.tryEmit(friendlyCloudErrorAr(it)) }
        }
    }

    // ---------- Founder Console Actions (strictly verified founder email only) ----------

    fun refreshAllLicenses() {
        if (!isPlatformFounder) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingAllLicenses = true, allLicensesError = null) }
            cloudRepo.fetchAllLicensesFromServer()
                .onSuccess { list ->
                    _uiState.update {
                        it.copy(
                            allLicenses = list,
                            isLoadingAllLicenses = false,
                            allLicensesError = null
                        )
                    }
                    loadAllCompanyTeams(list.map { it.companyId })
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingAllLicenses = false,
                            allLicensesError = friendlyCloudErrorAr(err)
                        )
                    }
                }
        }
    }

    private fun loadAllCompanyTeams(companyIds: List<String>) {
        if (!isPlatformFounder) return
        if (companyIds.isEmpty()) {
            _uiState.update { it.copy(companyTeams = emptyMap(), isLoadingCompanyTeams = false) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingCompanyTeams = true) }
            val teams = cloudRepo.fetchAllCompanyTeamsForFounder(companyIds)
            _uiState.update { it.copy(companyTeams = teams, isLoadingCompanyTeams = false) }
        }
    }

    fun founderDeleteCompany(record: LicenseRecord, onComplete: (Boolean) -> Unit = {}) {
        if (!isPlatformFounder) return
        viewModelScope.launch {
            _uiState.update { it.copy(deletingCompanyId = record.companyId) }
            cloudRepo.deleteCompanyAsFounder(record.companyId, record.ownerUid)
                .onSuccess {
                    _uiState.update { state ->
                        state.copy(
                            allLicenses = state.allLicenses.filterNot { it.companyId == record.companyId },
                            companyTeams = state.companyTeams - record.companyId,
                            deletingCompanyId = null
                        )
                    }
                    _messages.tryEmit("تم حذف شركة ${record.companyName} نهائياً")
                    onComplete(true)
                }
                .onFailure { err ->
                    _uiState.update { it.copy(deletingCompanyId = null) }
                    _messages.tryEmit(friendlyCloudErrorAr(err))
                    onComplete(false)
                }
        }
    }

    fun founderActivateLifetime(
        companyId: String,
        planType: String,
        bankakRef: String,
        amountPaidSdg: Double,
        amountPaidUsd: Double,
        notes: String,
        onComplete: (Boolean) -> Unit = {}
    ) {
        if (!isPlatformFounder) return
        viewModelScope.launch {
            cloudRepo.activateLicenseLifetime(companyId, planType, bankakRef, amountPaidSdg, amountPaidUsd, notes)
                .onSuccess {
                    _messages.tryEmit("تم تفعيل النسخة الدائمة بنجاح ✅")
                    onComplete(true)
                }
                .onFailure {
                    _messages.tryEmit(friendlyCloudErrorAr(it))
                    onComplete(false)
                }
        }
    }

    fun founderExtendTrial(record: LicenseRecord, extraDays: Long) {
        if (!isPlatformFounder) return
        viewModelScope.launch {
            cloudRepo.extendLicenseTrial(record.companyId, record.trialEndsAtMillis, extraDays)
                .onSuccess { _messages.tryEmit("تم تمديد تجربة ${record.companyName} لمدة +$extraDays يوم") }
                .onFailure { _messages.tryEmit(friendlyCloudErrorAr(it)) }
        }
    }

    fun founderSetLocked(record: LicenseRecord, locked: Boolean) {
        if (!isPlatformFounder) return
        viewModelScope.launch {
            cloudRepo.setLicenseLocked(record.companyId, locked, record.planType)
                .onSuccess {
                    _messages.tryEmit(if (locked) "تم إغلاق ${record.companyName}" else "تم فتح ${record.companyName}")
                }
                .onFailure { _messages.tryEmit(friendlyCloudErrorAr(it)) }
        }
    }

    fun founderSaveSalesConfig(config: PlatformSalesConfig) {
        if (!isPlatformFounder) return
        viewModelScope.launch {
            cloudRepo.savePlatformSalesConfig(config)
                .onSuccess { _messages.tryEmit("تم حفظ إعدادات المبيعات وواتساب التفعيل") }
                .onFailure { _messages.tryEmit(friendlyCloudErrorAr(it)) }
        }
    }

    companion object {
        fun provideFactory(
            cloudRepo: CloudA2Repository,
            connectivityObserver: ConnectivityObserver?,
            membership: UserCompanyMembership,
            userUid: String,
            userEmail: String,
            userEmailVerified: Boolean,
            userDisplayName: String
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return CloudWorkspaceViewModel(
                    cloudRepo = cloudRepo,
                    connectivityObserver = connectivityObserver,
                    membership = membership,
                    userUid = userUid,
                    userEmail = userEmail,
                    userEmailVerified = userEmailVerified,
                    userDisplayName = userDisplayName
                ) as T
            }
        }
    }
}
