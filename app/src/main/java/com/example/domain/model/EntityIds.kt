package com.example.domain.model

import java.util.Locale

/**
 * Generates consistent, readable unique IDs for Customers, Staff, Admin, and Super Admin.
 * Preserves existing Firestore keys when already formatted.
 */
fun Customer.displayUniqueId(): String {
    val cleanKey = customerKey.trim()
    if (cleanKey.startsWith("CUST-", ignoreCase = true) || cleanKey.startsWith("CUST_", ignoreCase = true)) {
        return cleanKey.uppercase(Locale.US).take(18)
    }
    return "CUST-${id.coerceAtLeast(1L).toString().padStart(4, '0')}"
}

fun StaffMember.displayUniqueId(): String {
    val cleanKey = staffKey.trim()
    if (cleanKey.startsWith("STAFF-", ignoreCase = true) || cleanKey.startsWith("STAFF_", ignoreCase = true)) {
        return cleanKey.uppercase(Locale.US).take(18)
    }
    return "STAFF-${id.coerceAtLeast(1L).toString().padStart(4, '0')}"
}

fun ParlourSettings.displayAdminId(): String {
    return adminKey.trim().ifBlank { "ADM-0001" }.uppercase(Locale.US)
}

fun ParlourSettings.displaySuperAdminId(): String {
    return superAdminKey.trim().ifBlank { "SADM-0001" }.uppercase(Locale.US)
}
