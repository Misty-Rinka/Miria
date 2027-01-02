package io.github.mistyrinka.miria.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryAlert
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mistyrinka.miria.core.designsystem.R
import io.github.mistyrinka.miria.core.model.*
import io.github.mistyrinka.miria.data.FcmPushStatus
import io.github.mistyrinka.miria.proactive.FcmPushManager
import io.github.mistyrinka.miria.ui.components.MiriaBackButton
import io.github.mistyrinka.miria.ui.components.MiriaSoftButton
import io.github.mistyrinka.miria.ui.components.PlaceholderAvatar
import io.github.mistyrinka.miria.ui.theme.LocalMiriaDark
import io.github.mistyrinka.miria.ui.theme.LocalMiriaFontFamily
import io.github.mistyrinka.miria.ui.theme.LocalMiriaPalette
import io.github.mistyrinka.miria.ui.theme.MiriaColors
import io.github.mistyrinka.miria.ui.theme.miriaWeight
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private data class TimePickTarget(
    val title: String,
    val initial: ProactiveTime,
    val onConfirm: (ProactiveTime) -> Unit
)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ProactiveSettingsScreen(
    settings: ProactiveSettings,
    logs: List<ProactiveLogEntry>,
    notificationsGranted: Boolean,
    onSettingsChange: (ProactiveSettings) -> Unit,
    onGrantNotificationPermission: () -> Unit,
    onRestoreTypeFrequency: (ProactiveType) -> Unit,
    onSendTestPush: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    fcmStatusOverride: FcmPushStatus? = null
) {
    val context = LocalContext.current
    val font = LocalMiriaFontFamily.current
    val dark = LocalMiriaDark.current
    var testSentBanner by remember { mutableStateOf(false) }
    var timePickTarget by remember { mutableStateOf<TimePickTarget?>(null) }
    var showPauseDatePicker by remember { mutableStateOf(false) }
    val today = remember { LocalDate.now() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MiriaColors.Card)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(Modifier.height(4.dp))
        MiriaBackButton(onClick = onBack)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.settings_proactive),
                fontFamily = font,
                fontSize = 28.sp,
                fontWeight = miriaWeight(FontWeight.SemiBold),
                color = MiriaColors.BodyDark
            )
            Text(
                text = stringResource(R.string.proactive_subtitle),
                fontFamily = font,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = MiriaColors.SecondaryText
            )
        }

        // Notification permission banner if missing
        if (!notificationsGranted) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (dark) Color(0xFF2B241A) else Color(0xFFFFF5E5))
                    .border(1.dp, if (dark) Color(0xFF5A4528) else Color(0x33D9822B), RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.proactive_perm_missing),
                    fontFamily = font,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = MiriaColors.BodyDark,
                    modifier = Modifier.weight(1f)
                )
                MiriaSoftButton(
                    text = stringResource(R.string.perm_grant),
                    onClick = onGrantNotificationPermission,
                    height = 36.dp,
                    fontSize = 13.sp
                )
            }
        }

        // Master toggle + Test push
        ProactiveCard {
            ProactiveSwitchRow(
                title = stringResource(R.string.proactive_master),
                subtitle = stringResource(R.string.proactive_master_desc),
                checked = settings.enabled,
                onCheckedChange = { onSettingsChange(settings.copy(enabled = it)) }
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MiriaSoftButton(
                    text = stringResource(R.string.proactive_test_btn),
                    onClick = {
                        testSentBanner = true
                        onSendTestPush()
                    },
                    height = 40.dp,
                    fontSize = 13.5.sp
                )
                if (testSentBanner) {
                    Text(
                        text = stringResource(R.string.proactive_test_sent),
                        fontFamily = font,
                        fontSize = 12.5.sp,
                        color = MiriaColors.SecondaryText,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Cloud Wake-Up (FCM) with GMS-absent local fallback
        ProactiveSectionTitle(stringResource(R.string.proactive_fcm_section))
        ProactiveCard {
            val fcmStatus = fcmStatusOverride ?: remember(context, settings.enabled, settings.fcmCloudWakeupEnabled) {
                FcmPushManager.currentStatus(context, settings)
            }
            val topics = remember(settings) { FcmPushManager.desiredTopicsForDisplay(settings) }
            val statusText = when (fcmStatus) {
                FcmPushStatus.READY -> stringResource(R.string.proactive_fcm_status_ready)
                FcmPushStatus.GMS_UNAVAILABLE -> stringResource(R.string.proactive_fcm_status_no_gms)
                FcmPushStatus.NOT_CONFIGURED -> stringResource(R.string.proactive_fcm_status_not_configured)
                FcmPushStatus.DISABLED -> stringResource(R.string.proactive_fcm_status_disabled)
            }
            ProactiveSwitchRow(
                title = stringResource(R.string.proactive_fcm_toggle),
                subtitle = stringResource(R.string.proactive_fcm_desc),
                checked = settings.fcmCloudWakeupEnabled && fcmStatus != FcmPushStatus.GMS_UNAVAILABLE,
                onCheckedChange = { enabled ->
                    onSettingsChange(settings.copy(fcmCloudWakeupEnabled = enabled))
                }
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = statusText,
                fontFamily = font,
                fontSize = 12.5.sp,
                color = MiriaColors.SecondaryText
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (topics.isNotEmpty() && fcmStatus == FcmPushStatus.READY) {
                    stringResource(R.string.proactive_fcm_topics_label, topics.joinToString(", "))
                } else {
                    stringResource(R.string.proactive_fcm_topics_none)
                },
                fontFamily = font,
                fontSize = 12.sp,
                color = MiriaColors.SecondaryText
            )
        }

        // Pause pushes
        ProactiveSectionTitle(stringResource(R.string.proactive_pause_section))
        ProactiveCard {
            val pausedUntil = settings.pausedUntilEpochDay?.let { LocalDate.ofEpochDay(it) }
            val isPaused = pausedUntil != null && !pausedUntil.isBefore(today)
            if (isPaused && pausedUntil != null) {
                Text(
                    text = stringResource(R.string.proactive_paused_until, pausedUntil.format(DateTimeFormatter.ISO_LOCAL_DATE)),
                    fontFamily = font,
                    fontSize = 13.5.sp,
                    fontWeight = miriaWeight(FontWeight.SemiBold),
                    color = MiriaColors.BodyDark
                )
                Spacer(Modifier.height(8.dp))
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProactiveChip(
                    label = stringResource(R.string.proactive_pause_active),
                    selected = !isPaused,
                    onClick = { onSettingsChange(settings.copy(pausedUntilEpochDay = null)) }
                )
                ProactiveChip(
                    label = stringResource(R.string.proactive_pause_today),
                    selected = pausedUntil == today,
                    onClick = { onSettingsChange(settings.copy(pausedUntilEpochDay = today.toEpochDay())) }
                )
                ProactiveChip(
                    label = stringResource(R.string.proactive_pause_3d),
                    selected = pausedUntil == today.plusDays(2),
                    onClick = { onSettingsChange(settings.copy(pausedUntilEpochDay = today.plusDays(2).toEpochDay())) }
                )
                ProactiveChip(
                    label = stringResource(R.string.proactive_pause_7d),
                    selected = pausedUntil == today.plusDays(6),
                    onClick = { onSettingsChange(settings.copy(pausedUntilEpochDay = today.plusDays(6).toEpochDay())) }
                )
                ProactiveChip(
                    label = stringResource(R.string.proactive_pause_pick),
                    selected = isPaused && pausedUntil != today && pausedUntil != today.plusDays(2) && pausedUntil != today.plusDays(6),
                    onClick = { showPauseDatePicker = true }
                )
            }
        }

        // Trigger types
        ProactiveSectionTitle(stringResource(R.string.proactive_triggers_section))
        ProactiveCard {
            val morningTitle = stringResource(R.string.proactive_type_morning)
            val weekdayLabel = stringResource(R.string.proactive_weekday)
            val weekendLabel = stringResource(R.string.proactive_weekend)
            ProactiveTypeRow(
                title = morningTitle,
                subtitle = stringResource(R.string.proactive_type_morning_desc),
                checked = settings.morningBriefEnabled,
                throttled = ProactiveType.MORNING_BRIEF in settings.throttledTypes,
                onRestore = { onRestoreTypeFrequency(ProactiveType.MORNING_BRIEF) },
                onCheckedChange = { onSettingsChange(settings.copy(morningBriefEnabled = it)) },
                timeChips = {
                    TimeChip(weekdayLabel + " " + settings.morningBriefWeekday.formatHHmm()) {
                        timePickTarget = TimePickTarget(morningTitle + " · " + weekdayLabel, settings.morningBriefWeekday) {
                            onSettingsChange(settings.copy(morningBriefWeekday = it))
                        }
                    }
                    TimeChip(weekendLabel + " " + settings.morningBriefWeekend.formatHHmm()) {
                        timePickTarget = TimePickTarget(morningTitle + " · " + weekendLabel, settings.morningBriefWeekend) {
                            onSettingsChange(settings.copy(morningBriefWeekend = it))
                        }
                    }
                }
            )
            HorizontalDivider(color = MiriaColors.Hairline)
            ProactiveTypeRow(
                title = stringResource(R.string.proactive_type_weather),
                subtitle = stringResource(R.string.proactive_type_weather_desc),
                checked = settings.weatherEnabled,
                throttled = ProactiveType.WEATHER in settings.throttledTypes,
                onRestore = { onRestoreTypeFrequency(ProactiveType.WEATHER) },
                onCheckedChange = { onSettingsChange(settings.copy(weatherEnabled = it)) }
            )
            HorizontalDivider(color = MiriaColors.Hairline)
            ProactiveTypeRow(
                title = stringResource(R.string.proactive_type_followup),
                subtitle = stringResource(R.string.proactive_type_followup_desc),
                checked = settings.memoryFollowupEnabled,
                throttled = ProactiveType.MEMORY_FOLLOWUP in settings.throttledTypes,
                onRestore = { onRestoreTypeFrequency(ProactiveType.MEMORY_FOLLOWUP) },
                onCheckedChange = { onSettingsChange(settings.copy(memoryFollowupEnabled = it)) }
            )
            HorizontalDivider(color = MiriaColors.Hairline)
            ProactiveTypeRow(
                title = stringResource(R.string.proactive_type_birthday),
                subtitle = stringResource(R.string.proactive_type_birthday_desc),
                checked = settings.birthdayEnabled,
                throttled = ProactiveType.BIRTHDAY_ANNIVERSARY in settings.throttledTypes,
                onRestore = { onRestoreTypeFrequency(ProactiveType.BIRTHDAY_ANNIVERSARY) },
                onCheckedChange = { onSettingsChange(settings.copy(birthdayEnabled = it)) }
            )
            HorizontalDivider(color = MiriaColors.Hairline)
            ProactiveTypeRow(
                title = stringResource(R.string.proactive_type_calendar),
                subtitle = stringResource(R.string.proactive_type_calendar_desc),
                checked = settings.calendarReminderEnabled,
                throttled = ProactiveType.CALENDAR_EVENT in settings.throttledTypes,
                onRestore = { onRestoreTypeFrequency(ProactiveType.CALENDAR_EVENT) },
                onCheckedChange = { onSettingsChange(settings.copy(calendarReminderEnabled = it)) },
                timeChips = if (settings.calendarReminderEnabled) {
                    {
                        listOf(
                            15 to stringResource(R.string.proactive_calendar_lead_15),
                            30 to stringResource(R.string.proactive_calendar_lead_30),
                            60 to stringResource(R.string.proactive_calendar_lead_60)
                        ).forEach { (mins, lbl) ->
                            val selected = settings.calendarLeadMinutes == mins
                            TimeChip(
                                text = if (selected) "✓ " + lbl else lbl,
                                onClick = { onSettingsChange(settings.copy(calendarLeadMinutes = mins)) }
                            )
                        }
                    }
                } else null
            )
            HorizontalDivider(color = MiriaColors.Hairline)
            ProactiveTypeRow(
                title = stringResource(R.string.proactive_exact_reminders),
                subtitle = stringResource(R.string.proactive_exact_reminders_desc),
                checked = settings.exactRemindersEnabled,
                throttled = false,
                onRestore = {},
                onCheckedChange = { on ->
                    onSettingsChange(settings.copy(exactRemindersEnabled = on))
                    if (on && !io.github.mistyrinka.miria.proactive.ProactiveScheduler.canUseExactAlarm(context)) {
                        io.github.mistyrinka.miria.proactive.ProactiveScheduler.openExactAlarmSettings(context)
                    }
                }
            )
            HorizontalDivider(color = MiriaColors.Hairline)
            ProactiveTypeRow(
                title = stringResource(R.string.proactive_type_notif_digest),
                subtitle = stringResource(R.string.proactive_type_notif_digest_desc),
                checked = settings.notificationDigestEnabled,
                throttled = ProactiveType.NOTIFICATION_DIGEST in settings.throttledTypes,
                onRestore = { onRestoreTypeFrequency(ProactiveType.NOTIFICATION_DIGEST) },
                onCheckedChange = { onSettingsChange(settings.copy(notificationDigestEnabled = it)) }
            )
            HorizontalDivider(color = MiriaColors.Hairline)
            val qotdTitle = stringResource(R.string.proactive_type_qotd)
            ProactiveTypeRow(
                title = qotdTitle,
                subtitle = stringResource(R.string.proactive_type_qotd_desc),
                checked = settings.qotdEnabled,
                throttled = ProactiveType.QOTD in settings.throttledTypes,
                onRestore = { onRestoreTypeFrequency(ProactiveType.QOTD) },
                onCheckedChange = { onSettingsChange(settings.copy(qotdEnabled = it)) },
                timeChips = {
                    TimeChip(weekdayLabel + " " + settings.qotdWeekday.formatHHmm()) {
                        timePickTarget = TimePickTarget(qotdTitle + " · " + weekdayLabel, settings.qotdWeekday) {
                            onSettingsChange(settings.copy(qotdWeekday = it))
                        }
                    }
                    TimeChip(weekendLabel + " " + settings.qotdWeekend.formatHHmm()) {
                        timePickTarget = TimePickTarget(qotdTitle + " · " + weekendLabel, settings.qotdWeekend) {
                            onSettingsChange(settings.copy(qotdWeekend = it))
                        }
                    }
                }
            )
            HorizontalDivider(color = MiriaColors.Hairline)
            val eveningTitle = stringResource(R.string.proactive_type_evening)
            ProactiveTypeRow(
                title = eveningTitle,
                subtitle = stringResource(R.string.proactive_type_evening_desc),
                checked = settings.eveningRecapEnabled,
                throttled = ProactiveType.EVENING_RECAP in settings.throttledTypes,
                onRestore = { onRestoreTypeFrequency(ProactiveType.EVENING_RECAP) },
                onCheckedChange = { onSettingsChange(settings.copy(eveningRecapEnabled = it)) },
                timeChips = {
                    TimeChip(weekdayLabel + " " + settings.eveningRecapWeekday.formatHHmm()) {
                        timePickTarget = TimePickTarget(eveningTitle + " · " + weekdayLabel, settings.eveningRecapWeekday) {
                            onSettingsChange(settings.copy(eveningRecapWeekday = it))
                        }
                    }
                    TimeChip(weekendLabel + " " + settings.eveningRecapWeekend.formatHHmm()) {
                        timePickTarget = TimePickTarget(eveningTitle + " · " + weekendLabel, settings.eveningRecapWeekend) {
                            onSettingsChange(settings.copy(eveningRecapWeekend = it))
                        }
                    }
                }
            )
            HorizontalDivider(color = MiriaColors.Hairline)
            ProactiveTypeRow(
                title = stringResource(R.string.proactive_type_checkin),
                subtitle = stringResource(R.string.proactive_type_checkin_desc),
                checked = settings.inactivityCheckinEnabled,
                throttled = ProactiveType.INACTIVITY_CHECKIN in settings.throttledTypes || settings.checkinSuppressedUntilInteraction,
                onRestore = { onRestoreTypeFrequency(ProactiveType.INACTIVITY_CHECKIN) },
                onCheckedChange = { onSettingsChange(settings.copy(inactivityCheckinEnabled = it)) }
            )
        }

        // Quiet hours
        ProactiveSectionTitle(stringResource(R.string.proactive_quiet_section))
        ProactiveCard {
            val quietTitle = stringResource(R.string.proactive_quiet_section)
            val weekdayLabel = stringResource(R.string.proactive_weekday)
            val weekendLabel = stringResource(R.string.proactive_weekend)
            Text(
                text = stringResource(R.string.proactive_quiet_desc),
                fontFamily = font,
                fontSize = 13.sp,
                color = MiriaColors.SecondaryText
            )
            Spacer(Modifier.height(10.dp))
            QuietHoursRow(
                label = weekdayLabel,
                start = settings.quietHoursWeekdayStart,
                end = settings.quietHoursWeekdayEnd,
                onEditStart = {
                    timePickTarget = TimePickTarget(quietTitle + " · " + weekdayLabel, settings.quietHoursWeekdayStart) {
                        onSettingsChange(settings.copy(quietHoursWeekdayStart = it))
                    }
                },
                onEditEnd = {
                    timePickTarget = TimePickTarget(quietTitle + " · " + weekdayLabel, settings.quietHoursWeekdayEnd) {
                        onSettingsChange(settings.copy(quietHoursWeekdayEnd = it))
                    }
                }
            )
            Spacer(Modifier.height(8.dp))
            QuietHoursRow(
                label = weekendLabel,
                start = settings.quietHoursWeekendStart,
                end = settings.quietHoursWeekendEnd,
                onEditStart = {
                    timePickTarget = TimePickTarget(quietTitle + " · " + weekendLabel, settings.quietHoursWeekendStart) {
                        onSettingsChange(settings.copy(quietHoursWeekendStart = it))
                    }
                },
                onEditEnd = {
                    timePickTarget = TimePickTarget(quietTitle + " · " + weekendLabel, settings.quietHoursWeekendEnd) {
                        onSettingsChange(settings.copy(quietHoursWeekendEnd = it))
                    }
                }
            )
        }

        // Frequency & privacy
        ProactiveSectionTitle(stringResource(R.string.proactive_rules_section))
        ProactiveCard {
            Text(
                text = stringResource(R.string.proactive_max_per_day),
                fontFamily = font,
                fontSize = 15.sp,
                fontWeight = miriaWeight(FontWeight.SemiBold),
                color = MiriaColors.BodyDark
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (1..5).forEach { count ->
                    ProactiveChip(
                        label = count.toString(),
                        selected = settings.maxPerDay == count,
                        onClick = { onSettingsChange(settings.copy(maxPerDay = count)) }
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = MiriaColors.Hairline)
            Spacer(Modifier.height(12.dp))
            ProactiveSwitchRow(
                title = stringResource(R.string.proactive_use_llm),
                subtitle = stringResource(R.string.proactive_use_llm_desc),
                checked = settings.useLlmGeneration,
                onCheckedChange = { onSettingsChange(settings.copy(useLlmGeneration = it)) }
            )
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = MiriaColors.Hairline)
            Spacer(Modifier.height(12.dp))
            ProactiveSwitchRow(
                title = stringResource(R.string.proactive_lockscreen),
                subtitle = stringResource(R.string.proactive_lockscreen_desc),
                checked = settings.showContentOnLockScreen,
                onCheckedChange = { onSettingsChange(settings.copy(showContentOnLockScreen = it)) }
            )
        }

        // Recent log
        ProactiveSectionTitle(stringResource(R.string.proactive_log_section))
        ProactiveCard {
            if (logs.isEmpty()) {
                Text(
                    text = stringResource(R.string.proactive_log_empty),
                    fontFamily = font,
                    fontSize = 13.5.sp,
                    color = MiriaColors.SecondaryText
                )
            } else {
                val fmt = remember { DateTimeFormatter.ofPattern("MM/dd HH:mm") }
                logs.take(12).forEachIndexed { idx, entry ->
                    if (idx > 0) HorizontalDivider(color = MiriaColors.Hairline, modifier = Modifier.padding(vertical = 8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = proactiveTypeLabel(entry.type),
                                fontFamily = font,
                                fontSize = 13.5.sp,
                                fontWeight = miriaWeight(FontWeight.SemiBold),
                                color = MiriaColors.BodyDark
                            )
                            Text(
                                text = Instant.ofEpochMilli(entry.sentAtMs).atZone(ZoneId.systemDefault()).format(fmt) +
                                    " · " + proactiveStatusLabel(entry.status) +
                                    (entry.skipReason?.let { " (" + it + ")" } ?: ""),
                                fontFamily = font,
                                fontSize = 11.5.sp,
                                color = MiriaColors.SecondaryText
                            )
                        }
                        if (entry.preview.isNotBlank()) {
                            Text(
                                text = entry.preview,
                                fontFamily = font,
                                fontSize = 13.sp,
                                color = MiriaColors.SecondaryText,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Battery optimization help
        ProactiveCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.BatteryAlert, contentDescription = null, tint = MiriaColors.SecondaryText, modifier = Modifier.size(18.dp))
                Text(
                    text = stringResource(R.string.proactive_battery_title),
                    fontFamily = font,
                    fontSize = 14.5.sp,
                    fontWeight = miriaWeight(FontWeight.SemiBold),
                    color = MiriaColors.BodyDark
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.proactive_battery_desc),
                fontFamily = font,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                color = MiriaColors.SecondaryText
            )
            Spacer(Modifier.height(6.dp))
            TextButton(
                onClick = {
                    runCatching {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", context.packageName, null)
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                },
                contentPadding = PaddingValues(0.dp)
            ) {
                Text(stringResource(R.string.weather_open_system_settings), fontFamily = font, color = MiriaColors.BodyDark)
            }
        }

        Spacer(Modifier.height(24.dp))
    }

    timePickTarget?.let { target ->
        val state = rememberTimePickerState(
            initialHour = target.initial.clampedHour,
            initialMinute = target.initial.clampedMinute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { timePickTarget = null },
            title = { Text(target.title, fontFamily = font) },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(onClick = {
                    target.onConfirm(ProactiveTime(state.hour, state.minute))
                    timePickTarget = null
                }) { Text(stringResource(R.string.done), fontFamily = font) }
            },
            dismissButton = {
                TextButton(onClick = { timePickTarget = null }) {
                    Text(stringResource(R.string.back), fontFamily = font)
                }
            }
        )
    }

    if (showPauseDatePicker) {
        val dateState = rememberDatePickerState(
            initialSelectedDateMillis = (settings.pausedUntilEpochDay?.let { LocalDate.ofEpochDay(it) } ?: today.plusDays(1))
                .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showPauseDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dateState.selectedDateMillis?.let { millis ->
                        val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        onSettingsChange(settings.copy(pausedUntilEpochDay = picked.toEpochDay()))
                    }
                    showPauseDatePicker = false
                }) { Text(stringResource(R.string.done), fontFamily = font) }
            },
            dismissButton = {
                TextButton(onClick = { showPauseDatePicker = false }) {
                    Text(stringResource(R.string.back), fontFamily = font)
                }
            }
        ) {
            DatePicker(state = dateState)
        }
    }
}

@Composable
private fun ProactiveSectionTitle(text: String) {
    Text(
        text = text,
        fontFamily = LocalMiriaFontFamily.current,
        fontSize = 13.sp,
        fontWeight = miriaWeight(FontWeight.SemiBold),
        color = MiriaColors.SecondaryText,
        modifier = Modifier.padding(start = 4.dp, top = 4.dp)
    )
}

@Composable
private fun ProactiveCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MiriaColors.CardMuted)
            .border(1.dp, MiriaColors.Hairline, RoundedCornerShape(20.dp))
            .padding(16.dp),
        content = content
    )
}

