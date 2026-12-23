package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DateRange
import com.example.ui.icons.Logout
import com.example.ui.icons.VolumeUp
import com.example.ui.icons.AutoAwesome
import com.example.ui.icons.ChevronRight
import com.example.ui.icons.DarkMode
import com.example.ui.icons.DoneAll
import com.example.ui.icons.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import com.example.ui.icons.NotificationsActive
import com.example.ui.icons.PhoneInTalk
import androidx.compose.material.icons.rounded.Refresh
import com.example.ui.icons.Shield
import androidx.compose.material.icons.rounded.Star
import com.example.ui.icons.SystemUpdate
import com.example.ui.icons.Vibration
import com.example.ui.icons.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material.icons.rounded.Close
import com.example.ui.icons.PersonRemove
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.BuildConfig
import com.example.data.AppSettings
import com.example.data.ThemeMode
import com.example.data.model.AppUpdateInfo
import com.example.data.model.PublicUser
import com.example.ui.components.SegmentedPillBar
import com.example.ui.components.UserAvatar
import com.example.ui.components.UserBadgePillRow
import com.example.ui.components.UserNameWithBadges
import com.example.util.NotificationHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    displayName: String,
    email: String?,
    photoUrl: String?,
    avatarBase64: String?,
    statusMessage: String,
    handle: String? = null,
    userBadges: List<String> = emptyList(),
    dateOfBirthIso: String? = null,
    hiddenUsers: List<PublicUser> = emptyList(),
    settings: AppSettings,
    availableUpdate: AppUpdateInfo?,
    isCheckingUpdates: Boolean,
    showBackButton: Boolean = false,
    onBack: () -> Unit,
    onOpenEditProfile: () -> Unit,
    onOpenStarredMessages: () -> Unit,
    onUpdateBirthday: (String) -> Unit = {},
    onUnhideUser: (PublicUser) -> Unit = {},
    onCustomRingtoneChange: (String?, String?) -> Unit = { _, _ -> },
    onCheckForUpdates: () -> Unit,
    onOpenWhatsNew: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onNotificationsEnabledChange: (Boolean) -> Unit,
    onNotificationSoundChange: (Boolean) -> Unit,
    onVibrationChange: (Boolean) -> Unit,
    onCallRingtoneChange: (Boolean) -> Unit,
    onShowOnlineStatusChange: (Boolean) -> Unit,
    onReadReceiptsChange: (Boolean) -> Unit,
    onTypingIndicatorsChange: (Boolean) -> Unit,
    onSignOut: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasNotifPermission by remember {
        mutableStateOf(NotificationHelper.hasNotificationPermission(context))
    }
    var isIgnoringBatteryOpt by remember {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        mutableStateOf(pm?.isIgnoringBatteryOptimizations(context.packageName) == true)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotifPermission = NotificationHelper.hasNotificationPermission(context)
                val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
                isIgnoringBatteryOpt = pm?.isIgnoringBatteryOptimizations(context.packageName) == true
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
    }

    val ringtonePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val data = result.data
            @Suppress("DEPRECATION")
            val pickedUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            if (pickedUri == null) {
                onCustomRingtoneChange(null, null)
            } else {
                val title = runCatching {
                    RingtoneManager.getRingtone(context, pickedUri)?.getTitle(context)
                }.getOrNull()?.takeIf { it.isNotBlank() } ?: "Custom ringtone"
                onCustomRingtoneChange(pickedUri.toString(), title)
            }
        }
    }

    var showHiddenUsersSheet by remember { mutableStateOf(false) }
    var showBirthdayPicker by remember { mutableStateOf(false) }
    val initialDobMillis = remember(dateOfBirthIso) {
        parseIsoDateToUtcMillis(dateOfBirthIso)
    }
    val todayUtcEndMillis = remember {
        Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
    }
    val currentYear = remember {
        Calendar.getInstance(TimeZone.getTimeZone("UTC")).get(Calendar.YEAR)
    }

    if (showBirthdayPicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialDobMillis,
            yearRange = 1900..currentYear,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis <= todayUtcEndMillis
                override fun isSelectableYear(year: Int): Boolean = year in 1900..currentYear
            }
        )
        DatePickerDialog(
            onDismissRequest = { showBirthdayPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            onUpdateBirthday(formatUtcMillisToIso(millis))
                        }
                        showBirthdayPicker = false
                    },
                    modifier = Modifier.testTag("settings_dob_confirm_button")
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBirthdayPicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showHiddenUsersSheet) {
        ModalBottomSheet(onDismissRequest = { showHiddenUsersSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Hidden Users",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                if (hiddenUsers.isEmpty()) {
                    Text(
                        text = "No hidden users. Long-press a direct chat on Home or a friend on Friends to hide someone.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    hiddenUsers.forEach { user ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                UserAvatar(
                                    displayName = user.displayName,
                                    photoUrl = user.photoUrl,
                                    avatarBase64 = user.avatarBase64,
                                    size = 40.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    UserNameWithBadges(
                                        name = user.displayName,
                                        rawBadges = user.badges,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        badgeSize = 14.dp
                                    )
                                    if (!user.handle.isNullOrBlank()) {
                                        Text(
                                            text = "@${user.handle}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                FilledTonalButton(
                                    onClick = { onUnhideUser(user) },
                                    modifier = Modifier.testTag("unhide_user_${user.userId}")
                                ) {
                                    Text("Unhide")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Centered Bolio Profile Hero
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onOpenEditProfile)
                ) {
                    UserAvatar(
                        displayName = displayName,
                        photoUrl = photoUrl,
                        avatarBase64 = avatarBase64,
                        size = 86.dp,
                        showOnlineDot = settings.showOnlineStatus
                    )
                }

                UserNameWithBadges(
                    name = displayName,
                    rawBadges = userBadges,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    badgeSize = 20.dp
                )
                UserBadgePillRow(rawBadges = userBadges)

                if (!handle.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        shape = CircleShape
                    ) {
                        Text(
                            text = "@$handle",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }

                Text(
                    text = buildString {
                        append(statusMessage.ifBlank { "Available on Bolio" })
                        if (!email.isNullOrBlank()) {
                            append(" • ")
                            append(email)
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                OutlinedButton(
                    onClick = onOpenEditProfile,
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .padding(top = 4.dp)
                        .testTag("settings_profile_card")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Edit Profile",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Privacy & Activity
            SettingsSectionHeader("Privacy & Security")
            SettingsGroupCard {
                SettingsToggleRow(
                    icon = Icons.Rounded.Visibility,
                    title = "Show Online Status",
                    subtitle = "Let friends see when you are active now",
                    checked = settings.showOnlineStatus,
                    onCheckedChange = onShowOnlineStatusChange,
                    testTag = "toggle_online_status"
                )
                GroupRowDivider()
                SettingsToggleRow(
                    icon = Icons.Rounded.DoneAll,
                    title = "Read Receipts",
                    subtitle = "Show Seen checkmarks in conversations",
                    checked = settings.readReceiptsEnabled,
                    onCheckedChange = onReadReceiptsChange,
                    testTag = "toggle_read_receipts"
                )
                GroupRowDivider()
                SettingsToggleRow(
                    icon = Icons.Rounded.Lock,
                    title = "Typing Indicators",
                    subtitle = "Show live typing indicator while composing",
                    checked = settings.typingIndicatorsEnabled,
                    onCheckedChange = onTypingIndicatorsChange,
                    testTag = "toggle_typing_indicators"
                )
                GroupRowDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showBirthdayPicker = true }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("settings_edit_birthday_row"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SettingsIconBadge(icon = Icons.Rounded.DateRange, enabled = true)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Private Birthday",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = formatIsoToDisplayDate(dateOfBirthIso) ?: "Tap to add your date of birth",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "Edit birthday",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                GroupRowDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showHiddenUsersSheet = true }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("settings_hidden_users_row"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SettingsIconBadge(icon = Icons.Rounded.PersonRemove, enabled = true)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Hidden Users",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = when (hiddenUsers.size) {
                                0 -> "No hidden users"
                                1 -> "1 hidden user • Tap to manage"
                                else -> "${hiddenUsers.size} hidden users • Tap to manage"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "Manage hidden users",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Notifications & Sound
            SettingsSectionHeader("Notifications")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Phone notifications blocked",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Allow alerts for incoming Bolio messages and calls.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledTonalButton(
                            onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                        ) {
                            Text("Allow")
                        }
                    }
                }
            }

            SettingsGroupCard {
                SettingsToggleRow(
                    icon = Icons.Rounded.Notifications,
                    title = "Message Notifications",
                    subtitle = "Messages, groups & alerts",
                    checked = settings.notificationsEnabled,
                    onCheckedChange = onNotificationsEnabledChange,
                    testTag = "toggle_notifications"
                )
                GroupRowDivider()
                SettingsToggleRow(
                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                    title = "Notification Sound",
                    subtitle = "Play default alert tone for incoming messages",
                    checked = settings.notificationSoundEnabled,
                    enabled = settings.notificationsEnabled,
                    onCheckedChange = onNotificationSoundChange,
                    testTag = "toggle_notification_sound"
                )
                GroupRowDivider()
                SettingsToggleRow(
                    icon = Icons.Rounded.Vibration,
                    title = "Vibrate",
                    subtitle = "Haptic pulse on new messages",
                    checked = settings.vibrationEnabled,
                    enabled = settings.notificationsEnabled,
                    onCheckedChange = onVibrationChange,
                    testTag = "toggle_vibration"
                )
                GroupRowDivider()
                SettingsToggleRow(
                    icon = Icons.Rounded.PhoneInTalk,
                    title = "Incoming Call Ringtone",
                    subtitle = "Ring out loud for voice and video calls",
                    checked = settings.callRingtoneEnabled,
                    onCheckedChange = onCallRingtoneChange,
                    testTag = "toggle_call_ringtone"
                )
                GroupRowDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = settings.callRingtoneEnabled) {
                            val existing = settings.customRingtoneUri?.let { runCatching { Uri.parse(it) }.getOrNull() }
                            val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_RINGTONE)
                                putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Choose Bolio Ringtone")
                                putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                                putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                                putExtra(
                                    RingtoneManager.EXTRA_RINGTONE_EXISTING_URI,
                                    existing ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                                )
                            }
                            runCatching { ringtonePickerLauncher.launch(intent) }.onFailure {
                                Toast.makeText(context, "Unable to open ringtone picker", Toast.LENGTH_SHORT).show()
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("settings_custom_ringtone_row"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SettingsIconBadge(icon = Icons.AutoMirrored.Rounded.VolumeUp, enabled = settings.callRingtoneEnabled)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Custom Call Ringtone",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (settings.callRingtoneEnabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = settings.customRingtoneTitle ?: "System default ringtone",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (!settings.customRingtoneUri.isNullOrBlank()) {
                        IconButton(
                            onClick = { onCustomRingtoneChange(null, null) },
                            modifier = Modifier.testTag("reset_custom_ringtone_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Reset ringtone to default",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Choose custom ringtone",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                GroupRowDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            val opened = runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                )
                                true
                            }.getOrElse {
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                            data = Uri.fromParts("package", context.packageName, null)
                                        }
                                    )
                                    true
                                }.getOrDefault(false)
                            }
                            if (!opened) {
                                Toast.makeText(context, "Open Settings → Apps → Bolio → Battery", Toast.LENGTH_SHORT).show()
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("battery_optimization_helper_row"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SettingsIconBadge(icon = Icons.Rounded.Shield, enabled = true)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Keep calls reliable",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (isIgnoringBatteryOpt) {
                                "Unrestricted battery enabled • Alerts stay active"
                            } else {
                                "Allow unrestricted battery so calls ring while asleep"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "Open battery optimization settings",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Appearance
            SettingsSectionHeader("Appearance")
            SettingsGroupCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SettingsIconBadge(icon = Icons.Rounded.DarkMode, enabled = true)
                        Column {
                            Text(
                                text = "App Theme",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Light, Dark & System Mode",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    SegmentedPillBar(
                        options = listOf(
                            ThemeMode.SYSTEM to "System",
                            ThemeMode.LIGHT to "Light",
                            ThemeMode.DARK to "Dark"
                        ),
                        selected = settings.themeMode,
                        onSelect = onThemeModeChange
                    )
                }
            }

            // Library
            SettingsSectionHeader("Saved Library")
            SettingsGroupCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenStarredMessages)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SettingsIconBadge(icon = Icons.Rounded.Star, enabled = true)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Starred Messages",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Bookmarked messages across all chats",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Help & Updates
            SettingsSectionHeader("Help & About")
            if (availableUpdate != null) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Update available: v${availableUpdate.versionName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Build ${availableUpdate.versionCode}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        if (availableUpdate.releaseNotes.isNotBlank()) {
                            Text(
                                text = availableUpdate.releaseNotes,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (availableUpdate.downloadUrl.isNotBlank()) {
                            Button(
                                onClick = {
                                    runCatching {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(availableUpdate.downloadUrl))
                                        context.startActivity(intent)
                                    }.onFailure {
                                        Toast.makeText(context, "Could not open download link", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("settings_download_update_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Download APK")
                            }
                        }
                    }
                }
            }

            SettingsGroupCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SettingsIconBadge(icon = Icons.Rounded.Info, enabled = true)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Bolio v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (availableUpdate != null) {
                                "Build ${BuildConfig.VERSION_CODE} • Newer release v${availableUpdate.versionName} available"
                            } else {
                                "Build ${BuildConfig.VERSION_CODE} • Connect Beyond Words"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                GroupRowDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = onCheckForUpdates,
                        enabled = !isCheckingUpdates,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("settings_check_updates_button")
                    ) {
                        if (isCheckingUpdates) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isCheckingUpdates) "Checking…" else "Check Updates")
                    }
                    OutlinedButton(
                        onClick = onOpenWhatsNew,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("settings_whats_new_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("What's New")
                    }
                }
            }

            OutlinedButton(
                onClick = onSignOut,
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("settings_sign_out_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sign out of Google")
            }

            Text(
                text = "BOLIO • Connect Beyond Words",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            )
        }
    }
}

private fun parseIsoDateToUtcMillis(iso: String?): Long? {
    if (iso.isNullOrBlank()) return null
    return runCatching {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
            isLenient = false
        }
        fmt.parse(iso.trim())?.time
    }.getOrNull()
}

private fun formatUtcMillisToIso(utcMillis: Long): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    return fmt.format(Date(utcMillis))
}

private fun formatIsoToDisplayDate(iso: String?): String? {
    val millis = parseIsoDateToUtcMillis(iso) ?: return null
    val fmt = SimpleDateFormat("MMMM d, yyyy", Locale.getDefault()).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    return fmt.format(Date(millis))
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun SettingsGroupCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(content = content)
    }
}

@Composable
private fun GroupRowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 62.dp, end = 16.dp),
        thickness = 0.6.dp,
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    )
}

@Composable
private fun SettingsIconBadge(
    icon: ImageVector,
    enabled: Boolean
) {
    val bgColor = if (enabled) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    }
    val tint = if (enabled) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
    }
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SettingsIconBadge(icon = icon, enabled = enabled)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
