package com.example.data.persistence

import android.content.Context
import com.example.domain.model.AuditLogEntry
import com.example.domain.model.Booking
import com.example.domain.model.GalleryPhoto
import com.example.domain.model.NotificationItem
import com.example.domain.model.OfferCoupon
import com.example.domain.model.ParlourSettings
import com.example.domain.model.ServiceItem
import com.example.domain.model.ShopOrder
import com.example.domain.model.ShopProduct
import com.example.domain.model.StaffRegistrationRequest
import com.example.domain.model.StaffUserAccount
import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

interface ParlourKeyValueStore {
    fun getString(key: String): String?
    fun putString(key: String, value: String)
    fun remove(key: String)
}

class SharedPreferencesParlourStore(context: Context) : ParlourKeyValueStore {
    private val prefs = context.applicationContext.getSharedPreferences(
        "khushi_parlour_local_storage",
        Context.MODE_PRIVATE
    )

    override fun getString(key: String): String? = prefs.getString(key, null)

    override fun putString(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }

    override fun remove(key: String) {
        prefs.edit().remove(key).apply()
    }
}

class InMemoryParlourStore : ParlourKeyValueStore {
    private val data = mutableMapOf<String, String>()

    override fun getString(key: String): String? = data[key]

    override fun putString(key: String, value: String) {
        data[key] = value
    }

    override fun remove(key: String) {
        data.remove(key)
    }
}

class LocalParlourStorage(private val store: ParlourKeyValueStore) {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val bookingsAdapter: JsonAdapter<List<Booking>> = moshi.adapter(
        Types.newParameterizedType(List::class.java, Booking::class.java)
    )
    private val servicesAdapter: JsonAdapter<List<ServiceItem>> = moshi.adapter(
        Types.newParameterizedType(List::class.java, ServiceItem::class.java)
    )
    private val offersAdapter: JsonAdapter<List<OfferCoupon>> = moshi.adapter(
        Types.newParameterizedType(List::class.java, OfferCoupon::class.java)
    )
    private val auditAdapter: JsonAdapter<List<AuditLogEntry>> = moshi.adapter(
        Types.newParameterizedType(List::class.java, AuditLogEntry::class.java)
    )
    private val settingsAdapter: JsonAdapter<ParlourSettings> = moshi.adapter(
        ParlourSettings::class.java
    )
    private val productsAdapter: JsonAdapter<List<ShopProduct>> = moshi.adapter(
        Types.newParameterizedType(List::class.java, ShopProduct::class.java)
    )
    private val ordersAdapter: JsonAdapter<List<ShopOrder>> = moshi.adapter(
        Types.newParameterizedType(List::class.java, ShopOrder::class.java)
    )
    private val staffRequestsAdapter: JsonAdapter<List<StaffRegistrationRequest>> = moshi.adapter(
        Types.newParameterizedType(List::class.java, StaffRegistrationRequest::class.java)
    )
    private val staffUsersAdapter: JsonAdapter<List<StaffUserAccount>> = moshi.adapter(
        Types.newParameterizedType(List::class.java, StaffUserAccount::class.java)
    )
    private val reviewsAdapter: JsonAdapter<List<com.example.domain.model.BookingReview>> = moshi.adapter(
        Types.newParameterizedType(List::class.java, com.example.domain.model.BookingReview::class.java)
    )
    private val customersAdapter: JsonAdapter<List<com.example.domain.model.Customer>> = moshi.adapter(
        Types.newParameterizedType(List::class.java, com.example.domain.model.Customer::class.java)
    )
    private val notificationsAdapter: JsonAdapter<List<NotificationItem>> = moshi.adapter(
        Types.newParameterizedType(List::class.java, NotificationItem::class.java)
    )
    private val galleryPhotosAdapter: JsonAdapter<List<GalleryPhoto>> = moshi.adapter(
        Types.newParameterizedType(List::class.java, GalleryPhoto::class.java)
    )

    fun saveBookings(bookings: List<Booking>) {
        runCatching { store.putString(KEY_BOOKINGS, bookingsAdapter.toJson(bookings)) }
    }