@Composable
private fun ProactiveSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val font = LocalMiriaFontFamily.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontFamily = font, fontSize = 15.5.sp, fontWeight = miriaWeight(FontWeight.SemiBold), color = MiriaColors.BodyDark)
            Text(subtitle, fontFamily = font, fontSize = 12.5.sp, lineHeight = 17.sp, color = MiriaColors.SecondaryText)
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProactiveTypeRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    throttled: Boolean,
    onRestore: () -> Unit,
    onCheckedChange: (Boolean) -> Unit,
    timeChips: (@Composable RowScope.() -> Unit)? = null
) {
    val font = LocalMiriaFontFamily.current
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ProactiveSwitchRow(title = title, subtitle = subtitle, checked = checked, onCheckedChange = onCheckedChange)
        if (checked && timeChips != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), content = timeChips)
        }
        if (throttled) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.proactive_throttled_badge),
                    fontFamily = font,
                    fontSize = 12.sp,
                    color = MiriaColors.SecondaryText,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onRestore, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
                    Text(stringResource(R.string.proactive_restore_freq), fontFamily = font, fontSize = 12.sp, color = MiriaColors.BodyDark)
                }
            }
        }
    }
}

@Composable
private fun QuietHoursRow(
    label: String,
    start: ProactiveTime,
    end: ProactiveTime,
    onEditStart: () -> Unit,
    onEditEnd: () -> Unit
) {
    val font = LocalMiriaFontFamily.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontFamily = font, fontSize = 14.sp, fontWeight = miriaWeight(FontWeight.Medium), color = MiriaColors.BodyDark)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TimeChip(start.formatHHmm(), onClick = onEditStart)
            Text("–", color = MiriaColors.SecondaryText)
            TimeChip(end.formatHHmm(), onClick = onEditEnd)
        }
    }
}

