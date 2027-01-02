package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class CloudA2Repository(private val context: Context) {

    private val databaseId: String = context.getString(R.string.firestore_database_id)
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(databaseId).also { db ->
        runCatching {
            val settings = FirebaseFirestoreSettings.Builder()
                .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                .build()
            db.firestoreSettings = settings
        }
    }
    private val secureRandom = SecureRandom()

    private val _hasPendingWrites = MutableStateFlow(false)
    val hasPendingWrites: StateFlow<Boolean> = _hasPendingWrites.asStateFlow()

    private fun companiesCol() = firestore.collection("companies")
    private fun inviteCodesCol() = firestore.collection("invite_codes")
    private fun membershipsCol(uid: String) =
        firestore.collection("user_memberships").document(uid).collection("companies")
    private fun licenseRegistryCol() = firestore.collection("license_registry")
    private fun platformConfigDoc() = firestore.collection("platform_config").document("sales")
    private fun ownerAccountDoc(uid: String) = firestore.collection("owner_accounts").document(uid)

    private fun companyDoc(companyId: String) = companiesCol().document(companyId)
    private fun membersCol(companyId: String) = companyDoc(companyId).collection("members")
    private fun productsCol(companyId: String) = companyDoc(companyId).collection("products")
    private fun productCostsCol(companyId: String) = companyDoc(companyId).collection("product_costs")
    private fun customersCol(companyId: String) = companyDoc(companyId).collection("customers")
    private fun customerPaymentsCol(companyId: String) = companyDoc(companyId).collection("customer_payments")
    private fun invoicesCol(companyId: String) = companyDoc(companyId).collection("invoices")
    private fun invoiceCostsCol(companyId: String) = companyDoc(companyId).collection("invoice_costs")

    private fun generateInviteCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString(6) {
            repeat(6) {
                append(alphabet[secureRandom.nextInt(alphabet.length)])
            }
        }
    }

    private fun safeId(raw: String, prefix: String): String {
        val trimmed = raw.trim()
        val isPureSafeAscii = trimmed.isNotEmpty() &&
            trimmed.length <= 120 &&
            Regex("^[a-zA-Z0-9][a-zA-Z0-9_\\-]*$").matches(trimmed) &&
            !trimmed.startsWith("__") &&
            !trimmed.endsWith("__") &&
            trimmed != "." &&
            trimmed != ".."
        if (isPureSafeAscii) return trimmed

        val digest = MessageDigest.getInstance("SHA-256")
            .digest(trimmed.toByteArray(Charsets.UTF_8))
            .take(10)
            .joinToString("") { "%02x".format(it) }
        return "${prefix}_$digest"
    }

    private fun safeDisplayName(displayName: String?, email: String?): String {
        val candidate = displayName?.trim().orEmpty()
            .ifBlank { email?.substringBefore('@')?.trim().orEmpty() }
            .ifBlank { "عضو الفريق" }
        return candidate.take(120)
    }

    private fun todayString(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun isOfflineError(e: Exception): Boolean {
        val msg = e.message.orEmpty().lowercase()
        return "unavailable" in msg || "offline" in msg || "network" in msg || "failed to get document" in msg
    }

    // ---------- Real-time Observers ----------

    fun observeUserCompanies(uid: String): Flow<List<UserCompanyMembership>> = callbackFlow {
        val path = "user_memberships/$uid/companies"
        val registration = membershipsCol(uid)
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot != null && snapshot.metadata.hasPendingWrites()) {
                    _hasPendingWrites.value = true
                }
                val list = snapshot?.documents.orEmpty().mapNotNull { doc ->
                    doc.toObject(UserCompanyMembership::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?.let { if (it.companyId.isBlank()) it.copy(companyId = doc.id) else it }
                }.sortedByDescending { it.isActive }
                trySend(list)
            }
        awaitClose { registration.remove() }
    }

    fun observeCompany(companyId: String): Flow<CompanyDoc?> = callbackFlow {
        val path = "companies/$companyId"
        val registration = companyDoc(companyId)
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.GET, path)
                    trySend(null)
                    return@addSnapshotListener
                }
                val doc = snapshot?.toObject(
                    CompanyDoc::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                trySend(doc)
            }
        awaitClose { registration.remove() }
    }

    fun observeMembers(companyId: String): Flow<List<CompanyMember>> = callbackFlow {
        val path = "companies/$companyId/members"
        val registration = membersCol(companyId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snapshot?.documents.orEmpty().mapNotNull { doc ->
                    doc.toObject(CompanyMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedWith(compareByDescending<CompanyMember> { it.isCeo }.thenByDescending { it.isActive }.thenBy { it.displayName })
                trySend(list)
            }
        awaitClose { registration.remove() }
    }

    fun observeProducts(companyId: String): Flow<List<CloudProduct>> = callbackFlow {
        val path = "companies/$companyId/products"
        val registration = productsCol(companyId)
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                _hasPendingWrites.value = snapshot?.metadata?.hasPendingWrites() == true
                val list = snapshot?.documents.orEmpty().mapNotNull { doc ->
                    doc.toObject(CloudProduct::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedBy { it.code }
                trySend(list)
            }
        awaitClose { registration.remove() }
    }

    fun observeProductCosts(companyId: String, ceoUid: String): Flow<Map<String, Double>> = callbackFlow {
        val path = "companies/$companyId/product_costs"
        val registration = productCostsCol(companyId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    trySend(emptyMap())
                    return@addSnapshotListener
                }
                val map = buildMap {
                    snapshot?.documents.orEmpty().forEach { doc ->
                        val item = doc.toObject(
                            CloudProductCost::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                        if (item != null) {
                            put(item.code.ifBlank { doc.id }, item.effectiveCostUsd)
                        }
                    }
                }
                trySend(map)
            }
        awaitClose { registration.remove() }
    }

    fun observeProductCostDetails(companyId: String): Flow<Map<String, CloudProductCost>> = callbackFlow {
        val path = "companies/$companyId/product_costs"
        val registration = productCostsCol(companyId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    trySend(emptyMap())
                    return@addSnapshotListener
                }
                val map = buildMap {
                    snapshot?.documents.orEmpty().forEach { doc ->
                        val item = doc.toObject(
                            CloudProductCost::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                        if (item != null) {
                            put(item.code.ifBlank { doc.id }, item)
                        }
                    }
                }
                trySend(map)
            }
        awaitClose { registration.remove() }
    }

    fun observeCustomers(companyId: String): Flow<List<String>> = callbackFlow {
        val path = "companies/$companyId/customers"
        val registration = customersCol(companyId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snapshot?.documents.orEmpty().mapNotNull { doc ->
                    val customer = doc.toObject(
                        CloudCustomer::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    if (customer != null && !customer.isDeleted && customer.name.isNotBlank()) {
                        customer.name
                    } else null
                }.distinct().sorted()
                trySend(list)
            }
        awaitClose { registration.remove() }
    }

    fun observeCustomersDetailed(companyId: String): Flow<List<CustomerRecord>> = callbackFlow {
        val path = "companies/$companyId/customers"
        val registration = customersCol(companyId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snapshot?.documents.orEmpty().mapNotNull { doc ->
                    val customer = doc.toObject(
                        CloudCustomer::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    if (customer != null && !customer.isDeleted && customer.name.isNotBlank()) {
                        customer.toRecord()
                    } else null
                }.sortedBy { it.name }
                trySend(list)
            }
        awaitClose { registration.remove() }
    }

    fun observeCustomerPayments(companyId: String): Flow<List<CustomerPayment>> = callbackFlow {
        val path = "companies/$companyId/customer_payments"
        val registration = customerPaymentsCol(companyId)
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                if (snapshot?.metadata?.hasPendingWrites() == true) {
                    _hasPendingWrites.value = true
                }
                val list = snapshot?.documents.orEmpty().mapNotNull { doc ->
                    doc.toObject(CloudCustomerPayment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toModel()
                }.sortedWith(compareByDescending<CustomerPayment> { it.date }.thenByDescending { it.docId })
                trySend(list)
            }
        awaitClose { registration.remove() }
    }

    fun observeInvoices(
        companyId: String,
        uid: String,
        isCeo: Boolean
    ): Flow<List<CloudInvoice>> = callbackFlow {
        val path = "companies/$companyId/invoices"
        val query: Query = invoicesCol(companyId)
        val registration = query.addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
            if (error != null) {
                handleFirestoreError(error, OperationType.LIST, path)
                trySend(emptyList())
                return@addSnapshotListener
            }
            _hasPendingWrites.value = snapshot?.metadata?.hasPendingWrites() == true
            val list = snapshot?.documents.orEmpty().mapNotNull { doc ->
                doc.toObject(CloudInvoice::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }.sortedWith(
                compareByDescending<CloudInvoice> { it.date }
                    .thenByDescending { it.createdAt?.seconds ?: 0L }
                    .thenByDescending { it.invoiceNo }
            )
            trySend(list)
        }
        awaitClose { registration.remove() }
    }

    fun observeInvoiceCosts(
        companyId: String,
        ceoUid: String
    ): Flow<Map<String, CloudInvoiceCost>> = callbackFlow {
        val path = "companies/$companyId/invoice_costs"
        val registration = invoiceCostsCol(companyId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    trySend(emptyMap())
                    return@addSnapshotListener
                }
                val map = buildMap {
                    snapshot?.documents.orEmpty().forEach { doc ->
                        val item = doc.toObject(
                            CloudInvoiceCost::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                        if (item != null) put(doc.id, item)
                    }
                }
                trySend(map)
            }
        awaitClose { registration.remove() }
    }

    // ---------- Licensing & Founder Console ----------

    fun observeLicenseRecord(companyId: String): Flow<LicenseRecord?> = callbackFlow {
        val path = "license_registry/$companyId"
        val registration = licenseRegistryCol().document(companyId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.GET, path)
                    trySend(null)
                    return@addSnapshotListener
                }
                val doc = snapshot?.toObject(
                    CloudLicenseRecord::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )?.toModel()
                trySend(doc)
            }
        awaitClose { registration.remove() }
    }

    private fun parseLicenseDocument(doc: DocumentSnapshot): LicenseRecord? {
        if (!doc.exists()) return null
        val mapped = runCatching {
            doc.toObject(
                CloudLicenseRecord::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )?.toModel()
        }.getOrNull()
        if (mapped != null) return mapped

        // Safe manual fallback so a single malformed field type never hides the entire list
        return runCatching {
            fun anyToMillis(raw: Any?): Long = when (raw) {
                is Timestamp -> raw.toDate().time
                is Date -> raw.time
                is Number -> raw.toLong()
                else -> 0L
            }
            fun anyToDouble(raw: Any?): Double = when (raw) {
                is Number -> raw.toDouble()
                is String -> raw.toDoubleOrNull() ?: 0.0
                else -> 0.0
            }
            val data = doc.data ?: return@runCatching null
            LicenseRecord(
                companyId = (data["companyId"] as? String)?.takeIf { it.isNotBlank() } ?: doc.id,
                companyName = (data["companyName"] as? String).orEmpty(),
                ownerUid = (data["ownerUid"] as? String).orEmpty(),
                ownerEmail = (data["ownerEmail"] as? String).orEmpty(),
                ownerName = (data["ownerName"] as? String).orEmpty(),
                status = (data["status"] as? String)?.takeIf { it.isNotBlank() } ?: LicenseStatus.TRIAL,
                planType = (data["planType"] as? String)?.takeIf { it.isNotBlank() } ?: LicensePlans.TRIAL,
                trialEndsAtMillis = anyToMillis(data["trialEndsAt"]),
                activatedAtMillis = anyToMillis(data["activatedAt"]),
                bankakRef = (data["bankakRef"] as? String).orEmpty(),
                amountPaidSdg = anyToDouble(data["amountPaidSdg"]),
                amountPaidUsd = anyToDouble(data["amountPaidUsd"]),
                notes = (data["notes"] as? String).orEmpty()
            )
        }.getOrNull()
    }

    private fun sortLicenses(list: List<LicenseRecord>): List<LicenseRecord> =
        list.sortedWith(
            compareBy<LicenseRecord> {
                when {
                    it.isExpiredOrLocked() -> 0
                    it.status == LicenseStatus.TRIAL -> 1
                    else -> 2
                }
            }.thenBy { it.remainingDays() }
        )

    fun observeAllLicenses(): Flow<Result<List<LicenseRecord>>> = callbackFlow {
        val path = "license_registry"
        val registration = licenseRegistryCol()
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }
                val list = sortLicenses(
                    snapshot?.documents.orEmpty().mapNotNull { doc -> parseLicenseDocument(doc) }
                )
                trySend(Result.success(list))
            }
        awaitClose { registration.remove() }
    }

    suspend fun fetchAllLicensesFromServer(): Result<List<LicenseRecord>> = runCatching {
        val snapshot = licenseRegistryCol().get(Source.SERVER).await()
        sortLicenses(snapshot.documents.mapNotNull { doc -> parseLicenseDocument(doc) })
    }.onFailure {
        if (it is CancellationException) throw it
        handleFirestoreError(it, OperationType.LIST, "license_registry")
    }

    fun observePlatformSalesConfig(): Flow<PlatformSalesConfig> = callbackFlow {
        val path = "platform_config/sales"
        val registration = platformConfigDoc()
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.GET, path)
                    trySend(PlatformSalesConfig())
                    return@addSnapshotListener
                }
                val cfg = snapshot?.toObject(CloudPlatformSalesConfig::class.java)?.toModel()
                    ?: PlatformSalesConfig()
                trySend(cfg)
            }
        awaitClose { registration.remove() }
    }

    suspend fun savePlatformSalesConfig(config: PlatformSalesConfig): Result<Unit> = runCatching {
        platformConfigDoc().set(
            mapOf(
                "founderWhatsapp" to config.founderWhatsapp.trim().take(32),
                "bankakAccountInfo" to config.bankakAccountInfo.trim().take(300),
                "pricingNote" to config.pricingNote.trim().take(200),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure {
        if (it is CancellationException) throw it
        handleFirestoreError(it, OperationType.WRITE, "platform_config/sales")
    }

    suspend fun activateLicenseLifetime(
        companyId: String,
        planType: String,
        bankakRef: String,
        amountPaidSdg: Double,
        amountPaidUsd: Double,
        notes: String
    ): Result<Unit> = runCatching {
        val validPlan = if (planType in LicensePlans.paidPlans) planType else LicensePlans.STANDARD_LIFETIME
        licenseRegistryCol().document(companyId).update(
            mapOf(
                "status" to LicenseStatus.ACTIVE,
                "planType" to validPlan,
                "activatedAt" to FieldValue.serverTimestamp(),
                "bankakRef" to bankakRef.trim().take(80),
                "amountPaidSdg" to amountPaidSdg.coerceAtLeast(0.0),
                "amountPaidUsd" to amountPaidUsd.coerceAtLeast(0.0),
                "notes" to notes.trim().take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure {
        if (it is CancellationException) throw it
        handleFirestoreError(it, OperationType.UPDATE, "license_registry/$companyId")
    }

    suspend fun extendLicenseTrial(
        companyId: String,
        currentEndsAtMillis: Long,
        extraDays: Long
    ): Result<Unit> = runCatching {
        val base = maxOf(System.currentTimeMillis(), currentEndsAtMillis)
        val nextDate = Date(base + extraDays * 86_400_000L)
        licenseRegistryCol().document(companyId).update(
            mapOf(
                "status" to LicenseStatus.TRIAL,
                "planType" to LicensePlans.TRIAL,
                "trialEndsAt" to Timestamp(nextDate),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure {
        if (it is CancellationException) throw it
        handleFirestoreError(it, OperationType.UPDATE, "license_registry/$companyId")
    }

    suspend fun setLicenseLocked(
        companyId: String,
        locked: Boolean,
        currentPlan: String
    ): Result<Unit> = runCatching {
        val nextStatus = when {
            locked -> LicenseStatus.LOCKED
            currentPlan in LicensePlans.paidPlans -> LicenseStatus.ACTIVE
            else -> LicenseStatus.TRIAL
        }
        licenseRegistryCol().document(companyId).update(
            mapOf(
                "status" to nextStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure {
        if (it is CancellationException) throw it
        handleFirestoreError(it, OperationType.UPDATE, "license_registry/$companyId")
    }

    suspend fun fetchCompanyMembersForFounder(companyId: String): Result<List<CompanyMember>> = runCatching {
        val snap = membersCol(companyId).get().await()
        snap.documents.mapNotNull { doc ->
            doc.toObject(CompanyMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?.copy(docId = doc.id)
        }.sortedWith(
            compareByDescending<CompanyMember> { it.isCeo }
                .thenByDescending { it.isActive }
                .thenBy { it.displayName.lowercase() }
        )
    }.onFailure {
        if (it is CancellationException) throw it
        handleFirestoreError(it, OperationType.LIST, "companies/$companyId/members")
    }

    suspend fun fetchAllCompanyTeamsForFounder(companyIds: List<String>): Map<String, List<CompanyMember>> =
        coroutineScope {
            companyIds.distinct().map { id ->
                async {
                    val result = fetchCompanyMembersForFounder(id)
                    id to (result.getOrNull() ?: emptyList())
                }
            }.awaitAll().toMap()
        }

    suspend fun deleteCompanyAsFounder(
        companyId: String,
        ownerUid: String
    ): Result<Unit> = runCatching {
        // 1. Collect all member UIDs & active invite codes before deleting
        val membersSnap = runCatching { membersCol(companyId).get().await() }
            .onFailure { if (it is CancellationException) throw it }
            .getOrNull()
        val memberUids = linkedSetOf<String>()
        val inviteCodes = linkedSetOf<String>()
        membersSnap?.documents.orEmpty().forEach { doc ->
            val uid = doc.id.ifBlank { doc.getString("uid").orEmpty() }.trim()
            if (uid.isNotEmpty()) memberUids.add(uid)
            val code = doc.getString("inviteCode").orEmpty().trim().uppercase()
            if (code.matches(Regex("^[A-Z0-9]{6}$"))) inviteCodes.add(code)
        }
        val cleanOwnerUid = ownerUid.trim()
        if (cleanOwnerUid.isNotEmpty()) {
            memberUids.add(cleanOwnerUid)
        }

        // 2. Check owner_accounts so deleting a secondary branch never removes primary owner lock
        var shouldDeleteOwnerAccount = false
        if (cleanOwnerUid.isNotEmpty()) {
            val ownerSnap = runCatching { ownerAccountDoc(cleanOwnerUid).get().await() }
                .onFailure { if (it is CancellationException) throw it }
                .getOrNull()
            val primaryCompanyId = ownerSnap?.getString("primaryCompanyId").orEmpty()
            if (ownerSnap != null && ownerSnap.exists() && primaryCompanyId == companyId) {
                shouldDeleteOwnerAccount = true
            }
        }

        // 3. Build delete operations (chunked cleanly below Firestore's 500-write batch limit)
        val refsToDelete = buildList {
            memberUids.forEach { uid ->
                add(membersCol(companyId).document(uid))
                add(membershipsCol(uid).document(companyId))
            }
            inviteCodes.forEach { code ->
                add(inviteCodesCol().document(code))
            }
            add(companyDoc(companyId))
            add(licenseRegistryCol().document(companyId))
            if (shouldDeleteOwnerAccount && cleanOwnerUid.isNotEmpty()) {
                add(ownerAccountDoc(cleanOwnerUid))
            }
        }

        refsToDelete.chunked(400).forEach { chunk ->
            val batch = firestore.batch()
            chunk.forEach { ref -> batch.delete(ref) }
            batch.commit().await()
        }
        Unit
    }.onFailure {
        if (it is CancellationException) throw it
        handleFirestoreError(it, OperationType.DELETE, "companies/$companyId")
    }

    suspend fun ensureLicenseExistsForCompany(
        companyId: String,
        companyName: String,
        ownerUid: String,
        ownerEmail: String,
        ownerName: String
    ) {
        try {
            val snap = licenseRegistryCol().document(companyId).get().await()
            if (!snap.exists()) {
                val trialEnd = Date(System.currentTimeMillis() + TRIAL_DURATION_DAYS * 86_400_000L)
                licenseRegistryCol().document(companyId).set(
                    mapOf(
                        "companyId" to companyId,
                        "companyName" to companyName.trim().ifBlank { "شركة مستلزمات الأسنان" }.take(120),
                        "ownerUid" to ownerUid,
                        "ownerEmail" to ownerEmail.trim().take(180),
                        "ownerName" to ownerName.trim().take(120),
                        "status" to LicenseStatus.TRIAL,
                        "planType" to LicensePlans.TRIAL,
                        "trialEndsAt" to Timestamp(trialEnd),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Non-blocking fallback for offline or co-admin accounts
        }
    }

    suspend fun ensureOwnerAccountRecord(
        uid: String,
        email: String,
        primaryCompanyId: String
    ) {
        if (uid.isBlank() || primaryCompanyId.isBlank()) return
        try {
            val snap = ownerAccountDoc(uid).get().await()
            if (!snap.exists()) {
                ownerAccountDoc(uid).set(
                    mapOf(
                        "ownerUid" to uid,
                        "ownerEmail" to email.trim().lowercase(Locale.US).take(180),
                        "primaryCompanyId" to primaryCompanyId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Non-blocking fallback for offline or co-admin accounts
        }
    }

    suspend fun canUserCreateAnotherCompany(
        uid: String,
        isPlatformFounder: Boolean,
        knownOwnedCompanyIds: List<String> = emptyList()
    ): Boolean {
        if (isPlatformFounder) return true
        return try {
            val ownerSnap = ownerAccountDoc(uid).get().await()
            val primaryCompanyId = if (ownerSnap.exists()) {
                ownerSnap.getString("primaryCompanyId").orEmpty()
            } else ""

            val ownedIds = buildSet {
                if (primaryCompanyId.isNotBlank()) add(primaryCompanyId)
                addAll(knownOwnedCompanyIds.filter { it.isNotBlank() })
                if (isEmpty()) {
                    val memberships = membershipsCol(uid).get().await()
                    memberships.documents.forEach { d ->
                        if (d.getString("ceoUid") == uid) {
                            add(d.getString("companyId").orEmpty().ifBlank { d.id })
                        }
                    }
                }
            }

            // First company ever for this email
            if (ownedIds.isEmpty()) return true

            // Existing owner: unlocked only once primary/owned paid subscription is ACTIVE
            for (cid in ownedIds) {
                val licSnap = runCatching { licenseRegistryCol().document(cid).get().await() }.getOrNull()
                if (licSnap != null && licSnap.exists()) {
                    val status = licSnap.getString("status").orEmpty()
                    val plan = licSnap.getString("planType").orEmpty()
                    if (status == LicenseStatus.ACTIVE && plan in LicensePlans.paidPlans) {
                        return true
                    }
                }
            }
            false
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // If offline and user already owns a company, fail closed client-side
            knownOwnedCompanyIds.isEmpty()
        }
    }

    // ---------- Company Setup & Team Onboarding ----------

    suspend fun createCompanyWithOptionalMigration(
        uid: String,
        displayName: String?,
        email: String?,
        companyName: String,
        localSnapshot: A2DataSnapshot?,
        logoDataUrl: String = "",
        primaryColorHex: String = "",
        accentColorHex: String = "",
        bankakAccountNumber: String = "",
        bankakAccountName: String = "",
        isPlatformFounder: Boolean = false,
        onProgress: (String) -> Unit = {}
    ): Result<UserCompanyMembership> {
        val trimmedName = companyName.trim().take(120)
        if (trimmedName.length < 2) {
            return Result.failure(IllegalArgumentException("أدخل اسم الشركة أو الفرع (حرفين على الأقل)"))
        }
        val memberName = safeDisplayName(displayName, email)
        val companyId = "cmp_${UUID.randomUUID().toString().replace("-", "").take(16)}"

        return try {
            onProgress("جاري التحقق من حد الشركات للحساب...")
            val ownerSnap = ownerAccountDoc(uid).get().await()
            val hasOwnerDoc = ownerSnap.exists()
            val primaryCompanyId = if (hasOwnerDoc) ownerSnap.getString("primaryCompanyId").orEmpty() else ""

            if (!isPlatformFounder) {
                val memberships = membershipsCol(uid).get().await()
                val existingOwnedIds = buildSet {
                    if (primaryCompanyId.isNotBlank()) add(primaryCompanyId)
                    memberships.documents.forEach { d ->
                        if (d.getString("ceoUid") == uid) {
                            add(d.getString("companyId").orEmpty().ifBlank { d.id })
                        }
                    }
                }
                if (existingOwnedIds.isNotEmpty()) {
                    // Backfill owner_accounts lazily for legacy trial accounts
                    if (!hasOwnerDoc) {
                        ensureOwnerAccountRecord(uid, email.orEmpty(), existingOwnedIds.first())
                    }
                    val targetCheckId = primaryCompanyId.ifBlank { existingOwnedIds.first() }
                    val licSnap = licenseRegistryCol().document(targetCheckId).get().await()
                    val status = licSnap.getString("status").orEmpty()
                    val plan = licSnap.getString("planType").orEmpty()
                    val isPaidActive = status == LicenseStatus.ACTIVE && plan in LicensePlans.paidPlans
                    if (!isPaidActive) {
                        return Result.failure(
                            IllegalStateException(
                                "يُسمح بإنشاء شركة واحدة فقط لكل بريد إلكتروني خلال الفترة التجريبية. لإضافة فروع أو شركات أخرى، يرجى تفعيل الاشتراك المدفوع."
                            )
                        )
                    }
                }
            }

            onProgress("جاري إنشاء كود الدعوة للشركة...")
            var inviteCode = generateInviteCode()
            var attempts = 0
            while (attempts < 8) {
                val existing = inviteCodesCol().document(inviteCode).get().await()
                if (!existing.exists()) break
                inviteCode = generateInviteCode()
                attempts++
            }

            val initialRate = (localSnapshot?.exchangeRate?.takeIf { it > 0.0 } ?: DEFAULT_USD_RATE)
                .coerceIn(0.01, 1_000_000.0)
            onProgress("جاري تهيئة مساحة عمل الشركة...")

            val trialEnd = Date(System.currentTimeMillis() + TRIAL_DURATION_DAYS * 86_400_000L)
            val setupBatch = firestore.batch()
            val companyPayload = buildMap<String, Any> {
                put("name", trimmedName)
                put("inviteCode", inviteCode)
                put("exchangeRate", initialRate)
                put("egpExchangeRate", DEFAULT_EGP_RATE)
                put("baseCurrency", CurrencyCodes.USD)
                put("currency", "SDG")
                put("ownerUid", uid)
                if (logoDataUrl.isNotBlank()) put("logoDataUrl", logoDataUrl)
                if (primaryColorHex.isNotBlank()) put("primaryColorHex", primaryColorHex.uppercase(Locale.US))
                if (accentColorHex.isNotBlank()) put("accentColorHex", accentColorHex.uppercase(Locale.US))
                val trimmedBankakNo = bankakAccountNumber.trim().take(60)
                val trimmedBankakName = bankakAccountName.trim().take(120)
                if (trimmedBankakNo.isNotBlank()) put("bankakAccountNumber", trimmedBankakNo)
                if (trimmedBankakName.isNotBlank()) put("bankakAccountName", trimmedBankakName)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            setupBatch.set(companyDoc(companyId), companyPayload)
            setupBatch.set(
                inviteCodesCol().document(inviteCode),
                mapOf(
                    "companyId" to companyId,
                    "companyName" to trimmedName,
                    "ownerUid" to uid,
                    "isActive" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            setupBatch.set(
                membersCol(companyId).document(uid),
                mapOf(
                    "uid" to uid,
                    "displayName" to memberName,
                    "email" to email.orEmpty().take(180),
                    "role" to CompanyRole.ADMIN,
                    "isActive" to true,
                    "inviteCode" to inviteCode,
                    "joinedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            setupBatch.set(
                membershipsCol(uid).document(companyId),
                mapOf(
                    "companyId" to companyId,
                    "companyName" to trimmedName,
                    "role" to CompanyRole.ADMIN,
                    "inviteCode" to inviteCode,
                    "ceoUid" to uid,
                    "isActive" to true,
                    "joinedAt" to FieldValue.serverTimestamp()
                )
            )
            setupBatch.set(
                licenseRegistryCol().document(companyId),
                mapOf(
                    "companyId" to companyId,
                    "companyName" to trimmedName,
                    "ownerUid" to uid,
                    "ownerEmail" to email.orEmpty().take(180),
                    "ownerName" to memberName,
                    "status" to LicenseStatus.TRIAL,
                    "planType" to LicensePlans.TRIAL,
                    "trialEndsAt" to Timestamp(trialEnd),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (!hasOwnerDoc) {
                setupBatch.set(
                    ownerAccountDoc(uid),
                    mapOf(
                        "ownerUid" to uid,
                        "ownerEmail" to email.orEmpty().trim().lowercase(Locale.US).take(180),
                        "primaryCompanyId" to companyId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            setupBatch.commit().await()

            if (localSnapshot != null) {
                uploadSnapshotInBatches(
                    companyId = companyId,
                    ceoUid = uid,
                    ceoName = memberName,
                    snapshot = localSnapshot,
                    onProgress = onProgress
                )
            }

            Result.success(
                UserCompanyMembership(
                    docId = companyId,
                    companyId = companyId,
                    companyName = trimmedName,
                    role = CompanyRole.ADMIN,
                    inviteCode = inviteCode,
                    ceoUid = uid,
                    isActive = true
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "companies/$companyId")
            Result.failure(e)
        }
    }

    private suspend fun uploadSnapshotInBatches(
        companyId: String,
        ceoUid: String,
        ceoName: String,
        snapshot: A2DataSnapshot,
        onProgress: (String) -> Unit
    ) {
        val ops = mutableListOf<(com.google.firebase.firestore.WriteBatch) -> Unit>()
        val safeRate = snapshot.exchangeRate.takeIf { it > 0.0 } ?: DEFAULT_USD_RATE

        snapshot.products.forEach { prod ->
            val code = safeId(prod.code, "P")
            val sellUsd = prod.effectiveSellUsd(safeRate).coerceAtLeast(0.0)
            val costUsd = prod.effectiveCostUsd.coerceAtLeast(0.0)
            val prodMap = mapOf(
                "code" to code,
                "name" to prod.name.trim().ifBlank { code }.take(160),
                "category" to prod.category.trim().ifBlank { "عام" }.take(80),
                "manualQty" to prod.manualQty.coerceAtLeast(0),
                "soldQty" to prod.soldQty.coerceAtLeast(0),
                "reorderLevel" to prod.reorderLevel.coerceAtLeast(0),
                "sellSdg" to prod.sellSdg.coerceAtLeast(0.0),
                "sellUsd" to sellUsd,
                "ceoUid" to ceoUid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val costMap = mapOf(
                "code" to code,
                "costEgp" to costUsd,
                "costUsd" to costUsd,
                "ceoUid" to ceoUid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ops.add { batch -> batch.set(productsCol(companyId).document(code), prodMap) }
            ops.add { batch -> batch.set(productCostsCol(companyId).document(code), costMap) }
        }

        snapshot.customers.distinct().forEach { name ->
            val trimmed = name.trim().take(160)
            if (trimmed.isNotEmpty()) {
                val custId = safeId(trimmed, "cust")
                val custMap = mapOf(
                    "name" to trimmed,
                    "createdByUid" to ceoUid,
                    "ceoUid" to ceoUid,
                    "isDeleted" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ops.add { batch -> batch.set(customersCol(companyId).document(custId), custMap) }
            }
        }

        snapshot.invoices.forEach { inv ->
            if (inv.lines.isEmpty()) return@forEach
            val invId = safeId("mig_${inv.invoiceNo}", "inv")
            val invRate = inv.exchangeRateSnapshot.coerceAtLeast(0.01)
            val cloudLines = inv.lines.take(200).map { line ->
                mapOf(
                    "code" to safeId(line.code, "P"),
                    "name" to line.name.trim().ifBlank { line.code }.take(160),
                    "qty" to line.qty.coerceAtLeast(1),
                    "unitSellSdg" to line.unitSellSdg.coerceAtLeast(0.0)
                )
            }
            val invMap = mapOf(
                "invoiceNo" to inv.invoiceNo.trim().take(40),
                "date" to inv.date.trim().ifBlank { todayString() }.take(20),
                "customerName" to inv.customerName.trim().ifBlank { "عميل عام" }.take(160),
                "paymentStatus" to inv.paymentStatus.trim().ifBlank { PaymentMethods.CASH }.take(40),
                "discountSdg" to inv.discountSdg.coerceAtLeast(0.0),
                "exchangeRateSnapshot" to invRate,
                "invoiceType" to if (inv.isProforma) InvoiceTypes.PROFORMA else InvoiceTypes.FINAL,
                "lines" to cloudLines,
                "subtotalSdg" to inv.subtotalSdg.coerceAtLeast(0.0),
                "netTotalSdg" to inv.netTotalSdg.coerceAtLeast(0.0),
                "subtotalUsd" to (inv.subtotalSdg / invRate).coerceAtLeast(0.0),
                "discountUsd" to (inv.discountSdg / invRate).coerceAtLeast(0.0),
                "netTotalUsd" to (inv.netTotalSdg / invRate).coerceAtLeast(0.0),
                "companyId" to companyId,
                "ceoUid" to ceoUid,
                "createdByUid" to ceoUid,
                "createdByName" to ceoName,
                "isDeleted" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val costMap = mapOf(
                "totalCostSdg" to inv.totalCostSdg.coerceAtLeast(0.0),
                "netProfitSdg" to inv.netProfitSdg,
                "ceoUid" to ceoUid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ops.add { batch -> batch.set(invoicesCol(companyId).document(invId), invMap) }
            ops.add { batch -> batch.set(invoiceCostsCol(companyId).document(invId), costMap) }
        }

        val chunkSize = 350
        val totalChunks = (ops.size + chunkSize - 1) / chunkSize
        ops.chunked(chunkSize).forEachIndexed { index, chunk ->
            onProgress("جاري رفع البيانات (${index + 1}/$totalChunks)...")
            val batch = firestore.batch()
            chunk.forEach { op -> op(batch) }
            batch.commit().await()
        }
    }

    suspend fun joinCompanyByInviteCode(
        uid: String,
        displayName: String?,
        email: String?,
        rawCode: String
    ): Result<UserCompanyMembership> {
        val code = rawCode.trim().uppercase(Locale.US)
        if (!Regex("^[A-Z0-9]{6}$").matches(code)) {
            return Result.failure(IllegalArgumentException("أدخل كود الشركة المكون من 6 أحرف أو أرقام"))
        }
        return try {
            val inviteSnap = inviteCodesCol().document(code).get().await()
            if (!inviteSnap.exists()) {
                return Result.failure(IllegalStateException("invite_not_found"))
            }
            val invite = inviteSnap.toObject(
                InviteCodeDoc::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return Result.failure(IllegalStateException("invite_not_found"))

            if (!invite.isActive) {
                return Result.failure(IllegalStateException("invite_inactive"))
            }

            val existingMember = membersCol(invite.companyId).document(uid).get().await()
            if (existingMember.exists()) {
                val member = existingMember.toObject(CompanyMember::class.java)
                if (member != null && !member.isActive) {
                    return Result.failure(IllegalStateException("account_deactivated"))
                }
                val existingRole = member?.role ?: CompanyRole.SALESMAN
                return Result.success(
                    UserCompanyMembership(
                        docId = invite.companyId,
                        companyId = invite.companyId,
                        companyName = invite.companyName,
                        role = existingRole,
                        inviteCode = code,
                        ceoUid = invite.ownerUid,
                        isActive = true
                    )
                )
            }

            val memberName = safeDisplayName(displayName, email)
            val batch = firestore.batch()
            batch.set(
                membersCol(invite.companyId).document(uid),
                mapOf(
                    "uid" to uid,
                    "displayName" to memberName,
                    "email" to email.orEmpty().take(180),
                    "role" to CompanyRole.ADMIN,
                    "isActive" to true,
                    "inviteCode" to code,
                    "joinedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                membershipsCol(uid).document(invite.companyId),
                mapOf(
                    "companyId" to invite.companyId,
                    "companyName" to invite.companyName,
                    "role" to CompanyRole.ADMIN,
                    "inviteCode" to code,
                    "ceoUid" to invite.ownerUid,
                    "isActive" to true,
                    "joinedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()

            Result.success(
                UserCompanyMembership(
                    docId = invite.companyId,
                    companyId = invite.companyId,
                    companyName = invite.companyName,
                    role = CompanyRole.ADMIN,
                    inviteCode = code,
                    ceoUid = invite.ownerUid,
                    isActive = true
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "invite_codes/$code")
            Result.failure(e)
        }
    }

    // ---------- Management Mutations ----------

    suspend fun updateExchangeRate(companyId: String, newRate: Double): Result<Unit> = runCatching {
        companyDoc(companyId)
            .update(
                mapOf(
                    "exchangeRate" to newRate,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        Unit
    }.onFailure {
        if (it is CancellationException) throw it
        handleFirestoreError(it, OperationType.UPDATE, "companies/$companyId")
    }

    suspend fun updateEgpExchangeRate(companyId: String, newRate: Double): Result<Unit> = runCatching {
        companyDoc(companyId)
            .update(
                mapOf(
                    "egpExchangeRate" to newRate,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        Unit
    }.onFailure {
        if (it is CancellationException) throw it
        handleFirestoreError(it, OperationType.UPDATE, "companies/$companyId")
    }

    suspend fun updateBaseCurrency(companyId: String, baseCurrency: String): Result<Unit> = runCatching {
        val normalized = CurrencyCodes.normalizeForeign(baseCurrency)
        companyDoc(companyId)
            .update(
                mapOf(
                    "baseCurrency" to normalized,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        Unit
    }.onFailure {
        if (it is CancellationException) throw it
        handleFirestoreError(it, OperationType.UPDATE, "companies/$companyId")
    }

    suspend fun updateExpiryAlertDays(companyId: String, days: Int): Result<Unit> = runCatching {
        val safeDays = days.coerceIn(1, 365)
        companyDoc(companyId)
            .update(
                mapOf(
                    "expiryAlertDays" to safeDays,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        Unit
    }.onFailure {
        if (it is CancellationException) throw it
        handleFirestoreError(it, OperationType.UPDATE, "companies/$companyId")
    }

    suspend fun updateCompanyBranding(
        companyId: String,
        inviteCode: String,
        updatedByUid: String,
        companyName: String,
        logoDataUrl: String,
        primaryColorHex: String,
        accentColorHex: String,
        bankakAccountNumber: String = "",
        bankakAccountName: String = ""
    ): Result<Unit> {
        val trimmedName = companyName.trim().take(120)
        if (trimmedName.length < 2) {
            return Result.failure(IllegalArgumentException("أدخل اسم الشركة (حرفين على الأقل)"))
        }
        return try {
            val batch = firestore.batch()
            batch.update(
                companyDoc(companyId),
                mapOf(
                    "name" to trimmedName,
                    "logoDataUrl" to logoDataUrl,
                    "primaryColorHex" to primaryColorHex.uppercase(Locale.US),
                    "accentColorHex" to accentColorHex.uppercase(Locale.US),
                    "bankakAccountNumber" to bankakAccountNumber.trim().take(60),
                    "bankakAccountName" to bankakAccountName.trim().take(120),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (inviteCode.length == 6) {
                batch.update(
                    inviteCodesCol().document(inviteCode),
                    mapOf(
                        "companyName" to trimmedName,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            if (updatedByUid.isNotBlank()) {
                batch.update(
                    membershipsCol(updatedByUid).document(companyId),
                    mapOf("companyName" to trimmedName)
                )
            }
            batch.commit().await()
            // Best-effort sync company name to isolated license registry
            runCatching {
                licenseRegistryCol().document(companyId).update(
                    mapOf(
                        "companyName" to trimmedName,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "companies/$companyId")
            Result.failure(e)
        }
    }

    suspend fun setInviteCodeActive(inviteCode: String, isActive: Boolean): Result<Unit> = runCatching {
        inviteCodesCol().document(inviteCode)
            .update(
                mapOf(
                    "isActive" to isActive,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        Unit
    }.onFailure {
        if (it is CancellationException) throw it
        handleFirestoreError(it, OperationType.UPDATE, "invite_codes/$inviteCode")
    }

    suspend fun setMemberActive(
        companyId: String,
        memberUid: String,
        isActive: Boolean
    ): Result<Unit> = runCatching {
        val batch = firestore.batch()
        batch.update(
            membersCol(companyId).document(memberUid),
            mapOf(
                "isActive" to isActive,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.update(
            membershipsCol(memberUid).document(companyId),
            mapOf("isActive" to isActive)
        )
        batch.commit().await()
        Unit
    }.onFailure {
        if (it is CancellationException) throw it
        handleFirestoreError(it, OperationType.UPDATE, "companies/$companyId/members/$memberUid")
    }

    suspend fun saveProduct(
        companyId: String,
        ceoUid: String,
        existingSoldQty: Int?,
        code: String,
        name: String,
        category: String,
        manualQty: Int,
        reorderLevel: Int,
        costUsd: Double,
        sellUsd: Double,
        liveRate: Double,
        costCurrency: String = CurrencyCodes.USD,
        costAmount: Double = costUsd,
        sellSdgOverride: Double? = null,
        expiryDate: String = ""
    ): Result<Unit> = runCatching {
        val docId = safeId(code, "P")
        val normCostCurrency = CurrencyCodes.normalizeForeign(costCurrency)
        val normExpiry = ExpiryDateUtils.normalize(expiryDate)
        val safeSellSdg = (sellSdgOverride ?: (sellUsd * liveRate.coerceAtLeast(0.01))).coerceAtLeast(0.0)
        val safeSellUsd = if (sellUsd > 0.0) sellUsd else if (liveRate > 0.0) safeSellSdg / liveRate else 0.0
        val safeCostUsd = costUsd.coerceAtLeast(0.0)
        val safeCostAmount = costAmount.coerceAtLeast(0.0)
        val batch = firestore.batch()
        if (existingSoldQty == null) {
            batch.set(
                productsCol(companyId).document(docId),
                mapOf(
                    "code" to docId,
                    "name" to name.trim().take(160),
                    "category" to category.trim().ifBlank { "عام" }.take(80),
                    "manualQty" to manualQty.coerceAtLeast(0),
                    "soldQty" to 0,
                    "reorderLevel" to reorderLevel.coerceAtLeast(0),
                    "sellSdg" to safeSellSdg,
                    "sellUsd" to safeSellUsd,
                    "expiryDate" to normExpiry,
                    "ceoUid" to ceoUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                productCostsCol(companyId).document(docId),
                mapOf(
                    "code" to docId,
                    "costEgp" to safeCostUsd,
                    "costUsd" to safeCostUsd,
                    "costCurrency" to normCostCurrency,
                    "costAmount" to safeCostAmount,
                    "ceoUid" to ceoUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        } else {
            batch.update(
                productsCol(companyId).document(docId),
                mapOf(
                    "name" to name.trim().take(160),
                    "category" to category.trim().ifBlank { "عام" }.take(80),
                    "manualQty" to manualQty.coerceAtLeast(0),
                    "reorderLevel" to reorderLevel.coerceAtLeast(0),
                    "sellSdg" to safeSellSdg,
                    "sellUsd" to safeSellUsd,
                    "expiryDate" to normExpiry,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                productCostsCol(companyId).document(docId),
                mapOf(
                    "code" to docId,
                    "costEgp" to safeCostUsd,
                    "costUsd" to safeCostUsd,
                    "costCurrency" to normCostCurrency,
                    "costAmount" to safeCostAmount,
                    "ceoUid" to ceoUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.commit().await()
        Unit
    }.onFailure {
        if (it is CancellationException) throw it
        handleFirestoreError(it, OperationType.WRITE, "companies/$companyId/products/$code")
    }

    suspend fun batchUpdateProductCosts(
        companyId: String,
        ceoUid: String,
        updates: List<com.example.ui.components.ShippingCostUpdate>
    ): Result<Int> = runCatching {
        if (updates.isEmpty()) return@runCatching 0
        val chunks = updates.chunked(400)
        for (chunk in chunks) {
            val batch = firestore.batch()
            for (u in chunk) {
                val docId = safeId(u.code, "P")
                val normCostCurrency = CurrencyCodes.normalizeForeign(u.costCurrency)
                val safeCostUsd = u.costUsd.coerceAtLeast(0.0)
                val safeCostAmount = u.costAmount.coerceAtLeast(0.0)
                batch.set(
                    productCostsCol(companyId).document(docId),
                    mapOf(
                        "code" to docId,
                        "costEgp" to safeCostUsd,
                        "costUsd" to safeCostUsd,
                        "costCurrency" to normCostCurrency,
                        "costAmount" to safeCostAmount,
                        "ceoUid" to ceoUid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
        }
        updates.size
    }.onFailure {
        if (it is CancellationException) throw it
        handleFirestoreError(it, OperationType.WRITE, "companies/$companyId/product_costs")
    }

    suspend fun deleteProduct(
        companyId: String,
        code: String
    ): Result<Unit> = runCatching {
        val docId = safeId(code, "P")
        val batch = firestore.batch()
        batch.delete(productsCol(companyId).document(docId))
        batch.delete(productCostsCol(companyId).document(docId))
        batch.commit().await()
        Unit
    }.onFailure {
        if (it is CancellationException) throw it
        handleFirestoreError(it, OperationType.DELETE, "companies/$companyId/products/$code")
    }

    // ---------- Customers & USD Debt Ledger ----------

    suspend fun addCustomer(
        companyId: String,
        ceoUid: String,
        uid: String,
        name: String,
        phone: String = "",
        notes: String = ""
    ): Result<Unit> = runCatching {
        val trimmed = name.trim().take(160)
        val custId = safeId(trimmed, "cust")
        val payload = buildMap<String, Any> {
            put("name", trimmed)
            if (phone.isNotBlank()) put("phone", phone.trim().take(40))
            if (notes.isNotBlank()) put("notes", notes.trim().take(300))
            put("createdByUid", uid)
            put("ceoUid", ceoUid)
            put("isDeleted", false)
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
        }
        customersCol(companyId).document(custId).set(payload).await()
        Unit
    }.onFailure {
        if (it is CancellationException) throw it
        handleFirestoreError(it, OperationType.CREATE, "companies/$companyId/customers")
    }

    suspend fun updateCustomerPhone(
        companyId: String,
        ceoUid: String,
        uid: String,
        customerName: String,
        existingDocId: String?,
        phone: String,
        notes: String = ""
    ): Result<Unit> = runCatching {
        val cleanPhone = phone.trim().take(40)
        val cleanNotes = notes.trim().take(300)
        if (!existingDocId.isNullOrBlank()) {
            customersCol(companyId).document(existingDocId).update(
                mapOf(
                    "phone" to cleanPhone,
                    "notes" to cleanNotes,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            val custId = safeId(customerName, "cust")
            customersCol(companyId).document(custId).set(
                mapOf(
                    "name" to customerName.trim().take(160),
                    "phone" to cleanPhone,
                    "notes" to cleanNotes,
                    "createdByUid" to uid,
                    "ceoUid" to ceoUid,
                    "isDeleted" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        Unit
    }.onFailure {
        if (it is CancellationException) throw it
        handleFirestoreError(it, OperationType.UPDATE, "companies/$companyId/customers")
    }

    suspend fun addCustomerPayment(
        companyId: String,
        ceoUid: String,
        createdByUid: String,
        createdByName: String,
        customerName: String,
        invoiceNo: String = "",
        amountUsd: Double,
        amountSdg: Double,
        paymentCurrency: String,
        exchangeRateUsed: Double,
        method: String,
        bankakRef: String,
        note: String
    ): Result<Unit> = runCatching {
        val paymentId = "pay_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val payload = buildMap<String, Any> {
            put("customerName", customerName.trim().take(160))
            if (invoiceNo.isNotBlank()) put("invoiceNo", invoiceNo.trim().take(40))
            put("amountUsd", amountUsd.coerceAtLeast(0.01))
            put("amountSdg", amountSdg.coerceAtLeast(0.0))
            put("paymentCurrency", if (paymentCurrency == "USD") "USD" else "SDG")
            put("exchangeRateUsed", exchangeRateUsed.coerceAtLeast(0.01))
            put("method", method.trim().ifBlank { PaymentMethods.BANKAK }.take(40))
            if (bankakRef.isNotBlank()) put("bankakRef", bankakRef.trim().take(80))
            put("date", todayString())
            if (note.isNotBlank()) put("note", note.trim().take(300))
            put("ceoUid", ceoUid)
            put("createdByUid", createdByUid)
            put("createdByName", safeDisplayName(createdByName, null))
            put("createdAt", FieldValue.serverTimestamp())
        }
        customerPaymentsCol(companyId).document(paymentId).set(payload).await()
        Unit
    }.onFailure {
        if (it is CancellationException) throw it
        handleFirestoreError(it, OperationType.CREATE, "companies/$companyId/customer_payments")
    }

    suspend fun deleteCustomerPayment(companyId: String, paymentDocId: String): Result<Unit> = runCatching {
        customerPaymentsCol(companyId).document(paymentDocId).delete().await()
        Unit
    }.onFailure {
        if (it is CancellationException) throw it
        handleFirestoreError(it, OperationType.DELETE, "companies/$companyId/customer_payments/$paymentDocId")
    }

    // ---------- Invoices ----------

    suspend fun createInvoice(
        companyId: String,
        ceoUid: String,
        createdByUid: String,
        createdByName: String,
        invoiceNo: String,
        customerName: String,
        customerPhone: String = "",
        paymentStatus: String,
        discountUsd: Double,
        exchangeRate: Double,
        cart: List<CartItem>,
        invoiceType: String,
        paidAmountUsd: Double = 0.0,
        paidAmountSdg: Double = 0.0,
        bankakRef: String = "",
        isOnline: Boolean = true,
        invoiceCurrency: String = CurrencyCodes.SDG,
        referenceCurrency: String = CurrencyCodes.USD,
        egpRate: Double = DEFAULT_EGP_RATE
    ): Result<String> {
        val invoiceId = "inv_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val isProforma = invoiceType == InvoiceTypes.PROFORMA
        val safeRate = exchangeRate.coerceAtLeast(0.01)
        val safeEgpRate = egpRate.coerceAtLeast(0.01)
        val normRefCurrency = CurrencyCodes.normalizeForeign(referenceCurrency)
        val normInvCurrency = CurrencyCodes.normalizeAny(invoiceCurrency)
        val refRate = CurrencyCodes.rateFor(normRefCurrency, safeRate, safeEgpRate)
        val safeName = safeDisplayName(createdByName, null)
        val subtotalSdg = cart.sumOf { it.product.sellInSdg(safeRate) * it.qty }
        val safeDiscountUsd = discountUsd.coerceAtLeast(0.0)
        val discountSdg = safeDiscountUsd * safeRate
        val netTotalSdg = (subtotalSdg - discountSdg).coerceAtLeast(0.0)
        val subtotalUsd = subtotalSdg / safeRate
        val netTotalUsd = netTotalSdg / safeRate
        val subtotalRef = subtotalSdg / refRate
        val discountRef = discountSdg / refRate
        val netTotalRef = netTotalSdg / refRate
        val paidAmountRef = if (paidAmountSdg > 0.0) paidAmountSdg / refRate else 0.0
        val totalCostSdg = cart.sumOf { it.product.costInSdg(safeRate, safeEgpRate) * it.qty }
        val cloudLines = cart.map { item ->
            val uSdg = item.product.sellInSdg(safeRate)
            buildMap<String, Any> {
                put("code", safeId(item.product.code, "P"))
                put("name", item.product.name.trim().take(160))
                put("qty", item.qty)
                put("unitSellSdg", uSdg)
                put("unitSellUsd", if (safeRate > 0.0) uSdg / safeRate else 0.0)
            }
        }
        val invoiceData = buildMap<String, Any> {
            put("invoiceNo", invoiceNo.take(40))
            put("date", todayString())
            put("customerName", customerName.trim().take(160))
            if (customerPhone.isNotBlank()) put("customerPhone", customerPhone.trim().take(40))
            put("paymentStatus", paymentStatus.take(40))
            put("discountSdg", discountSdg)
            put("exchangeRateSnapshot", safeRate)
            put("invoiceCurrency", normInvCurrency)
            put("referenceCurrency", normRefCurrency)
            put("referenceRateSnapshot", refRate)
            put("subtotalRef", subtotalRef)
            put("discountRef", discountRef)
            put("netTotalRef", netTotalRef)
            if (paidAmountRef > 0.0) put("paidAmountRef", paidAmountRef)
            put("invoiceType", if (isProforma) InvoiceTypes.PROFORMA else InvoiceTypes.FINAL)
            put("lines", cloudLines)
            put("subtotalSdg", subtotalSdg)
            put("netTotalSdg", netTotalSdg)
            put("subtotalUsd", subtotalUsd)
            put("discountUsd", safeDiscountUsd)
            put("netTotalUsd", netTotalUsd)
            if (paidAmountUsd > 0.0) put("paidAmountUsd", paidAmountUsd.coerceAtLeast(0.0))
            if (paidAmountSdg > 0.0) put("paidAmountSdg", paidAmountSdg.coerceAtLeast(0.0))
            if (bankakRef.isNotBlank()) put("bankakRef", bankakRef.trim().take(80))
            put("companyId", companyId)
            put("ceoUid", ceoUid)
            put("createdByUid", createdByUid)
            put("createdByName", safeName)
            put("isDeleted", false)
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
        }
        val costData = mapOf(
            "totalCostSdg" to totalCostSdg.coerceAtLeast(0.0),
            "netProfitSdg" to (netTotalSdg - totalCostSdg),
            "ceoUid" to ceoUid,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        if (!isOnline) {
            return commitInvoiceOfflineBatch(companyId, invoiceId, isProforma, cart, invoiceData, costData, invoiceNo)
        }

        return try {
            firestore.runTransaction { transaction ->
                val productUpdates = if (!isProforma) {
                    cart.map { item ->
                        val docId = safeId(item.product.code, "P")
                        val ref = productsCol(companyId).document(docId)
                        val snap = transaction.get(ref)
                        if (!snap.exists()) {
                            throw IllegalStateException("insufficient_stock: الصنف ${item.product.name} غير موجود في المخزون")
                        }
                        val manualQty = snap.getLong("manualQty") ?: 0L
                        val soldQty = snap.getLong("soldQty") ?: 0L
                        val available = (manualQty - soldQty).coerceAtLeast(0L)
                        if (item.qty > available) {
                            throw IllegalStateException(
                                "insufficient_stock: الكمية المتوفرة من ${item.product.name} هي $available فقط"
                            )
                        }
                        ref to (soldQty + item.qty)
                    }
                } else {
                    emptyList()
                }

                productUpdates.forEach { (ref, nextSoldQty) ->
                    transaction.update(
                        ref,
                        mapOf(
                            "soldQty" to nextSoldQty,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                transaction.set(invoicesCol(companyId).document(invoiceId), invoiceData)
                transaction.set(invoiceCostsCol(companyId).document(invoiceId), costData)
            }.await()
            Result.success(invoiceNo)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (isOfflineError(e)) {
                return commitInvoiceOfflineBatch(companyId, invoiceId, isProforma, cart, invoiceData, costData, invoiceNo)
            }
            handleFirestoreError(e, OperationType.CREATE, "companies/$companyId/invoices/$invoiceId")
            Result.failure(e)
        }
    }

    private fun commitInvoiceOfflineBatch(
        companyId: String,
        invoiceId: String,
        isProforma: Boolean,
        cart: List<CartItem>,
        invoiceData: Map<String, Any>,
        costData: Map<String, Any>,
        invoiceNo: String
    ): Result<String> {
        return try {
            val batch = firestore.batch()
            if (!isProforma) {
                cart.forEach { item ->
                    val ref = productsCol(companyId).document(safeId(item.product.code, "P"))
                    batch.update(
                        ref,
                        mapOf(
                            "soldQty" to FieldValue.increment(item.qty.toLong()),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.set(invoicesCol(companyId).document(invoiceId), invoiceData)
            batch.set(invoiceCostsCol(companyId).document(invoiceId), costData)
            _hasPendingWrites.value = true
            batch.commit()
            Result.success(invoiceNo)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "companies/$companyId/invoices/$invoiceId")
            Result.failure(e)
        }
    }

    suspend fun convertProformaToFinal(
        companyId: String,
        invoice: Invoice,
        newInvoiceNo: String,
        paymentStatus: String,
        bankakRef: String = ""
    ): Result<String> {
        val docId = invoice.docId
        if (docId.isBlank()) {
            return Result.failure(IllegalArgumentException("تعذر تحديد معرف الفاتورة على الخادم"))
        }
        return try {
            firestore.runTransaction { transaction ->
                val productUpdates = invoice.lines.map { line ->
                    val prodDocId = safeId(line.code, "P")
                    val ref = productsCol(companyId).document(prodDocId)
                    val snap = transaction.get(ref)
                    if (!snap.exists()) {
                        throw IllegalStateException("insufficient_stock: الصنف ${line.name} غير موجود في المخزون")
                    }
                    val manualQty = snap.getLong("manualQty") ?: 0L
                    val soldQty = snap.getLong("soldQty") ?: 0L
                    val available = (manualQty - soldQty).coerceAtLeast(0L)
                    if (line.qty > available) {
                        throw IllegalStateException(
                            "insufficient_stock: الكمية المتوفرة من ${line.name} هي $available فقط (المطلوب ${line.qty})"
                        )
                    }
                    ref to (soldQty + line.qty)
                }

                productUpdates.forEach { (ref, nextSoldQty) ->
                    transaction.update(
                        ref,
                        mapOf(
                            "soldQty" to nextSoldQty,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                val nextCurrency = if (invoice.effectiveInvoiceCurrency == CurrencyCodes.SDG && paymentStatus != PaymentMethods.CREDIT) {
                    CurrencyCodes.SDG
                } else {
                    CurrencyCodes.USD
                }
                val invoiceUpdates = buildMap<String, Any> {
                    put("invoiceNo", newInvoiceNo.take(40))
                    put("date", todayString())
                    put("paymentStatus", paymentStatus.take(40))
                    put("invoiceCurrency", nextCurrency)
                    put("invoiceType", InvoiceTypes.FINAL)
                    if (bankakRef.isNotBlank()) put("bankakRef", bankakRef.trim().take(80))
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                transaction.update(
                    invoicesCol(companyId).document(docId),
                    invoiceUpdates
                )
            }.await()
            Result.success(newInvoiceNo)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "companies/$companyId/invoices/$docId")
            Result.failure(e)
        }
    }

    suspend fun updateInvoicePaymentStatus(
        companyId: String,
        invoiceDocId: String,
        newStatus: String,
        bankakRef: String? = null,
        referenceCurrency: String = CurrencyCodes.USD
    ): Result<Unit> = runCatching {
        val nextCurrency = CurrencyCodes.USD
        val updates = buildMap<String, Any> {
            put("paymentStatus", newStatus.take(40))
            put("invoiceCurrency", nextCurrency)
            if (!bankakRef.isNullOrBlank()) put("bankakRef", bankakRef.trim().take(80))
            put("updatedAt", FieldValue.serverTimestamp())
        }
        invoicesCol(companyId).document(invoiceDocId).update(updates).await()
        Unit
    }.onFailure {
        if (it is CancellationException) throw it
        handleFirestoreError(it, OperationType.UPDATE, "companies/$companyId/invoices/$invoiceDocId")
    }

    suspend fun updateInvoiceCurrency(
        companyId: String,
        invoiceDocId: String,
        newCurrency: String
    ): Result<Unit> = runCatching {
        val norm = CurrencyCodes.normalizeAny(newCurrency)
        val updates = buildMap<String, Any> {
            put("invoiceCurrency", norm)
            if (norm != CurrencyCodes.SDG) {
                put("referenceCurrency", norm)
            }
            put("updatedAt", FieldValue.serverTimestamp())
        }
        invoicesCol(companyId).document(invoiceDocId).update(updates).await()
        Unit
    }.onFailure {
        if (it is CancellationException) throw it
        handleFirestoreError(it, OperationType.UPDATE, "companies/$companyId/invoices/$invoiceDocId")
    }

    suspend fun softDeleteInvoice(
        companyId: String,
        invoiceDocId: String,
        deletedByUid: String,
        deletedByName: String
    ): Result<Unit> = runCatching {
        invoicesCol(companyId).document(invoiceDocId)
            .update(
                mapOf(
                    "isDeleted" to true,
                    "deletedAt" to FieldValue.serverTimestamp(),
                    "deletedByUid" to deletedByUid,
                    "deletedByName" to safeDisplayName(deletedByName, null),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        Unit
    }.onFailure {
        if (it is CancellationException) throw it
        handleFirestoreError(it, OperationType.UPDATE, "companies/$companyId/invoices/$invoiceDocId")
    }

    suspend fun restoreInvoice(
        companyId: String,
        invoiceDocId: String
    ): Result<Unit> = runCatching {
        invoicesCol(companyId).document(invoiceDocId)
            .update(
                mapOf(
                    "isDeleted" to false,
                    "restoredAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        Unit
    }.onFailure {
        if (it is CancellationException) throw it
        handleFirestoreError(it, OperationType.UPDATE, "companies/$companyId/invoices/$invoiceDocId")
    }

    suspend fun deleteInvoiceAndRestoreStock(
        companyId: String,
        invoice: Invoice
    ): Result<Int> {
        val docId = invoice.docId
        if (docId.isBlank()) {
            return Result.failure(IllegalArgumentException("تعذر تحديد معرف الفاتورة على الخادم"))
        }
        return try {
            val restoredUnits = firestore.runTransaction { transaction ->
                val invRef = invoicesCol(companyId).document(docId)
                val costRef = invoiceCostsCol(companyId).document(docId)
                val invSnap = transaction.get(invRef)
                if (!invSnap.exists()) {
                    throw IllegalStateException("invoice_not_found: هذه الفاتورة محذوفة بالفعل")
                }

                val isFinal = (invSnap.getString("invoiceType") ?: InvoiceTypes.FINAL) != InvoiceTypes.PROFORMA

                val productRestores = if (isFinal) {
                    val qtyByCode = linkedMapOf<String, Int>()
                    invoice.lines.forEach { line ->
                        if (line.qty > 0) {
                            val prodDocId = safeId(line.code, "P")
                            qtyByCode[prodDocId] = (qtyByCode[prodDocId] ?: 0) + line.qty
                        }
                    }
                    qtyByCode.mapNotNull { (prodDocId, restoreQty) ->
                        val ref = productsCol(companyId).document(prodDocId)
                        val snap = transaction.get(ref)
                        if (snap.exists()) {
                            val soldQty = snap.getLong("soldQty") ?: 0L
                            val nextSold = (soldQty - restoreQty.toLong()).coerceAtLeast(0L)
                            Triple(ref, nextSold, restoreQty)
                        } else {
                            null
                        }
                    }
                } else {
                    emptyList()
                }

                productRestores.forEach { (ref, nextSoldQty, _) ->
                    transaction.update(
                        ref,
                        mapOf(
                            "soldQty" to nextSoldQty,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                transaction.delete(invRef)
                transaction.delete(costRef)
                productRestores.sumOf { it.third }
            }.await()
            Result.success(restoredUnits)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "companies/$companyId/invoices/$docId")
            Result.failure(e)
        }
    }

    suspend fun getInviteCodeActive(inviteCode: String): Boolean {
        return try {
            val snap = inviteCodesCol().document(inviteCode).get().await()
            snap.getBoolean("isActive") ?: true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "invite_codes/$inviteCode")
            true
        }
    }
}
