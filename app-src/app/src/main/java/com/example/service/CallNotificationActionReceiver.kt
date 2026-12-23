package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.RemoteInput
import com.example.data.ChatRepository
import com.example.data.model.CallStatus
import com.example.util.NotificationHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class CallNotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        when (intent.action) {
            NotificationHelper.ACTION_DECLINE_CALL -> {
                val callId = intent.getStringExtra(NotificationHelper.EXTRA_CALL_ID) ?: return
                NotificationHelper.cancelIncomingCallNotification(appContext, callId)
                val pendingResult = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        ChatRepository(appContext).updateCallStatus(callId, CallStatus.DECLINED)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            NotificationHelper.ACTION_MARK_READ -> {
                val roomId = intent.getStringExtra(NotificationHelper.EXTRA_ROOM_ID) ?: return
                val messageCount = intent.getLongExtra(NotificationHelper.EXTRA_MESSAGE_COUNT, 0L)
                val user = runCatching { Firebase.auth.currentUser }.getOrNull()
                NotificationHelper.cancelMessageNotification(appContext, roomId)
                if (user == null || messageCount <= 0L) return
                val pendingResult = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        ChatRepository(appContext).markRoomAsRead(roomId, user.uid, messageCount)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            NotificationHelper.ACTION_REPLY_MESSAGE -> {
                val roomId = intent.getStringExtra(NotificationHelper.EXTRA_ROOM_ID) ?: return
                val messageCount = intent.getLongExtra(NotificationHelper.EXTRA_MESSAGE_COUNT, 0L)
                val replyText = RemoteInput.getResultsFromIntent(intent)
                    ?.getCharSequence(NotificationHelper.KEY_TEXT_REPLY)
                    ?.toString()
                    ?.trim()
                    .orEmpty()
                val user = runCatching { Firebase.auth.currentUser }.getOrNull()
                if (replyText.isBlank() || user == null) {
                    NotificationHelper.cancelMessageNotification(appContext, roomId)
                    return
                }
                val pendingResult = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        val repo = ChatRepository(appContext)
                        val senderName = ChatRepository.resolveDisplayName(user)
                        val result = repo.sendMessage(
                            roomId = roomId,
                            currentUserId = user.uid,
                            currentUserName = senderName,
                            text = replyText,
                            currentMessageCount = messageCount
                        )
                        if (result.isSuccess) {
                            NotificationHelper.setLastNotifiedMessageCount(
                                appContext,
                                user.uid,
                                roomId,
                                messageCount + 1L
                            )
                            NotificationHelper.showReplySentNotification(appContext, roomId, replyText)
                        } else {
                            NotificationHelper.cancelMessageNotification(appContext, roomId)
                        }
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }
}
