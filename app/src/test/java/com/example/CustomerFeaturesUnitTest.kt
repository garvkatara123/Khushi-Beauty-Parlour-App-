package com.example

import com.example.domain.model.AiLook
import com.example.domain.model.MehndiDesign
import com.example.domain.model.OfferCoupon
import com.example.domain.model.RewardOffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomerFeaturesUnitTest {

    @Test
    fun testAiLookModelCreation() {
        val look = AiLook(
            id = 1L,
            title = "Caramel Balayage Waves",
            category = "Hairstyle",
            hairStyle = "Long Layered Waves",
            hairColor = "Caramel Balayage",
            makeupStyle = "Soft Glam Nude",
            promptUsed = "Festive wavy hair",
            imageRes = R.drawable.bridal_look_1,
            isSaved = false,
            tags = listOf("Wedding", "Balayage")
        )

        assertEquals("Caramel Balayage Waves", look.title)
        assertEquals("Hairstyle", look.category)
        assertFalse(look.isSaved)
        assertEquals(2, look.tags.size)
    }

    @Test
    fun testMehndiDesignModelCreation() {
        val mehndi = MehndiDesign(
            id = 1L,
            title = "Royal Marwari Bridal Hand",
            category = "Bridal",
            style = "Intricate Peacock & Doli",
            imageRes = R.drawable.bridal_look_3,
            description = "Traditional full bridal palm design",
            estimatedTime = "3.5 hrs",
            price = 3499.0
        )

        assertEquals("Royal Marwari Bridal Hand", mehndi.title)
        assertEquals("Bridal", mehndi.category)
        assertEquals(3499.0, mehndi.price, 0.01)
        assertEquals("3.5 hrs", mehndi.estimatedTime)
    }

    @Test
    fun testRewardOfferRedemptionCalculation() {
        val startingPoints = 1250
        val offer = RewardOffer(
            id = 1L,
            title = "Flat 20% OFF on Next Booking",
            pointsRequired = 500,
            discountText = "20% OFF",
            description = "Valid across all services",
            code = "REWARD20"
        )

        assertTrue(startingPoints >= offer.pointsRequired)
        val remainingPoints = startingPoints - offer.pointsRequired
        assertEquals(750, remainingPoints)
        assertEquals("REWARD20", offer.code)
    }

    @Test
    fun testOfferCouponValidation() {
        val coupon = OfferCoupon(
            id = 1L,
            code = "BEAUTY50",
            title = "Flat 50% OFF on Makeup Services",
            discountPercent = 50,
            category = "Makeup",
            validTill = "30 Nov 2026",
            minSpend = 1499.0,
            description = "Get 50% off on all bridal and party makeup packages"
        )

        assertEquals("BEAUTY50", coupon.code)
        assertEquals(50, coupon.discountPercent)
        val originalAmount = 2000.0
        val discountAmount = (originalAmount * coupon.discountPercentageOrDefault()) / 100.0
        val finalAmount = originalAmount - discountAmount
        assertEquals(1000.0, finalAmount, 0.01)
    }

    @Test
    fun testPhoneNumberLoginAndGuestSession() = kotlinx.coroutines.test.runTest {
        val repo = com.example.data.repository.ParlourRepository.getInstance()

        // Guest browsing sets Guest customer
        repo.loginAsGuest()
        assertEquals("Guest", repo.currentCustomer.value?.fullName)
        assertEquals("GUEST", repo.currentCustomer.value?.accountStatus)

        // Quick phone sign-in rejects <10 digits, matches existing customer, or activates guest profile
        val quickInvalid = repo.quickPhoneSignIn("12345", "Priya")
        assertTrue(quickInvalid.isFailure)

        val quickPriya = repo.quickPhoneSignIn("9811233445", "")
        assertTrue(quickPriya.isSuccess)
        assertEquals("Priya Sharma", repo.currentCustomer.value?.fullName)
        assertEquals("ACTIVE", repo.currentCustomer.value?.accountStatus)

        val quickNew = repo.quickPhoneSignIn("9988776655", "Meera Kapoor")
        assertTrue(quickNew.isSuccess)
        assertEquals("Meera Kapoor", repo.currentCustomer.value?.fullName)
        assertEquals("ACTIVE", repo.currentCustomer.value?.accountStatus)

        // Normalized phone number login matches Priya Sharma (+91 98112 33445)
        val priyaResult = repo.loginCustomer("9811233445", "password123")
        assertTrue(priyaResult.isSuccess)
        assertEquals("Priya Sharma", repo.currentCustomer.value?.fullName)

        // Phone number login matches Garv Katara (9410448040)
        val garvResult = repo.loginCustomer("9410448040", "password123")
        assertTrue(garvResult.isSuccess)
        assertEquals("Garv Katara", repo.currentCustomer.value?.fullName)

        // Logout returns cleanly to Guest mode
        repo.logout()
        assertEquals("GUEST", repo.currentCustomer.value?.accountStatus)
    }

    @Test
    fun testBookingSlotsAndGlow10PromoAndUpcomingBooking() = kotlinx.coroutines.test.runTest {
        val repo = com.example.data.repository.ParlourRepository.getInstance()

        // Slots span 10:00 AM to 8:00 PM across Morning, Afternoon, Evening
        val slots = repo.getAvailableSlotsForDate("2026-11-20", null, 60)
        assertEquals("10:00 AM", slots.first().timeText)
        assertEquals("08:00 PM", slots.last().timeText)
        assertTrue(slots.any { it.startTimeMinutes < 720 }) // Morning
        assertTrue(slots.any { it.startTimeMinutes in 720..959 }) // Afternoon
        assertTrue(slots.any { it.startTimeMinutes >= 960 }) // Evening

        // Seeded services cover all Home categories including Mehndi & Spa
        val categories = repo.services.value.map { it.category }.toSet()
        assertTrue(categories.containsAll(listOf("Hair Care", "Makeup", "Mehndi", "Nails", "Skin Care", "Facial", "Spa")))

        // Multi-service booking with GLOW10 (10% discount) saves to Upcoming (CONFIRMED)
        val s1 = repo.services.value.first { it.id == 102L } // ₹499
        val s2 = repo.services.value.first { it.id == 103L } // ₹999
        val subtotal = s1.price + s2.price // 1498.0
        val discount = kotlin.math.round(subtotal * 0.10) // 150.0
        val initialCount = repo.bookings.value.size

        val bookingRes = repo.createMultiServiceBooking(
            customerId = 1L,
            services = listOf(s1, s2),
            staffId = 1L,
            date = "2026-11-20",
            timeSlot = "05:00 PM",
            paymentMethod = com.example.domain.model.PaymentMethod.UPI,
            notes = "Evening slot",
            promoCode = "GLOW10",
            discountAmount = discount
        )
        assertTrue(bookingRes.isSuccess)
        val booking = bookingRes.getOrThrow()
        assertEquals(com.example.domain.model.BookingStatus.CONFIRMED, booking.status)
        assertTrue(booking.serviceName.contains("Hair Cut & Style"))
        assertTrue(booking.serviceName.contains("Hydra Facial"))
        assertEquals(subtotal - discount, booking.amount, 0.01)
        assertEquals(initialCount + 1, repo.bookings.value.size)
        assertEquals(booking.bookingRef, repo.bookings.value.first().bookingRef)
    }

    @Test
    fun testBookingRescheduleCancelOffersAndRolePinLogin() = kotlinx.coroutines.test.runTest {
        val repo = com.example.data.repository.ParlourRepository.getInstance()

        // Bookings include Upcoming (CONFIRMED), Completed, and Cancelled entries
        val statuses = repo.bookings.value.map { it.status }.toSet()
        assertTrue(statuses.contains(com.example.domain.model.BookingStatus.CONFIRMED))
        assertTrue(statuses.contains(com.example.domain.model.BookingStatus.COMPLETED))
        assertTrue(statuses.contains(com.example.domain.model.BookingStatus.CANCELLED))

        // Reschedule updates date & time slot and sets status CONFIRMED
        val targetBooking = repo.bookings.value.first { it.status == com.example.domain.model.BookingStatus.CONFIRMED }
        repo.rescheduleBooking(targetBooking.id, "2026-11-25", "03:30 PM")
        val updated = repo.bookings.value.first { it.id == targetBooking.id }
        assertEquals("2026-11-25", updated.date)
        assertEquals("03:30 PM", updated.timeSlot)
        assertEquals(com.example.domain.model.BookingStatus.CONFIRMED, updated.status)

        // Cancel transitions booking to CANCELLED
        repo.cancelBooking(targetBooking.id)
        val cancelled = repo.bookings.value.first { it.id == targetBooking.id }
        assertEquals(com.example.domain.model.BookingStatus.CANCELLED, cancelled.status)

        // Active offers include GLOW10 and BRIDAL20
        val codes = repo.offerCoupons.value.map { it.code }
        assertTrue(codes.contains("GLOW10"))
        assertTrue(codes.contains("BRIDAL20"))

        // Role + PIN portal login rejects hardcoded backdoors (1234) and validates exact configured Testing PINs
        repo.setPinTestingEnabled(true)
        assertFalse(repo.loginWithRoleAndPin(com.example.domain.model.UserRole.STAFF, "0000"))
        assertFalse(repo.loginWithRoleAndPin(com.example.domain.model.UserRole.STAFF, "1234"))
        assertTrue(repo.loginWithRoleAndPin(com.example.domain.model.UserRole.STAFF, "1111"))
        assertEquals(com.example.domain.model.UserRole.STAFF, repo.currentRole.value)

        assertFalse(repo.loginWithRoleAndPin(com.example.domain.model.UserRole.SALON_OWNER, "1234"))
        assertTrue(repo.loginWithRoleAndPin(com.example.domain.model.UserRole.SALON_OWNER, "2222"))
        assertEquals(com.example.domain.model.UserRole.SALON_OWNER, repo.currentRole.value)

        assertFalse(repo.loginWithRoleAndPin(com.example.domain.model.UserRole.ADMIN, "1234"))
        assertTrue(repo.loginWithRoleAndPin(com.example.domain.model.UserRole.ADMIN, "9999"))
        assertEquals(com.example.domain.model.UserRole.ADMIN, repo.currentRole.value)
    }

    @Test
    fun testStaffAndSalonOwnerPortalFlows() = kotlinx.coroutines.test.runTest {
        val repo = com.example.data.repository.ParlourRepository.getInstance()

        // 1. Role + PIN 1111 (Staff) and 2222 (Salon Owner)
        assertFalse(repo.loginWithRoleAndPin(com.example.domain.model.UserRole.STAFF, "2222"))
        assertTrue(repo.loginWithRoleAndPin(com.example.domain.model.UserRole.STAFF, "1111"))
        assertEquals(com.example.domain.model.UserRole.STAFF, repo.currentRole.value)

        assertFalse(repo.loginWithRoleAndPin(com.example.domain.model.UserRole.SALON_OWNER, "1111"))
        assertTrue(repo.loginWithRoleAndPin(com.example.domain.model.UserRole.SALON_OWNER, "2222"))
        assertEquals(com.example.domain.model.UserRole.SALON_OWNER, repo.currentRole.value)

        // 2. Staff Clock In / Out toggle
        val staffId = repo.staffList.value.first().id
        val wasAvailable = repo.staffList.value.first { it.id == staffId }.isAvailable
        repo.toggleStaffClockIn(staffId)
        assertEquals(!wasAvailable, repo.staffList.value.first { it.id == staffId }.isAvailable)
        repo.toggleStaffClockIn(staffId)
        assertEquals(wasAvailable, repo.staffList.value.first { it.id == staffId }.isAvailable)

        // 3. Staff Start Service & Mark Completed sync with booking status
        val bookingId = 502L
        repo.updateBookingStatus(bookingId, com.example.domain.model.BookingStatus.CONFIRMED)
        assertEquals(com.example.domain.model.BookingStatus.CONFIRMED, repo.bookings.value.first { it.id == bookingId }.status)
        repo.updateBookingStatus(bookingId, com.example.domain.model.BookingStatus.IN_PROGRESS)
        assertEquals(com.example.domain.model.BookingStatus.IN_PROGRESS, repo.bookings.value.first { it.id == bookingId }.status)
        repo.updateBookingStatus(bookingId, com.example.domain.model.BookingStatus.COMPLETED)
        assertEquals(com.example.domain.model.BookingStatus.COMPLETED, repo.bookings.value.first { it.id == bookingId }.status)

        // 4. Salon Owner Assign Staff
        val secondStaff = repo.staffList.value.first { it.id != staffId && it.isApproved }
        repo.assignStaffToBooking(bookingId, secondStaff.id)
        val reassigned = repo.bookings.value.first { it.id == bookingId }
        assertEquals(secondStaff.id, reassigned.staffId)
        assertEquals(secondStaff.fullName, reassigned.staffName)

        // 5. Salon Owner Edit ₹ Service Price
        val service = repo.services.value.first()
        val originalPrice = service.price
        repo.updateServicePrice(service.id, 1599.0)
        assertEquals(1599.0, repo.services.value.first { it.id == service.id }.price, 0.01)
        repo.updateServicePrice(service.id, originalPrice)

        // 6. Salon Owner Toggle GLOW10 Promo Code
        val glow10 = repo.offerCoupons.value.first { it.code == "GLOW10" }
        assertTrue(glow10.isActive)
        repo.toggleCouponActive(glow10.id)
        assertFalse(repo.offerCoupons.value.first { it.id == glow10.id }.isActive)
        repo.toggleCouponActive(glow10.id)
        assertTrue(repo.offerCoupons.value.first { it.id == glow10.id }.isActive)
    }

    @Test
    fun testSuperAdminHubSettingsAuditLogAndPersistence() = kotlinx.coroutines.test.runTest {
        val repo = com.example.data.repository.ParlourRepository.getInstance()
        val memoryStore = com.example.data.persistence.InMemoryParlourStore()
        val storage = com.example.data.persistence.LocalParlourStorage(memoryStore)
        repo.attachStorage(storage)

        // 1. Unlock Super Admin Hub with demo PIN 9999
        assertFalse(repo.loginWithRoleAndPin(com.example.domain.model.UserRole.ADMIN, "0000"))
        assertTrue(repo.loginWithRoleAndPin(com.example.domain.model.UserRole.ADMIN, "9999"))
        assertEquals(com.example.domain.model.UserRole.ADMIN, repo.currentRole.value)

        // 2. Update Parlour Settings (hours, WhatsApp, Staff/Owner PINs) & verify dynamic PIN login
        val originalSettings = repo.parlourSettings.value
        val logsBefore = repo.auditLogs.value.size
        repo.updateParlourSettings(
            parlourName = "Khushi Beauty Parlour",
            businessHours = "09:30 AM - 09:00 PM",
            whatsappNumber = "+91 98765 00000",
            staffPin = "3333",
            ownerPin = "4444"
        )
        assertEquals("09:30 AM - 09:00 PM", repo.parlourSettings.value.businessHours)
        assertEquals("+91 98765 00000", repo.parlourSettings.value.whatsappNumber)
        assertTrue(repo.loginWithRoleAndPin(com.example.domain.model.UserRole.STAFF, "3333"))
        assertFalse(repo.loginWithRoleAndPin(com.example.domain.model.UserRole.STAFF, "1111"))
        assertTrue(repo.loginWithRoleAndPin(com.example.domain.model.UserRole.SALON_OWNER, "4444"))
        assertFalse(repo.loginWithRoleAndPin(com.example.domain.model.UserRole.SALON_OWNER, "2222"))

        // 3. Audit log captures settings update, price edit, offer toggle, booking status & booking creation
        val svc = repo.services.value.first()
        val origPrice = svc.price
        repo.updateServicePrice(svc.id, origPrice + 100.0)
        val glow10 = repo.offerCoupons.value.first { it.code == "GLOW10" }
        repo.toggleCouponActive(glow10.id)

        val logsAfter = repo.auditLogs.value
        assertTrue(logsAfter.size >= logsBefore + 3)
        assertTrue(logsAfter.any { it.actionType == "SETTINGS_UPDATED" })
        assertTrue(logsAfter.any { it.actionType == "PRICE_EDITED" })
        assertTrue(logsAfter.any { it.actionType == "OFFER_TOGGLED" })

        // 4. Persistence round-trip: verify JSON saved to store accurately reloads modified state
        val reloadedSettings = storage.loadSettings()
        val reloadedServices = storage.loadServices()
        val reloadedOffers = storage.loadOffers()
        val reloadedBookings = storage.loadBookings()
        val reloadedAudit = storage.loadAuditLogs()

        assertEquals("09:30 AM - 09:00 PM", reloadedSettings?.businessHours)
        assertEquals("3333", reloadedSettings?.staffPin)
        assertEquals(origPrice + 100.0, reloadedServices?.first { it.id == svc.id }?.price ?: 0.0, 0.01)
        assertFalse(reloadedOffers?.first { it.id == glow10.id }?.isActive ?: true)
        assertEquals(repo.bookings.value.size, reloadedBookings?.size)
        assertEquals(repo.auditLogs.value.size, reloadedAudit?.size)

        // Restore original defaults for test order independence
        repo.toggleCouponActive(glow10.id)
        repo.updateServicePrice(svc.id, origPrice)
        repo.updateParlourSettings(
            parlourName = originalSettings.parlourName,
            businessHours = originalSettings.businessHours,
            whatsappNumber = originalSettings.whatsappNumber,
            staffPin = originalSettings.staffPin,
            ownerPin = originalSettings.ownerPin
        )
    }

    @Test
    fun testCosmeticsShopCartOrdersAndOwnerProductManagement() = kotlinx.coroutines.test.runTest {
        val repo = com.example.data.repository.ParlourRepository.getInstance()
        val memoryStore = com.example.data.persistence.InMemoryParlourStore()
        val storage = com.example.data.persistence.LocalParlourStorage(memoryStore)
        repo.attachStorage(storage)
        repo.clearCart()

        // 1. Curated cosmetics products cover Skincare, Makeup, Hair Care, Bridal Kits
        val categories = repo.products.value.map { it.category }.toSet()
        assertTrue(categories.containsAll(listOf("Skincare", "Makeup", "Hair Care", "Bridal Kits")))

        // 2. Cart addition/decrement & out-of-stock guard
        val p1 = repo.products.value.first { it.inStock }
        repo.addToCart(p1)
        repo.addToCart(p1)
        assertEquals(2, repo.cartItems.value.first { it.product.id == p1.id }.quantity)
        repo.decrementCartItem(p1.id)
        assertEquals(1, repo.cartItems.value.first { it.product.id == p1.id }.quantity)

        // Toggle stock off via Owner and ensure out-of-stock product cannot be added
        val p2 = repo.products.value.first { it.id != p1.id && it.inStock }
        repo.toggleProductStock(p2.id)
        assertFalse(repo.products.value.first { it.id == p2.id }.inStock)
        repo.addToCart(repo.products.value.first { it.id == p2.id })
        assertFalse(repo.cartItems.value.any { it.product.id == p2.id })
        repo.toggleProductStock(p2.id) // restore

        // 3. Place Shop Order (Local Delivery validation + success)
        repo.quickPhoneSignIn("9811233445", "Priya Sharma")
        val missingAddressRes = repo.placeShopOrder(
            fulfillmentMethod = com.example.domain.model.FulfillmentMethod.LOCAL_DELIVERY,
            deliveryAddress = "",
            paymentMethod = "Pay on Delivery / UPI"
        )
        assertTrue(missingAddressRes.isFailure)

        val validOrderRes = repo.placeShopOrder(
            fulfillmentMethod = com.example.domain.model.FulfillmentMethod.LOCAL_DELIVERY,
            deliveryAddress = "House 14, Saket Colony, Hathras",
            paymentMethod = "Pay on Delivery / UPI"
        )
        assertTrue(validOrderRes.isSuccess)
        val placedOrder = validOrderRes.getOrThrow()
        assertTrue(placedOrder.orderRef.startsWith("KSO-"))
        assertEquals(com.example.domain.model.FulfillmentMethod.LOCAL_DELIVERY, placedOrder.fulfillmentMethod)
        assertTrue(repo.cartItems.value.isEmpty())
        assertTrue(repo.orders.value.any { it.orderRef == placedOrder.orderRef })

        // 4. Owner Add & Edit Product + persistence check
        repo.addProduct(
            com.example.domain.model.ShopProduct(
                id = 0L,
                name = "Rosemary Scalp Tonic",
                category = "Hair Care",
                description = "Strengthens hair roots naturally",
                sizeLabel = "100 ml",
                price = 399.0,
                originalPrice = 499.0,
                inStock = true,
                imageRes = R.drawable.img_product_haircare
            )
        )
        assertTrue(repo.products.value.any { it.name == "Rosemary Scalp Tonic" })

        val persistedOrders = storage.loadOrders()
        val persistedProducts = storage.loadProducts()
        assertTrue(persistedOrders?.any { it.orderRef == placedOrder.orderRef } == true)
        assertTrue(persistedProducts?.any { it.name == "Rosemary Scalp Tonic" } == true)
    }

    @Test
    fun testStaffRegistrationAdminOtpAndPhonePasswordLogin() = kotlinx.coroutines.test.runTest {
        val repo = com.example.data.repository.ParlourRepository.getInstance()
        val memoryStore = com.example.data.persistence.InMemoryParlourStore()
        val storage = com.example.data.persistence.LocalParlourStorage(memoryStore)
        repo.attachStorage(storage)

        val staffPhone = "9876501234"
        // 1. Submit staff registration -> pending request with 6-digit Admin OTP
        val reqRes = repo.submitStaffRegistrationRequest(
            fullName = "Riya Verma",
            phone = staffPhone,
            password = "secret123"
        )
        assertTrue(reqRes.isSuccess)
        val req = reqRes.getOrThrow()
        assertEquals(6, req.adminOtp.length)
        assertEquals(com.example.domain.model.StaffRequestStatus.PENDING, req.status)
        assertTrue(repo.staffRequests.value.any { it.id == req.id && it.adminOtp == req.adminOtp })

        // 2. Unverified staff cannot log in before Admin OTP verification
        val unverifiedLogin = repo.loginStaffWithPhonePassword(staffPhone, "secret123")
        assertTrue(unverifiedLogin.isFailure)

        // 3. Wrong OTP fails
        val wrongOtpRes = repo.verifyStaffRegistrationOtp(staffPhone, "000000")
        assertTrue(wrongOtpRes.isFailure)

        // 4. Correct 6-digit Admin OTP marks staff verified & creates StaffUserAccount
        val verifyRes = repo.verifyStaffRegistrationOtp(staffPhone, req.adminOtp)
        assertTrue(verifyRes.isSuccess)
        val verifiedAccount = verifyRes.getOrThrow()
        assertTrue(verifiedAccount.verified)
        assertEquals(com.example.domain.model.UserRole.STAFF, repo.currentRole.value)
        assertEquals(
            com.example.domain.model.StaffRequestStatus.VERIFIED,
            repo.staffRequests.value.first { it.id == req.id }.status
        )

        // 5. Login with Phone + Password (wrong password fails, correct password succeeds)
        repo.setRole(com.example.domain.model.UserRole.CUSTOMER)
        assertTrue(repo.loginStaffWithPhonePassword(staffPhone, "wrongpass").isFailure)
        val loginRes = repo.loginStaffWithPhonePassword(staffPhone, "secret123")
        assertTrue(loginRes.isSuccess)
        assertEquals(com.example.domain.model.UserRole.STAFF, repo.currentRole.value)

        // 6. Verify LocalParlourStorage persistence
        assertTrue(storage.loadStaffRequests()?.any { it.id == req.id } == true)
        assertTrue(storage.loadStaffUsers()?.any { it.phone == staffPhone && it.verified } == true)
    }

    @Test
    fun testExactWorkflowOtpReviewWalkInAndAdminAccessControl() = kotlinx.coroutines.test.runTest {
        val repo = com.example.data.repository.ParlourRepository.getInstance()
        val memoryStore = com.example.data.persistence.InMemoryParlourStore()
        val storage = com.example.data.persistence.LocalParlourStorage(memoryStore)
        repo.attachStorage(storage)

        // 1. First-time vs Returning Customer OTP flow ([1. Login] -> [2. OTP Verify] -> [3. Naam daalo] -> [4. HOME])
        val brandNewPhone = "9012345678"
        assertFalse(repo.hasRegisteredCustomer(brandNewPhone))
        val createdCustomer = repo.completeFirstTimeCustomerName(brandNewPhone, "Kavita Verma")
        assertEquals("Kavita Verma", createdCustomer.fullName)
        assertTrue(repo.hasRegisteredCustomer(brandNewPhone))

        repo.logout()
        val returningCustomer = repo.loginVerifiedPhoneCustomer(brandNewPhone)
        assertEquals("Kavita Verma", returningCustomer?.fullName)
        assertEquals("ACTIVE", returningCustomer?.accountStatus)

        // 2. Walk-in Booking & Payment Collection (Admin Simple / Mummy -> Aaj Ki Kamai)
        val svc = repo.services.value.first()
        val staffId = repo.staffList.value.first().id
        val walkInRes = repo.createWalkInBooking(
            customerName = "Sunita Devi",
            customerPhone = "9876001122",
            services = listOf(svc),
            staffId = staffId,
            date = "2026-11-27",
            timeSlot = "11:00 AM",
            paymentMethod = com.example.domain.model.PaymentMethod.CASH,
            markPaidNow = false,
            actorRole = "Mummy (Admin)"
        )
        assertTrue(walkInRes.isSuccess)
        val walkIn = walkInRes.getOrThrow()
        assertEquals(com.example.domain.model.PaymentStatus.PENDING, walkIn.paymentStatus)

        repo.markBookingPaymentPaid(walkIn.id, com.example.domain.model.PaymentMethod.UPI, "Mummy (Admin)")
        val paidWalkIn = repo.bookings.value.first { it.id == walkIn.id }
        assertEquals(com.example.domain.model.PaymentStatus.PAID, paidWalkIn.paymentStatus)
        assertEquals(com.example.domain.model.PaymentMethod.UPI, paidWalkIn.paymentMethod)

        // 3. Review only allowed after COMPLETED ([9. Booking Detail] -> [11. Review])
        val earlyReview = repo.submitBookingReview(walkIn.id, 5, listOf("Great Results"), "Nice")
        assertTrue(earlyReview.isFailure)

        repo.updateBookingStatus(walkIn.id, com.example.domain.model.BookingStatus.COMPLETED)
        val completedReview = repo.submitBookingReview(walkIn.id, 5, listOf("Great Results", "Polite Staff"), "Bahut accha experience!")
        assertTrue(completedReview.isSuccess)
        assertEquals(5, repo.getReviewForBooking(walkIn.id)?.rating)
        assertTrue(storage.loadReviews()?.any { it.bookingId == walkIn.id } == true)

        // 4. Super Admin controls: pause Simple Admin (Mummy) access, add/delete offer, add/disable staff
        val originalSettings = repo.parlourSettings.value
        repo.updateAdminAccessSettings(
            isSimpleAdminEnabled = false,
            simpleAdminName = "Mummy (Admin)",
            ownerPin = originalSettings.ownerPin,
            staffPin = originalSettings.staffPin,
            superAdminPin = originalSettings.superAdminPin,
            allowAdminCancelBooking = false,
            allowAdminCollectPayment = true
        )
        assertFalse(repo.loginWithRoleAndPin(com.example.domain.model.UserRole.SALON_OWNER, originalSettings.ownerPin))

        // Re-enable Simple Admin
        repo.updateAdminAccessSettings(
            isSimpleAdminEnabled = true,
            simpleAdminName = "Mummy (Admin)",
            ownerPin = originalSettings.ownerPin,
            staffPin = originalSettings.staffPin,
            superAdminPin = originalSettings.superAdminPin,
            allowAdminCancelBooking = true,
            allowAdminCollectPayment = true
        )
        assertTrue(repo.loginWithRoleAndPin(com.example.domain.model.UserRole.SALON_OWNER, originalSettings.ownerPin))

        repo.addOfferCoupon("DIWALI25", "Diwali Special", 25, "All", "31 Dec", 499.0, "25% off")
        val addedOffer = repo.offerCoupons.value.firstOrNull { it.code == "DIWALI25" }
        assertTrue(addedOffer != null)
        repo.deleteOfferCoupon(addedOffer!!.id)
        assertFalse(repo.offerCoupons.value.any { it.code == "DIWALI25" })
    }

    @Test
    fun testFifteenMinuteSlotsAndStaffServicesPriceManagement() = kotlinx.coroutines.test.runTest {
        val repo = com.example.data.repository.ParlourRepository.getInstance()
        val memoryStore = com.example.data.persistence.InMemoryParlourStore()
        val storage = com.example.data.persistence.LocalParlourStorage(memoryStore)
        repo.attachStorage(storage)

        // 1. Verify exact 15-minute gap slots from 10:00 AM to 08:00 PM (41 slots)
        val slots = repo.getAvailableSlotsForDate("2026-12-10", null, 45)
        assertEquals(41, slots.size)
        assertEquals("10:00 AM", slots[0].timeText)
        assertEquals("10:15 AM", slots[1].timeText)
        assertEquals("10:30 AM", slots[2].timeText)
        assertEquals("10:45 AM", slots[3].timeText)
        assertEquals("07:45 PM", slots[slots.size - 2].timeText)
        assertEquals("08:00 PM", slots.last().timeText)

        // 2. Verify Admin / Super Admin can add new staff + add custom service with price for that staff + toggle existing service
        val newStaff = repo.addStaffMemberDirectly(
            fullName = "Neha Joshi",
            phone = "9876112233",
            specialization = "Bridal & Nail Art",
            actorRole = "Admin"
        )
        assertTrue(newStaff != null)
        val staffId = newStaff!!.id

        val staffService = repo.addServiceForStaff(
            staffId = staffId,
            name = "Chrome Gel Nail Extension",
            category = "Nails",
            price = 1299.0,
            durationMinutes = 60,
            description = "Premium glossy chrome nail art",
            actorRole = "Admin"
        )
        assertTrue(staffService != null)
        assertEquals(1299.0, staffService!!.price, 0.01)
        assertTrue(staffId in staffService.eligibleStaffIds)

        // Update price of staff's service
        repo.updateServicePrice(staffService.id, 1499.0)
        assertEquals(1499.0, repo.services.value.first { it.id == staffService.id }.price, 0.01)

        // Toggle assignment of an existing service to new staff
        val existingSvc = repo.services.value.first { it.id != staffService.id }
        val wasAssigned = staffId in existingSvc.eligibleStaffIds
        repo.toggleServiceStaffAssignment(existingSvc.id, staffId, "Super Admin")
        val afterToggle = repo.services.value.first { it.id == existingSvc.id }
        assertEquals(!wasAssigned, staffId in afterToggle.eligibleStaffIds)
    }

    @Test
    fun testPortalPhonePasswordSecurityLockoutAndPinDisable() = kotlinx.coroutines.test.runTest {
        val repo = com.example.data.repository.ParlourRepository.getInstance()
        val memoryStore = com.example.data.persistence.InMemoryParlourStore()
        val storage = com.example.data.persistence.LocalParlourStorage(memoryStore)
        repo.attachStorage(storage)
        repo.resetPortalSecurityState()

        // 1. Short password rejected (<6 chars)
        assertTrue(repo.savePortalCredentials(com.example.domain.model.UserRole.ADMIN, "9410448040", "1234").isFailure)

        // 2. Configure Super Admin & Admin (Mummy) Phone + Password (stored as salted PBKDF2 hash, never plaintext)
        assertTrue(repo.savePortalCredentials(com.example.domain.model.UserRole.ADMIN, "9410448040", "SuperPass#26").isSuccess)
        assertTrue(repo.savePortalCredentials(com.example.domain.model.UserRole.SALON_OWNER, "9811223344", "MummyPass#26").isSuccess)

        val settings = repo.parlourSettings.value
        assertTrue(settings.superAdminPasswordHash.startsWith("pbkdf2$"))
        assertFalse(settings.superAdminPasswordHash.contains("SuperPass"))
        assertTrue(settings.adminPasswordHash.startsWith("pbkdf2$"))
        assertFalse(settings.adminPasswordHash.contains("MummyPass"))

        // 3. Add a Staff member with initial login password & verify all 3 portals log in via Phone + Password
        val staff = repo.addStaffMemberDirectly(
            fullName = "Pooja Rani",
            phone = "9876540011",
            specialization = "Makeup Artist",
            actorRole = "Super Admin",
            loginPassword = "StaffPass#26"
        )
        assertTrue(staff != null)

        assertTrue(repo.loginPortalWithPhonePassword(com.example.domain.model.UserRole.STAFF, "9876540011", "StaffPass#26").isSuccess)
        assertEquals(com.example.domain.model.UserRole.STAFF, repo.currentRole.value)

        assertTrue(repo.loginPortalWithPhonePassword(com.example.domain.model.UserRole.SALON_OWNER, "9811223344", "MummyPass#26").isSuccess)
        assertEquals(com.example.domain.model.UserRole.SALON_OWNER, repo.currentRole.value)

        assertTrue(repo.loginPortalWithPhonePassword(com.example.domain.model.UserRole.ADMIN, "9410448040", "SuperPass#26").isSuccess)
        assertEquals(com.example.domain.model.UserRole.ADMIN, repo.currentRole.value)

        // 4. Turn OFF Testing PIN login -> PIN fails even with valid PIN, while Phone + Password keeps working
        repo.setPinTestingEnabled(false)
        assertFalse(repo.loginWithRoleAndPin(com.example.domain.model.UserRole.ADMIN, "9999"))
        assertTrue(repo.loginPortalWithPhonePassword(com.example.domain.model.UserRole.ADMIN, "9410448040", "SuperPass#26").isSuccess)

        // 5. Brute-force / hit-and-trial lockout after 5 wrong attempts
        repeat(5) {
            assertTrue(repo.loginPortalWithPhonePassword(com.example.domain.model.UserRole.ADMIN, "9410448040", "WrongPass!").isFailure)
        }
        assertTrue(repo.isPortalLockedOut())
        // Even correct password is blocked during active lockout
        assertTrue(repo.loginPortalWithPhonePassword(com.example.domain.model.UserRole.ADMIN, "9410448040", "SuperPass#26").isFailure)
        assertTrue(repo.auditLogs.value.any { it.actionType == "PORTAL_LOGIN_LOCKED" })

        // Clean up state for test order independence
        repo.resetPortalSecurityState()
        repo.setPinTestingEnabled(true)
    }
}

private fun OfferCoupon.discountPercentageOrDefault(): Int = discountPercent
