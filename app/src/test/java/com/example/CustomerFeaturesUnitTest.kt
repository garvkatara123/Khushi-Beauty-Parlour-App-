package com.example

import com.example.domain.model.AiLook
import com.example.domain.model.MehndiDesign
import com.example.domain.model.OfferCoupon
import com.example.domain.model.RewardOffer
import com.example.domain.model.displayUniqueId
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

    @Test
    fun testCompulsoryCustomerProfileEmailPersistenceAndMehndiAddress() = kotlinx.coroutines.test.runTest {
        val repo = com.example.data.repository.ParlourRepository.getInstance()
        val memoryStore = com.example.data.persistence.InMemoryParlourStore()
        val storage = com.example.data.persistence.LocalParlourStorage(memoryStore)
        repo.attachStorage(storage)

        // 1. Legacy "Khushi Beauty Parlour" address is sanitized to blank (never auto-filled)
        assertEquals("", repo.sanitizeCustomerAddress("Khushi Beauty Parlour"))
        assertEquals("", repo.sanitizeCustomerAddress("Khushi Beauty Parlour, Hathras"))
        assertEquals("House 22, Saket Colony, Hathras", repo.sanitizeCustomerAddress("House 22, Saket Colony, Hathras"))

        // 2. Profile without email is incomplete; saving Name + 10-digit Phone + Email marks it complete & persists across reload
        val testPhone = "9123456789"
        val incomplete = repo.completeFirstTimeCustomerName(testPhone, "Anjali Sharma", email = "")
        assertFalse(repo.isCustomerProfileComplete(incomplete))
        assertEquals("", incomplete.address)

        val complete = repo.completeFirstTimeCustomerName(testPhone, "Anjali Sharma", email = "anjali.sharma@gmail.com")
        assertTrue(repo.isCustomerProfileComplete(complete))
        assertTrue(repo.hasCompleteCustomerProfileForPhone(testPhone))
        assertEquals("anjali.sharma@gmail.com", complete.email)
        assertEquals("", complete.address)

        // Simulate app restart by re-attaching the same persisted store -> email must NOT disappear
        repo.attachStorage(storage)
        assertEquals("Anjali Sharma", repo.currentCustomer.value?.fullName)
        assertEquals("anjali.sharma@gmail.com", repo.currentCustomer.value?.email)
        assertEquals("", repo.currentCustomer.value?.address)

        // 3. Mehndi booking rejects blank / short / default parlour address
        val mehndiService = repo.services.value.first { repo.isMehndiService(it) }
        val staffId = repo.staffList.value.first().id

        val noAddressRes = repo.createMultiServiceBooking(
            customerId = complete.id,
            services = listOf(mehndiService),
            staffId = staffId,
            date = "2026-12-18",
            timeSlot = "11:00 AM",
            paymentMethod = com.example.domain.model.PaymentMethod.UPI,
            notes = "",
            serviceAddress = ""
        )
        assertTrue(noAddressRes.isFailure)

        val parlourAddressRes = repo.createMultiServiceBooking(
            customerId = complete.id,
            services = listOf(mehndiService),
            staffId = staffId,
            date = "2026-12-18",
            timeSlot = "11:00 AM",
            paymentMethod = com.example.domain.model.PaymentMethod.UPI,
            notes = "",
            serviceAddress = "Khushi Beauty Parlour, Hathras"
        )
        assertTrue(parlourAddressRes.isFailure)

        // 4. Mehndi booking succeeds with real home/venue address and records it in booking notes
        val validMehndiRes = repo.createMultiServiceBooking(
            customerId = complete.id,
            services = listOf(mehndiService),
            staffId = staffId,
            date = "2026-12-18",
            timeSlot = "11:00 AM",
            paymentMethod = com.example.domain.model.PaymentMethod.UPI,
            notes = "Bridal full hand",
            serviceAddress = "House 18, Aligarh Road, Hathras"
        )
        assertTrue(validMehndiRes.isSuccess)
        val mehndiBooking = validMehndiRes.getOrThrow()
        assertTrue(mehndiBooking.notes.contains("Mehndi Address: House 18, Aligarh Road, Hathras"))
        assertTrue(mehndiBooking.notes.contains("Bridal full hand"))
        assertEquals("House 18, Aligarh Road, Hathras", repo.currentCustomer.value?.address)

        // 5. Non-Mehndi service booking succeeds without requiring an address
        val nonMehndiService = repo.services.value.first { !repo.isMehndiService(it) }
        val nonMehndiRes = repo.createMultiServiceBooking(
            customerId = complete.id,
            services = listOf(nonMehndiService),
            staffId = staffId,
            date = "2026-12-19",
            timeSlot = "02:00 PM",
            paymentMethod = com.example.domain.model.PaymentMethod.CASH,
            notes = "",
            serviceAddress = ""
        )
        assertTrue(nonMehndiRes.isSuccess)
    }

    @Test
    fun testLiveOfferDiscountCalculationAndBookingMetadataParsing() = kotlinx.coroutines.test.runTest {
        val repo = com.example.data.repository.ParlourRepository.getInstance()
        val vm = com.example.ui.viewmodel.ParlourViewModel(repo)
        val service = repo.services.value.first { !repo.isMehndiService(it) && it.price >= 500.0 }
        val staffId = repo.staffList.value.first().id

        // 1. Applying an active offer updates appliedPromoCode immediately and computes live discount
        val applied = vm.applyPromoCode("GLOW10")
        assertTrue(applied)
        assertEquals("GLOW10", vm.appliedPromoCode.value)
        assertEquals(10, vm.getAppliedDiscountPercent())

        val expectedDiscount = kotlin.math.round(service.price * 0.10)
        assertEquals(expectedDiscount, vm.calculateDiscountAmount(service.price), 0.01)

        // 2. Switching offers immediately recalculates live discount
        val switched = vm.applyPromoCode("BRIDAL20")
        assertTrue(switched)
        assertEquals("BRIDAL20", vm.appliedPromoCode.value)
        val expected20Discount = kotlin.math.round(service.price * 0.20)
        assertEquals(expected20Discount, vm.calculateDiscountAmount(service.price), 0.01)

        // 3. Creating a booking persists discounted total + structured offer & discount details
        val bookingRes = repo.createMultiServiceBooking(
            customerId = repo.currentCustomer.value?.id ?: 1L,
            services = listOf(service),
            staffId = staffId,
            date = "2026-12-22",
            timeSlot = "03:00 PM",
            paymentMethod = com.example.domain.model.PaymentMethod.UPI,
            notes = "Keep it natural",
            promoCode = "BRIDAL20",
            discountAmount = expected20Discount
        )
        assertTrue(bookingRes.isSuccess)
        val booking = bookingRes.getOrThrow()
        assertEquals(service.price - expected20Discount, booking.amount, 0.01)

        val parsed = com.example.domain.model.parseBookingNotesMetadata(booking.notes)
        assertTrue(parsed.hasOfferDiscount)
        assertTrue(parsed.offerCodeAndTitle.contains("BRIDAL20"))
        assertEquals(expected20Discount.toInt(), parsed.discountAmount)
        assertEquals(service.price.toInt(), parsed.originalAmount)
        assertEquals("Keep it natural", parsed.customerNotes)
    }

    @Test
    fun testCustomerDirectoryFiltersAndHighestPayingSort() {
        val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
        val calOld = java.util.Calendar.getInstance().apply { add(java.util.Calendar.DAY_OF_MONTH, -45) }
        val oldDate = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(calOld.time)

        val c1 = com.example.domain.model.Customer(
            id = 101L,
            fullName = "Ritu Verma",
            phone = "9811000001",
            email = "ritu@gmail.com",
            address = "Saket Colony, Hathras",
            createdAt = today,
            accountStatus = "ACTIVE"
        )
        val c2 = com.example.domain.model.Customer(
            id = 102L,
            fullName = "Sonal Gupta",
            phone = "9811000002",
            email = "sonal@gmail.com",
            address = "Civil Lines, Aligarh",
            createdAt = oldDate,
            accountStatus = "ACTIVE"
        )

        val bookings = listOf(
            com.example.domain.model.Booking(
                id = 9001L,
                bookingRef = "KB-9001",
                customerId = 101L,
                customerName = "Ritu Verma",
                customerPhone = "9811000001",
                serviceId = 101L,
                serviceName = "Facial",
                serviceDurationMinutes = 45,
                staffId = 1L,
                staffName = "Khushi",
                date = today,
                timeSlot = "11:00 AM",
                status = com.example.domain.model.BookingStatus.COMPLETED,
                paymentMethod = com.example.domain.model.PaymentMethod.UPI,
                paymentStatus = com.example.domain.model.PaymentStatus.PAID,
                amount = 1500.0
            ),
            com.example.domain.model.Booking(
                id = 9002L,
                bookingRef = "KB-9002",
                customerId = 102L,
                customerName = "Sonal Gupta",
                customerPhone = "9811000002",
                serviceId = 101L,
                serviceName = "Bridal Makeup",
                serviceDurationMinutes = 120,
                staffId = 1L,
                staffName = "Khushi",
                date = oldDate,
                timeSlot = "02:00 PM",
                status = com.example.domain.model.BookingStatus.COMPLETED,
                paymentMethod = com.example.domain.model.PaymentMethod.CASH,
                paymentStatus = com.example.domain.model.PaymentStatus.PAID,
                amount = 8500.0
            )
        )

        val rows = com.example.ui.screens.admin.buildCustomerDirectoryRows(listOf(c1, c2), bookings)
        assertEquals(2, rows.size)

        // Highest paying sort puts Sonal (₹8500) before Ritu (₹1500)
        val highestPaying = com.example.ui.screens.admin.filterAndSortCustomerDirectory(
            rows = rows,
            searchQuery = "",
            dateFilter = com.example.ui.screens.admin.CustomerDateFilter.ALL,
            exactDateFilter = null,
            locationFilter = "All",
            sortOption = com.example.ui.screens.admin.CustomerSortOption.HIGHEST_PAYING
        )
        assertEquals("Sonal Gupta", highestPaying.first().customer.fullName)
        assertEquals(8500.0, highestPaying.first().totalPaidAmount, 0.01)

        // Today date filter returns only Ritu Verma
        val joinedToday = com.example.ui.screens.admin.filterAndSortCustomerDirectory(
            rows = rows,
            searchQuery = "",
            dateFilter = com.example.ui.screens.admin.CustomerDateFilter.TODAY,
            exactDateFilter = null,
            locationFilter = "All",
            sortOption = com.example.ui.screens.admin.CustomerSortOption.NEWEST_JOINED
        )
        assertEquals(1, joinedToday.size)
        assertEquals("Ritu Verma", joinedToday.first().customer.fullName)

        // Location filter matches Aligarh
        val aligarhOnly = com.example.ui.screens.admin.filterAndSortCustomerDirectory(
            rows = rows,
            searchQuery = "",
            dateFilter = com.example.ui.screens.admin.CustomerDateFilter.ALL,
            exactDateFilter = null,
            locationFilter = "Aligarh",
            sortOption = com.example.ui.screens.admin.CustomerSortOption.NEWEST_JOINED
        )
        assertEquals(1, aligarhOnly.size)
        assertEquals("Sonal Gupta", aligarhOnly.first().customer.fullName)
    }

    @Test
    fun testNotificationsRemindersAndBusinessGallerySync() = kotlinx.coroutines.test.runTest {
        val repo = com.example.data.repository.ParlourRepository.getInstance()
        val memoryStore = com.example.data.persistence.InMemoryParlourStore()
        val storage = com.example.data.persistence.LocalParlourStorage(memoryStore)
        repo.attachStorage(storage)

        // 1. Adding an offer creates a broadcast notification for Customers, Staff & Admin
        val offerBefore = repo.notifications.value.size
        repo.addOfferCoupon("FESTIVE30", "Festive Glow 30%", 30, "All", "31 Dec", 500.0, "Flat 30% OFF")
        assertTrue(repo.notifications.value.size > offerBefore)
        assertTrue(repo.getNotificationsForRole(com.example.domain.model.UserRole.CUSTOMER).any { it.message.contains("FESTIVE30") })
        assertTrue(repo.getNotificationsForRole(com.example.domain.model.UserRole.ADMIN).any { it.message.contains("FESTIVE30") })
        repo.offerCoupons.value.firstOrNull { it.code == "FESTIVE30" }?.let { repo.deleteOfferCoupon(it.id) }

        // 2. Upcoming appointment reminder computes 2-hour urgent & 1-day reminder stages accurately
        val nowMs = System.currentTimeMillis()
        val in90MinsCal = java.util.Calendar.getInstance().apply { timeInMillis = nowMs + 90L * 60L * 1000L }
        val dateFmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        val timeFmt = java.text.SimpleDateFormat("hh:mm a", java.util.Locale.US)
        val soonBooking = com.example.domain.model.Booking(
            id = 7777L,
            bookingRef = "KB-7777",
            customerId = 1L,
            customerName = "Priya Sharma",
            customerPhone = "9811233445",
            serviceId = 101L,
            serviceName = "Bridal Makeup",
            serviceDurationMinutes = 120,
            staffId = 1L,
            staffName = "Khushi",
            date = dateFmt.format(in90MinsCal.time),
            timeSlot = timeFmt.format(in90MinsCal.time),
            status = com.example.domain.model.BookingStatus.CONFIRMED,
            paymentMethod = com.example.domain.model.PaymentMethod.UPI,
            paymentStatus = com.example.domain.model.PaymentStatus.PENDING,
            amount = 4999.0
        )
        val reminders = com.example.notifications.ParlourNotificationHelper.computeUpcomingReminders(
            bookings = listOf(soonBooking),
            nowMillis = nowMs
        )
        assertEquals(1, reminders.size)
        assertTrue(reminders.first().isUrgentTwoHourWindow)

        // 3. Business About bio & Gallery Photo upload/delete persist cleanly
        val origSettings = repo.parlourSettings.value
        repo.updateParlourAbout(
            aboutBio = "Best bridal studio in Hathras since 2018.",
            parlourAddress = "Main Market, Hathras, UP",
            actorRole = "Super Admin"
        )
        assertEquals("Best bridal studio in Hathras since 2018.", repo.parlourSettings.value.aboutBio)
        assertEquals("Main Market, Hathras, UP", repo.parlourSettings.value.parlourAddress)

        val photo = repo.addGalleryPhoto(
            title = "HD Dulhan Look",
            category = "Bridal",
            caption = "Real bride makeover",
            imageBase64 = "dGVzdF9pbWFnZQ==",
            uploadedBy = "Admin"
        )
        assertTrue(repo.galleryPhotos.value.any { it.id == photo.id && it.title == "HD Dulhan Look" })
        assertTrue(storage.loadGalleryPhotos()?.any { it.id == photo.id } == true)

        repo.deleteGalleryPhoto(photo.id)
        assertFalse(repo.galleryPhotos.value.any { it.id == photo.id })

        // Restore original bio
        repo.updateParlourAbout(origSettings.aboutBio, origSettings.parlourAddress, "Super Admin")
    }

    @Test
    fun testCustomerBottomAppendNotesAndPersistentCloudEmail() = kotlinx.coroutines.test.runTest {
        val repo = com.example.data.repository.ParlourRepository.getInstance()
        val memoryStore = com.example.data.persistence.InMemoryParlourStore()
        val storage = com.example.data.persistence.LocalParlourStorage(memoryStore)
        repo.attachStorage(storage)

        // 1. Add a brand new customer via Admin -> appended at the bottom in CONNECTED_ORDER
        val oldCustomer = com.example.domain.model.Customer(
            id = 501L,
            fullName = "Bhavana Kumari",
            phone = "+91 9811111111",
            email = "bhavana@gmail.com",
            createdAt = "2025-01-10",
            accountStatus = "ACTIVE"
        )
        val addRes = repo.addCustomerByAdmin(
            fullName = "Zoya Khan",
            phone = "9822222222",
            email = "zoya@gmail.com",
            address = "Saket Colony, Hathras",
            notes = "Prefers herbal facial",
            actorRole = "Admin"
        )
        assertTrue(addRes.isSuccess)
        val added = addRes.getOrThrow()
        assertEquals("Prefers herbal facial", added.notes)

        val rows = com.example.ui.screens.admin.buildCustomerDirectoryRows(
            customers = listOf(added, oldCustomer),
            bookings = emptyList()
        )
        val ordered = com.example.ui.screens.admin.filterAndSortCustomerDirectory(
            rows = rows,
            searchQuery = "",
            dateFilter = com.example.ui.screens.admin.CustomerDateFilter.ALL,
            exactDateFilter = null,
            locationFilter = "All",
            sortOption = com.example.ui.screens.admin.CustomerSortOption.CONNECTED_ORDER
        )
        assertEquals("Bhavana Kumari", ordered.first().customer.fullName)
        assertEquals("Zoya Khan", ordered.last().customer.fullName)

        // 2. Updating notes preserves original createdAt join date
        val originalJoinDate = added.createdAt
        val updRes = repo.updateCustomerDetailsByAdmin(
            customerId = added.id,
            fullName = added.fullName,
            phone = added.phone,
            email = added.email,
            address = added.address,
            notes = "Booked bridal trial for December",
            actorRole = "Super Admin"
        )
        assertTrue(updRes.isSuccess)
        val updated = updRes.getOrThrow()
        assertEquals("Booked bridal trial for December", updated.notes)
        assertEquals(originalJoinDate, updated.createdAt)

        // 3. Connected cloud email persists across app reload (attachStorage)
        storage.saveConnectedCloudEmail("kataragarv388@gmail.com")
        repo.attachStorage(storage)
        assertEquals("kataragarv388@gmail.com", repo.cloudUserEmail.value)
    }

    @Test
    fun testAdminCustomersDeduplicationCrashFixAndMehndiFilters() {
        // 1. Duplicate customers with identical id/phone collapse cleanly so Admin/Super Admin LazyColumn never crashes
        val dupA = com.example.domain.model.Customer(
            id = 1L,
            customerKey = "",
            fullName = "Garv Katara",
            phone = "9410448040",
            email = "kataragarv388@gmail.com",
            createdAt = "2026-01-05",
            accountStatus = "ACTIVE"
        )
        val dupB = com.example.domain.model.Customer(
            id = 1L,
            customerKey = "CUST_uid123",
            fullName = "Garv Katara",
            phone = "+91 9410448040",
            email = "kataragarv388@gmail.com",
            address = "Hathras",
            createdAt = "2026-01-05",
            accountStatus = "ACTIVE"
        )
        val rows = com.example.ui.screens.admin.buildCustomerDirectoryRows(
            customers = listOf(dupA, dupB),
            bookings = emptyList()
        )
        assertEquals(1, rows.size)
        assertEquals("Hathras", rows.first().customer.address)

        // 2. Mehndi side filters (Full Hand, Half Hand, Bharma, Arabic + Price range + Sort)
        val repo = com.example.data.repository.ParlourRepository.getInstance()
        val mehndiServices = repo.services.value.filter { it.category.equals("Mehndi", ignoreCase = true) }
        assertTrue(mehndiServices.size >= 5)

        val fullHand = com.example.ui.screens.customer.filterMehndiServices(
            services = mehndiServices,
            style = com.example.ui.screens.customer.MehndiStyleFilter.FULL_HAND,
            price = com.example.ui.screens.customer.MehndiPriceFilter.ALL,
            sort = com.example.ui.screens.customer.MehndiPriceSort.FEATURED
        )
        assertTrue(fullHand.isNotEmpty())
        assertTrue(fullHand.all { it.name.contains("Full Hand", ignoreCase = true) || it.description.contains("full hand", ignoreCase = true) })

        val halfHand = com.example.ui.screens.customer.filterMehndiServices(
            services = mehndiServices,
            style = com.example.ui.screens.customer.MehndiStyleFilter.HALF_HAND,
            price = com.example.ui.screens.customer.MehndiPriceFilter.ALL,
            sort = com.example.ui.screens.customer.MehndiPriceSort.FEATURED
        )
        assertTrue(halfHand.isNotEmpty())

        val bharma = com.example.ui.screens.customer.filterMehndiServices(
            services = mehndiServices,
            style = com.example.ui.screens.customer.MehndiStyleFilter.BHARMA,
            price = com.example.ui.screens.customer.MehndiPriceFilter.ALL,
            sort = com.example.ui.screens.customer.MehndiPriceSort.FEATURED
        )
        assertTrue(bharma.isNotEmpty())

        val arabicUnder1000 = com.example.ui.screens.customer.filterMehndiServices(
            services = mehndiServices,
            style = com.example.ui.screens.customer.MehndiStyleFilter.ARABIC,
            price = com.example.ui.screens.customer.MehndiPriceFilter.UNDER_1000,
            sort = com.example.ui.screens.customer.MehndiPriceSort.LOW_TO_HIGH
        )
        assertTrue(arabicUnder1000.isNotEmpty())
        assertTrue(arabicUnder1000.all { it.price <= 1000.0 })

        val sortedHighToLow = com.example.ui.screens.customer.filterMehndiServices(
            services = mehndiServices,
            style = com.example.ui.screens.customer.MehndiStyleFilter.ALL,
            price = com.example.ui.screens.customer.MehndiPriceFilter.ALL,
            sort = com.example.ui.screens.customer.MehndiPriceSort.HIGH_TO_LOW
        )
        assertTrue(sortedHighToLow.first().price >= sortedHighToLow.last().price)
    }

    @Test
    fun testCompletedReviewNotificationWithPhotoMapsDirectionsAndGoogleBusinessIntegration() = kotlinx.coroutines.test.runTest {
        val repo = com.example.data.repository.ParlourRepository.getInstance()
        val memoryStore = com.example.data.persistence.InMemoryParlourStore()
        val storage = com.example.data.persistence.LocalParlourStorage(memoryStore)
        repo.attachStorage(storage)

        // 1. Completing a service sends a REVIEW_REQUEST notification to Customer & allows optional photo in review
        val service = repo.services.value.first { !repo.isMehndiService(it) }
        val staffId = repo.staffList.value.first().id
        val booking = repo.createMultiServiceBooking(
            customerId = repo.currentCustomer.value?.id ?: 1L,
            services = listOf(service),
            staffId = staffId,
            date = "2026-12-28",
            timeSlot = "01:00 PM",
            paymentMethod = com.example.domain.model.PaymentMethod.UPI,
            notes = ""
        ).getOrThrow()

        repo.updateBookingStatus(booking.id, com.example.domain.model.BookingStatus.COMPLETED)
        val customerNotifs = repo.getNotificationsForRole(com.example.domain.model.UserRole.CUSTOMER)
        assertTrue(customerNotifs.any { it.type == "REVIEW_REQUEST" && it.bookingId == booking.id })

        val revRes = repo.submitBookingReview(
            bookingId = booking.id,
            rating = 5,
            tags = listOf("Great Results"),
            comment = "Loved the bridal glow!",
            photoBase64 = "c2FtcGxlX3Jldmlld19waG90bw=="
        )
        assertTrue(revRes.isSuccess)
        val savedReview = revRes.getOrThrow()
        assertEquals("c2FtcGxlX3Jldmlld19waG90bw==", savedReview.photoBase64)
        assertEquals("App Review", savedReview.reviewSource)

        // 2. Fixed Parlour Google Maps Directions URL builder
        val dirUrl = com.example.notifications.ParlourNotificationHelper.buildParlourDirectionsUrl(
            parlourName = "Khushi Beauty Parlour",
            parlourAddress = "Main Market, Hathras, UP"
        )
        assertTrue(dirUrl.startsWith("https://www.google.com/maps/dir/?api=1&destination="))
        assertTrue(dirUrl.contains("Hathras"))

        // 3. Google Business Profile settings + synced Google review persistence
        val origSettings = repo.parlourSettings.value
        repo.updateGoogleBusinessIntegration(
            googleBusinessEmail = "kataragarv388@gmail.com",
            googleBusinessProfileUrl = "https://g.page/r/khushi-beauty-parlour",
            googleReviewUrl = "https://g.page/r/khushi-beauty-parlour/review",
            parlourAddress = "Main Market, Near Clock Tower, Hathras",
            parlourMapsUrl = "",
            enableGoogleReviewPrompt = true,
            isGoogleBusinessLinked = true,
            actorRole = "Admin"
        )
        assertEquals("kataragarv388@gmail.com", repo.parlourSettings.value.googleBusinessEmail)
        assertTrue(repo.parlourSettings.value.isGoogleBusinessLinked)
        assertEquals("Main Market, Near Clock Tower, Hathras", repo.parlourSettings.value.parlourAddress)

        val gbpRevRes = repo.addGoogleBusinessReview(
            customerName = "Neha Agrawal",
            serviceName = "Bridal Makeup",
            rating = 5,
            comment = "Best parlour in Hathras!",
            actorRole = "Admin"
        )
        assertTrue(gbpRevRes.isSuccess)
        val gbpRev = gbpRevRes.getOrThrow()
        assertEquals("Google Business", gbpRev.reviewSource)
        assertTrue(repo.reviews.value.any { it.id == gbpRev.id && it.reviewSource == "Google Business" })

        // 4. One-time notification permission popup preference persists cleanly
        assertFalse(repo.isNotificationPromptCompleted())
        repo.markNotificationPromptCompleted()
        assertTrue(repo.isNotificationPromptCompleted())
        assertTrue(storage.isNotificationPromptCompleted())

        // Restore original settings
        repo.updateGoogleBusinessIntegration(
            googleBusinessEmail = origSettings.googleBusinessEmail,
            googleBusinessProfileUrl = origSettings.googleBusinessProfileUrl,
            googleReviewUrl = origSettings.googleReviewUrl,
            parlourAddress = origSettings.parlourAddress,
            parlourMapsUrl = origSettings.parlourMapsUrl,
            enableGoogleReviewPrompt = origSettings.enableGoogleReviewPrompt,
            isGoogleBusinessLinked = origSettings.isGoogleBusinessLinked,
            actorRole = "Admin"
        )
    }

    @Test
    fun testDataPersistsAcrossProfileSwitchesLiveEmailAndDirectGoogleReviewFormat() = kotlinx.coroutines.test.runTest {
        val repo = com.example.data.repository.ParlourRepository.getInstance()
        val memoryStore = com.example.data.persistence.InMemoryParlourStore()
        val storage = com.example.data.persistence.LocalParlourStorage(memoryStore)
        repo.attachStorage(storage)

        // 1. Customer registers once with Name + Phone + Email -> email stays permanently connected
        val customer = repo.completeFirstTimeCustomerName(
            phone = "9876501234",
            fullName = "Ananya Verma",
            email = "ananya.verma@gmail.com"
        )
        assertEquals("ananya.verma@gmail.com", customer.email)
        assertTrue(!repo.cloudUserEmail.value.isNullOrBlank())

        // 2. Customer creates a booking
        val service = repo.services.value.first()
        val staff = repo.staffList.value.first()
        val bookingRes = repo.createMultiServiceBooking(
            customerId = customer.id,
            services = listOf(service),
            staffId = staff.id,
            date = "2026-12-20",
            timeSlot = "11:00 AM",
            paymentMethod = com.example.domain.model.PaymentMethod.UPI,
            notes = "Live persistence test"
        )
        assertTrue(bookingRes.isSuccess)
        val createdBooking = bookingRes.getOrThrow()

        // 3. Logout & switch across Staff -> Admin -> Super Admin -> Customer: booking & live email MUST survive!
        val emailBeforeLogout = repo.cloudUserEmail.value
        repo.logout()
        assertEquals(emailBeforeLogout, repo.cloudUserEmail.value)
        assertTrue(repo.bookings.value.any { it.id == createdBooking.id })
        assertTrue(storage.loadBookings()?.any { it.id == createdBooking.id } == true)

        // 4. Empty or partial cloud snapshot MUST NEVER wipe locally saved bookings or reviews!
        val mergedEmptyCloud = repo.mergeBookings(
            cloudBookings = emptyList(),
            localBookings = repo.bookings.value
        )
        assertTrue(mergedEmptyCloud.any { it.id == createdBooking.id })

        val sampleLocalReview = com.example.domain.model.BookingReview(
            id = 8888L,
            bookingId = createdBooking.id,
            bookingRef = createdBooking.bookingRef,
            customerName = "Ananya Verma",
            serviceName = service.name,
            staffName = staff.fullName,
            rating = 5,
            comment = "Amazing service!",
            photoBase64 = "cGhvdG8=",
            reviewSource = "App + Google Business"
        )
        val mergedReviews = repo.mergeReviews(
            cloudReviews = emptyList(),
            localReviews = listOf(sampleLocalReview)
        )
        assertEquals(1, mergedReviews.size)
        assertEquals("cGhvdG8=", mergedReviews.first().photoBase64)

        // 5. Direct Google Business review payload includes customer name, rating, service & comment
        val formatted = com.example.notifications.ParlourNotificationHelper.formatGoogleBusinessReviewText(
            customerName = "Ananya Verma",
            rating = 5,
            serviceName = "HD Bridal Makeup",
            tags = listOf("Great Results"),
            comment = "Loved the bridal glow!"
        )
        assertTrue(formatted.contains("Ananya Verma"))
        assertTrue(formatted.contains("5★"))
        assertTrue(formatted.contains("HD Bridal Makeup"))
        assertTrue(formatted.contains("Loved the bridal glow!"))
    }

    @Test
    fun testStaffTodayActiveCompletedReviewsHiddenPhoneAndWaxingServices() = kotlinx.coroutines.test.runTest {
        val repo = com.example.data.repository.ParlourRepository.getInstance()

        // 1. Waxing category is seeded for the circular home service medallion
        assertTrue(repo.services.value.any { it.category.equals("Waxing", ignoreCase = true) })

        // 2. Staff Today / Active / Completed / Reviews helpers
        val today = "2026-12-05"
        val tomorrow = "2026-12-06"
        val bTodayConfirmed = com.example.domain.model.Booking(
            id = 7001L,
            bookingRef = "KB-7001",
            customerId = 1L,
            customerName = "Riya Sharma",
            customerPhone = "9811111111",
            serviceId = 102L,
            serviceName = "Hair Cut & Style",
            serviceDurationMinutes = 45,
            staffId = 1L,
            staffName = "Khushi Sharma",
            date = today,
            timeSlot = "11:00 AM",
            status = com.example.domain.model.BookingStatus.CONFIRMED,
            paymentMethod = com.example.domain.model.PaymentMethod.UPI,
            paymentStatus = com.example.domain.model.PaymentStatus.PENDING,
            amount = 499.0
        )
        val bTomorrowPending = bTodayConfirmed.copy(
            id = 7002L,
            bookingRef = "KB-7002",
            customerName = "Neha Gupta",
            date = tomorrow,
            timeSlot = "02:00 PM",
            status = com.example.domain.model.BookingStatus.PENDING
        )
        val bTodayCompleted = bTodayConfirmed.copy(
            id = 7003L,
            bookingRef = "KB-7003",
            customerName = "Pooja Verma",
            date = today,
            timeSlot = "10:00 AM",
            status = com.example.domain.model.BookingStatus.COMPLETED
        )

        val staffBookings = listOf(bTomorrowPending, bTodayCompleted, bTodayConfirmed)

        val todayList = com.example.ui.screens.staff.filterStaffTodayBookings(staffBookings, today)
        assertEquals(listOf(7001L), todayList.map { it.id })

        val activeUpcomingList = com.example.ui.screens.staff.filterStaffActiveUpcomingBookings(staffBookings)
        assertEquals(listOf(7001L, 7002L), activeUpcomingList.map { it.id })

        val completedList = com.example.ui.screens.staff.filterStaffCompletedBookings(staffBookings)
        assertEquals(listOf(7003L), completedList.map { it.id })

        // 3. Customer phone number hidden once booking is COMPLETED or CANCELLED
        assertFalse(com.example.ui.screens.staff.shouldHideCustomerPhoneForStaff(com.example.domain.model.BookingStatus.PENDING))
        assertFalse(com.example.ui.screens.staff.shouldHideCustomerPhoneForStaff(com.example.domain.model.BookingStatus.CONFIRMED))
        assertFalse(com.example.ui.screens.staff.shouldHideCustomerPhoneForStaff(com.example.domain.model.BookingStatus.IN_PROGRESS))
        assertTrue(com.example.ui.screens.staff.shouldHideCustomerPhoneForStaff(com.example.domain.model.BookingStatus.COMPLETED))
        assertTrue(com.example.ui.screens.staff.shouldHideCustomerPhoneForStaff(com.example.domain.model.BookingStatus.CANCELLED))

        // 4. Staff Reviews tab filters reviews for this staff member by staffName or bookingId
        val reviewForKhushi = com.example.domain.model.BookingReview(
            id = 9101L,
            bookingId = 7003L,
            bookingRef = "KB-7003",
            customerName = "Pooja Verma",
            serviceName = "Hair Cut & Style",
            staffName = "Khushi Sharma",
            rating = 5,
            comment = "Super neat work!"
        )
        val reviewForOtherStaff = reviewForKhushi.copy(
            id = 9102L,
            bookingId = 9999L,
            staffName = "Another Artist"
        )
        val khushiReviews = com.example.ui.screens.staff.filterStaffReviews(
            allReviews = listOf(reviewForOtherStaff, reviewForKhushi),
            staffBookings = staffBookings,
            staffFullName = "Khushi Sharma"
        )
        assertEquals(listOf(9101L), khushiReviews.map { it.id })
    }

    @Test
    fun testAdminAndSuperAdminDailyDeskTabsAndNextDayCompletedRollover() = kotlinx.coroutines.test.runTest {
        val today = "2026-12-05"
        val yesterday = "2026-12-04"
        val tomorrow = "2026-12-06"

        // 1. "All" tab is removed; exact 4 tabs exist for Admin & Super Admin
        assertEquals(
            listOf("Today", "Today Completed", "Pending", "Completed"),
            com.example.ui.screens.salon.ADMIN_DESK_BOOKING_FILTERS
        )
        assertFalse(com.example.ui.screens.salon.ADMIN_DESK_BOOKING_FILTERS.contains("All"))

        val bTodayPending = com.example.domain.model.Booking(
            id = 8101L,
            bookingRef = "KB-8101",
            customerId = 1L,
            customerName = "Ritu",
            customerPhone = "9811111111",
            serviceId = 102L,
            serviceName = "Facial",
            serviceDurationMinutes = 45,
            staffId = 1L,
            staffName = "Khushi",
            date = today,
            timeSlot = "11:00 AM",
            status = com.example.domain.model.BookingStatus.CONFIRMED,
            paymentMethod = com.example.domain.model.PaymentMethod.UPI,
            paymentStatus = com.example.domain.model.PaymentStatus.PENDING,
            amount = 999.0
        )
        val bTomorrowPending = bTodayPending.copy(
            id = 8102L,
            bookingRef = "KB-8102",
            date = tomorrow,
            status = com.example.domain.model.BookingStatus.PENDING
        )
        val bCompletedToday = bTodayPending.copy(
            id = 8103L,
            bookingRef = "KB-8103",
            date = today,
            status = com.example.domain.model.BookingStatus.COMPLETED,
            completedDate = today
        )
        val bCompletedYesterday = bTodayPending.copy(
            id = 8104L,
            bookingRef = "KB-8104",
            date = yesterday,
            status = com.example.domain.model.BookingStatus.COMPLETED,
            completedDate = yesterday
        )

        val allBookings = listOf(bTodayPending, bTomorrowPending, bCompletedToday, bCompletedYesterday)

        // 2. Today -> today's active bookings only
        assertEquals(
            listOf(8101L),
            com.example.ui.screens.salon.filterAdminDeskBookings(allBookings, "Today", today).map { it.id }
        )

        // 3. Today Completed -> today's completed bookings only
        assertEquals(
            listOf(8103L),
            com.example.ui.screens.salon.filterAdminDeskBookings(allBookings, "Today Completed", today).map { it.id }
        )

        // 4. Pending -> all pending/confirmed/in-progress bookings
        assertEquals(
            listOf(8101L, 8102L),
            com.example.ui.screens.salon.filterAdminDeskBookings(allBookings, "Pending", today).map { it.id }
        )

        // 5. Completed -> all completed bookings EXCEPT today's completed bookings
        assertEquals(
            listOf(8104L),
            com.example.ui.screens.salon.filterAdminDeskBookings(allBookings, "Completed", today).map { it.id }
        )

        // 6. Next day (tomorrow): yesterday's "Today Completed" (8103) automatically moves into "Completed"!
        assertEquals(
            emptyList<Long>(),
            com.example.ui.screens.salon.filterAdminDeskBookings(allBookings, "Today Completed", tomorrow).map { it.id }
        )
        assertEquals(
            listOf(8103L, 8104L),
            com.example.ui.screens.salon.filterAdminDeskBookings(allBookings, "Completed", tomorrow).map { it.id }
        )
    }

    @Test
    fun testUniqueEntityIdsAdminEmailsAndBrandSettings() {
        val customer = com.example.domain.model.Customer(
            id = 7L,
            fullName = "Ananya Verma",
            email = "ananya@test.com",
            phone = "9876543210",
            accountStatus = "ACTIVE",
            createdAt = "2026-12-19"
        )
        val staff = com.example.domain.model.StaffMember(
            id = 12L,
            fullName = "Kavita Sharma",
            phone = "9123456780",
            email = "kavita@test.com",
            specialization = "Bridal Makeup",
            experienceYears = 6,
            isApproved = true
        )
        val defaults = com.example.domain.model.ParlourSettings()
        assertEquals("CUST-0007", customer.displayUniqueId())
        assertEquals("STAFF-0012", staff.displayUniqueId())
        assertEquals("ADM-0001", defaults.adminKey)
        assertEquals("SADM-0001", defaults.superAdminKey)
        assertTrue(defaults.adminEmails.contains("kataragarv388@gmail.com"))
        assertTrue(defaults.adminEmails.contains("seemakatarasbd@gmail.com"))
        assertEquals("kataragarv388@gmail.com", defaults.googleBusinessEmail)

        val repo = com.example.data.repository.ParlourRepository.getInstance()
        val orig = repo.parlourSettings.value
        val brandRes = repo.updateBrandSettings(
            parlourName = "Khushi Beauty Parlour Studio",
            businessHours = "9:30 AM - 8:30 PM",
            instagramUrl = "https://instagram.com/khushibeautyparlour",
            parlourUpiId = "khushibeauty@ybl",
            actorRole = "Admin"
        )
        assertTrue(brandRes.isSuccess)
        assertEquals("Khushi Beauty Parlour Studio", repo.parlourSettings.value.parlourName)
        assertEquals("9:30 AM - 8:30 PM", repo.parlourSettings.value.businessHours)
        assertEquals("https://instagram.com/khushibeautyparlour", repo.parlourSettings.value.instagramUrl)
        assertEquals("khushibeauty@ybl", repo.parlourSettings.value.parlourUpiId)
        assertTrue(repo.parlourSettings.value.adminEmails.contains("seemakatarasbd@gmail.com"))

        // Restore original settings
        repo.updateBrandSettings(
            parlourName = orig.parlourName,
            businessHours = orig.businessHours,
            instagramUrl = orig.instagramUrl,
            parlourUpiId = orig.parlourUpiId,
            actorRole = "Admin"
        )
    }

    @Test
    fun testTodayPastSlotsHiddenAndPresentSlotOnlyIfAvailable() = kotlinx.coroutines.runBlocking {
        val repo = com.example.data.repository.ParlourRepository.getInstance()
        val nowCal = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.DECEMBER, 19, 12, 8, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val todayKey = "2026-12-19"
        val tomorrowKey = "2026-12-20"

        // 1. When 12:08 PM and 12:00 PM is free -> 12:00 PM IS included, nothing before 12:00 PM is included
        val freeTodaySlots = repo.getAvailableSlotsForDate(
            dateStr = todayKey,
            staffId = null,
            serviceDurationMinutes = 30,
            nowCalendar = nowCal
        )
        assertTrue(freeTodaySlots.isNotEmpty())
        assertTrue(freeTodaySlots.all { it.startTimeMinutes >= 720 }) // 12:00 PM == 720
        assertFalse(freeTodaySlots.any { it.timeText == "11:45 AM" })
        assertTrue(freeTodaySlots.any { it.timeText == "12:00 PM" && it.isAvailable })
        assertTrue(freeTodaySlots.any { it.timeText == "12:15 PM" })

        // 2. After parlour closes (08:30 PM) -> ZERO slots left for today, tomorrow starts at 10:00 AM
        val lateCal = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.DECEMBER, 19, 20, 30, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val lateTodaySlots = repo.getAvailableSlotsForDate(
            dateStr = todayKey,
            staffId = null,
            serviceDurationMinutes = 30,
            nowCalendar = lateCal
        )
        assertTrue(lateTodaySlots.isEmpty())

        val tomorrowSlots = repo.getAvailableSlotsForDate(
            dateStr = tomorrowKey,
            staffId = null,
            serviceDurationMinutes = 30,
            nowCalendar = lateCal
        )
        assertEquals("10:00 AM", tomorrowSlots.first().timeText)

        // 3. When present slot (12:00 PM) is booked/busy -> 12:00 PM MUST be hidden from today's list
        val busySlotStaffId = repo.staffList.value.firstOrNull()?.id ?: 1L
        val testService = (repo.services.value.firstOrNull { !it.category.equals("Mehndi", ignoreCase = true) }
            ?: repo.services.value.first()).copy(durationMinutes = 30)
        val bookedRes = repo.createMultiServiceBooking(
            customerId = 1L,
            services = listOf(testService),
            staffId = busySlotStaffId,
            date = todayKey,
            timeSlot = "12:00 PM",
            notes = "slot test",
            paymentMethod = com.example.domain.model.PaymentMethod.CASH
        )
        assertTrue(bookedRes.isSuccess)
        val afterBookingTodaySlots = repo.getAvailableSlotsForDate(
            dateStr = todayKey,
            staffId = busySlotStaffId,
            serviceDurationMinutes = 30,
            nowCalendar = nowCal
        )
        assertFalse(afterBookingTodaySlots.any { it.timeText == "12:00 PM" })
        assertTrue(afterBookingTodaySlots.any { it.timeText == "12:30 PM" })
    }

    @Test
    fun testOptionalServiceImageUrlPersistence() {
        val repo = com.example.data.repository.ParlourRepository.getInstance()
        val staffId = repo.staffList.value.firstOrNull()?.id ?: 1L
        val sampleImg = "data:image/jpeg;base64,/9j/4AAQSkZJRgABAQAAAQABAAD"

        val withImage = repo.addServiceForStaff(
            staffId = staffId,
            name = "Test Royal Mehndi",
            category = "Mehndi",
            price = 1499.0,
            durationMinutes = 60,
            description = "Custom photo mehndi service",
            actorRole = "Admin",
            imageUrl = sampleImg
        )
        org.junit.Assert.assertNotNull(withImage)
        assertEquals(sampleImg, repo.services.value.first { it.id == withImage!!.id }.imageUrl)

        val withoutImage = repo.addServiceForStaff(
            staffId = staffId,
            name = "Test Simple Facial",
            category = "Facial",
            price = 799.0,
            durationMinutes = 45,
            description = "Optional image omitted",
            actorRole = "Admin"
        )
        org.junit.Assert.assertNotNull(withoutImage)
        assertEquals("", repo.services.value.first { it.id == withoutImage!!.id }.imageUrl)

        // Clean up test services
        repo.deleteService(withImage!!.id)
        repo.deleteService(withoutImage!!.id)
    }
}

private fun OfferCoupon.discountPercentageOrDefault(): Int = discountPercent