@Composable
private fun TimeChip(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MiriaColors.Card)
            .border(1.dp, MiriaColors.Hairline, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(text, fontFamily = LocalMiriaFontFamily.current, fontSize = 12.5.sp, color = MiriaColors.BodyDark)
    }
}

@Composable
private fun ProactiveChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val dark = LocalMiriaDark.current
    val bg = if (selected) (if (dark) Color(0xFF333B52) else Color(0xFFE1E8F8)) else MiriaColors.Card
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(1.dp, if (selected) MiriaColors.BodyDark.copy(alpha = 0.45f) else MiriaColors.Hairline, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            fontFamily = LocalMiriaFontFamily.current,
            fontSize = 13.sp,
            fontWeight = miriaWeight(if (selected) FontWeight.SemiBold else FontWeight.Medium),
            color = MiriaColors.BodyDark
        )
    }
}

@Composable
private fun proactiveTypeLabel(type: ProactiveType): String = stringResource(
    when (type) {
        ProactiveType.USER_REMINDER -> R.string.proactive_type_user_reminder
        ProactiveType.CALENDAR_EVENT -> R.string.proactive_type_calendar
        ProactiveType.MORNING_BRIEF -> R.string.proactive_type_morning
        ProactiveType.NOTIFICATION_DIGEST -> R.string.proactive_type_notif_digest
        ProactiveType.WEATHER -> R.string.proactive_type_weather
        ProactiveType.QOTD -> R.string.proactive_type_qotd
        ProactiveType.MEMORY_FOLLOWUP -> R.string.proactive_type_followup
        ProactiveType.BIRTHDAY_ANNIVERSARY -> R.string.proactive_type_birthday
        ProactiveType.EVENING_RECAP -> R.string.proactive_type_evening
        ProactiveType.INACTIVITY_CHECKIN -> R.string.proactive_type_checkin
    }
)

