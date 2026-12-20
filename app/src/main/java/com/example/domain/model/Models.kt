package com.example.domain.model

enum class UserRole {
    CUSTOMER,
    STAFF,
    SALON_OWNER,
    ADMIN; // Acts as Platform Super Admin

    val isSuperAdmin: Boolean get() = this == ADMIN
    val isSalonOwner: Boolean get() = this == SALON_OWNER
}

enum class BookingStatus {
    PENDING,
    CONFIRMED,
    IN_PROGRESS,
    COMPLETED,
    CANCELLED
}

enum class PaymentStatus {
    PENDING,
    PAID,
    FAILED,
    REFUNDED
}

enum class PaymentMethod(val displayName: String) {
    UPI("UPI (GPay / PhonePe / Paytm)"),
    CARD("Credit / Debit Card"),
    NET_BANKING("Net Banking"),
    CASH("Pay Cash at Parlour")
}

data class Customer(
    val id: Long,
    val fullName: String,
    val email: String,
    val phone: String,
    val address: String = "",
    val gender: String = "Female",
    val dateOfBirth: String = "",
    val profileImageUrl: String = "",
    val accountStatus: String = "ACTIVE",
    val createdAt: String = "2024-01-15",
    val customerKey: String = "",
    val notes: String = ""
)

data class StaffMember(
    val id: Long,
    val fullName: String,
    val email: String,
    val phone: String,
    val specialization: String,
    val experienceYears: Int,
    val gender: String = "Female",
    val profileImageUrl: String = "",
    val isApproved: Boolean = true,
    val isAvailable: Boolean = true,
    val rating: Float = 4.8f,
    val reviewsCount: Int = 42,
    val todayAppointmentsCount: Int = 5,
    val completedAppointmentsCount: Int = 3,
    val earningsToday: Double = 2450.0,
    val salaryMonthly: Double = 28000.0,
    val salonId: Long = 1L,
    val staffKey: String = ""
)

data class ServiceItem(
    val id: Long,
    val name: String,
    val category: String,
    val description: String,
    val durationMinutes: Int,
    val price: Double,
    val originalPrice: Double = price * 1.25,
    val rating: Float = 4.9f,
    val reviewsCount: Int = 58,
    val imageUrl: String = "",
    val eligibleStaffIds: List<Long> = emptyList(),
    val isPopular: Boolean = false,
    val isTrending: Boolean = false,
    val inclusions: List<String> = emptyList(),
    val salonId: Long = 1L,
    val imageRes: Int = 0
)

data class TimeSlot(
    val timeText: String,
    val startTimeMinutes: Int, // e.g. 600 for 10:00 AM
    val endTimeMinutes: Int,
    val isAvailable: Boolean,
    val busyReason: String? = null
)

data class Booking(
    val id: Long,
    val bookingRef: String,
    val customerId: Long,
    val customerName: String,
    val customerPhone: String,
    val serviceId: Long,
    val serviceName: String,
    val serviceDurationMinutes: Int,
    val staffId: Long,
    val staffName: String,
    val date: String,
    val timeSlot: String,
    val status: BookingStatus,
    val amount: Double,
    val paymentMethod: PaymentMethod,
    val paymentStatus: PaymentStatus,
    val notes: String = "",
    val createdAt: String = "",
    val salonId: Long = 1L,
    val salonName: String = "Khushi Beauty Parlour",
    val bookingKey: String = "",
    val customerKey: String = "",
    val staffKey: String = "",
    val completedDate: String = ""
)

data class PaymentRecord(
    val id: Long,
    val bookingId: Long,
    val bookingRef: String,
    val serviceName: String,
    val amount: Double,
    val paymentMethod: PaymentMethod,
    val paymentStatus: PaymentStatus,
    val transactionId: String,
    val paymentDate: String,
    val invoiceNumber: String,
    val salonId: Long = 1L
)

data class NotificationItem(
    val id: Long,
    val title: String,
    val message: String,
    val timestamp: String,
    val isRead: Boolean = false,
    val type: String = "BOOKING",
    val audience: String = "ALL", // CUSTOMER, STAFF, ADMIN, ALL
    val bookingId: Long = 0L,
    val customerPhone: String = "",
    val reminderTag: String = ""
)

