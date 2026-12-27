package com.example.data

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DatabaseError
import org.json.JSONObject

enum class OperationType(val value: String) {
    READ("read")
}

/**
 * Structured error logger for Read-Only Firebase Realtime Database operations.
 * Kept in the existing file to avoid deleting legacy workspace files while removing
 * all Cloud Firestore SDK imports.
 */
fun handleRtdbError(
    error: DatabaseError,
    path: String
): String = logDatabaseFailure(
    message = "${error.code}: ${error.message}",
    path = path
)

fun handleRtdbException(
    exception: Throwable,
    path: String
): String = logDatabaseFailure(
    message = exception.message ?: exception.toString(),
    path = path
)

private fun logDatabaseFailure(message: String, path: String): String {
    val currentUser = try {
        FirebaseAuth.getInstance().currentUser
    } catch (_: Exception) {
        null
    }

    val payload = JSONObject().apply {
        put("error", message)
        put("operationType", OperationType.READ.value)
        put("path", path)
        put("authenticated", currentUser != null)
        put("uid", currentUser?.uid)
        put("emailVerified", currentUser?.isEmailVerified)
    }.toString()

    try {
        Log.e("RtdbReadOnlyError", payload)
    } catch (_: Exception) {
        // Safe during local JVM unit tests
    }
    return payload
}
