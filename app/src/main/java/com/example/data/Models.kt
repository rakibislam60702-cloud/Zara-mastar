package com.example.data

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data object Empty : UiState<Nothing>
    data class PermissionDenied(val message: String) : UiState<Nothing>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface AdminAuthStatus {
    data object Checking : AdminAuthStatus
    data object Authorized : AdminAuthStatus
    data class Unauthorized(val email: String, val uid: String, val reason: String) : AdminAuthStatus
}

/**
 * Raw key-value representation of an existing Firebase Realtime Database node.
 * Preserves actual database keys and values without inventing schema field names.
 */
data class ReadOnlyNodeEntry(
    val key: String,
    val fields: Map<String, String>
) {
    fun matchingPreview(query: String): Boolean {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return true
        if (key.lowercase().contains(q)) return true
        return fields.entries.any { (k, v) ->
            k.lowercase().contains(q) || v.lowercase().contains(q)
        }
    }
}

data class ReadOnlyAdminConfig(
    val rawFields: Map<String, String> = emptyMap()
)

data class ReadOnlyDashboardSummary(
    val totalDevicesText: String,
    val devicesCaption: String,
    val pendingPaymentsText: String,
    val pendingCaption: String,
    val adminConfigKeysText: String,
    val adminConfigCaption: String,
    val schemaPendingNote: String
)

object AdminConstants {
    const val BRAND_TITLE = "ZARA MASTER ADMIN"
    const val BRAND_DEVELOPER = "Rakib Official Developer"
    const val MASTER_ADMIN_EMAIL = "rakibul74348@gmail.com"
    const val FIREBASE_PROJECT_ID = "rakib-ai-keyboard"
    const val FIREBASE_APP_ID = "1:299579414302:android:1ad7ab7eef8bf3d8435b0f"
    const val RTDB_URL = "https://rakib-ai-keyboard-default-rtdb.firebaseio.com"

    // Strictly verified existing root paths — read-only
    const val PATH_ADMIN_CONFIG = "admin_config"
    const val PATH_DEVICES = "devices"
    const val PATH_PENDING_PAYMENTS = "pending_payments"

    const val NOT_AVAILABLE = "Not Available"
    const val PERMISSION_DENIED = "Permission Denied"
    const val NOT_LOADED = "Not Loaded"
    const val READ_ONLY_BADGE = "READ-ONLY MODE"
    const val READ_ONLY_REASON =
        "Write actions remain disabled until verified schema and Realtime Database Rules authorization are confirmed."
}
