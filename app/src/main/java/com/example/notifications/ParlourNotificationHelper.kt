package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.model.Booking
import com.example.domain.model.BookingStatus
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class UpcomingBookingReminder(
    val booking: Booking,
    val reminderLabel: String, // "2 Hours Reminder" or "1 Day Reminder" or "Upcoming Reminder"
    val countdownLabel: String,
    val isUrgentTwoHourWindow: Boolean,
    val appointmentTimeMillis: Long
)

object ParlourNotificationHelper {

    const val CHANNEL_ID = "khushi_parlour_alerts"
    const val CHANNEL_NAME = "Khushi Beauty Parlour Alerts & Reminders"
    const val EXTRA_TITLE = "extra_notif_title"
    const val EXTRA_MESSAGE = "extra_notif_message"
    const val EXTRA_NOTIF_ID = "extra_notif_id"

    private const val ONE_HOUR_MS = 60L * 60L * 1000L
    private const val TWO_HOURS_MS = 2L * ONE_HOUR_MS
    private const val ONE_DAY_MS = 24L * ONE_HOUR_MS

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Booking updates, new parlour offers, and 1-day / 2-hour appointment reminders"
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showInstantNotification(
        context: Context,
        notificationId: Int,
        title: String,
        message: String
    ) {
        runCatching {
            ensureChannel(context)
            if (!hasNotificationPermission(context)) return
            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                notificationId,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                return
            }
            try {
                NotificationManagerCompat.from(context).notify(notificationId, notification)
            } catch (_: SecurityException) {
                // Permission was revoked at runtime; skip system notification safely.
            }
        }
    }

    fun parseBookingDateTimeMillis(dateStr: String, timeSlot: String): Long? {
        val cleanDate = dateStr.trim()
        val cleanTime = timeSlot.trim().uppercase(Locale.US)
        if (cleanDate.isBlank() || cleanTime.isBlank()) return null
        val patterns = listOf(
            "yyyy-MM-dd hh:mm a",
            "yyyy-MM-dd h:mm a",
            "dd MMM yyyy hh:mm a",
            "yyyy-MM-dd HH:mm"
        )
        for (pattern in patterns) {
            val parsed = runCatching {
                SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }
                    .parse("$cleanDate $cleanTime")?.time
            }.getOrNull()
            if (parsed != null) return parsed
        }
        return null
    }

    /**
     * Schedules both 1-day-before (24h) and 2-hours-before reminders using Play-compliant
     * inexact alarms (setAndAllowWhileIdle) — no SCHEDULE_EXACT_ALARM permission required.
     */
    fun scheduleBookingReminders(context: Context, booking: Booking) {
        runCatching {
            ensureChannel(context)
            if (booking.status == BookingStatus.CANCELLED || booking.status == BookingStatus.COMPLETED) return
            val apptMillis = parseBookingDateTimeMillis(booking.date, booking.timeSlot) ?: return
            val now = System.currentTimeMillis()
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

            val oneDayBefore = apptMillis - ONE_DAY_MS
            if (oneDayBefore > now + 60_000L) {
                scheduleSingleAlarm(
                    context = context,
                    alarmManager = alarmManager,
                    requestCode = (booking.id.toInt() * 10) + 1,
                    triggerAtMillis = oneDayBefore,
                    title = "Appointment Tomorrow • ${booking.bookingRef}",
                    message = "Reminder: ${booking.serviceName} kal ${booking.timeSlot} baje Khushi Beauty Parlour me scheduled hai."
                )
            }

            val twoHoursBefore = apptMillis - TWO_HOURS_MS
            if (twoHoursBefore > now + 60_000L) {
                scheduleSingleAlarm(
                    context = context,
                    alarmManager = alarmManager,
                    requestCode = (booking.id.toInt() * 10) + 2,
                    triggerAtMillis = twoHoursBefore,
                    title = "Appointment in 2 Hours • ${booking.bookingRef}",
                    message = "Taiyaar ho jaiye! ${booking.serviceName} aaj ${booking.timeSlot} baje hai (${booking.staffName})."
                )
            }
        }
    }

    private fun scheduleSingleAlarm(
        context: Context,
        alarmManager: AlarmManager,
        requestCode: Int,
        triggerAtMillis: Long,
        title: String,
        message: String
    ) {
        val intent = Intent(context, AppointmentReminderReceiver::class.java).apply {
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_MESSAGE, message)
            putExtra(EXTRA_NOTIF_ID, requestCode)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        } else {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    /**
     * Pure helper returning active upcoming bookings with their 1-day-before & 2-hours-before reminder status.
     */
    fun computeUpcomingReminders(
        bookings: List<Booking>,
        nowMillis: Long = System.currentTimeMillis()
    ): List<UpcomingBookingReminder> {
        return bookings
            .filter {
                it.status == BookingStatus.CONFIRMED ||
                    it.status == BookingStatus.PENDING ||
                    it.status == BookingStatus.IN_PROGRESS
            }
            .mapNotNull { booking ->
                val apptMillis = parseBookingDateTimeMillis(booking.date, booking.timeSlot) ?: return@mapNotNull null
                val diffMs = apptMillis - nowMillis
                if (diffMs < -ONE_HOUR_MS) return@mapNotNull null
                val hoursLeft = (diffMs / ONE_HOUR_MS).coerceAtLeast(0L)
                val minsLeft = ((diffMs % ONE_HOUR_MS) / 60_000L).coerceAtLeast(0L)
                val (label, urgent, countdown) = when {
                    diffMs <= 0L -> Triple("Starting Now", true, "Service time has arrived")
                    diffMs <= TWO_HOURS_MS -> Triple(
                        "2 Hours Before Alert",
                        true,
                        if (hoursLeft > 0) "In ${hoursLeft}h ${minsLeft}m" else "In ${minsLeft} mins"
                    )
                    diffMs <= ONE_DAY_MS -> Triple(
                        "1 Day Before Alert",
                        false,
                        "In ${hoursLeft}h ${minsLeft}m • 2h alert auto-scheduled"
                    )
                    else -> {
                        val daysLeft = (diffMs / ONE_DAY_MS).coerceAtLeast(1L)
                        Triple(
                            "1 Day & 2 Hr Auto-Reminders Active",
                            false,
                            "In $daysLeft day${if (daysLeft == 1L) "" else "s"} (${booking.date})"
                        )
                    }
                }
                UpcomingBookingReminder(
                    booking = booking,
                    reminderLabel = label,
                    countdownLabel = countdown,
                    isUrgentTwoHourWindow = urgent,
                    appointmentTimeMillis = apptMillis
                )
            }
            .sortedBy { it.appointmentTimeMillis }
    }

    fun buildCustomerWhatsAppReminderMessage(booking: Booking, parlourName: String): String {
        return "Namaste ${booking.customerName}! Reminder from $parlourName: " +
            "Aapki ${booking.serviceName} booking (${booking.bookingRef}) ${booking.date} ko ${booking.timeSlot} baje scheduled hai " +
            "(Amount: ₹${booking.amount.toInt()}). Time par pahunchne ka request hai!"
    }

    fun openWhatsAppMessage(context: Context, rawPhone: String, message: String) {
        val digits = rawPhone.filter { it.isDigit() }
        val normalized = when {
            digits.length == 10 -> "91$digits"
            digits.length > 10 -> digits
            else -> "919410448040"
        }
        val encoded = runCatching { URLEncoder.encode(message, "UTF-8") }.getOrDefault(message)
        val uri = Uri.parse("https://wa.me/$normalized?text=$encoded")
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun buildParlourDirectionsUrl(
        parlourName: String,
        parlourAddress: String
    ): String {
        val cleanName = parlourName.trim().ifBlank { "Khushi Beauty Parlour" }
        val cleanAddress = parlourAddress.trim().ifBlank { "Hathras, Uttar Pradesh" }
        val destinationQuery = if (cleanAddress.contains(cleanName, ignoreCase = true)) {
            cleanAddress
        } else {
            "$cleanName, $cleanAddress"
        }
        val encodedDest = runCatching { URLEncoder.encode(destinationQuery, "UTF-8") }.getOrDefault(destinationQuery)
        return "https://www.google.com/maps/dir/?api=1&destination=$encodedDest&travelmode=driving"
    }

    fun openParlourDirections(
        context: Context,
        parlourName: String,
        parlourAddress: String,
        customMapsUrl: String = ""
    ): Boolean {
        val directionsUrl = if (
            customMapsUrl.trim().startsWith("https://www.google.com/maps/dir", ignoreCase = true)
        ) {
            customMapsUrl.trim()
        } else {
            buildParlourDirectionsUrl(parlourName, parlourAddress)
        }
        return openExternalUrl(context, directionsUrl)
    }

    fun openExternalUrl(context: Context, rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return false
        val normalized = if (
            trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("http://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun formatGoogleBusinessReviewText(
        customerName: String,
        rating: Int,
        serviceName: String,
        tags: List<String>,
        comment: String
    ): String {
        val cleanName = customerName.trim().ifBlank { "Customer" }
        val cleanService = serviceName.trim().ifBlank { "Parlour Service" }
        val cleanRating = rating.coerceIn(1, 5)
        val cleanComment = comment.trim()
        val cleanTags = tags.map { it.trim() }.filter { it.isNotBlank() }
        val feedbackBody = when {
            cleanComment.isNotBlank() && cleanTags.isNotEmpty() -> "$cleanComment (${cleanTags.joinToString(", ")})"
            cleanComment.isNotBlank() -> cleanComment
            cleanTags.isNotEmpty() -> cleanTags.joinToString(", ")
            else -> "Great experience at Khushi Beauty Parlour!"
        }
        return "$cleanName (${cleanRating}★ • $cleanService): $feedbackBody"
    }

    /**
     * Automatically forwards a submitted customer review directly to the configured Google Business
     * review link with zero extra permissions or confirmation dialogs, pre-copying the customer's
     * name and review text so it can be pasted in 1 tap.
     */
    fun forwardReviewDirectlyToGoogleBusiness(
        context: Context,
        reviewUrl: String,
        customerName: String,
        rating: Int,
        serviceName: String,
        tags: List<String>,
        comment: String
    ): Boolean {
        val targetUrl = reviewUrl.trim()
        if (targetUrl.isBlank()) return false
        val formattedReview = formatGoogleBusinessReviewText(
            customerName = customerName,
            rating = rating,
            serviceName = serviceName,
            tags = tags,
            comment = comment
        )
        runCatching {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText("Google Business Review", formattedReview))
        }
        return openExternalUrl(context, targetUrl)
    }

    fun formatShortTimestamp(now: Date = Date()): String {
        return SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(now)
    }
}

class AppointmentReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(ParlourNotificationHelper.EXTRA_TITLE)
            ?: "Khushi Beauty Parlour Reminder"
        val message = intent.getStringExtra(ParlourNotificationHelper.EXTRA_MESSAGE)
            ?: "Your beauty appointment is coming up soon!"
        val notifId = intent.getIntExtra(ParlourNotificationHelper.EXTRA_NOTIF_ID, 2001)
        ParlourNotificationHelper.showInstantNotification(context, notifId, title, message)
    }
}
