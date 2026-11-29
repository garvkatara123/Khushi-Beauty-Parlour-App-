package com.example.data.api

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface ParlourApiService {

    // --- Customer Existing Endpoints ---
    @POST("api/customers")
    suspend fun registerCustomer(
        @Body request: CustomerRegisterRequest
    ): Response<CustomerResponse>

    @POST("api/customers/login")
    suspend fun loginCustomer(
        @Body request: LoginRequest
    ): Response<LoginResponse>

    @GET("api/customers")
    suspend fun getAllCustomers(): Response<List<CustomerResponse>>

    @GET("api/customers/{customerId}")
    suspend fun getCustomerById(
        @Path("customerId") customerId: Long
    ): Response<CustomerResponse>

    @PUT("api/customers/{customerId}")
    suspend fun updateCustomer(
        @Path("customerId") customerId: Long,
        @Body request: CustomerUpdateRequest
    ): Response<CustomerResponse>

    @DELETE("api/customers/{customerId}")
    suspend fun deleteCustomer(
        @Path("customerId") customerId: Long
    ): Response<Unit>

    @GET("api/customers/count")
    suspend fun getCustomerCount(): Response<Long>

    @GET("api/customers/profile/{customerId}")
    suspend fun getCustomerProfile(
        @Path("customerId") customerId: Long
    ): Response<CustomerProfileResponse>

    // --- Services Endpoints ---
    @GET("api/services")
    suspend fun getServices(
        @Query("category") category: String? = null
    ): Response<List<ServiceResponse>>

    // --- Staff Endpoints ---
    @GET("api/staff")
    suspend fun getAllStaff(): Response<List<StaffResponse>>

    // --- Bookings & Slot Availability ---
    @GET("api/availability")
    suspend fun getAvailableSlots(
        @Query("staffId") staffId: Long?,
        @Query("date") date: String
    ): Response<List<SlotAvailabilityResponse>>

    @POST("api/bookings")
    suspend fun createBooking(
        @Body request: CreateBookingRequest
    ): Response<BookingResponse>

    @GET("api/bookings")
    suspend fun getBookings(
        @Query("customerId") customerId: Long? = null,
        @Query("staffId") staffId: Long? = null,
        @Query("date") date: String? = null
    ): Response<List<BookingResponse>>

    @PUT("api/bookings/{id}/status")
    suspend fun updateBookingStatus(
        @Path("id") bookingId: Long,
        @Query("status") status: String
    ): Response<BookingResponse>

    // --- OTP Endpoints ---
    @POST("api/otp/send")
    suspend fun sendOtp(
        @Body request: OtpRequest
    ): Response<ApiResponse<String>>

    @POST("api/otp/verify")
    suspend fun verifyOtp(
        @Body request: OtpVerifyRequest
    ): Response<ApiResponse<Boolean>>
}
