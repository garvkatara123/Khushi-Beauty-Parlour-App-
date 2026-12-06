package com.example.ui.navigation

sealed class Screen(val route: String) {
    // Exact Customer Onboarding Flow: [1. Login] -> [2. OTP Verify] -> [3. Naam daalo] -> [4. HOME]
    data object Login : Screen("login")
    data object OtpVerify : Screen("otp_verify")
    data object EnterName : Screen("enter_name")

    // Exact Customer Main & Booking Workflow
    data object CustomerHome : Screen("customer_home")           // [4. HOME]
    data object ServiceCatalogue : Screen("service_catalogue")   // [5. Service List + Cart]
    data object BookingSlot : Screen("booking_slot")             // [6. Date + Slot]
    data object BookingSummary : Screen("booking_summary")       // [7. Booking Summary]
    data object UpiPayment : Screen("upi_payment")               // [7b. UPI QR / UPI ID + 10-Min Timer]
    data object BookingConfirmation : Screen("booking_confirmation") // [8. Success Page]
    data object CustomerBookings : Screen("customer_bookings")   // My Bookings
    data object BookingDetail : Screen("booking_detail")         // [9. Booking Detail]
    data object CustomerProfile : Screen("customer_profile")     // Profile
    data object ProfileEdit : Screen("profile_edit")             // [10. Profile Edit]
    data object ReviewBooking : Screen("review_booking")         // [11. Review]
    data object CustomerNotifications : Screen("customer_notifications") // Notifications & Reminders
    data object AboutParlour : Screen("about_parlour")           // About Parlour (Admin-updated)
    data object ParlourGallery : Screen("parlour_gallery")       // Parlour Gallery (Admin-uploaded images)

    // Role Views (4 Views total: Customer, Staff, Admin Simple, Super Admin)
    data object StaffDashboard : Screen("staff_dashboard")       // View 2: Staff
    data object SalonOwnerPortal : Screen("salon_owner_portal")  // View 3: Admin (Simple - Mummy)
    data object AdminDashboard : Screen("admin_dashboard")       // View 4: Super Admin (Tu)
}
