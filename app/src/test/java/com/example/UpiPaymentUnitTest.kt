package com.example

import com.example.data.repository.ParlourRepository
import com.example.domain.model.BookingStatus
import com.example.domain.model.PaymentMethod
import com.example.domain.model.PaymentStatus
import com.example.domain.model.parseBookingNotesMetadata
import com.example.payments.UPI_PAYMENT_WINDOW_MILLIS
import com.example.payments.UpiIntentOutcome
import com.example.payments.UpiPaymentHelper
import com.example.payments.UpiSessionStatus
import com.example.ui.viewmodel.ParlourViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class UpiPaymentUnitTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun vpaAndUtrValidation_acceptsValidAndRejectsInvalidInputs() {
        assertTrue(UpiPaymentHelper.isValidUpiId("priya.sharma@okhdfcbank"))
        assertTrue(UpiPaymentHelper.isValidUpiId("9876543210@ybl"))
        assertFalse(UpiPaymentHelper.isValidUpiId("invalid-upi"))
        assertFalse(UpiPaymentHelper.isValidUpiId("user@bank&am=1"))
        assertFalse(UpiPaymentHelper.isValidUpiId("a@b"))

        assertTrue(UpiPaymentHelper.isValidUtrReference("412345678901"))
        assertTrue(UpiPaymentHelper.isValidUtrReference("UPI202612061234"))
        assertFalse(UpiPaymentHelper.isValidUtrReference("12345"))
        assertFalse(UpiPaymentHelper.isValidUtrReference("4123 4567 8901"))
    }

    @Test
    fun buildUpiPaymentUri_encodesParametersSafely() {
        val uri = UpiPaymentHelper.buildUpiPaymentUri(
            payeeUpiId = "khushiparlour@okaxis",
            payeeName = "Khushi Beauty & Spa",
            transactionRef = "KBP12345678",
            transactionNote = "Bridal Makeup & Hair",
            amount = 1499.0
        )
        assertTrue(uri.startsWith("upi://pay?"))
        assertTrue(uri.contains("pa=khushiparlour%40okaxis"))
        assertTrue(uri.contains("am=1499.00"))
        assertTrue(uri.contains("cu=INR"))
        assertTrue(uri.contains("tr=KBP12345678"))
        assertFalse(uri.contains("Khushi Beauty & Spa")) // '&' must be percent-encoded
    }

    @Test
    fun parseUpiIntentResult_handlesAllStandardStatuses() {
        val success = UpiPaymentHelper.parseUpiIntentResult(
            "txnId=UPI9988776655&responseCode=00&Status=SUCCESS&ApprovalRefNo=412345678901"
        )
        assertTrue(success is UpiIntentOutcome.Success)
        assertEquals("412345678901", (success as UpiIntentOutcome.Success).approvalRef)

        val failed = UpiPaymentHelper.parseUpiIntentResult("Status=FAILURE&responseCode=ZM")
        assertTrue(failed is UpiIntentOutcome.Failed)

        val submitted = UpiPaymentHelper.parseUpiIntentResult("Status=SUBMITTED&txnId=TXN1234567890")
        assertTrue(submitted is UpiIntentOutcome.Submitted)

        val cancelled = UpiPaymentHelper.parseUpiIntentResult(null)
        assertTrue(cancelled is UpiIntentOutcome.Cancelled)
    }

    @Test
    fun formatCountdown_formatsTenMinuteWindowAccurately() {
        assertEquals("10:00", UpiPaymentHelper.formatCountdown(UPI_PAYMENT_WINDOW_MILLIS))
        assertEquals("09:59", UpiPaymentHelper.formatCountdown(UPI_PAYMENT_WINDOW_MILLIS - 1000L))
        assertEquals("00:00", UpiPaymentHelper.formatCountdown(0L))
    }

    @Test
    fun upiPaymentSession_expiresAfterTenMinutesAndRecordsFailedPayment() = runTest {
        val repo = ParlourRepository.getInstance()
        val vm = ParlourViewModel(repo)
        val firstService = repo.services.value.first { !repo.isMehndiService(it) }
        vm.ensureServiceSelected(firstService)
        vm.setSelectedSlot("11:00 AM")
        vm.setSelectedPaymentMethod(PaymentMethod.UPI)

        val startTime = 1_700_000_000_000L
        assertTrue(vm.startUpiPaymentSession(nowMillis = startTime))

        val session = vm.upiPaymentSession.value
        assertNotNull(session)
        assertEquals(UpiSessionStatus.AWAITING_PAYMENT, session!!.status)
        assertEquals(startTime + UPI_PAYMENT_WINDOW_MILLIS, session.expiresAtMillis)

        // Still active at 9m 59s
        assertFalse(vm.checkAndExpireUpiSessionIfTimedOut(nowMillis = startTime + UPI_PAYMENT_WINDOW_MILLIS - 1000L))

        // At exact 10m -> automatically fails payment
        val bookingsBefore = repo.bookings.value.size
        assertTrue(vm.checkAndExpireUpiSessionIfTimedOut(nowMillis = startTime + UPI_PAYMENT_WINDOW_MILLIS))
        assertEquals(UpiSessionStatus.FAILED_EXPIRED, vm.upiPaymentSession.value?.status)
        assertEquals(bookingsBefore, repo.bookings.value.size)
        assertTrue(repo.payments.value.any { it.paymentStatus == PaymentStatus.FAILED && it.transactionId == session.sessionId })

        // Attempting to confirm UTR after 10 min must be rejected
        vm.confirmUpiPaymentWithUtr("412345678901", "customer@okaxis", nowMillis = startTime + UPI_PAYMENT_WINDOW_MILLIS + 5000L)
        advanceUntilIdle()
        assertEquals(UpiSessionStatus.FAILED_EXPIRED, vm.upiPaymentSession.value?.status)
        assertEquals(bookingsBefore, repo.bookings.value.size)
    }

    @Test
    fun upiPaymentSession_confirmsBookingImmediatelyOnSuccessWithinTenMinutes() = runTest {
        val repo = ParlourRepository.getInstance()
        val vm = ParlourViewModel(repo)
        val firstService = repo.services.value.first { !repo.isMehndiService(it) }
        vm.ensureServiceSelected(firstService)
        vm.setSelectedSlot("03:00 PM")
        vm.setSelectedPaymentMethod(PaymentMethod.UPI)

        val startTime = 1_700_000_000_000L
        assertTrue(vm.startUpiPaymentSession(nowMillis = startTime))
        vm.updateUpiCustomerVpa("ananya@okhdfcbank")

        // Paid 2 minutes after starting session
        vm.handleUpiIntentResult(
            rawResponse = "txnId=UPI7766554433&responseCode=00&Status=SUCCESS&ApprovalRefNo=499887766554",
            nowMillis = startTime + 120_000L
        )
        advanceUntilIdle()

        val finalSession = vm.upiPaymentSession.value
        assertNotNull(finalSession)
        assertEquals(UpiSessionStatus.PAID_CONFIRMED, finalSession!!.status)
        val confirmed = finalSession.confirmedBooking
        assertNotNull(confirmed)
        assertEquals(BookingStatus.CONFIRMED, confirmed!!.status)
        assertEquals(PaymentMethod.UPI, confirmed.paymentMethod)
        assertEquals(PaymentStatus.PAID, confirmed.paymentStatus)

        val parsed = parseBookingNotesMetadata(confirmed.notes)
        assertEquals("499887766554", parsed.upiTransactionRef)
        assertEquals("ananya@okhdfcbank", parsed.payerUpiId)

        // Instant notification dispatched to Customer, Admin & Staff
        val customerNotifs = repo.getNotificationsForRole(com.example.domain.model.UserRole.CUSTOMER)
        assertTrue(customerNotifs.any { it.bookingId == confirmed.id && it.title.contains("Booking Confirmed") })
    }

    @Test
    fun upiPaymentSession_neverBooksOnFailureCancelledOrSubmitted() = runTest {
        val repo = ParlourRepository.getInstance()
        val vm = ParlourViewModel(repo)
        val firstService = repo.services.value.first { !repo.isMehndiService(it) }
        vm.ensureServiceSelected(firstService)
        vm.setSelectedSlot("04:00 PM")
        vm.setSelectedPaymentMethod(PaymentMethod.UPI)

        val startTime = 1_700_000_000_000L
        assertTrue(vm.startUpiPaymentSession(nowMillis = startTime))
        val bookingsBefore = repo.bookings.value.size

        // 1. SUBMITTED -> pending, must NOT create booking
        vm.handleUpiIntentResult("Status=SUBMITTED&txnId=TXNPENDING1", nowMillis = startTime + 10_000L)
        advanceUntilIdle()
        assertEquals(UpiSessionStatus.AWAITING_PAYMENT, vm.upiPaymentSession.value?.status)
        assertEquals(bookingsBefore, repo.bookings.value.size)

        // 2. CANCELLED -> failed/not completed, must NOT create booking
        vm.handleUpiIntentResult(null, nowMillis = startTime + 20_000L)
        advanceUntilIdle()
        assertEquals(UpiSessionStatus.FAILED_PAYMENT, vm.upiPaymentSession.value?.status)
        assertEquals(bookingsBefore, repo.bookings.value.size)

        // 3. FAILURE -> records failed payment, must NOT create booking
        vm.handleUpiIntentResult("Status=FAILURE&responseCode=ZM", nowMillis = startTime + 30_000L)
        advanceUntilIdle()
        assertEquals(UpiSessionStatus.FAILED_PAYMENT, vm.upiPaymentSession.value?.status)
        assertEquals(bookingsBefore, repo.bookings.value.size)
        val sessionId = vm.upiPaymentSession.value!!.sessionId
        assertTrue(repo.payments.value.any { it.paymentStatus == PaymentStatus.FAILED && it.transactionId == sessionId })
    }

    @Test
    fun appDownloadUrlValidation_onlyAcceptsSafeHttpsUrls() {
        val repo = ParlourRepository.getInstance()
        val vm = ParlourViewModel(repo)

        val validUrl = "https://github.com/khushi-parlour/app/releases/latest/download/KhushiBeautyParlour.apk"
        assertTrue(com.example.ui.components.AppDownloadQrHelper.isValidDownloadUrl(validUrl))
        assertFalse(com.example.ui.components.AppDownloadQrHelper.isValidDownloadUrl("javascript:alert(1)"))
        assertFalse(com.example.ui.components.AppDownloadQrHelper.isValidDownloadUrl("http://insecure.example.com/app.apk"))
        assertFalse(com.example.ui.components.AppDownloadQrHelper.isValidDownloadUrl("file:///etc/passwd"))

        assertTrue(vm.updateAppDownloadUrl(validUrl).isSuccess)
        assertEquals(validUrl, vm.parlourSettings.value.appDownloadUrl)
        assertTrue(vm.updateAppDownloadUrl("javascript:alert(1)").isFailure)
    }
}
