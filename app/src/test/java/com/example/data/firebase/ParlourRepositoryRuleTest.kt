package com.example.data.firebase

import com.example.base.FirestoreEmulatorTestBase
import com.example.domain.model.AuditLogEntry
import com.example.domain.model.Booking
import com.example.domain.model.BookingStatus
import com.example.domain.model.FulfillmentMethod
import com.example.domain.model.OrderStatus
import com.example.domain.model.PaymentMethod
import com.example.domain.model.PaymentStatus
import com.example.domain.model.ServiceItem
import com.example.domain.model.ShopOrder
import com.example.domain.model.ShopProduct
import com.example.domain.model.StaffRegistrationRequest
import com.example.domain.model.StaffRequestStatus
import com.example.domain.model.StaffUserAccount
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.util.UUID

class ParlourRepositoryRuleTest : FirestoreEmulatorTestBase() {

    private fun makeBooking(numericId: Long, ref: String = "KB-${numericId % 9000 + 1000}"): Booking {
        return Booking(
            id = numericId,
            bookingRef = ref,
            customerId = 1L,
            customerName = "Priya Sharma",
            customerPhone = "+91 98112 33445",
            serviceId = 102L,
            serviceName = "Hydra Facial Glow",
            serviceDurationMinutes = 60,
            staffId = 1L,
            staffName = "Sneha Sharma",
            date = "2026-11-20",
            timeSlot = "02:00 PM",
            status = BookingStatus.CONFIRMED,
            amount = 999.0,
            paymentMethod = PaymentMethod.UPI,
            paymentStatus = PaymentStatus.PAID,
            notes = "Promo GLOW10 applied",
            createdAt = "Today, 02:00 PM",
            salonId = 1L,
            salonName = "Khushi Beauty Parlour"
        )
    }

    private fun makeAudit(numericId: Long, action: String, title: String): AuditLogEntry {
        return AuditLogEntry(
            id = numericId,
            timestamp = "Today, 02:00 PM",
            actionType = action,
            actorRole = "Priya Sharma",
            title = title,
            details = "Rule integration test event $numericId"
        )
    }

    private fun makeService(numericId: Long, name: String): ServiceItem {
        return ServiceItem(
            id = numericId,
            name = name,
            category = "Facial",
            description = "Signature facial treatment",
            durationMinutes = 45,
            price = 1299.0,
            originalPrice = 1599.0,
            rating = 4.9f,
            reviewsCount = 42,
            eligibleStaffIds = listOf(1L, 2L),
            isPopular = true,
            isTrending = false,
            inclusions = listOf("Cleanser", "Serum"),
            salonId = 1L
        )
    }

    @Test
    fun createBookingAndLogAudit_authenticatedCustomer_persistsBothAndEmitsRealtimeUpdates() = runBlocking {
        signInTestUser(ALICE_EMAIL)
        val dataSource = FirestoreParlourDataSource(firestore, auth)
        val uniqueId = System.currentTimeMillis() + (1..999).random()
        val booking = makeBooking(uniqueId)
        val audit = makeAudit(uniqueId + 1, "BOOKING_CREATED", "Booking Created (#${booking.bookingRef})")

        val createResult = withTimeout(DEFAULT_TIMEOUT_MS) {
            dataSource.createBookingAndLogAudit(booking, audit)
        }
        assertTrue("Expected booking + audit batch write to succeed", createResult.isSuccess)

        val observedBookings = withTimeout(FLOW_TIMEOUT_MS) {
            dataSource.observeBookings().first { list -> list.any { it.id == uniqueId } }
        }
        assertTrue(observedBookings.any { it.bookingRef == booking.bookingRef && it.status == BookingStatus.CONFIRMED })

        val observedLogs = withTimeout(FLOW_TIMEOUT_MS) {
            dataSource.observeAuditLogs().first { list -> list.any { it.id == uniqueId + 1 } }
        }
        assertTrue(observedLogs.any { it.actionType == "BOOKING_CREATED" })
    }

