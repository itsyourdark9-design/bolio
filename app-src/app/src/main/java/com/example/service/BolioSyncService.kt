package com.example.service

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import com.example.data.ChatRepository
import com.example.data.SettingsRepository
import com.example.data.model.CallSession
import com.example.data.model.CallStatus
import com.example.data.model.PublicUser
import com.example.data.model.RoomType
import com.example.data.model.UserPrivatePrefs
import com.example.util.NotificationHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class BolioSyncService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var observingUid: String? = null
    private var observationJob: Job? = null

    private val directoryByIdFlow = MutableStateFlow<Map<String, PublicUser>>(emptyMap())
    private val privatePrefsFlow = MutableStateFlow(UserPrivatePrefs())
    private val activeRingingNotifiedIds = mutableSetOf<String>()

    override fun onCreate() {
        super.onCreate()
        BolioAppState.isSyncServiceRunning = true
        NotificationHelper.ensureChannels(this)
        val notification = NotificationHelper.buildSyncServiceNotification(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NotificationHelper.SYNC_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(NotificationHelper.SYNC_NOTIFICATION_ID, notification)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
        if (uid.isNullOrBlank()) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (uid != observingUid || observationJob?.isActive != true) {
            startObservingForUser(uid)
        }
        return START_STICKY
    }

    private fun startObservingForUser(uid: String) {
        observingUid = uid
        observationJob?.cancel()

        val repository = ChatRepository(applicationContext)
        val settingsRepository = SettingsRepository(applicationContext)

        observationJob = serviceScope.launch {
            launch {
                repository.observeDirectoryUsers()
                    .catch { e -> if (e is CancellationException) throw e }
                    .collect { users ->
                        directoryByIdFlow.value = users.associateBy { it.userId }
                    }
            }

            launch {
                repository.observePrivatePrefs(uid)
                    .catch { e -> if (e is CancellationException) throw e }
                    .collect { prefs ->
                        privatePrefsFlow.value = prefs
                    }
            }

            // Messages watcher (works while closed / backgrounded / offline-reconnected)
            launch {
                combine(
                    repository.observeRooms(uid),
                    settingsRepository.settingsFlow,
                    privatePrefsFlow,
                    directoryByIdFlow
                ) { rooms, settings, prefs, dir ->
                    Quad(rooms, settings, prefs, dir)
                }
                    .catch { e -> if (e is CancellationException) throw e }
                    .collect { (rooms, settings, prefs, dir) ->
                        rooms.forEach { room ->
                            val isIncoming = room.lastMessageSenderId != uid &&
                                !room.lastMessageSenderId.isNullOrBlank()
                            val isVisible = BolioAppState.isAppInForeground &&
                                BolioAppState.activeRoomId == room.id
                            val isMuted = prefs.mutedRoomIds.contains(room.id) ||
                                prefs.archivedRoomIds.contains(room.id)
                            val canNotify = isIncoming &&
                                !isVisible &&
                                !isMuted &&
                                settings.notificationsEnabled

                            val shouldNotify = NotificationHelper.shouldNotifyForIncomingMessage(
                                context = applicationContext,
                                userId = uid,
                                roomId = room.id,
                                currentCount = room.messageCount,
                                canNotify = canNotify
                            )

                            if (shouldNotify) {
                                val senderName = room.lastMessageSender?.takeIf { it.isNotBlank() }
                                    ?: room.lastMessageSenderId?.let { dir[it]?.displayName }
                                    ?: room.resolvedTitle(uid, dir)
                                val title = if (room.roomType == RoomType.GROUP.name) {
                                    room.resolvedTitle(uid, dir)
                                } else {
                                    senderName
                                }
                                val body = NotificationHelper.formatInstagramMessageBody(
                                    senderName = senderName,
                                    rawMessage = room.lastMessageText
                                )
                                NotificationHelper.showMessageNotification(
                                    context = applicationContext,
                                    roomId = room.id,
                                    title = title,
                                    body = body,
                                    soundEnabled = settings.notificationSoundEnabled,
                                    vibrationEnabled = settings.vibrationEnabled,
                                    messageCount = room.messageCount
                                )
                            }
                        }
                    }
            }

            // Incoming call watcher (works even when app is closed / backgrounded)
            launch {
                combine(
                    repository.observeIncomingCalls(uid),
                    settingsRepository.settingsFlow
                ) { calls, settings ->
                    calls to settings
                }
                    .catch { e -> if (e is CancellationException) throw e }
                    .collect { (incomingCalls, settings) ->
                        val activeCallId = BolioAppState.activeCallId
                        val ringingCall: CallSession? = incomingCalls.firstOrNull {
                            it.status == CallStatus.RINGING.name &&
                                !it.offerSdp.isNullOrBlank() &&
                                it.id != activeCallId
                        }

                        if (ringingCall != null) {
                            activeRingingNotifiedIds.add(ringingCall.id)
                            NotificationHelper.showIncomingCallNotification(
                                context = applicationContext,
                                callId = ringingCall.id,
                                callerName = ringingCall.callerName,
                                isVideo = ringingCall.isVideo(),
                                soundEnabled = settings.callRingtoneEnabled,
                                postSystemNotification = !BolioAppState.isAppInForeground
                            )
                        } else {
                            val activeIds = incomingCalls
                                .filter { it.status == CallStatus.RINGING.name }
                                .map { it.id }
                                .toSet()
                            val staleIds = activeRingingNotifiedIds.filter { !activeIds.contains(it) }
                            staleIds.forEach { callId ->
                                NotificationHelper.cancelIncomingCallNotification(applicationContext, callId)
                                activeRingingNotifiedIds.remove(callId)
                            }
                        }
                    }
            }
        }
    }

    override fun onDestroy() {
        BolioAppState.isSyncServiceRunning = false
        observationJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private data class Quad<A, B, C, D>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D
    )
}