    fun loadBookings(): List<Booking>? = runCatching {
        val json = store.getString(KEY_BOOKINGS) ?: return null
        bookingsAdapter.fromJson(json)
    }.getOrNull()

    fun saveServices(services: List<ServiceItem>) {
        runCatching { store.putString(KEY_SERVICES, servicesAdapter.toJson(services)) }
    }

    fun loadServices(): List<ServiceItem>? = runCatching {
        val json = store.getString(KEY_SERVICES) ?: return null
        servicesAdapter.fromJson(json)
    }.getOrNull()

    fun saveOffers(offers: List<OfferCoupon>) {
        runCatching { store.putString(KEY_OFFERS, offersAdapter.toJson(offers)) }
    }

    fun loadOffers(): List<OfferCoupon>? = runCatching {
        val json = store.getString(KEY_OFFERS) ?: return null
        offersAdapter.fromJson(json)
    }.getOrNull()

    fun saveAuditLogs(logs: List<AuditLogEntry>) {
        runCatching { store.putString(KEY_AUDIT_LOGS, auditAdapter.toJson(logs)) }
    }

    fun loadAuditLogs(): List<AuditLogEntry>? = runCatching {
        val json = store.getString(KEY_AUDIT_LOGS) ?: return null
        auditAdapter.fromJson(json)
    }.getOrNull()

    fun saveSettings(settings: ParlourSettings) {
        runCatching { store.putString(KEY_SETTINGS, settingsAdapter.toJson(settings)) }
    }

    fun loadSettings(): ParlourSettings? = runCatching {
        val json = store.getString(KEY_SETTINGS) ?: return null
        settingsAdapter.fromJson(json)
    }.getOrNull()

    fun saveProducts(products: List<ShopProduct>) {
        runCatching { store.putString(KEY_PRODUCTS, productsAdapter.toJson(products)) }
    }

    fun loadProducts(): List<ShopProduct>? = runCatching {
        val json = store.getString(KEY_PRODUCTS) ?: return null
        productsAdapter.fromJson(json)
    }.getOrNull()

    fun saveOrders(orders: List<ShopOrder>) {
        runCatching { store.putString(KEY_ORDERS, ordersAdapter.toJson(orders)) }
    }

    fun loadOrders(): List<ShopOrder>? = runCatching {
        val json = store.getString(KEY_ORDERS) ?: return null
        ordersAdapter.fromJson(json)
    }.getOrNull()

    fun saveStaffRequests(requests: List<StaffRegistrationRequest>) {
        runCatching { store.putString(KEY_STAFF_REQUESTS, staffRequestsAdapter.toJson(requests)) }
    }

    fun loadStaffRequests(): List<StaffRegistrationRequest>? = runCatching {
        val json = store.getString(KEY_STAFF_REQUESTS) ?: return null
        staffRequestsAdapter.fromJson(json)
    }.getOrNull()

    fun saveStaffUsers(users: List<StaffUserAccount>) {
        runCatching { store.putString(KEY_STAFF_USERS, staffUsersAdapter.toJson(users)) }
    }

    fun loadStaffUsers(): List<StaffUserAccount>? = runCatching {
        val json = store.getString(KEY_STAFF_USERS) ?: return null
        staffUsersAdapter.fromJson(json)
    }.getOrNull()

    fun saveReviews(reviews: List<com.example.domain.model.BookingReview>) {
        runCatching { store.putString(KEY_REVIEWS, reviewsAdapter.toJson(reviews)) }
    }

    fun loadReviews(): List<com.example.domain.model.BookingReview>? = runCatching {
        val json = store.getString(KEY_REVIEWS) ?: return null
        reviewsAdapter.fromJson(json)
    }.getOrNull()

    private val customerAdapter: JsonAdapter<com.example.domain.model.Customer> = moshi.adapter(
        com.example.domain.model.Customer::class.java
    )

    fun saveCustomers(customers: List<com.example.domain.model.Customer>) {
        runCatching { store.putString(KEY_CUSTOMERS, customersAdapter.toJson(customers)) }
    }

    fun loadCustomers(): List<com.example.domain.model.Customer>? = runCatching {
        val json = store.getString(KEY_CUSTOMERS) ?: return null
        customersAdapter.fromJson(json)
    }.getOrNull()