    @Test
    fun rescheduleAndCancelBooking_owner_updatesLiveStatusAndSlot() = runBlocking {
        signInTestUser(ALICE_EMAIL)
        val dataSource = FirestoreParlourDataSource(firestore, auth)
        val uniqueId = System.currentTimeMillis() + (1000..1999).random()
        val booking = makeBooking(uniqueId)
        val auditCreate = makeAudit(uniqueId + 1, "BOOKING_CREATED", "Booking Created (#${booking.bookingRef})")
        withTimeout(DEFAULT_TIMEOUT_MS) {
            dataSource.createBookingAndLogAudit(booking, auditCreate).getOrThrow()
        }

        val auditReschedule = makeAudit(uniqueId + 2, "BOOKING_RESCHEDULED", "Rescheduled #${booking.bookingRef}")
        val resReschedule = withTimeout(DEFAULT_TIMEOUT_MS) {
            dataSource.rescheduleBooking(uniqueId, "2026-11-28", "04:00 PM", auditReschedule)
        }
        assertTrue(resReschedule.isSuccess)

        val afterReschedule = withTimeout(FLOW_TIMEOUT_MS) {
            dataSource.observeBookings().first { list ->
                list.any { it.id == uniqueId && it.date == "2026-11-28" && it.timeSlot == "04:00 PM" }
            }
        }
        assertTrue(afterReschedule.any { it.id == uniqueId && it.status == BookingStatus.CONFIRMED })

        val auditCancel = makeAudit(uniqueId + 3, "BOOKING_CANCELLED", "Cancelled #${booking.bookingRef}")
        val resCancel = withTimeout(DEFAULT_TIMEOUT_MS) {
            dataSource.updateBookingStatus(uniqueId, BookingStatus.CANCELLED, auditCancel)
        }
        assertTrue(resCancel.isSuccess)

        val afterCancel = withTimeout(FLOW_TIMEOUT_MS) {
            dataSource.observeBookings().first { list ->
                list.any { it.id == uniqueId && it.status == BookingStatus.CANCELLED }
            }
        }
        assertTrue(afterCancel.any { it.id == uniqueId && it.status == BookingStatus.CANCELLED })
    }

    @Test
    fun adminOperations_verifiedBootstrappedAdmin_managesServicesBookingsAndStaffAssignment() = runBlocking {
        // Customer creates a booking first
        signInTestUser(ALICE_EMAIL)
        val customerDs = FirestoreParlourDataSource(firestore, auth)
        val uniqueId = System.currentTimeMillis() + (2000..2999).random()
        val booking = makeBooking(uniqueId)
        withTimeout(DEFAULT_TIMEOUT_MS) {
            customerDs.createBookingAndLogAudit(
                booking,
                makeAudit(uniqueId + 1, "BOOKING_CREATED", "Created #${booking.bookingRef}")
            ).getOrThrow()
        }

        // Verified bootstrapped admin signs in and sees all bookings, assigns staff, updates status & manages services
        signInTestUser(ADMIN_EMAIL, verifyEmail = true)
        val adminDs = FirestoreParlourDataSource(firestore, auth)

        val adminSeenBookings = withTimeout(FLOW_TIMEOUT_MS) {
            adminDs.observeBookings().first { list -> list.any { it.id == uniqueId } }
        }
        assertTrue(adminSeenBookings.any { it.id == uniqueId })

        val assignResult = withTimeout(DEFAULT_TIMEOUT_MS) {
            adminDs.assignStaffToBooking(
                bookingId = uniqueId,
                staffId = 2L,
                staffName = "Anjali Singh",
                staffUid = "",
                auditLog = makeAudit(uniqueId + 2, "STAFF_ASSIGNED", "Assigned Anjali Singh")
            )
        }
        assertTrue(assignResult.isSuccess)

        val completeResult = withTimeout(DEFAULT_TIMEOUT_MS) {
            adminDs.updateBookingStatus(
                bookingId = uniqueId,
                newStatus = BookingStatus.COMPLETED,
                auditLog = makeAudit(uniqueId + 3, "BOOKING_COMPLETED", "Completed #${booking.bookingRef}")
            )
        }
        assertTrue(completeResult.isSuccess)

        val serviceId = 8000L + (System.currentTimeMillis() % 10000L)
        val service = makeService(serviceId, "Royal Rose Gold Facial")
        assertTrue(
            withTimeout(DEFAULT_TIMEOUT_MS) {
                adminDs.addService(service, makeAudit(uniqueId + 4, "SERVICE_ADDED", "Added service")).isSuccess
            }
        )
        assertTrue(
            withTimeout(DEFAULT_TIMEOUT_MS) {
                adminDs.updateServicePrice(
                    serviceId = serviceId,
                    newPrice = 1499.0,
                    newOriginalPrice = 1599.0,
                    auditLog = makeAudit(uniqueId + 5, "PRICE_EDITED", "Updated service price")
                ).isSuccess
            }
        )
        val updatedServices = withTimeout(FLOW_TIMEOUT_MS) {
            adminDs.observeServices().first { list -> list.any { it.id == serviceId && it.price == 1499.0 } }
        }
        assertTrue(updatedServices.any { it.id == serviceId && it.price == 1499.0 })

        assertTrue(
            withTimeout(DEFAULT_TIMEOUT_MS) {
                adminDs.deleteService(serviceId, makeAudit(uniqueId + 6, "SERVICE_DELETED", "Deleted test service")).isSuccess
            }
        )
    }

