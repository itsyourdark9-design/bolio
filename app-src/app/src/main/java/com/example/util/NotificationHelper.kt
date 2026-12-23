package com.example.util

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.service.CallNotificationActionReceiver

object NotificationHelper {

    const val EXTRA_ROOM_ID = "extra_room_id"
    const val EXTRA_MESSAGE_COUNT = "extra_message_count"
    const val EXTRA_CALL_ID = "extra_call_id"
    const val EXTRA_CALL_ACTION = "extra_call_action"
    const val ACTION_ACCEPT_CALL = "ACCEPT"
    const val ACTION_DECLINE_CALL = "DECLINE"
    const val ACTION_REPLY_MESSAGE = "com.example.ACTION_REPLY_MESSAGE"
    const val ACTION_MARK_READ = "com.example.ACTION_MARK_READ"
    const val KEY_TEXT_REPLY = "key_text_reply"

    const val SYNC_NOTIFICATION_ID = 41001

    private const val CHANNEL_MESSAGES_SOUND = "bolio_messages_sound_v2"
    private const val CHANNEL_MESSAGES_SILENT = "bolio_messages_silent_v2"
    private const val CHANNEL_CALLS = "bolio_calls_v2"
    private const val CHANNEL_SYNC = "bolio_sync_v2"

    private const val PREFS_NAME = "bolio_notif_prefs"

    @Volatile
    private var activeRingtone: Ringtone? = null

    @Volatile
    private var activeRingingCallId: String? = null

