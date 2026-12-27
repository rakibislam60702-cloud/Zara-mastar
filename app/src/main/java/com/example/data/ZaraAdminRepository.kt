package com.example.data

import com.example.domain.ZaraAdminDomain
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * Strictly READ-ONLY Firebase Realtime Database repository for rakib-ai-keyboard.
 *
 * Reads ONLY from the three verified existing paths:
 * - /admin_config
 * - /devices
 * - /pending_payments
 *
 * Contains ZERO write, update, delete, push, or transaction operations.
 * Refuses to attach listeners unless the caller holds a verified authorized admin session.
 */
class ZaraAdminRepository(
    private val database: FirebaseDatabase,
    private val auth: FirebaseAuth = Firebase.auth
) {

    fun verifyAdminAuthorization(): AdminAuthStatus {
        val user = auth.currentUser
            ?: return AdminAuthStatus.Unauthorized("", "", "No active signed-in session.")
        val uid = user.uid
        val email = user.email.orEmpty()

        // Strictly reject Anonymous Auth as standalone admin authorization.
        if (user.isAnonymous) {
            return AdminAuthStatus.Unauthorized(
                email = AdminConstants.NOT_AVAILABLE,
                uid = uid,
                reason = "Anonymous Authentication alone is not accepted for admin authorization."
            )
        }

        return if (ZaraAdminDomain.isAuthorizedAdminEmail(email, user.isEmailVerified)) {
            AdminAuthStatus.Authorized
        } else {
            AdminAuthStatus.Unauthorized(
                email = email.ifBlank { AdminConstants.NOT_AVAILABLE },
                uid = uid,
                reason = "This account is not verified as the authorized Zara Master Admin. No database reads were attempted."
            )
        }
    }

    private fun isSessionAuthorized(): Boolean {
        val user = auth.currentUser ?: return false
        if (user.isAnonymous) return false
        return ZaraAdminDomain.isAuthorizedAdminEmail(user.email, user.isEmailVerified)
    }

    fun observeAdminConfig(): Flow<UiState<ReadOnlyAdminConfig>> = callbackFlow {
        if (!isSessionAuthorized()) {
            trySend(
                UiState.PermissionDenied(
                    "Read blocked: Authorized admin session required before accessing /${AdminConstants.PATH_ADMIN_CONFIG}."
                )
            )
            close()
            return@callbackFlow
        }

        trySend(UiState.Loading)
        val ref = database.getReference(AdminConstants.PATH_ADMIN_CONFIG)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (!snapshot.exists() || snapshot.value == null) {
                    trySend(UiState.Empty)
                    return
                }
                val flattened = ZaraAdminDomain.flattenRawMap(snapshot.value)
                if (flattened.isEmpty()) {
                    trySend(UiState.Empty)
                } else {
                    trySend(UiState.Success(ReadOnlyAdminConfig(rawFields = flattened)))
                }
            }

            override fun onCancelled(error: DatabaseError) {
                handleRtdbError(error, "/${AdminConstants.PATH_ADMIN_CONFIG}")
                if (error.code == DatabaseError.PERMISSION_DENIED) {
                    trySend(
                        UiState.PermissionDenied(
                            "Permission Denied by current Realtime Database Rules on /${AdminConstants.PATH_ADMIN_CONFIG}."
                        )
                    )
                } else {
                    trySend(UiState.Error("Failed to read /${AdminConstants.PATH_ADMIN_CONFIG}: ${error.message}"))
                }
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observeDevices(): Flow<UiState<List<ReadOnlyNodeEntry>>> =
        observeChildEntryList(AdminConstants.PATH_DEVICES)

    fun observePendingPayments(): Flow<UiState<List<ReadOnlyNodeEntry>>> =
        observeChildEntryList(AdminConstants.PATH_PENDING_PAYMENTS)

    private fun observeChildEntryList(path: String): Flow<UiState<List<ReadOnlyNodeEntry>>> = callbackFlow {
        if (!isSessionAuthorized()) {
            trySend(
                UiState.PermissionDenied(
                    "Read blocked: Authorized admin session required before accessing /$path."
                )
            )
            close()
            return@callbackFlow
        }

        trySend(UiState.Loading)
        val ref = database.getReference(path)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (!snapshot.exists() || !snapshot.hasChildren()) {
                    trySend(UiState.Empty)
                    return
                }
                val entries = snapshot.children.mapNotNull { child ->
                    val key = child.key ?: return@mapNotNull null
                    val fields = ZaraAdminDomain.flattenRawMap(child.value)
                    ReadOnlyNodeEntry(key = key, fields = fields)
                }
                if (entries.isEmpty()) {
                    trySend(UiState.Empty)
                } else {
                    trySend(UiState.Success(entries))
                }
            }

            override fun onCancelled(error: DatabaseError) {
                handleRtdbError(error, "/$path")
                if (error.code == DatabaseError.PERMISSION_DENIED) {
                    trySend(
                        UiState.PermissionDenied(
                            "Permission Denied by current Realtime Database Rules on /$path."
                        )
                    )
                } else {
                    trySend(UiState.Error("Failed to read /$path: ${error.message}"))
                }
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }
}
