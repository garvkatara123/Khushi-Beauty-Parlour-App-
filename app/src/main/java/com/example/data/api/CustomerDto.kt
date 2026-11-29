package com.example.data.api

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class CustomerRegisterRequest(
    @Json(name = "fullName") val fullName: String,
    @Json(name = "email") val email: String,
    @Json(name = "phone") val phone: String,
    @Json(name = "password") val password: String,
    @Json(name = "address") val address: String? = null,
    @Json(name = "gender") val gender: String? = "Female",
    @Json(name = "dateOfBirth") val dateOfBirth: String? = null,
    @Json(name = "profileImageUrl") val profileImageUrl: String? = null
)

@JsonClass(generateAdapter = true)
data class CustomerUpdateRequest(
    @Json(name = "fullName") val fullName: String?,
    @Json(name = "email") val email: String?,
    @Json(name = "phone") val phone: String?,
    @Json(name = "address") val address: String?,
    @Json(name = "gender") val gender: String?,
    @Json(name = "dateOfBirth") val dateOfBirth: String?,
    @Json(name = "profileImageUrl") val profileImageUrl: String?
)

@JsonClass(generateAdapter = true)
data class LoginRequest(
    @Json(name = "username") val username: String, // email or phone
    @Json(name = "password") val password: String
)

@JsonClass(generateAdapter = true)
data class LoginResponse(
    @Json(name = "token") val token: String?,
    @Json(name = "customerId") val customerId: Long?,
    @Json(name = "role") val role: String?,
    @Json(name = "message") val message: String?,
    @Json(name = "customer") val customer: CustomerResponse?
)

@JsonClass(generateAdapter = true)
data class CustomerResponse(
    @Json(name = "id") val id: Long,
    @Json(name = "fullName") val fullName: String,
    @Json(name = "email") val email: String,
    @Json(name = "phone") val phone: String,
    @Json(name = "address") val address: String?,
    @Json(name = "gender") val gender: String?,
    @Json(name = "dateOfBirth") val dateOfBirth: String?,
    @Json(name = "profileImageUrl") val profileImageUrl: String?,
    @Json(name = "accountStatus") val accountStatus: String?,
    @Json(name = "createdAt") val createdAt: String?
)

@JsonClass(generateAdapter = true)
data class CustomerProfileResponse(
    @Json(name = "customer") val customer: CustomerResponse,
    @Json(name = "totalBookings") val totalBookings: Int?,
    @Json(name = "totalSpent") val totalSpent: Double?,
    @Json(name = "upcomingAppointments") val upcomingAppointments: Int?,
    @Json(name = "bookings") val bookings: List<BookingResponse>?,
    @Json(name = "payments") val payments: List<PaymentResponse>?
)

@JsonClass(generateAdapter = true)
data class BookingResponse(
    @Json(name = "id") val id: Long,
    @Json(name = "bookingRef") val bookingRef: String,
    @Json(name = "customerId") val customerId: Long,
    @Json(name = "customerName") val customerName: String,
    @Json(name = "customerPhone") val customerPhone: String?,
    @Json(name = "serviceId") val serviceId: Long,
    @Json(name = "serviceName") val serviceName: String,
    @Json(name = "serviceDurationMinutes") val serviceDurationMinutes: Int?,
    @Json(name = "staffId") val staffId: Long,
    @Json(name = "staffName") val staffName: String,
    @Json(name = "date") val date: String,
    @Json(name = "timeSlot") val timeSlot: String,
    @Json(name = "status") val status: String,
    @Json(name = "amount") val amount: Double,
    @Json(name = "paymentMethod") val paymentMethod: String?,
    @Json(name = "paymentStatus") val paymentStatus: String?,
    @Json(name = "notes") val notes: String?,
    @Json(name = "createdAt") val createdAt: String?
)

@JsonClass(generateAdapter = true)
data class CreateBookingRequest(
    @Json(name = "customerId") val customerId: Long,
    @Json(name = "serviceId") val serviceId: Long,
    @Json(name = "staffId") val staffId: Long,
    @Json(name = "date") val date: String,
    @Json(name = "timeSlot") val timeSlot: String,
    @Json(name = "paymentMethod") val paymentMethod: String,
    @Json(name = "notes") val notes: String?
)

@JsonClass(generateAdapter = true)
data class PaymentResponse(
    @Json(name = "id") val id: Long,
    @Json(name = "bookingId") val bookingId: Long,
    @Json(name = "bookingRef") val bookingRef: String?,
    @Json(name = "serviceName") val serviceName: String?,
    @Json(name = "amount") val amount: Double,
    @Json(name = "paymentMethod") val paymentMethod: String,
    @Json(name = "paymentStatus") val paymentStatus: String,
    @Json(name = "transactionId") val transactionId: String?,
    @Json(name = "paymentDate") val paymentDate: String?,
    @Json(name = "invoiceNumber") val invoiceNumber: String?
)

@JsonClass(generateAdapter = true)
data class ServiceResponse(
    @Json(name = "id") val id: Long,
    @Json(name = "name") val name: String,
    @Json(name = "category") val category: String,
    @Json(name = "description") val description: String,
    @Json(name = "durationMinutes") val durationMinutes: Int,
    @Json(name = "price") val price: Double,
    @Json(name = "originalPrice") val originalPrice: Double?,
    @Json(name = "rating") val rating: Float?,
    @Json(name = "imageUrl") val imageUrl: String?
)

@JsonClass(generateAdapter = true)
data class StaffResponse(
    @Json(name = "id") val id: Long,
    @Json(name = "fullName") val fullName: String,
    @Json(name = "email") val email: String,
    @Json(name = "phone") val phone: String,
    @Json(name = "specialization") val specialization: String,
    @Json(name = "experienceYears") val experienceYears: Int,
    @Json(name = "gender") val gender: String?,
    @Json(name = "profileImageUrl") val profileImageUrl: String?,
    @Json(name = "isApproved") val isApproved: Boolean?,
    @Json(name = "isAvailable") val isAvailable: Boolean?,
    @Json(name = "rating") val rating: Float?
)

@JsonClass(generateAdapter = true)
data class SlotAvailabilityResponse(
    @Json(name = "timeSlot") val timeSlot: String,
    @Json(name = "isAvailable") val isAvailable: Boolean,
    @Json(name = "busyReason") val busyReason: String?
)

@JsonClass(generateAdapter = true)
data class OtpRequest(
    @Json(name = "phone") val phone: String,
    @Json(name = "email") val email: String?
)

@JsonClass(generateAdapter = true)
data class OtpVerifyRequest(
    @Json(name = "phone") val phone: String,
    @Json(name = "otp") val otp: String
)

@JsonClass(generateAdapter = true)
data class ApiResponse<T>(
    @Json(name = "success") val success: Boolean,
    @Json(name = "message") val message: String?,
    @Json(name = "data") val data: T?
)
