package com.echocycle.app.system

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.echocycle.app.MainActivity
import com.echocycle.app.R
import com.echocycle.app.model.ChannelType

sealed interface ApplyResult {
    data class Success(val appliedUri: String) : ApplyResult
    data object PermissionMissing : ApplyResult
    data object InvalidUri : ApplyResult
    data class Error(val message: String) : ApplyResult
}

enum class PhoneSoundState(val label: String) {
    NORMAL("Sonido"),
    VIBRATE("Vibración"),
    SILENT("Silencio"),
    DND("No Molestar")
}

object SystemToneApplier {

    const val TEST_CHANNEL_ID = "echocycle_test_sound"
    private const val TEST_NOTIFICATION_ID = 4201

    fun canWriteSettings(context: Context): Boolean =
        Settings.System.canWrite(context)

    fun isNotificationListenerEnabled(context: Context): Boolean {
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ) ?: return false
        val flat = ComponentName(context, EchoNotificationListenerService::class.java).flattenToString()
        val shortFlat = ComponentName(context, EchoNotificationListenerService::class.java).flattenToShortString()
        return enabled.split(':').any { entry ->
            entry.equals(flat, ignoreCase = true) || entry.equals(shortFlat, ignoreCase = true)
        }
    }

    fun hasPhoneStatePermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED

    fun hasPostNotificationsPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun getCurrentSoundState(context: Context): PhoneSoundState {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val filter = nm.currentInterruptionFilter
        if (filter != NotificationManager.INTERRUPTION_FILTER_ALL &&
            filter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN
        ) {
            return PhoneSoundState.DND
        }
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        return when (am.ringerMode) {
            AudioManager.RINGER_MODE_SILENT -> PhoneSoundState.SILENT
            AudioManager.RINGER_MODE_VIBRATE -> PhoneSoundState.VIBRATE
            else -> PhoneSoundState.NORMAL
        }
    }

    fun isPhoneSilentOrDnd(context: Context): Boolean =
        getCurrentSoundState(context) != PhoneSoundState.NORMAL

    fun getCurrentDefaultUri(context: Context, channelType: ChannelType): Uri? {
        val type = channelType.toRingtoneType()
        return runCatching {
            RingtoneManager.getActualDefaultRingtoneUri(context, type)
        }.getOrNull()
    }

    fun applySystemTone(
        context: Context,
        channelType: ChannelType,
        uriString: String
    ): ApplyResult {
        if (!canWriteSettings(context)) {
            return ApplyResult.PermissionMissing
        }
        if (uriString.isBlank()) {
            return ApplyResult.InvalidUri
        }
        val targetUri = runCatching { Uri.parse(uriString) }.getOrNull()
            ?: return ApplyResult.InvalidUri

        return try {
            val type = channelType.toRingtoneType()
            RingtoneManager.setActualDefaultRingtoneUri(context, type, targetUri)
            val verified = RingtoneManager.getActualDefaultRingtoneUri(context, type)
            if (verified != null && verified.toString() == uriString) {
                ApplyResult.Success(verified.toString())
            } else {
                // On some OEMs (Xiaomi/Samsung) Android wraps or normalizes the URI string; treat non-null write without exception as success.
                ApplyResult.Success(verified?.toString() ?: uriString)
            }
        } catch (se: SecurityException) {
            ApplyResult.PermissionMissing
        } catch (e: Exception) {
            ApplyResult.Error(e.message ?: "Error al cambiar el tono predeterminado.")
        }
    }

    fun restoreOriginalTone(
        context: Context,
        channelType: ChannelType,
        originalUriString: String?
    ): Boolean {
        if (!canWriteSettings(context)) return false
        return runCatching {
            val uri = originalUriString?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
            RingtoneManager.setActualDefaultRingtoneUri(context, channelType.toRingtoneType(), uri)
            true
        }.getOrDefault(false)
    }

    fun ensureTestChannel(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val existing = nm.getNotificationChannel(TEST_CHANNEL_ID)
        if (existing != null) return

        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val channel = NotificationChannel(
            TEST_CHANNEL_ID,
            context.getString(R.string.test_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.test_channel_desc)
            // Dynamic pointer to the system default notification sound!
            setSound(Settings.System.DEFAULT_NOTIFICATION_URI, attrs)
            enableVibration(true)
        }
        nm.createNotificationChannel(channel)
    }

    fun postTestNotification(context: Context, packName: String, expectedClipLabel: String): Boolean {
        if (!hasPostNotificationsPermission(context)) return false
        ensureTestChannel(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val soundState = getCurrentSoundState(context)
        val body = if (soundState == PhoneSoundState.NORMAL) {
            "Debe sonar \"$expectedClipLabel\" · luego rotará al siguiente."
        } else {
            "Teléfono en ${soundState.label}: Android respeta el silencio nativo."
        }

        val notification = NotificationCompat.Builder(context, TEST_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notif_test)
            .setContentTitle("Prueba · $packName")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .setDefaults(NotificationCompat.DEFAULT_VIBRATE or NotificationCompat.DEFAULT_LIGHTS)
            .setSound(Settings.System.DEFAULT_NOTIFICATION_URI)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(TEST_NOTIFICATION_ID, notification)
        return true
    }

    private fun ChannelType.toRingtoneType(): Int = when (this) {
        ChannelType.NOTIFICATION -> RingtoneManager.TYPE_NOTIFICATION
        ChannelType.CALL -> RingtoneManager.TYPE_RINGTONE
    }
}
