# Khushi Beauty Parlour — Android Application

A native Android application built with Kotlin, Jetpack Compose, and Material 3 for **Khushi Beauty Parlour**. It provides a beauty parlour booking experience for customers alongside management portals for salon staff and parlour administrators.

---

## 1. Key Features

### Three Distinct User Roles
1. **Customer**:
   - Flipkart-inspired catalogue browsing with search, category filters, and promotional banners.
   - Slot-wise scheduling with dynamic 30-minute intervals, stylist assignment, and busy/booked slot indicators.
   - Checkout with UPI, Credit/Debit card, Net Banking, and Pay at Parlour options.
   - Booking confirmation pass with ref IDs and parlour map directions.
   - Customer account dashboard with booking history, payment records, receipts, and editable profile.
   - In-app notification center.
2. **Staff / Stylist**:
   - Today's appointment schedule with customer details and service timings.
   - Real-time service status transitions (`Start Service` -> `Mark Completed`).
   - Availability toggle (`Active On Duty` vs `On Break`).
   - Monthly earnings and attendance counters.
3. **Owner / Admin**:
   - Executive KPI cards (Total Revenue, Active Bookings, Customers, Staff Roster).
   - Booking manager (filter, complete, cancel appointments).
   - Staff manager (approve pending stylist registrations, toggle active duty).
   - Service manager (add new salon services, set prices, durations, categories).
   - Inventory manager with low-stock alerts.
   - Revenue and popularity reports.

---

## 2. Spring Boot Backend & Aiven MySQL Integration

The app connects directly to your existing Spring Boot REST backend without creating any duplicate database or external cloud databases.

### Backend Base URL Configuration
- **Default placeholder**: `https://YOUR-BACKEND-DOMAIN/`
- **Emulator Localhost**: `http://10.0.2.2:8080/`
- **Configurable at runtime**: Tap the **"Configure API"** banner or the Settings gear icon in the app header to update the URL immediately without rebuilding the APK.
- **Interactive Demo Mode**: When the placeholder domain is active, the app displays realistic sample salon offerings, appointments, and slots while clearly flagging Preview Mode. Once a live Spring Boot URL is supplied, Retrofit executes live network calls.

### API Contract Mapping

| Method | Endpoint | Description | Status |
|---|---|---|---|
| `POST` | `/api/customers` | Register customer with BCrypt password | **Confirmed Existing** |
| `POST` | `/api/customers/login` | Authenticate customer with JWT/session | **Confirmed Existing** |
| `GET` | `/api/customers` | List all customer records | **Confirmed Existing** |
| `GET` | `/api/customers/{id}` | Retrieve specific customer record | **Confirmed Existing** |
| `PUT` | `/api/customers/{id}` | Update customer profile details | **Confirmed Existing** |
| `DELETE` | `/api/customers/{id}` | Delete customer record | **Confirmed Existing** |
| `GET` | `/api/customers/count` | Total customer count | **Confirmed Existing** |
| `GET` | `/api/customers/profile/{id}` | Aggregated customer details, bookings & payments | **Confirmed Existing** |
| `GET` | `/api/services` | Retrieve parlour catalogue by category | *Complementary Contract* |
| `GET` | `/api/staff` | Retrieve active parlour stylists | *Complementary Contract* |
| `GET` | `/api/availability` | Fetch booked slots for date & staff | *Complementary Contract* |
| `POST` | `/api/bookings` | Create new appointment booking | *Complementary Contract* |
| `PUT` | `/api/bookings/{id}/status` | Update booking status (`IN_PROGRESS`, `COMPLETED`) | *Complementary Contract* |
| `POST` | `/api/otp/send` | Dispatch verification OTP via SMS/Email | *Complementary Contract* |
| `POST` | `/api/otp/verify` | Verify customer OTP code | *Complementary Contract* |

---

## 3. How to Run & Build

### Running in Android Studio
1. Open Android Studio and select **Open**.
2. Navigate to this project folder.
3. Allow Gradle to sync dependencies.
4. Ensure your Android SDK has platform 34 or 36 installed.
5. Select a physical device or emulator and click **Run (Shift + F10)**.

### Testing on Localhost
If running your Spring Boot backend on your developer machine:
1. Start your Spring Boot application (listening on port 8080).
2. Launch the Android app in the Android emulator.
3. Tap **Configure API** on the top banner.
4. Select the shortcut **"Emulator Localhost"** (`http://10.0.2.2:8080/`) and tap **Save & Connect**.
