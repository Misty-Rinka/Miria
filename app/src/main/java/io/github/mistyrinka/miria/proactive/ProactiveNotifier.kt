package io.github.mistyrinka.miria.proactive

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.Person
import androidx.core.app.RemoteInput
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.IconCompat
import io.github.mistyrinka.miria.MainActivity
import io.github.mistyrinka.miria.R
import io.github.mistyrinka.miria.core.designsystem.R as DesignR
import io.github.mistyrinka.miria.core.model.ProactiveSettings
import io.github.mistyrinka.miria.core.model.ProactiveType
import io.github.mistyrinka.miria.ui.theme.MiriaPalettes

object ProactiveNotifier {
    const val CHANNEL_BRIEF = "miria_proactive_brief"
    const val CHANNEL_FOLLOWUP = "miria_proactive_followup"
    const val CHANNEL_WEATHER = "miria_weather"
    const val CHANNEL_CHECKIN = "miria_proactive_checkin"
    const val KEY_REPLY_TEXT = "miria_proactive_reply_text"

    fun canNotify(context: Context): Boolean {
        val granted = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        return granted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun ensureChannels(context: Context, localizedContext: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channels = listOf(
            NotificationChannel(CHANNEL_BRIEF, localizedContext.getString(DesignR.string.proactive_channel_brief), NotificationManager.IMPORTANCE_DEFAULT),
            NotificationChannel(CHANNEL_FOLLOWUP, localizedContext.getString(DesignR.string.proactive_channel_followup), NotificationManager.IMPORTANCE_DEFAULT),
            NotificationChannel(CHANNEL_WEATHER, localizedContext.getString(DesignR.string.weather_alerts), NotificationManager.IMPORTANCE_DEFAULT),
            NotificationChannel(CHANNEL_CHECKIN, localizedContext.getString(DesignR.string.proactive_channel_checkin), NotificationManager.IMPORTANCE_LOW)
        )
        channels.forEach { manager.createNotificationChannel(it) }
    }

    fun notificationIdFor(logId: String): Int = 3000 + (logId.hashCode() and 0x0FFF)

    fun show(
        context: Context,
        localizedContext: Context,
        settings: ProactiveSettings,
        type: ProactiveType,
        logId: String,
        messageId: String,
        text: String,
        paletteId: String = MiriaPalettes.DawnMist.id,
        extraMessages: List<Pair<Boolean, String>> = emptyList()
    ) {
        if (!canNotify(context)) return
        ensureChannels(context, localizedContext)

        val miriaPerson = Person.Builder()
            .setName("Miria")
            .setIcon(IconCompat.createWithBitmap(renderMiriaAvatarBitmap(paletteId)))
            .build()
        val userPerson = Person.Builder()
            .setName(localizedContext.getString(DesignR.string.proactive_action_reply))
            .build()

        val now = System.currentTimeMillis()
        val style = NotificationCompat.MessagingStyle(userPerson)
            .addMessage(text, now, miriaPerson)
        extraMessages.forEachIndexed { idx, (isUser, body) ->
            style.addMessage(body, now + idx + 1, if (isUser) userPerson else miriaPerson)
        }

        val notifId = notificationIdFor(logId)
        val deepLink = Uri.parse("miria://chat/main?messageId=" + Uri.encode(messageId) + "&logId=" + Uri.encode(logId))
        val tapIntent = Intent(Intent.ACTION_VIEW, deepLink, context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val tapPending = PendingIntent.getActivity(
            context, notifId, tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val replyRemoteInput = RemoteInput.Builder(KEY_REPLY_TEXT)
            .setLabel(localizedContext.getString(DesignR.string.proactive_action_reply_hint))
            .build()
        val replyIntent = actionIntent(context, ProactiveActionReceiver.ACTION_REPLY, logId, messageId, type, text, notifId)
        val replyPending = PendingIntent.getBroadcast(
            context, notifId * 10 + 1, replyIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
        )
        val replyAction = NotificationCompat.Action.Builder(
            R.drawable.ic_launcher_monochrome,
            localizedContext.getString(DesignR.string.proactive_action_reply),
            replyPending
        ).addRemoteInput(replyRemoteInput).setAllowGeneratedReplies(false).build()

        val snoozePending = PendingIntent.getBroadcast(
            context, notifId * 10 + 2,
            actionIntent(context, ProactiveActionReceiver.ACTION_SNOOZE, logId, messageId, type, text, notifId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val throttlePending = PendingIntent.getBroadcast(
            context, notifId * 10 + 3,
            actionIntent(context, ProactiveActionReceiver.ACTION_THROTTLE, logId, messageId, type, text, notifId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val ackPending = PendingIntent.getBroadcast(
            context, notifId * 10 + 4,
            actionIntent(context, ProactiveActionReceiver.ACTION_ACK, logId, messageId, type, text, notifId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val dismissPending = PendingIntent.getBroadcast(
            context, notifId * 10 + 5,
            actionIntent(context, ProactiveActionReceiver.ACTION_DISMISS, logId, messageId, type, text, notifId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val publicNotification = NotificationCompat.Builder(context, type.channelId)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle("Miria")
            .setContentText(localizedContext.getString(DesignR.string.proactive_private_preview))
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()

        val builder = NotificationCompat.Builder(context, type.channelId)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setStyle(style)
            .setContentIntent(tapPending)
            .setDeleteIntent(dismissPending)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setVisibility(if (settings.showContentOnLockScreen) NotificationCompat.VISIBILITY_PUBLIC else NotificationCompat.VISIBILITY_PRIVATE)
            .addAction(replyAction)
            .addAction(0, localizedContext.getString(DesignR.string.proactive_action_snooze), snoozePending)
            .addAction(0, localizedContext.getString(DesignR.string.proactive_action_throttle), throttlePending)
            .addAction(0, localizedContext.getString(DesignR.string.proactive_action_ack), ackPending)
        if (!settings.showContentOnLockScreen) {
            builder.setPublicVersion(publicNotification)
        }

        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        NotificationManagerCompat.from(context).notify(notifId, builder.build())
    }

    private fun actionIntent(
        context: Context,
        action: String,
        logId: String,
        messageId: String,
        type: ProactiveType,
        text: String,
        notifId: Int
    ): Intent = Intent(context, ProactiveActionReceiver::class.java).apply {
        this.action = action
        putExtra(ProactiveActionReceiver.EXTRA_LOG_ID, logId)
        putExtra(ProactiveActionReceiver.EXTRA_MESSAGE_ID, messageId)
        putExtra(ProactiveActionReceiver.EXTRA_TYPE, type.name)
        putExtra(ProactiveActionReceiver.EXTRA_TEXT, text)
        putExtra(ProactiveActionReceiver.EXTRA_NOTIF_ID, notifId)
    }

    fun renderMiriaAvatarBitmap(paletteId: String = MiriaPalettes.DawnMist.id, sizePx: Int = 192): Bitmap {
        val palette = MiriaPalettes.PickerOrder.firstOrNull { it.id == paletteId } ?: MiriaPalettes.DawnMist
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val r = sizePx / 2f
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, r,
                intArrayOf(0xFFFDFBFA.toInt(), argb(palette.bgMid), argb(palette.bgTop)),
                floatArrayOf(0f, 0.72f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, r, bgPaint)
        val facePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, r * 0.68f,
                intArrayOf(0xFFFFFFFF.toInt(), 0xFFFFF8F5.toInt(), 0x00FFF8F5),
                floatArrayOf(0f, 0.76f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, r * 0.68f, facePaint)
        val eyePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = argb(palette.avatarEye) }
        val eyeOffsetX = sizePx * 0.145f
        val eyeY = cy - sizePx * 0.02f
        val eyeR = sizePx * 0.068f
        canvas.drawCircle(cx - eyeOffsetX, eyeY, eyeR, eyePaint)
        canvas.drawCircle(cx + eyeOffsetX, eyeY, eyeR, eyePaint)
        val catchPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
        canvas.drawCircle(cx - eyeOffsetX - eyeR * 0.25f, eyeY - eyeR * 0.25f, eyeR * 0.32f, catchPaint)
        canvas.drawCircle(cx + eyeOffsetX - eyeR * 0.25f, eyeY - eyeR * 0.25f, eyeR * 0.32f, catchPaint)
        val smilePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFB88894.toInt()
            style = Paint.Style.STROKE
            strokeWidth = sizePx * 0.026f
            strokeCap = Paint.Cap.ROUND
        }
        val smileRect = RectF(cx - sizePx * 0.065f, cy + sizePx * 0.04f, cx + sizePx * 0.065f, cy + sizePx * 0.13f)
        canvas.drawArc(smileRect, 15f, 150f, false, smilePaint)
        return bmp
    }

    private fun argb(color: androidx.compose.ui.graphics.Color): Int {
        val a = (color.alpha * 255f).toInt().coerceIn(0, 255)
        val r = (color.red * 255f).toInt().coerceIn(0, 255)
        val g = (color.green * 255f).toInt().coerceIn(0, 255)
        val b = (color.blue * 255f).toInt().coerceIn(0, 255)
        return (a shl 24) or (r shl 16) or (g shl 8) or b
    }
}
