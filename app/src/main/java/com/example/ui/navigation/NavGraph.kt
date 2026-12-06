package com.example.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.domain.model.Booking
import com.example.domain.model.UserRole
import com.example.ui.screens.admin.AdminDashboardScreen
import com.example.ui.screens.auth.CustomerOtpLoginScreen
import com.example.ui.screens.auth.EnterNameScreen
import com.example.ui.screens.auth.OtpVerifyScreen
import com.example.ui.screens.customer.AboutParlourScreen
import com.example.ui.screens.customer.BookingConfirmationScreen
import com.example.ui.screens.customer.BookingDetailScreen
import com.example.ui.screens.customer.BookingSlotScreen
import com.example.ui.screens.customer.BookingSummaryScreen
import com.example.ui.screens.customer.CustomerBookingsScreen
import com.example.ui.screens.customer.CustomerHomeScreen
import com.example.ui.screens.customer.CustomerNotificationsScreen
import com.example.ui.screens.customer.CustomerProfileScreen
import com.example.ui.screens.customer.ParlourGalleryScreen
import com.example.ui.screens.customer.ProfileEditScreen
import com.example.ui.screens.customer.ReviewBookingScreen
import com.example.ui.screens.customer.ServiceCatalogueScreen
import com.example.ui.screens.customer.UpiPaymentScreen
import com.example.ui.components.AutoNotificationPermissionPopup
import com.example.ui.screens.salon.SalonOwnerPortalScreen
import com.example.ui.screens.staff.StaffDashboardScreen
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RosePrimary
import com.example.ui.viewmodel.ParlourViewModel

/**
 * Exact Navigation Graph for Khushi Beauty Parlour:
 *
 * Customer Flow (11 screens):
 * [1. Login] -> [2. OTP Verify] -> (first time? -> [3. Naam daalo]) -> [4. HOME]
 *   -> [5. Service List + Cart] -> [6. Date + Slot] -> [7. Booking Summary] -> [8. Success Page] -> My Bookings
 *   -> My Bookings -> [9. Booking Detail] -> (Cancel / Reschedule / [11. Review])
 *   -> Profile -> [10. Profile Edit] / Logout / Role Portal Login
 *
 * 4 Views:
 * 1. Customer (Booking, My Bookings, Review)
 * 2. Staff (Apni appointments, Start/Complete)
 * 3. Admin Simple / Mummy (Bookings, Walk-in, Payment, Aaj Ki Kamai)
 * 4. Super Admin / Tu (Admin ki saari facility + Staff, Services, Price, Reports, Offers, Settings, Admin Access)
 */