data class InventoryItem(
    val id: Long,
    val productName: String,
    val category: String,
    val quantity: Int,
    val minStockAlert: Int,
    val purchasePrice: Double,
    val sellingPrice: Double,
    val isLowStock: Boolean = quantity <= minStockAlert,
    val salonId: Long = 1L
)

data class AdminMetrics(
    val totalCustomers: Long,
    val totalStaff: Int,
    val totalBookings: Int,
    val todayBookings: Int,
    val upcomingBookings: Int,
    val totalRevenue: Double,
    val pendingPayments: Double,
    val completedServices: Int,
    val cancelledAppointments: Int
)

// --- MULTI-TENANT SAAS & MARKETPLACE DOMAIN MODELS ---

data class Salon(
    val id: Long,
    val name: String,
    val tagline: String,
    val address: String,
    val city: String,
    val distanceKm: Double,
    val rating: Float,
    val reviewsCount: Int,
    val imageUrl: String,
    val isVerified: Boolean = true,
    val subscriptionPlan: String = "PRO",
    val commissionRatePercent: Double = 5.0,
    val phone: String = "+91 9410448040",
    val totalBookings: Int = 1250,
    val monthlyRevenue: Double = 248500.0,
    val monthlyCommission: Double = 12500.0,
    val status: String = "Active",
    val ownerName: String = "Khushi Patel",
    val ownerEmail: String = "owner@khushibeauty.com"
)

data class SalonBranch(
    val id: Long,
    val salonId: Long,
    val branchName: String,
    val address: String,
    val phone: String,
    val isMain: Boolean = true
)

data class SubscriptionPlan(
    val id: Long,
    val name: String,
    val tag: String,
    val priceMonthly: Double,
    val commissionRate: Double,
    val maxStaff: Int,
    val maxBranches: Int,
    val features: List<String>,
    val isPopular: Boolean = false
)

data class CommissionRecord(
    val id: Long,
    val salonId: Long,
    val salonName: String,
    val bookingId: Long,
    val bookingAmount: Double,
    val commissionAmount: Double,
    val salonPayable: Double,
    val status: String = "SETTLED", // SETTLED, PENDING
    val date: String
)

data class PlatformMetrics(
    val totalSalons: Int = 48,
    val verifiedSalons: Int = 42,
    val totalCustomers: Long = 12500L,
    val totalBookings: Long = 8400L,
    val totalRevenue: Double = 48750.0,
    val platformCommissionEarned: Double = 36800.0,
    val pendingVerifications: Int = 3
)

data class SalonPartnerApplication(
    val id: Long,
    val salonName: String,
    val ownerName: String,
    val phone: String,
    val email: String,
    val city: String,
    val selectedPlan: String,
    val status: String = "PENDING", // PENDING, VERIFIED, REJECTED
    val appliedDate: String
)

data class AiLook(
    val id: Long,
    val title: String,
    val category: String, // Hairstyle, Hair Color, Makeup
    val hairStyle: String,
    val hairColor: String,
    val makeupStyle: String,
    val imageRes: Int,
    val promptUsed: String,
    val isSaved: Boolean = false,
    val tags: List<String> = emptyList()
)

data class MehndiDesign(
    val id: Long,
    val title: String,
    val category: String, // Bridal, Arabic, Minimal, Indo-Western, Khafif
    val style: String,
    val imageRes: Int,
    val description: String,
    val estimatedTime: String,
    val price: Double,
    val isSaved: Boolean = false,
    val promptUsed: String = ""
)

data class RewardOffer(
    val id: Long,
    val title: String,
    val pointsRequired: Int,
    val discountText: String,
    val description: String,
    val code: String,
    val isClaimed: Boolean = false
)

data class OfferCoupon(
    val id: Long,
    val code: String,
    val title: String,
    val discountPercent: Int,
    val category: String,
    val validTill: String,
    val minSpend: Double,
    val description: String,
    val isActive: Boolean = true
)

data class BeautyHistoryEntry(
    val id: Long,
    val serviceName: String,
    val stylistName: String,
    val date: String,
    val imageRes: Int,
    val category: String, // Services, Looks, Mehndi
    val ratingGiven: Float = 5.0f,
    val cost: Double
)