    private val notifiedCallIds = LinkedHashSet<String>()

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val msgSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val msgAudioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val soundChannel = NotificationChannel(
            CHANNEL_MESSAGES_SOUND,
            "Messages",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Incoming chat messages with sound and alerts"
            setSound(msgSoundUri, msgAudioAttrs)
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 180, 90, 180)
        }

        val silentChannel = NotificationChannel(
            CHANNEL_MESSAGES_SILENT,
            "Messages (Silent)",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Incoming chat messages without sound"
            setSound(null, null)
            enableVibration(false)
        }

        // Silent on the channel itself so our single Ringtone instance controls ringing cleanly
        // with zero double-ringtone overlap on any Android device.
        val callsChannel = NotificationChannel(
            CHANNEL_CALLS,
            "Voice & Video Calls",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Incoming voice and video call alerts"
            setSound(null, null)
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 450, 280, 450)
        }

        val syncChannel = NotificationChannel(
            CHANNEL_SYNC,
            "Background Connection",
            NotificationManager.IMPORTANCE_MIN
        ).apply {
            description = "Keeps Bolio connected for messages and incoming calls"
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
        }

        manager.createNotificationChannels(
            listOf(soundChannel, silentChannel, callsChannel, syncChannel)
        )
    }

    fun buildSyncServiceNotification(context: Context): Notification {
        ensureChannels(context)
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            SYNC_NOTIFICATION_ID,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(context, CHANNEL_SYNC)
            .setSmallIcon(R.drawable.ic_notification_bolio)
            .setContentTitle("Bolio")
            .setContentText("Connected for messages & calls")
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setOngoing(true)
            .setSilent(true)
            .setShowWhen(false)
            .setContentIntent(pi)
            .build()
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

    fun formatInstagramMessageBody(senderName: String, rawMessage: String?): String {
        val who = senderName.trim().ifBlank { "Someone" }
        val text = rawMessage?.trim().orEmpty()
        return when {
            text.isBlank() || text == "New message" -> "$who sent a message"
            text == "Photo" -> "$who sent a photo"
            text.startsWith("Photo:") -> "$who sent a photo: ${text.removePrefix("Photo:").trim()}"
            text == "Voice message" -> "$who sent a voice message"
            text.startsWith("Poll:") -> "$who sent a poll: ${text.removePrefix("Poll:").trim()}"
            else -> "$who sent $text"
        }
    }

    fun showMessageNotification(
        context: Context,
        roomId: String,
        title: String,
        body: String,
        soundEnabled: Boolean,
        vibrationEnabled: Boolean,
        messageCount: Long = 0L
    ) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_ROOM_ID, roomId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            roomId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val replyIntent = Intent(context, CallNotificationActionReceiver::class.java).apply {
            action = ACTION_REPLY_MESSAGE
            putExtra(EXTRA_ROOM_ID, roomId)
            putExtra(EXTRA_MESSAGE_COUNT, messageCount)
        }
        val replyFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val replyPendingIntent = PendingIntent.getBroadcast(
            context,
            (roomId + "_reply").hashCode(),
            replyIntent,
            replyFlags
        )
        val remoteInput = RemoteInput.Builder(KEY_TEXT_REPLY)
            .setLabel("Reply…")
            .build()
        val replyAction = NotificationCompat.Action.Builder(0, "Reply", replyPendingIntent)
            .addRemoteInput(remoteInput)
            .setAllowGeneratedReplies(true)
            .build()

        val markReadIntent = Intent(context, CallNotificationActionReceiver::class.java).apply {
            action = ACTION_MARK_READ
            putExtra(EXTRA_ROOM_ID, roomId)
            putExtra(EXTRA_MESSAGE_COUNT, messageCount)
        }
        val markReadPendingIntent = PendingIntent.getBroadcast(
            context,
            (roomId + "_read").hashCode(),
            markReadIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val markReadAction = NotificationCompat.Action.Builder(0, "Mark as Read", markReadPendingIntent)
            .build()

        val channelId = if (soundEnabled) CHANNEL_MESSAGES_SOUND else CHANNEL_MESSAGES_SILENT
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification_bolio)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(if (soundEnabled) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .addAction(replyAction)
            .addAction(markReadAction)

        if (!soundEnabled) {
            builder.setSilent(true)
        }
        if (vibrationEnabled) {
            builder.setVibrate(longArrayOf(0, 180, 90, 180))
        }

        try {
            NotificationManagerCompat.from(context).notify(roomId.hashCode(), builder.build())
        } catch (_: SecurityException) {
        }
    }

    fun cancelMessageNotification(context: Context, roomId: String) {
        if (roomId.isBlank()) return
        try {
            NotificationManagerCompat.from(context).cancel(roomId.hashCode())
        } catch (_: Exception) {
        }
    }

    fun showReplySentNotification(context: Context, roomId: String, replyText: String) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return
        val builder = NotificationCompat.Builder(context, CHANNEL_MESSAGES_SILENT)
            .setSmallIcon(R.drawable.ic_notification_bolio)
            .setContentTitle("Reply sent")
            .setContentText(replyText)
            .setSilent(true)
            .setAutoCancel(true)
            .setTimeoutAfter(2_500L)
        try {
            NotificationManagerCompat.from(context).notify(roomId.hashCode(), builder.build())
        } catch (_: SecurityException) {
        }
    }

    @Synchronized
    fun showIncomingCallNotification(
        context: Context,
        callId: String,
        callerName: String,
        isVideo: Boolean,
        soundEnabled: Boolean,
        postSystemNotification: Boolean = true
    ) {
        ensureChannels(context)
        val alreadyNotified = notifiedCallIds.contains(callId)
        if (!alreadyNotified) {
            notifiedCallIds.add(callId)
            if (notifiedCallIds.size > 50) {
                val first = notifiedCallIds.firstOrNull()
                if (first != null) notifiedCallIds.remove(first)
            }
        }

        if (postSystemNotification && !alreadyNotified && hasNotificationPermission(context)) {
            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_CALL_ID, callId)
            }
            val openPendingIntent = PendingIntent.getActivity(
                context,
                callId.hashCode(),
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val acceptIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_CALL_ID, callId)
                putExtra(EXTRA_CALL_ACTION, ACTION_ACCEPT_CALL)
            }
            val acceptPendingIntent = PendingIntent.getActivity(
                context,
                (callId + "_accept").hashCode(),
                acceptIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val declineIntent = Intent(context, CallNotificationActionReceiver::class.java).apply {
                action = ACTION_DECLINE_CALL
                putExtra(EXTRA_CALL_ID, callId)
            }
            val declinePendingIntent = PendingIntent.getBroadcast(
                context,
                (callId + "_decline").hashCode(),
                declineIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val label = if (isVideo) {
                "$callerName started a video call"
            } else {
                "$callerName is calling you"
            }

            val builder = NotificationCompat.Builder(context, CHANNEL_CALLS)
                .setSmallIcon(R.drawable.ic_notification_bolio)
                .setContentTitle(callerName)
                .setContentText(label)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_CALL)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setAutoCancel(true)
                .setContentIntent(openPendingIntent)
                .setFullScreenIntent(openPendingIntent, true)
                .addAction(0, "Decline", declinePendingIntent)
                .addAction(0, "Answer", acceptPendingIntent)

            try {
                NotificationManagerCompat.from(context).notify(callId.hashCode(), builder.build())
            } catch (_: SecurityException) {
            }
        }

        if (soundEnabled) {
            startCallRingtone(context, callId)
        }
    }

    @Synchronized
    fun cancelIncomingCallNotification(context: Context, callId: String?) {
        stopCallRingtone()
        if (!callId.isNullOrBlank()) {
            try {
                NotificationManagerCompat.from(context).cancel(callId.hashCode())
            } catch (_: Exception) {
            }
        }
    }

    fun setCustomRingtoneUri(context: Context, uriString: String?) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().apply {
            if (uriString.isNullOrBlank()) remove("custom_ringtone_uri")
            else putString("custom_ringtone_uri", uriString)
        }.apply()
    }

    fun getCustomRingtoneUri(context: Context): String? {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString("custom_ringtone_uri", null)
            ?.takeIf { it.isNotBlank() }
    }

    @Synchronized
    fun startCallRingtone(context: Context, callId: String? = null) {
        try {
            if (activeRingtone?.isPlaying == true && (callId == null || activeRingingCallId == callId)) {
                return
            }
            stopCallRingtone()
            val customUri = getCustomRingtoneUri(context)?.let { runCatching { Uri.parse(it) }.getOrNull() }
            val fallbackUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                ?: return
            val ringtone = (customUri?.let {
                runCatching { RingtoneManager.getRingtone(context.applicationContext, it) }.getOrNull()
            }) ?: RingtoneManager.getRingtone(context.applicationContext, fallbackUri)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                ringtone?.isLooping = true
            }
            ringtone?.play()
            activeRingtone = ringtone
            activeRingingCallId = callId
        } catch (_: Exception) {
        }
    }

    @Synchronized
    fun stopCallRingtone() {
        try {
            activeRingtone?.stop()
        } catch (_: Exception) {
        } finally {
            activeRingtone = null
            activeRingingCallId = null
        }
    }

    fun getLastNotifiedMessageCount(context: Context, userId: String, roomId: String): Long? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val key = "msg_count_${userId}_$roomId"
        return if (prefs.contains(key)) prefs.getLong(key, 0L) else null
    }

    fun setLastNotifiedMessageCount(context: Context, userId: String, roomId: String, count: Long) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong("msg_count_${userId}_$roomId", count)
            .apply()
    }

    @Synchronized
    fun shouldNotifyForIncomingMessage(
        context: Context,
        userId: String,
        roomId: String,
        currentCount: Long,
        canNotify: Boolean
    ): Boolean {
        val prev = getLastNotifiedMessageCount(context, userId, roomId)
        if (prev == null) {
            setLastNotifiedMessageCount(context, userId, roomId, currentCount)
            return false
        }
        if (currentCount <= prev) {
            if (currentCount < prev) {
                setLastNotifiedMessageCount(context, userId, roomId, currentCount)
            }
            return false
        }
        setLastNotifiedMessageCount(context, userId, roomId, currentCount)
        return canNotify
    }

    fun saveCallDuration(context: Context, callId: String, seconds: Int) {
        if (callId.isBlank() || callId == "pending" || seconds <= 0) return
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt("call_dur_$callId", seconds)
            .apply()
    }

    fun getCallDuration(context: Context, callId: String): Int {
        if (callId.isBlank()) return 0
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt("call_dur_$callId", 0)
    }
}