@Composable
fun ParlourNavGraph(
    viewModel: ParlourViewModel,
    onGoogleSignOut: () -> Unit = {}
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val currentCustomer by viewModel.currentCustomer.collectAsState()
    val selectedBookingId by viewModel.selectedBookingId.collectAsState()
    val parlourSettings by viewModel.parlourSettings.collectAsState()
    var lastConfirmedBooking by remember { mutableStateOf<Booking?>(null) }

    val startDestination = remember {
        val cust = viewModel.currentCustomer.value
        val signedIn = cust != null && cust.id != -1L && cust.accountStatus != "GUEST"
        when {
            !signedIn -> Screen.Login.route
            !viewModel.isCurrentCustomerProfileComplete() -> Screen.EnterName.route
            else -> Screen.CustomerHome.route
        }
    }

    val customerTopLevelRoutes = setOf(
        Screen.CustomerHome.route,
        Screen.ServiceCatalogue.route,
        Screen.CustomerBookings.route,
        Screen.CustomerProfile.route
    )
    val showCustomerBottomBar = currentRoute in customerTopLevelRoutes

    val navigateToPortal: (UserRole) -> Unit = { role ->
        val targetRoute = when (role) {
            UserRole.STAFF -> Screen.StaffDashboard.route
            UserRole.SALON_OWNER -> Screen.SalonOwnerPortal.route
            UserRole.ADMIN -> Screen.AdminDashboard.route
            UserRole.CUSTOMER -> Screen.CustomerHome.route
        }
        navController.navigate(targetRoute) {
            popUpTo(navController.graph.startDestinationId) { inclusive = true }
            launchSingleTop = true
        }
    }

    val handleLogoutToLogin: () -> Unit = {
        viewModel.logout()
        navController.navigate(Screen.Login.route) {
            popUpTo(0) { inclusive = true }
            launchSingleTop = true
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            if (showCustomerBottomBar) {
                NavigationBar(
                    containerColor = Color(0xFFFFEFF5),
                    tonalElevation = 8.dp
                ) {
                    NavigationBarItem(
                        selected = currentRoute == Screen.CustomerHome.route,
                        onClick = {
                            if (currentRoute != Screen.CustomerHome.route) {
                                navController.navigate(Screen.CustomerHome.route) {
                                    popUpTo(Screen.CustomerHome.route) { inclusive = false }
                                    launchSingleTop = true
                                }
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = if (currentRoute == Screen.CustomerHome.route) Icons.Filled.Home else Icons.Outlined.Home,
                                contentDescription = "Home"
                            )
                        },
                        label = { Text("Home", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = RosePrimary,
                            selectedTextColor = RosePrimary,
                            indicatorColor = RoseContainer
                        ),
                        modifier = Modifier.testTag("nav_home")
                    )

                    NavigationBarItem(
                        selected = currentRoute == Screen.ServiceCatalogue.route,
                        onClick = {
                            if (currentRoute != Screen.ServiceCatalogue.route) {
                                navController.navigate(Screen.ServiceCatalogue.route) {
                                    popUpTo(Screen.CustomerHome.route) { inclusive = false }
                                    launchSingleTop = true
                                }
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = if (currentRoute == Screen.ServiceCatalogue.route) Icons.Filled.Spa else Icons.Outlined.Spa,
                                contentDescription = "Services"
                            )
                        },
                        label = { Text("Services", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = RosePrimary,
                            selectedTextColor = RosePrimary,
                            indicatorColor = RoseContainer
                        ),
                        modifier = Modifier.testTag("nav_services")
                    )

                    NavigationBarItem(
                        selected = currentRoute == Screen.CustomerBookings.route,
                        onClick = {
                            if (currentRoute != Screen.CustomerBookings.route) {
                                navController.navigate(Screen.CustomerBookings.route) {
                                    popUpTo(Screen.CustomerHome.route) { inclusive = false }
                                    launchSingleTop = true
                                }
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = if (currentRoute == Screen.CustomerBookings.route) Icons.Filled.CalendarMonth else Icons.Outlined.CalendarMonth,
                                contentDescription = "My Bookings"
                            )
                        },
                        label = { Text("Bookings", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = RosePrimary,
                            selectedTextColor = RosePrimary,
                            indicatorColor = RoseContainer
                        ),
                        modifier = Modifier.testTag("nav_bookings")
                    )

                    NavigationBarItem(
                        selected = currentRoute == Screen.CustomerProfile.route,
                        onClick = {
                            if (currentRoute != Screen.CustomerProfile.route) {
                                navController.navigate(Screen.CustomerProfile.route) {
                                    popUpTo(Screen.CustomerHome.route) { inclusive = false }
                                    launchSingleTop = true
                                }
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = if (currentRoute == Screen.CustomerProfile.route) Icons.Filled.Person else Icons.Outlined.Person,
                                contentDescription = "Profile"
                            )
                        },
                        label = { Text("Profile", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = RosePrimary,
                            selectedTextColor = RosePrimary,
                            indicatorColor = RoseContainer
                        ),
                        modifier = Modifier.testTag("nav_profile")
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            NavHost(
                navController = navController,
                startDestination = startDestination
            ) {
                // [1. Login]
                composable(Screen.Login.route) {
                    CustomerOtpLoginScreen(
                        viewModel = viewModel,
                        onOtpSent = {
                            navController.navigate(Screen.OtpVerify.route)
                        },
                        onGoogleLoginComplete = { isFirstTime ->
                            val target = if (isFirstTime) Screen.EnterName.route else Screen.CustomerHome.route
                            navController.navigate(target) {
                                if (!isFirstTime) {
                                    popUpTo(0) { inclusive = true }
                                }
                                launchSingleTop = true
                            }
                        },
                        onPortalAuthenticated = navigateToPortal
                    )
                }

                // [2. OTP Verify]
                composable(Screen.OtpVerify.route) {
                    OtpVerifyScreen(
                        viewModel = viewModel,
                        onFirstTimeUser = {
                            navController.navigate(Screen.EnterName.route) {
                                popUpTo(Screen.OtpVerify.route) { inclusive = true }
                            }
                        },
                        onReturningUser = {
                            navController.navigate(Screen.CustomerHome.route) {
                                popUpTo(0) { inclusive = true }
                                launchSingleTop = true
                            }
                        },
                        onChangeNumber = { navController.popBackStack() }
                    )
                }

                // [3. Complete Profile (Name + Phone + Email)]
                composable(Screen.EnterName.route) {
                    EnterNameScreen(
                        viewModel = viewModel,
                        onNameSaved = {
                            navController.navigate(Screen.CustomerHome.route) {
                                popUpTo(0) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    )
                }

                // [4. HOME]
                composable(Screen.CustomerHome.route) {
                    CustomerHomeScreen(
                        viewModel = viewModel,
                        onNavigateToServices = { category ->
                            viewModel.setSelectedCategory(category ?: "All")
                            navController.navigate(Screen.ServiceCatalogue.route) {
                                popUpTo(Screen.CustomerHome.route) { inclusive = false }
                                launchSingleTop = true
                            }
                        },
                        onNavigateToBookings = {
                            navController.navigate(Screen.CustomerBookings.route) {
                                popUpTo(Screen.CustomerHome.route) { inclusive = false }
                                launchSingleTop = true
                            }
                        },
                        onNavigateToProfile = {
                            navController.navigate(Screen.CustomerProfile.route) {
                                popUpTo(Screen.CustomerHome.route) { inclusive = false }
                                launchSingleTop = true
                            }
                        },
                        onNavigateToNotifications = {
                            navController.navigate(Screen.CustomerNotifications.route)
                        },
                        onNavigateToSlot = {
                            navController.navigate(Screen.BookingSlot.route)
                        }
                    )
                }

                // Customer Notifications & 1-Day / 2-Hour Appointment Reminders
                composable(Screen.CustomerNotifications.route) {
                    CustomerNotificationsScreen(
                        viewModel = viewModel,
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToBookings = {
                            navController.navigate(Screen.CustomerBookings.route) {
                                popUpTo(Screen.CustomerHome.route) { inclusive = false }
                                launchSingleTop = true
                            }
                        },
                        onNavigateToServices = {
                            navController.navigate(Screen.ServiceCatalogue.route) {
                                popUpTo(Screen.CustomerHome.route) { inclusive = false }
                                launchSingleTop = true
                            }
                        },
                        onNavigateToReview = { bookingId ->
                            viewModel.selectBookingForDetail(bookingId)
                            navController.navigate(Screen.ReviewBooking.route)
                        }
                    )
                }

                // [5. Service List + Cart]
                composable(Screen.ServiceCatalogue.route) {
                    ServiceCatalogueScreen(
                        viewModel = viewModel,
                        onNavigateBack = {
                            navController.navigate(Screen.CustomerHome.route) {
                                popUpTo(Screen.CustomerHome.route) { inclusive = false }
                                launchSingleTop = true
                            }
                        },
                        onNavigateToDetail = { service ->
                            viewModel.toggleServiceSelection(service)
                        },
                        onNavigateToBooking = { service ->
                            viewModel.ensureServiceSelected(service)
                            navController.navigate(Screen.BookingSlot.route)
                        },
                        onProceedToBooking = {
                            navController.navigate(Screen.BookingSlot.route)
                        }
                    )
                }

                // [6. Date + Slot]
                composable(Screen.BookingSlot.route) {
                    BookingSlotScreen(
                        viewModel = viewModel,
                        onNavigateBack = { navController.popBackStack() },
                        onProceedToSummary = {
                            navController.navigate(Screen.BookingSummary.route)
                        }
                    )
                }

                // [7. Booking Summary]
                composable(Screen.BookingSummary.route) {
                    BookingSummaryScreen(
                        viewModel = viewModel,
                        onNavigateBack = { navController.popBackStack() },
                        onProceedToUpiPayment = {
                            navController.navigate(Screen.UpiPayment.route)
                        },
                        onBookingConfirmed = { booking ->
                            lastConfirmedBooking = booking
                            viewModel.resetBookingState()
                            navController.navigate(Screen.BookingConfirmation.route) {
                                popUpTo(Screen.CustomerHome.route) { inclusive = false }
                            }
                        }
                    )
                }

                // [7b. UPI QR / UPI ID Payment with 10-Min Countdown]
                composable(Screen.UpiPayment.route) {
                    UpiPaymentScreen(
                        viewModel = viewModel,
                        onNavigateBack = { navController.popBackStack() },
                        onPaymentConfirmed = { booking ->
                            lastConfirmedBooking = booking
                            viewModel.resetBookingState()
                            navController.navigate(Screen.BookingConfirmation.route) {
                                popUpTo(Screen.CustomerHome.route) { inclusive = false }
                            }
                        }
                    )
                }

                // [8. Success Page] -> My Bookings + Parlour Directions
                composable(Screen.BookingConfirmation.route) {
                    BookingConfirmationScreen(
                        booking = lastConfirmedBooking,
                        parlourName = parlourSettings.parlourName,
                        parlourAddress = parlourSettings.parlourAddress,
                        parlourMapsUrl = parlourSettings.parlourMapsUrl,
                        onNavigateToHome = {
                            navController.navigate(Screen.CustomerHome.route) {
                                popUpTo(Screen.CustomerHome.route) { inclusive = true }
                                launchSingleTop = true
                            }
                        },
                        onNavigateToBookings = {
                            navController.navigate(Screen.CustomerBookings.route) {
                                popUpTo(Screen.CustomerHome.route) { inclusive = false }
                                launchSingleTop = true
                            }
                        }
                    )
                }

                // My Bookings -> [9. Booking Detail] or [11. Review]
                composable(Screen.CustomerBookings.route) {
                    CustomerBookingsScreen(
                        viewModel = viewModel,
                        onNavigateBack = {
                            navController.navigate(Screen.CustomerHome.route) {
                                popUpTo(Screen.CustomerHome.route) { inclusive = false }
                                launchSingleTop = true
                            }
                        },
                        onBookNewService = {
                            navController.navigate(Screen.ServiceCatalogue.route) {
                                popUpTo(Screen.CustomerHome.route) { inclusive = false }
                                launchSingleTop = true
                            }
                        },
                        onViewBookingDetail = { bookingId ->
                            viewModel.selectBookingForDetail(bookingId)
                            navController.navigate(Screen.BookingDetail.route)
                        },
                        onWriteReview = { bookingId ->
                            viewModel.selectBookingForDetail(bookingId)
                            navController.navigate(Screen.ReviewBooking.route)
                        }
                    )
                }

                // [9. Booking Detail] -> Cancel / Reschedule / Review (after COMPLETED)
                composable(Screen.BookingDetail.route) {
                    BookingDetailScreen(
                        viewModel = viewModel,
                        bookingId = selectedBookingId,
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToReview = { bookingId ->
                            viewModel.selectBookingForDetail(bookingId)
                            navController.navigate(Screen.ReviewBooking.route)
                        }
                    )
                }

                // [11. Review]
                composable(Screen.ReviewBooking.route) {
                    ReviewBookingScreen(
                        viewModel = viewModel,
                        bookingId = selectedBookingId,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }

                // Customer Profile -> [10. Profile Edit]
                composable(Screen.CustomerProfile.route) {
                    CustomerProfileScreen(
                        viewModel = viewModel,
                        onNavigateBack = {
                            navController.navigate(Screen.CustomerHome.route) {
                                popUpTo(Screen.CustomerHome.route) { inclusive = false }
                                launchSingleTop = true
                            }
                        },
                        onNavigateToProfileEdit = {
                            navController.navigate(Screen.ProfileEdit.route)
                        },
                        onNavigateToBookings = {
                            navController.navigate(Screen.CustomerBookings.route) {
                                popUpTo(Screen.CustomerHome.route) { inclusive = false }
                                launchSingleTop = true
                            }
                        },
                        onNavigateToAboutParlour = {
                            navController.navigate(Screen.AboutParlour.route)
                        },
                        onNavigateToParlourGallery = {
                            navController.navigate(Screen.ParlourGallery.route)
                        },
                        onNavigateToReview = { bookingId ->
                            viewModel.selectBookingForDetail(bookingId)
                            navController.navigate(Screen.ReviewBooking.route)
                        },
                        onLogout = handleLogoutToLogin,
                        onPortalAuthenticated = navigateToPortal
                    )
                }

                // About Parlour (Live-synced from Admin / Super Admin)
                composable(Screen.AboutParlour.route) {
                    AboutParlourScreen(
                        viewModel = viewModel,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }

                // Parlour Gallery (Live-synced images uploaded by Admin / Super Admin)
                composable(Screen.ParlourGallery.route) {
                    ParlourGalleryScreen(
                        viewModel = viewModel,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }

                // [10. Profile Edit]
                composable(Screen.ProfileEdit.route) {
                    ProfileEditScreen(
                        viewModel = viewModel,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }

                // View 2: Staff Panel (Apni appointments, Start/Complete)
                composable(Screen.StaffDashboard.route) {
                    StaffDashboardScreen(
                        viewModel = viewModel,
                        onLogout = handleLogoutToLogin
                    )
                }

                // View 3: Admin (Simple — Mummy: Bookings, Walk-in, Payment, Aaj Ki Kamai)
                composable(Screen.SalonOwnerPortal.route) {
                    SalonOwnerPortalScreen(
                        viewModel = viewModel,
                        onLogout = handleLogoutToLogin
                    )
                }

                // View 4: Super Admin (Tu: Admin ki saari facility + poora control)
                composable(Screen.AdminDashboard.route) {
                    AdminDashboardScreen(
                        viewModel = viewModel,
                        onLogout = handleLogoutToLogin
                    )
                }
            }

            // One-time Notification & Reminder Permission Popup whenever ANY role creates a profile / enters their portal
            val popupRoleLabel = when (currentRoute) {
                Screen.CustomerHome.route -> "Customer"
                Screen.StaffDashboard.route -> "Staff"
                Screen.SalonOwnerPortal.route -> "Admin"
                Screen.AdminDashboard.route -> "Super Admin"
                else -> null
            }
            if (popupRoleLabel != null) {
                AutoNotificationPermissionPopup(
                    viewModel = viewModel,
                    roleLabel = popupRoleLabel,
                    activeTriggerKey = "$popupRoleLabel:${currentCustomer?.id ?: 0L}"
                )
            }
        }
    }
}
