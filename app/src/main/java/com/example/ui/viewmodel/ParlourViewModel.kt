package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.api.RetrofitClient
import com.example.data.repository.ParlourRepository
import com.example.domain.model.AdminMetrics
import com.example.domain.model.Booking
import com.example.domain.model.BookingStatus
import com.example.domain.model.CartItem
import com.example.domain.model.Customer
import com.example.domain.model.FulfillmentMethod
import com.example.domain.model.GalleryPhoto
import com.example.domain.model.InventoryItem
import com.example.domain.model.NotificationItem
import com.example.domain.model.PaymentMethod
import com.example.domain.model.PaymentRecord
import com.example.domain.model.ServiceItem
import com.example.domain.model.ShopOrder
import com.example.domain.model.ShopProduct
import com.example.domain.model.StaffMember
import com.example.domain.model.StaffRegistrationRequest
import com.example.domain.model.StaffUserAccount
import com.example.domain.model.TimeSlot
import com.example.domain.model.UserRole
import com.example.payments.UPI_PAYMENT_WINDOW_MILLIS
import com.example.payments.UpiIntentOutcome
import com.example.payments.UpiPaymentHelper
import com.example.payments.UpiPaymentSession
import com.example.payments.UpiSessionStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface BookingUiState {
    data object Idle : BookingUiState
    data object Loading : BookingUiState
    data class Success(val booking: Booking) : BookingUiState
    data class Error(val message: String) : BookingUiState
}