    fun saveActiveCustomerProfile(customer: com.example.domain.model.Customer?) {
        if (customer == null || customer.accountStatus == "GUEST") {
            store.remove(KEY_ACTIVE_CUSTOMER_PROFILE)
        } else {
            runCatching { store.putString(KEY_ACTIVE_CUSTOMER_PROFILE, customerAdapter.toJson(customer)) }
        }
    }

    fun loadActiveCustomerProfile(): com.example.domain.model.Customer? = runCatching {
        val json = store.getString(KEY_ACTIVE_CUSTOMER_PROFILE) ?: return null
        customerAdapter.fromJson(json)
    }.getOrNull()

    fun saveActiveCustomerPhone(phone: String?) {
        if (phone.isNullOrBlank()) {
            store.remove(KEY_ACTIVE_CUSTOMER_PHONE)
        } else {
            store.putString(KEY_ACTIVE_CUSTOMER_PHONE, phone)
        }
    }

    fun loadActiveCustomerPhone(): String? = store.getString(KEY_ACTIVE_CUSTOMER_PHONE)

    fun saveNotifications(items: List<NotificationItem>) {
        runCatching { store.putString(KEY_NOTIFICATIONS, notificationsAdapter.toJson(items)) }
    }

    fun loadNotifications(): List<NotificationItem>? = runCatching {
        val json = store.getString(KEY_NOTIFICATIONS) ?: return null
        notificationsAdapter.fromJson(json)
    }.getOrNull()

    fun saveGalleryPhotos(photos: List<GalleryPhoto>) {
        runCatching { store.putString(KEY_GALLERY_PHOTOS, galleryPhotosAdapter.toJson(photos)) }
    }

    fun loadGalleryPhotos(): List<GalleryPhoto>? = runCatching {
        val json = store.getString(KEY_GALLERY_PHOTOS) ?: return null
        galleryPhotosAdapter.fromJson(json)
    }.getOrNull()

    fun saveConnectedCloudEmail(email: String?) {
        val clean = email?.trim()?.lowercase()
        if (clean.isNullOrBlank()) {
            store.remove(KEY_CONNECTED_CLOUD_EMAIL)
        } else {
            store.putString(KEY_CONNECTED_CLOUD_EMAIL, clean)
        }
    }

    fun loadConnectedCloudEmail(): String? = store.getString(KEY_CONNECTED_CLOUD_EMAIL)

    fun saveNotificationPromptCompleted(completed: Boolean) {
        store.putString(KEY_NOTIFICATION_PROMPT_DONE, if (completed) "true" else "false")
    }

    fun isNotificationPromptCompleted(): Boolean =
        store.getString(KEY_NOTIFICATION_PROMPT_DONE) == "true"

    companion object {
        const val KEY_BOOKINGS = "khushi_bookings_v1"
        const val KEY_SERVICES = "khushi_services_v1"
        const val KEY_OFFERS = "khushi_offers_v1"
        const val KEY_AUDIT_LOGS = "khushi_audit_logs_v1"
        const val KEY_SETTINGS = "khushi_settings_v1"
        const val KEY_PRODUCTS = "khushi_products_v1"
        const val KEY_ORDERS = "khushi_orders_v1"
        const val KEY_STAFF_REQUESTS = "khushi_staff_requests_v1"
        const val KEY_STAFF_USERS = "khushi_staff_users_v1"
        const val KEY_REVIEWS = "khushi_reviews_v1"
        const val KEY_CUSTOMERS = "khushi_customers_v1"
        const val KEY_ACTIVE_CUSTOMER_PHONE = "khushi_active_customer_phone_v1"
        const val KEY_ACTIVE_CUSTOMER_PROFILE = "khushi_active_customer_profile_v1"
        const val KEY_NOTIFICATIONS = "khushi_notifications_v1"
        const val KEY_GALLERY_PHOTOS = "khushi_gallery_photos_v1"
        const val KEY_CONNECTED_CLOUD_EMAIL = "khushi_connected_cloud_email_v1"
        const val KEY_NOTIFICATION_PROMPT_DONE = "khushi_notif_prompt_done_v1"
    }
}