    @Test
    fun getBookingByDocId_crossUserAccess_failsWithPermissionDenied() = runBlocking {
        val aliceUid = signInTestUser(ALICE_EMAIL)
        val uniqueDocId = "booking_cross_${UUID.randomUUID().toString().replace("-", "").take(10)}"
        val bookingNumericId = System.currentTimeMillis() + (3000..3999).random()

        withTimeout(DEFAULT_TIMEOUT_MS) {
            firestore.collection(FirestoreParlourDataSource.COLLECTION_BOOKINGS)
                .document(uniqueDocId)
                .set(
                    mapOf(
                        "userId" to aliceUid,
                        "numericId" to bookingNumericId,
                        "bookingRef" to "KB-7777",
                        "customerId" to 1L,
                        "customerName" to "Alice",
                        "customerPhone" to "+91 98112 33445",
                        "serviceId" to 102L,
                        "serviceName" to "Hair Spa",
                        "serviceDurationMinutes" to 45,
                        "staffId" to 1L,
                        "staffName" to "Sneha Sharma",
                        "staffUid" to "",
                        "date" to "2026-11-22",
                        "timeSlot" to "12:00 PM",
                        "status" to "CONFIRMED",
                        "amount" to 999.0,
                        "paymentMethod" to "UPI",
                        "paymentStatus" to "PAID",
                        "notes" to "",
                        "createdAtLabel" to "Today",
                        "salonId" to 1L,
                        "salonName" to "Khushi Beauty Parlour",
                        "createdAt" to com.google.firebase.firestore.FieldValue.serverTimestamp(),
                        "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                    )
                )
                .await()
        }

        // Different customer Bob tries to read Alice's booking doc
        signInTestUser(BOB_EMAIL)
        val bobDs = FirestoreParlourDataSource(firestore, auth)
        val result = withTimeout(DEFAULT_TIMEOUT_MS) {
            bobDs.getBookingByDocId(uniqueDocId)
        }
        assertTrue("Expected cross-user booking read to fail", result.isFailure)
        val fsError = result.exceptionOrNull()?.unwrapFirestoreException()
        assertNotNull(fsError)
        assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, fsError!!.code)
    }

