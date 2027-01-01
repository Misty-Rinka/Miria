package io.github.mistyrinka.miria.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import io.github.mistyrinka.miria.core.designsystem.R
import io.github.mistyrinka.miria.ui.components.MiriaSoftButton
import io.github.mistyrinka.miria.ui.components.tactilePress
import io.github.mistyrinka.miria.ui.theme.LocalMiriaFontFamily
import io.github.mistyrinka.miria.ui.theme.MiriaColors
import io.github.mistyrinka.miria.ui.theme.miriaWeight

enum class PermissionGrantState { READY, GRANTED, NOT_GRANTED }

data class MiriaPermissionStatus(
    val notifications: PermissionGrantState = PermissionGrantState.NOT_GRANTED,
    val microphone: PermissionGrantState = PermissionGrantState.NOT_GRANTED,
    val location: PermissionGrantState = PermissionGrantState.NOT_GRANTED,
    val calendarRead: PermissionGrantState = PermissionGrantState.NOT_GRANTED,
    val calendarWrite: PermissionGrantState = PermissionGrantState.NOT_GRANTED,
    val notificationAccess: PermissionGrantState = PermissionGrantState.NOT_GRANTED,
    val accessibilityAccess: PermissionGrantState = PermissionGrantState.NOT_GRANTED
)

object MiriaPermissions {
    /** Runtime permissions Miria may ask for. Network access is install-time and always ready. */
    fun runtimePermissions(): List<String> = buildList {
        if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
        add(Manifest.permission.RECORD_AUDIO)
        add(Manifest.permission.ACCESS_COARSE_LOCATION)
    }

    fun read(context: Context): MiriaPermissionStatus {
        fun granted(permission: String) =
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        val notifications = when {
            Build.VERSION.SDK_INT < 33 -> PermissionGrantState.READY
            granted(Manifest.permission.POST_NOTIFICATIONS) -> PermissionGrantState.GRANTED
            else -> PermissionGrantState.NOT_GRANTED
        }
        val mic = if (granted(Manifest.permission.RECORD_AUDIO)) PermissionGrantState.GRANTED else PermissionGrantState.NOT_GRANTED
        return MiriaPermissionStatus(
            notifications = notifications,
            microphone = mic,
            location = if (granted(Manifest.permission.ACCESS_COARSE_LOCATION)) PermissionGrantState.GRANTED else PermissionGrantState.NOT_GRANTED,
            calendarRead = if (granted(Manifest.permission.READ_CALENDAR)) PermissionGrantState.GRANTED else PermissionGrantState.NOT_GRANTED,
            calendarWrite = if (granted(Manifest.permission.WRITE_CALENDAR)) PermissionGrantState.GRANTED else PermissionGrantState.NOT_GRANTED,
            notificationAccess = if (android.provider.Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")?.contains(context.packageName) == true) PermissionGrantState.GRANTED else PermissionGrantState.NOT_GRANTED
        )
    }

    fun missing(context: Context): Array<String> = runtimePermissions()
        .filter { ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED }
        .toTypedArray()
}

@Composable
fun PermissionsReviewContent(
    status: MiriaPermissionStatus,
    onGrant: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val fontFamily = LocalMiriaFontFamily.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionLabel(stringResource(R.string.perm_required))
        PermissionRow(
            name = stringResource(R.string.perm_network_name),
            description = stringResource(R.string.perm_network_desc),
            state = PermissionGrantState.READY,
            onGrant = null
        )
        Spacer(Modifier.height(6.dp))
        SectionLabel(stringResource(R.string.perm_optional))
        PermissionRow(
            name = stringResource(R.string.perm_notifications_name),
            description = stringResource(R.string.perm_notifications_desc),
            state = status.notifications,
            onGrant = if (status.notifications == PermissionGrantState.NOT_GRANTED && Build.VERSION.SDK_INT >= 33) {
                { onGrant(Manifest.permission.POST_NOTIFICATIONS) }
            } else null
        )
        PermissionRow(
            name = stringResource(R.string.perm_mic_name),
            description = stringResource(R.string.perm_mic_desc),
            state = status.microphone,
            onGrant = if (status.microphone == PermissionGrantState.NOT_GRANTED ||
            status.location == PermissionGrantState.NOT_GRANTED) {
                { onGrant(Manifest.permission.RECORD_AUDIO) }
            } else null
        )
        PermissionRow(
            name = stringResource(R.string.perm_calendar_read_name),
            description = stringResource(R.string.perm_calendar_read_desc),
            state = status.calendarRead,
            onGrant = if (status.calendarRead == PermissionGrantState.NOT_GRANTED) {
                { onGrant(Manifest.permission.READ_CALENDAR) }
            } else null
        )
        PermissionRow(
            name = stringResource(R.string.perm_calendar_write_name),
            description = stringResource(R.string.perm_calendar_write_desc),
            state = status.calendarWrite,
            onGrant = if (status.calendarWrite == PermissionGrantState.NOT_GRANTED) {
                { onGrant(Manifest.permission.WRITE_CALENDAR) }
            } else null
        )
        PermissionRow(
            name = stringResource(R.string.perm_app_control_name),
            description = stringResource(R.string.perm_app_control_desc),
            state = status.accessibilityAccess,
            onGrant = if (status.accessibilityAccess == PermissionGrantState.NOT_GRANTED) {
                { onGrant("__MIRIA_ACCESSIBILITY_CONTROL__") }
            } else null
        )
        PermissionRow(
            name = stringResource(R.string.perm_notif_listener_name),
            description = stringResource(R.string.perm_notif_listener_desc),
            state = status.notificationAccess,
            onGrant = if (status.notificationAccess == PermissionGrantState.NOT_GRANTED) {
                { onGrant("__MIRIA_NOTIFICATION_LISTENER__") }
            } else null
        )
        PermissionRow(
            name = stringResource(R.string.perm_location_name),
            description = stringResource(R.string.perm_location_desc),
            state = status.location,
            onGrant = if (status.location == PermissionGrantState.NOT_GRANTED) {
                { onGrant(Manifest.permission.ACCESS_COARSE_LOCATION) }
            } else null
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        fontFamily = LocalMiriaFontFamily.current,
        fontSize = 12.5.sp,
        fontWeight = miriaWeight(FontWeight.SemiBold),
        color = MiriaColors.SecondaryText,
        modifier = Modifier.padding(start = 4.dp)
    )
}

@Composable
private fun PermissionRow(
    name: String,
    description: String,
    state: PermissionGrantState,
    onGrant: (() -> Unit)?
) {
    val fontFamily = LocalMiriaFontFamily.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MiriaColors.CardMuted)
            .border(1.dp, (if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFF474D5E) else Color(0x12000000)), RoundedCornerShape(18.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = name,
                    fontFamily = fontFamily,
                    fontSize = 15.5.sp,
                    fontWeight = miriaWeight(FontWeight.SemiBold),
                    color = MiriaColors.BodyDark
                )
                StatusBadge(state)
            }
            Text(
                text = description,
                fontFamily = fontFamily,
                fontSize = 12.5.sp,
                color = MiriaColors.SecondaryText,
                lineHeight = 17.sp
            )
        }
        if (onGrant != null) {
            MiriaSoftButton(
                text = stringResource(R.string.perm_grant),
                onClick = onGrant,
                height = 36.dp,
                fontSize = 13.sp
            )
        }
    }
}

