package com.example.data.firebase

import androidx.annotation.Keep
import com.example.R
import com.example.domain.model.AuditLogEntry
import com.example.domain.model.Booking
import com.example.domain.model.BookingReview
import com.example.domain.model.BookingStatus
import com.example.domain.model.Customer
import com.example.domain.model.FulfillmentMethod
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
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Keep
@IgnoreExtraProperties
data class FirestoreCustomerDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerKey: String = "",
    val numericId: Long = 0L,
    val fullName: String = "",
    val phone: String = "",
    val email: String = "",
    val address: String = "",
    val gender: String = "Female",
    val dateOfBirth: String = "",
    val accountStatus: String = "ACTIVE",
    val authorizedEmails: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): Customer {
        val resolvedId = if (numericId > 0L) numericId else (id.hashCode().toLong() and 0x7FFFFFFFL).coerceAtLeast(1L)
        val joinedDate = createdAt?.toDate()?.let { date ->
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date)
        } ?: SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        return Customer(
            id = resolvedId,
            fullName = fullName.ifBlank { "Customer" },
            email = email,
            phone = phone,
            address = address,
            gender = gender.ifBlank { "Female" },
            dateOfBirth = dateOfBirth,
            accountStatus = accountStatus.ifBlank { "ACTIVE" },
            createdAt = joinedDate,
            customerKey = customerKey.ifBlank { id }
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreStaffDoc(
    @DocumentId val id: String = "",
    val staffKey: String = "",
    val numericId: Long = 0L,
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val specialization: String = "Beauty Specialist",
    val experienceYears: Int = 3,
    val gender: String = "Female",
    @get:PropertyName("isApproved") @set:PropertyName("isApproved")
    var isApproved: Boolean = true,
    @get:PropertyName("isAvailable") @set:PropertyName("isAvailable")
    var isAvailable: Boolean = true,
    val rating: Double = 4.9,
    val reviewsCount: Int = 0,
    val staffUid: String = "",
    val salonId: Long = 1L,
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): StaffMember {
        val resolvedId = if (numericId > 0L) numericId else (id.hashCode().toLong() and 0x7FFFFFFFL).coerceAtLeast(1L)
        return StaffMember(
            id = resolvedId,
            fullName = fullName.ifBlank { "Stylist" },
            email = email,
            phone = phone,
            specialization = specialization,
            experienceYears = experienceYears,
            gender = gender.ifBlank { "Female" },
            isApproved = isApproved,
            isAvailable = isAvailable,
            rating = rating.toFloat(),
            reviewsCount = reviewsCount,
            salonId = salonId,
            staffKey = staffKey.ifBlank { id }
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreServiceDoc(
    @DocumentId val id: String = "",
    val serviceKey: String = "",
    val numericId: Long = 0L,
    val name: String = "",
    val category: String = "",
    val description: String = "",
    val durationMinutes: Int = 45,
    val price: Double = 0.0,
    val originalPrice: Double = 0.0,
    val rating: Double = 4.9,
    val reviewsCount: Int = 0,
    val imageUrl: String = "",
    val eligibleStaffIds: List<Long> = emptyList(),
    @get:PropertyName("isPopular") @set:PropertyName("isPopular")
    var isPopular: Boolean = false,
    @get:PropertyName("isTrending") @set:PropertyName("isTrending")
    var isTrending: Boolean = false,
    @get:PropertyName("isActive") @set:PropertyName("isActive")
    var isActive: Boolean = true,
    val inclusions: List<String> = emptyList(),
    val salonId: Long = 1L,
    val imageRes: Int = 0,
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): ServiceItem {
        val resolvedId = if (numericId > 0L) numericId else (id.hashCode().toLong() and 0x7FFFFFFFL).coerceAtLeast(1L)
        return ServiceItem(
            id = resolvedId,
            name = name,
            category = category,
            description = description,
            durationMinutes = durationMinutes,
            price = price,
            originalPrice = originalPrice.coerceAtLeast(price),
            rating = rating.toFloat(),
            reviewsCount = reviewsCount,
            imageUrl = imageUrl,
            eligibleStaffIds = eligibleStaffIds,
            isPopular = isPopular,
            isTrending = isTrending,
            inclusions = inclusions,
            salonId = salonId,
            imageRes = resolveDrawableRes(category, imageRes)
        )
    }

    private fun resolveDrawableRes(category: String, storedRes: Int): Int {
        if (storedRes != 0) return storedRes
        return when {
            category.contains("Hair", ignoreCase = true) -> R.drawable.bridal_look_1
            category.contains("Makeup", ignoreCase = true) -> R.drawable.bridal_look_5
            category.contains("Mehndi", ignoreCase = true) || category.contains("Mehandi", ignoreCase = true) -> R.drawable.img_cat_mehndi
            category.contains("Skin", ignoreCase = true) || category.contains("Facial", ignoreCase = true) -> R.drawable.bridal_look_2
            else -> R.drawable.bridal_look_4
        }
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreBookingDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val bookingKey: String = "",
    val customerKey: String = "",
    val staffKey: String = "",
    val serviceKey: String = "",
    val staffEmail: String = "",
    val authorizedEmails: List<String> = emptyList(),
    val numericId: Long = 0L,
    val bookingRef: String = "",
    val customerId: Long = 0L,
    val customerName: String = "",
    val customerPhone: String = "",
    val serviceId: Long = 0L,
    val serviceName: String = "",
    val serviceDurationMinutes: Int = 45,
    val staffId: Long = 0L,
    val staffName: String = "",
    val staffUid: String = "",
    val date: String = "",
    val timeSlot: String = "",
    val status: String = BookingStatus.CONFIRMED.name,
    val amount: Double = 0.0,
    val paymentMethod: String = PaymentMethod.UPI.name,
    val paymentStatus: String = PaymentStatus.PAID.name,
    val notes: String = "",
    val createdAtLabel: String = "",
    val salonId: Long = 1L,
    val salonName: String = "Khushi Beauty Parlour",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): Booking {
        val resolvedId = if (numericId > 0L) numericId else (id.hashCode().toLong() and 0x7FFFFFFFL).coerceAtLeast(1L)
        val parsedStatus = runCatching { BookingStatus.valueOf(status) }.getOrDefault(BookingStatus.CONFIRMED)
        val parsedMethod = runCatching { PaymentMethod.valueOf(paymentMethod) }.getOrDefault(PaymentMethod.UPI)
        val parsedPayment = runCatching { PaymentStatus.valueOf(paymentStatus) }.getOrDefault(PaymentStatus.PENDING)
        val resolvedCompletedDate = if (parsedStatus == BookingStatus.COMPLETED) {
            updatedAt?.toDate()?.let { dt ->
                java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(dt)
            } ?: date
        } else {
            ""
        }
        return Booking(
            id = resolvedId,
            bookingRef = bookingRef,
            customerId = customerId,
            customerName = customerName,
            customerPhone = customerPhone,
            serviceId = serviceId,
            serviceName = serviceName,
            serviceDurationMinutes = serviceDurationMinutes,
            staffId = staffId,
            staffName = staffName,
            date = date,
            timeSlot = timeSlot,
            status = parsedStatus,
            amount = amount,
            paymentMethod = parsedMethod,
            paymentStatus = parsedPayment,
            notes = notes,
            createdAt = createdAtLabel,
            salonId = salonId,
            salonName = salonName,
            bookingKey = bookingKey.ifBlank { id },
            customerKey = customerKey.ifBlank { "CUST_$userId" },
            staffKey = staffKey.ifBlank { "STAFF_$staffId" },
            completedDate = resolvedCompletedDate
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreReviewDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val reviewKey: String = "",
    val numericId: Long = 0L,
    val bookingId: Long = 0L,
    val bookingRef: String = "",
    val customerKey: String = "",
    val staffKey: String = "",
    val customerName: String = "",
    val serviceName: String = "",
    val staffName: String = "",
    val rating: Int = 5,
    val tags: List<String> = emptyList(),
    val comment: String = "",
    val authorizedEmails: List<String> = emptyList(),
    val createdAtLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): BookingReview {
        val resolvedId = if (numericId > 0L) numericId else (id.hashCode().toLong() and 0x7FFFFFFFL).coerceAtLeast(1L)
        return BookingReview(
            id = resolvedId,
            bookingId = bookingId,
            bookingRef = bookingRef,
            customerName = customerName,
            serviceName = serviceName,
            staffName = staffName,
            rating = rating.coerceIn(1, 5),
            tags = tags,
            comment = comment,
            createdAt = createdAtLabel
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreOfferDoc(
    @DocumentId val id: String = "",
    val offerKey: String = "",
    val numericId: Long = 0L,
    val code: String = "",
    val title: String = "",
    val discountPercent: Int = 10,
    val category: String = "All",
    val validTill: String = "",
    val minSpend: Double = 0.0,
    val description: String = "",
    @get:PropertyName("isActive") @set:PropertyName("isActive")
    var isActive: Boolean = true,
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): OfferCoupon {
        val resolvedId = if (numericId > 0L) numericId else (id.hashCode().toLong() and 0x7FFFFFFFL).coerceAtLeast(1L)
        return OfferCoupon(
            id = resolvedId,
            code = code,
            title = title,
            discountPercent = discountPercent.coerceIn(1, 90),
            category = category.ifBlank { "All" },
            validTill = validTill,
            minSpend = minSpend,
            description = description,
            isActive = isActive
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreParlourSettingsDoc(
    @DocumentId val id: String = "",
    val parlourName: String = "Khushi Beauty Parlour",
    val businessHours: String = "10:00 AM - 8:00 PM",
    val whatsappNumber: String = "+91 94104 48040",
    val simpleAdminName: String = "Mummy (Admin)",
    val adminKey: String = ADMIN_DEFAULT_KEY,
    val superAdminKey: String = SUPER_ADMIN_DEFAULT_KEY,
    @get:PropertyName("isSimpleAdminEnabled") @set:PropertyName("isSimpleAdminEnabled")
    var isSimpleAdminEnabled: Boolean = true,
    @get:PropertyName("isPinTestingEnabled") @set:PropertyName("isPinTestingEnabled")
    var isPinTestingEnabled: Boolean = true,
    val adminLoginPhone: String = "",
    val adminPasswordHash: String = "",
    val superAdminLoginPhone: String = "",
    val superAdminPasswordHash: String = "",
    val allowAdminCancelBooking: Boolean = true,
    val allowAdminCollectPayment: Boolean = true,
    val adminEmails: List<String> = DEFAULT_ADMIN_EMAILS,
    val aboutBio: String = "",
    val parlourAddress: String = "",
    val parlourMapsUrl: String = "",
    val googleBusinessEmail: String = BOOTSTRAPPED_ADMIN_EMAIL,
    val googleBusinessProfileUrl: String = "",
    val googleReviewUrl: String = "",
    val enableGoogleReviewPrompt: Boolean = true,
    @get:PropertyName("isGoogleBusinessLinked") @set:PropertyName("isGoogleBusinessLinked")
    var isGoogleBusinessLinked: Boolean = false,
    val parlourUpiId: String = "",
    val appDownloadUrl: String = "",
    val brandLogoBase64: String = "",
    val brandBannerBase64: String = "",
    val instagramUrl: String = "",
    val facebookUrl: String = "",
    val websiteUrl: String = "",
    val themeAccentHex: String = "#C2185B",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun mergeInto(current: ParlourSettings): ParlourSettings {
        val normalizedEmails = (adminEmails + DEFAULT_ADMIN_EMAILS)
            .map { it.trim().lowercase() }
            .filter { it.contains("@") }
            .distinct()
            .take(10)
        return current.copy(
            parlourName = parlourName.ifBlank { current.parlourName },
            businessHours = businessHours.ifBlank { current.businessHours },
            whatsappNumber = whatsappNumber.ifBlank { current.whatsappNumber },
            simpleAdminName = simpleAdminName.ifBlank { current.simpleAdminName },
            adminKey = adminKey.ifBlank { current.adminKey.ifBlank { ADMIN_DEFAULT_KEY } },
            superAdminKey = superAdminKey.ifBlank { current.superAdminKey.ifBlank { SUPER_ADMIN_DEFAULT_KEY } },
            isSimpleAdminEnabled = isSimpleAdminEnabled,
            isPinTestingEnabled = isPinTestingEnabled,
            adminLoginPhone = adminLoginPhone.ifBlank { current.adminLoginPhone },
            adminPasswordHash = adminPasswordHash.ifBlank { current.adminPasswordHash },
            superAdminLoginPhone = superAdminLoginPhone.ifBlank { current.superAdminLoginPhone },
            superAdminPasswordHash = superAdminPasswordHash.ifBlank { current.superAdminPasswordHash },
            allowAdminCancelBooking = allowAdminCancelBooking,
            allowAdminCollectPayment = allowAdminCollectPayment,
            adminEmails = normalizedEmails,
            aboutBio = aboutBio.ifBlank { current.aboutBio },
            parlourAddress = parlourAddress.ifBlank { current.parlourAddress },
            parlourMapsUrl = parlourMapsUrl.ifBlank { current.parlourMapsUrl },
            googleBusinessEmail = googleBusinessEmail.ifBlank { current.googleBusinessEmail.ifBlank { BOOTSTRAPPED_ADMIN_EMAIL } },
            googleBusinessProfileUrl = googleBusinessProfileUrl.ifBlank { current.googleBusinessProfileUrl },
            googleReviewUrl = googleReviewUrl.ifBlank { current.googleReviewUrl },
            enableGoogleReviewPrompt = enableGoogleReviewPrompt,
            isGoogleBusinessLinked = isGoogleBusinessLinked || current.isGoogleBusinessLinked,
            parlourUpiId = parlourUpiId.ifBlank { current.parlourUpiId },
            appDownloadUrl = appDownloadUrl.ifBlank { current.appDownloadUrl },
            brandLogoBase64 = brandLogoBase64,
            brandBannerBase64 = brandBannerBase64,
            instagramUrl = instagramUrl,
            facebookUrl = facebookUrl,
            websiteUrl = websiteUrl,
            themeAccentHex = themeAccentHex.ifBlank { current.themeAccentHex }
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreAuditLogDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val numericId: Long = 0L,
    val actionType: String = "",
    val actorRole: String = "",
    val title: String = "",
    val details: String = "",
    val timestampLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toDomain(): AuditLogEntry {
        val resolvedId = if (numericId > 0L) numericId else (id.hashCode().toLong() and 0x7FFFFFFFL).coerceAtLeast(1L)
        return AuditLogEntry(
            id = resolvedId,
            timestamp = timestampLabel,
            actionType = actionType,
            actorRole = actorRole,
            title = title,
            details = details
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreProductDoc(
    @DocumentId val id: String = "",
    val numericId: Long = 0L,
    val name: String = "",
    val category: String = "Skincare",
    val description: String = "",
    val sizeLabel: String = "",
    val price: Double = 0.0,
    val originalPrice: Double = 0.0,
    val inStock: Boolean = true,
    @get:PropertyName("isBestseller") @set:PropertyName("isBestseller")
    var isBestseller: Boolean = false,
    @get:PropertyName("isActive") @set:PropertyName("isActive")
    var isActive: Boolean = true,
    val imageUrl: String = "",
    val imageRes: Int = 0,
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): ShopProduct {
        val resolvedId = if (numericId > 0L) numericId else (id.hashCode().toLong() and 0x7FFFFFFFL).coerceAtLeast(1L)
        return ShopProduct(
            id = resolvedId,
            name = name,
            category = category,
            description = description,
            sizeLabel = sizeLabel,
            price = price,
            originalPrice = originalPrice.coerceAtLeast(price),
            inStock = inStock,
            isBestseller = isBestseller,
            imageUrl = imageUrl,
            imageRes = resolveProductDrawable(category, imageRes)
        )
    }

    private fun resolveProductDrawable(category: String, storedRes: Int): Int {
        if (storedRes != 0) return storedRes
        return when {
            category.contains("Skin", ignoreCase = true) -> R.drawable.img_product_skincare
            category.contains("Makeup", ignoreCase = true) -> R.drawable.img_product_makeup
            category.contains("Hair", ignoreCase = true) -> R.drawable.img_product_haircare
            else -> R.drawable.img_product_bridalkit
        }
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreOrderDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val numericId: Long = 0L,
    val orderRef: String = "",
    val customerId: Long = 0L,
    val customerName: String = "",
    val customerPhone: String = "",
    val itemsSummary: String = "",
    val itemCount: Int = 1,
    val totalAmount: Double = 0.0,
    val fulfillmentMethod: String = FulfillmentMethod.PICKUP.name,
    val deliveryAddress: String = "",
    val paymentMethod: String = "UPI",
    val paymentStatus: String = PaymentStatus.PAID.name,
    val status: String = OrderStatus.PLACED.name,
    val createdAtLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): ShopOrder {
        val resolvedId = if (numericId > 0L) numericId else (id.hashCode().toLong() and 0x7FFFFFFFL).coerceAtLeast(1L)
        val parsedFulfillment = runCatching { FulfillmentMethod.valueOf(fulfillmentMethod) }.getOrDefault(FulfillmentMethod.PICKUP)
        val parsedPayment = runCatching { PaymentStatus.valueOf(paymentStatus) }.getOrDefault(PaymentStatus.PENDING)
        val parsedStatus = runCatching { OrderStatus.valueOf(status) }.getOrDefault(OrderStatus.PLACED)
        return ShopOrder(
            id = resolvedId,
            orderRef = orderRef,
            customerId = customerId,
            customerName = customerName,
            customerPhone = customerPhone,
            itemsSummary = itemsSummary,
            itemCount = itemCount,
            totalAmount = totalAmount,
            fulfillmentMethod = parsedFulfillment,
            deliveryAddress = deliveryAddress,
            paymentMethod = paymentMethod,
            paymentStatus = parsedPayment,
            status = parsedStatus,
            createdAt = createdAtLabel
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreStaffRequestDoc(
    @DocumentId val id: String = "",
    val requestedByUid: String = "",
    val numericId: Long = 0L,
    val fullName: String = "",
    val phone: String = "",
    val passwordHash: String = "",
    val adminOtp: String = "",
    val status: String = StaffRequestStatus.PENDING.name,
    val createdAtLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): StaffRegistrationRequest {
        val resolvedId = if (numericId > 0L) numericId else (id.hashCode().toLong() and 0x7FFFFFFFL).coerceAtLeast(1L)
        val parsedStatus = runCatching { StaffRequestStatus.valueOf(status) }.getOrDefault(StaffRequestStatus.PENDING)
        return StaffRegistrationRequest(
            id = resolvedId,
            fullName = fullName,
            phone = phone,
            passwordHash = passwordHash,
            adminOtp = adminOtp,
            status = parsedStatus,
            createdAt = createdAtLabel
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreStaffUserDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val numericId: Long = 0L,
    val fullName: String = "",
    val phone: String = "",
    val passwordHash: String = "",
    val verified: Boolean = true,
    val specialization: String = "Beautician & Stylist",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): StaffUserAccount {
        val resolvedId = if (numericId > 0L) numericId else (id.hashCode().toLong() and 0x7FFFFFFFL).coerceAtLeast(1L)
        return StaffUserAccount(
            id = resolvedId,
            fullName = fullName,
            phone = phone,
            passwordHash = passwordHash,
            verified = verified,
            specialization = specialization,
            staffMemberId = resolvedId
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreGalleryPhotoDoc(
    @DocumentId val id: String = "",
    val photoKey: String = "",
    val numericId: Long = 0L,
    val title: String = "",
    val category: String = "Bridal",
    val caption: String = "",
    val imageBase64: String = "",
    val imageUrl: String = "",
    val imageRes: Int = 0,
    val uploadedBy: String = "Khushi Beauty Parlour",
    val uploadedAtLabel: String = "",
    @get:PropertyName("isActive") @set:PropertyName("isActive")
    var isActive: Boolean = true,
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): GalleryPhoto {
        val resolvedId = if (numericId > 0L) numericId else (id.hashCode().toLong() and 0x7FFFFFFFL).coerceAtLeast(1L)
        return GalleryPhoto(
            id = resolvedId,
            photoKey = photoKey.ifBlank { id },
            title = title.ifBlank { "Client Makeover" },
            category = category.ifBlank { "Bridal" },
            caption = caption,
            imageBase64 = imageBase64,
            imageUrl = imageUrl,
            imageRes = imageRes,
            uploadedBy = uploadedBy.ifBlank { "Khushi Beauty Parlour" },
            uploadedAt = uploadedAtLabel,
            isActive = isActive
        )
    }
}