data class ParlourSettings(
    val parlourName: String = "Khushi Beauty Parlour",
    val businessHours: String = "10:00 AM - 8:00 PM",
    val whatsappNumber: String = "+91 94104 48040",
    val staffPin: String = "1111",
    val ownerPin: String = "2222",
    val superAdminPin: String = "9999",
    val isPinTestingEnabled: Boolean = true,
    val adminLoginPhone: String = "",
    val adminPasswordHash: String = "",
    val superAdminLoginPhone: String = "",
    val superAdminPasswordHash: String = "",
    val isSimpleAdminEnabled: Boolean = true,
    val simpleAdminName: String = "Mummy (Admin)",
    val adminKey: String = "ADM-0001",
    val superAdminKey: String = "SADM-0001",
    val allowAdminCancelBooking: Boolean = true,
    val allowAdminCollectPayment: Boolean = true,
    val adminEmails: List<String> = listOf("kataragarv388@gmail.com", "seemakatarasbd@gmail.com"),
    val aboutBio: String = "Welcome to Khushi Beauty Parlour — trusted bridal makeup, HD/airbrush glam, intricate mehndi, hair styling & luxury skincare crafted with love.",
    val parlourAddress: String = "Khushi Beauty Parlour, Hathras, Uttar Pradesh",
    val parlourMapsUrl: String = "",
    val googleBusinessEmail: String = "kataragarv388@gmail.com",
    val googleBusinessProfileUrl: String = "",
    val googleReviewUrl: String = "",
    val enableGoogleReviewPrompt: Boolean = true,
    val isGoogleBusinessLinked: Boolean = false,
    val parlourUpiId: String = "khushibeautyparlour@upi",
    val appDownloadUrl: String = "",
    val brandLogoBase64: String = "",
    val brandBannerBase64: String = "",
    val instagramUrl: String = "",
    val facebookUrl: String = "",
    val websiteUrl: String = "",
    val themeAccentHex: String = "#C2185B"
)

data class GalleryPhoto(
    val id: Long,
    val photoKey: String = "",
    val title: String,
    val category: String = "Bridal",
    val caption: String = "",
    val imageBase64: String = "",
    val imageUrl: String = "",
    val imageRes: Int = 0,
    val uploadedBy: String = "Khushi Beauty Parlour",
    val uploadedAt: String = "",
    val isActive: Boolean = true
)

data class BookingReview(
    val id: Long,
    val bookingId: Long,
    val bookingRef: String,
    val customerName: String,
    val serviceName: String,
    val staffName: String,
    val rating: Int,
    val tags: List<String> = emptyList(),
    val comment: String = "",
    val createdAt: String = "",
    val photoBase64: String = "",
    val reviewSource: String = "App Review"
)

data class AuditLogEntry(
    val id: Long,
    val timestamp: String,
    val actionType: String,
    val actorRole: String,
    val title: String,
    val details: String
)

// --- COSMETICS SHOP & ORDER MODELS ---

data class ShopProduct(
    val id: Long,
    val name: String,
    val category: String, // Skincare, Makeup, Hair Care, Bridal Kits
    val description: String,
    val sizeLabel: String,
    val price: Double,
    val originalPrice: Double = price,
    val inStock: Boolean = true,
    val isBestseller: Boolean = false,
    val imageUrl: String = "",
    val imageRes: Int = 0
)

data class CartItem(
    val product: ShopProduct,
    val quantity: Int = 1
)

enum class FulfillmentMethod(val displayName: String) {
    PICKUP("Pick Up at Parlour"),
    LOCAL_DELIVERY("Local Delivery (Pay on Delivery/UPI)")
}

enum class OrderStatus {
    PLACED,
    CONFIRMED,
    READY_FOR_PICKUP,
    OUT_FOR_DELIVERY,
    COMPLETED,
    CANCELLED
}

data class ShopOrder(
    val id: Long,
    val orderRef: String,
    val customerId: Long,
    val customerName: String,
    val customerPhone: String,
    val itemsSummary: String,
    val itemCount: Int,
    val totalAmount: Double,
    val fulfillmentMethod: FulfillmentMethod,
    val deliveryAddress: String,
    val paymentMethod: String, // "UPI", "PAY_ON_DELIVERY", "CASH"
    val paymentStatus: PaymentStatus,
    val status: OrderStatus,
    val createdAt: String = ""
)

