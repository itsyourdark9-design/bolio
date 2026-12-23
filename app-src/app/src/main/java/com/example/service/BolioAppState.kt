package com.example.service

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

object BolioAppState {
    @Volatile
    var isAppInForeground: Boolean = false

    @Volatile
    var activeRoomId: String? = null

    @Volatile
    var isSyncServiceRunning: Boolean = false

    @Volatile
    var activeCallId: String? = null

    fun startSyncServiceIfSignedIn(context: Context) {
        val user = runCatching { Firebase.auth.currentUser }.getOrNull() ?: return
        if (user.uid.isBlank()) return
        val appCtx = context.applicationContext
        val intent = Intent(appCtx, BolioSyncService::class.java)
        runCatching {
            ContextCompat.startForegroundService(appCtx, intent)
        }
    }

    fun stopSyncService(context: Context) {
        val appCtx = context.applicationContext
        runCatching {
            appCtx.stopService(Intent(appCtx, BolioSyncService::class.java))
        }
        isSyncServiceRunning = false
    }
}
