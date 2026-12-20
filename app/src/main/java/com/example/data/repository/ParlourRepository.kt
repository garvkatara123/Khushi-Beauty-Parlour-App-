package com.example.data.repository

import android.content.Context
import com.example.data.api.CreateBookingRequest
import com.example.data.api.CustomerRegisterRequest
import com.example.data.api.CustomerUpdateRequest
import com.example.data.api.LoginRequest
import com.example.data.api.RetrofitClient
import com.example.data.persistence.LocalParlourStorage
import com.example.data.persistence.SharedPreferencesParlourStore
import com.example.domain.model.AdminMetrics
import com.example.domain.model.AiLook
import com.example.domain.model.AuditLogEntry
import com.example.domain.model.BeautyHistoryEntry
import com.example.domain.model.Booking
import com.example.domain.model.BookingStatus
import com.example.domain.model.CommissionRecord
import com.example.domain.model.Customer
import com.example.domain.model.FulfillmentMethod
import com.example.domain.model.GalleryPhoto
import com.example.domain.model.InventoryItem
import com.example.domain.model.MehndiDesign
import com.example.domain.model.NotificationItem
import com.example.domain.model.OfferCoupon
import com.example.notifications.ParlourNotificationHelper
import com.example.domain.model.OrderStatus
import com.example.domain.model.ParlourSettings
import com.example.domain.model.PaymentMethod
import com.example.domain.model.PaymentRecord
import com.example.domain.model.PaymentStatus
import com.example.domain.model.PlatformMetrics
import com.example.domain.model.RewardOffer
import com.example.domain.model.Salon
import com.example.domain.model.SalonBranch
import com.example.domain.model.SalonPartnerApplication
import com.example.domain.model.ServiceItem
import com.example.domain.model.ShopOrder
import com.example.domain.model.ShopProduct
import com.example.domain.model.CartItem
import com.example.domain.model.StaffMember
import com.example.domain.model.StaffRegistrationRequest
import com.example.domain.model.StaffRequestStatus
import com.example.domain.model.StaffUserAccount
import com.example.domain.model.SubscriptionPlan
import com.example.data.firebase.FirestoreParlourDataSource
import com.example.data.firebase.toFriendlyFirestoreMessage
import com.example.domain.model.TimeSlot
import com.example.domain.model.UserRole
import com.example.R
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

class ParlourRepository private constructor() {

    // Current session
    private val _currentRole = MutableStateFlow(UserRole.CUSTOMER)
    val currentRole: StateFlow<UserRole> = _currentRole.asStateFlow()

    private val _currentCustomer = MutableStateFlow<Customer?>(null)
    val currentCustomer: StateFlow<Customer?> = _currentCustomer.asStateFlow()

    private val _currentStaff = MutableStateFlow<StaffMember?>(null)
    val currentStaff: StateFlow<StaffMember?> = _currentStaff.asStateFlow()

    private val _staffClockTimestamp = MutableStateFlow<String?>("09:30 AM")
    val staffClockTimestamp: StateFlow<String?> = _staffClockTimestamp.asStateFlow()

    private val _isDemoMode = MutableStateFlow(true)
    val isDemoMode: StateFlow<Boolean> = _isDemoMode.asStateFlow()

    // Datasets
    private val _services = MutableStateFlow<List<ServiceItem>>(emptyList())
    val services: StateFlow<List<ServiceItem>> = _services.asStateFlow()

    private val _staffList = MutableStateFlow<List<StaffMember>>(emptyList())
    val staffList: StateFlow<List<StaffMember>> = _staffList.asStateFlow()

    private val _bookings = MutableStateFlow<List<Booking>>(emptyList())
    val bookings: StateFlow<List<Booking>> = _bookings.asStateFlow()

    private val _payments = MutableStateFlow<List<PaymentRecord>>(emptyList())
    val payments: StateFlow<List<PaymentRecord>> = _payments.asStateFlow()

    private val _notifications = MutableStateFlow<List<NotificationItem>>(emptyList())
    val notifications: StateFlow<List<NotificationItem>> = _notifications.asStateFlow()

    private val _inventory = MutableStateFlow<List<InventoryItem>>(emptyList())
    val inventory: StateFlow<List<InventoryItem>> = _inventory.asStateFlow()

    private val _customers = MutableStateFlow<List<Customer>>(emptyList())
    val customers: StateFlow<List<Customer>> = _customers.asStateFlow()

    // Multi-tenant SaaS & Marketplace State
    private val _salons = MutableStateFlow<List<Salon>>(emptyList())
    val salons: StateFlow<List<Salon>> = _salons.asStateFlow()

    private val _activeSalon = MutableStateFlow<Salon?>(null)
    val activeSalon: StateFlow<Salon?> = _activeSalon.asStateFlow()

    private val _subscriptionPlans = MutableStateFlow<List<SubscriptionPlan>>(emptyList())
    val subscriptionPlans: StateFlow<List<SubscriptionPlan>> = _subscriptionPlans.asStateFlow()

    private val _commissionRecords = MutableStateFlow<List<CommissionRecord>>(emptyList())
    val commissionRecords: StateFlow<List<CommissionRecord>> = _commissionRecords.asStateFlow()

    private val _platformMetrics = MutableStateFlow(PlatformMetrics())
    val platformMetrics: StateFlow<PlatformMetrics> = _platformMetrics.asStateFlow()

    private val _partnerApplications = MutableStateFlow<List<SalonPartnerApplication>>(emptyList())
    val partnerApplications: StateFlow<List<SalonPartnerApplication>> = _partnerApplications.asStateFlow()

    // AI Virtual Try-On & Customer Experience StateFlows
    private val _aiLooks = MutableStateFlow<List<AiLook>>(emptyList())
    val aiLooks: StateFlow<List<AiLook>> = _aiLooks.asStateFlow()

    private val _savedLookIds = MutableStateFlow<Set<Long>>(setOf(1L, 3L))
    val savedLookIds: StateFlow<Set<Long>> = _savedLookIds.asStateFlow()

    private val _mehndiDesigns = MutableStateFlow<List<MehndiDesign>>(emptyList())
    val mehndiDesigns: StateFlow<List<MehndiDesign>> = _mehndiDesigns.asStateFlow()

    private val _savedMehndiIds = MutableStateFlow<Set<Long>>(setOf(101L, 103L))
    val savedMehndiIds: StateFlow<Set<Long>> = _savedMehndiIds.asStateFlow()

    private val _rewardPoints = MutableStateFlow(1250)
    val rewardPoints: StateFlow<Int> = _rewardPoints.asStateFlow()

    private val _rewardOffers = MutableStateFlow<List<RewardOffer>>(emptyList())
    val rewardOffers: StateFlow<List<RewardOffer>> = _rewardOffers.asStateFlow()

    private val _offerCoupons = MutableStateFlow<List<OfferCoupon>>(emptyList())
    val offerCoupons: StateFlow<List<OfferCoupon>> = _offerCoupons.asStateFlow()

    private val _beautyHistory = MutableStateFlow<List<BeautyHistoryEntry>>(emptyList())
    val beautyHistory: StateFlow<List<BeautyHistoryEntry>> = _beautyHistory.asStateFlow()

    // Super Admin Settings & Audit Log + Persistent Storage
    private val _parlourSettings = MutableStateFlow(ParlourSettings())
    val parlourSettings: StateFlow<ParlourSettings> = _parlourSettings.asStateFlow()

    private val _auditLogs = MutableStateFlow<List<AuditLogEntry>>(emptyList())
    val auditLogs: StateFlow<List<AuditLogEntry>> = _auditLogs.asStateFlow()

    // Cosmetics Shop & Staff OTP Onboarding StateFlows
    private val _products = MutableStateFlow<List<ShopProduct>>(emptyList())
    val products: StateFlow<List<ShopProduct>> = _products.asStateFlow()

    private val _cartItems = MutableStateFlow<List<CartItem>>(emptyList())
    val cartItems: StateFlow<List<CartItem>> = _cartItems.asStateFlow()

    private val _orders = MutableStateFlow<List<ShopOrder>>(emptyList())
    val orders: StateFlow<List<ShopOrder>> = _orders.asStateFlow()

    private val _staffRequests = MutableStateFlow<List<StaffRegistrationRequest>>(emptyList())
    val staffRequests: StateFlow<List<StaffRegistrationRequest>> = _staffRequests.asStateFlow()

    private val _staffUsers = MutableStateFlow<List<StaffUserAccount>>(emptyList())
    val staffUsers: StateFlow<List<StaffUserAccount>> = _staffUsers.asStateFlow()

    private val _reviews = MutableStateFlow<List<com.example.domain.model.BookingReview>>(emptyList())
    val reviews: StateFlow<List<com.example.domain.model.BookingReview>> = _reviews.asStateFlow()

    private val _galleryPhotos = MutableStateFlow<List<GalleryPhoto>>(emptyList())
    val galleryPhotos: StateFlow<List<GalleryPhoto>> = _galleryPhotos.asStateFlow()

    private var appContext: Context? = null
    private var localStorage: LocalParlourStorage? = null
    private var firestoreDataSource: FirestoreParlourDataSource? = null
    private var firestoreScope: CoroutineScope? = null
    private var roleScopedSyncScope: CoroutineScope? = null
    private var publicServicesScope: CoroutineScope? = null

    private val _firestoreSyncError = MutableStateFlow<String?>(null)
    val firestoreSyncError: StateFlow<String?> = _firestoreSyncError.asStateFlow()

    private val _isFirestoreSyncActive = MutableStateFlow(false)
    val isFirestoreSyncActive: StateFlow<Boolean> = _isFirestoreSyncActive.asStateFlow()

    private val _cloudUserEmail = MutableStateFlow<String?>(null)
    val cloudUserEmail: StateFlow<String?> = _cloudUserEmail.asStateFlow()

    init {
        loadInitialMockData()
    }

    fun initPersistence(context: Context) {
        appContext = context.applicationContext
        ParlourNotificationHelper.ensureChannel(context.applicationContext)
        if (localStorage == null) {
            attachStorage(LocalParlourStorage(SharedPreferencesParlourStore(context)))
        }
    }

    fun attachStorage(storage: LocalParlourStorage) {
        localStorage = storage
        storage.loadBookings()?.let { _bookings.value = it } ?: storage.saveBookings(_bookings.value)
        storage.loadServices()?.let { loadedServices ->
            val upgraded = ensureMehndiCatalogueSeeded(loadedServices)
            _services.value = upgraded
            if (upgraded.size != loadedServices.size) {
                storage.saveServices(upgraded)
            }
        } ?: storage.saveServices(_services.value)
        storage.loadOffers()?.let { _offerCoupons.value = it } ?: storage.saveOffers(_offerCoupons.value)
        storage.loadAuditLogs()?.let { _auditLogs.value = it } ?: storage.saveAuditLogs(_auditLogs.value)
        storage.loadProducts()?.let { _products.value = it } ?: storage.saveProducts(_products.value)
        storage.loadOrders()?.let { _orders.value = it } ?: storage.saveOrders(_orders.value)
        storage.loadStaffRequests()?.let { _staffRequests.value = it } ?: storage.saveStaffRequests(_staffRequests.value)
        storage.loadStaffUsers()?.let { users ->
            _staffUsers.value = users
            syncStaffMembersFromAccounts(users)
        } ?: storage.saveStaffUsers(_staffUsers.value)
        storage.loadReviews()?.let { _reviews.value = it } ?: storage.saveReviews(_reviews.value)
        storage.loadNotifications()?.let { savedNotifs ->
            if (savedNotifs.isNotEmpty()) _notifications.value = savedNotifs
        } ?: storage.saveNotifications(_notifications.value)
        storage.loadGalleryPhotos()?.let { savedPhotos ->
            if (savedPhotos.isNotEmpty()) _galleryPhotos.value = savedPhotos
        } ?: storage.saveGalleryPhotos(_galleryPhotos.value)
        storage.loadCustomers()?.let { savedCustomers ->
            if (savedCustomers.isNotEmpty()) {
                val sanitized = deduplicateCustomers(
                    savedCustomers.map { it.copy(address = sanitizeCustomerAddress(it.address)) }
                )
                _customers.value = sanitized
                if (sanitized != savedCustomers) {
                    storage.saveCustomers(sanitized)
                }
            }
        } ?: storage.saveCustomers(_customers.value)

        val savedActiveProfile = storage.loadActiveCustomerProfile()?.let {
            it.copy(address = sanitizeCustomerAddress(it.address))
        }
        if (savedActiveProfile != null && savedActiveProfile.accountStatus != "GUEST") {
            val digits10 = savedActiveProfile.phone.filter { it.isDigit() }.takeLast(10)
            val matched = _customers.value.firstOrNull { cust ->
                (digits10.length == 10 && cust.phone.filter { ch -> ch.isDigit() }.takeLast(10) == digits10) ||
                    (isValidCustomerEmail(savedActiveProfile.email) && cust.email.equals(savedActiveProfile.email, ignoreCase = true))
            }
            val restored = if (matched != null) {
                mergeCustomers(preferred = savedActiveProfile, fallback = matched).copy(accountStatus = "ACTIVE")
            } else {
                savedActiveProfile.copy(accountStatus = "ACTIVE")
            }
            upsertCustomerLocally(restored, setAsActive = true)
            _currentRole.value = UserRole.CUSTOMER
        } else {
            storage.loadActiveCustomerPhone()?.let { savedPhone ->
                val digits10 = savedPhone.filter { it.isDigit() }.takeLast(10)
                val matched = _customers.value.firstOrNull {
                    digits10.length == 10 && it.phone.filter { ch -> ch.isDigit() }.takeLast(10) == digits10
                }
                if (matched != null) {
                    val active = matched.copy(
                        address = sanitizeCustomerAddress(matched.address),
                        accountStatus = "ACTIVE"
                    )
                    upsertCustomerLocally(active, setAsActive = true)
                    _currentRole.value = UserRole.CUSTOMER
                }
            }
        }
        storage.loadSettings()?.let { savedSettings ->
            _parlourSettings.value = savedSettings
            syncSalonFromSettings(savedSettings)
        } ?: storage.saveSettings(_parlourSettings.value)
        storage.loadConnectedCloudEmail()?.takeIf { it.isNotBlank() }?.let { savedCloudEmail ->
            if (firestoreDataSource == null || _cloudUserEmail.value.isNullOrBlank()) {
                _cloudUserEmail.value = savedCloudEmail
            }
        }
    }

    fun sanitizeCustomerAddress(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return ""
        val lower = trimmed.lowercase(Locale.US)
        return if (
            lower == "khushi beauty parlour" ||
            lower == "khushi beauty parlour, hathras" ||
            lower == "khushi beauty parlour hathras"
        ) {
            ""
        } else {
            trimmed
        }
    }

    fun isValidCustomerEmail(email: String): Boolean {
        val trimmed = email.trim().lowercase(Locale.US)
        if (trimmed.length < 5 || trimmed.contains(" ")) return false
        if (trimmed == "guest@khushibeauty.com" || trimmed == "customer@khushibeauty.com") return false
        val atIdx = trimmed.indexOf('@')
        if (atIdx <= 0) return false
        val domain = trimmed.substring(atIdx + 1)
        val dotIdx = domain.lastIndexOf('.')
        return dotIdx > 0 && dotIdx < domain.length - 1
    }

    fun isCustomerProfileComplete(customer: Customer? = _currentCustomer.value): Boolean {
        if (customer == null || customer.accountStatus == "GUEST") return false
        val nameOk = customer.fullName.trim().length >= 2 &&
            !customer.fullName.trim().equals("Guest", ignoreCase = true) &&
            !customer.fullName.trim().equals("Customer", ignoreCase = true)
        val phone10 = customer.phone.filter { it.isDigit() }.takeLast(10)
        val phoneOk = phone10.length == 10
        val emailOk = isValidCustomerEmail(customer.email)
        return nameOk && phoneOk && emailOk
    }

    fun hasCompleteCustomerProfileForPhone(phone: String): Boolean {
        val digits10 = phone.filter { it.isDigit() }.takeLast(10)
        if (digits10.length != 10) return false
        val matched = _customers.value.firstOrNull { cust ->
            cust.phone.filter { it.isDigit() }.takeLast(10) == digits10 &&
                cust.accountStatus != "GUEST"
        } ?: return false
        return isCustomerProfileComplete(matched)
    }

    fun isMehndiService(service: ServiceItem): Boolean {
        return service.category.contains("mehndi", ignoreCase = true) ||
            service.category.contains("mehandi", ignoreCase = true) ||
            service.name.contains("mehndi", ignoreCase = true) ||
            service.name.contains("mehandi", ignoreCase = true)
    }

    fun containsMehndiService(services: List<ServiceItem>): Boolean =
        services.any { isMehndiService(it) }

    private fun mergeCustomers(preferred: Customer, fallback: Customer): Customer {
        val resolvedName = preferred.fullName.trim()
            .takeIf { it.length >= 2 && !it.equals("Guest", true) && !it.equals("Customer", true) }
            ?: fallback.fullName.trim()
                .takeIf { it.length >= 2 && !it.equals("Guest", true) }
            ?: preferred.fullName.ifBlank { fallback.fullName }

        val resolvedEmail = preferred.email.trim().takeIf { isValidCustomerEmail(it) }
            ?: fallback.email.trim().takeIf { isValidCustomerEmail(it) }
            ?: preferred.email.trim().ifBlank { fallback.email.trim() }

        val prefDigits = preferred.phone.filter { it.isDigit() }.takeLast(10)
        val fbDigits = fallback.phone.filter { it.isDigit() }.takeLast(10)
        val resolvedPhone = when {
            prefDigits.length == 10 -> preferred.phone.trim()
            fbDigits.length == 10 -> fallback.phone.trim()
            else -> preferred.phone.trim().ifBlank { fallback.phone.trim() }
        }

        val resolvedAddress = sanitizeCustomerAddress(preferred.address).ifBlank {
            sanitizeCustomerAddress(fallback.address)
        }

        val earliestCreatedAt = listOf(preferred.createdAt.trim(), fallback.createdAt.trim())
            .filter { it.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) }
            .minOrNull()
            ?: preferred.createdAt.ifBlank { fallback.createdAt }