// --- STAFF REGISTRATION & ADMIN OTP VERIFICATION MODELS ---

enum class StaffRequestStatus {
    PENDING,
    VERIFIED,
    REJECTED
}

data class StaffRegistrationRequest(
    val id: Long,
    val fullName: String,
    val phone: String,
    val passwordHash: String,
    val adminOtp: String,
    val status: StaffRequestStatus = StaffRequestStatus.PENDING,
    val createdAt: String = ""
)

data class StaffUserAccount(
    val id: Long,
    val fullName: String,
    val phone: String,
    val passwordHash: String,
    val verified: Boolean = true,
    val specialization: String = "Beautician & Stylist",
    val staffMemberId: Long = 0L,
    val createdAt: String = ""
)

data class ParsedBookingNotes(
    val mehndiAddress: String = "",
    val mehndiPatternName: String = "",
    val offerCodeAndTitle: String = "",
    val discountAmount: Int = 0,
    val originalAmount: Int = 0,
    val upiTransactionRef: String = "",
    val payerUpiId: String = "",
    val customerNotes: String = ""
) {
    val hasOfferDiscount: Boolean
        get() = offerCodeAndTitle.isNotBlank() && discountAmount > 0
}

fun parseBookingNotesMetadata(notes: String): ParsedBookingNotes {
    if (notes.isBlank()) return ParsedBookingNotes()
    var mehndiAddress = ""
    var mehndiPatternName = ""
    var offerCodeAndTitle = ""
    var discountAmount = 0
    var originalAmount = 0
    var upiTransactionRef = ""
    var payerUpiId = ""
    val extraNotes = mutableListOf<String>()

    val parts = notes.split(" | ", " • ").map { it.trim() }.filter { it.isNotBlank() }
    for (part in parts) {
        when {
            part.startsWith("Mehndi Address:", ignoreCase = true) -> {
                mehndiAddress = part.substringAfter(":").trim()
            }
            part.startsWith("Mehndi Pattern:", ignoreCase = true) -> {
                mehndiPatternName = part.substringAfter(":").trim()
            }
            part.startsWith("Offer Applied:", ignoreCase = true) -> {
                offerCodeAndTitle = part.substringAfter(":").trim()
            }
            part.startsWith("Discount:", ignoreCase = true) -> {
                discountAmount = part.substringAfter(":").filter { it.isDigit() }.toIntOrNull() ?: discountAmount
            }
            part.startsWith("Original:", ignoreCase = true) -> {
                originalAmount = part.substringAfter(":").filter { it.isDigit() }.toIntOrNull() ?: originalAmount
            }
            part.startsWith("UPI Ref:", ignoreCase = true) -> {
                upiTransactionRef = part.substringAfter(":").trim()
            }
            part.startsWith("Payer UPI:", ignoreCase = true) -> {
                payerUpiId = part.substringAfter(":").trim()
            }
            part.startsWith("Promo ", ignoreCase = true) && part.contains("applied", ignoreCase = true) -> {
                val code = part.removePrefix("Promo ").substringBefore(" applied").trim()
                if (offerCodeAndTitle.isBlank() && code.isNotBlank()) {
                    offerCodeAndTitle = code
                }
                val legacyDiscount = Regex("""-₹(\d+)""").find(part)?.groupValues?.getOrNull(1)?.toIntOrNull()
                if (legacyDiscount != null && discountAmount == 0) {
                    discountAmount = legacyDiscount
                }
            }
            else -> extraNotes.add(part)
        }
    }

    return ParsedBookingNotes(
        mehndiAddress = mehndiAddress,
        mehndiPatternName = mehndiPatternName,
        offerCodeAndTitle = offerCodeAndTitle,
        discountAmount = discountAmount,
        originalAmount = originalAmount,
        upiTransactionRef = upiTransactionRef,
        payerUpiId = payerUpiId,
        customerNotes = extraNotes.joinToString(" • ")
    )
}