@Composable
private fun StatusBadge(state: PermissionGrantState) {
    val (label, bg, fg) = when (state) {
        PermissionGrantState.READY -> Triple(stringResource(R.string.perm_status_ready), if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFF1D3B2B) else Color(0xFFDDF1E2), if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFFA9E5BE) else Color(0xFF1F6E43))
        PermissionGrantState.GRANTED -> Triple(stringResource(R.string.perm_status_granted), if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFF1D3B2B) else Color(0xFFDDF1E2), if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFFA9E5BE) else Color(0xFF1F6E43))
        PermissionGrantState.NOT_GRANTED -> Triple(stringResource(R.string.perm_status_not_granted), if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFF2A2E3C) else Color(0xFFEDEDF3), if (io.github.mistyrinka.miria.ui.theme.LocalMiriaDark.current) Color(0xFFE8ECF4) else MiriaColors.SecondaryText)
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = label,
            fontFamily = LocalMiriaFontFamily.current,
            fontSize = 11.sp,
            fontWeight = miriaWeight(FontWeight.SemiBold),
            color = fg
        )
    }
}

/** Settings → Privacy → Permission management. */
@Composable
fun PermissionsSettingsScreen(
    status: MiriaPermissionStatus,
    onGrant: (String) -> Unit,
    onGrantAll: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val fontFamily = LocalMiriaFontFamily.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MiriaColors.Card)
            .padding(horizontal = 24.dp)
    ) {
        Spacer(Modifier.height(statusTop + 16.dp))
        io.github.mistyrinka.miria.ui.components.MiriaBackButton(onClick = onBack)
        Spacer(Modifier.height(18.dp))
        Text(
            text = stringResource(R.string.perm_manage),
            fontFamily = fontFamily,
            fontSize = 24.sp,
            fontWeight = miriaWeight(FontWeight.SemiBold),
            letterSpacing = (-0.5f).sp,
            color = MiriaColors.BodyDark
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.perm_subtitle),
            fontFamily = fontFamily,
            fontSize = 14.5.sp,
            fontWeight = miriaWeight(FontWeight.Medium),
            color = MiriaColors.SecondaryText
        )
        Spacer(Modifier.height(20.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            PermissionsReviewContent(status = status, onGrant = onGrant)
        }
        val optionalPending = status.notifications == PermissionGrantState.NOT_GRANTED ||
            status.microphone == PermissionGrantState.NOT_GRANTED ||
            status.location == PermissionGrantState.NOT_GRANTED
        if (optionalPending) {
            MiriaSoftButton(
                text = stringResource(R.string.perm_grant_all),
                onClick = onGrantAll,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = navBottom + 20.dp)
            )
        } else {
            Text(
                text = stringResource(R.string.perm_all_ready),
                fontFamily = fontFamily,
                fontSize = 14.sp,
                fontWeight = miriaWeight(FontWeight.Medium),
                color = MiriaColors.SecondaryText,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(bottom = navBottom + 28.dp)
            )
        }
    }
}
