package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.domain.model.AuditLogEntry
import com.example.domain.model.Booking
import com.example.domain.model.BookingReview
import com.example.domain.model.BookingStatus
import com.example.domain.model.Customer
import com.example.domain.model.GalleryPhoto
import com.example.domain.model.OfferCoupon
import com.example.domain.model.OrderStatus
import com.example.domain.model.ParlourSettings
import com.example.domain.model.PaymentMethod
import com.example.domain.model.PaymentStatus
import com.example.domain.model.ServiceItem
import com.example.domain.model.ShopOrder
import com.example.domain.model.ShopProduct
import com.example.domain.model.StaffMember
import com.example.domain.model.StaffRegistrationRequest
import com.example.domain.model.StaffRequestStatus
import com.example.domain.model.StaffUserAccount
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class FirestoreParlourDataSource(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        auth = Firebase.auth
    )

    private val bookingDocIdByNumericId = ConcurrentHashMap<Long, String>()
    private val serviceDocIdByNumericId = ConcurrentHashMap<Long, String>()
    private val staffDocIdByNumericId = ConcurrentHashMap<Long, String>()
    private val offerDocIdByNumericId = ConcurrentHashMap<Long, String>()
    private val productDocIdByNumericId = ConcurrentHashMap<Long, String>()
    private val orderDocIdByNumericId = ConcurrentHashMap<Long, String>()
    private val staffRequestDocIdByNumericId = ConcurrentHashMap<Long, String>()
    private val staffUserDocIdByNumericId = ConcurrentHashMap<Long, String>()
    private val galleryDocIdByNumericId = ConcurrentHashMap<Long, String>()

    internal fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to enable live cloud sync.")
    }

    internal fun currentVerifiedEmailLower(): String? {
        val user = auth.currentUser ?: return null
        val email = user.email?.trim()?.lowercase(Locale.US) ?: return null
        return if (user.isEmailVerified && email.contains("@")) email else null
    }

    internal fun isSuperAdminTokenCaller(): Boolean {
        return currentVerifiedEmailLower() == BOOTSTRAPPED_ADMIN_EMAIL.lowercase(Locale.US)
    }

    internal fun isAdminTokenCaller(): Boolean {
        return isBootstrappedOrDelegatedAdminEmail(currentVerifiedEmailLower())
    }

    private suspend fun isAdminCaller(): Boolean {
        val uid = auth.currentUser?.uid ?: return false
        if (isAdminTokenCaller()) return true
        return try {
            db.collection(COLLECTION_ADMINS).document(uid).get().await().exists()
        } catch (_: Exception) {
            false
        }
    }

    private fun normalizeAuthorizedEmails(rawEmails: Collection<String>): List<String> {
        return (rawEmails + DEFAULT_ADMIN_EMAILS)
            .map { it.trim().lowercase(Locale.US) }
            .filter { it.length >= 5 && it.contains("@") }
            .distinct()
            .take(20)
    }

    // --- Real-Time Snapshot Listeners ---

    fun observeServices(): Flow<List<ServiceItem>> = flow {
        val currentUid = auth.currentUser?.uid
        val path = COLLECTION_SERVICES
        emitAll(
            db.collection(COLLECTION_SERVICES)
                .whereEqualTo("isActive", true)
                .snapshots()
                .map { snapshot ->
                    val docs = snapshot.toObjects(
                        FirestoreServiceDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    docs.forEach { doc ->
                        val domain = doc.toDomain()
                        serviceDocIdByNumericId[domain.id] = doc.id
                    }
                    docs.map { it.toDomain() }.sortedBy { it.id }
                }
                .catch { error ->
                    if (currentUid != null) {
                        logFlowErrorIfSignedIn(error, OperationType.LIST, path, currentUid)
                    }
                    throw error
                }
        )
    }

    fun observeStaff(includeDisabled: Boolean = false): Flow<List<StaffMember>> = flow {
        val currentUid = auth.currentUser?.uid
        val path = COLLECTION_STAFF
        val query = if (includeDisabled && isAdminTokenCaller()) {
            db.collection(COLLECTION_STAFF)
        } else {
            db.collection(COLLECTION_STAFF).whereEqualTo("isApproved", true)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    val docs = snapshot.toObjects(
                        FirestoreStaffDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    docs.forEach { doc ->
                        val domain = doc.toDomain()
                        staffDocIdByNumericId[domain.id] = doc.id
                    }
                    docs.map { it.toDomain() }.sortedBy { it.id }
                }
                .catch { error ->
                    if (currentUid != null) {
                        logFlowErrorIfSignedIn(error, OperationType.LIST, path, currentUid)
                    }
                    throw error
                }
        )
    }

    fun observeOffers(includePaused: Boolean = false): Flow<List<OfferCoupon>> = flow {
        val currentUid = auth.currentUser?.uid
        val path = COLLECTION_OFFERS
        val query = if (includePaused && isAdminTokenCaller()) {
            db.collection(COLLECTION_OFFERS)
        } else {
            db.collection(COLLECTION_OFFERS).whereEqualTo("isActive", true)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    val docs = snapshot.toObjects(
                        FirestoreOfferDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    docs.forEach { doc ->
                        val domain = doc.toDomain()
                        offerDocIdByNumericId[domain.id] = doc.id
                    }
                    docs.map { it.toDomain() }.sortedBy { it.id }
                }
                .catch { error ->
                    if (currentUid != null) {
                        logFlowErrorIfSignedIn(error, OperationType.LIST, path, currentUid)
                    }
                    throw error
                }
        )
    }

    fun observeGalleryPhotos(): Flow<List<GalleryPhoto>> = flow {
        val currentUid = auth.currentUser?.uid
        val path = COLLECTION_GALLERY_PHOTOS
        emitAll(
            db.collection(COLLECTION_GALLERY_PHOTOS)
                .whereEqualTo("isActive", true)
                .snapshots()
                .map { snapshot ->
                    val docs = snapshot.toObjects(
                        FirestoreGalleryPhotoDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    docs.forEach { doc ->
                        val domain = doc.toDomain()
                        galleryDocIdByNumericId[domain.id] = doc.id
                    }
                    docs.map { it.toDomain() }.sortedByDescending { it.id }
                }
                .catch { error ->
                    if (currentUid != null) {
                        logFlowErrorIfSignedIn(error, OperationType.LIST, path, currentUid)
                    }
                    throw error
                }
        )
    }

    fun observeParlourSettings(): Flow<FirestoreParlourSettingsDoc?> = flow {
        val uid = requireUserId()
        val path = "$COLLECTION_PARLOUR_SETTINGS/$DOC_PARLOUR_MAIN"
        emitAll(
            db.collection(COLLECTION_PARLOUR_SETTINGS)
                .document(DOC_PARLOUR_MAIN)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        FirestoreParlourSettingsDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logFlowErrorIfSignedIn(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeCustomers(forOperatorPortal: Boolean = false): Flow<List<Customer>> = flow {
        val uid = requireUserId()
        val emailLower = currentVerifiedEmailLower()
        val path = COLLECTION_CUSTOMERS
        val query = when {
            forOperatorPortal && isAdminTokenCaller() -> db.collection(COLLECTION_CUSTOMERS)
            forOperatorPortal && emailLower != null ->
                db.collection(COLLECTION_CUSTOMERS).whereArrayContains("authorizedEmails", emailLower)
            else -> db.collection(COLLECTION_CUSTOMERS).whereEqualTo("userId", uid)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreCustomerDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { it.toDomain() }
                }
                .catch { error ->
                    logFlowErrorIfSignedIn(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    /**
     * Real-time cross-device bookings listener:
     * - Super Admin (verified bootstrapped email): listens to entire `bookings` collection live.
     * - Staff / Simple Admin (Mummy) with verified Google email: listens via `authorizedEmails` array-contains.
     * - Customer: listens strictly to their own bookings (`userId == uid`).
     */
    fun observeBookings(forOperatorPortal: Boolean = false): Flow<List<Booking>> = flow {
        val uid = requireUserId()
        val emailLower = currentVerifiedEmailLower()
        val path = COLLECTION_BOOKINGS
        val query = when {
            forOperatorPortal && isAdminTokenCaller() -> db.collection(COLLECTION_BOOKINGS)
            forOperatorPortal && emailLower != null ->
                db.collection(COLLECTION_BOOKINGS).whereArrayContains("authorizedEmails", emailLower)
            else -> db.collection(COLLECTION_BOOKINGS).whereEqualTo("userId", uid)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    val docs = snapshot.toObjects(
                        FirestoreBookingDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    docs.forEach { doc ->
                        val domain = doc.toDomain()
                        bookingDocIdByNumericId[domain.id] = doc.id
                    }
                    docs.sortedByDescending { it.numericId }.map { it.toDomain() }
                }
                .catch { error ->
                    logFlowErrorIfSignedIn(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeReviews(forOperatorPortal: Boolean = false): Flow<List<BookingReview>> = flow {
        val uid = requireUserId()
        val emailLower = currentVerifiedEmailLower()
        val path = COLLECTION_REVIEWS
        val query = when {
            forOperatorPortal && isAdminTokenCaller() -> db.collection(COLLECTION_REVIEWS)
            forOperatorPortal && emailLower != null ->
                db.collection(COLLECTION_REVIEWS).whereArrayContains("authorizedEmails", emailLower)
            else -> db.collection(COLLECTION_REVIEWS).whereEqualTo("userId", uid)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreReviewDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                        .sortedByDescending { it.numericId }
                        .map { it.toDomain() }
                }
                .catch { error ->
                    logFlowErrorIfSignedIn(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeAuditLogs(): Flow<List<AuditLogEntry>> = flow {
        val uid = requireUserId()
        val path = COLLECTION_AUDIT_LOGS
        val query = if (isAdminTokenCaller()) {
            db.collection(COLLECTION_AUDIT_LOGS)
        } else {
            db.collection(COLLECTION_AUDIT_LOGS).whereEqualTo("userId", uid)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreAuditLogDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                        .sortedByDescending { it.numericId }
                        .map { it.toDomain() }
                }
                .catch { error ->
                    logFlowErrorIfSignedIn(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeProducts(): Flow<List<ShopProduct>> = flow {
        val currentUid = auth.currentUser?.uid
        val path = COLLECTION_PRODUCTS
        emitAll(
            db.collection(COLLECTION_PRODUCTS)
                .whereEqualTo("isActive", true)
                .snapshots()
                .map { snapshot ->
                    val docs = snapshot.toObjects(
                        FirestoreProductDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    docs.forEach { doc ->
                        val domain = doc.toDomain()
                        productDocIdByNumericId[domain.id] = doc.id
                    }
                    docs.map { it.toDomain() }.sortedBy { it.id }
                }
                .catch { error ->
                    if (currentUid != null) {
                        logFlowErrorIfSignedIn(error, OperationType.LIST, path, currentUid)
                    }
                    throw error
                }
        )
    }

    fun observeOrders(): Flow<List<ShopOrder>> = flow {
        val uid = requireUserId()
        val path = COLLECTION_ORDERS
        val query = if (isAdminTokenCaller()) {
            db.collection(COLLECTION_ORDERS)
        } else {
            db.collection(COLLECTION_ORDERS).whereEqualTo("userId", uid)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    val docs = snapshot.toObjects(
                        FirestoreOrderDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    docs.forEach { doc ->
                        val domain = doc.toDomain()
                        orderDocIdByNumericId[domain.id] = doc.id
                    }
                    docs.sortedByDescending { it.numericId }.map { it.toDomain() }
                }
                .catch { error ->
                    logFlowErrorIfSignedIn(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeStaffRequests(): Flow<List<StaffRegistrationRequest>> = flow {
        val uid = requireUserId()
        val path = COLLECTION_STAFF_REQUESTS
        val query = if (isAdminTokenCaller()) {
            db.collection(COLLECTION_STAFF_REQUESTS)
        } else {
            db.collection(COLLECTION_STAFF_REQUESTS).whereEqualTo("requestedByUid", uid)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    val docs = snapshot.toObjects(
                        FirestoreStaffRequestDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    docs.forEach { doc ->
                        val domain = doc.toDomain()
                        staffRequestDocIdByNumericId[domain.id] = doc.id
                    }
                    docs.sortedByDescending { it.numericId }.map { it.toDomain() }
                }
                .catch { error ->
                    logFlowErrorIfSignedIn(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeStaffUsers(): Flow<List<StaffUserAccount>> = flow {
        val uid = requireUserId()
        val path = COLLECTION_STAFF_USERS
        val query = if (isAdminTokenCaller()) {
            db.collection(COLLECTION_STAFF_USERS)
        } else {
            db.collection(COLLECTION_STAFF_USERS).whereEqualTo("userId", uid)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    val docs = snapshot.toObjects(
                        FirestoreStaffUserDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    docs.forEach { doc ->
                        val domain = doc.toDomain()
                        staffUserDocIdByNumericId[domain.id] = doc.id
                    }
                    docs.sortedByDescending { it.numericId }.map { it.toDomain() }
                }
                .catch { error ->
                    logFlowErrorIfSignedIn(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    // --- Initial Seeding (Admin Only) ---

    suspend fun seedServicesIfEmpty(defaults: List<ServiceItem>): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (!isAdminCaller()) return Result.success(Unit)
        return try {
            val existing = db.collection(COLLECTION_SERVICES).whereEqualTo("isActive", true).limit(1).get().await()
            if (!existing.isEmpty) return Result.success(Unit)
            val batch = db.batch()
            defaults.forEach { svc ->
                val docId = "SRV_${svc.id}"
                val docRef = db.collection(COLLECTION_SERVICES).document(docId)
                serviceDocIdByNumericId[svc.id] = docId
                batch.set(docRef, buildServicePayload(svc, uid, docId))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, COLLECTION_SERVICES)
            Result.failure(e)
        }
    }

    suspend fun seedStaffIfEmpty(defaults: List<StaffMember>): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (!isAdminCaller()) return Result.success(Unit)
        return try {
            val existing = db.collection(COLLECTION_STAFF).limit(1).get().await()
            if (!existing.isEmpty) return Result.success(Unit)
            val batch = db.batch()
            defaults.forEach { member ->
                val docId = "STAFF_${member.id}"
                val docRef = db.collection(COLLECTION_STAFF).document(docId)
                staffDocIdByNumericId[member.id] = docId
                batch.set(docRef, buildStaffPayload(member, uid, docId))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, COLLECTION_STAFF)
            Result.failure(e)
        }
    }

    suspend fun seedOffersIfEmpty(defaults: List<OfferCoupon>): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (!isAdminCaller()) return Result.success(Unit)
        return try {
            val existing = db.collection(COLLECTION_OFFERS).limit(1).get().await()
            if (!existing.isEmpty) return Result.success(Unit)
            val batch = db.batch()
            defaults.forEach { offer ->
                val docId = "OFFER_${offer.id}"
                val docRef = db.collection(COLLECTION_OFFERS).document(docId)
                offerDocIdByNumericId[offer.id] = docId
                batch.set(docRef, buildOfferPayload(offer, uid, docId))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, COLLECTION_OFFERS)
            Result.failure(e)
        }
    }

    suspend fun seedParlourSettingsIfEmpty(settings: ParlourSettings): Result<Unit> {
        try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (!isAdminCaller()) return Result.success(Unit)
        return try {
            val docRef = db.collection(COLLECTION_PARLOUR_SETTINGS).document(DOC_PARLOUR_MAIN)
            if (docRef.get().await().exists()) return Result.success(Unit)
            docRef.set(buildSettingsPayload(settings)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "$COLLECTION_PARLOUR_SETTINGS/$DOC_PARLOUR_MAIN")
            Result.failure(e)
        }
    }

    // --- Customers CRUD (Primary Key: CUST_<uid>) ---

    suspend fun getCustomerProfile(): Customer? {
        val uid = auth.currentUser?.uid ?: return null
        val docRef = db.collection(COLLECTION_CUSTOMERS).document("CUST_$uid")
        return try {
            val snap = docRef.get().await()
            if (snap.exists()) {
                snap.toObject(FirestoreCustomerDoc::class.java)?.toDomain()
            } else {
                null
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    suspend fun upsertCustomerProfile(
        customer: Customer,
        adminEmails: List<String>
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docId = "CUST_$uid"
        val docRef = db.collection(COLLECTION_CUSTOMERS).document(docId)
        val authorized = normalizeAuthorizedEmails(adminEmails)
        return try {
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "fullName" to customer.fullName.ifBlank { "Customer" }.take(100),
                        "phone" to customer.phone.take(30),
                        "email" to customer.email.take(120),
                        "address" to customer.address.take(300),
                        "gender" to customer.gender.ifBlank { "Female" }.take(30),
                        "dateOfBirth" to customer.dateOfBirth.take(30),
                        "accountStatus" to if (customer.accountStatus == "GUEST") "GUEST" else "ACTIVE",
                        "authorizedEmails" to authorized,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "customerKey" to docId,
                        "numericId" to customer.id.coerceAtLeast(1L),
                        "fullName" to customer.fullName.ifBlank { "Customer" }.take(100),
                        "phone" to customer.phone.take(30),
                        "email" to customer.email.take(120),
                        "address" to customer.address.take(300),
                        "gender" to customer.gender.ifBlank { "Female" }.take(30),
                        "dateOfBirth" to customer.dateOfBirth.take(30),
                        "accountStatus" to if (customer.accountStatus == "GUEST") "GUEST" else "ACTIVE",
                        "authorizedEmails" to authorized,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Staff Directory CRUD (Primary Key: STAFF_<numericId>) ---

    suspend fun upsertStaff(staff: StaffMember, auditLog: AuditLogEntry): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docId = staffDocIdByNumericId[staff.id] ?: "STAFF_${staff.id}"
        val staffRef = db.collection(COLLECTION_STAFF).document(docId)
        val logRef = db.collection(COLLECTION_AUDIT_LOGS)
            .document("LOG_${auditLog.id}_${UUID.randomUUID().toString().take(8)}")
        return try {
            val snap = staffRef.get().await()
            val batch = db.batch()
            if (snap.exists()) {
                batch.update(
                    staffRef,
                    mapOf(
                        "fullName" to staff.fullName.ifBlank { "Stylist" }.take(100),
                        "email" to staff.email.trim().lowercase(Locale.US).take(120),
                        "phone" to staff.phone.take(30),
                        "specialization" to staff.specialization.ifBlank { "Beauty Specialist" }.take(120),
                        "experienceYears" to staff.experienceYears.coerceIn(0, 60),
                        "gender" to staff.gender.ifBlank { "Female" }.take(30),
                        "isApproved" to staff.isApproved,
                        "isAvailable" to staff.isAvailable,
                        "rating" to staff.rating.toDouble().coerceIn(0.0, 5.0),
                        "reviewsCount" to staff.reviewsCount.coerceAtLeast(0),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(staffRef, buildStaffPayload(staff, uid, docId))
            }
            batch.set(logRef, buildAuditPayload(auditLog, uid))
            batch.commit().await()
            staffDocIdByNumericId[staff.id] = docId
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, staffRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateStaffAvailability(staffId: Long, isAvailable: Boolean): Result<Unit> {
        try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docId = staffDocIdByNumericId[staffId] ?: "STAFF_$staffId"
        val staffRef = db.collection(COLLECTION_STAFF).document(docId)
        return try {
            staffRef.update(
                mapOf(
                    "isAvailable" to isAvailable,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, staffRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateStaffApproved(staffId: Long, isApproved: Boolean, isAvailable: Boolean): Result<Unit> {
        try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docId = staffDocIdByNumericId[staffId] ?: "STAFF_$staffId"
        val staffRef = db.collection(COLLECTION_STAFF).document(docId)
        return try {
            staffRef.update(
                mapOf(
                    "isApproved" to isApproved,
                    "isAvailable" to isAvailable,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, staffRef.path)
            Result.failure(e)
        }
    }

    // --- Booking Creation + Atomic Audit Log (Primary Key: BOOK_<numericId>_<rand>) ---

    suspend fun createBookingAndLogAudit(
        booking: Booking,
        auditLog: AuditLogEntry,
        staffUid: String = "",
        staffEmail: String = "",
        authorizedEmails: List<String> = emptyList()
    ): Result<Booking> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }

        val bookingDocId = "BOOK_${booking.id}_${UUID.randomUUID().toString().take(8)}"
        val logDocId = "LOG_${auditLog.id}_${UUID.randomUUID().toString().take(8)}"
        val bookingDocRef = db.collection(COLLECTION_BOOKINGS).document(bookingDocId)
        val auditDocRef = db.collection(COLLECTION_AUDIT_LOGS).document(logDocId)

        val cleanStaffEmail = staffEmail.trim().lowercase(Locale.US).take(120)
        val mergedAuthorized = normalizeAuthorizedEmails(authorizedEmails + listOfNotNull(cleanStaffEmail.takeIf { it.contains("@") }))
        val customerKey = "CUST_$uid"
        val staffKey = "STAFF_${booking.staffId.coerceAtLeast(0L)}"
        val serviceKey = "SRV_${booking.serviceId.coerceAtLeast(0L)}"

        val bookingPayload = mapOf(
            "userId" to uid,
            "bookingKey" to bookingDocId,
            "customerKey" to customerKey,
            "staffKey" to staffKey,
            "serviceKey" to serviceKey,
            "staffEmail" to cleanStaffEmail,
            "authorizedEmails" to mergedAuthorized,
            "numericId" to booking.id,
            "bookingRef" to booking.bookingRef,
            "customerId" to booking.customerId,
            "customerName" to booking.customerName.ifBlank { "Guest" }.take(100),
            "customerPhone" to booking.customerPhone.take(30),
            "serviceId" to booking.serviceId,
            "serviceName" to booking.serviceName.ifBlank { "Beauty Service" }.take(300),
            "serviceDurationMinutes" to booking.serviceDurationMinutes.coerceIn(5, 600),
            "staffId" to booking.staffId.coerceAtLeast(0L),
            "staffName" to booking.staffName.ifBlank { "Sneha Sharma" }.take(100),
            "staffUid" to staffUid.take(128),
            "date" to booking.date.ifBlank { "Today" }.take(30),
            "timeSlot" to booking.timeSlot.ifBlank { "10:00 AM" }.take(30),
            "status" to booking.status.name,
            "amount" to booking.amount.coerceIn(0.0, 500000.0),
            "paymentMethod" to booking.paymentMethod.name,
            "paymentStatus" to booking.paymentStatus.name,
            "notes" to booking.notes.take(500),
            "createdAtLabel" to booking.createdAt.take(60),
            "salonId" to booking.salonId.coerceAtLeast(1L),
            "salonName" to booking.salonName.ifBlank { "Khushi Beauty Parlour" }.take(100),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        val auditPayload = buildAuditPayload(auditLog, uid)

        return try {
            val batch = db.batch()
            batch.set(bookingDocRef, bookingPayload)
            batch.set(auditDocRef, auditPayload)
            batch.commit().await()
            bookingDocIdByNumericId[booking.id] = bookingDocId
            Result.success(
                booking.copy(
                    bookingKey = bookingDocId,
                    customerKey = customerKey,
                    staffKey = staffKey
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, bookingDocRef.path)
            Result.failure(e)
        }
    }

    suspend fun getBookingByDocId(docId: String): Result<Booking?> {
        return try {
            requireUserId()
            val snap = db.collection(COLLECTION_BOOKINGS).document(docId).get().await()
            val dto = snap.toObject(
                FirestoreBookingDoc::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            Result.success(dto?.toDomain())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "$COLLECTION_BOOKINGS/$docId")
            Result.failure(e)
        }
    }

    suspend fun updateBookingStatus(
        bookingId: Long,
        newStatus: BookingStatus,
        auditLog: AuditLogEntry
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docId = resolveBookingDocId(bookingId, uid)
            ?: return Result.failure(IllegalStateException("Booking #$bookingId not found in Firestore"))

        val bookingDocRef = db.collection(COLLECTION_BOOKINGS).document(docId)
        val logDocRef = db.collection(COLLECTION_AUDIT_LOGS)
            .document("LOG_${auditLog.id}_${UUID.randomUUID().toString().take(8)}")

        val updates = mutableMapOf<String, Any>(
            "status" to newStatus.name,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (newStatus == BookingStatus.COMPLETED) {
            updates["paymentStatus"] = PaymentStatus.PAID.name
        }

        return try {
            val batch = db.batch()
            batch.update(bookingDocRef, updates)
            batch.set(logDocRef, buildAuditPayload(auditLog, uid))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, bookingDocRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateBookingPayment(
        bookingId: Long,
        paymentMethod: PaymentMethod,
        paymentStatus: PaymentStatus,
        newStatus: BookingStatus,
        auditLog: AuditLogEntry
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docId = resolveBookingDocId(bookingId, uid)
            ?: return Result.failure(IllegalStateException("Booking #$bookingId not found in Firestore"))

        val bookingDocRef = db.collection(COLLECTION_BOOKINGS).document(docId)
        val logDocRef = db.collection(COLLECTION_AUDIT_LOGS)
            .document("LOG_${auditLog.id}_${UUID.randomUUID().toString().take(8)}")

        val updates = mapOf(
            "paymentMethod" to paymentMethod.name,
            "paymentStatus" to paymentStatus.name,
            "status" to newStatus.name,
            "updatedAt" to FieldValue.serverTimestamp()
        )

        return try {
            val batch = db.batch()
            batch.update(bookingDocRef, updates)
            batch.set(logDocRef, buildAuditPayload(auditLog, uid))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, bookingDocRef.path)
            Result.failure(e)
        }
    }

    suspend fun assignStaffToBooking(
        bookingId: Long,
        staffId: Long,
        staffName: String,
        staffUid: String = "",
        staffEmail: String = "",
        authorizedEmails: List<String> = emptyList(),
        auditLog: AuditLogEntry
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docId = resolveBookingDocId(bookingId, uid)
            ?: return Result.failure(IllegalStateException("Booking #$bookingId not found in Firestore"))

        val bookingDocRef = db.collection(COLLECTION_BOOKINGS).document(docId)
        val logDocRef = db.collection(COLLECTION_AUDIT_LOGS)
            .document("LOG_${auditLog.id}_${UUID.randomUUID().toString().take(8)}")

        val cleanStaffEmail = staffEmail.trim().lowercase(Locale.US).take(120)
        val updates = mutableMapOf<String, Any>(
            "staffId" to staffId,
            "staffKey" to "STAFF_$staffId",
            "staffName" to staffName.ifBlank { "Stylist" }.take(100),
            "staffUid" to staffUid.take(128),
            "staffEmail" to cleanStaffEmail,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (authorizedEmails.isNotEmpty() || cleanStaffEmail.contains("@")) {
            updates["authorizedEmails"] = normalizeAuthorizedEmails(
                authorizedEmails + listOfNotNull(cleanStaffEmail.takeIf { it.contains("@") })
            )
        }

        return try {
            val batch = db.batch()
            batch.update(bookingDocRef, updates)
            batch.set(logDocRef, buildAuditPayload(auditLog, uid))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, bookingDocRef.path)
            Result.failure(e)
        }
    }

    suspend fun rescheduleBooking(
        bookingId: Long,
        newDate: String,
        newTimeSlot: String,
        auditLog: AuditLogEntry
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docId = resolveBookingDocId(bookingId, uid)
            ?: return Result.failure(IllegalStateException("Booking #$bookingId not found in Firestore"))

        val bookingDocRef = db.collection(COLLECTION_BOOKINGS).document(docId)
        val logDocRef = db.collection(COLLECTION_AUDIT_LOGS)
            .document("LOG_${auditLog.id}_${UUID.randomUUID().toString().take(8)}")

        val updates = mapOf(
            "date" to newDate.take(30),
            "timeSlot" to newTimeSlot.take(30),
            "status" to BookingStatus.CONFIRMED.name,
            "updatedAt" to FieldValue.serverTimestamp()
        )

        return try {
            val batch = db.batch()
            batch.update(bookingDocRef, updates)
            batch.set(logDocRef, buildAuditPayload(auditLog, uid))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, bookingDocRef.path)
            Result.failure(e)
        }
    }

    // --- Reviews CRUD (Primary Key: REV_<bookingId>) ---

    suspend fun submitReview(
        review: BookingReview,
        staffId: Long,
        authorizedEmails: List<String>,
        auditLog: AuditLogEntry
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docId = "REV_${review.bookingId}"
        val revRef = db.collection(COLLECTION_REVIEWS).document(docId)
        val logRef = db.collection(COLLECTION_AUDIT_LOGS)
            .document("LOG_${auditLog.id}_${UUID.randomUUID().toString().take(8)}")
        val payload = mapOf(
            "userId" to uid,
            "reviewKey" to docId,
            "numericId" to review.id.coerceAtLeast(1L),
            "bookingId" to review.bookingId.coerceAtLeast(1L),
            "bookingRef" to review.bookingRef.ifBlank { "KB-${review.bookingId}" }.take(32),
            "customerKey" to "CUST_$uid",
            "staffKey" to "STAFF_${staffId.coerceAtLeast(0L)}",
            "customerName" to review.customerName.ifBlank { "Customer" }.take(100),
            "serviceName" to review.serviceName.ifBlank { "Service" }.take(300),
            "staffName" to review.staffName.ifBlank { "Stylist" }.take(100),
            "rating" to review.rating.coerceIn(1, 5),
            "tags" to review.tags.take(10),
            "comment" to review.comment.take(500),
            "authorizedEmails" to normalizeAuthorizedEmails(authorizedEmails),
            "createdAtLabel" to review.createdAt.take(60),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            val batch = db.batch()
            batch.set(revRef, payload)
            batch.set(logRef, buildAuditPayload(auditLog, uid))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, revRef.path)
            Result.failure(e)
        }
    }

    // --- Offers CRUD (Primary Key: OFFER_<numericId>) ---

    suspend fun upsertOffer(offer: OfferCoupon, auditLog: AuditLogEntry): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docId = offerDocIdByNumericId[offer.id] ?: "OFFER_${offer.id}"
        val offerRef = db.collection(COLLECTION_OFFERS).document(docId)
        val logRef = db.collection(COLLECTION_AUDIT_LOGS)
            .document("LOG_${auditLog.id}_${UUID.randomUUID().toString().take(8)}")
        return try {
            val snap = offerRef.get().await()
            val batch = db.batch()
            if (snap.exists()) {
                batch.update(
                    offerRef,
                    mapOf(
                        "code" to offer.code.trim().uppercase(Locale.US).take(24),
                        "title" to offer.title.ifBlank { "Offer" }.take(120),
                        "discountPercent" to offer.discountPercent.coerceIn(1, 90),
                        "category" to offer.category.ifBlank { "All" }.take(50),
                        "validTill" to offer.validTill.take(60),
                        "minSpend" to offer.minSpend.coerceIn(0.0, 500000.0),
                        "description" to offer.description.take(500),
                        "isActive" to offer.isActive,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(offerRef, buildOfferPayload(offer, uid, docId))
            }
            batch.set(logRef, buildAuditPayload(auditLog, uid))
            batch.commit().await()
            offerDocIdByNumericId[offer.id] = docId
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, offerRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteOffer(offerId: Long, auditLog: AuditLogEntry): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docId = offerDocIdByNumericId[offerId] ?: "OFFER_$offerId"
        val offerRef = db.collection(COLLECTION_OFFERS).document(docId)
        val logRef = db.collection(COLLECTION_AUDIT_LOGS)
            .document("LOG_${auditLog.id}_${UUID.randomUUID().toString().take(8)}")
        return try {
            val batch = db.batch()
            batch.delete(offerRef)
            batch.set(logRef, buildAuditPayload(auditLog, uid))
            batch.commit().await()
            offerDocIdByNumericId.remove(offerId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, offerRef.path)
            Result.failure(e)
        }
    }

    // --- Parlour Settings (Primary Key: parlour_main) ---

    suspend fun saveParlourSettings(settings: ParlourSettings, auditLog: AuditLogEntry): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val settingsRef = db.collection(COLLECTION_PARLOUR_SETTINGS).document(DOC_PARLOUR_MAIN)
        val logRef = db.collection(COLLECTION_AUDIT_LOGS)
            .document("LOG_${auditLog.id}_${UUID.randomUUID().toString().take(8)}")
        return try {
            val batch = db.batch()
            batch.set(settingsRef, buildSettingsPayload(settings))
            batch.set(logRef, buildAuditPayload(auditLog, uid))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, settingsRef.path)
            Result.failure(e)
        }
    }

    // --- Parlour Work Gallery CRUD (Primary Key: GAL_<numericId>) ---

    suspend fun upsertGalleryPhoto(photo: GalleryPhoto, auditLog: AuditLogEntry): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docId = photo.photoKey.ifBlank { galleryDocIdByNumericId[photo.id] ?: "GAL_${photo.id}" }
        val photoRef = db.collection(COLLECTION_GALLERY_PHOTOS).document(docId)
        val logRef = db.collection(COLLECTION_AUDIT_LOGS)
            .document("LOG_${auditLog.id}_${UUID.randomUUID().toString().take(8)}")
        val payload = mapOf(
            "photoKey" to docId,
            "numericId" to photo.id.coerceAtLeast(1L),
            "title" to photo.title.ifBlank { "Client Makeover" }.take(120),
            "category" to photo.category.ifBlank { "Bridal" }.take(50),
            "caption" to photo.caption.take(400),
            "imageBase64" to photo.imageBase64.take(350000),
            "imageUrl" to photo.imageUrl.take(500),
            "imageRes" to photo.imageRes.coerceAtLeast(0),
            "uploadedBy" to photo.uploadedBy.ifBlank { "Khushi Beauty Parlour" }.take(100),
            "uploadedAtLabel" to photo.uploadedAt.take(60),
            "isActive" to photo.isActive,
            "createdByUid" to uid,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            val batch = db.batch()
            batch.set(photoRef, payload)
            batch.set(logRef, buildAuditPayload(auditLog, uid))
            batch.commit().await()
            galleryDocIdByNumericId[photo.id] = docId
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, photoRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteGalleryPhoto(photoId: Long, auditLog: AuditLogEntry): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docId = galleryDocIdByNumericId[photoId] ?: "GAL_$photoId"
        val photoRef = db.collection(COLLECTION_GALLERY_PHOTOS).document(docId)
        val logRef = db.collection(COLLECTION_AUDIT_LOGS)
            .document("LOG_${auditLog.id}_${UUID.randomUUID().toString().take(8)}")
        return try {
            val batch = db.batch()
            batch.delete(photoRef)
            batch.set(logRef, buildAuditPayload(auditLog, uid))
            batch.commit().await()
            galleryDocIdByNumericId.remove(photoId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, photoRef.path)
            Result.failure(e)
        }
    }

    // --- Services CRUD + Audit (Primary Key: SRV_<numericId>) ---

    suspend fun addService(service: ServiceItem, auditLog: AuditLogEntry): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docId = "SRV_${service.id}"
        val serviceDocRef = db.collection(COLLECTION_SERVICES).document(docId)
        val logDocRef = db.collection(COLLECTION_AUDIT_LOGS)
            .document("LOG_${auditLog.id}_${UUID.randomUUID().toString().take(8)}")

        return try {
            val batch = db.batch()
            batch.set(serviceDocRef, buildServicePayload(service, uid, docId))
            batch.set(logDocRef, buildAuditPayload(auditLog, uid))
            batch.commit().await()
            serviceDocIdByNumericId[service.id] = docId
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, serviceDocRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateServicePrice(
        serviceId: Long,
        newPrice: Double,
        newOriginalPrice: Double,
        auditLog: AuditLogEntry
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docId = resolveServiceDocId(serviceId)
        val serviceDocRef = db.collection(COLLECTION_SERVICES).document(docId)
        val logDocRef = db.collection(COLLECTION_AUDIT_LOGS)
            .document("LOG_${auditLog.id}_${UUID.randomUUID().toString().take(8)}")

        val updates = mapOf(
            "price" to newPrice.coerceIn(1.0, 500000.0),
            "originalPrice" to newOriginalPrice.coerceIn(1.0, 500000.0),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        return try {
            val batch = db.batch()
            batch.update(serviceDocRef, updates)
            batch.set(logDocRef, buildAuditPayload(auditLog, uid))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, serviceDocRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateService(
        service: ServiceItem,
        auditLog: AuditLogEntry
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docId = resolveServiceDocId(service.id)
        val serviceDocRef = db.collection(COLLECTION_SERVICES).document(docId)
        val logDocRef = db.collection(COLLECTION_AUDIT_LOGS)
            .document("LOG_${auditLog.id}_${UUID.randomUUID().toString().take(8)}")

        val updates = mapOf(
            "name" to service.name.ifBlank { "Service" }.take(100),
            "category" to service.category.ifBlank { "Skin Care" }.take(50),
            "description" to service.description.take(500),
            "durationMinutes" to service.durationMinutes.coerceIn(5, 600),
            "price" to service.price.coerceIn(1.0, 500000.0),
            "originalPrice" to maxOf(service.originalPrice, service.price).coerceIn(1.0, 500000.0),
            "imageUrl" to service.imageUrl.take(220000),
            "eligibleStaffIds" to service.eligibleStaffIds.take(20),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        return try {
            val batch = db.batch()
            batch.update(serviceDocRef, updates)
            batch.set(logDocRef, buildAuditPayload(auditLog, uid))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, serviceDocRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteService(serviceId: Long, auditLog: AuditLogEntry): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docId = resolveServiceDocId(serviceId)
        val serviceDocRef = db.collection(COLLECTION_SERVICES).document(docId)
        val logDocRef = db.collection(COLLECTION_AUDIT_LOGS)
            .document("LOG_${auditLog.id}_${UUID.randomUUID().toString().take(8)}")

        return try {
            val batch = db.batch()
            batch.delete(serviceDocRef)
            batch.set(logDocRef, buildAuditPayload(auditLog, uid))
            batch.commit().await()
            serviceDocIdByNumericId.remove(serviceId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, serviceDocRef.path)
            Result.failure(e)
        }
    }

    suspend fun recordAuditLog(auditLog: AuditLogEntry): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val logDocRef = db.collection(COLLECTION_AUDIT_LOGS)
            .document("LOG_${auditLog.id}_${UUID.randomUUID().toString().take(8)}")
        return try {
            logDocRef.set(buildAuditPayload(auditLog, uid)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, logDocRef.path)
            Result.failure(e)
        }
    }

    // --- Helpers ---

    private suspend fun resolveServiceDocId(serviceId: Long): String {
        serviceDocIdByNumericId[serviceId]?.let { return it }
        return try {
            val snap = db.collection(COLLECTION_SERVICES)
                .whereEqualTo("isActive", true)
                .whereEqualTo("numericId", serviceId)
                .limit(1)
                .get()
                .await()
            val found = snap.documents.firstOrNull()?.id
            if (found != null) {
                serviceDocIdByNumericId[serviceId] = found
                found
            } else {
                "SRV_$serviceId"
            }
        } catch (_: Exception) {
            "SRV_$serviceId"
        }
    }

    private suspend fun resolveBookingDocId(bookingId: Long, uid: String): String? {
        bookingDocIdByNumericId[bookingId]?.let { return it }
        val emailLower = currentVerifiedEmailLower()
        return try {
            val queries = buildList {
                if (isAdminTokenCaller()) {
                    add(db.collection(COLLECTION_BOOKINGS).whereEqualTo("numericId", bookingId).limit(1))
                }
                if (emailLower != null) {
                    add(
                        db.collection(COLLECTION_BOOKINGS)
                            .whereArrayContains("authorizedEmails", emailLower)
                            .whereEqualTo("numericId", bookingId)
                            .limit(1)
                    )
                }
                add(
                    db.collection(COLLECTION_BOOKINGS)
                        .whereEqualTo("userId", uid)
                        .whereEqualTo("numericId", bookingId)
                        .limit(1)
                )
            }
            for (query in queries) {
                val foundId = runCatching { query.get().await().documents.firstOrNull()?.id }.getOrNull()
                if (foundId != null) {
                    bookingDocIdByNumericId[bookingId] = foundId
                    return foundId
                }
            }
            null
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, COLLECTION_BOOKINGS)
            null
        }
    }

    private fun buildServicePayload(svc: ServiceItem, uid: String, docId: String): Map<String, Any> {
        return mapOf(
            "serviceKey" to docId,
            "numericId" to svc.id,
            "name" to svc.name.ifBlank { "Service" }.take(100),
            "category" to svc.category.ifBlank { "Skin Care" }.take(50),
            "description" to svc.description.take(500),
            "durationMinutes" to svc.durationMinutes.coerceIn(5, 600),
            "price" to svc.price.coerceIn(1.0, 500000.0),
            "originalPrice" to maxOf(svc.originalPrice, svc.price).coerceIn(1.0, 500000.0),
            "rating" to svc.rating.toDouble().coerceIn(0.0, 5.0),
            "reviewsCount" to svc.reviewsCount.coerceIn(0, 1000000),
            "imageUrl" to svc.imageUrl.take(220000),
            "eligibleStaffIds" to svc.eligibleStaffIds.take(20),
            "isPopular" to svc.isPopular,
            "isTrending" to svc.isTrending,
            "isActive" to true,
            "inclusions" to svc.inclusions.take(20),
            "salonId" to svc.salonId.coerceAtLeast(1L),
            "imageRes" to svc.imageRes.coerceAtLeast(0),
            "createdByUid" to uid,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    private fun buildStaffPayload(staff: StaffMember, uid: String, docId: String): Map<String, Any> {
        return mapOf(
            "staffKey" to docId,
            "numericId" to staff.id.coerceAtLeast(1L),
            "fullName" to staff.fullName.ifBlank { "Stylist" }.take(100),
            "email" to staff.email.trim().lowercase(Locale.US).take(120),
            "phone" to staff.phone.take(30),
            "specialization" to staff.specialization.ifBlank { "Beauty Specialist" }.take(120),
            "experienceYears" to staff.experienceYears.coerceIn(0, 60),
            "gender" to staff.gender.ifBlank { "Female" }.take(30),
            "isApproved" to staff.isApproved,
            "isAvailable" to staff.isAvailable,
            "rating" to staff.rating.toDouble().coerceIn(0.0, 5.0),
            "reviewsCount" to staff.reviewsCount.coerceAtLeast(0),
            "staffUid" to "",
            "salonId" to staff.salonId.coerceAtLeast(1L),
            "createdByUid" to uid,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    private fun buildOfferPayload(offer: OfferCoupon, uid: String, docId: String): Map<String, Any> {
        return mapOf(
            "offerKey" to docId,
            "numericId" to offer.id.coerceAtLeast(1L),
            "code" to offer.code.trim().uppercase(Locale.US).ifBlank { "OFFER10" }.take(24),
            "title" to offer.title.ifBlank { "Special Offer" }.take(120),
            "discountPercent" to offer.discountPercent.coerceIn(1, 90),
            "category" to offer.category.ifBlank { "All" }.take(50),
            "validTill" to offer.validTill.take(60),
            "minSpend" to offer.minSpend.coerceIn(0.0, 500000.0),
            "description" to offer.description.take(500),
            "isActive" to offer.isActive,
            "createdByUid" to uid,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    private fun buildSettingsPayload(settings: ParlourSettings): Map<String, Any> {
        val normalizedAdminEmails = (settings.adminEmails + DEFAULT_ADMIN_EMAILS)
            .map { it.trim().lowercase(Locale.US) }
            .filter { it.length >= 5 && it.contains("@") }
            .distinct()
            .take(10)
        return mapOf(
            "parlourName" to settings.parlourName.ifBlank { "Khushi Beauty Parlour" }.take(120),
            "businessHours" to settings.businessHours.ifBlank { "10:00 AM - 8:00 PM" }.take(80),
            "whatsappNumber" to settings.whatsappNumber.take(30),
            "simpleAdminName" to settings.simpleAdminName.ifBlank { "Mummy (Admin)" }.take(80),
            "adminKey" to settings.adminKey.ifBlank { ADMIN_DEFAULT_KEY }.take(40),
            "superAdminKey" to settings.superAdminKey.ifBlank { SUPER_ADMIN_DEFAULT_KEY }.take(40),
            "isSimpleAdminEnabled" to settings.isSimpleAdminEnabled,
            "isPinTestingEnabled" to settings.isPinTestingEnabled,
            "adminLoginPhone" to settings.adminLoginPhone.filter { it.isDigit() }.takeLast(10),
            "adminPasswordHash" to settings.adminPasswordHash.take(180),
            "superAdminLoginPhone" to settings.superAdminLoginPhone.filter { it.isDigit() }.takeLast(10),
            "superAdminPasswordHash" to settings.superAdminPasswordHash.take(180),
            "allowAdminCancelBooking" to settings.allowAdminCancelBooking,
            "allowAdminCollectPayment" to settings.allowAdminCollectPayment,
            "adminEmails" to normalizedAdminEmails,
            "aboutBio" to settings.aboutBio.take(600),
            "parlourAddress" to settings.parlourAddress.take(250),
            "parlourMapsUrl" to settings.parlourMapsUrl.take(500),
            "googleBusinessEmail" to settings.googleBusinessEmail.trim().lowercase(Locale.US).ifBlank { BOOTSTRAPPED_ADMIN_EMAIL }.take(120),
            "googleBusinessProfileUrl" to settings.googleBusinessProfileUrl.take(500),
            "googleReviewUrl" to settings.googleReviewUrl.take(500),
            "enableGoogleReviewPrompt" to settings.enableGoogleReviewPrompt,
            "isGoogleBusinessLinked" to settings.isGoogleBusinessLinked,
            "parlourUpiId" to settings.parlourUpiId.trim().take(100),
            "appDownloadUrl" to settings.appDownloadUrl.trim().take(500),
            "brandLogoBase64" to settings.brandLogoBase64.take(220_000),
            "brandBannerBase64" to settings.brandBannerBase64.take(300_000),
            "instagramUrl" to settings.instagramUrl.trim().take(300),
            "facebookUrl" to settings.facebookUrl.trim().take(300),
            "websiteUrl" to settings.websiteUrl.trim().take(300),
            "themeAccentHex" to settings.themeAccentHex.trim().ifBlank { "#C2185B" }.take(16),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    suspend fun saveParlourBrandSettings(
        settings: ParlourSettings,
        auditLog: AuditLogEntry
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val settingsRef = db.collection(COLLECTION_PARLOUR_SETTINGS).document(DOC_PARLOUR_MAIN)
        val logRef = db.collection(COLLECTION_AUDIT_LOGS)
            .document("LOG_${auditLog.id}_${UUID.randomUUID().toString().take(8)}")
        return try {
            val batch = db.batch()
            val brandFields = mapOf<String, Any>(
                "parlourName" to settings.parlourName.ifBlank { "Khushi Beauty Parlour" }.take(120),
                "businessHours" to settings.businessHours.ifBlank { "10:00 AM - 8:00 PM" }.take(80),
                "whatsappNumber" to settings.whatsappNumber.take(30),
                "simpleAdminName" to settings.simpleAdminName.ifBlank { "Mummy (Admin)" }.take(80),
                "aboutBio" to settings.aboutBio.take(600),
                "parlourAddress" to settings.parlourAddress.take(250),
                "parlourMapsUrl" to settings.parlourMapsUrl.take(500),
                "googleBusinessEmail" to settings.googleBusinessEmail.trim().lowercase(Locale.US).ifBlank { BOOTSTRAPPED_ADMIN_EMAIL }.take(120),
                "googleBusinessProfileUrl" to settings.googleBusinessProfileUrl.take(500),
                "googleReviewUrl" to settings.googleReviewUrl.take(500),
                "enableGoogleReviewPrompt" to settings.enableGoogleReviewPrompt,
                "isGoogleBusinessLinked" to settings.isGoogleBusinessLinked,
                "parlourUpiId" to settings.parlourUpiId.trim().take(100),
                "appDownloadUrl" to settings.appDownloadUrl.trim().take(500),
                "brandLogoBase64" to settings.brandLogoBase64.take(220_000),
                "brandBannerBase64" to settings.brandBannerBase64.take(300_000),
                "instagramUrl" to settings.instagramUrl.trim().take(300),
                "facebookUrl" to settings.facebookUrl.trim().take(300),
                "websiteUrl" to settings.websiteUrl.trim().take(300),
                "themeAccentHex" to settings.themeAccentHex.trim().ifBlank { "#C2185B" }.take(16),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isSuperAdminTokenCaller()) {
                batch.set(settingsRef, buildSettingsPayload(settings))
            } else {
                batch.update(settingsRef, brandFields)
            }
            batch.set(logRef, buildAuditPayload(auditLog, uid))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, settingsRef.path)
            Result.failure(e)
        }
    }

    private fun buildAuditPayload(entry: AuditLogEntry, uid: String): Map<String, Any> {
        return mapOf(
            "userId" to uid,
            "numericId" to entry.id.coerceAtLeast(1L),
            "actionType" to entry.actionType.ifBlank { "EVENT" }.take(60),
            "actorRole" to entry.actorRole.ifBlank { "System" }.take(80),
            "title" to entry.title.ifBlank { "Audit Event" }.take(120),
            "details" to entry.details.take(500),
            "timestampLabel" to entry.timestamp.take(60),
            "createdAt" to FieldValue.serverTimestamp()
        )
    }

    // --- Cosmetics Shop Products, Orders & Staff Onboarding ---

    suspend fun seedProductsIfEmpty(defaults: List<ShopProduct>): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (!isAdminCaller()) return Result.success(Unit)
        return try {
            val existing = db.collection(COLLECTION_PRODUCTS).whereEqualTo("isActive", true).limit(1).get().await()
            if (!existing.isEmpty) return Result.success(Unit)
            val batch = db.batch()
            defaults.forEach { prod ->
                val docId = "product_${prod.id}"
                val docRef = db.collection(COLLECTION_PRODUCTS).document(docId)
                productDocIdByNumericId[prod.id] = docId
                batch.set(docRef, buildProductPayload(prod, uid))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, COLLECTION_PRODUCTS)
            Result.failure(e)
        }
    }

    suspend fun addProduct(product: ShopProduct, auditLog: AuditLogEntry): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docId = "product_${product.id}"
        val prodRef = db.collection(COLLECTION_PRODUCTS).document(docId)
        val logRef = db.collection(COLLECTION_AUDIT_LOGS)
            .document("LOG_${auditLog.id}_${UUID.randomUUID().toString().take(8)}")
        return try {
            val batch = db.batch()
            batch.set(prodRef, buildProductPayload(product, uid))
            batch.set(logRef, buildAuditPayload(auditLog, uid))
            batch.commit().await()
            productDocIdByNumericId[product.id] = docId
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, prodRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateProduct(product: ShopProduct, auditLog: AuditLogEntry): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docId = productDocIdByNumericId[product.id] ?: "product_${product.id}"
        val prodRef = db.collection(COLLECTION_PRODUCTS).document(docId)
        val logRef = db.collection(COLLECTION_AUDIT_LOGS)
            .document("LOG_${auditLog.id}_${UUID.randomUUID().toString().take(8)}")
        val updates = mapOf(
            "name" to product.name.ifBlank { "Cosmetic Product" }.take(120),
            "category" to product.category.ifBlank { "Skincare" }.take(50),
            "description" to product.description.take(500),
            "sizeLabel" to product.sizeLabel.take(60),
            "price" to product.price.coerceIn(1.0, 500000.0),
            "originalPrice" to maxOf(product.originalPrice, product.price).coerceIn(1.0, 500000.0),
            "inStock" to product.inStock,
            "isBestseller" to product.isBestseller,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            val batch = db.batch()
            batch.update(prodRef, updates)
            batch.set(logRef, buildAuditPayload(auditLog, uid))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, prodRef.path)
            Result.failure(e)
        }
    }

    suspend fun createOrderAndLogAudit(order: ShopOrder, auditLog: AuditLogEntry): Result<ShopOrder> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val orderDocId = "order_${order.id}_${UUID.randomUUID().toString().take(8)}"
        val logDocId = "LOG_${auditLog.id}_${UUID.randomUUID().toString().take(8)}"
        val orderRef = db.collection(COLLECTION_ORDERS).document(orderDocId)
        val logRef = db.collection(COLLECTION_AUDIT_LOGS).document(logDocId)
        val payload = mapOf(
            "userId" to uid,
            "numericId" to order.id,
            "orderRef" to order.orderRef,
            "customerId" to order.customerId,
            "customerName" to order.customerName.ifBlank { "Customer" }.take(100),
            "customerPhone" to order.customerPhone.take(30),
            "itemsSummary" to order.itemsSummary.ifBlank { "Cosmetics Order" }.take(500),
            "itemCount" to order.itemCount.coerceIn(1, 100),
            "totalAmount" to order.totalAmount.coerceIn(0.0, 500000.0),
            "fulfillmentMethod" to order.fulfillmentMethod.name,
            "deliveryAddress" to order.deliveryAddress.take(300),
            "paymentMethod" to order.paymentMethod.take(30),
            "paymentStatus" to order.paymentStatus.name,
            "status" to OrderStatus.PLACED.name,
            "createdAtLabel" to order.createdAt.take(60),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            val batch = db.batch()
            batch.set(orderRef, payload)
            batch.set(logRef, buildAuditPayload(auditLog, uid))
            batch.commit().await()
            orderDocIdByNumericId[order.id] = orderDocId
            Result.success(order)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, orderRef.path)
            Result.failure(e)
        }
    }

    suspend fun createStaffRequest(
        request: StaffRegistrationRequest,
        auditLog: AuditLogEntry
    ): Result<StaffRegistrationRequest> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val reqDocId = "req_${request.id}_${UUID.randomUUID().toString().take(8)}"
        val reqRef = db.collection(COLLECTION_STAFF_REQUESTS).document(reqDocId)
        val logRef = db.collection(COLLECTION_AUDIT_LOGS)
            .document("LOG_${auditLog.id}_${UUID.randomUUID().toString().take(8)}")
        val payload = mapOf(
            "requestedByUid" to uid,
            "numericId" to request.id,
            "fullName" to request.fullName.ifBlank { "Staff Applicant" }.take(100),
            "phone" to request.phone.take(20),
            "passwordHash" to request.passwordHash,
            "adminOtp" to request.adminOtp,
            "status" to StaffRequestStatus.PENDING.name,
            "createdAtLabel" to request.createdAt.take(60),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            val batch = db.batch()
            batch.set(reqRef, payload)
            batch.set(logRef, buildAuditPayload(auditLog, uid))
            batch.commit().await()
            staffRequestDocIdByNumericId[request.id] = reqDocId
            Result.success(request)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, reqRef.path)
            Result.failure(e)
        }
    }

    suspend fun verifyStaffRequestAndCreateStaffUser(
        requestId: Long,
        staffUser: StaffUserAccount,
        auditLog: AuditLogEntry
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val reqDocId = staffRequestDocIdByNumericId[requestId]
            ?: runCatching {
                db.collection(COLLECTION_STAFF_REQUESTS)
                    .whereEqualTo("numericId", requestId)
                    .limit(1)
                    .get()
                    .await()
                    .documents
                    .firstOrNull()
                    ?.id
            }.getOrNull()

        val staffDocId = "staff_${staffUser.id}_${staffUser.phone.filter { it.isDigit() }.takeLast(10)}"
        val staffRef = db.collection(COLLECTION_STAFF_USERS).document(staffDocId)
        val logRef = db.collection(COLLECTION_AUDIT_LOGS)
            .document("LOG_${auditLog.id}_${UUID.randomUUID().toString().take(8)}")
        val staffPayload = mapOf(
            "userId" to uid,
            "numericId" to staffUser.id,
            "fullName" to staffUser.fullName.ifBlank { "Parlour Staff" }.take(100),
            "phone" to staffUser.phone.take(20),
            "passwordHash" to staffUser.passwordHash,
            "verified" to true,
            "specialization" to staffUser.specialization.ifBlank { "Beautician & Stylist" }.take(100),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            val batch = db.batch()
            if (reqDocId != null) {
                batch.update(
                    db.collection(COLLECTION_STAFF_REQUESTS).document(reqDocId),
                    mapOf(
                        "status" to StaffRequestStatus.VERIFIED.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.set(staffRef, staffPayload)
            batch.set(logRef, buildAuditPayload(auditLog, uid))
            batch.commit().await()
            staffUserDocIdByNumericId[staffUser.id] = staffDocId
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, staffRef.path)
            Result.failure(e)
        }
    }

    private fun buildProductPayload(product: ShopProduct, uid: String): Map<String, Any> {
        return mapOf(
            "numericId" to product.id.coerceAtLeast(1L),
            "name" to product.name.ifBlank { "Cosmetic Product" }.take(120),
            "category" to product.category.ifBlank { "Skincare" }.take(50),
            "description" to product.description.take(500),
            "sizeLabel" to product.sizeLabel.take(60),
            "price" to product.price.coerceIn(1.0, 500000.0),
            "originalPrice" to maxOf(product.originalPrice, product.price).coerceIn(1.0, 500000.0),
            "inStock" to product.inStock,
            "isBestseller" to product.isBestseller,
            "isActive" to true,
            "imageUrl" to product.imageUrl.take(500),
            "imageRes" to product.imageRes.coerceAtLeast(0),
            "createdByUid" to uid,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    private fun logFlowErrorIfSignedIn(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }

    companion object {
        const val COLLECTION_CUSTOMERS = "customers"
        const val COLLECTION_STAFF = "staff"
        const val COLLECTION_SERVICES = "services"
        const val COLLECTION_BOOKINGS = "bookings"
        const val COLLECTION_REVIEWS = "reviews"
        const val COLLECTION_OFFERS = "offers"
        const val COLLECTION_PARLOUR_SETTINGS = "parlourSettings"
        const val DOC_PARLOUR_MAIN = "parlour_main"
        const val COLLECTION_AUDIT_LOGS = "auditLogs"
        const val COLLECTION_ADMINS = "admins"
        const val COLLECTION_PRODUCTS = "products"
        const val COLLECTION_ORDERS = "orders"
        const val COLLECTION_STAFF_REQUESTS = "staffRequests"
        const val COLLECTION_STAFF_USERS = "staffUsers"
        const val COLLECTION_GALLERY_PHOTOS = "galleryPhotos"
    }
}
