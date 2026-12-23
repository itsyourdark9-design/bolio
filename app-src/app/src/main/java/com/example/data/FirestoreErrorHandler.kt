package com.example.data

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestoreException

class FirestoreOperationException(
    message: String,
    cause: Throwable? = null
) : Exception(message, cause)

fun handleFirestoreError(
    error: Exception,
    operation: String,
    userId: String? = null
): FirestoreOperationException {
    val firestoreCode = (error as? FirebaseFirestoreException)?.code
    val logMessage = buildString {
        append("Firestore failure during [$operation]")
        if (!userId.isNullOrBlank()) append(" user=$userId")
        if (firestoreCode != null) append(" code=$firestoreCode")
        append(": ${error.message}")
    }
    Log.e("BolioFirestore", logMessage, error)

    val friendlyMessage = when (firestoreCode) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "You do not have permission for this action."
        FirebaseFirestoreException.Code.UNAVAILABLE ->
            "Network unavailable. Your changes will sync when back online."
        FirebaseFirestoreException.Code.NOT_FOUND ->
            "That chat room or record was not found."
        FirebaseFirestoreException.Code.FAILED_PRECONDITION ->
            "This action could not be completed right now."
        else -> error.localizedMessage ?: "Something went wrong while talking to the chat server."
    }
    return FirestoreOperationException(friendlyMessage, error)
}