    @Test
    fun customerCannotMutateServicesCatalog_failsWithPermissionDenied() = runBlocking {
        signInTestUser(BOB_EMAIL)
        val customerDs = FirestoreParlourDataSource(firestore, auth)
        val serviceId = 9500L + (System.currentTimeMillis() % 1000L)
        val result = withTimeout(DEFAULT_TIMEOUT_MS) {
            customerDs.addService(
                makeService(serviceId, "Unauthorized Service"),
                makeAudit(serviceId, "SERVICE_ADDED", "Unauthorized add")
            )
        }
        assertTrue("Expected non-admin addService to be rejected", result.isFailure)
        val fsError = result.exceptionOrNull()?.unwrapFirestoreException()
        assertNotNull(fsError)
        assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, fsError!!.code)
    }

    @Test
    fun observeProtectedCollections_unauthenticatedUser_failsWithPermissionDenied() = runBlocking {
        auth.signOut()
        try {
            withTimeout(FLOW_TIMEOUT_MS) {
                firestore.collection(FirestoreParlourDataSource.COLLECTION_BOOKINGS)
                    .get()
                    .await()
            }
            fail("Expected unauthenticated bookings query to fail with PERMISSION_DENIED")
        } catch (ex: Throwable) {
            val fsError = ex.unwrapFirestoreException()
            assertNotNull("Expected FirebaseFirestoreException, got $ex", fsError)
            assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, fsError!!.code)
        }

        // Unauthenticated customer can query active public services catalog
        val publicServicesSnap = withTimeout(FLOW_TIMEOUT_MS) {
            firestore.collection(FirestoreParlourDataSource.COLLECTION_SERVICES)
                .whereEqualTo("isActive", true)
                .get()
                .await()
        }
        assertNotNull(publicServicesSnap)

        // Unauthenticated user cannot write or mutate services catalog
        try {
            withTimeout(FLOW_TIMEOUT_MS) {
                firestore.collection(FirestoreParlourDataSource.COLLECTION_SERVICES)
                    .document("service_unauth_write")
                    .set(mapOf("name" to "Tampered", "isActive" to true))
                    .await()
            }
            fail("Expected unauthenticated services write to fail with PERMISSION_DENIED")
        } catch (ex: Throwable) {
            val fsError = ex.unwrapFirestoreException()
            assertNotNull("Expected FirebaseFirestoreException, got $ex", fsError)
            assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, fsError!!.code)
        }
    }

    @Test
    fun shopProductsAndOrdersAndStaffOtpFlow_rulesEnforcedProperly() = runBlocking {
        // 1. Admin seeds & adds a shop product
        signInTestUser(ADMIN_EMAIL, verifyEmail = true)
        val adminDs = FirestoreParlourDataSource(firestore, auth)
        val uniqueBase = System.currentTimeMillis() + (4000..4999).random()
        val product = ShopProduct(
            id = uniqueBase,
            name = "Lotus Herbal Radiant Serum",
            category = "Skincare",
            description = "Brightening botanical glow serum",
            sizeLabel = "30 ml",
            price = 649.0,
            originalPrice = 799.0,
            inStock = true,
            isBestseller = true,
            imageUrl = "",
            imageRes = 0
        )
        val addProdRes = withTimeout(DEFAULT_TIMEOUT_MS) {
            adminDs.addProduct(product, makeAudit(uniqueBase + 1, "PRODUCT_ADDED", "Added serum"))
        }
        assertTrue("Expected admin addProduct to succeed", addProdRes.isSuccess)

        // 2. Customer reads public products & places an order
        auth.signOut()
        val publicProductsSnap = withTimeout(FLOW_TIMEOUT_MS) {
            firestore.collection(FirestoreParlourDataSource.COLLECTION_PRODUCTS)
                .whereEqualTo("isActive", true)
                .get()
                .await()
        }
        assertTrue(publicProductsSnap.documents.isNotEmpty())

        signInTestUser(ALICE_EMAIL)
        val customerDs = FirestoreParlourDataSource(firestore, auth)
        val order = ShopOrder(
            id = uniqueBase + 2,
            orderRef = "KSO-${(uniqueBase % 9000) + 1000}",
            customerId = 1L,
            customerName = "Alice",
            customerPhone = "9811233445",
            itemsSummary = "${product.name} x1",
            itemCount = 1,
            totalAmount = product.price,
            fulfillmentMethod = FulfillmentMethod.PICKUP,
            deliveryAddress = "Pick Up at Khushi Beauty Parlour",
            paymentMethod = "CASH",
            paymentStatus = PaymentStatus.PENDING,
            status = OrderStatus.PLACED,
            createdAt = "Today"
        )
        val orderRes = withTimeout(DEFAULT_TIMEOUT_MS) {
            customerDs.createOrderAndLogAudit(order, makeAudit(uniqueBase + 3, "SHOP_ORDER_PLACED", "Order placed"))
        }
        assertTrue("Expected customer createOrderAndLogAudit to succeed", orderRes.isSuccess)

        // 3. Staff registration request + 6-digit Admin OTP verification
        val staffPhone = "9876543219"
        val req = StaffRegistrationRequest(
            id = uniqueBase + 4,
            fullName = "Neha Stylist",
            phone = staffPhone,
            passwordHash = "a1b2c3d4e5f6a1b2c3d4e5f6a1b2c3d4e5f6a1b2c3d4e5f6a1b2c3d4e5f61234",
            adminOtp = "482910",
            status = StaffRequestStatus.PENDING,
            createdAt = "Today"
        )
        val reqRes = withTimeout(DEFAULT_TIMEOUT_MS) {
            customerDs.createStaffRequest(req, makeAudit(uniqueBase + 5, "STAFF_REQUEST_CREATED", "Staff signup"))
        }
        assertTrue("Expected createStaffRequest to succeed", reqRes.isSuccess)

        val staffUser = StaffUserAccount(
            id = uniqueBase + 6,
            fullName = req.fullName,
            phone = staffPhone,
            passwordHash = req.passwordHash,
            verified = true,
            createdAt = "Today"
        )
        val verifyRes = withTimeout(DEFAULT_TIMEOUT_MS) {
            customerDs.verifyStaffRequestAndCreateStaffUser(
                requestId = req.id,
                staffUser = staffUser,
                auditLog = makeAudit(uniqueBase + 7, "STAFF_VERIFIED", "Verified staff")
            )
        }
        assertTrue("Expected verifyStaffRequestAndCreateStaffUser to succeed", verifyRes.isSuccess)
    }

    private companion object {
        const val ALICE_EMAIL = "alice_parlour@test.com"
        const val BOB_EMAIL = "bob_parlour@test.com"
        const val ADMIN_EMAIL = "kataragarv899@gmail.com"
        const val DEFAULT_TIMEOUT_MS = 5000L
        const val FLOW_TIMEOUT_MS = 3000L
    }
}