@Composable
private fun proactiveStatusLabel(status: ProactiveStatus): String = stringResource(
    when (status) {
        ProactiveStatus.SENT -> R.string.proactive_status_sent
        ProactiveStatus.OPENED -> R.string.proactive_status_opened
        ProactiveStatus.REPLIED -> R.string.proactive_status_replied
        ProactiveStatus.DISMISSED -> R.string.proactive_status_dismissed
        ProactiveStatus.SNOOZED -> R.string.proactive_status_snoozed
        ProactiveStatus.THROTTLED -> R.string.proactive_status_throttled
        ProactiveStatus.SKIPPED -> R.string.proactive_status_skipped
    }
)

/** Visual preview of Miria's MessagingStyle proactive notification for screenshot verification. */
@Composable
fun ProactiveNotificationPreviewCard(
    message: String,
    timestamp: String = "08:00",
    modifier: Modifier = Modifier
) {
    val font = LocalMiriaFontFamily.current
    val palette = LocalMiriaPalette.current
    val dark = LocalMiriaDark.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (dark) Color(0xFF0A0C12) else Color(0xFFECEEF4))
            .padding(horizontal = 16.dp, vertical = 56.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(if (dark) Color(0xFF1A1D26) else Color.White)
                .border(1.dp, MiriaColors.Hairline, RoundedCornerShape(24.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = MiriaColors.SecondaryText, modifier = Modifier.size(16.dp))
                Text("Miria · " + timestamp, fontFamily = font, fontSize = 12.sp, color = MiriaColors.SecondaryText)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(palette.tileColor)
                ) {
                    PlaceholderAvatar(
                        palette = palette,
                        cropLeft = false,
                        fadeBottom = false,
                        scale = 1.1f,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Miria", fontFamily = font, fontSize = 15.sp, fontWeight = miriaWeight(FontWeight.SemiBold), color = MiriaColors.BodyDark)
                    Text(message, fontFamily = font, fontSize = 14.sp, lineHeight = 20.sp, color = MiriaColors.BodyDark)
                }
            }
            HorizontalDivider(color = MiriaColors.Hairline)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                listOf(
                    R.string.proactive_action_reply,
                    R.string.proactive_action_snooze,
                    R.string.proactive_action_throttle,
                    R.string.proactive_action_ack
                ).forEach { labelId ->
                    Text(
                        text = stringResource(labelId),
                        fontFamily = font,
                        fontSize = 13.sp,
                        fontWeight = miriaWeight(FontWeight.SemiBold),
                        color = MiriaColors.BodyDark
                    )
                }
            }
        }
    }
}