class ParlourViewModel(
    private val repository: ParlourRepository = ParlourRepository.getInstance()
) : ViewModel() {

    val currentRole: StateFlow<UserRole> = repository.currentRole
    val currentCustomer: StateFlow<Customer?> = repository.currentCustomer
    val isCustomerSignedIn: StateFlow<Boolean> = currentCustomer
        .map { it != null && it.id != -1L && it.accountStatus != "GUEST" }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
    val currentStaff: StateFlow<StaffMember?> = repository.currentStaff
    val staffClockTimestamp: StateFlow<String?> = repository.staffClockTimestamp
    val isDemoMode: StateFlow<Boolean> = repository.isDemoMode

    val services: StateFlow<List<ServiceItem>> = repository.services
    val staffList: StateFlow<List<StaffMember>> = repository.staffList
    val bookings: StateFlow<List<Booking>> = repository.bookings
    val payments: StateFlow<List<PaymentRecord>> = repository.payments
    val notifications: StateFlow<List<NotificationItem>> = repository.notifications
    val inventory: StateFlow<List<InventoryItem>> = repository.inventory
    val customers: StateFlow<List<Customer>> = repository.customers

    // Multi-tenant SaaS state
    val salons: StateFlow<List<com.example.domain.model.Salon>> = repository.salons
    val activeSalon: StateFlow<com.example.domain.model.Salon?> = repository.activeSalon
    val subscriptionPlans: StateFlow<List<com.example.domain.model.SubscriptionPlan>> = repository.subscriptionPlans
    val commissionRecords: StateFlow<List<com.example.domain.model.CommissionRecord>> = repository.commissionRecords
    val platformMetrics: StateFlow<com.example.domain.model.PlatformMetrics> = repository.platformMetrics
    val partnerApplications: StateFlow<List<com.example.domain.model.SalonPartnerApplication>> = repository.partnerApplications

    // AI Looks, Mehndi Designs, Rewards, Coupons, and Beauty History
    val aiLooks = repository.aiLooks
    val savedLookIds = repository.savedLookIds
    val mehndiDesigns = repository.mehndiDesigns
    val savedMehndiIds = repository.savedMehndiIds
    val rewardPoints = repository.rewardPoints
    val rewardOffers = repository.rewardOffers
    val offerCoupons = repository.offerCoupons
    val beautyHistory = repository.beautyHistory
    val parlourSettings = repository.parlourSettings
    val auditLogs = repository.auditLogs
    val products: StateFlow<List<ShopProduct>> = repository.products
    val cartItems: StateFlow<List<CartItem>> = repository.cartItems
    val orders: StateFlow<List<ShopOrder>> = repository.orders
    val staffRequests: StateFlow<List<StaffRegistrationRequest>> = repository.staffRequests
    val staffUsers: StateFlow<List<StaffUserAccount>> = repository.staffUsers
    val reviews: StateFlow<List<com.example.domain.model.BookingReview>> = repository.reviews
    val galleryPhotos: StateFlow<List<GalleryPhoto>> = repository.galleryPhotos
    val firestoreSyncError: StateFlow<String?> = repository.firestoreSyncError
    val isFirestoreSyncActive: StateFlow<Boolean> = repository.isFirestoreSyncActive
    val cloudUserEmail: StateFlow<String?> = repository.cloudUserEmail

    // Exact OTP Onboarding Flow State: [1. Login] -> [2. OTP Verify] -> [3. Naam daalo] -> [4. HOME]
    private val _pendingLoginPhone = MutableStateFlow("")
    val pendingLoginPhone: StateFlow<String> = _pendingLoginPhone.asStateFlow()

    private val _pendingOtpVerificationId = MutableStateFlow("")
    val pendingOtpVerificationId: StateFlow<String> = _pendingOtpVerificationId.asStateFlow()

    private val _pendingFallbackOtpCode = MutableStateFlow<String?>(null)
    val pendingFallbackOtpCode: StateFlow<String?> = _pendingFallbackOtpCode.asStateFlow()

    // Selected Booking ID for [9. Booking Detail] and [11. Review]
    private val _selectedBookingId = MutableStateFlow<Long?>(null)
    val selectedBookingId: StateFlow<Long?> = _selectedBookingId.asStateFlow()

    // Active 10-minute UPI Payment Session (QR Code / Customer UPI ID)
    private val _upiPaymentSession = MutableStateFlow<UpiPaymentSession?>(null)
    val upiPaymentSession: StateFlow<UpiPaymentSession?> = _upiPaymentSession.asStateFlow()

    // AI Generation Loading State (unused legacy property retained only for test compatibility)
    private val _isGeneratingAi = MutableStateFlow(false)
    val isGeneratingAi: StateFlow<Boolean> = _isGeneratingAi.asStateFlow()

    val unreadNotificationsCount: StateFlow<Int> = notifications.combine(MutableStateFlow(0)) { list, _ ->
        list.count { !it.isRead }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Service Filtering & Search State
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    val filteredServices: StateFlow<List<ServiceItem>> = combine(
        services,
        searchQuery,
        selectedCategory
    ) { list, query, category ->
        list.filter { item ->
            val matchesCategory = (category == "All" || item.category.equals(category, ignoreCase = true))
            val matchesQuery = query.isBlank() ||
                    item.name.contains(query, ignoreCase = true) ||
                    item.description.contains(query, ignoreCase = true) ||
                    item.category.contains(query, ignoreCase = true)
            matchesCategory && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Active Service Detail & Multi-Service Selection Cart
    private val _activeService = MutableStateFlow<ServiceItem?>(null)
    val activeService: StateFlow<ServiceItem?> = _activeService.asStateFlow()

    private val _selectedServices = MutableStateFlow<List<ServiceItem>>(emptyList())
    val selectedServices: StateFlow<List<ServiceItem>> = _selectedServices.asStateFlow()

    // Promo Code State (supports GLOW10 for 10% discount)
    private val _promoCodeInput = MutableStateFlow("")
    val promoCodeInput: StateFlow<String> = _promoCodeInput.asStateFlow()

    private val _appliedPromoCode = MutableStateFlow<String?>(null)
    val appliedPromoCode: StateFlow<String?> = _appliedPromoCode.asStateFlow()

    private val _promoFeedback = MutableStateFlow<Pair<Boolean, String>?>(null)
    val promoFeedback: StateFlow<Pair<Boolean, String>?> = _promoFeedback.asStateFlow()

    // Slot & Booking Flow State
    private val _selectedDate = MutableStateFlow(
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    )
    val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

    private val _selectedStaffId = MutableStateFlow<Long?>(null) // null = Any available staff
    val selectedStaffId: StateFlow<Long?> = _selectedStaffId.asStateFlow()

    private val _availableSlots = MutableStateFlow<List<TimeSlot>>(emptyList())
    val availableSlots: StateFlow<List<TimeSlot>> = _availableSlots.asStateFlow()

    private val _selectedSlot = MutableStateFlow<String?>(null)
    val selectedSlot: StateFlow<String?> = _selectedSlot.asStateFlow()

    private val _customerNotes = MutableStateFlow("")
    val customerNotes: StateFlow<String> = _customerNotes.asStateFlow()

    private val _serviceAddress = MutableStateFlow("")
    val serviceAddress: StateFlow<String> = _serviceAddress.asStateFlow()

    private val _selectedPaymentMethod = MutableStateFlow(PaymentMethod.UPI)
    val selectedPaymentMethod: StateFlow<PaymentMethod> = _selectedPaymentMethod.asStateFlow()

    private val _bookingUiState = MutableStateFlow<BookingUiState>(BookingUiState.Idle)
    val bookingUiState: StateFlow<BookingUiState> = _bookingUiState.asStateFlow()

    // Backend URL Dialog state
    private val _backendUrlInput = MutableStateFlow(RetrofitClient.getBaseUrl())
    val backendUrlInput: StateFlow<String> = _backendUrlInput.asStateFlow()

    init {
        refreshSlots()
        viewModelScope.launch {
            bookings.collect {
                refreshSlots()
            }
        }
    }

    fun clearFirestoreSyncError() = repository.clearFirestoreSyncError()

    fun setRole(role: UserRole) = repository.setRole(role)

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSelectedCategory(category: String) {
        _selectedCategory.value = category
    }

    fun setActiveService(service: ServiceItem?) {
        _activeService.value = service
        refreshSlots()
    }

    fun ensureServiceSelected(service: ServiceItem) {
        _activeService.value = service
        if (_selectedServices.value.none { it.id == service.id }) {
            _selectedServices.value = listOf(service)
        }
        refreshSlots()
    }

    fun toggleServiceSelection(service: ServiceItem) {
        val current = _selectedServices.value
        val updated = if (current.any { it.id == service.id }) {
            current.filterNot { it.id == service.id }
        } else {
            current + service
        }
        _selectedServices.value = updated
        _activeService.value = updated.firstOrNull() ?: _activeService.value
        refreshSlots()
    }

    fun removeSelectedService(serviceId: Long) {
        val updated = _selectedServices.value.filterNot { it.id == serviceId }
        _selectedServices.value = updated
        _activeService.value = updated.firstOrNull()
        refreshSlots()
    }

    fun clearSelectedServices() {
        _selectedServices.value = emptyList()
    }

    fun setPromoCodeInput(code: String) {
        _promoCodeInput.value = code.uppercase(Locale.getDefault())
    }

    fun applyPromoCode(code: String = _promoCodeInput.value): Boolean {
        val normalized = code.trim().uppercase(Locale.getDefault())
        _promoCodeInput.value = normalized
        if (normalized.isEmpty()) {
            _appliedPromoCode.value = null
            _promoFeedback.value = false to "Please enter a promo code (e.g. GLOW10)."
            return false
        }
        val couponMatch = offerCoupons.value.firstOrNull { it.code.equals(normalized, ignoreCase = true) }
        if (couponMatch != null && !couponMatch.isActive) {
            _appliedPromoCode.value = null
            _promoFeedback.value = false to "Promo code \"$normalized\" is currently paused."
            return false
        }
        val discountPct = when {
            couponMatch != null && couponMatch.isActive -> couponMatch.discountPercent
            normalized == "REWARD20" -> 20
            else -> null
        }
        return if (discountPct != null) {
            _appliedPromoCode.value = normalized
            _promoFeedback.value = true to "$normalized applied! $discountPct% discount unlocked."
            true
        } else {
            _appliedPromoCode.value = null
            _promoFeedback.value = false to "Invalid code \"$normalized\". Try GLOW10 or BRIDAL20."
            false
        }
    }

    fun removePromoCode() {
        _appliedPromoCode.value = null
        _promoCodeInput.value = ""
        _promoFeedback.value = null
    }

    fun getAppliedOffer(
        code: String? = _appliedPromoCode.value,
        coupons: List<com.example.domain.model.OfferCoupon> = offerCoupons.value
    ): com.example.domain.model.OfferCoupon? {
        if (code.isNullOrBlank()) return null
        return coupons.firstOrNull { it.code.equals(code.trim(), ignoreCase = true) }
    }

    fun getAppliedDiscountPercent(
        code: String? = _appliedPromoCode.value,
        coupons: List<com.example.domain.model.OfferCoupon> = offerCoupons.value
    ): Int {
        if (code.isNullOrBlank()) return 0
        val couponMatch = coupons.firstOrNull { it.code.equals(code.trim(), ignoreCase = true) }
        return when {
            couponMatch != null -> if (couponMatch.isActive) couponMatch.discountPercent else 0
            code.equals("REWARD20", ignoreCase = true) -> 20
            else -> 0
        }
    }

    fun calculateDiscountAmount(
        subtotal: Double,
        code: String? = _appliedPromoCode.value,
        coupons: List<com.example.domain.model.OfferCoupon> = offerCoupons.value
    ): Double {
        val pct = getAppliedDiscountPercent(code, coupons)
        return if (pct > 0) kotlin.math.round(subtotal * (pct / 100.0)) else 0.0
    }

    fun setSelectedDate(date: String) {
        _selectedDate.value = date
        _selectedSlot.value = null
        refreshSlots()
    }

    fun setSelectedStaffId(staffId: Long?) {
        _selectedStaffId.value = staffId
        _selectedSlot.value = null
        refreshSlots()
    }

    fun setSelectedSlot(slotText: String) {
        _selectedSlot.value = slotText
    }

    fun setCustomerNotes(notes: String) {
        _customerNotes.value = notes
    }

    fun setServiceAddress(address: String) {
        _serviceAddress.value = address
    }

    fun prefillServiceAddressFromProfile() {
        if (_serviceAddress.value.isBlank()) {
            val savedAddress = repository.sanitizeCustomerAddress(currentCustomer.value?.address.orEmpty())
            if (savedAddress.isNotBlank()) {
                _serviceAddress.value = savedAddress
            }
        }
    }

    fun isMehndiBooking(services: List<ServiceItem>): Boolean =
        repository.containsMehndiService(services)

    fun isValidCustomerEmail(email: String): Boolean =
        repository.isValidCustomerEmail(email)

    fun sanitizeCustomerAddress(raw: String): String =
        repository.sanitizeCustomerAddress(raw)

    fun isCurrentCustomerProfileComplete(): Boolean =
        repository.isCustomerProfileComplete()

    fun hasCompleteCustomerProfileForPhone(phone: String): Boolean =
        repository.hasCompleteCustomerProfileForPhone(phone)

    fun setSelectedPaymentMethod(method: PaymentMethod) {
        _selectedPaymentMethod.value = method
    }

    fun setBackendUrlInput(url: String) {
        _backendUrlInput.value = url
    }

    fun applyBackendUrl() {
        repository.updateBackendUrl(_backendUrlInput.value)
    }

    fun refreshSlots() {
        viewModelScope.launch {
            val selected = _selectedServices.value
            val duration = if (selected.isNotEmpty()) {
                selected.sumOf { it.durationMinutes }.coerceAtMost(180)
            } else {
                _activeService.value?.durationMinutes ?: 45
            }
            val slots = repository.getAvailableSlotsForDate(
                dateStr = _selectedDate.value,
                staffId = _selectedStaffId.value,
                serviceDurationMinutes = duration
            )
            _availableSlots.value = slots
            val currentSelection = _selectedSlot.value
            if (currentSelection != null && slots.none { it.timeText == currentSelection && it.isAvailable }) {
                _selectedSlot.value = null
            }
        }
    }

    fun confirmBooking() {
        val servicesToBook = _selectedServices.value.ifEmpty {
            listOfNotNull(_activeService.value)
        }
        val slot = _selectedSlot.value
        val custId = currentCustomer.value?.id ?: 1L

        if (servicesToBook.isEmpty() || slot.isNullOrBlank()) {
            _bookingUiState.value = BookingUiState.Error("Please select at least one service and an available time slot.")
            return
        }

        val cleanMehndiAddress = repository.sanitizeCustomerAddress(_serviceAddress.value)
        if (repository.containsMehndiService(servicesToBook) && cleanMehndiAddress.length < 8) {
            _bookingUiState.value = BookingUiState.Error(
                "Mehndi booking ke liye apna complete home/venue address daalna compulsory hai."
            )
            return
        }

        val subtotal = servicesToBook.sumOf { it.price }
        val discount = calculateDiscountAmount(subtotal)

        viewModelScope.launch {
            _bookingUiState.value = BookingUiState.Loading
            val staffId = _selectedStaffId.value ?: (servicesToBook.first().eligibleStaffIds.firstOrNull() ?: 1L)

            val result = repository.createMultiServiceBooking(
                customerId = custId,
                services = servicesToBook,
                staffId = staffId,
                date = _selectedDate.value,
                timeSlot = slot,
                paymentMethod = _selectedPaymentMethod.value,
                notes = _customerNotes.value,
                promoCode = _appliedPromoCode.value,
                discountAmount = discount,
                serviceAddress = cleanMehndiAddress
            )

            result.fold(
                onSuccess = { booking ->
                    _bookingUiState.value = BookingUiState.Success(booking)
                    refreshSlots()
                },
                onFailure = { err ->
                    _bookingUiState.value = BookingUiState.Error(err.message ?: "Booking failed. Slot may be busy.")
                    refreshSlots()
                }
            )
        }
    }

    fun startUpiPaymentSession(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val servicesToBook = _selectedServices.value.ifEmpty {
            listOfNotNull(_activeService.value)
        }
        val slot = _selectedSlot.value
        if (servicesToBook.isEmpty() || slot.isNullOrBlank()) {
            _bookingUiState.value = BookingUiState.Error("Please select at least one service and an available time slot.")
            return false
        }
        val cleanMehndiAddress = repository.sanitizeCustomerAddress(_serviceAddress.value)
        if (repository.containsMehndiService(servicesToBook) && cleanMehndiAddress.length < 8) {
            _bookingUiState.value = BookingUiState.Error(
                "Mehndi booking ke liye apna complete home/venue address daalna compulsory hai."
            )
            return false
        }

        val subtotal = servicesToBook.sumOf { it.price }
        val discount = calculateDiscountAmount(subtotal)
        val finalTotal = (subtotal - discount).coerceAtLeast(1.0)
        val settings = parlourSettings.value
        val parlourUpiId = UpiPaymentHelper.sanitizePayeeUpiId(settings.parlourUpiId)
        val parlourName = settings.parlourName.ifBlank { "Khushi Beauty Parlour" }
        val serviceSummary = servicesToBook.joinToString(", ") { it.name }
        val sessionId = "KBP" + (nowMillis % 100000000L).toString().padStart(8, '0')
        val upiUri = UpiPaymentHelper.buildUpiPaymentUri(
            payeeUpiId = parlourUpiId,
            payeeName = parlourName,
            transactionRef = sessionId,
            transactionNote = "Booking: $serviceSummary",
            amount = finalTotal
        )

        _bookingUiState.value = BookingUiState.Idle
        _upiPaymentSession.value = UpiPaymentSession(
            sessionId = sessionId,
            amount = finalTotal,
            serviceSummary = serviceSummary,
            date = _selectedDate.value,
            timeSlot = slot,
            parlourName = parlourName,
            parlourUpiId = parlourUpiId,
            upiUri = upiUri,
            createdAtMillis = nowMillis,
            expiresAtMillis = nowMillis + UPI_PAYMENT_WINDOW_MILLIS,
            status = UpiSessionStatus.AWAITING_PAYMENT,
            statusMessage = "10 minute ke andar UPI app se payment complete karein — success hote hi booking automatically confirm ho jayegi."
        )
        return true
    }

    fun retryUpiPaymentSession(nowMillis: Long = System.currentTimeMillis()): Boolean {
        return startUpiPaymentSession(nowMillis = nowMillis)
    }

    fun updateUpiCustomerVpa(vpa: String) {
        val current = _upiPaymentSession.value ?: return
        if (current.status == UpiSessionStatus.AWAITING_PAYMENT || current.status == UpiSessionStatus.FAILED_PAYMENT) {
            _upiPaymentSession.value = current.copy(customerUpiId = vpa.trim())
        }
    }

    fun checkAndExpireUpiSessionIfTimedOut(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val current = _upiPaymentSession.value ?: return false
        if (current.status == UpiSessionStatus.PAID_CONFIRMED || current.status == UpiSessionStatus.FAILED_EXPIRED) {
            return current.status == UpiSessionStatus.FAILED_EXPIRED
        }
        if (current.isExpired(nowMillis)) {
            val failMsg = "10 minute ke andar payment complete nahi hua, isliye payment fail ho gaya aur booking confirm nahi hui."
            _upiPaymentSession.value = current.copy(
                status = UpiSessionStatus.FAILED_EXPIRED,
                statusMessage = failMsg
            )
            repository.recordFailedUpiPayment(
                sessionId = current.sessionId,
                serviceName = current.serviceSummary,
                amount = current.amount,
                reason = "10-minute UPI payment window expired"
            )
            return true
        }
        return false
    }

    fun handleUpiIntentResult(
        rawResponse: String?,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        if (checkAndExpireUpiSessionIfTimedOut(nowMillis)) return
        val current = _upiPaymentSession.value ?: return
        if (current.status == UpiSessionStatus.PAID_CONFIRMED || current.status == UpiSessionStatus.PROCESSING) return

        when (val outcome = UpiPaymentHelper.parseUpiIntentResult(rawResponse)) {
            is UpiIntentOutcome.Success -> {
                completeUpiPaymentAndConfirmBooking(
                    utrReference = outcome.approvalRef.ifBlank { outcome.txnId },
                    payerUpiId = current.customerUpiId,
                    nowMillis = nowMillis
                )
            }
            is UpiIntentOutcome.Submitted -> {
                _upiPaymentSession.value = current.copy(
                    status = UpiSessionStatus.AWAITING_PAYMENT,
                    utrReference = outcome.txnId,
                    statusMessage = "Payment abhi bank me pending hai. Payment successful hone par hi booking confirm hogi."
                )
            }
            is UpiIntentOutcome.Failed -> {
                repository.recordFailedUpiPayment(
                    sessionId = current.sessionId,
                    serviceName = current.serviceSummary,
                    amount = current.amount,
                    reason = outcome.reason
                )
                _upiPaymentSession.value = current.copy(
                    status = UpiSessionStatus.FAILED_PAYMENT,
                    statusMessage = "Payment fail ho gaya — isliye booking confirm nahi hui. Kripya dobara try karein."
                )
            }
            UpiIntentOutcome.Cancelled -> {
                _upiPaymentSession.value = current.copy(
                    status = UpiSessionStatus.FAILED_PAYMENT,
                    statusMessage = "Payment complete nahi hua (cancelled) — booking confirm nahi hui. Dobara pay karein."
                )
            }
        }
    }

    fun confirmUpiPaymentWithUtr(
        utrInput: String,
        payerUpiId: String = "",
        nowMillis: Long = System.currentTimeMillis()
    ) {
        if (checkAndExpireUpiSessionIfTimedOut(nowMillis)) return
        val current = _upiPaymentSession.value ?: return
        if (current.status == UpiSessionStatus.PAID_CONFIRMED || current.status == UpiSessionStatus.PROCESSING) return

        val cleanUtr = utrInput.trim()
        if (!UpiPaymentHelper.isValidUtrReference(cleanUtr)) {
            _upiPaymentSession.value = current.copy(
                statusMessage = "Valid 12-digit UPI UTR / Reference Number daalein (letters/digits only)."
            )
            return
        }
        val cleanPayerVpa = payerUpiId.trim().ifBlank { current.customerUpiId }
        if (cleanPayerVpa.isNotBlank() && !UpiPaymentHelper.isValidUpiId(cleanPayerVpa)) {
            _upiPaymentSession.value = current.copy(
                statusMessage = "Aapki UPI ID sahi format me honi chahiye (jaise name@okhdfcbank ya number@ybl)."
            )
            return
        }
        completeUpiPaymentAndConfirmBooking(
            utrReference = cleanUtr,
            payerUpiId = cleanPayerVpa,
            nowMillis = nowMillis
        )
    }

    private fun completeUpiPaymentAndConfirmBooking(
        utrReference: String,
        payerUpiId: String,
        nowMillis: Long
    ) {
        if (checkAndExpireUpiSessionIfTimedOut(nowMillis)) return
        val current = _upiPaymentSession.value ?: return
        val servicesToBook = _selectedServices.value.ifEmpty {
            listOfNotNull(_activeService.value)
        }
        val slot = _selectedSlot.value ?: current.timeSlot
        val custId = currentCustomer.value?.id ?: 1L
        val cleanMehndiAddress = repository.sanitizeCustomerAddress(_serviceAddress.value)
        val subtotal = servicesToBook.sumOf { it.price }
        val discount = calculateDiscountAmount(subtotal)

        if (servicesToBook.isEmpty() || slot.isBlank()) {
            _upiPaymentSession.value = current.copy(
                status = UpiSessionStatus.FAILED_PAYMENT,
                statusMessage = "Booking details missing. Please restart booking."
            )
            return
        }

        _upiPaymentSession.value = current.copy(
            status = UpiSessionStatus.PROCESSING,
            utrReference = utrReference,
            customerUpiId = payerUpiId,
            statusMessage = "Payment verified! Booking confirm ki ja rahi hai..."
        )

        viewModelScope.launch {
            _bookingUiState.value = BookingUiState.Loading
            val staffId = _selectedStaffId.value ?: (servicesToBook.first().eligibleStaffIds.firstOrNull() ?: 1L)
            val result = repository.createMultiServiceBooking(
                customerId = custId,
                services = servicesToBook,
                staffId = staffId,
                date = current.date,
                timeSlot = slot,
                paymentMethod = PaymentMethod.UPI,
                notes = _customerNotes.value,
                promoCode = _appliedPromoCode.value,
                discountAmount = discount,
                serviceAddress = cleanMehndiAddress,
                upiTransactionRef = utrReference,
                payerUpiId = payerUpiId
            )
            result.fold(
                onSuccess = { booking ->
                    _upiPaymentSession.value = current.copy(
                        status = UpiSessionStatus.PAID_CONFIRMED,
                        utrReference = utrReference,
                        customerUpiId = payerUpiId,
                        statusMessage = "Payment Successful! Booking Confirmed.",
                        confirmedBooking = booking
                    )
                    _bookingUiState.value = BookingUiState.Success(booking)
                    refreshSlots()
                },
                onFailure = { err ->
                    _upiPaymentSession.value = current.copy(
                        status = UpiSessionStatus.FAILED_PAYMENT,
                        statusMessage = err.message ?: "Booking confirm nahi ho saki. Dobara try karein."
                    )
                    _bookingUiState.value = BookingUiState.Error(err.message ?: "Booking failed.")
                    refreshSlots()
                }
            )
        }
    }

    fun clearUpiPaymentSession() {
        _upiPaymentSession.value = null
    }

    fun resetBookingState() {
        _bookingUiState.value = BookingUiState.Idle
        _upiPaymentSession.value = null
        _selectedSlot.value = null
        _customerNotes.value = ""
        _serviceAddress.value = ""
        _selectedServices.value = emptyList()
        _appliedPromoCode.value = null
        _promoCodeInput.value = ""
        _promoFeedback.value = null
    }

    // Auth actions
    fun loginCustomer(username: String, pass: String, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            val res = repository.loginCustomer(username, pass)
            res.fold(
                onSuccess = { onResult(true, null) },
                onFailure = { onResult(false, it.message) }
            )
        }
    }

    fun loginAsGuest() = repository.loginAsGuest()

    fun quickPhoneSignIn(phone: String, name: String, onResult: (Boolean, String?) -> Unit) {
        val res = repository.quickPhoneSignIn(phone, name)
        res.fold(
            onSuccess = { onResult(true, null) },
            onFailure = { onResult(false, it.message) }
        )
    }

    fun registerCustomer(
        fullName: String,
        email: String,
        phone: String,
        pass: String,
        address: String,
        gender: String,
        dob: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.registerCustomer(fullName, email, phone, pass, address, gender, dob)
            res.fold(
                onSuccess = { onResult(true, null) },
                onFailure = { onResult(false, it.message) }
            )
        }
    }

    fun registerStaff(
        name: String,
        email: String,
        phone: String,
        specialization: String,
        experienceYears: Int,
        gender: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.registerStaff(name, email, phone, specialization, experienceYears, gender)
            res.fold(
                onSuccess = { onResult(true, null) },
                onFailure = { onResult(false, it.message) }
            )
        }
    }

    fun loginStaffById(staffId: Long): Boolean = repository.loginStaffById(staffId)

    fun loginAdmin(pin: String): Boolean = repository.loginAdmin(pin)

    fun loginWithRoleAndPin(role: UserRole, pin: String): Boolean = repository.loginWithRoleAndPin(role, pin)

    fun loginWithRoleAndPinDetailed(role: UserRole, pin: String): Result<UserRole> =
        repository.loginWithRoleAndPinDetailed(role, pin)

    fun loginPortalWithPhonePassword(
        role: UserRole,
        phone: String,
        password: String
    ): Result<UserRole> = repository.loginPortalWithPhonePassword(role, phone, password)

    fun savePortalCredentials(
        role: UserRole,
        phone: String,
        newPassword: String,
        actorRole: String = "Super Admin"
    ): Result<Unit> = repository.savePortalCredentials(role, phone, newPassword, actorRole)

    fun setPinTestingEnabled(enabled: Boolean) = repository.setPinTestingEnabled(enabled)

    fun getPortalLockoutRemainingSeconds(): Int = repository.getPortalLockoutRemainingSeconds()

    fun logout() = repository.logout()

    // Staff actions
    fun updateAppointmentStatus(bookingId: Long, status: BookingStatus) {
        repository.updateBookingStatus(bookingId, status)
    }

    fun toggleStaffClockIn(staffId: Long) = repository.toggleStaffClockIn(staffId)

    // Admin / Customer booking actions
    fun approveStaff(staffId: Long) = repository.approveStaff(staffId)

    fun toggleStaffAvailability(staffId: Long) = repository.toggleStaffAvailability(staffId)

    fun assignStaffToBooking(bookingId: Long, staffId: Long) = repository.assignStaffToBooking(bookingId, staffId)

    fun addService(service: ServiceItem) = repository.addService(service)

    fun updateService(service: ServiceItem) = repository.updateService(service)

    fun updateServicePrice(serviceId: Long, newPrice: Double) = repository.updateServicePrice(serviceId, newPrice)

    fun toggleCouponActive(couponId: Long) = repository.toggleCouponActive(couponId)

    fun deleteService(serviceId: Long) = repository.deleteService(serviceId)

    fun cancelBooking(bookingId: Long) = repository.cancelBooking(bookingId)

    fun rescheduleBooking(bookingId: Long, newDate: String, newTimeSlot: String) =
        repository.rescheduleBooking(bookingId, newDate, newTimeSlot)

    fun updateCustomerProfile(
        id: Long,
        name: String,
        email: String,
        phone: String,
        address: String,
        gender: String,
        dob: String
    ) = repository.updateCustomerProfile(id, name, email, phone, address, gender, dob)

    fun addCustomerByAdmin(
        fullName: String,
        phone: String,
        email: String = "",
        address: String = "",
        notes: String = "",
        actorRole: String = "Admin"
    ) = repository.addCustomerByAdmin(fullName, phone, email, address, notes, actorRole)

    fun updateCustomerDetailsByAdmin(
        customerId: Long,
        fullName: String,
        phone: String,
        email: String,
        address: String,
        notes: String,
        actorRole: String = "Admin"
    ) = repository.updateCustomerDetailsByAdmin(customerId, fullName, phone, email, address, notes, actorRole)

    fun getAdminMetrics(): AdminMetrics = repository.getAdminMetrics()

    fun updateParlourSettings(
        parlourName: String,
        businessHours: String,
        whatsappNumber: String,
        staffPin: String,
        ownerPin: String,
        parlourUpiId: String = ""
    ) = repository.updateParlourSettings(
        parlourName = parlourName,
        businessHours = businessHours,
        whatsappNumber = whatsappNumber,
        staffPin = staffPin,
        ownerPin = ownerPin,
        parlourUpiId = parlourUpiId
    )

    fun updateAppDownloadUrl(url: String): Result<String> = repository.updateAppDownloadUrl(url)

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
        actorRole: String = "Admin"
    ) = repository.updateBrandSettings(
        parlourName = parlourName,
        simpleAdminName = simpleAdminName,
        aboutBio = aboutBio,
        businessHours = businessHours,
        whatsappNumber = whatsappNumber,
        parlourAddress = parlourAddress,
        parlourMapsUrl = parlourMapsUrl,
        googleBusinessEmail = googleBusinessEmail,
        googleBusinessProfileUrl = googleBusinessProfileUrl,
        googleReviewUrl = googleReviewUrl,
        instagramUrl = instagramUrl,
        facebookUrl = facebookUrl,
        websiteUrl = websiteUrl,
        themeAccentHex = themeAccentHex,
        brandLogoBase64 = brandLogoBase64,
        brandBannerBase64 = brandBannerBase64,
        parlourUpiId = parlourUpiId,
        appDownloadUrl = appDownloadUrl,
        enableGoogleReviewPrompt = enableGoogleReviewPrompt,
        actorRole = actorRole
    )

    fun refreshLiveSync() = repository.refreshLiveSync()

    fun markNotificationAsRead(id: Long) = repository.markNotificationAsRead(id)

    fun markAllNotificationsAsRead() = repository.markAllNotificationsAsRead()

    fun getNotificationsForRole(role: UserRole): List<NotificationItem> =
        repository.getNotificationsForRole(role)

    fun updateParlourAbout(aboutBio: String, parlourAddress: String, actorRole: String = "Admin") =
        repository.updateParlourAbout(aboutBio, parlourAddress, actorRole)

    fun updateGoogleBusinessIntegration(
        googleBusinessEmail: String,
        googleBusinessProfileUrl: String,
        googleReviewUrl: String,
        parlourAddress: String,
        parlourMapsUrl: String,
        enableGoogleReviewPrompt: Boolean,
        isGoogleBusinessLinked: Boolean,
        actorRole: String = "Admin"
    ) = repository.updateGoogleBusinessIntegration(
        googleBusinessEmail = googleBusinessEmail,
        googleBusinessProfileUrl = googleBusinessProfileUrl,
        googleReviewUrl = googleReviewUrl,
        parlourAddress = parlourAddress,
        parlourMapsUrl = parlourMapsUrl,
        enableGoogleReviewPrompt = enableGoogleReviewPrompt,
        isGoogleBusinessLinked = isGoogleBusinessLinked,
        actorRole = actorRole
    )

    fun addGoogleBusinessReview(
        customerName: String,
        serviceName: String,
        rating: Int,
        comment: String,
        actorRole: String = "Admin"
    ) = repository.addGoogleBusinessReview(customerName, serviceName, rating, comment, actorRole)

    fun isNotificationPromptCompleted(): Boolean = repository.isNotificationPromptCompleted()

    fun markNotificationPromptCompleted() = repository.markNotificationPromptCompleted()

    fun addGalleryPhoto(
        title: String,
        category: String,
        caption: String,
        imageBase64: String,
        uploadedBy: String = parlourSettings.value.parlourName
    ): GalleryPhoto = repository.addGalleryPhoto(
        title = title,
        category = category,
        caption = caption,
        imageBase64 = imageBase64,
        uploadedBy = uploadedBy
    )

    fun deleteGalleryPhoto(photoId: Long) = repository.deleteGalleryPhoto(photoId)

    // SaaS & Marketplace actions
    fun selectSalon(salonId: Long) = repository.selectSalon(salonId)

    fun loginSalonOwner(): Boolean = repository.loginSalonOwner()

    fun toggleStaffDuty(staffId: Long, isAvailable: Boolean) = repository.toggleStaffDuty(staffId, isAvailable)

    fun applyForSalonPartner(
        salonName: String,
        ownerName: String,
        phone: String,
        email: String,
        city: String,
        selectedPlan: String
    ) = repository.applyForSalonPartner(salonName, ownerName, phone, email, city, selectedPlan)

    fun verifySalonPartner(appId: Long) = repository.verifySalonPartner(appId)

    fun upgradeSalonSubscription(salonId: Long, newPlan: String) = repository.upgradeSalonSubscription(salonId, newPlan)

    fun toggleSaveAiLook(lookId: Long) = repository.toggleSaveAiLook(lookId)

    fun toggleSaveMehndiDesign(designId: Long) = repository.toggleSaveMehndiDesign(designId)

    fun generateAiLook(
        prompt: String,
        category: String,
        hairStyle: String,
        hairColor: String,
        makeupStyle: String,
        onGenerated: (com.example.domain.model.AiLook) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isGeneratingAi.value = true
            kotlinx.coroutines.delay(1200)
            val look = repository.generateAiLook(prompt, category, hairStyle, hairColor, makeupStyle)
            _isGeneratingAi.value = false
            onGenerated(look)
        }
    }

    fun generateAiMehndi(
        prompt: String,
        category: String,
        onGenerated: (com.example.domain.model.MehndiDesign) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isGeneratingAi.value = true
            kotlinx.coroutines.delay(1200)
            val design = repository.generateAiMehndi(prompt, category)
            _isGeneratingAi.value = false
            onGenerated(design)
        }
    }

    fun redeemRewardOffer(offerId: Long): Boolean = repository.redeemRewardOffer(offerId)

    // Cosmetics Shop & Cart
    fun addToCart(product: ShopProduct) = repository.addToCart(product)
    fun decrementCartItem(productId: Long) = repository.decrementCartItem(productId)
    fun removeFromCart(productId: Long) = repository.removeFromCart(productId)
    fun clearCart() = repository.clearCart()

    fun placeShopOrder(
        fulfillmentMethod: FulfillmentMethod,
        deliveryAddress: String,
        paymentMethod: String,
        onResult: (Result<ShopOrder>) -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.placeShopOrder(fulfillmentMethod, deliveryAddress, paymentMethod)
            onResult(res)
        }
    }

    fun addProduct(product: ShopProduct) = repository.addProduct(product)
    fun updateProduct(product: ShopProduct) = repository.updateProduct(product)
    fun toggleProductStock(productId: Long) = repository.toggleProductStock(productId)

    // Staff OTP Onboarding & Phone/Password Login
    fun submitStaffRegistrationRequest(
        fullName: String,
        phone: String,
        password: String
    ): Result<StaffRegistrationRequest> = repository.submitStaffRegistrationRequest(fullName, phone, password)

    fun verifyStaffRegistrationOtp(
        phone: String,
        otpInput: String
    ): Result<StaffUserAccount> = repository.verifyStaffRegistrationOtp(phone, otpInput)

    fun loginStaffWithPhonePassword(
        phone: String,
        password: String
    ): Result<StaffUserAccount> = repository.loginStaffWithPhonePassword(phone, password)

    // --- Exact Customer OTP Onboarding Flow Helpers ---
    fun setPendingOtpSession(phone: String, verificationId: String, fallbackOtpCode: String? = null) {
        _pendingLoginPhone.value = phone.filter { it.isDigit() }.takeLast(10)
        _pendingOtpVerificationId.value = verificationId
        _pendingFallbackOtpCode.value = fallbackOtpCode
    }

    fun clearPendingOtpSession() {
        _pendingOtpVerificationId.value = ""
        _pendingFallbackOtpCode.value = null
    }

    fun hasRegisteredCustomer(phone: String): Boolean = repository.hasRegisteredCustomer(phone)

    fun loginVerifiedPhoneCustomer(phone: String): Customer? = repository.loginVerifiedPhoneCustomer(phone)

    fun completeFirstTimeCustomerName(phone: String, fullName: String, email: String = ""): Customer =
        repository.completeFirstTimeCustomerName(phone, fullName, email)

    // --- [9. Booking Detail] & [11. Review] ---
    fun selectBookingForDetail(bookingId: Long) {
        _selectedBookingId.value = bookingId
    }

    fun getReviewForBooking(bookingId: Long): com.example.domain.model.BookingReview? =
        repository.getReviewForBooking(bookingId)

    fun submitBookingReview(
        bookingId: Long,
        rating: Int,
        tags: List<String>,
        comment: String,
        photoBase64: String = ""
    ): Result<com.example.domain.model.BookingReview> =
        repository.submitBookingReview(bookingId, rating, tags, comment, photoBase64)

    // --- Admin (Simple - Mummy) & Super Admin Daily Operations ---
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
    ): Result<Booking> = repository.createWalkInBooking(
        customerName = customerName,
        customerPhone = customerPhone,
        services = services,
        staffId = staffId,
        date = date,
        timeSlot = timeSlot,
        paymentMethod = paymentMethod,
        markPaidNow = markPaidNow,
        actorRole = actorRole
    )

    fun markBookingPaymentPaid(
        bookingId: Long,
        paymentMethod: PaymentMethod,
        actorRole: String = "Admin"
    ) = repository.markBookingPaymentPaid(bookingId, paymentMethod, actorRole)

    // --- Super Admin Full Control ---
    fun addOfferCoupon(
        code: String,
        title: String,
        discountPercent: Int,
        category: String,
        validTill: String,
        minSpend: Double,
        description: String
    ) = repository.addOfferCoupon(code, title, discountPercent, category, validTill, minSpend, description)

    fun deleteOfferCoupon(couponId: Long) = repository.deleteOfferCoupon(couponId)

    fun addStaffMemberDirectly(
        fullName: String,
        phone: String,
        specialization: String,
        actorRole: String = "Admin",
        email: String = "",
        loginPassword: String = ""
    ): StaffMember? = repository.addStaffMemberDirectly(
        fullName = fullName,
        phone = phone,
        specialization = specialization,
        actorRole = actorRole,
        email = email,
        loginPassword = loginPassword
    )

    fun toggleServiceStaffAssignment(serviceId: Long, staffId: Long, actorRole: String = "Admin") =
        repository.toggleServiceStaffAssignment(serviceId, staffId, actorRole)

    fun addServiceForStaff(
        staffId: Long,
        name: String,
        category: String,
        price: Double,
        durationMinutes: Int,
        description: String,
        actorRole: String = "Admin",
        imageUrl: String = ""
    ): ServiceItem? = repository.addServiceForStaff(
        staffId = staffId,
        name = name,
        category = category,
        price = price,
        durationMinutes = durationMinutes,
        description = description,
        actorRole = actorRole,
        imageUrl = imageUrl
    )

    fun toggleStaffApproved(staffId: Long) = repository.toggleStaffApproved(staffId)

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
    ) = repository.updateAdminAccessSettings(
        isSimpleAdminEnabled = isSimpleAdminEnabled,
        simpleAdminName = simpleAdminName,
        ownerPin = ownerPin,
        staffPin = staffPin,
        superAdminPin = superAdminPin,
        allowAdminCancelBooking = allowAdminCancelBooking,
        allowAdminCollectPayment = allowAdminCollectPayment,
        adminEmails = adminEmails,
        isPinTestingEnabled = isPinTestingEnabled
    )
}