        return preferred.copy(
            id = if (preferred.id > 0L) preferred.id else fallback.id.coerceAtLeast(1L),
            fullName = resolvedName,
            email = resolvedEmail,
            phone = resolvedPhone,
            address = resolvedAddress,
            gender = preferred.gender.ifBlank { fallback.gender.ifBlank { "Female" } },
            dateOfBirth = preferred.dateOfBirth.ifBlank { fallback.dateOfBirth },
            createdAt = earliestCreatedAt,
            customerKey = preferred.customerKey.ifBlank { fallback.customerKey },
            notes = preferred.notes.trim().ifBlank { fallback.notes.trim() }
        )
    }

    fun deduplicateCustomers(list: List<Customer>): List<Customer> {
        val result = mutableListOf<Customer>()
        for (raw in list) {
            val sanitized = raw.copy(
                email = raw.email.trim(),
                address = sanitizeCustomerAddress(raw.address)
            )
            val digits10 = sanitized.phone.filter { it.isDigit() }.takeLast(10)
            val emailLower = sanitized.email.lowercase(Locale.US)
            val existingIdx = result.indexOfFirst { existing ->
                val exDigits10 = existing.phone.filter { it.isDigit() }.takeLast(10)
                val exEmail = existing.email.trim().lowercase(Locale.US)
                (sanitized.customerKey.isNotBlank() && existing.customerKey == sanitized.customerKey) ||
                    (digits10.length == 10 && exDigits10 == digits10) ||
                    (emailLower.isNotBlank() && exEmail == emailLower) ||
                    (sanitized.id > 0L && existing.id == sanitized.id && digits10.isEmpty() && emailLower.isEmpty())
            }
            if (existingIdx >= 0) {
                result[existingIdx] = mergeCustomers(preferred = result[existingIdx], fallback = sanitized)
            } else {
                result.add(sanitized)
            }
        }
        return result
    }

    private var notificationPromptCompletedMemory: Boolean = false

    fun isNotificationPromptCompleted(): Boolean {
        return localStorage?.isNotificationPromptCompleted() ?: notificationPromptCompletedMemory
    }

    fun markNotificationPromptCompleted() {
        notificationPromptCompletedMemory = true
        localStorage?.saveNotificationPromptCompleted(true)
    }

    private fun ensureMehndiCatalogueSeeded(existing: List<ServiceItem>): List<ServiceItem> {
        val extraMehndi = defaultExtraMehndiServices()
        val existingIds = existing.map { it.id }.toSet()
        val missing = extraMehndi.filter { it.id !in existingIds }
        return if (missing.isEmpty()) existing else existing + missing
    }

    private fun defaultExtraMehndiServices(): List<ServiceItem> = listOf(
        ServiceItem(
            id = 111L,
            name = "Half Hand Festive Mehndi",
            category = "Mehndi",
            description = "Elegant half hand mehndi design with lotus motifs, delicate jaali & finger tips — ideal for Teej, Karwa Chauth & family functions.",
            durationMinutes = 60,
            price = 1199.0,
            originalPrice = 1599.0,
            rating = 4.8f,
            reviewsCount = 54,
            eligibleStaffIds = listOf(2L, 3L),
            isPopular = true,
            isTrending = false,
            inclusions = listOf("Both hands up to wrist", "Organic dark-stain henna", "Lotus & floral cuffs"),
            imageRes = R.drawable.bridal_look_1
        ),
        ServiceItem(
            id = 112L,
            name = "Bharma Traditional Mehndi",
            category = "Mehndi",
            description = "Dense traditional Bharma (Bhrema) full coverage mehndi with paisley, jharokha & fine bridal fillings for deep rich maroon colour.",
            durationMinutes = 120,
            price = 1999.0,
            originalPrice = 2599.0,
            rating = 4.9f,
            reviewsCount = 78,
            eligibleStaffIds = listOf(2L, 3L),
            isPopular = true,
            isTrending = true,
            inclusions = listOf("Dense Bharma pattern", "Both front & back hands", "Clove-eucalyptus aftercare"),
            imageRes = R.drawable.bridal_look_2
        ),
        ServiceItem(
            id = 113L,
            name = "Royal Bharma Full Hand Bridal Mehndi",
            category = "Mehndi",
            description = "Signature luxury Full Hand Bharma Bridal Mehndi up to elbows featuring Dulha-Dulhan portrait, Baraat & custom couple names.",
            durationMinutes = 180,
            price = 3999.0,
            originalPrice = 4999.0,
            rating = 5.0f,
            reviewsCount = 96,
            eligibleStaffIds = listOf(2L, 3L),
            isPopular = true,
            isTrending = true,
            inclusions = listOf("Full hand elbow-length Bharma", "Custom couple portrait & initials", "100% pure Sojat bridal henna", "Free touch-up cone"),
            imageRes = R.drawable.bridal_look_5
        ),
        ServiceItem(
            id = 114L,
            name = "Rica White Chocolate Full Waxing",
            category = "Waxing",
            description = "Gentle Italian Rica white chocolate wax for full arms, full legs & underarms leaving skin silky smooth with zero redness.",
            durationMinutes = 45,
            price = 799.0,
            originalPrice = 1099.0,
            rating = 4.9f,
            reviewsCount = 63,
            eligibleStaffIds = listOf(1L, 2L),
            isPopular = false,
            isTrending = true,
            inclusions = listOf("Full arms & full legs Rica wax", "Underarms gentle wax", "Soothing aloe after-wax gel"),
            imageRes = R.drawable.img_cat_waxing
        ),
        ServiceItem(
            id = 115L,
            name = "Golden Honey Smooth Waxing",
            category = "Waxing",
            description = "Classic warm golden honey wax treatment for arms & legs with tan-removal finish and moisturizing post-wax massage.",
            durationMinutes = 35,
            price = 449.0,
            originalPrice = 599.0,
            rating = 4.7f,
            reviewsCount = 48,
            eligibleStaffIds = listOf(1L, 2L, 3L),
            isPopular = false,
            isTrending = false,
            inclusions = listOf("Full arms & half legs honey wax", "Pre-wax cleansing lotion", "Cooling rose gel"),
            imageRes = R.drawable.img_cat_waxing
        )
    )

    private fun upsertCustomerLocally(customer: Customer, setAsActive: Boolean = false): Customer {
        val sanitized = customer.copy(
            email = customer.email.trim(),
            address = sanitizeCustomerAddress(customer.address)
        )
        val digits10 = sanitized.phone.filter { it.isDigit() }.takeLast(10)
        val emailLower = sanitized.email.lowercase(Locale.US)
        val currentList = _customers.value.toMutableList()
        val existingIdx = currentList.indexOfFirst { existing ->
            (sanitized.id > 0L && existing.id == sanitized.id) ||
                (digits10.length == 10 && existing.phone.filter { it.isDigit() }.takeLast(10) == digits10) ||
                (isValidCustomerEmail(emailLower) && existing.email.equals(emailLower, ignoreCase = true))
        }
        val finalCustomer = if (existingIdx >= 0) {
            val merged = mergeCustomers(preferred = sanitized, fallback = currentList[existingIdx])
            currentList[existingIdx] = merged
            merged
        } else {
            val assignedId = if (sanitized.id > 0L) sanitized.id else ((currentList.maxOfOrNull { it.id } ?: 100L) + 1L)
            val created = sanitized.copy(id = assignedId)
            currentList.add(created)
            created
        }
        _customers.value = currentList
        localStorage?.saveCustomers(currentList)
        if (setAsActive && finalCustomer.accountStatus != "GUEST") {
            _currentCustomer.value = finalCustomer
            localStorage?.saveActiveCustomerProfile(finalCustomer)
            val activeDigits = finalCustomer.phone.filter { it.isDigit() }.takeLast(10)
            if (activeDigits.length == 10) {
                localStorage?.saveActiveCustomerPhone(activeDigits)
            }
        }
        return finalCustomer
    }

    fun attachPublicServicesSync(dataSource: FirestoreParlourDataSource) {
        publicServicesScope?.cancel()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        publicServicesScope = scope
        scope.launch {
            dataSource.observeServices()
                .catch { error ->
                    if (error is CancellationException) throw error
                    // Keep preloaded catalogue if network/offline error occurs for guest
                }
                .collect { liveServices ->
                    if (liveServices.isNotEmpty()) {
                        _services.value = liveServices
                        persistServices()
                    }
                }
        }
        scope.launch {
            dataSource.observeStaff(includeDisabled = false)
                .catch { error ->
                    if (error is CancellationException) throw error
                }
                .collect { liveStaff ->
                    if (liveStaff.isNotEmpty()) {
                        _staffList.value = liveStaff
                    }
                }
        }
        scope.launch {
            dataSource.observeOffers(includePaused = false)
                .catch { error ->
                    if (error is CancellationException) throw error
                }
                .collect { liveOffers ->
                    if (liveOffers.isNotEmpty()) {
                        _offerCoupons.value = liveOffers
                        persistOffers()
                    }
                }
        }
        scope.launch {
            dataSource.observeProducts()
                .catch { error ->
                    if (error is CancellationException) throw error
                }
                .collect { liveProducts ->
                    if (liveProducts.isNotEmpty()) {
                        _products.value = liveProducts
                        persistProducts()
                    }
                }
        }
        scope.launch {
            dataSource.observeGalleryPhotos()
                .catch { error ->
                    if (error is CancellationException) throw error
                }
                .collect { livePhotos ->
                    if (livePhotos.isNotEmpty()) {
                        _galleryPhotos.value = livePhotos
                        persistGalleryPhotos()
                    }
                }
        }
    }

    private fun collectAuthorizedOperatorEmails(extraStaffEmail: String? = null): List<String> {
        val adminEmails = _parlourSettings.value.adminEmails
        val staffEmails = _staffList.value.filter { it.isApproved }.map { it.email }
        return (com.example.data.firebase.DEFAULT_ADMIN_EMAILS + adminEmails + staffEmails + listOfNotNull(extraStaffEmail))
            .map { it.trim().lowercase(Locale.US) }
            .filter { it.contains("@") && it.length >= 5 }
            .distinct()
    }

    /**
     * Non-destructive merge: keeps every cloud booking AND preserves any locally persisted bookings
     * not yet returned in a role-scoped cloud snapshot so data NEVER vanishes when switching profiles.
     */
    internal fun mergeBookings(cloudBookings: List<Booking>, localBookings: List<Booking>): List<Booking> {
        if (cloudBookings.isEmpty()) return localBookings
        val mergedByKey = LinkedHashMap<String, Booking>()
        cloudBookings.forEach { booking ->
            val key = if (booking.id > 0L) "id:${booking.id}" else "ref:${booking.bookingRef}"
            mergedByKey[key] = booking
        }
        localBookings.forEach { local ->
            val key = if (local.id > 0L) "id:${local.id}" else "ref:${local.bookingRef}"
            val existing = mergedByKey[key]
            if (existing == null) {
                mergedByKey[key] = local
            } else {
                var resolved = existing
                if (resolved.notes.isBlank() && local.notes.isNotBlank()) {
                    resolved = resolved.copy(notes = local.notes)
                }
                if (resolved.completedDate.isBlank() && local.completedDate.isNotBlank()) {
                    resolved = resolved.copy(completedDate = local.completedDate)
                }
                mergedByKey[key] = resolved
            }
        }
        return mergedByKey.values.sortedByDescending { it.id }
    }

    /**
     * Non-destructive merge for customer reviews so local reviews and attached photos are never lost.
     */
    internal fun mergeReviews(
        cloudReviews: List<com.example.domain.model.BookingReview>,
        localReviews: List<com.example.domain.model.BookingReview>
    ): List<com.example.domain.model.BookingReview> {
        if (cloudReviews.isEmpty()) return localReviews
        val mergedByKey = LinkedHashMap<String, com.example.domain.model.BookingReview>()
        cloudReviews.forEach { rev ->
            val key = if (rev.bookingId > 0L) "booking:${rev.bookingId}" else "id:${rev.id}"
            mergedByKey[key] = rev
        }
        localReviews.forEach { local ->
            val key = if (local.bookingId > 0L) "booking:${local.bookingId}" else "id:${local.id}"
            val existing = mergedByKey[key]
            if (existing == null) {
                mergedByKey[key] = local
            } else if (existing.photoBase64.isBlank() && local.photoBase64.isNotBlank()) {
                mergedByKey[key] = existing.copy(photoBase64 = local.photoBase64)
            }
        }
        return mergedByKey.values.sortedByDescending { it.id }
    }

    private fun mergeAuditLogs(cloudLogs: List<AuditLogEntry>, localLogs: List<AuditLogEntry>): List<AuditLogEntry> {
        if (cloudLogs.isEmpty()) return localLogs
        return (cloudLogs + localLogs).distinctBy { it.id }.sortedByDescending { it.id }.take(200)
    }

    private fun mergeOrders(cloudOrders: List<ShopOrder>, localOrders: List<ShopOrder>): List<ShopOrder> {
        if (cloudOrders.isEmpty()) return localOrders
        return (cloudOrders + localOrders).distinctBy { it.id }.sortedByDescending { it.id }
    }

    private fun restartRoleScopedFirestoreListeners() {
        roleScopedSyncScope?.cancel()
        val ds = firestoreDataSource ?: return
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        roleScopedSyncScope = scope
        val forOperatorPortal = _currentRole.value != UserRole.CUSTOMER

        // Role-scoped real-time listener: bookings collection (Primary Key: BOOK_<id>_<rand>)
        scope.launch {
            ds.observeBookings(forOperatorPortal = forOperatorPortal)
                .catch { error ->
                    if (error is CancellationException) throw error
                    _isFirestoreSyncActive.value = false
                    _firestoreSyncError.value = "Bookings sync error: ${extractFriendlyError(error)}"
                }
                .collect { liveBookings ->
                    val merged = mergeBookings(cloudBookings = liveBookings, localBookings = _bookings.value)
                    _bookings.value = merged
                    _isFirestoreSyncActive.value = true
                    _firestoreSyncError.value = null
                    persistBookings()
                }
        }

        // Role-scoped real-time listener: reviews collection (Primary Key: REV_<bookingId>)
        scope.launch {
            ds.observeReviews(forOperatorPortal = forOperatorPortal)
                .catch { error ->
                    if (error is CancellationException) throw error
                }
                .collect { liveReviews ->
                    val merged = mergeReviews(cloudReviews = liveReviews, localReviews = _reviews.value)
                    _reviews.value = merged
                    localStorage?.saveReviews(merged)
                }
        }

        // Role-scoped real-time listener: customers collection (Primary Key: CUST_<uid>)
        scope.launch {
            ds.observeCustomers(forOperatorPortal = forOperatorPortal)
                .catch { error ->
                    if (error is CancellationException) throw error
                }
                .collect { liveCustomers ->
                    if (liveCustomers.isNotEmpty()) {
                        val sanitizedCloud = liveCustomers.map {
                            it.copy(address = sanitizeCustomerAddress(it.address))
                        }
                        val merged = deduplicateCustomers(sanitizedCloud + _customers.value)
                        _customers.value = merged
                        localStorage?.saveCustomers(merged)

                        if (!forOperatorPortal) {
                            val ownCloud = sanitizedCloud.firstOrNull()
                            val currentLocal = _currentCustomer.value
                            if (ownCloud != null && currentLocal != null && currentLocal.accountStatus != "GUEST") {
                                val combined = mergeCustomers(preferred = currentLocal, fallback = ownCloud)
                                if (combined != currentLocal) {
                                    upsertCustomerLocally(combined, setAsActive = true)
                                }
                            }
                        }
                    }
                }
        }
    }

    fun attachFirestore(
        dataSource: FirestoreParlourDataSource,
        userDisplayName: String?,
        userEmail: String?,
        userPhoneNumber: String? = null
    ) {
        publicServicesScope?.cancel()
        publicServicesScope = null
        firestoreScope?.cancel()
        roleScopedSyncScope?.cancel()
        firestoreDataSource = dataSource
        _firestoreSyncError.value = null
        val normalizedCloudEmail = userEmail?.trim()?.lowercase(Locale.US)
        if (!normalizedCloudEmail.isNullOrBlank()) {
            _cloudUserEmail.value = normalizedCloudEmail
            localStorage?.saveConnectedCloudEmail(normalizedCloudEmail)
        }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        firestoreScope = scope

        // Sync signed-in Google account identity with active customer session without wiping saved fields
        val cleanPhone = userPhoneNumber?.takeIf { it.isNotBlank() }
        val resolvedEmail = userEmail?.trim()?.takeIf { isValidCustomerEmail(it) } ?: ""
        val resolvedName = userDisplayName?.trim()?.takeIf { it.length >= 2 }
            ?: resolvedEmail.substringBefore('@').replaceFirstChar { it.uppercase() }.takeIf { it.isNotBlank() }
            ?: ""
        val currentCust = _currentCustomer.value
        val activeCustomer = if (currentCust == null || currentCust.accountStatus == "GUEST") {
            val digits10 = cleanPhone?.filter { it.isDigit() }?.takeLast(10).orEmpty()
            val matchedCustomer = _customers.value.firstOrNull { cust ->
                (digits10.length == 10 && cust.phone.filter { ch -> ch.isDigit() }.takeLast(10) == digits10) ||
                    (resolvedEmail.isNotBlank() && cust.email.equals(resolvedEmail, ignoreCase = true))
            }
            if (matchedCustomer != null) {
                matchedCustomer.copy(
                    fullName = matchedCustomer.fullName.ifBlank { resolvedName.ifBlank { "Customer" } },
                    email = matchedCustomer.email.takeIf { isValidCustomerEmail(it) } ?: resolvedEmail,
                    phone = matchedCustomer.phone.ifBlank { cleanPhone.orEmpty() },
                    address = sanitizeCustomerAddress(matchedCustomer.address),
                    accountStatus = "ACTIVE"
                )
            } else {
                val nextId = (_customers.value.maxOfOrNull { it.id } ?: 100L) + 1L
                Customer(
                    id = nextId,
                    fullName = resolvedName.ifBlank { "Customer" },
                    email = resolvedEmail,
                    phone = cleanPhone.orEmpty(),
                    address = "",
                    gender = "Female",
                    dateOfBirth = "",
                    accountStatus = "ACTIVE",
                    createdAt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                )
            }
        } else {
            currentCust.copy(
                fullName = currentCust.fullName.takeIf { it.isNotBlank() && !it.equals("Guest", true) }
                    ?: resolvedName.ifBlank { "Customer" },
                email = currentCust.email.takeIf { isValidCustomerEmail(it) } ?: resolvedEmail,
                phone = currentCust.phone.ifBlank { cleanPhone.orEmpty() },
                address = sanitizeCustomerAddress(currentCust.address),
                accountStatus = "ACTIVE"
            )
        }
        val persistedLocal = upsertCustomerLocally(activeCustomer, setAsActive = true)

        // Seed initial salon catalogue, staff, offers, settings & products if admin signs into an empty database
        val defaultServicesSnapshot = _services.value
        val defaultStaffSnapshot = _staffList.value
        val defaultOffersSnapshot = _offerCoupons.value
        val defaultSettingsSnapshot = _parlourSettings.value
        val defaultProductsSnapshot = _products.value
        scope.launch {
            dataSource.seedServicesIfEmpty(defaultServicesSnapshot)
            dataSource.seedStaffIfEmpty(defaultStaffSnapshot)
            dataSource.seedOffersIfEmpty(defaultOffersSnapshot)
            dataSource.seedParlourSettingsIfEmpty(defaultSettingsSnapshot)
            dataSource.seedProductsIfEmpty(defaultProductsSnapshot)

            // Fetch existing cloud customer profile FIRST so we merge instead of overwriting saved email/phone/name
            val cloudProfile = dataSource.getCustomerProfile()?.let {
                it.copy(address = sanitizeCustomerAddress(it.address))
            }
            val mergedForCloud = if (cloudProfile != null) {
                val latestLocal = _currentCustomer.value?.takeIf { it.accountStatus != "GUEST" } ?: persistedLocal
                val merged = mergeCustomers(preferred = latestLocal, fallback = cloudProfile)
                upsertCustomerLocally(merged, setAsActive = true)
            } else {
                _currentCustomer.value?.takeIf { it.accountStatus != "GUEST" } ?: persistedLocal
            }
            dataSource.upsertCustomerProfile(mergedForCloud, _parlourSettings.value.adminEmails)

            // Sync any locally created bookings that are not yet pushed to cloud
            val localUserBookings = _bookings.value.filter { it.id > 505L }
            localUserBookings.forEach { localBooking ->
                val staffEmail = _staffList.value.firstOrNull { it.id == localBooking.staffId }?.email.orEmpty()
                val syncAudit = buildAuditEntry(
                    actionType = "BOOKING_SYNCED",
                    actorRole = localBooking.customerName,
                    title = "Booking Synced (#${localBooking.bookingRef})",
                    details = "${localBooking.serviceName} • ${localBooking.date} at ${localBooking.timeSlot}"
                )
                runCatching {
                    dataSource.createBookingAndLogAudit(
                        booking = localBooking,
                        auditLog = syncAudit,
                        staffEmail = staffEmail,
                        authorizedEmails = collectAuthorizedOperatorEmails(staffEmail)
                    )
                }
            }
        }

        // Real-time listener 1: services collection (Primary Key: SRV_<id>)
        scope.launch {
            dataSource.observeServices()
                .catch { error ->
                    if (error is CancellationException) throw error
                    _firestoreSyncError.value = "Services sync error: ${extractFriendlyError(error)}"
                }
                .collect { liveServices ->
                    if (liveServices.isNotEmpty()) {
                        _services.value = liveServices
                        persistServices()
                    }
                }
        }

        // Real-time listener 2: staff collection (Primary Key: STAFF_<id>)
        scope.launch {
            dataSource.observeStaff(includeDisabled = dataSource.isAdminTokenCaller())
                .catch { error ->
                    if (error is CancellationException) throw error
                    _firestoreSyncError.value = "Staff sync error: ${extractFriendlyError(error)}"
                }
                .collect { liveStaff ->
                    if (liveStaff.isNotEmpty()) {
                        _staffList.value = liveStaff
                        val signedInEmail = _cloudUserEmail.value
                        val emailMatchedStaff = if (!signedInEmail.isNullOrBlank()) {
                            liveStaff.firstOrNull { it.email.equals(signedInEmail, ignoreCase = true) }
                        } else null
                        if (emailMatchedStaff != null) {
                            _currentStaff.value = emailMatchedStaff
                        } else {
                            val currentId = _currentStaff.value?.id
                            _currentStaff.value = liveStaff.firstOrNull { it.id == currentId }
                                ?: liveStaff.firstOrNull { it.isApproved }
                                ?: liveStaff.firstOrNull()
                        }
                    }
                }
        }

        // Real-time listener 3: offers collection (Primary Key: OFFER_<id>)
        scope.launch {
            var knownOfferCodes = _offerCoupons.value.map { it.code.uppercase(Locale.US) }.toSet()
            dataSource.observeOffers(includePaused = dataSource.isAdminTokenCaller())
                .catch { error ->
                    if (error is CancellationException) throw error
                }
                .collect { liveOffers ->
                    if (liveOffers.isNotEmpty()) {
                        val newlyAdded = liveOffers.filter {
                            it.isActive && it.code.uppercase(Locale.US) !in knownOfferCodes
                        }
                        _offerCoupons.value = liveOffers
                        persistOffers()
                        knownOfferCodes = liveOffers.map { it.code.uppercase(Locale.US) }.toSet()
                        newlyAdded.forEach { offer ->
                            addNotification(
                                title = "New Offer: ${offer.title} (${offer.discountPercent}% OFF)",
                                message = "Use code ${offer.code} on ${offer.category} services. ${offer.description}",
                                type = "OFFER",
                                audience = "ALL"
                            )
                        }
                    }
                }
        }

        // Real-time listener 3b: parlour work gallery photos synced live to all customers
        scope.launch {
            dataSource.observeGalleryPhotos()
                .catch { error ->
                    if (error is CancellationException) throw error
                }
                .collect { livePhotos ->
                    if (livePhotos.isNotEmpty()) {
                        _galleryPhotos.value = livePhotos
                        persistGalleryPhotos()
                    }
                }
        }

        // Real-time listener 4: parlourSettings singleton (Primary Key: parlour_main)
        scope.launch {
            dataSource.observeParlourSettings()
                .catch { error ->
                    if (error is CancellationException) throw error
                }
                .collect { cloudSettings ->
                    if (cloudSettings != null) {
                        val merged = cloudSettings.mergeInto(_parlourSettings.value)
                        _parlourSettings.value = merged
                        syncSalonFromSettings(merged)
                        persistSettings()
                    }
                }
        }

        // Real-time listeners 5-7: role-scoped bookings, reviews & customers
        restartRoleScopedFirestoreListeners()

        // Real-time listener 8: auditLogs collection (Primary Key: LOG_<id>_<rand>)
        scope.launch {
            dataSource.observeAuditLogs()
                .catch { error ->
                    if (error is CancellationException) throw error
                    _firestoreSyncError.value = "Audit log sync error: ${extractFriendlyError(error)}"
                }
                .collect { liveLogs ->
                    _auditLogs.value = mergeAuditLogs(cloudLogs = liveLogs, localLogs = _auditLogs.value)
                    persistAuditLogs()
                }
        }

        // Real-time listener 9: cosmetics shop products
        scope.launch {
            dataSource.observeProducts()
                .catch { error ->
                    if (error is CancellationException) throw error
                    _firestoreSyncError.value = "Products sync error: ${extractFriendlyError(error)}"
                }
                .collect { liveProducts ->
                    if (liveProducts.isNotEmpty()) {
                        _products.value = liveProducts
                        persistProducts()
                    }
                }
        }

        // Real-time listener 10: cosmetics shop orders
        scope.launch {
            dataSource.observeOrders()
                .catch { error ->
                    if (error is CancellationException) throw error
                    _firestoreSyncError.value = "Orders sync error: ${extractFriendlyError(error)}"
                }
                .collect { liveOrders ->
                    _orders.value = mergeOrders(cloudOrders = liveOrders, localOrders = _orders.value)
                    persistOrders()
                }
        }

        // Real-time listener 11: staff onboarding requests
        scope.launch {
            dataSource.observeStaffRequests()
                .catch { error ->
                    if (error is CancellationException) throw error
                }
                .collect { liveRequests ->
                    if (liveRequests.isNotEmpty()) {
                        val merged = (liveRequests + _staffRequests.value).distinctBy { it.id }
                        _staffRequests.value = merged
                        persistStaffRequests()
                    }
                }
        }

        // Real-time listener 12: verified staffUsers
        scope.launch {
            dataSource.observeStaffUsers()
                .catch { error ->
                    if (error is CancellationException) throw error
                }
                .collect { liveUsers ->
                    if (liveUsers.isNotEmpty()) {
                        val merged = (liveUsers + _staffUsers.value).distinctBy { it.id }
                        _staffUsers.value = merged
                        syncStaffMembersFromAccounts(merged)
                        persistStaffUsers()
                    }
                }
        }
    }

    fun stopFirestoreSync() {
        publicServicesScope?.cancel()
        publicServicesScope = null
        roleScopedSyncScope?.cancel()
        roleScopedSyncScope = null
        firestoreScope?.cancel()
        firestoreScope = null
        firestoreDataSource = null
        _isFirestoreSyncActive.value = false
        _cloudUserEmail.value = null
    }

    fun clearFirestoreSyncError() {
        _firestoreSyncError.value = null
    }

    private fun extractFriendlyError(error: Throwable): String {
        return error.toFriendlyFirestoreMessage()
    }

    private fun syncSalonFromSettings(settings: ParlourSettings) {
        _salons.value = _salons.value.map {
            if (it.id == 1L) it.copy(name = settings.parlourName, phone = settings.whatsappNumber) else it
        }
        if (_activeSalon.value?.id == 1L) {
            _activeSalon.value = _activeSalon.value?.copy(
                name = settings.parlourName,
                phone = settings.whatsappNumber
            )
        }
    }

    private fun persistBookings() {
        localStorage?.saveBookings(_bookings.value)
    }

    private fun persistServices() {
        localStorage?.saveServices(_services.value)
    }

    private fun persistOffers() {
        localStorage?.saveOffers(_offerCoupons.value)
    }

    private fun persistAuditLogs() {
        localStorage?.saveAuditLogs(_auditLogs.value)
    }

    private fun persistSettings() {
        localStorage?.saveSettings(_parlourSettings.value)
    }

    private fun persistProducts() {
        localStorage?.saveProducts(_products.value)
    }

    private fun persistOrders() {
        localStorage?.saveOrders(_orders.value)
    }

    private fun persistStaffRequests() {
        localStorage?.saveStaffRequests(_staffRequests.value)
    }

    private fun persistStaffUsers() {
        localStorage?.saveStaffUsers(_staffUsers.value)
    }

    private fun persistNotifications() {
        localStorage?.saveNotifications(_notifications.value)
    }

    private fun persistGalleryPhotos() {
        localStorage?.saveGalleryPhotos(_galleryPhotos.value)
    }

    private fun syncStaffMembersFromAccounts(accounts: List<StaffUserAccount>) {
        val current = _staffList.value.toMutableList()
        accounts.filter { it.verified }.forEach { acc ->
            val phone10 = acc.phone.filter { it.isDigit() }.takeLast(10)
            val existingIdx = current.indexOfFirst {
                it.phone.filter { ch -> ch.isDigit() }.takeLast(10) == phone10
            }
            if (existingIdx >= 0) {
                current[existingIdx] = current[existingIdx].copy(
                    fullName = acc.fullName,
                    isApproved = true
                )
            } else {
                val nextId = (current.maxOfOrNull { it.id } ?: 200L) + 1L
                current.add(
                    StaffMember(
                        id = if (acc.staffMemberId > 0L) acc.staffMemberId else nextId,
                        fullName = acc.fullName,
                        email = "${phone10}@staff.khushibeauty.com",
                        phone = acc.phone,
                        specialization = acc.specialization.ifBlank { "Beautician & Stylist" },
                        experienceYears = 2,
                        isApproved = true,
                        isAvailable = true
                    )
                )
            }
        }
        _staffList.value = current
    }

    private fun currentActorLabel(): String {
        return when (_currentRole.value) {
            UserRole.CUSTOMER -> _currentCustomer.value?.fullName?.takeIf { it.isNotBlank() } ?: "Customer"
            UserRole.STAFF -> _currentStaff.value?.fullName?.takeIf { it.isNotBlank() } ?: "Staff"
            UserRole.SALON_OWNER -> "Salon Owner"
            UserRole.ADMIN -> "Super Admin"
        }
    }

    private fun buildAuditEntry(
        actionType: String,
        actorRole: String,
        title: String,
        details: String
    ): AuditLogEntry {
        val baseId = (_auditLogs.value.maxOfOrNull { it.id } ?: 900L) + 1L
        val nextId = if (firestoreDataSource != null) maxOf(baseId, System.currentTimeMillis()) else baseId
        val ts = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())
        return AuditLogEntry(
            id = nextId,
            timestamp = ts,
            actionType = actionType,
            actorRole = actorRole,
            title = title,
            details = details
        )
    }

    private fun prependAuditEntryLocally(entry: AuditLogEntry) {
        if (_auditLogs.value.none { it.id == entry.id }) {
            _auditLogs.value = listOf(entry) + _auditLogs.value
            persistAuditLogs()
        }
    }

    fun recordAuditLog(
        actionType: String,
        actorRole: String,
        title: String,
        details: String
    ) {
        val entry = buildAuditEntry(actionType, actorRole, title, details)
        prependAuditEntryLocally(entry)
        val ds = firestoreDataSource
        if (ds != null) {
            firestoreScope?.launch {
                val res = ds.recordAuditLog(entry)
                if (res.isFailure) {
                    _firestoreSyncError.value = extractFriendlyError(
                        res.exceptionOrNull() ?: Exception("Audit log sync failed")
                    )
                }
            }
        }
    }

    fun updateParlourSettings(
        parlourName: String,
        businessHours: String,
        whatsappNumber: String,
        staffPin: String,
        ownerPin: String,
        parlourUpiId: String = ""
    ) {
        val current = _parlourSettings.value
        val cleanUpi = parlourUpiId.trim()
        val resolvedUpi = when {
            cleanUpi.isNotBlank() && com.example.payments.UpiPaymentHelper.isValidUpiId(cleanUpi) -> cleanUpi
            else -> current.parlourUpiId
        }
        val updated = current.copy(
            parlourName = parlourName.trim().ifBlank { current.parlourName },
            businessHours = businessHours.trim().ifBlank { current.businessHours },
            whatsappNumber = whatsappNumber.trim().ifBlank { current.whatsappNumber },
            staffPin = staffPin.trim().ifBlank { current.staffPin },
            ownerPin = ownerPin.trim().ifBlank { current.ownerPin },
            parlourUpiId = resolvedUpi
        )
        _parlourSettings.value = updated
        syncSalonFromSettings(updated)
        persistSettings()
        val auditEntry = buildAuditEntry(
            actionType = "SETTINGS_UPDATED",
            actorRole = "Super Admin",
            title = "Parlour Settings Updated",
            details = "Hours: ${updated.businessHours} • WhatsApp: ${updated.whatsappNumber} • UPI: ${updated.parlourUpiId}"
        )
        prependAuditEntryLocally(auditEntry)
        val ds = firestoreDataSource
        if (ds != null) {
            firestoreScope?.launch {
                val res = ds.saveParlourSettings(updated, auditEntry)
                if (res.isFailure) {
                    _firestoreSyncError.value = extractFriendlyError(
                        res.exceptionOrNull() ?: Exception("Settings sync failed")
                    )
                }
            }
        }
        addNotification(
            "Parlour Settings Saved",
            "Updated hours (${updated.businessHours}) and contact (${updated.whatsappNumber}).",
            "SETTINGS"
        )
    }

    fun updateAppDownloadUrl(url: String): Result<String> {
        val clean = url.trim()
        if (clean.isNotBlank() && !com.example.ui.components.AppDownloadQrHelper.isValidDownloadUrl(clean)) {
            return Result.failure(Exception("Valid https:// download link daalein (jaise https://github.com/.../KhushiBeautyParlour.apk)"))
        }
        val current = _parlourSettings.value
        val updated = current.copy(appDownloadUrl = clean)
        _parlourSettings.value = updated
        persistSettings()
        val auditEntry = buildAuditEntry(
            actionType = "APP_QR_LINK_UPDATED",
            actorRole = currentActorLabel(),
            title = "App Download QR Link Updated",
            details = if (clean.isBlank()) "App download link cleared" else "Updated customer app download QR link"
        )
        prependAuditEntryLocally(auditEntry)
        val ds = firestoreDataSource
        if (ds != null) {
            firestoreScope?.launch {
                val res = ds.saveParlourBrandSettings(updated, auditEntry)
                if (res.isFailure) {
                    _firestoreSyncError.value = extractFriendlyError(
                        res.exceptionOrNull() ?: Exception("App download QR sync failed")
                    )
                }
            }
        }
        return Result.success(clean)
    }

    fun updateBrandSettings(
        parlourName: String? = null,
        simpleAdminName: String? = null,
        aboutBio: String? = null,
        businessHours: String? = null,
        whatsappNumber: String? = null,
        parlourAddress: String? = null,
        parlourMapsUrl: String? = null,
        googleBusinessEmail: String? = null,
        googleBusinessProfileUrl: String? = null,
        googleReviewUrl: String? = null,
        instagramUrl: String? = null,
        facebookUrl: String? = null,
        websiteUrl: String? = null,
        themeAccentHex: String? = null,
        brandLogoBase64: String? = null,
        brandBannerBase64: String? = null,
        parlourUpiId: String? = null,
        appDownloadUrl: String? = null,
        enableGoogleReviewPrompt: Boolean? = null,
        actorRole: String = currentActorLabel()
    ): Result<ParlourSettings> {
        val current = _parlourSettings.value
        val cleanUpi = parlourUpiId?.trim()
        val resolvedUpi = when {
            cleanUpi == null -> current.parlourUpiId
            cleanUpi.isBlank() -> current.parlourUpiId
            com.example.payments.UpiPaymentHelper.isValidUpiId(cleanUpi) -> cleanUpi
            else -> return Result.failure(Exception("Valid UPI ID daalein (jaise khushibeautyparlour@upi)"))
        }
        val cleanDownloadUrl = appDownloadUrl?.trim()
        if (!cleanDownloadUrl.isNullOrBlank() &&
            !com.example.ui.components.AppDownloadQrHelper.isValidDownloadUrl(cleanDownloadUrl)
        ) {
            return Result.failure(Exception("Valid https:// app download link daalein"))
        }
        val resolvedGbpEmail = googleBusinessEmail?.trim()?.lowercase(Locale.US)
            ?.ifBlank { current.googleBusinessEmail } ?: current.googleBusinessEmail
        val resolvedGbpProfile = googleBusinessProfileUrl?.trim() ?: current.googleBusinessProfileUrl
        val resolvedGbpReview = googleReviewUrl?.trim() ?: current.googleReviewUrl
        val updated = current.copy(
            parlourName = parlourName?.trim()?.ifBlank { current.parlourName } ?: current.parlourName,
            simpleAdminName = simpleAdminName?.trim()?.ifBlank { current.simpleAdminName } ?: current.simpleAdminName,
            aboutBio = aboutBio?.trim() ?: current.aboutBio,
            businessHours = businessHours?.trim()?.ifBlank { current.businessHours } ?: current.businessHours,
            whatsappNumber = whatsappNumber?.trim() ?: current.whatsappNumber,
            parlourAddress = parlourAddress?.trim() ?: current.parlourAddress,
            parlourMapsUrl = parlourMapsUrl?.trim() ?: current.parlourMapsUrl,
            googleBusinessEmail = resolvedGbpEmail,
            googleBusinessProfileUrl = resolvedGbpProfile,
            googleReviewUrl = resolvedGbpReview,
            instagramUrl = instagramUrl?.trim() ?: current.instagramUrl,
            facebookUrl = facebookUrl?.trim() ?: current.facebookUrl,
            websiteUrl = websiteUrl?.trim() ?: current.websiteUrl,
            themeAccentHex = themeAccentHex?.trim()?.ifBlank { current.themeAccentHex } ?: current.themeAccentHex,
            brandLogoBase64 = brandLogoBase64 ?: current.brandLogoBase64,
            brandBannerBase64 = brandBannerBase64 ?: current.brandBannerBase64,
            parlourUpiId = resolvedUpi,
            appDownloadUrl = cleanDownloadUrl ?: current.appDownloadUrl,
            enableGoogleReviewPrompt = enableGoogleReviewPrompt ?: current.enableGoogleReviewPrompt,
            isGoogleBusinessLinked = current.isGoogleBusinessLinked ||
                resolvedGbpProfile.isNotBlank() || resolvedGbpReview.isNotBlank(),
            adminEmails = (com.example.data.firebase.DEFAULT_ADMIN_EMAILS + current.adminEmails)
                .map { it.trim().lowercase(Locale.US) }
                .filter { it.contains("@") }
                .distinct()
                .take(10)
        )
        _parlourSettings.value = updated
        syncSalonFromSettings(updated)
        persistSettings()
        val auditEntry = buildAuditEntry(
            actionType = "BRAND_SETTINGS_UPDATED",
            actorRole = actorRole,
            title = "Brand & Parlour Settings Updated",
            details = "${updated.parlourName} • ${updated.businessHours} • ${updated.whatsappNumber}"
        )
        prependAuditEntryLocally(auditEntry)
        val ds = firestoreDataSource
        if (ds != null) {
            firestoreScope?.launch {
                val res = ds.saveParlourBrandSettings(updated, auditEntry)
                if (res.isFailure) {
                    _firestoreSyncError.value = extractFriendlyError(
                        res.exceptionOrNull() ?: Exception("Brand settings sync failed")
                    )
                } else {
                    _firestoreSyncError.value = null
                }
            }
        }
        return Result.success(updated)
    }

    fun refreshLiveSync() {
        _firestoreSyncError.value = null
        restartRoleScopedFirestoreListeners()
    }

    fun setRole(role: UserRole) {
        val changed = _currentRole.value != role
        _currentRole.value = role
        if (changed) {
            restartRoleScopedFirestoreListeners()
        }
    }

    fun setDemoMode(isDemo: Boolean) {
        _isDemoMode.value = isDemo
    }

    fun updateBackendUrl(url: String) {
        RetrofitClient.updateBaseUrl(url)
        _isDemoMode.value = !RetrofitClient.isConfigured()
    }

    fun selectSalon(salonId: Long) {
        val s = _salons.value.firstOrNull { it.id == salonId } ?: return
        _activeSalon.value = s
    }

    // --- Authentication Flows ---
    suspend fun loginCustomer(username: String, pass: String): Result<Customer> {
        if (!_isDemoMode.value && RetrofitClient.isConfigured()) {
            return try {
                val resp = RetrofitClient.getService().loginCustomer(LoginRequest(username, pass))
                if (resp.isSuccessful && resp.body()?.customer != null) {
                    val c = resp.body()!!.customer!!
                    val customer = Customer(
                        id = c.id,
                        fullName = c.fullName,
                        email = c.email,
                        phone = c.phone,
                        address = c.address ?: "",
                        gender = c.gender ?: "Female",
                        dateOfBirth = c.dateOfBirth ?: "",
                        profileImageUrl = c.profileImageUrl ?: "",
                        accountStatus = c.accountStatus ?: "ACTIVE",
                        createdAt = c.createdAt ?: ""
                    )
                    _currentCustomer.value = customer
                    Result.success(customer)
                } else {
                    Result.failure(Exception(resp.errorBody()?.string() ?: "Invalid login credentials"))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

        // Demo fallback: Find or match customer by normalized phone or email
        val trimmedInput = username.trim()
        val normalizedPhoneInput = trimmedInput.replace("+91", "").replace(" ", "").replace("-", "")
        val found = _customers.value.firstOrNull { cust ->
            val custPhone = cust.phone.replace("+91", "").replace(" ", "").replace("-", "")
            cust.email.equals(trimmedInput, ignoreCase = true) ||
                (normalizedPhoneInput.isNotEmpty() && custPhone == normalizedPhoneInput)
        } ?: _customers.value.first()
        _currentCustomer.value = found
        _currentRole.value = UserRole.CUSTOMER
        return Result.success(found)
    }

    fun loginAsGuest() {
        _currentCustomer.value = Customer(
            id = -1L,
            fullName = "Guest",
            email = "",
            phone = "",
            address = "",
            gender = "Female",
            dateOfBirth = "",
            accountStatus = "GUEST"
        )
        _currentRole.value = UserRole.CUSTOMER
    }

    fun quickPhoneSignIn(phone: String, name: String): Result<Customer> {
        val digits = phone.filter { it.isDigit() }
        if (digits.length < 10) {
            return Result.failure(Exception("Please enter a valid 10-digit phone number."))
        }
        val trimmedInput = phone.trim()
        val normalizedInput = digits.takeLast(10)
        val existingMatch = _customers.value.firstOrNull { cust ->
            val custDigits = cust.phone.filter { it.isDigit() }.takeLast(10)
            custDigits.isNotEmpty() && custDigits == normalizedInput
        }
        val candidate = if (existingMatch != null) {
            val resolvedName = name.trim().takeIf { it.isNotBlank() } ?: existingMatch.fullName
            existingMatch.copy(
                fullName = resolvedName,
                address = sanitizeCustomerAddress(existingMatch.address),
                accountStatus = "ACTIVE"
            )
        } else {
            val newId = (_customers.value.maxOfOrNull { it.id } ?: 100L) + 1L
            val candidateCloudEmail = _cloudUserEmail.value?.trim().orEmpty()
            val emailOwnedByOther = candidateCloudEmail.isNotBlank() && _customers.value.any { existing ->
                existing.email.equals(candidateCloudEmail, ignoreCase = true) &&
                    existing.phone.filter { it.isDigit() }.takeLast(10) != normalizedInput
            }
            Customer(
                id = newId,
                fullName = name.trim().ifBlank { "Priya Guest" },
                email = if (emailOwnedByOther) "" else candidateCloudEmail,
                phone = if (trimmedInput.startsWith("+")) trimmedInput else "+91 $normalizedInput",
                address = "",
                gender = "Female",
                dateOfBirth = "",
                accountStatus = "ACTIVE",
                createdAt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
            )
        }
        val activeCustomer = upsertCustomerLocally(candidate, setAsActive = true)
        _currentRole.value = UserRole.CUSTOMER
        restartRoleScopedFirestoreListeners()
        val ds = firestoreDataSource
        if (ds != null) {
            firestoreScope?.launch {
                ds.upsertCustomerProfile(activeCustomer, _parlourSettings.value.adminEmails)
            }
        }
        addNotification(
            "Welcome, ${activeCustomer.fullName}!",
            "Signed in with ${activeCustomer.phone}. Your bookings and rewards are unlocked.",
            "SIGNUP"
        )
        return Result.success(activeCustomer)
    }

    suspend fun registerCustomer(
        fullName: String,
        email: String,
        phone: String,
        pass: String,
        address: String,
        gender: String,
        dob: String
    ): Result<Customer> {
        if (!_isDemoMode.value && RetrofitClient.isConfigured()) {
            return try {
                val resp = RetrofitClient.getService().registerCustomer(
                    CustomerRegisterRequest(
                        fullName = fullName,
                        email = email,
                        phone = phone,
                        password = pass,
                        address = address,
                        gender = gender,
                        dateOfBirth = dob
                    )
                )
                if (resp.isSuccessful && resp.body() != null) {
                    val c = resp.body()!!
                    val customer = Customer(
                        id = c.id,
                        fullName = c.fullName,
                        email = c.email,
                        phone = c.phone,
                        address = c.address ?: address,
                        gender = c.gender ?: gender,
                        dateOfBirth = c.dateOfBirth ?: dob,
                        accountStatus = "ACTIVE"
                    )
                    _customers.value = _customers.value + customer
                    _currentCustomer.value = customer
                    Result.success(customer)
                } else {
                    Result.failure(Exception(resp.errorBody()?.string() ?: "Registration failed on server"))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

        // Demo registration
        val newId = (_customers.value.maxOfOrNull { it.id } ?: 100L) + 1L
        val customer = Customer(
            id = newId,
            fullName = fullName,
            email = email,
            phone = phone,
            address = address,
            gender = gender,
            dateOfBirth = dob,
            accountStatus = "ACTIVE",
            createdAt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        )
        _customers.value = _customers.value + customer
        _currentCustomer.value = customer
        addNotification("Welcome to Khushi Beauty Parlour!", "Your account has been activated. Enjoy 15% off your first booking.", "SIGNUP")
        return Result.success(customer)
    }

    suspend fun registerStaff(
        name: String,
        email: String,
        phone: String,
        specialization: String,
        experienceYears: Int,
        gender: String
    ): Result<StaffMember> {
        val newId = (_staffList.value.maxOfOrNull { it.id } ?: 200L) + 1L
        val newStaff = StaffMember(
            id = newId,
            fullName = name,
            email = email,
            phone = phone,
            specialization = specialization,
            experienceYears = experienceYears,
            gender = gender,
            isApproved = false,
            isAvailable = true,
            rating = 5.0f,
            reviewsCount = 0,
            todayAppointmentsCount = 0
        )
        _staffList.value = _staffList.value + newStaff
        addNotification(
            "New Staff Application",
            "$name applied for $specialization role. Review in Admin Panel.",
            "STAFF"
        )
        return Result.success(newStaff)
    }

    fun loginStaffById(staffId: Long): Boolean {
        val staff = _staffList.value.firstOrNull { it.id == staffId } ?: return false
        if (!staff.isApproved) return false
        _currentStaff.value = staff
        _currentRole.value = UserRole.STAFF
        restartRoleScopedFirestoreListeners()
        return true
    }

    // --- Portal Security: Brute-Force Lockout + Phone & Password + Optional Testing PIN ---
    private var failedPortalAttempts: Int = 0
    private var portalLockoutUntilMillis: Long = 0L

    fun getPortalLockoutRemainingSeconds(): Int {
        val remainingMs = portalLockoutUntilMillis - System.currentTimeMillis()
        return if (remainingMs > 0L) ((remainingMs + 999L) / 1000L).toInt() else 0
    }

    fun isPortalLockedOut(): Boolean = getPortalLockoutRemainingSeconds() > 0

    internal fun resetPortalSecurityState() {
        failedPortalAttempts = 0
        portalLockoutUntilMillis = 0L
    }

    private fun resetPortalFailedAttempts() {
        failedPortalAttempts = 0
        portalLockoutUntilMillis = 0L
    }

    private fun recordFailedPortalAttempt(roleLabel: String): String {
        failedPortalAttempts += 1
        val maxAttempts = 5
        if (failedPortalAttempts >= maxAttempts) {
            failedPortalAttempts = 0
            portalLockoutUntilMillis = System.currentTimeMillis() + 60_000L
            val lockoutEntry = buildAuditEntry(
                actionType = "PORTAL_LOGIN_LOCKED",
                actorRole = "Security",
                title = "Portal Login Temporarily Locked",
                details = "5 consecutive failed attempts on $roleLabel portal — locked for 60 seconds."
            )
            prependAuditEntryLocally(lockoutEntry)
            return "Too many wrong attempts! Portal login locked for 60 seconds for security."
        }
        val left = maxAttempts - failedPortalAttempts
        return "Invalid credentials ($left attempt${if (left == 1) "" else "s"} left before temporary lock)."
    }

    fun loginAdmin(pin: String): Boolean {
        return loginWithRoleAndPinDetailed(UserRole.ADMIN, pin).isSuccess
    }

    fun loginSalonOwner(): Boolean {
        _currentRole.value = UserRole.SALON_OWNER
        restartRoleScopedFirestoreListeners()
        return true
    }

    fun loginWithRoleAndPin(role: UserRole, pin: String): Boolean {
        return loginWithRoleAndPinDetailed(role, pin).isSuccess
    }

    fun loginWithRoleAndPinDetailed(role: UserRole, pin: String): Result<UserRole> {
        if (role == UserRole.CUSTOMER) {
            _currentRole.value = UserRole.CUSTOMER
            restartRoleScopedFirestoreListeners()
            return Result.success(UserRole.CUSTOMER)
        }
        val lockedSec = getPortalLockoutRemainingSeconds()
        if (lockedSec > 0) {
            return Result.failure(Exception("Too many failed attempts. Try again in ${lockedSec}s."))
        }
        val settings = _parlourSettings.value
        if (!settings.isPinTestingEnabled) {
            return Result.failure(Exception("Testing PIN login is turned OFF by Super Admin. Use Phone + Password."))
        }
        if (role == UserRole.SALON_OWNER && !settings.isSimpleAdminEnabled) {
            return Result.failure(Exception("Admin access is currently paused by Super Admin."))
        }
        val cleanPin = pin.trim()
        val isValid = cleanPin.isNotEmpty() && when (role) {
            UserRole.STAFF -> cleanPin == settings.staffPin
            UserRole.SALON_OWNER -> cleanPin == settings.ownerPin
            UserRole.ADMIN -> cleanPin == settings.superAdminPin
            UserRole.CUSTOMER -> true
        }
        if (!isValid) {
            return Result.failure(Exception(recordFailedPortalAttempt(role.name)))
        }
        resetPortalFailedAttempts()
        return activatePortalRole(role)
    }

    fun loginPortalWithPhonePassword(
        role: UserRole,
        phone: String,
        password: String
    ): Result<UserRole> {
        val lockedSec = getPortalLockoutRemainingSeconds()
        if (lockedSec > 0) {
            return Result.failure(Exception("Too many failed attempts. Try again in ${lockedSec}s."))
        }
        val digits10 = phone.filter { it.isDigit() }.takeLast(10)
        if (digits10.length != 10) {
            return Result.failure(Exception("Please enter a valid 10-digit mobile number."))
        }
        val cleanPassword = password.trim()
        if (cleanPassword.isEmpty()) {
            return Result.failure(Exception("Please enter your password."))
        }
        val settings = _parlourSettings.value
        return when (role) {
            UserRole.STAFF -> {
                loginStaffWithPhonePassword(digits10, cleanPassword).map { UserRole.STAFF }
            }
            UserRole.SALON_OWNER -> {
                if (!settings.isSimpleAdminEnabled) {
                    return Result.failure(Exception("Admin access is currently paused by Super Admin."))
                }
                val savedPhone = settings.adminLoginPhone.filter { it.isDigit() }.takeLast(10)
                if (savedPhone.length != 10 || settings.adminPasswordHash.isBlank()) {
                    return Result.failure(
                        Exception("Admin Phone + Password not set yet. Ask Super Admin to configure it in Settings & Access.")
                    )
                }
                if (digits10 != savedPhone || !verifyPassword(cleanPassword, settings.adminPasswordHash)) {
                    return Result.failure(Exception(recordFailedPortalAttempt("Admin")))
                }
                resetPortalFailedAttempts()
                activatePortalRole(UserRole.SALON_OWNER)
            }
            UserRole.ADMIN -> {
                val savedPhone = settings.superAdminLoginPhone.filter { it.isDigit() }.takeLast(10)
                if (savedPhone.length != 10 || settings.superAdminPasswordHash.isBlank()) {
                    return Result.failure(
                        Exception("Super Admin Phone + Password not set yet. Set it up in Settings & Access.")
                    )
                }
                if (digits10 != savedPhone || !verifyPassword(cleanPassword, settings.superAdminPasswordHash)) {
                    return Result.failure(Exception(recordFailedPortalAttempt("Super Admin")))
                }
                resetPortalFailedAttempts()
                activatePortalRole(UserRole.ADMIN)
            }
            UserRole.CUSTOMER -> activatePortalRole(UserRole.CUSTOMER)
        }
    }

    fun savePortalCredentials(
        role: UserRole,
        phone: String,
        newPassword: String,
        actorRole: String = "Super Admin"
    ): Result<Unit> {
        val digits10 = phone.filter { it.isDigit() }.takeLast(10)
        if (digits10.length != 10) {
            return Result.failure(Exception("Please enter a valid 10-digit mobile number."))
        }
        val cleanPass = newPassword.trim()
        if (cleanPass.length < 6) {
            return Result.failure(Exception("Password must be at least 6 characters for security."))
        }
        val hashed = hashPassword(cleanPass)
        val current = _parlourSettings.value
        val updated = when (role) {
            UserRole.SALON_OWNER -> current.copy(
                adminLoginPhone = digits10,
                adminPasswordHash = hashed
            )
            UserRole.ADMIN -> current.copy(
                superAdminLoginPhone = digits10,
                superAdminPasswordHash = hashed
            )
            else -> return Result.failure(Exception("Unsupported role for portal credentials."))
        }
        _parlourSettings.value = updated
        persistSettings()
        val roleTitle = if (role == UserRole.ADMIN) "Super Admin" else updated.simpleAdminName
        val auditEntry = buildAuditEntry(
            actionType = "PORTAL_CREDENTIALS_UPDATED",
            actorRole = actorRole,
            title = "$roleTitle Login Credentials Updated",
            details = "Phone + salted password configured for +91 $digits10"
        )
        prependAuditEntryLocally(auditEntry)
        val ds = firestoreDataSource
        if (ds != null) {
            firestoreScope?.launch {
                val res = ds.saveParlourSettings(updated, auditEntry)
                if (res.isFailure) {
                    _firestoreSyncError.value = extractFriendlyError(
                        res.exceptionOrNull() ?: Exception("Portal credentials sync failed")
                    )
                }
            }
        }
        return Result.success(Unit)
    }

    fun setPinTestingEnabled(enabled: Boolean) {
        val current = _parlourSettings.value
        if (current.isPinTestingEnabled == enabled) return
        val updated = current.copy(isPinTestingEnabled = enabled)
        _parlourSettings.value = updated
        persistSettings()
        val auditEntry = buildAuditEntry(
            actionType = "PIN_TESTING_TOGGLED",
            actorRole = "Super Admin",
            title = "Testing PIN Login ${if (enabled) "Enabled" else "Disabled"}",
            details = if (enabled) {
                "Testing PIN option enabled for portal login"
            } else {
                "Testing PIN removed — only Phone + Password login allowed"
            }
        )
        prependAuditEntryLocally(auditEntry)
        val ds = firestoreDataSource
        if (ds != null) {
            firestoreScope?.launch {
                val res = ds.saveParlourSettings(updated, auditEntry)
                if (res.isFailure) {
                    _firestoreSyncError.value = extractFriendlyError(
                        res.exceptionOrNull() ?: Exception("PIN toggle sync failed")
                    )
                }
            }
        }
    }

    private fun activatePortalRole(role: UserRole): Result<UserRole> {
        return when (role) {
            UserRole.STAFF -> {
                val signedInEmail = _cloudUserEmail.value
                val staff = (if (!signedInEmail.isNullOrBlank()) {
                    _staffList.value.firstOrNull { it.email.equals(signedInEmail, ignoreCase = true) }
                } else null) ?: _staffList.value.firstOrNull { it.isApproved } ?: _staffList.value.firstOrNull()
                if (staff != null) {
                    _currentStaff.value = staff
                    _currentRole.value = UserRole.STAFF
                    restartRoleScopedFirestoreListeners()
                    Result.success(UserRole.STAFF)
                } else {
                    Result.failure(Exception("No active staff profile found."))
                }
            }
            UserRole.SALON_OWNER -> {
                _currentRole.value = UserRole.SALON_OWNER
                restartRoleScopedFirestoreListeners()
                Result.success(UserRole.SALON_OWNER)
            }
            UserRole.ADMIN -> {
                _currentRole.value = UserRole.ADMIN
                restartRoleScopedFirestoreListeners()
                Result.success(UserRole.ADMIN)
            }
            UserRole.CUSTOMER -> {
                _currentRole.value = UserRole.CUSTOMER
                restartRoleScopedFirestoreListeners()
                Result.success(UserRole.CUSTOMER)
            }
        }
    }

    fun logout() {
        // Persist all user data before switching roles so booked records NEVER disappear
        persistBookings()
        localStorage?.saveCustomers(_customers.value)
        localStorage?.saveReviews(_reviews.value)
        persistOffers()
        persistGalleryPhotos()
        persistSettings()
        persistAuditLogs()
        persistOrders()
        // Keep the live Firebase Google email connection & listeners active across profile switches
        localStorage?.saveActiveCustomerPhone(null)
        localStorage?.saveActiveCustomerProfile(null)
        loginAsGuest()
        _currentStaff.value = null
        if (firestoreDataSource != null) {
            restartRoleScopedFirestoreListeners()
        }
    }

    // --- Slot Calculation & Availability Logic (15-min intervals from 10:00 AM to 8:00 PM) ---
    suspend fun getAvailableSlotsForDate(
        dateStr: String,
        staffId: Long?,
        serviceDurationMinutes: Int,
        nowCalendar: Calendar? = null
    ): List<TimeSlot> {
        val slotTimes = mutableListOf<Pair<String, Int>>()
        for (totalMins in 600..1200 step 15) {
            val hour24 = totalMins / 60
            val minute = totalMins % 60
            val amPm = if (hour24 < 12) "AM" else "PM"
            val hour12 = when {
                hour24 == 0 -> 12
                hour24 > 12 -> hour24 - 12
                else -> hour24
            }
            val label = String.format(Locale.US, "%02d:%02d %s", hour12, minute, amPm)
            slotTimes.add(label to totalMins)
        }

        val cal = nowCalendar ?: Calendar.getInstance()
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
        val isToday = dateStr.trim() == todayStr
        val currentMins = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val presentSlotStartMins = (currentMins / 15) * 15

        val activeBookings = _bookings.value.filter {
            it.status != BookingStatus.CANCELLED &&
                it.date == dateStr &&
                (staffId == null || it.staffId == staffId || it.staffId == 0L)
        }

        return slotTimes.mapNotNull { (text, startMins) ->
            val endMins = startMins + serviceDurationMinutes.coerceAtLeast(15)
            val isOverlapping = activeBookings.any { booking ->
                val bookingStart = parseSlotToMinutes(booking.timeSlot)
                val bookingEnd = bookingStart + booking.serviceDurationMinutes.coerceAtLeast(15)
                (startMins < bookingEnd) && (endMins > bookingStart)
            }

            if (isToday) {
                when {
                    // Strictly hide all past slots from today
                    startMins < presentSlotStartMins -> return@mapNotNull null
                    // Present slot (currently ongoing): show ONLY if available
                    startMins == presentSlotStartMins && isOverlapping -> return@mapNotNull null
                }
            }

            TimeSlot(
                timeText = text,
                startTimeMinutes = startMins,
                endTimeMinutes = endMins,
                isAvailable = !isOverlapping,
                busyReason = if (isOverlapping) "Busy" else null
            )
        }
    }

    private fun parseSlotToMinutes(slotText: String): Int {
        val normalized = slotText.trim().uppercase(Locale.US)
        val parts = normalized.split(" ")
        if (parts.size < 2) return 600
        val hm = parts[0].split(":")
        val hour12 = hm.getOrNull(0)?.toIntOrNull() ?: return 600
        val minute = hm.getOrNull(1)?.toIntOrNull() ?: 0
        val isPm = parts[1].startsWith("P")
        val hour24 = when {
            isPm && hour12 != 12 -> hour12 + 12
            !isPm && hour12 == 12 -> 0
            else -> hour12
        }
        return hour24 * 60 + minute
    }

    // --- Booking Creation & Processing ---
    suspend fun createMultiServiceBooking(
        customerId: Long,
        services: List<ServiceItem>,
        staffId: Long,
        date: String,
        timeSlot: String,
        paymentMethod: PaymentMethod,
        notes: String,
        promoCode: String? = null,
        discountAmount: Double = 0.0,
        serviceAddress: String = "",
        upiTransactionRef: String = "",
        payerUpiId: String = ""
    ): Result<Booking> {
        if (services.isEmpty()) {
            return Result.failure(Exception("Please select at least one service"))
        }
        val cleanMehndiAddress = sanitizeCustomerAddress(serviceAddress)
        val requiresMehndiAddress = containsMehndiService(services)
        if (requiresMehndiAddress && cleanMehndiAddress.length < 8) {
            return Result.failure(Exception("Mehndi booking ke liye apna complete address daalna compulsory hai."))
        }
        val primaryService = services.first()
        val combinedName = services.joinToString(", ") { it.name }
        val combinedDuration = services.sumOf { it.durationMinutes }
        val subtotal = services.sumOf { it.price }
        val finalAmount = (subtotal - discountAmount).coerceAtLeast(0.0)

        val customer = _customers.value.firstOrNull { it.id == customerId }
            ?: _currentCustomer.value
            ?: Customer(1L, "Guest", "", "", "")
        val staff = _staffList.value.firstOrNull { it.id == staffId }
            ?: _staffList.value.first()

        // If customer entered a real address for Mehndi and their profile address was empty, remember it for future Mehndi bookings
        if (requiresMehndiAddress && cleanMehndiAddress.isNotBlank() && customer.accountStatus != "GUEST" && sanitizeCustomerAddress(customer.address).isBlank()) {
            val updatedCust = upsertCustomerLocally(customer.copy(address = cleanMehndiAddress), setAsActive = _currentCustomer.value?.id == customer.id)
            val ds = firestoreDataSource
            if (ds != null) {
                firestoreScope?.launch {
                    ds.upsertCustomerProfile(updatedCust, _parlourSettings.value.adminEmails)
                }
            }
        }

        val baseBookingId = (_bookings.value.maxOfOrNull { it.id } ?: 500L) + 1L
        val newBookingId = if (firestoreDataSource != null) {
            maxOf(baseBookingId, System.currentTimeMillis())
        } else {
            baseBookingId
        }
        val bookingRef = "KB-" + (1000 + (newBookingId % 9000))
        val currentSalon = _activeSalon.value ?: _salons.value.firstOrNull()
        val appliedOfferObj = if (!promoCode.isNullOrBlank()) {
            _offerCoupons.value.firstOrNull { it.code.equals(promoCode.trim(), ignoreCase = true) }
        } else null
        val offerTitlePart = appliedOfferObj?.title?.takeIf { it.isNotBlank() }
            ?: if (promoCode.equals("REWARD20", ignoreCase = true)) "Flat 20% OFF Reward" else null
        val offerPercentPart = appliedOfferObj?.discountPercent
            ?: if (promoCode.equals("REWARD20", ignoreCase = true)) 20 else null

        val mehndiServices = services.filter { isMehndiService(it) }
        val formattedNotes = buildString {
            if (mehndiServices.isNotEmpty()) {
                append("Mehndi Pattern: ${mehndiServices.joinToString(", ") { it.name }}")
            }
            if (requiresMehndiAddress && cleanMehndiAddress.isNotBlank()) {
                if (isNotEmpty()) append(" | ")
                append("Mehndi Address: $cleanMehndiAddress")
            }
            if (!promoCode.isNullOrBlank() && discountAmount > 0) {
                if (isNotEmpty()) append(" | ")
                val cleanCode = promoCode.trim().uppercase(Locale.getDefault())
                val offerDescriptor = buildString {
                    append(cleanCode)
                    if (!offerTitlePart.isNullOrBlank()) {
                        append(" ($offerTitlePart)")
                    } else if (offerPercentPart != null && offerPercentPart > 0) {
                        append(" ($offerPercentPart% OFF)")
                    }
                }
                append("Offer Applied: $offerDescriptor | Discount: ₹${discountAmount.toInt()} | Original: ₹${subtotal.toInt()}")
            }
            if (upiTransactionRef.isNotBlank()) {
                if (isNotEmpty()) append(" | ")
                append("UPI Ref: ${upiTransactionRef.trim().take(35)}")
            }
            if (payerUpiId.isNotBlank()) {
                if (isNotEmpty()) append(" | ")
                append("Payer UPI: ${payerUpiId.trim().take(80)}")
            }
            if (notes.isNotBlank()) {
                if (isNotEmpty()) append(" | ")
                append(notes.trim())
            }
        }.take(500)

        val booking = Booking(
            id = newBookingId,
            bookingRef = bookingRef,
            customerId = customer.id,
            customerName = customer.fullName,
            customerPhone = customer.phone,
            serviceId = primaryService.id,
            serviceName = combinedName,
            serviceDurationMinutes = combinedDuration,
            staffId = staff.id,
            staffName = staff.fullName,
            date = date,
            timeSlot = timeSlot,
            status = BookingStatus.CONFIRMED,
            amount = finalAmount,
            paymentMethod = paymentMethod,
            paymentStatus = if (paymentMethod == PaymentMethod.CASH) PaymentStatus.PENDING else PaymentStatus.PAID,
            notes = formattedNotes,
            createdAt = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date()),
            salonId = currentSalon?.id ?: 1L,
            salonName = currentSalon?.name ?: "Khushi Beauty Parlour"
        )

        val auditEntry = buildAuditEntry(
            actionType = "BOOKING_CREATED",
            actorRole = customer.fullName,
            title = "Booking Created (#$bookingRef)",
            details = "$combinedName • $date at $timeSlot • ₹${finalAmount.toInt()}"
        )

        val ds = firestoreDataSource
        val savedBooking = if (ds != null) {
            val cloudResult = runCatching {
                ds.createBookingAndLogAudit(
                    booking = booking,
                    auditLog = auditEntry,
                    staffEmail = staff.email,
                    authorizedEmails = collectAuthorizedOperatorEmails(staff.email)
                )
            }.getOrElse { Result.failure(it) }
            val syncedBooking = if (cloudResult.isSuccess) {
                cloudResult.getOrDefault(booking)
            } else {
                val err = cloudResult.exceptionOrNull()
                if (err != null) {
                    _firestoreSyncError.value = "Saved locally • Cloud sync pending: ${extractFriendlyError(err)}"
                }
                booking
            }
            if (_bookings.value.none { it.id == syncedBooking.id }) {
                _bookings.value = listOf(syncedBooking) + _bookings.value
            }
            persistBookings()
            prependAuditEntryLocally(auditEntry)
            syncedBooking
        } else {
            _bookings.value = listOf(booking) + _bookings.value
            persistBookings()
            prependAuditEntryLocally(auditEntry)
            booking
        }

        val paymentRecord = PaymentRecord(
            id = (_payments.value.maxOfOrNull { it.id } ?: 700L) + 1L,
            bookingId = booking.id,
            bookingRef = booking.bookingRef,
            serviceName = combinedName,
            amount = finalAmount,
            paymentMethod = paymentMethod,
            paymentStatus = booking.paymentStatus,
            transactionId = upiTransactionRef.trim().ifBlank { "TXN-" + UUID.randomUUID().toString().take(8).uppercase() },
            paymentDate = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date()),
            invoiceNumber = "INV-" + (2000 + (newBookingId % 8000)),
            salonId = currentSalon?.id ?: 1L
        )
        _payments.value = listOf(paymentRecord) + _payments.value

        val platformFee = finalAmount * 0.05
        val salonPayable = finalAmount - platformFee
        val commissionRecord = CommissionRecord(
            id = (_commissionRecords.value.maxOfOrNull { it.id } ?: 300L) + 1L,
            salonId = currentSalon?.id ?: 1L,
            salonName = currentSalon?.name ?: "Khushi Beauty Parlour",
            bookingId = booking.id,
            bookingAmount = finalAmount,
            commissionAmount = platformFee,
            salonPayable = salonPayable,
            status = if (paymentMethod == PaymentMethod.CASH) "PENDING" else "SETTLED",
            date = "Just now"
        )
        _commissionRecords.value = listOf(commissionRecord) + _commissionRecords.value

        appContext?.let { ctx ->
            ParlourNotificationHelper.scheduleBookingReminders(ctx, savedBooking)
        }
        addNotification(
            title = "Booking Confirmed ($bookingRef)",
            message = "$combinedName on $date at $timeSlot with ${staff.fullName}. 1-day & 2-hour reminders set!",
            type = "BOOKING",
            audience = "CUSTOMER",
            bookingId = savedBooking.id,
            customerPhone = savedBooking.customerPhone,
            reminderTag = "1d & 2h Auto-Alert"
        )
        addNotification(
            title = "New Appointment: ${savedBooking.customerName} ($bookingRef)",
            message = "$combinedName on $date at $timeSlot • ₹${finalAmount.toInt()} • Stylist: ${staff.fullName}",
            type = "BOOKING",
            audience = "ADMIN",
            bookingId = savedBooking.id,
            customerPhone = savedBooking.customerPhone,
            showSystemAlert = false
        )
        addNotification(
            title = "Assigned Service ($bookingRef)",
            message = "${savedBooking.customerName} booked $combinedName on $date at $timeSlot with ${staff.fullName}.",
            type = "BOOKING",
            audience = "STAFF",
            bookingId = savedBooking.id,
            customerPhone = savedBooking.customerPhone,
            showSystemAlert = false
        )

        return Result.success(savedBooking)
    }

    suspend fun createBooking(
        customerId: Long,
        serviceId: Long,
        staffId: Long,
        date: String,
        timeSlot: String,
        paymentMethod: PaymentMethod,
        notes: String
    ): Result<Booking> {
        val service = _services.value.firstOrNull { it.id == serviceId }
            ?: return Result.failure(Exception("Service not found"))
        return createMultiServiceBooking(
            customerId = customerId,
            services = listOf(service),
            staffId = staffId,
            date = date,
            timeSlot = timeSlot,
            paymentMethod = paymentMethod,
            notes = notes
        )
    }

    fun recordFailedUpiPayment(
        sessionId: String,
        serviceName: String,
        amount: Double,
        reason: String
    ) {
        val currentSalon = _activeSalon.value ?: _salons.value.firstOrNull()
        val customer = _currentCustomer.value
        val failedRecord = PaymentRecord(
            id = (_payments.value.maxOfOrNull { it.id } ?: 700L) + 1L,
            bookingId = 0L,
            bookingRef = sessionId,
            serviceName = serviceName.ifBlank { "Salon Service" },
            amount = amount,
            paymentMethod = PaymentMethod.UPI,
            paymentStatus = PaymentStatus.FAILED,
            transactionId = sessionId,
            paymentDate = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date()),
            invoiceNumber = "FAIL-" + sessionId.takeLast(6),
            salonId = currentSalon?.id ?: 1L
        )
        _payments.value = listOf(failedRecord) + _payments.value
        val auditEntry = buildAuditEntry(
            actionType = "UPI_PAYMENT_FAILED",
            actorRole = customer?.fullName ?: "Customer",
            title = "UPI Payment Failed ($sessionId)",
            details = "$serviceName • ₹${amount.toInt()} • $reason"
        )
        prependAuditEntryLocally(auditEntry)
        addNotification(
            title = "UPI Payment Failed",
            message = "₹${amount.toInt()} ka UPI payment 10 minute ke andar complete nahi hua ($serviceName). Dobara booking try karein.",
            type = "PAYMENT",
            audience = "CUSTOMER",
            customerPhone = customer?.phone.orEmpty(),
            showSystemAlert = false
        )
    }

    fun updateBookingStatus(bookingId: Long, newStatus: BookingStatus) {
        var targetRef = ""
        var targetService = ""
        val todayCompletedKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        _bookings.value = _bookings.value.map {
            if (it.id == bookingId) {
                targetRef = it.bookingRef
                targetService = it.serviceName
                it.copy(
                    status = newStatus,
                    paymentStatus = if (newStatus == BookingStatus.COMPLETED) PaymentStatus.PAID else it.paymentStatus,
                    completedDate = if (newStatus == BookingStatus.COMPLETED) todayCompletedKey else ""
                )
            } else it
        }
        if (targetRef.isNotEmpty()) {
            persistBookings()
            val statusLabel = when (newStatus) {
                BookingStatus.CONFIRMED -> "Confirmed"
                BookingStatus.IN_PROGRESS -> "In Progress"
                BookingStatus.COMPLETED -> "Completed"
                BookingStatus.CANCELLED -> "Cancelled"
                BookingStatus.PENDING -> "Pending"
            }
            val auditEntry = buildAuditEntry(
                actionType = "BOOKING_${newStatus.name}",
                actorRole = currentActorLabel(),
                title = "Booking #$targetRef $statusLabel",
                details = "$targetService marked $statusLabel"
            )
            prependAuditEntryLocally(auditEntry)
            val ds = firestoreDataSource
            if (ds != null) {
                firestoreScope?.launch {
                    val res = ds.updateBookingStatus(bookingId, newStatus, auditEntry)
                    if (res.isFailure) {
                        _firestoreSyncError.value = extractFriendlyError(
                            res.exceptionOrNull() ?: Exception("Booking status update failed")
                        )
                    }
                }
            }
            val updatedBooking = _bookings.value.firstOrNull { it.id == bookingId }
            addNotification(
                title = "Booking #$targetRef $statusLabel",
                message = "$targetService appointment status updated to $statusLabel.",
                type = "BOOKING",
                audience = "ALL",
                bookingId = bookingId,
                customerPhone = updatedBooking?.customerPhone.orEmpty()
            )
            if (newStatus == BookingStatus.COMPLETED) {
                addNotification(
                    title = "Service Completed! Rate Your Experience ★",
                    message = "Aapki $targetService complete ho gayi! Tap karke apna review aur optional photo share karein.",
                    type = "REVIEW_REQUEST",
                    audience = "CUSTOMER",
                    bookingId = bookingId,
                    customerPhone = updatedBooking?.customerPhone.orEmpty(),
                    reminderTag = "Share Review + Photo",
                    showSystemAlert = true
                )
            }
        }
    }

    fun assignStaffToBooking(bookingId: Long, staffId: Long) {
        val staff = _staffList.value.firstOrNull { it.id == staffId } ?: return
        var targetRef = ""
        _bookings.value = _bookings.value.map {
            if (it.id == bookingId) {
                targetRef = it.bookingRef
                it.copy(staffId = staff.id, staffName = staff.fullName)
            } else it
        }
        if (targetRef.isNotEmpty()) {
            persistBookings()
            val auditEntry = buildAuditEntry(
                actionType = "STAFF_ASSIGNED",
                actorRole = currentActorLabel(),
                title = "Stylist Assigned (#$targetRef)",
                details = "${staff.fullName} assigned to booking #$targetRef"
            )
            prependAuditEntryLocally(auditEntry)
            val ds = firestoreDataSource
            if (ds != null) {
                firestoreScope?.launch {
                    val res = ds.assignStaffToBooking(
                        bookingId = bookingId,
                        staffId = staffId,
                        staffName = staff.fullName,
                        staffEmail = staff.email,
                        authorizedEmails = collectAuthorizedOperatorEmails(staff.email),
                        auditLog = auditEntry
                    )
                    if (res.isFailure) {
                        _firestoreSyncError.value = extractFriendlyError(
                            res.exceptionOrNull() ?: Exception("Staff assignment sync failed")
                        )
                    }
                }
            }
            addNotification("Stylist Assigned", "${staff.fullName} assigned to booking #$targetRef.", "BOOKING")
        }
    }

    fun toggleStaffDuty(staffId: Long, isAvailable: Boolean) {
        _staffList.value = _staffList.value.map {
            if (it.id == staffId) it.copy(isAvailable = isAvailable) else it
        }
        if (_currentStaff.value?.id == staffId) {
            _currentStaff.value = _currentStaff.value?.copy(isAvailable = isAvailable)
        }
        _staffClockTimestamp.value = if (isAvailable) {
            SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
        } else {
            null
        }
        val ds = firestoreDataSource
        if (ds != null) {
            firestoreScope?.launch {
                val res = ds.updateStaffAvailability(staffId, isAvailable)
                if (res.isFailure) {
                    _firestoreSyncError.value = extractFriendlyError(
                        res.exceptionOrNull() ?: Exception("Staff duty sync failed")
                    )
                }
            }
        }
    }

    fun toggleStaffClockIn(staffId: Long) {
        val current = _staffList.value.firstOrNull { it.id == staffId } ?: _currentStaff.value ?: return
        toggleStaffDuty(staffId, !current.isAvailable)
    }

    fun toggleStaffAvailability(staffId: Long) {
        val current = _staffList.value.firstOrNull { it.id == staffId } ?: return
        toggleStaffDuty(staffId, !current.isAvailable)
    }

    fun approveStaffMember(staffId: Long) = approveStaff(staffId)

    fun approveStaff(staffId: Long) {
        var approvedStaff: StaffMember? = null
        _staffList.value = _staffList.value.map {
            if (it.id == staffId) {
                val updated = it.copy(isApproved = true)
                approvedStaff = updated
                updated
            } else it
        }
        val ds = firestoreDataSource
        if (ds != null && approvedStaff != null) {
            firestoreScope?.launch {
                val res = ds.updateStaffApproved(staffId, true, approvedStaff!!.isAvailable)
                if (res.isFailure) {
                    _firestoreSyncError.value = extractFriendlyError(
                        res.exceptionOrNull() ?: Exception("Staff approval sync failed")
                    )
                }
            }
        }
        addNotification("Staff Approved", "Staff member #$staffId approved for active duties.", "STAFF")
    }

    fun addService(service: ServiceItem) {
        val newId = (_services.value.maxOfOrNull { it.id } ?: 100L) + 1L
        val created = service.copy(id = newId)
        _services.value = _services.value + created
        persistServices()
        val auditEntry = buildAuditEntry(
            actionType = "SERVICE_ADDED",
            actorRole = currentActorLabel(),
            title = "Service Added",
            details = "${created.name} (${created.category}) • ₹${created.price.toInt()}"
        )
        prependAuditEntryLocally(auditEntry)
        val ds = firestoreDataSource
        if (ds != null) {
            firestoreScope?.launch {
                val res = ds.addService(created, auditEntry)
                if (res.isFailure) {
                    _firestoreSyncError.value = extractFriendlyError(
                        res.exceptionOrNull() ?: Exception("Add service sync failed")
                    )
                }
            }
        }
        addNotification("New Service Added", "${service.name} added to salon catalogue.", "SERVICE")
    }

    fun updateService(service: ServiceItem) {
        _services.value = _services.value.map {
            if (it.id == service.id) service else it
        }
        persistServices()
        val auditEntry = buildAuditEntry(
            actionType = "SERVICE_UPDATED",
            actorRole = currentActorLabel(),
            title = "Service Updated",
            details = "${service.name} • ₹${service.price.toInt()}"
        )
        prependAuditEntryLocally(auditEntry)
        val ds = firestoreDataSource
        if (ds != null) {
            firestoreScope?.launch {
                val res = ds.updateService(service, auditEntry)
                if (res.isFailure) {
                    _firestoreSyncError.value = extractFriendlyError(
                        res.exceptionOrNull() ?: Exception("Update service sync failed")
                    )
                }
            }
        }
    }

    fun updateServicePrice(serviceId: Long, newPrice: Double) {
        val sanitizedPrice = newPrice.coerceAtLeast(1.0)
        var serviceName = ""
        var oldPrice = 0.0
        var newOriginalPrice = sanitizedPrice
        _services.value = _services.value.map {
            if (it.id == serviceId) {
                serviceName = it.name
                oldPrice = it.price
                newOriginalPrice = maxOf(it.originalPrice, sanitizedPrice)
                it.copy(
                    price = sanitizedPrice,
                    originalPrice = newOriginalPrice
                )
            } else it
        }
        if (serviceName.isNotEmpty()) {
            persistServices()
            val auditEntry = buildAuditEntry(
                actionType = "PRICE_EDITED",
                actorRole = currentActorLabel(),
                title = "Price Edited ($serviceName)",
                details = "₹${oldPrice.toInt()} → ₹${sanitizedPrice.toInt()}"
            )
            prependAuditEntryLocally(auditEntry)
            val ds = firestoreDataSource
            if (ds != null) {
                firestoreScope?.launch {
                    val res = ds.updateServicePrice(serviceId, sanitizedPrice, newOriginalPrice, auditEntry)
                    if (res.isFailure) {
                        _firestoreSyncError.value = extractFriendlyError(
                            res.exceptionOrNull() ?: Exception("Service price sync failed")
                        )
                    }
                }
            }
            addNotification("Price Updated", "$serviceName price updated to ₹${sanitizedPrice.toInt()}.", "SERVICE")
        }
    }

    fun toggleCouponActive(couponId: Long) {
        var updatedOffer: OfferCoupon? = null
        _offerCoupons.value = _offerCoupons.value.map {
            if (it.id == couponId) {
                val toggled = it.copy(isActive = !it.isActive)
                updatedOffer = toggled
                toggled
            } else it
        }
        val offer = updatedOffer ?: return
        persistOffers()
        val auditEntry = buildAuditEntry(
            actionType = "OFFER_TOGGLED",
            actorRole = currentActorLabel(),
            title = "Promo ${offer.code} ${if (offer.isActive) "Activated" else "Paused"}",
            details = "Offer code ${offer.code} is now ${if (offer.isActive) "Active" else "Paused"}"
        )
        prependAuditEntryLocally(auditEntry)
        val ds = firestoreDataSource
        if (ds != null) {
            firestoreScope?.launch {
                val res = ds.upsertOffer(offer, auditEntry)
                if (res.isFailure) {
                    _firestoreSyncError.value = extractFriendlyError(
                        res.exceptionOrNull() ?: Exception("Offer sync failed")
                    )
                }
            }
        }
        addNotification(
            "Promo Code ${if (offer.isActive) "Activated" else "Paused"}",
            "${offer.code} is now ${if (offer.isActive) "active" else "paused"} for customers.",
            "PROMO"
        )
    }

    fun deleteService(serviceId: Long) {
        val removedName = _services.value.firstOrNull { it.id == serviceId }?.name ?: "#$serviceId"
        _services.value = _services.value.filter { it.id != serviceId }
        persistServices()
        val auditEntry = buildAuditEntry(
            actionType = "SERVICE_DELETED",
            actorRole = currentActorLabel(),
            title = "Service Deleted",
            details = "$removedName removed from catalogue"
        )
        prependAuditEntryLocally(auditEntry)
        val ds = firestoreDataSource
        if (ds != null) {
            firestoreScope?.launch {
                val res = ds.deleteService(serviceId, auditEntry)
                if (res.isFailure) {
                    _firestoreSyncError.value = extractFriendlyError(
                        res.exceptionOrNull() ?: Exception("Delete service sync failed")
                    )
                }
            }
        }
    }

    fun cancelBooking(bookingId: Long) {
        updateBookingStatus(bookingId, BookingStatus.CANCELLED)
        addNotification("Booking Cancelled", "Booking #$bookingId was cancelled.", "BOOKING")
    }

    fun rescheduleBooking(bookingId: Long, newDate: String, newTimeSlot: String) {
        var targetRef = ""
        _bookings.value = _bookings.value.map {
            if (it.id == bookingId) {
                targetRef = it.bookingRef
                it.copy(
                    date = newDate,
                    timeSlot = newTimeSlot,
                    status = BookingStatus.CONFIRMED
                )
            } else it
        }
        if (targetRef.isNotEmpty()) {
            persistBookings()
            val auditEntry = buildAuditEntry(
                actionType = "BOOKING_RESCHEDULED",
                actorRole = currentActorLabel(),
                title = "Booking Rescheduled (#$targetRef)",
                details = "Rescheduled to $newDate at $newTimeSlot"
            )
            prependAuditEntryLocally(auditEntry)
            val ds = firestoreDataSource
            if (ds != null) {
                firestoreScope?.launch {
                    val res = ds.rescheduleBooking(bookingId, newDate, newTimeSlot, auditEntry)
                    if (res.isFailure) {
                        _firestoreSyncError.value = extractFriendlyError(
                            res.exceptionOrNull() ?: Exception("Reschedule sync failed")
                        )
                    }
                }
            }
            val updatedBooking = _bookings.value.firstOrNull { it.id == bookingId }
            if (updatedBooking != null) {
                appContext?.let { ctx ->
                    ParlourNotificationHelper.scheduleBookingReminders(ctx, updatedBooking)
                }
            }
        }
        val targetBooking = _bookings.value.firstOrNull { it.id == bookingId }
        addNotification(
            title = "Booking Rescheduled (${targetBooking?.bookingRef ?: "#$bookingId"})",
            message = "Appointment moved to $newDate at $newTimeSlot. 1-day & 2-hour reminders updated.",
            type = "BOOKING",
            audience = "ALL",
            bookingId = bookingId,
            customerPhone = targetBooking?.customerPhone.orEmpty()
        )
    }

    fun updateCustomerProfile(
        id: Long,
        name: String,
        email: String,
        phone: String,
        address: String,
        gender: String,
        dob: String
    ) {
        val cleanName = name.trim()
        val cleanEmail = email.trim()
        val cleanDigits = phone.filter { it.isDigit() }.takeLast(10)
        val cleanPhone = if (cleanDigits.length == 10) "+91 $cleanDigits" else phone.trim()
        val cleanAddress = sanitizeCustomerAddress(address)
        val base = _customers.value.firstOrNull { it.id == id }
            ?: _currentCustomer.value?.takeIf { it.id == id }
            ?: Customer(
                id = if (id > 0L) id else ((_customers.value.maxOfOrNull { it.id } ?: 100L) + 1L),
                fullName = cleanName,
                email = cleanEmail,
                phone = cleanPhone,
                address = cleanAddress,
                gender = gender.ifBlank { "Female" },
                dateOfBirth = dob.trim(),
                accountStatus = "ACTIVE"
            )
        val updated = base.copy(
            fullName = cleanName,
            email = cleanEmail,
            phone = cleanPhone,
            address = cleanAddress,
            gender = gender.ifBlank { "Female" },
            dateOfBirth = dob.trim(),
            accountStatus = "ACTIVE"
        )
        val saved = upsertCustomerLocally(updated, setAsActive = true)
        val ds = firestoreDataSource
        if (ds != null) {
            firestoreScope?.launch {
                ds.upsertCustomerProfile(saved, _parlourSettings.value.adminEmails)
            }
        }
    }

    /**
     * Adds a new customer from the Admin / Super Admin Customers directory.
     * Appends the customer at the bottom of the list with today's join date without
     * altering the currently signed-in customer session.
     */
    fun addCustomerByAdmin(
        fullName: String,
        phone: String,
        email: String = "",
        address: String = "",
        notes: String = "",
        actorRole: String = "Admin"
    ): Result<Customer> {
        val cleanName = fullName.trim()
        val cleanDigits = phone.filter { it.isDigit() }.takeLast(10)
        if (cleanName.length < 2) {
            return Result.failure(IllegalArgumentException("Please enter customer name (at least 2 letters)."))
        }
        if (cleanDigits.length != 10) {
            return Result.failure(IllegalArgumentException("Please enter a valid 10-digit phone number."))
        }
        val cleanEmail = email.trim()
        val cleanAddress = sanitizeCustomerAddress(address)
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val nextId = (_customers.value.maxOfOrNull { it.id } ?: 100L) + 1L
        val newCustomer = Customer(
            id = nextId,
            fullName = cleanName,
            email = cleanEmail,
            phone = "+91 $cleanDigits",
            address = cleanAddress,
            gender = "Female",
            accountStatus = "ACTIVE",
            createdAt = todayStr,
            notes = notes.trim()
        )
        val saved = upsertCustomerLocally(newCustomer, setAsActive = false)
        recordAuditLog(
            actorRole = actorRole,
            actionType = "CUSTOMER_ADDED",
            title = "Added customer ${saved.fullName} (${saved.phone})",
            details = "Joined on ${saved.createdAt}"
        )
        return Result.success(saved)
    }

    /**
     * Updates an existing customer's details & notes from Admin / Super Admin Customer Detail view.
     */
    fun updateCustomerDetailsByAdmin(
        customerId: Long,
        fullName: String,
        phone: String,
        email: String,
        address: String,
        notes: String,
        actorRole: String = "Admin"
    ): Result<Customer> {
        val existing = _customers.value.firstOrNull { it.id == customerId }
            ?: return Result.failure(IllegalArgumentException("Customer not found."))
        val cleanName = fullName.trim().ifBlank { existing.fullName }
        val cleanDigits = phone.filter { it.isDigit() }.takeLast(10)
        val formattedPhone = if (cleanDigits.length == 10) "+91 $cleanDigits" else phone.trim().ifBlank { existing.phone }
        val updated = existing.copy(
            fullName = cleanName,
            phone = formattedPhone,
            email = email.trim(),
            address = sanitizeCustomerAddress(address),
            notes = notes.trim()
        )
        val updatedList = _customers.value.map { if (it.id == customerId) updated else it }
        _customers.value = updatedList
        localStorage?.saveCustomers(updatedList)
        if (_currentCustomer.value?.id == customerId) {
            _currentCustomer.value = updated
            localStorage?.saveActiveCustomerProfile(updated)
        }
        recordAuditLog(
            actorRole = actorRole,
            actionType = "CUSTOMER_UPDATED",
            title = "Updated customer ${updated.fullName}",
            details = if (updated.notes.isNotBlank()) "Notes: ${updated.notes}" else "Contact details updated"
        )
        return Result.success(updated)
    }

    fun markNotificationAsRead(id: Long) {
        _notifications.value = _notifications.value.map {
            if (it.id == id) it.copy(isRead = true) else it
        }
        persistNotifications()
    }

    // --- Salon Partner Onboarding & SaaS Management ---
    fun applyForSalonPartner(
        salonName: String,
        ownerName: String,
        phone: String,
        email: String,
        city: String,
        selectedPlan: String
    ): SalonPartnerApplication {
        val newId = (_partnerApplications.value.maxOfOrNull { it.id } ?: 10L) + 1L
        val app = SalonPartnerApplication(
            id = newId,
            salonName = salonName,
            ownerName = ownerName,
            phone = phone,
            email = email,
            city = city,
            selectedPlan = selectedPlan,
            status = "PENDING",
            appliedDate = "Just now"
        )
        _partnerApplications.value = listOf(app) + _partnerApplications.value
        addNotification(
            "New Salon Onboarding Application",
            "$salonName ($city) applied for Cloud Partner onboarding ($selectedPlan).",
            "MARKETPLACE"
        )
        return app
    }

    fun verifySalonPartner(appId: Long) {
        val app = _partnerApplications.value.firstOrNull { it.id == appId } ?: return
        _partnerApplications.value = _partnerApplications.value.map {
            if (it.id == appId) it.copy(status = "VERIFIED") else it
        }

        // Add to active verified salons in marketplace
        val newSalonId = (_salons.value.maxOfOrNull { it.id } ?: 10L) + 1L
        val newSalon = Salon(
            id = newSalonId,
            name = app.salonName,
            tagline = "Premium Beauty & Styling Studio",
            address = "Main Market Road",
            city = app.city,
            distanceKm = 3.5,
            rating = 5.0f,
            reviewsCount = 1,
            imageUrl = "",
            isVerified = true,
            subscriptionPlan = app.selectedPlan,
            commissionRatePercent = if (app.selectedPlan == "Enterprise") 3.0 else 5.0,
            phone = app.phone,
            ownerName = app.ownerName,
            ownerEmail = app.email
        )
        _salons.value = _salons.value + newSalon
        _platformMetrics.value = _platformMetrics.value.copy(
            totalSalons = _platformMetrics.value.totalSalons + 1,
            verifiedSalons = _platformMetrics.value.verifiedSalons + 1,
            pendingVerifications = maxOf(0, _platformMetrics.value.pendingVerifications - 1)
        )
        addNotification("Salon Verified", "${app.salonName} is now live on Khushi Beauty Cloud!", "SALON")
    }

    fun upgradeSalonSubscription(salonId: Long, newPlan: String) {
        _salons.value = _salons.value.map {
            if (it.id == salonId) it.copy(subscriptionPlan = newPlan) else it
        }
        if (_activeSalon.value?.id == salonId) {
            _activeSalon.value = _activeSalon.value?.copy(subscriptionPlan = newPlan)
        }
        addNotification("Subscription Upgraded", "Salon subscription upgraded to $newPlan plan.", "SAAS")
    }

    // --- Inventory Management ---
    fun updateInventoryStock(itemId: Long, newQuantity: Int) {
        _inventory.value = _inventory.value.map {
            if (it.id == itemId) it.copy(quantity = newQuantity, isLowStock = newQuantity <= it.minStockAlert) else it
        }
    }

    fun addNotification(
        title: String,
        message: String,
        type: String = "INFO",
        audience: String = "ALL",
        bookingId: Long = 0L,
        customerPhone: String = "",
        reminderTag: String = "",
        showSystemAlert: Boolean = true
    ) {
        val nextId = (_notifications.value.maxOfOrNull { it.id } ?: 0L) + 1L
        val newNotif = NotificationItem(
            id = nextId,
            title = title,
            message = message,
            timestamp = ParlourNotificationHelper.formatShortTimestamp(),
            isRead = false,
            type = type,
            audience = audience,
            bookingId = bookingId,
            customerPhone = customerPhone,
            reminderTag = reminderTag
        )
        _notifications.value = (listOf(newNotif) + _notifications.value).take(120)
        persistNotifications()
        if (showSystemAlert) {
            appContext?.let { ctx ->
                ParlourNotificationHelper.showInstantNotification(
                    context = ctx,
                    notificationId = (nextId % 100000L).toInt(),
                    title = title,
                    message = message
                )
            }
        }
    }

    fun getNotificationsForRole(role: UserRole): List<NotificationItem> {
        val roleAudience = when (role) {
            UserRole.CUSTOMER -> "CUSTOMER"
            UserRole.STAFF -> "STAFF"
            UserRole.SALON_OWNER, UserRole.ADMIN -> "ADMIN"
        }
        return _notifications.value.filter { notif ->
            notif.audience.equals("ALL", ignoreCase = true) ||
                notif.audience.equals(roleAudience, ignoreCase = true) ||
                (role == UserRole.ADMIN && notif.audience.equals("STAFF", ignoreCase = true))
        }
    }

    fun markAllNotificationsAsRead() {
        _notifications.value = _notifications.value.map { it.copy(isRead = true) }
        persistNotifications()
    }

    fun getAdminMetrics(): AdminMetrics {
        val totalCust = _customers.value.size.toLong() + 12498L // Scaled platform baseline (12.5K)
        val staffCount = _staffList.value.size
        val bookingCount = _bookings.value.size + 8397 // Scaled platform baseline (8.4K)
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val todayBookings = _bookings.value.count { it.date == todayStr || it.date == "2024-11-14" }
        val upcomingBookings = _bookings.value.count { it.status == BookingStatus.CONFIRMED }
        val totalRevenue = 48750.0 + _payments.value.filter { it.paymentStatus == PaymentStatus.PAID }.sumOf { it.amount }
        val pendingPayments = _payments.value.filter { it.paymentStatus == PaymentStatus.PENDING }.sumOf { it.amount }
        val completedServices = _bookings.value.count { it.status == BookingStatus.COMPLETED }
        val cancelled = _bookings.value.count { it.status == BookingStatus.CANCELLED }

        return AdminMetrics(
            totalCustomers = totalCust,
            totalStaff = staffCount,
            totalBookings = bookingCount,
            todayBookings = todayBookings,
            upcomingBookings = upcomingBookings,
            totalRevenue = totalRevenue,
            pendingPayments = pendingPayments,
            completedServices = completedServices,
            cancelledAppointments = cancelled
        )
    }

    private fun loadInitialMockData() {
        // 1. Initial Salons in Marketplace
        val defaultSalons = listOf(
            Salon(
                id = 1L,
                name = "Khushi Beauty Parlour",
                tagline = "Your Beauty. Your Confidence. Your Happiness.",
                address = "Kunjalpur Road, City Center",
                city = "Hathras, UP",
                distanceKm = 2.5,
                rating = 4.8f,
                reviewsCount = 2450,
                imageUrl = "",
                isVerified = true,
                subscriptionPlan = "PRO",
                commissionRatePercent = 5.0,
                phone = "+91 9410448040",
                totalBookings = 1250,
                monthlyRevenue = 248500.0,
                monthlyCommission = 12500.0,
                status = "Active",
                ownerName = "Khushi Patel",
                ownerEmail = "khushi.patel@khushibeauty.com"
            ),
            Salon(
                id = 2L,
                name = "Khushi Luxury Spa & Salon",
                tagline = "Organic Botanical Therapies & Bridal Suite",
                address = "Civil Lines, Near Clock Tower",
                city = "Hathras, UP",
                distanceKm = 4.1,
                rating = 4.9f,
                reviewsCount = 1280,
                imageUrl = "",
                isVerified = true,
                subscriptionPlan = "ENTERPRISE",
                commissionRatePercent = 3.0,
                phone = "+91 9410448041",
                totalBookings = 890,
                monthlyRevenue = 182000.0,
                monthlyCommission = 5460.0,
                status = "Active",
                ownerName = "Garv Katara",
                ownerEmail = "kataragarv388@gmail.com"
            ),
            Salon(
                id = 3L,
                name = "Glow & Glamour Beauty Studio",
                tagline = "Contemporary Styling & Hair Color Studio",
                address = "MG Road, Commercial Complex",
                city = "Aligarh, UP",
                distanceKm = 5.8,
                rating = 4.7f,
                reviewsCount = 890,
                imageUrl = "",
                isVerified = true,
                subscriptionPlan = "PRO",
                commissionRatePercent = 5.0,
                phone = "+91 98371 99281",
                totalBookings = 640,
                monthlyRevenue = 124000.0,
                monthlyCommission = 6200.0,
                status = "Active",
                ownerName = "Ritika Sen",
                ownerEmail = "ritika@glowglamour.com"
            ),
            Salon(
                id = 4L,
                name = "Velvet Touch Bridal Lounge",
                tagline = "Bridal Trousseau & HD Airbrush Speciality",
                address = "City Center Mall, 2nd Floor",
                city = "Mathura, UP",
                distanceKm = 6.2,
                rating = 4.6f,
                reviewsCount = 640,
                imageUrl = "",
                isVerified = true,
                subscriptionPlan = "STARTER",
                commissionRatePercent = 8.0,
                phone = "+91 99281 88371",
                totalBookings = 410,
                monthlyRevenue = 92000.0,
                monthlyCommission = 7360.0,
                status = "Active",
                ownerName = "Meera Kapoor",
                ownerEmail = "meera@velvettouch.com"
            )
        )
        _salons.value = defaultSalons
        _activeSalon.value = defaultSalons.first()

        // 2. Subscription Plans
        val defaultPlans = listOf(
            SubscriptionPlan(
                id = 1L,
                name = "Starter",
                tag = "Zero Setup Fee",
                priceMonthly = 0.0,
                commissionRate = 8.0,
                maxStaff = 3,
                maxBranches = 1,
                features = listOf("Marketplace Listing", "Basic Appointments", "3 Staff Members", "Direct Customer Reviews", "8% Commission")
            ),
            SubscriptionPlan(
                id = 2L,
                name = "Pro",
                tag = "Most Popular",
                priceMonthly = 1999.0,
                commissionRate = 5.0,
                maxStaff = 15,
                maxBranches = 3,
                features = listOf("Featured Ranking", "Live Slot Engine", "Up to 15 Staff", "3 Branches", "5% Low Commission", "Automated SMS/WhatsApp"),
                isPopular = true
            ),
            SubscriptionPlan(
                id = 3L,
                name = "Enterprise",
                tag = "For Chains & VIP Studios",
                priceMonthly = 4999.0,
                commissionRate = 3.0,
                maxStaff = 100,
                maxBranches = 10,
                features = listOf("Top 1 Placement", "3% Minimum Commission", "Unlimited Staff", "10 Branches", "Dedicated Account Manager", "Custom ERP Integration")
            )
        )
        _subscriptionPlans.value = defaultPlans

        // 3. Staff Members (Matching Infographic Sneha, Anjali, Riya)
        val defaultStaff = listOf(
            StaffMember(
                id = 1L,
                fullName = "Sneha Sharma",
                email = "sneha.sharma@khushibeauty.com",
                phone = "+91 98765 43210",
                specialization = "Hair & Beauty Expert",
                experienceYears = 8,
                gender = "Female",
                profileImageUrl = "",
                isApproved = true,
                isAvailable = true,
                rating = 4.9f,
                reviewsCount = 142,
                todayAppointmentsCount = 5,
                completedAppointmentsCount = 3,
                earningsToday = 2450.0,
                salaryMonthly = 35000.0,
                salonId = 1L
            ),
            StaffMember(
                id = 2L,
                fullName = "Anjali Verma",
                email = "anjali.verma@khushibeauty.com",
                phone = "+91 98765 43211",
                specialization = "Skin Care & Hydra Facial Expert",
                experienceYears = 6,
                gender = "Female",
                profileImageUrl = "",
                isApproved = true,
                isAvailable = true,
                rating = 4.8f,
                reviewsCount = 98,
                todayAppointmentsCount = 4,
                completedAppointmentsCount = 2,
                earningsToday = 1850.0,
                salaryMonthly = 30000.0,
                salonId = 1L
            ),
            StaffMember(
                id = 3L,
                fullName = "Riya Singh",
                email = "riya.singh@khushibeauty.com",
                phone = "+91 98765 43212",
                specialization = "Nail Artist & Bridal Specialist",
                experienceYears = 5,
                gender = "Female",
                profileImageUrl = "",
                isApproved = true,
                isAvailable = true,
                rating = 4.9f,
                reviewsCount = 112,
                todayAppointmentsCount = 3,
                completedAppointmentsCount = 1,
                earningsToday = 1400.0,
                salaryMonthly = 28000.0,
                salonId = 1L
            ),
            StaffMember(
                id = 4L,
                fullName = "Pooja Patel",
                email = "pooja.patel@khushibeauty.com",
                phone = "+91 98765 43213",
                specialization = "HD Party Makeup & Styling",
                experienceYears = 4,
                gender = "Female",
                profileImageUrl = "",
                isApproved = true,
                isAvailable = false,
                rating = 4.7f,
                reviewsCount = 65,
                todayAppointmentsCount = 2,
                completedAppointmentsCount = 0,
                earningsToday = 900.0,
                salaryMonthly = 24000.0,
                salonId = 1L
            )
        )
        _staffList.value = defaultStaff
        _currentStaff.value = defaultStaff.first()

        // 4. Services Catalogue
        val servicesList = listOf(
            ServiceItem(
                id = 101L,
                name = "Bridal Makeup",
                category = "Makeup",
                description = "Signature royal bridal makeover with HD waterproof finish, luxury lashes, jewelry setting, and designer dupatta draping.",
                durationMinutes = 120,
                price = 4999.0,
                originalPrice = 6999.0,
                rating = 5.0f,
                reviewsCount = 118,
                eligibleStaffIds = listOf(1L, 3L),
                isPopular = true,
                isTrending = true,
                inclusions = listOf("HD Airbrush finish", "Mink eyelash extensions", "Dupatta draping", "Jewelry setting"),
                imageRes = R.drawable.bridal_look_3
            ),
            ServiceItem(
                id = 102L,
                name = "Hair Cut & Style",
                category = "Hair Care",
                description = "Custom precision contour cut, botanical hair wash, and voluminous high-glam blowout styling.",
                durationMinutes = 45,
                price = 499.0,
                originalPrice = 799.0,
                rating = 4.8f,
                reviewsCount = 84,
                eligibleStaffIds = listOf(1L),
                isPopular = true,
                isTrending = false,
                inclusions = listOf("Scalp analysis", "Argan wash", "Precision cut", "Blowout styling"),
                imageRes = R.drawable.bridal_look_1
            ),
            ServiceItem(
                id = 103L,
                name = "Hydra Facial",
                category = "Facial",
                description = "9-step medical-grade hydra dermabrasion, peptide infusion, cold hammer tightening, and brightening LED light therapy.",
                durationMinutes = 60,
                price = 999.0,
                originalPrice = 1499.0,
                rating = 4.9f,
                reviewsCount = 95,
                eligibleStaffIds = listOf(2L),
                isPopular = true,
                isTrending = true,
                inclusions = listOf("Deep vacuum suction", "Salicylic peel", "Peptide infusion", "Cryo ice-globe massage"),
                imageRes = R.drawable.bridal_look_2
            ),
            ServiceItem(
                id = 104L,
                name = "Hair Spa",
                category = "Hair Care",
                description = "Deep restorative argan butter treatment, hot ozone micro-mist steam, and acupressure scalp massage.",
                durationMinutes = 60,
                price = 799.0,
                originalPrice = 1199.0,
                rating = 4.8f,
                reviewsCount = 76,
                eligibleStaffIds = listOf(1L),
                isPopular = true,
                isTrending = false,
                inclusions = listOf("Deep conditioning cream", "Ozone steam therapy", "15-min head massage", "Serum lock"),
                imageRes = R.drawable.bridal_look_4
            ),
            ServiceItem(
                id = 105L,
                name = "Gel Nail Art Extensions",
                category = "Nails",
                description = "Custom sculpted gel nails with French ombre, holographic chrome, or sparkling crystal accents.",
                durationMinutes = 60,
                price = 1299.0,
                originalPrice = 1799.0,
                rating = 4.9f,
                reviewsCount = 59,
                eligibleStaffIds = listOf(3L),
                isPopular = false,
                isTrending = true,
                inclusions = listOf("Sculpted tips", "UV curing", "Chrome polish", "Cuticle nourishment"),
                imageRes = R.drawable.bridal_look_5
            ),
            ServiceItem(
                id = 106L,
                name = "Sara Herbal Anti-Tan Facial",
                category = "Skin Care",
                description = "Natural papaya enzyme and aloe vera botanical formula lifting sun damage and restoring radiant moisture.",
                durationMinutes = 45,
                price = 899.0,
                originalPrice = 1299.0,
                rating = 4.7f,
                reviewsCount = 42,
                eligibleStaffIds = listOf(2L),
                inclusions = listOf("Milk cleanser", "Tan-clear scrub", "Herbal steam", "Tan-defense pack"),
                imageRes = R.drawable.bridal_look_2
            ),
            ServiceItem(
                id = 107L,
                name = "Bridal Full Hand Mehndi",
                category = "Mehndi",
                description = "Intricate Marwari & Rajasthani organic dark-stain henna detailing up to elbows with peacock & floral motifs.",
                durationMinutes = 150,
                price = 2999.0,
                originalPrice = 3999.0,
                rating = 4.9f,
                reviewsCount = 89,
                eligibleStaffIds = listOf(2L, 3L),
                isPopular = true,
                isTrending = true,
                inclusions = listOf("100% organic Sojat henna", "Essential oil sealant", "Both palms & forearms", "Custom bridal initials"),
                imageRes = R.drawable.img_cat_mehndi
            ),
            ServiceItem(
                id = 108L,
                name = "Arabic Designer Mehndi",
                category = "Mehndi",
                description = "Modern flowing shaded Arabic floral vines and mandala mehndi ideal for engagement, Karwa Chauth & sangeet.",
                durationMinutes = 60,
                price = 999.0,
                originalPrice = 1399.0,
                rating = 4.8f,
                reviewsCount = 64,
                eligibleStaffIds = listOf(2L),
                isPopular = false,
                isTrending = true,
                inclusions = listOf("Front & back hand vines", "Deep burgundy stain balm", "Glitter accent option"),
                imageRes = R.drawable.bridal_look_3
            ),
            ServiceItem(
                id = 109L,
                name = "Luxury Rose Body Spa",
                category = "Spa",
                description = "Relaxing aromatherapy rose oil full-body polish, warm herbal steam, and deeply hydrating velvet body wrap.",
                durationMinutes = 90,
                price = 1999.0,
                originalPrice = 2799.0,
                rating = 4.9f,
                reviewsCount = 52,
                eligibleStaffIds = listOf(1L, 2L),
                isPopular = true,
                isTrending = false,
                inclusions = listOf("Rose quartz scrub", "Aroma oil therapy", "Herbal steam bath", "Velvet butter wrap"),
                imageRes = R.drawable.founder_seema_katara
            ),
            ServiceItem(
                id = 110L,
                name = "Party HD Glow Makeup",
                category = "Makeup",
                description = "Long-wear radiant soft-glam party makeover with shimmer eyes, contour sculpt, and custom hair styling.",
                durationMinutes = 75,
                price = 1999.0,
                originalPrice = 2699.0,
                rating = 4.8f,
                reviewsCount = 71,
                eligibleStaffIds = listOf(1L, 3L),
                isPopular = true,
                isTrending = true,
                inclusions = listOf("MAC/Huda base", "Waterproof setting spray", "Soft waves or bun", "Faux lash application"),
                imageRes = R.drawable.bridal_look_5
            )
        ) + defaultExtraMehndiServices()
        _services.value = servicesList

        // 5. Default Customers
        val defaultCustomers = listOf(
            Customer(
                id = 1L,
                customerKey = "CUST-0001",
                fullName = "Garv Katara",
                email = "kataragarv388@gmail.com",
                phone = "9410448040",
                address = "Kunjalpur, Hathras, UP",
                gender = "Male",
                dateOfBirth = "2004-01-01",
                accountStatus = "ACTIVE",
                createdAt = "2024-01-10"
            ),
            Customer(
                id = 2L,
                fullName = "Priya Sharma",
                email = "priya.sharma@gmail.com",
                phone = "+91 98112 33445",
                address = "City Center, Hathras",
                gender = "Female",
                dateOfBirth = "1998-05-14",
                accountStatus = "ACTIVE",
                createdAt = "2024-02-15"
            )
        )
        _customers.value = defaultCustomers
        loginAsGuest()

        // 6. Existing Bookings (Matching Infographic Upcoming list)
        val defaultBookings = listOf(
            Booking(
                id = 501L,
                bookingRef = "KB1256",
                customerId = 2L,
                customerName = "Priya Sharma",
                customerPhone = "+91 98112 33445",
                serviceId = 102L,
                serviceName = "Hair Styling",
                serviceDurationMinutes = 45,
                staffId = 1L,
                staffName = "Sneha Sharma",
                date = "2024-11-14",
                timeSlot = "10:00 AM",
                status = BookingStatus.PENDING,
                amount = 499.0,
                paymentMethod = PaymentMethod.UPI,
                paymentStatus = PaymentStatus.PAID,
                notes = "Layered blowout for party",
                createdAt = "2 min ago"
            ),
            Booking(
                id = 502L,
                bookingRef = "KB1257",
                customerId = 1L,
                customerName = "Neha Verma",
                customerPhone = "+91 98223 44556",
                serviceId = 103L,
                serviceName = "Facial",
                serviceDurationMinutes = 60,
                staffId = 1L,
                staffName = "Sneha Sharma",
                date = "2024-11-14",
                timeSlot = "12:00 PM",
                status = BookingStatus.PENDING,
                amount = 999.0,
                paymentMethod = PaymentMethod.CARD,
                paymentStatus = PaymentStatus.PAID,
                notes = "Hydra facial treatment",
                createdAt = "15 min ago"
            ),
            Booking(
                id = 503L,
                bookingRef = "KB1258",
                customerId = 1L,
                customerName = "Anjali Singh",
                customerPhone = "+91 98334 55667",
                serviceId = 101L,
                serviceName = "Makeup",
                serviceDurationMinutes = 120,
                staffId = 1L,
                staffName = "Sneha Sharma",
                date = "2024-11-14",
                timeSlot = "03:00 PM",
                status = BookingStatus.PENDING,
                amount = 4999.0,
                paymentMethod = PaymentMethod.UPI,
                paymentStatus = PaymentStatus.PAID,
                notes = "Party makeup with lashes",
                createdAt = "1 hr ago"
            ),
            Booking(
                id = 504L,
                bookingRef = "KB1248",
                customerId = 1L,
                customerName = "Garv Katara",
                customerPhone = "9410448040",
                serviceId = 104L,
                serviceName = "Hair Spa, Hair Cut & Style",
                serviceDurationMinutes = 105,
                staffId = 1L,
                staffName = "Sneha Sharma",
                date = "2024-10-25",
                timeSlot = "04:00 PM",
                status = BookingStatus.COMPLETED,
                amount = 1168.0,
                paymentMethod = PaymentMethod.UPI,
                paymentStatus = PaymentStatus.PAID,
                notes = "Promo GLOW10 applied",
                createdAt = "2 weeks ago"
            ),
            Booking(
                id = 505L,
                bookingRef = "KB1241",
                customerId = 1L,
                customerName = "Garv Katara",
                customerPhone = "9410448040",
                serviceId = 108L,
                serviceName = "Arabic Designer Mehndi",
                serviceDurationMinutes = 60,
                staffId = 2L,
                staffName = "Anjali Verma",
                date = "2024-10-18",
                timeSlot = "02:00 PM",
                status = BookingStatus.CANCELLED,
                amount = 999.0,
                paymentMethod = PaymentMethod.CASH,
                paymentStatus = PaymentStatus.PENDING,
                notes = "Rescheduled plans",
                createdAt = "3 weeks ago"
            )
        )
        _bookings.value = defaultBookings

        // 7. Commission Records
        val defaultCommissions = listOf(
            CommissionRecord(1L, 1L, "Khushi Beauty Parlour", 501L, 499.0, 24.95, 474.05, "SETTLED", "Today, 10:15 AM"),
            CommissionRecord(2L, 1L, "Khushi Beauty Parlour", 502L, 999.0, 49.95, 949.05, "SETTLED", "Today, 12:10 PM"),
            CommissionRecord(3L, 1L, "Khushi Beauty Parlour", 503L, 4999.0, 249.95, 4749.05, "PENDING", "Today, 03:05 PM")
        )
        _commissionRecords.value = defaultCommissions

        // 8. Partner Applications
        val defaultApps = listOf(
            SalonPartnerApplication(
                id = 1L,
                salonName = "Royal Glow Unisex Studio",
                ownerName = "Sunita Chawla",
                phone = "+91 98451 22334",
                email = "sunita@royalglow.com",
                city = "Agra",
                selectedPlan = "Pro",
                status = "PENDING",
                appliedDate = "10 mins ago"
            ),
            SalonPartnerApplication(
                id = 2L,
                salonName = "Elegance Hair Lounge",
                ownerName = "Vikram Saxena",
                phone = "+91 97123 44556",
                email = "vikram@elegance.com",
                city = "Hathras",
                selectedPlan = "Enterprise",
                status = "PENDING",
                appliedDate = "2 hours ago"
            )
        )
        _partnerApplications.value = defaultApps

        // 9. Initial Inventory
        val defaultInventory = listOf(
            InventoryItem(1L, "L'Oreal Mythic Hair Oil (100ml)", "Hair Care", 14, 5, 650.0, 950.0),
            InventoryItem(2L, "O3+ Derma Whitening Peel Serum", "Skin Care", 8, 3, 1200.0, 1850.0),
            InventoryItem(3L, "Rica White Chocolate Wax Cartridge", "Waxing", 4, 6, 400.0, 750.0),
            InventoryItem(4L, "MAC Studio Fix Fluid NC25", "Makeup", 2, 4, 2100.0, 3200.0)
        )
        _inventory.value = defaultInventory

        // 10. Initial Notifications
        val defaultNotifs = listOf(
            NotificationItem(
                id = 1L,
                title = "Welcome to Khushi Beauty Parlour",
                message = "New offers, booking updates, and 1-day / 2-hour appointment reminders will appear here automatically.",
                timestamp = "Today",
                isRead = false,
                type = "REMINDER",
                audience = "CUSTOMER"
            ),
            NotificationItem(
                id = 2L,
                title = "New Booking Alert • Priya Sharma",
                message = "Hair Styling scheduled for 10:00 AM with Sneha Sharma.",
                timestamp = "Today",
                isRead = false,
                type = "BOOKING",
                audience = "ADMIN",
                customerPhone = "+91 98765 43210"
            ),
            NotificationItem(
                id = 3L,
                title = "Flat 10% OFF • Use Code GLOW10",
                message = "Apply GLOW10 on any service to unlock instant live savings!",
                timestamp = "Today",
                isRead = false,
                type = "OFFER",
                audience = "ALL"
            )
        )
        _notifications.value = defaultNotifs

        // 10b. Initial Parlour Work Gallery (replaced/extended automatically when Admin uploads from Business Profile)
        _galleryPhotos.value = listOf(
            GalleryPhoto(
                id = 1001L,
                photoKey = "GAL_1001",
                title = "Royal Bridal HD Makeover",
                category = "Bridal",
                caption = "Waterproof HD bridal glam with traditional jewellery setting & dupatta drape.",
                imageRes = R.drawable.bridal_look_3,
                uploadedBy = "Khushi Beauty Parlour",
                uploadedAt = "Featured Work",
                isActive = true
            ),
            GalleryPhoto(
                id = 1002L,
                photoKey = "GAL_1002",
                title = "Soft Glam Party Makeup",
                category = "Makeup",
                caption = "Dewy glass-skin finish with rosy blush & soft waves for evening receptions.",
                imageRes = R.drawable.bridal_look_5,
                uploadedBy = "Khushi Beauty Parlour",
                uploadedAt = "Featured Work",
                isActive = true
            ),
            GalleryPhoto(
                id = 1003L,
                photoKey = "GAL_1003",
                title = "Intricate Bridal Mehndi",
                category = "Mehndi",
                caption = "Organic Rajasthani full-hand henna design with deep rich stain.",
                imageRes = R.drawable.bridal_look_4,
                uploadedBy = "Khushi Beauty Parlour",
                uploadedAt = "Featured Work",
                isActive = true
            ),
            GalleryPhoto(
                id = 1004L,
                photoKey = "GAL_1004",
                title = "Signature Bridal Hair & Floral Bun",
                category = "Hair",
                caption = "Fresh floral gajra bun & glossy blowout styling for wedding functions.",
                imageRes = R.drawable.bridal_look_1,
                uploadedBy = "Khushi Beauty Parlour",
                uploadedAt = "Featured Work",
                isActive = true
            ),
            GalleryPhoto(
                id = 1005L,
                photoKey = "GAL_1005",
                title = "Radiant Hydra Facial Glow",
                category = "Skin Care",
                caption = "Pre-bridal brightening facial treatment for natural glass-skin radiance.",
                imageRes = R.drawable.bridal_look_2,
                uploadedBy = "Khushi Beauty Parlour",
                uploadedAt = "Featured Work",
                isActive = true
            )
        )

        // 11. Initial AI Hairstyle & Look Try-On Presets
        val defaultAiLooks = listOf(
            AiLook(
                id = 1L,
                title = "Caramel Balayage Waves",
                category = "Hairstyle",
                hairStyle = "Soft Beach Waves",
                hairColor = "Caramel Honey",
                makeupStyle = "Dewy Radiant Glow",
                imageRes = R.drawable.bridal_look_1,
                promptUsed = "Voluminous soft beach waves with warm caramel highlights, dewy fresh skin, nude lip",
                isSaved = true,
                tags = listOf("Hairstyle", "Trending", "Waves")
            ),
            AiLook(
                id = 2L,
                title = "Royal Rajasthani Bridal Bun",
                category = "Hairstyle",
                hairStyle = "Floral Donut Bun",
                hairColor = "Natural Jet Black",
                makeupStyle = "Bold Royal Bridal Glam",
                imageRes = R.drawable.bridal_look_2,
                promptUsed = "Regal bridal low bun covered with fresh white jasmine gajra, dramatic kohl eyes, ruby red lips",
                isSaved = false,
                tags = listOf("Bridal", "Traditional", "Bun")
            ),
            AiLook(
                id = 3L,
                title = "Sleek Glass Layered Bob",
                category = "Hairstyle",
                hairStyle = "Layered Bob",
                hairColor = "Dark Chocolate Mocha",
                makeupStyle = "Soft Glam Smokey",
                imageRes = R.drawable.bridal_look_4,
                promptUsed = "Ultra modern glossy straight collarbone lob with soft curtain bangs and subtle mocha undertone",
                isSaved = true,
                tags = listOf("Hairstyle", "Modern", "Sleek")
            ),
            AiLook(
                id = 4L,
                title = "Burgundy Wine Hollywood Curls",
                category = "Hair Color",
                hairStyle = "Side Swept Hollywood Curls",
                hairColor = "Deep Burgundy Wine",
                makeupStyle = "Golden Shimmer Bridal",
                imageRes = R.drawable.bridal_look_3,
                promptUsed = "Glossy wine red romantic side curls with sculpted contour and champagne gold eyelids",
                isSaved = false,
                tags = listOf("Hair Color", "Party", "Curls")
            ),
            AiLook(
                id = 5L,
                title = "Minimal Chic Pixie Glow",
                category = "Makeup",
                hairStyle = "Textured Pixie Crop",
                hairColor = "Chestnut Brown",
                makeupStyle = "Minimalist Clean Girl Aesthetic",
                imageRes = R.drawable.bridal_look_5,
                promptUsed = "Fresh peach blush, feathered natural brows, glossy lip oil with soft textured crop",
                isSaved = false,
                tags = listOf("Makeup", "Casual", "Glow")
            )
        )
        _aiLooks.value = defaultAiLooks

        // 12. Initial Mehndi Design Studio Collection
        val defaultMehndi = listOf(
            MehndiDesign(
                id = 101L,
                title = "Marwari Royal Bridal Hand",
                category = "Bridal",
                style = "Full Hand Intricate Peacock & Doli",
                imageRes = R.drawable.bridal_look_3,
                description = "Traditional dense Rajasthani Marwari bridal henna with bride-groom portrait and intricate jaali",
                estimatedTime = "3.5 hrs",
                price = 3499.0,
                isSaved = true,
                promptUsed = "Full arm Marwari bridal mehndi with peacock, lotus, doli and kalash motifs"
            ),
            MehndiDesign(
                id = 102L,
                title = "Modern Arabic Flowing Bel",
                category = "Arabic",
                style = "Diagonal Bold Floral Vines",
                imageRes = R.drawable.bridal_look_5,
                description = "Striking modern Arabic flowing pattern featuring shaded roses and bold leaf vines with open negative spaces",
                estimatedTime = "45 min",
                price = 999.0,
                isSaved = false,
                promptUsed = "Flowing Arabic rose vines along index finger with shaded shading"
            ),
            MehndiDesign(
                id = 103L,
                title = "Minimalist Lotus Mandala",
                category = "Minimal",
                style = "Geometric Centerpiece & Rings",
                imageRes = R.drawable.bridal_look_1,
                description = "Delicate round lotus mandala on back palm paired with lace-inspired finger bands",
                estimatedTime = "30 min",
                price = 599.0,
                isSaved = true,
                promptUsed = "Back hand circular sacred lotus mandala with lace finger details"
            ),
            MehndiDesign(
                id = 104L,
                title = "Indo-Western Fusion Glove",
                category = "Indo-Western",
                style = "Cuff Bracelet & Mesh Pattern",
                imageRes = R.drawable.bridal_look_2,
                description = "Chic contemporary bracelet design ideal for sangeet and cocktail parties",
                estimatedTime = "60 min",
                price = 1499.0,
                isSaved = false,
                promptUsed = "Indo western cuff wrist bracelet with mesh net"
            ),
            MehndiDesign(
                id = 105L,
                title = "Khafif Dubai Rose Art",
                category = "Khafif",
                style = "Delicate Micro Line Shading",
                imageRes = R.drawable.bridal_look_4,
                description = "Ultra-fine Gulf-style Khafif patterns with micro lines and rich dark stain shading",
                estimatedTime = "50 min",
                price = 1299.0,
                isSaved = false,
                promptUsed = "Delicate Dubai Khafif rose mehndi with micro detailing"
            )
        )
        _mehndiDesigns.value = defaultMehndi

        // 13. Rewards Offers
        val defaultRewards = listOf(
            RewardOffer(
                id = 201L,
                title = "Flat 20% OFF on Next Booking",
                pointsRequired = 500,
                discountText = "20% OFF",
                description = "Valid across all skin, hair and makeup services above ₹999",
                code = "REWARD20"
            ),
            RewardOffer(
                id = 202L,
                title = "Free Hair Spa Treatment",
                pointsRequired = 1000,
                discountText = "100% FREE",
                description = "Complimentary revitalizing L'Oreal Hair Spa worth ₹999 with any service",
                code = "FREEHAIRSPA"
            ),
            RewardOffer(
                id = 203L,
                title = "₹500 Khushi Cash Voucher",
                pointsRequired = 1200,
                discountText = "₹500 OFF",
                description = "Instant cash discount applied directly to your bridal or festive booking",
                code = "CASH500"
            )
        )
        _rewardOffers.value = defaultRewards

        // 14. Offers & Coupons
        val defaultCoupons = listOf(
            OfferCoupon(
                id = 300L,
                code = "GLOW10",
                title = "Flat 10% OFF on All Services",
                discountPercent = 10,
                category = "All",
                validTill = "Valid all month",
                minSpend = 0.0,
                description = "Instant 10% off on Hair, Facial, Spa, Nails, Makeup & Mehndi bookings."
            ),
            OfferCoupon(
                id = 305L,
                code = "BRIDAL20",
                title = "20% OFF on Bridal Packages",
                discountPercent = 20,
                category = "Makeup",
                validTill = "Wedding Season Special",
                minSpend = 2999.0,
                description = "Save big on Royal Bridal Makeup, Pre-Bridal Glow & Full Hand Mehndi."
            ),
            OfferCoupon(
                id = 301L,
                code = "MAKEUP50",
                title = "Flat 50% OFF on Makeup Services",
                discountPercent = 50,
                category = "Makeup",
                validTill = "Valid till 30 Nov",
                minSpend = 1999.0,
                description = "Exclusive festival discount on party and bridal makeup packages."
            ),
            OfferCoupon(
                id = 302L,
                code = "SKINGLOW20",
                title = "20% OFF on Skin Care",
                discountPercent = 20,
                category = "Skin Care",
                validTill = "Valid till 15 Nov",
                minSpend = 899.0,
                description = "Deep cleansing hydra facial, whitening cleanup & diamond polishing."
            ),
            OfferCoupon(
                id = 303L,
                code = "HAIRCARE15",
                title = "15% OFF on Hair Care",
                discountPercent = 15,
                category = "Hair Care",
                validTill = "Valid till 20 Nov",
                minSpend = 699.0,
                description = "Keratin, smoothening, botox hair treatments and global coloring."
            ),
            OfferCoupon(
                id = 304L,
                code = "NAILBOGO",
                title = "Buy 1 Get 1 on Nail Art",
                discountPercent = 50,
                category = "Nails",
                validTill = "Valid till 25 Nov",
                minSpend = 499.0,
                description = "Gel extensions, chrome finish and festive 3D acrylic nail art."
            )
        )
        _offerCoupons.value = defaultCoupons

        // 15. Beauty History
        val defaultHistory = listOf(
            BeautyHistoryEntry(
                id = 401L,
                serviceName = "Hydra Facial Glow",
                stylistName = "Anjali Singh",
                date = "2 days ago",
                imageRes = R.drawable.bridal_look_2,
                category = "Services",
                ratingGiven = 5.0f,
                cost = 2499.0
            ),
            BeautyHistoryEntry(
                id = 402L,
                serviceName = "Caramel Balayage Waves",
                stylistName = "Sneha Sharma",
                date = "2 weeks ago",
                imageRes = R.drawable.bridal_look_1,
                category = "Looks",
                ratingGiven = 4.9f,
                cost = 3800.0
            ),
            BeautyHistoryEntry(
                id = 403L,
                serviceName = "Marwari Royal Bridal Mehndi",
                stylistName = "Riya Verma",
                date = "1 month ago",
                imageRes = R.drawable.bridal_look_3,
                category = "Mehndi",
                ratingGiven = 5.0f,
                cost = 3499.0
            ),
            BeautyHistoryEntry(
                id = 404L,
                serviceName = "L'Oreal Mythic Hair Spa",
                stylistName = "Sneha Sharma",
                date = "2 months ago",
                imageRes = R.drawable.bridal_look_4,
                category = "Services",
                ratingGiven = 4.8f,
                cost = 999.0
            ),
            BeautyHistoryEntry(
                id = 405L,
                serviceName = "Bridal Makeup Pre-Trial",
                stylistName = "Pooja Patel",
                date = "3 months ago",
                imageRes = R.drawable.bridal_look_5,
                category = "Looks",
                ratingGiven = 5.0f,
                cost = 4500.0
            )
        )
        _beautyHistory.value = defaultHistory

        // 16. Initial Audit Log Ledger
        _auditLogs.value = listOf(
            AuditLogEntry(
                id = 904L,
                timestamp = "Today, 03:05 PM",
                actionType = "BOOKING_CREATED",
                actorRole = "Anjali Singh",
                title = "Booking Created (#KB1258)",
                details = "Makeup booked for 03:00 PM • ₹4,999"
            ),
            AuditLogEntry(
                id = 903L,
                timestamp = "Today, 12:10 PM",
                actionType = "BOOKING_CREATED",
                actorRole = "Neha Verma",
                title = "Booking Created (#KB1257)",
                details = "Facial booked for 12:00 PM • ₹999"
            ),
            AuditLogEntry(
                id = 902L,
                timestamp = "Today, 10:15 AM",
                actionType = "OFFER_TOGGLED",
                actorRole = "Salon Owner",
                title = "Promo GLOW10 Activated",
                details = "Offer code GLOW10 set to Active (10% OFF)"
            ),
            AuditLogEntry(
                id = 901L,
                timestamp = "Yesterday, 04:30 PM",
                actionType = "BOOKING_COMPLETED",
                actorRole = "Sneha Sharma",
                title = "Booking #KB1248 Completed",
                details = "Hair Spa, Hair Cut & Style marked Completed • ₹1,168"
            )
        )

        // 17. Cosmetics Shop Initial Products (Skincare, Makeup, Hair Care, Bridal Kits)
        _products.value = listOf(
            ShopProduct(
                id = 701L,
                name = "Rose Gold Vitamin C Glow Serum",
                category = "Skincare",
                description = "Lightweight brightening radiance drops infused with 15% Vitamin C, rosehip & hyaluronic acid for glass-skin glow.",
                sizeLabel = "30 ml Dropper",
                price = 799.0,
                originalPrice = 999.0,
                inStock = true,
                isBestseller = true,
                imageRes = R.drawable.img_product_skincare
            ),
            ShopProduct(
                id = 702L,
                name = "Saffron & Kumkumadi Night Elixir Cream",
                category = "Skincare",
                description = "Ayurvedic parlour-grade overnight repair cream for deep hydration and even radiant tone.",
                sizeLabel = "50 g Glass Jar",
                price = 649.0,
                originalPrice = 850.0,
                inStock = true,
                isBestseller = false,
                imageRes = R.drawable.img_product_skincare
            ),
            ShopProduct(
                id = 703L,
                name = "Velvet Matte Bridal Lip Trio",
                category = "Makeup",
                description = "Transfer-proof smudge-free liquid matte lipsticks in Sindoor Red, Dusty Rose & Caramel Nude.",
                sizeLabel = "3 x 4 ml Set",
                price = 899.0,
                originalPrice = 1199.0,
                inStock = true,
                isBestseller = true,
                imageRes = R.drawable.img_product_makeup
            ),
            ShopProduct(
                id = 704L,
                name = "24H HD Silk Glow Compact & Eyeshadow Palette",
                category = "Makeup",
                description = "Featherlight luminous matte finish powder paired with champagne shimmer bridal eye shades.",
                sizeLabel = "18 g Palette",
                price = 1149.0,
                originalPrice = 1499.0,
                inStock = true,
                isBestseller = false,
                imageRes = R.drawable.img_product_makeup
            ),
            ShopProduct(
                id = 705L,
                name = "Moroccan Argan & Keratin Gloss Serum",
                category = "Hair Care",
                description = "Salon-trusted frizz control heat-protectant serum for silky mirror-shine blowouts.",
                sizeLabel = "100 ml Pump",
                price = 699.0,
                originalPrice = 899.0,
                inStock = true,
                isBestseller = true,
                imageRes = R.drawable.img_product_haircare
            ),
            ShopProduct(
                id = 706L,
                name = "Bhringraj & Silk Protein Spa Hair Mask",
                category = "Hair Care",
                description = "Deep-conditioning parlour spa mask that repairs color-treated and dry ends in 10 minutes.",
                sizeLabel = "250 g Tub",
                price = 549.0,
                originalPrice = 749.0,
                inStock = true,
                isBestseller = false,
                imageRes = R.drawable.img_product_haircare
            ),
            ShopProduct(
                id = 707L,
                name = "Maharani Royal Pre-Bridal Glow Hamper",
                category = "Bridal Kits",
                description = "Complete 5-step bridal skincare, gold peel-off mask, dewy strobing cream & bridal lip tint gift box.",
                sizeLabel = "6-Piece Gift Box",
                price = 2499.0,
                originalPrice = 3299.0,
                inStock = true,
                isBestseller = true,
                imageRes = R.drawable.img_product_bridalkit
            ),
            ShopProduct(
                id = 708L,
                name = "Haldi-Mehendi Radiance Care Kit",
                category = "Bridal Kits",
                description = "Ubtan glow scrub, soothing rose mist & long-wear cheek tint curated for pre-wedding ceremonies.",
                sizeLabel = "4-Piece Trousseau Kit",
                price = 1599.0,
                originalPrice = 1999.0,
                inStock = true,
                isBestseller = false,
                imageRes = R.drawable.img_product_bridalkit
            )
        )
    }

    // --- COSMETICS SHOP CART, ORDERS & PRODUCT ADMIN ---

    fun addToCart(product: ShopProduct) {
        if (!product.inStock) return
        val current = _cartItems.value.toMutableList()
        val idx = current.indexOfFirst { it.product.id == product.id }
        if (idx >= 0) {
            current[idx] = current[idx].copy(quantity = (current[idx].quantity + 1).coerceAtMost(20))
        } else {
            current.add(CartItem(product = product, quantity = 1))
        }
        _cartItems.value = current
    }

    fun decrementCartItem(productId: Long) {
        val current = _cartItems.value.toMutableList()
        val idx = current.indexOfFirst { it.product.id == productId }
        if (idx >= 0) {
            val item = current[idx]
            if (item.quantity <= 1) {
                current.removeAt(idx)
            } else {
                current[idx] = item.copy(quantity = item.quantity - 1)
            }
            _cartItems.value = current
        }
    }

    fun removeFromCart(productId: Long) {
        _cartItems.value = _cartItems.value.filterNot { it.product.id == productId }
    }

    fun clearCart() {
        _cartItems.value = emptyList()
    }

    suspend fun placeShopOrder(
        fulfillmentMethod: FulfillmentMethod,
        deliveryAddress: String,
        paymentMethod: String
    ): Result<ShopOrder> {
        val items = _cartItems.value
        if (items.isEmpty()) {
            return Result.failure(Exception("Your shopping bag is empty."))
        }
        if (fulfillmentMethod == FulfillmentMethod.LOCAL_DELIVERY && deliveryAddress.trim().length < 5) {
            return Result.failure(Exception("Please enter your local delivery address."))
        }
        val customer = _currentCustomer.value ?: Customer(
            id = 1L,
            fullName = "Customer",
            email = "",
            phone = "+91 94104 48040"
        )
        val total = items.sumOf { it.product.price * it.quantity }
        val count = items.sumOf { it.quantity }
        val summary = items.joinToString(", ") { "${it.product.name} x${it.quantity}" }
        val baseId = (_orders.value.maxOfOrNull { it.id } ?: 800L) + 1L
        val newId = if (firestoreDataSource != null) maxOf(baseId, System.currentTimeMillis()) else baseId
        val orderRef = "KSO-" + (2000 + (newId % 8000))
        val createdLabel = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())

        val resolvedAddress = if (fulfillmentMethod == FulfillmentMethod.PICKUP) {
            "Pick Up at Khushi Beauty Parlour"
        } else {
            deliveryAddress.trim()
        }
        val normalizedPaymentMethod = when (paymentMethod.uppercase(Locale.getDefault())) {
            "UPI" -> "UPI"
            "CASH" -> "CASH"
            else -> "PAY_ON_DELIVERY"
        }
        val paymentStatus = if (normalizedPaymentMethod == "UPI") PaymentStatus.PAID else PaymentStatus.PENDING

        val order = ShopOrder(
            id = newId,
            orderRef = orderRef,
            customerId = customer.id,
            customerName = customer.fullName.ifBlank { "Customer" },
            customerPhone = customer.phone,
            itemsSummary = summary,
            itemCount = count,
            totalAmount = total,
            fulfillmentMethod = fulfillmentMethod,
            deliveryAddress = resolvedAddress,
            paymentMethod = normalizedPaymentMethod,
            paymentStatus = paymentStatus,
            status = OrderStatus.PLACED,
            createdAt = createdLabel
        )

        val auditEntry = buildAuditEntry(
            actionType = "SHOP_ORDER_PLACED",
            actorRole = customer.fullName.ifBlank { "Customer" },
            title = "Shop Order Placed (#$orderRef)",
            details = "${fulfillmentMethod.displayName} • $count items • ₹${total.toInt()}"
        )

        val ds = firestoreDataSource
        if (ds != null) {
            val cloudResult = ds.createOrderAndLogAudit(order, auditEntry)
            if (cloudResult.isFailure) {
                val err = cloudResult.exceptionOrNull() ?: Exception("Failed to place shop order")
                _firestoreSyncError.value = extractFriendlyError(err)
                return Result.failure(err)
            }
        }

        if (_orders.value.none { it.id == order.id }) {
            _orders.value = listOf(order) + _orders.value
            persistOrders()
        }
        prependAuditEntryLocally(auditEntry)
        _cartItems.value = emptyList()
        _rewardPoints.value = _rewardPoints.value + 25
        addNotification(
            "Shop Order Placed ($orderRef)",
            "$count cosmetic item(s) • ${fulfillmentMethod.displayName} • ₹${total.toInt()}",
            "SHOP"
        )
        return Result.success(order)
    }

    fun addProduct(product: ShopProduct) {
        val nextId = (_products.value.maxOfOrNull { it.id } ?: 700L) + 1L
        val resolvedDrawable = when {
            product.imageRes != 0 -> product.imageRes
            product.category.contains("Skin", ignoreCase = true) -> R.drawable.img_product_skincare
            product.category.contains("Makeup", ignoreCase = true) -> R.drawable.img_product_makeup
            product.category.contains("Hair", ignoreCase = true) -> R.drawable.img_product_haircare
            else -> R.drawable.img_product_bridalkit
        }
        val created = product.copy(
            id = nextId,
            originalPrice = maxOf(product.originalPrice, product.price),
            imageRes = resolvedDrawable
        )
        _products.value = _products.value + created
        persistProducts()
        val auditEntry = buildAuditEntry(
            actionType = "PRODUCT_ADDED",
            actorRole = currentActorLabel(),
            title = "Shop Product Added",
            details = "${created.name} (${created.category}) • ₹${created.price.toInt()}"
        )
        prependAuditEntryLocally(auditEntry)
        val ds = firestoreDataSource
        if (ds != null) {
            firestoreScope?.launch {
                val res = ds.addProduct(created, auditEntry)
                if (res.isFailure) {
                    _firestoreSyncError.value = extractFriendlyError(
                        res.exceptionOrNull() ?: Exception("Add product sync failed")
                    )
                }
            }
        }
    }

    fun updateProduct(product: ShopProduct) {
        val normalized = product.copy(originalPrice = maxOf(product.originalPrice, product.price))
        _products.value = _products.value.map { if (it.id == normalized.id) normalized else it }
        persistProducts()
        val auditEntry = buildAuditEntry(
            actionType = "PRODUCT_UPDATED",
            actorRole = currentActorLabel(),
            title = "Product Updated (${normalized.name})",
            details = "₹${normalized.price.toInt()} • ${if (normalized.inStock) "In Stock" else "Out of Stock"}"
        )
        prependAuditEntryLocally(auditEntry)
        val ds = firestoreDataSource
        if (ds != null) {
            firestoreScope?.launch {
                val res = ds.updateProduct(normalized, auditEntry)
                if (res.isFailure) {
                    _firestoreSyncError.value = extractFriendlyError(
                        res.exceptionOrNull() ?: Exception("Update product sync failed")
                    )
                }
            }
        }
    }

    fun toggleProductStock(productId: Long) {
        val target = _products.value.firstOrNull { it.id == productId } ?: return
        updateProduct(target.copy(inStock = !target.inStock))
    }

    // --- STAFF REGISTRATION REQUEST + 6-DIGIT ADMIN OTP VERIFICATION ---

    fun submitStaffRegistrationRequest(
        fullName: String,
        phone: String,
        password: String
    ): Result<StaffRegistrationRequest> {
        val digits10 = phone.filter { it.isDigit() }.takeLast(10)
        if (digits10.length != 10) {
            return Result.failure(Exception("Please enter a valid 10-digit mobile number."))
        }
        if (password.trim().length < 4) {
            return Result.failure(Exception("Password must be at least 4 characters."))
        }
        val cleanName = fullName.trim().ifBlank { "Staff ($digits10)" }
        val otp = (100000..999999).random().toString()
        val nextId = maxOf((_staffRequests.value.maxOfOrNull { it.id } ?: 600L) + 1L, System.currentTimeMillis() % 100000L + 600L)
        val createdLabel = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())

        val req = StaffRegistrationRequest(
            id = nextId,
            fullName = cleanName,
            phone = digits10,
            passwordHash = hashPassword(password.trim()),
            adminOtp = otp,
            status = StaffRequestStatus.PENDING,
            createdAt = createdLabel
        )

        _staffRequests.value = listOf(req) + _staffRequests.value
        persistStaffRequests()

        val auditEntry = buildAuditEntry(
            actionType = "STAFF_OTP_REQUESTED",
            actorRole = cleanName,
            title = "Staff Onboarding Requested ($digits10)",
            details = "6-digit Admin OTP generated for $cleanName"
        )
        prependAuditEntryLocally(auditEntry)

        val ds = firestoreDataSource
        if (ds != null) {
            firestoreScope?.launch {
                ds.createStaffRequest(req, auditEntry)
            }
        }

        addNotification(
            "Staff Approval Requested",
            "$cleanName ($digits10) submitted registration. Admin OTP: $otp",
            "STAFF"
        )
        return Result.success(req)
    }

    fun verifyStaffRegistrationOtp(
        phone: String,
        otpInput: String
    ): Result<StaffUserAccount> {
        val digits10 = phone.filter { it.isDigit() }.takeLast(10)
        val cleanOtp = otpInput.filter { it.isDigit() }
        val pendingReq = _staffRequests.value.firstOrNull { req ->
            req.phone.filter { it.isDigit() }.takeLast(10) == digits10 &&
                req.status == StaffRequestStatus.PENDING
        } ?: return Result.failure(Exception("No pending registration found for this phone number."))

        if (cleanOtp != pendingReq.adminOtp) {
            return Result.failure(Exception("Invalid 6-digit Admin OTP. Check Salon Owner Dashboard -> Staff Approvals."))
        }

        _staffRequests.value = _staffRequests.value.map {
            if (it.id == pendingReq.id) it.copy(status = StaffRequestStatus.VERIFIED) else it
        }
        persistStaffRequests()

        val nextStaffId = (_staffList.value.maxOfOrNull { it.id } ?: 200L) + 1L
        val verifiedUser = StaffUserAccount(
            id = pendingReq.id,
            fullName = pendingReq.fullName,
            phone = pendingReq.phone,
            passwordHash = pendingReq.passwordHash,
            verified = true,
            specialization = "Beautician & Stylist",
            staffMemberId = nextStaffId,
            createdAt = pendingReq.createdAt
        )

        _staffUsers.value = listOf(verifiedUser) + _staffUsers.value.filterNot {
            it.phone.filter { ch -> ch.isDigit() }.takeLast(10) == digits10
        }
        persistStaffUsers()
        syncStaffMembersFromAccounts(_staffUsers.value)

        val staffMember = _staffList.value.firstOrNull {
            it.phone.filter { ch -> ch.isDigit() }.takeLast(10) == digits10
        }
        if (staffMember != null) {
            _currentStaff.value = staffMember
        }
        _currentRole.value = UserRole.STAFF
        restartRoleScopedFirestoreListeners()

        val auditEntry = buildAuditEntry(
            actionType = "STAFF_VERIFIED",
            actorRole = verifiedUser.fullName,
            title = "Staff Verified via Admin OTP",
            details = "${verifiedUser.fullName} (${verifiedUser.phone}) activated in staffUsers"
        )
        prependAuditEntryLocally(auditEntry)

        val ds = firestoreDataSource
        if (ds != null) {
            firestoreScope?.launch {
                ds.verifyStaffRequestAndCreateStaffUser(pendingReq.id, verifiedUser, auditEntry)
            }
        }

        addNotification(
            "Staff Account Activated",
            "${verifiedUser.fullName} verified and logged in.",
            "STAFF"
        )
        return Result.success(verifiedUser)
    }

    fun loginStaffWithPhonePassword(
        phone: String,
        password: String
    ): Result<StaffUserAccount> {
        val lockedSec = getPortalLockoutRemainingSeconds()
        if (lockedSec > 0) {
            return Result.failure(Exception("Too many failed attempts. Try again in ${lockedSec}s."))
        }
        val digits10 = phone.filter { it.isDigit() }.takeLast(10)
        if (digits10.length != 10) {
            return Result.failure(Exception("Please enter your 10-digit registered mobile number."))
        }
        val account = _staffUsers.value.firstOrNull {
            it.phone.filter { ch -> ch.isDigit() }.takeLast(10) == digits10
        }
        if (account == null) {
            val hasPending = _staffRequests.value.any {
                it.phone.filter { ch -> ch.isDigit() }.takeLast(10) == digits10 &&
                    it.status == StaffRequestStatus.PENDING
            }
            return if (hasPending) {
                Result.failure(Exception("Account pending Admin 6-digit OTP verification."))
            } else {
                Result.failure(Exception(recordFailedPortalAttempt("Staff")))
            }
        }
        if (!account.verified) {
            return Result.failure(Exception("Staff account is awaiting Admin OTP verification."))
        }
        if (!verifyPassword(password.trim(), account.passwordHash)) {
            return Result.failure(Exception(recordFailedPortalAttempt("Staff")))
        }

        resetPortalFailedAttempts()
        syncStaffMembersFromAccounts(listOf(account))
        val staffMember = _staffList.value.firstOrNull {
            it.phone.filter { ch -> ch.isDigit() }.takeLast(10) == digits10
        } ?: _staffList.value.firstOrNull()
        _currentStaff.value = staffMember
        _currentRole.value = UserRole.STAFF
        restartRoleScopedFirestoreListeners()
        return Result.success(account)
    }

    private fun hashPassword(raw: String): String {
        val salt = ByteArray(16)
        SecureRandom().nextBytes(salt)
        val derived = pbkdf2Sha256(raw, salt)
        return "pbkdf2\$${salt.toHex()}\$${derived.toHex()}"
    }

    private fun verifyPassword(raw: String, storedHash: String): Boolean {
        if (storedHash.isBlank()) return false
        if (storedHash.startsWith("pbkdf2$")) {
            val parts = storedHash.split("$")
            if (parts.size != 3) return false
            val salt = parts[1].hexToBytesOrNull() ?: return false
            val expected = parts[2].hexToBytesOrNull() ?: return false
            val actual = pbkdf2Sha256(raw, salt)
            return MessageDigest.isEqual(actual, expected)
        }
        // Backward-compatible verification for legacy SHA-256 staff hashes
        val legacyDigest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        val expectedLegacy = storedHash.hexToBytesOrNull() ?: return false
        return MessageDigest.isEqual(legacyDigest, expectedLegacy)
    }

    private fun pbkdf2Sha256(raw: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(raw.toCharArray(), salt, 10_000, 256)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private fun String.hexToBytesOrNull(): ByteArray? {
        if (length % 2 != 0 || isEmpty()) return null
        return try {
            ByteArray(length / 2) { idx ->
                substring(idx * 2, idx * 2 + 2).toInt(16).toByte()
            }
        } catch (_: Exception) {
            null
        }
    }

    fun toggleSaveAiLook(lookId: Long) {
        val current = _savedLookIds.value.toMutableSet()
        if (current.contains(lookId)) {
            current.remove(lookId)
        } else {
            current.add(lookId)
        }
        _savedLookIds.value = current
    }

    fun toggleSaveMehndiDesign(designId: Long) {
        val current = _savedMehndiIds.value.toMutableSet()
        if (current.contains(designId)) {
            current.remove(designId)
        } else {
            current.add(designId)
        }
        _savedMehndiIds.value = current
    }

    fun generateAiLook(
        prompt: String,
        category: String,
        hairStyle: String,
        hairColor: String,
        makeupStyle: String
    ): AiLook {
        val images = listOf(
            R.drawable.bridal_look_1,
            R.drawable.bridal_look_2,
            R.drawable.bridal_look_3,
            R.drawable.bridal_look_4,
            R.drawable.bridal_look_5
        )
        val selectedImage = images[(_aiLooks.value.size) % images.size]
        val newLook = AiLook(
            id = System.currentTimeMillis(),
            title = if (prompt.isNotBlank()) prompt.take(30) else "$hairColor $hairStyle",
            category = category,
            hairStyle = hairStyle,
            hairColor = hairColor,
            makeupStyle = makeupStyle,
            imageRes = selectedImage,
            promptUsed = prompt,
            isSaved = true,
            tags = listOf(category, hairStyle, hairColor)
        )
        val current = _aiLooks.value.toMutableList()
        current.add(0, newLook)
        _aiLooks.value = current
        _savedLookIds.value = _savedLookIds.value + newLook.id
        return newLook
    }

    fun generateAiMehndi(prompt: String, category: String): MehndiDesign {
        val images = listOf(
            R.drawable.bridal_look_3,
            R.drawable.bridal_look_5,
            R.drawable.bridal_look_1,
            R.drawable.bridal_look_4
        )
        val selectedImage = images[(_mehndiDesigns.value.size) % images.size]
        val newDesign = MehndiDesign(
            id = System.currentTimeMillis(),
            title = if (prompt.isNotBlank()) prompt.take(32) else "$category Royal Henna",
            category = category,
            style = "Intricate $category Patterns",
            imageRes = selectedImage,
            description = if (prompt.isNotBlank()) prompt else "Custom AI generated $category bridal mehndi with intricate peacocks & florals",
            estimatedTime = "90 min",
            price = 2499.0,
            isSaved = true,
            promptUsed = prompt
        )
        val current = _mehndiDesigns.value.toMutableList()
        current.add(0, newDesign)
        _mehndiDesigns.value = current
        _savedMehndiIds.value = _savedMehndiIds.value + newDesign.id
        return newDesign
    }

    fun redeemRewardOffer(offerId: Long): Boolean {
        val offer = _rewardOffers.value.firstOrNull { it.id == offerId } ?: return false
        if (_rewardPoints.value >= offer.pointsRequired) {
            _rewardPoints.value -= offer.pointsRequired
            _rewardOffers.value = _rewardOffers.value.map {
                if (it.id == offerId) it.copy(isClaimed = true) else it
            }
            return true
        }
        return false
    }

    // --- EXACT OTP ONBOARDING (FIRST-TIME VS RETURNING CUSTOMER) ---

    fun hasRegisteredCustomer(phone: String): Boolean {
        val digits10 = phone.filter { it.isDigit() }.takeLast(10)
        if (digits10.length != 10) return false
        return _customers.value.any { cust ->
            cust.phone.filter { it.isDigit() }.takeLast(10) == digits10 &&
                cust.fullName.isNotBlank() &&
                cust.accountStatus != "GUEST"
        }
    }

    fun loginVerifiedPhoneCustomer(phone: String): Customer? {
        val digits10 = phone.filter { it.isDigit() }.takeLast(10)
        if (digits10.length != 10) return null
        val matched = _customers.value.firstOrNull { cust ->
            cust.phone.filter { it.isDigit() }.takeLast(10) == digits10 &&
                cust.fullName.isNotBlank() &&
                cust.accountStatus != "GUEST"
        } ?: return null

        val cloudEmailFallback = _cloudUserEmail.value?.trim().orEmpty().takeIf { cand ->
            isValidCustomerEmail(cand) && _customers.value.none { other ->
                other.id != matched.id &&
                    other.email.equals(cand, ignoreCase = true) &&
                    other.phone.filter { it.isDigit() }.takeLast(10).let { it.length == 10 && it != digits10 }
            }
        }.orEmpty()
        val active = upsertCustomerLocally(
            matched.copy(
                email = matched.email.takeIf { isValidCustomerEmail(it) } ?: cloudEmailFallback,
                address = sanitizeCustomerAddress(matched.address),
                accountStatus = "ACTIVE"
            ),
            setAsActive = true
        )
        _currentRole.value = UserRole.CUSTOMER
        restartRoleScopedFirestoreListeners()
        return active
    }

    fun completeFirstTimeCustomerName(
        phone: String,
        fullName: String,
        email: String = ""
    ): Customer {
        val digits10 = phone.filter { it.isDigit() }.takeLast(10)
        val cleanName = fullName.trim().ifBlank { "Customer" }
        val isEmailSafeForPhone: (String) -> Boolean = { candidate ->
            isValidCustomerEmail(candidate) && _customers.value.none { other ->
                val otherDigits = other.phone.filter { it.isDigit() }.takeLast(10)
                other.email.equals(candidate, ignoreCase = true) &&
                    digits10.length == 10 &&
                    otherDigits.length == 10 &&
                    otherDigits != digits10
            }
        }
        val explicitEmail = email.trim().takeIf { isValidCustomerEmail(it) }
        val cleanEmail = explicitEmail
            ?: _currentCustomer.value?.email?.trim()?.takeIf { isEmailSafeForPhone(it) }
            ?: _cloudUserEmail.value?.trim()?.takeIf { isEmailSafeForPhone(it) }
            ?: email.trim()
        val formattedPhone = if (digits10.length == 10) "+91 $digits10" else phone.trim()
        val existing = _customers.value.firstOrNull { cust ->
            digits10.length == 10 && cust.phone.filter { ch -> ch.isDigit() }.takeLast(10) == digits10
        } ?: if (!explicitEmail.isNullOrBlank()) {
            _customers.value.firstOrNull { cust ->
                cust.email.equals(explicitEmail, ignoreCase = true)
            }
        } else null
        val candidate = if (existing != null) {
            existing.copy(
                fullName = cleanName,
                phone = formattedPhone,
                email = cleanEmail.ifBlank { existing.email },
                address = sanitizeCustomerAddress(existing.address),
                accountStatus = "ACTIVE"
            )
        } else {
            val nextId = (_customers.value.maxOfOrNull { it.id } ?: 100L) + 1L
            Customer(
                id = nextId,
                fullName = cleanName,
                email = cleanEmail,
                phone = formattedPhone,
                address = "",
                gender = "Female",
                dateOfBirth = "",
                accountStatus = "ACTIVE",
                createdAt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
            )
        }
        val activeCustomer = upsertCustomerLocally(candidate, setAsActive = true)
        if (isValidCustomerEmail(cleanEmail) && _cloudUserEmail.value.isNullOrBlank()) {
            val normalizedEmail = cleanEmail.trim().lowercase(Locale.US)
            _cloudUserEmail.value = normalizedEmail
            localStorage?.saveConnectedCloudEmail(normalizedEmail)
        }
        _currentRole.value = UserRole.CUSTOMER
        restartRoleScopedFirestoreListeners()
        val ds = firestoreDataSource
        if (ds != null) {
            firestoreScope?.launch {
                ds.upsertCustomerProfile(activeCustomer, _parlourSettings.value.adminEmails)
            }
        }
        recordAuditLog(
            actionType = "CUSTOMER_JOINED",
            actorRole = cleanName,
            title = "New Customer Registered",
            details = "$cleanName ($formattedPhone • $cleanEmail) completed profile"
        )
        addNotification(
            title = "New Customer Joined: $cleanName",
            message = "$cleanName ($formattedPhone) registered on ${activeCustomer.createdAt}.",
            type = "CUSTOMER",
            audience = "ADMIN",
            customerPhone = formattedPhone,
            showSystemAlert = false
        )
        return activeCustomer
    }

    // --- BOOKING REVIEWS (STEP 11: ONLY AFTER COMPLETED) ---

    fun getReviewForBooking(bookingId: Long): com.example.domain.model.BookingReview? {
        return _reviews.value.firstOrNull { it.bookingId == bookingId }
    }

    fun submitBookingReview(
        bookingId: Long,
        rating: Int,
        tags: List<String>,
        comment: String,
        photoBase64: String = ""
    ): Result<com.example.domain.model.BookingReview> {
        val booking = _bookings.value.firstOrNull { it.id == bookingId }
            ?: return Result.failure(Exception("Booking not found."))
        if (booking.status != BookingStatus.COMPLETED) {
            return Result.failure(Exception("Reviews can only be submitted after the service is completed."))
        }
        val cleanRating = rating.coerceIn(1, 5)
        val nextId = maxOf((_reviews.value.maxOfOrNull { it.id } ?: 900L) + 1L, System.currentTimeMillis() % 100000L + 900L)
        val createdLabel = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())
        val hasGoogleReviewLink = _parlourSettings.value.googleReviewUrl.isNotBlank() ||
            _parlourSettings.value.googleBusinessProfileUrl.isNotBlank()
        val review = com.example.domain.model.BookingReview(
            id = nextId,
            bookingId = booking.id,
            bookingRef = booking.bookingRef,
            customerName = booking.customerName,
            serviceName = booking.serviceName,
            staffName = booking.staffName,
            rating = cleanRating,
            tags = tags,
            comment = comment.trim(),
            createdAt = createdLabel,
            photoBase64 = photoBase64.trim(),
            reviewSource = if (hasGoogleReviewLink) "App + Google Business" else "App Review"
        )
        _reviews.value = listOf(review) + _reviews.value.filterNot { it.bookingId == bookingId }
        localStorage?.saveReviews(_reviews.value)
        val auditEntry = buildAuditEntry(
            actionType = "REVIEW_SUBMITTED",
            actorRole = booking.customerName,
            title = "Customer Review (${cleanRating}★) • ${booking.bookingRef}",
            details = "${booking.serviceName}: ${comment.trim().ifBlank { tags.joinToString(", ") }}"
        )
        prependAuditEntryLocally(auditEntry)
        val ds = firestoreDataSource
        if (ds != null) {
            val staffEmail = _staffList.value.firstOrNull { it.id == booking.staffId }?.email
            firestoreScope?.launch {
                val res = ds.submitReview(
                    review = review,
                    staffId = booking.staffId,
                    authorizedEmails = collectAuthorizedOperatorEmails(staffEmail),
                    auditLog = auditEntry
                )
                if (res.isFailure) {
                    _firestoreSyncError.value = extractFriendlyError(
                        res.exceptionOrNull() ?: Exception("Review sync failed")
                    )
                }
            }
        }
        addNotification(
            title = "Thank You for Your Review!",
            message = "You rated ${booking.serviceName} $cleanRating/5 stars.",
            type = "REVIEW",
            audience = "CUSTOMER",
            bookingId = booking.id,
            customerPhone = booking.customerPhone
        )
        addNotification(
            title = "New ${cleanRating}★ Review by ${booking.customerName}",
            message = "${booking.serviceName}: ${comment.trim().ifBlank { "Rated $cleanRating stars" }}",
            type = "REVIEW",
            audience = "ADMIN",
            bookingId = booking.id,
            showSystemAlert = false
        )
        return Result.success(review)
    }

    fun addGoogleBusinessReview(
        customerName: String,
        serviceName: String,
        rating: Int,
        comment: String,
        actorRole: String = currentActorLabel()
    ): Result<com.example.domain.model.BookingReview> {
        val cleanName = customerName.trim()
        if (cleanName.length < 2) {
            return Result.failure(Exception("Please enter reviewer's name."))
        }
        val cleanRating = rating.coerceIn(1, 5)
        val nextId = maxOf((_reviews.value.maxOfOrNull { it.id } ?: 900L) + 1L, System.currentTimeMillis() % 100000L + 950L)
        val createdLabel = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())
        val review = com.example.domain.model.BookingReview(
            id = nextId,
            bookingId = -nextId,
            bookingRef = "GBP-${nextId % 9999}",
            customerName = cleanName,
            serviceName = serviceName.trim().ifBlank { "Parlour Service" },
            staffName = _parlourSettings.value.parlourName,
            rating = cleanRating,
            tags = listOf("Google Business"),
            comment = comment.trim(),
            createdAt = createdLabel,
            photoBase64 = "",
            reviewSource = "Google Business"
        )
        _reviews.value = listOf(review) + _reviews.value
        localStorage?.saveReviews(_reviews.value)
        prependAuditEntryLocally(
            buildAuditEntry(
                actionType = "GOOGLE_REVIEW_SYNCED",
                actorRole = actorRole,
                title = "Google Business Review Added (${cleanRating}★)",
                details = "$cleanName • ${review.serviceName}"
            )
        )
        return Result.success(review)
    }

    // --- SIMPLE ADMIN (MUMMY) & SUPER ADMIN DAILY WORKFLOW: WALK-IN & PAYMENT COLLECTION ---

    fun createWalkInBooking(
        customerName: String,
        customerPhone: String,
        services: List<ServiceItem>,
        staffId: Long,
        date: String,
        timeSlot: String,
        paymentMethod: PaymentMethod,
        markPaidNow: Boolean,
        actorRole: String = "Admin"
    ): Result<Booking> {
        if (customerName.trim().isBlank()) {
            return Result.failure(Exception("Please enter the customer's name."))
        }
        if (services.isEmpty()) {
            return Result.failure(Exception("Please select at least one service."))
        }
        val staff = _staffList.value.firstOrNull { it.id == staffId } ?: _staffList.value.firstOrNull()
        val combinedName = services.joinToString(" + ") { it.name }
        val totalDuration = services.sumOf { it.durationMinutes }.coerceAtLeast(15)
        val totalAmount = services.sumOf { it.price }
        val bookingId = maxOf((_bookings.value.maxOfOrNull { it.id } ?: 500L) + 1L, System.currentTimeMillis() % 100000L + 500L)
        val bookingRef = "KW-${1000 + (bookingId % 9000)}"
        val nowLabel = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date())

        val walkInBooking = Booking(
            id = bookingId,
            bookingRef = bookingRef,
            customerId = 0L,
            customerName = customerName.trim(),
            customerPhone = customerPhone.trim().ifBlank { "Walk-in" },
            serviceId = services.first().id,
            serviceName = combinedName,
            serviceDurationMinutes = totalDuration,
            staffId = staff?.id ?: 1L,
            staffName = staff?.fullName ?: "Sneha Sharma",
            date = date.ifBlank { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()) },
            timeSlot = timeSlot.ifBlank { SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date()) },
            status = if (markPaidNow) BookingStatus.COMPLETED else BookingStatus.CONFIRMED,
            amount = totalAmount,
            paymentMethod = paymentMethod,
            paymentStatus = if (markPaidNow) PaymentStatus.PAID else PaymentStatus.PENDING,
            notes = "Walk-in Customer",
            createdAt = nowLabel,
            salonId = 1L,
            salonName = _parlourSettings.value.parlourName
        )

        _bookings.value = listOf(walkInBooking) + _bookings.value
        persistBookings()

        // Ensure walk-in customer is also saved in Total Customers directory with join date
        val walkInDigits = customerPhone.filter { it.isDigit() }.takeLast(10)
        if (customerName.trim().length >= 2) {
            val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
            val existingWalkIn = _customers.value.firstOrNull { cust ->
                (walkInDigits.length == 10 && cust.phone.filter { it.isDigit() }.takeLast(10) == walkInDigits) ||
                    cust.fullName.equals(customerName.trim(), ignoreCase = true)
            }
            if (existingWalkIn == null) {
                val newCustId = (_customers.value.maxOfOrNull { it.id } ?: 100L) + 1L
                upsertCustomerLocally(
                    Customer(
                        id = newCustId,
                        fullName = customerName.trim(),
                        email = "",
                        phone = if (walkInDigits.length == 10) "+91 $walkInDigits" else customerPhone.trim(),
                        address = "Walk-in Visit",
                        gender = "Female",
                        dateOfBirth = "",
                        accountStatus = "ACTIVE",
                        createdAt = todayStr
                    ),
                    setAsActive = false
                )
            }
        }

        val paymentRecord = PaymentRecord(
            id = (_payments.value.maxOfOrNull { it.id } ?: 700L) + 1L,
            bookingId = walkInBooking.id,
            bookingRef = walkInBooking.bookingRef,
            serviceName = walkInBooking.serviceName,
            amount = walkInBooking.amount,
            paymentMethod = walkInBooking.paymentMethod,
            paymentStatus = walkInBooking.paymentStatus,
            transactionId = "WLK${System.currentTimeMillis().toString().takeLast(6)}",
            paymentDate = walkInBooking.date,
            invoiceNumber = "INV-${walkInBooking.bookingRef}"
        )
        _payments.value = listOf(paymentRecord) + _payments.value

        val auditEntry = buildAuditEntry(
            actionType = "WALKIN_CREATED",
            actorRole = actorRole,
            title = "Walk-in Added (${walkInBooking.bookingRef})",
            details = "${walkInBooking.customerName} • ${walkInBooking.serviceName} • ₹${walkInBooking.amount.toInt()} (${walkInBooking.paymentStatus.name})"
        )
        prependAuditEntryLocally(auditEntry)

        addNotification(
            title = "Walk-in Booking (${walkInBooking.bookingRef})",
            message = "${walkInBooking.customerName} • ${walkInBooking.serviceName} at ${walkInBooking.timeSlot} with ${walkInBooking.staffName}.",
            type = "BOOKING",
            audience = "STAFF",
            bookingId = walkInBooking.id,
            customerPhone = walkInBooking.customerPhone,
            showSystemAlert = false
        )
        addNotification(
            title = "Walk-in Added (${walkInBooking.bookingRef})",
            message = "${walkInBooking.customerName} • ₹${walkInBooking.amount.toInt()} (${walkInBooking.paymentStatus.name}).",
            type = "BOOKING",
            audience = "ADMIN",
            bookingId = walkInBooking.id,
            customerPhone = walkInBooking.customerPhone,
            showSystemAlert = false
        )

        val ds = firestoreDataSource
        if (ds != null) {
            firestoreScope?.launch {
                val res = ds.createBookingAndLogAudit(
                    booking = walkInBooking,
                    auditLog = auditEntry,
                    staffEmail = staff?.email.orEmpty(),
                    authorizedEmails = collectAuthorizedOperatorEmails(staff?.email)
                )
                if (res.isFailure) {
                    _firestoreSyncError.value = extractFriendlyError(
                        res.exceptionOrNull() ?: Exception("Walk-in booking sync failed")
                    )
                }
            }
        }
        return Result.success(walkInBooking)
    }

    fun markBookingPaymentPaid(
        bookingId: Long,
        paymentMethod: PaymentMethod,
        actorRole: String = currentActorLabel()
    ) {
        var updatedBooking: Booking? = null
        _bookings.value = _bookings.value.map { b ->
            if (b.id == bookingId) {
                val updated = b.copy(
                    paymentMethod = paymentMethod,
                    paymentStatus = PaymentStatus.PAID,
                    status = if (b.status == BookingStatus.PENDING) BookingStatus.CONFIRMED else b.status
                )
                updatedBooking = updated
                updated
            } else b
        }
        val target = updatedBooking ?: return
        persistBookings()

        val existingPay = _payments.value.firstOrNull { it.bookingId == bookingId }
        if (existingPay != null) {
            _payments.value = _payments.value.map {
                if (it.bookingId == bookingId) it.copy(
                    paymentMethod = paymentMethod,
                    paymentStatus = PaymentStatus.PAID
                ) else it
            }
        } else {
            val newPay = PaymentRecord(
                id = (_payments.value.maxOfOrNull { it.id } ?: 700L) + 1L,
                bookingId = target.id,
                bookingRef = target.bookingRef,
                serviceName = target.serviceName,
                amount = target.amount,
                paymentMethod = paymentMethod,
                paymentStatus = PaymentStatus.PAID,
                transactionId = "PAY${System.currentTimeMillis().toString().takeLast(6)}",
                paymentDate = target.date,
                invoiceNumber = "INV-${target.bookingRef}"
            )
            _payments.value = listOf(newPay) + _payments.value
        }

        val auditEntry = buildAuditEntry(
            actionType = "PAYMENT_COLLECTED",
            actorRole = actorRole,
            title = "Payment Collected (${target.bookingRef})",
            details = "₹${target.amount.toInt()} received via ${paymentMethod.name} from ${target.customerName}"
        )
        prependAuditEntryLocally(auditEntry)

        val ds = firestoreDataSource
        if (ds != null) {
            firestoreScope?.launch {
                val res = ds.updateBookingPayment(
                    bookingId = bookingId,
                    paymentMethod = paymentMethod,
                    paymentStatus = PaymentStatus.PAID,
                    newStatus = target.status,
                    auditLog = auditEntry
                )
                if (res.isFailure) {
                    _firestoreSyncError.value = extractFriendlyError(
                        res.exceptionOrNull() ?: Exception("Payment update sync failed")
                    )
                }
            }
        }
    }

    // --- SUPER ADMIN FULL CONTROL: OFFERS, STAFF & ADMIN ACCESS ---

    fun addOfferCoupon(
        code: String,
        title: String,
        discountPercent: Int,
        category: String,
        validTill: String,
        minSpend: Double,
        description: String
    ) {
        val cleanCode = code.trim().uppercase(Locale.getDefault())
        if (cleanCode.isBlank()) return
        val nextId = (_offerCoupons.value.maxOfOrNull { it.id } ?: 10L) + 1L
        val coupon = OfferCoupon(
            id = nextId,
            code = cleanCode,
            title = title.trim().ifBlank { "$discountPercent% OFF Promo" },
            discountPercent = discountPercent.coerceIn(1, 90),
            category = category.ifBlank { "All" },
            validTill = validTill.ifBlank { "31 Dec 2026" },
            minSpend = minSpend.coerceAtLeast(0.0),
            description = description.trim().ifBlank { "Use code $cleanCode at checkout." },
            isActive = true
        )
        _offerCoupons.value = listOf(coupon) + _offerCoupons.value
        persistOffers()
        val auditEntry = buildAuditEntry(
            actionType = "OFFER_CREATED",
            actorRole = "Super Admin",
            title = "Offer Created ($cleanCode)",
            details = "${coupon.discountPercent}% OFF • ${coupon.title}"
        )
        prependAuditEntryLocally(auditEntry)
        val ds = firestoreDataSource
        if (ds != null) {
            firestoreScope?.launch {
                val res = ds.upsertOffer(coupon, auditEntry)
                if (res.isFailure) {
                    _firestoreSyncError.value = extractFriendlyError(
                        res.exceptionOrNull() ?: Exception("Offer sync failed")
                    )
                }
            }
        }
        addNotification(
            title = "New Offer: ${coupon.title} (${coupon.discountPercent}% OFF)",
            message = "Apply code ${coupon.code} on ${coupon.category} services to get ${coupon.discountPercent}% instant discount!",
            type = "OFFER",
            audience = "ALL"
        )
    }

    fun deleteOfferCoupon(couponId: Long) {
        val target = _offerCoupons.value.firstOrNull { it.id == couponId } ?: return
        _offerCoupons.value = _offerCoupons.value.filterNot { it.id == couponId }
        persistOffers()
        val auditEntry = buildAuditEntry(
            actionType = "OFFER_DELETED",
            actorRole = "Super Admin",
            title = "Offer Removed (${target.code})",
            details = "Deleted offer ${target.title}"
        )
        prependAuditEntryLocally(auditEntry)
        val ds = firestoreDataSource
        if (ds != null) {
            firestoreScope?.launch {
                val res = ds.deleteOffer(couponId, auditEntry)
                if (res.isFailure) {
                    _firestoreSyncError.value = extractFriendlyError(
                        res.exceptionOrNull() ?: Exception("Delete offer sync failed")
                    )
                }
            }
        }
    }

    fun addStaffMemberDirectly(
        fullName: String,
        phone: String,
        specialization: String,
        actorRole: String = "Admin",
        email: String = "",
        loginPassword: String = ""
    ): StaffMember? {
        val cleanName = fullName.trim()
        if (cleanName.isBlank()) return null
        val nextId = (_staffList.value.maxOfOrNull { it.id } ?: 10L) + 1L
        val resolvedEmail = email.trim().lowercase(Locale.US).ifBlank {
            "${cleanName.lowercase(Locale.US).replace(" ", ".")}@khushibeauty.com"
        }
        val staff = StaffMember(
            id = nextId,
            fullName = cleanName,
            email = resolvedEmail,
            phone = phone.trim().ifBlank { "+91 98765 00000" },
            specialization = specialization.trim().ifBlank { "Beauty Specialist" },
            experienceYears = 3,
            isApproved = true,
            isAvailable = true,
            rating = 5.0f,
            reviewsCount = 0,
            todayAppointmentsCount = 0,
            staffKey = "STAFF_$nextId"
        )
        _staffList.value = _staffList.value + staff

        // If a valid 10-digit phone + password (>= 6 chars) was set, create a verified StaffUserAccount for Phone+Password login
        val digits10 = phone.filter { it.isDigit() }.takeLast(10)
        val cleanPass = loginPassword.trim()
        if (digits10.length == 10 && cleanPass.length >= 6) {
            val createdLabel = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())
            val account = StaffUserAccount(
                id = maxOf((_staffUsers.value.maxOfOrNull { it.id } ?: 700L) + 1L, nextId + 700L),
                fullName = cleanName,
                phone = digits10,
                passwordHash = hashPassword(cleanPass),
                verified = true,
                specialization = staff.specialization,
                staffMemberId = nextId,
                createdAt = createdLabel
            )
            _staffUsers.value = listOf(account) + _staffUsers.value.filterNot {
                it.phone.filter { ch -> ch.isDigit() }.takeLast(10) == digits10
            }
            persistStaffUsers()
        }

        val auditEntry = buildAuditEntry(
            actionType = "STAFF_ADDED",
            actorRole = actorRole,
            title = "Staff Added ($cleanName)",
            details = "${staff.specialization} • ${staff.phone}"
        )
        prependAuditEntryLocally(auditEntry)
        val ds = firestoreDataSource
        if (ds != null) {
            firestoreScope?.launch {
                val res = ds.upsertStaff(staff, auditEntry)
                if (res.isFailure) {
                    _firestoreSyncError.value = extractFriendlyError(
                        res.exceptionOrNull() ?: Exception("Staff sync failed")
                    )
                }
            }
        }
        return staff
    }

    fun toggleServiceStaffAssignment(
        serviceId: Long,
        staffId: Long,
        actorRole: String = "Admin"
    ) {
        val staffName = _staffList.value.firstOrNull { it.id == staffId }?.fullName ?: "Staff"
        var updatedService: ServiceItem? = null
        var assignedNow = false
        _services.value = _services.value.map { s ->
            if (s.id == serviceId) {
                val updatedIds = if (s.eligibleStaffIds.contains(staffId)) {
                    assignedNow = false
                    s.eligibleStaffIds.filterNot { it == staffId }
                } else {
                    assignedNow = true
                    s.eligibleStaffIds + staffId
                }
                val copy = s.copy(eligibleStaffIds = updatedIds)
                updatedService = copy
                copy
            } else s
        }
        updatedService?.let { srv ->
            persistServices()
            val auditEntry = buildAuditEntry(
                actionType = "STAFF_SERVICE_UPDATED",
                actorRole = actorRole,
                title = "${if (assignedNow) "Assigned" else "Unassigned"} ${srv.name}",
                details = "$staffName • ₹${srv.price.toInt()}"
            )
            prependAuditEntryLocally(auditEntry)
            val ds = firestoreDataSource
            if (ds != null) {
                firestoreScope?.launch {
                    ds.updateService(srv, auditEntry)
                }
            }
        }
    }

    fun addServiceForStaff(
        staffId: Long,
        name: String,
        category: String,
        price: Double,
        durationMinutes: Int,
        description: String,
        actorRole: String = "Admin",
        imageUrl: String = ""
    ): ServiceItem? {
        val cleanName = name.trim()
        if (cleanName.isBlank() || price <= 0.0) return null
        val staffName = _staffList.value.firstOrNull { it.id == staffId }?.fullName ?: "Staff"
        val nextId = (_services.value.maxOfOrNull { it.id } ?: 200L) + 1L
        val newService = ServiceItem(
            id = nextId,
            name = cleanName,
            category = category.ifBlank { "Beauty" },
            description = description.trim().ifBlank { "Performed by $staffName" },
            durationMinutes = durationMinutes.coerceIn(15, 240),
            price = price,
            originalPrice = kotlin.math.round(price * 1.15),
            imageUrl = imageUrl.trim(),
            eligibleStaffIds = listOf(staffId),
            isPopular = true
        )
        _services.value = listOf(newService) + _services.value
        persistServices()
        val auditEntry = buildAuditEntry(
            actionType = "STAFF_SERVICE_ADDED",
            actorRole = actorRole,
            title = "Added ${newService.name} for $staffName",
            details = "${newService.category} • ₹${newService.price.toInt()} • ${newService.durationMinutes} mins"
        )
        prependAuditEntryLocally(auditEntry)
        val ds = firestoreDataSource
        if (ds != null) {
            firestoreScope?.launch {
                ds.addService(newService, auditEntry)
            }
        }
        return newService
    }

    fun toggleStaffApproved(staffId: Long) {
        var name = ""
        var nowApproved = false
        var nowAvailable = false
        _staffList.value = _staffList.value.map { s ->
            if (s.id == staffId) {
                name = s.fullName
                nowApproved = !s.isApproved
                nowAvailable = if (!nowApproved) false else s.isAvailable
                s.copy(isApproved = nowApproved, isAvailable = nowAvailable)
            } else s
        }
        if (name.isNotBlank()) {
            val ds = firestoreDataSource
            if (ds != null) {
                firestoreScope?.launch {
                    val res = ds.updateStaffApproved(staffId, nowApproved, nowAvailable)
                    if (res.isFailure) {
                        _firestoreSyncError.value = extractFriendlyError(
                            res.exceptionOrNull() ?: Exception("Staff access sync failed")
                        )
                    }
                }
            }
            recordAuditLog(
                actionType = "STAFF_ACCESS_UPDATED",
                actorRole = "Super Admin",
                title = "Staff ${if (nowApproved) "Enabled" else "Disabled"} ($name)",
                details = "Updated access for $name"
            )
        }
    }

    fun updateAdminAccessSettings(
        isSimpleAdminEnabled: Boolean,
        simpleAdminName: String,
        ownerPin: String,
        staffPin: String,
        superAdminPin: String,
        allowAdminCancelBooking: Boolean,
        allowAdminCollectPayment: Boolean,
        adminEmails: List<String>? = null,
        isPinTestingEnabled: Boolean? = null
    ) {
        val current = _parlourSettings.value
        val resolvedAdminEmails = adminEmails
            ?.map { it.trim().lowercase(Locale.US) }
            ?.filter { it.contains("@") && it.length >= 5 }
            ?.distinct()
            ?.take(10)
            ?.ifEmpty { current.adminEmails }
            ?: current.adminEmails
        val updated = current.copy(
            isSimpleAdminEnabled = isSimpleAdminEnabled,
            simpleAdminName = simpleAdminName.trim().ifBlank { current.simpleAdminName },
            ownerPin = ownerPin.trim().ifBlank { current.ownerPin },
            staffPin = staffPin.trim().ifBlank { current.staffPin },
            superAdminPin = superAdminPin.trim().ifBlank { current.superAdminPin },
            isPinTestingEnabled = isPinTestingEnabled ?: current.isPinTestingEnabled,
            allowAdminCancelBooking = allowAdminCancelBooking,
            allowAdminCollectPayment = allowAdminCollectPayment,
            adminEmails = resolvedAdminEmails
        )
        _parlourSettings.value = updated
        persistSettings()
        val auditEntry = buildAuditEntry(
            actionType = "ADMIN_ACCESS_UPDATED",
            actorRole = "Super Admin",
            title = "Admin Access Controls Updated",
            details = "Admin (${updated.simpleAdminName}) Enabled: $isSimpleAdminEnabled • PIN Mode: ${updated.isPinTestingEnabled} • Cancel: $allowAdminCancelBooking • Payments: $allowAdminCollectPayment"
        )
        prependAuditEntryLocally(auditEntry)
        val ds = firestoreDataSource
        if (ds != null) {
            firestoreScope?.launch {
                val res = ds.saveParlourSettings(updated, auditEntry)
                if (res.isFailure) {
                    _firestoreSyncError.value = extractFriendlyError(
                        res.exceptionOrNull() ?: Exception("Admin access sync failed")
                    )
                }
            }
        }
    }

    // --- BUSINESS PROFILE ABOUT & WORK GALLERY (LIVE SYNC TO ALL CUSTOMERS) ---

    fun updateParlourAbout(
        aboutBio: String,
        parlourAddress: String,
        actorRole: String = currentActorLabel()
    ) {
        val current = _parlourSettings.value
        val updated = current.copy(
            aboutBio = aboutBio.trim().ifBlank { current.aboutBio },
            parlourAddress = parlourAddress.trim().ifBlank { current.parlourAddress }
        )
        _parlourSettings.value = updated
        persistSettings()
        val auditEntry = buildAuditEntry(
            actionType = "ABOUT_UPDATED",
            actorRole = actorRole,
            title = "Business Profile Updated",
            details = "Updated parlour About bio & address (${updated.parlourAddress})"
        )
        prependAuditEntryLocally(auditEntry)
        val ds = firestoreDataSource
        if (ds != null) {
            firestoreScope?.launch {
                val res = ds.saveParlourSettings(updated, auditEntry)
                if (res.isFailure) {
                    _firestoreSyncError.value = extractFriendlyError(
                        res.exceptionOrNull() ?: Exception("Business profile sync failed")
                    )
                }
            }
        }
    }

    fun updateGoogleBusinessIntegration(
        googleBusinessEmail: String,
        googleBusinessProfileUrl: String,
        googleReviewUrl: String,
        parlourAddress: String,
        parlourMapsUrl: String,
        enableGoogleReviewPrompt: Boolean,
        isGoogleBusinessLinked: Boolean,
        actorRole: String = currentActorLabel()
    ) {
        val current = _parlourSettings.value
        val cleanEmail = googleBusinessEmail.trim().lowercase(Locale.US)
            .ifBlank { _cloudUserEmail.value.orEmpty().ifBlank { current.googleBusinessEmail } }
        val updated = current.copy(
            googleBusinessEmail = cleanEmail,
            googleBusinessProfileUrl = googleBusinessProfileUrl.trim(),
            googleReviewUrl = googleReviewUrl.trim(),
            parlourAddress = parlourAddress.trim().ifBlank { current.parlourAddress },
            parlourMapsUrl = parlourMapsUrl.trim(),
            enableGoogleReviewPrompt = enableGoogleReviewPrompt,
            isGoogleBusinessLinked = isGoogleBusinessLinked ||
                googleBusinessProfileUrl.trim().isNotBlank() ||
                googleReviewUrl.trim().isNotBlank()
        )
        _parlourSettings.value = updated
        syncSalonFromSettings(updated)
        persistSettings()
        val auditEntry = buildAuditEntry(
            actionType = "GOOGLE_BUSINESS_UPDATED",
            actorRole = actorRole,
            title = "Google Business & Map Integration Updated",
            details = "Email: $cleanEmail • Address: ${updated.parlourAddress}"
        )
        prependAuditEntryLocally(auditEntry)
        val ds = firestoreDataSource
        if (ds != null) {
            firestoreScope?.launch {
                val res = ds.saveParlourBrandSettings(updated, auditEntry)
                if (res.isFailure) {
                    _firestoreSyncError.value = extractFriendlyError(
                        res.exceptionOrNull() ?: Exception("Google Business settings sync failed")
                    )
                }
            }
        }
    }

    fun addGalleryPhoto(
        title: String,
        category: String,
        caption: String,
        imageBase64: String,
        uploadedBy: String = _parlourSettings.value.parlourName
    ): GalleryPhoto {
        val nextId = maxOf((_galleryPhotos.value.maxOfOrNull { it.id } ?: 1000L) + 1L, System.currentTimeMillis() % 1000000L + 1000L)
        val dateLabel = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
        val photo = GalleryPhoto(
            id = nextId,
            photoKey = "GAL_$nextId",
            title = title.trim().ifBlank { "$category Makeover" },
            category = category.trim().ifBlank { "Bridal" },
            caption = caption.trim(),
            imageBase64 = imageBase64,
            imageUrl = "",
            imageRes = 0,
            uploadedBy = uploadedBy.ifBlank { "Khushi Beauty Parlour" },
            uploadedAt = dateLabel,
            isActive = true
        )
        _galleryPhotos.value = listOf(photo) + _galleryPhotos.value
        persistGalleryPhotos()
        val auditEntry = buildAuditEntry(
            actionType = "GALLERY_PHOTO_ADDED",
            actorRole = currentActorLabel(),
            title = "Work Photo Uploaded (${photo.category})",
            details = "${photo.title} added to Business Profile Gallery"
        )
        prependAuditEntryLocally(auditEntry)
        val ds = firestoreDataSource
        if (ds != null) {
            firestoreScope?.launch {
                val res = ds.upsertGalleryPhoto(photo, auditEntry)
                if (res.isFailure) {
                    _firestoreSyncError.value = extractFriendlyError(
                        res.exceptionOrNull() ?: Exception("Gallery photo upload sync failed")
                    )
                }
            }
        }
        addNotification(
            title = "New Parlour Work Added: ${photo.title}",
            message = "Check out our latest ${photo.category} makeover in your Profile Gallery!",
            type = "GALLERY",
            audience = "CUSTOMER",
            showSystemAlert = false
        )
        return photo
    }

    fun deleteGalleryPhoto(photoId: Long) {
        val target = _galleryPhotos.value.firstOrNull { it.id == photoId } ?: return
        _galleryPhotos.value = _galleryPhotos.value.filterNot { it.id == photoId }
        persistGalleryPhotos()
        val auditEntry = buildAuditEntry(
            actionType = "GALLERY_PHOTO_DELETED",
            actorRole = currentActorLabel(),
            title = "Gallery Photo Removed",
            details = "Removed ${target.title} (${target.category})"
        )
        prependAuditEntryLocally(auditEntry)
        val ds = firestoreDataSource
        if (ds != null) {
            firestoreScope?.launch {
                val res = ds.deleteGalleryPhoto(photoId, auditEntry)
                if (res.isFailure) {
                    _firestoreSyncError.value = extractFriendlyError(
                        res.exceptionOrNull() ?: Exception("Delete gallery photo sync failed")
                    )
                }
            }
        }
    }

    companion object {
        @Volatile
        private var instance: ParlourRepository? = null

        fun getInstance(): ParlourRepository {
            return instance ?: synchronized(this) {
                instance ?: ParlourRepository().also { instance = it }
            }
        }
    }
}
