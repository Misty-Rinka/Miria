package io.github.mistyrinka.miria.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mistyrinka.miria.core.designsystem.R
import io.github.mistyrinka.miria.core.model.CapturedNotification
import io.github.mistyrinka.miria.core.model.NotificationCategory
import io.github.mistyrinka.miria.core.model.NotificationSettings
import io.github.mistyrinka.miria.ui.components.MiriaBackButton
import io.github.mistyrinka.miria.ui.theme.LocalMiriaDark
import io.github.mistyrinka.miria.ui.theme.LocalMiriaFontFamily
import io.github.mistyrinka.miria.ui.theme.MiriaColors
import io.github.mistyrinka.miria.ui.theme.miriaWeight
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class NotificationAppCandidate(
    val packageName: String,
    val label: String,
    val category: NotificationCategory
)

val DEFAULT_SUGGESTED_NOTIFICATION_APPS = listOf(
    NotificationAppCandidate("jp.naver.line.android", "LINE", NotificationCategory.MESSAGING),
    NotificationAppCandidate("com.whatsapp", "WhatsApp", NotificationCategory.MESSAGING),
    NotificationAppCandidate("org.telegram.messenger", "Telegram", NotificationCategory.MESSAGING),
    NotificationAppCandidate("com.google.android.gm", "Gmail", NotificationCategory.EMAIL),
    NotificationAppCandidate("com.microsoft.office.outlook", "Outlook", NotificationCategory.EMAIL),
    NotificationAppCandidate("com.shopee.tw", "Shopee", NotificationCategory.DELIVERY),
    NotificationAppCandidate("com.ubercab.eats", "Uber Eats", NotificationCategory.DELIVERY)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NotificationSettingsScreen(
    listenerEnabled: Boolean,
    settings: NotificationSettings,
    availableApps: List<NotificationAppCandidate>,
    recentNotifications: List<CapturedNotification>,
    onOpenListenerSettings: () -> Unit,
    onTogglePackage: (String, Boolean) -> Unit,
    onRetentionChange: (Int) -> Unit,
    onClearAll: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dark = LocalMiriaDark.current
    val font = LocalMiriaFontFamily.current
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bg = if (dark) Color(0xFF10131B) else Color(0xFFF7F8FC)
    val cardBg = if (dark) Color(0xFF191D28) else Color.White
    val cardBorder = if (dark) Color(0xFF282E3F) else Color(0xFFE6EAF2)
    val accent = if (dark) Color(0xFF9EB4FF) else Color(0xFF4F6BFF)
    val fmt = DateTimeFormatter.ofPattern("MM/dd HH:mm")

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(bg),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = statusTop + 12.dp,
            bottom = navBottom + 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            MiriaBackButton(onClick = onBack)
            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.notif_settings_title),
                fontFamily = font,
                fontSize = 28.sp,
                fontWeight = miriaWeight(FontWeight.SemiBold),
                color = MiriaColors.BodyDark
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.notif_settings_subtitle),
                fontFamily = font,
                fontSize = 13.5.sp,
                color = MiriaColors.SecondaryText
            )
        }

        // Access card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(cardBg)
                    .border(1.dp, cardBorder, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.perm_notif_listener_name),
                        fontFamily = font,
                        fontSize = 15.5.sp,
                        fontWeight = miriaWeight(FontWeight.SemiBold),
                        color = MiriaColors.BodyDark
                    )
                    Text(
                        text = stringResource(if (listenerEnabled) R.string.perm_status_granted else R.string.perm_status_not_granted),
                        fontFamily = font,
                        fontSize = 12.sp,
                        fontWeight = miriaWeight(FontWeight.SemiBold),
                        color = if (listenerEnabled) accent else MiriaColors.SecondaryText
                    )
                }
                Text(
                    text = stringResource(R.string.notif_privacy_note),
                    fontFamily = font,
                    fontSize = 12.5.sp,
                    color = MiriaColors.SecondaryText
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = if (dark) 0.22f else 0.14f))
                        .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenListenerSettings)
                        .padding(horizontal = 14.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = stringResource(R.string.notif_open_access_settings),
                        fontFamily = font,
                        fontSize = 13.sp,
                        fontWeight = miriaWeight(FontWeight.SemiBold),
                        color = if (dark) Color.White else accent
                    )
                }
            }
        }

        // Retention selector
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(cardBg)
                    .border(1.dp, cardBorder, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.notif_retention_title),
                    fontFamily = font,
                    fontSize = 15.sp,
                    fontWeight = miriaWeight(FontWeight.SemiBold),
                    color = MiriaColors.BodyDark
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        1 to stringResource(R.string.notif_retention_1d),
                        3 to stringResource(R.string.notif_retention_3d),
                        7 to stringResource(R.string.notif_retention_7d)
                    ).forEach { (days, label) ->
                        val selected = settings.retentionDays == days
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (selected) accent.copy(alpha = if (dark) 0.22f else 0.14f) else Color.Transparent)
                                .border(1.dp, if (selected) accent.copy(alpha = 0.6f) else cardBorder, RoundedCornerShape(999.dp))
                                .clickable { onRetentionChange(days) }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = label,
                                fontFamily = font,
                                fontSize = 12.5.sp,
                                fontWeight = miriaWeight(if (selected) FontWeight.SemiBold else FontWeight.Normal),
                                color = if (selected) (if (dark) Color.White else accent) else MiriaColors.SecondaryText
                            )
                        }
                    }
                }
            }
        }

        // Per-app allowlist
        item {
            Text(
                text = stringResource(R.string.notif_allowlist_title),
                fontFamily = font,
                fontSize = 13.sp,
                fontWeight = miriaWeight(FontWeight.SemiBold),
                color = MiriaColors.SecondaryText,
                modifier = Modifier.padding(start = 2.dp)
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.notif_allowlist_desc),
                fontFamily = font,
                fontSize = 12.sp,
                color = MiriaColors.SecondaryText,
                modifier = Modifier.padding(start = 2.dp)
            )
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(cardBg)
                    .border(1.dp, cardBorder, RoundedCornerShape(18.dp))
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                availableApps.forEachIndexed { idx, app ->
                    if (idx > 0) HorizontalDivider(color = cardBorder)
                    val checked = app.packageName in settings.allowedPackages
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.label,
                                fontFamily = font,
                                fontSize = 14.5.sp,
                                fontWeight = miriaWeight(FontWeight.Medium),
                                color = MiriaColors.BodyDark
                            )
                            Text(
                                text = categoryLabel(app.category),
                                fontFamily = font,
                                fontSize = 12.sp,
                                color = MiriaColors.SecondaryText
                            )
                        }
                        Switch(
                            checked = checked,
                            onCheckedChange = { onTogglePackage(app.packageName, it) }
                        )
                    }
                }
            }
        }

        // Recent captured notifications + Clear all
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.notif_recent_title),
                    fontFamily = font,
                    fontSize = 13.sp,
                    fontWeight = miriaWeight(FontWeight.SemiBold),
                    color = MiriaColors.SecondaryText
                )
                if (recentNotifications.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.notif_clear_all),
                        fontFamily = font,
                        fontSize = 12.5.sp,
                        fontWeight = miriaWeight(FontWeight.SemiBold),
                        color = accent,
                        modifier = Modifier.clickable(onClick = onClearAll)
                    )
                }
            }
        }

        if (recentNotifications.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.notif_recent_empty),
                    fontFamily = font,
                    fontSize = 13.sp,
                    color = MiriaColors.SecondaryText,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
        } else {
            items(recentNotifications.take(15), key = { it.id }) { item ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(cardBg)
                        .border(1.dp, cardBorder, RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = item.appLabel,
                            fontFamily = font,
                            fontSize = 12.sp,
                            fontWeight = miriaWeight(FontWeight.SemiBold),
                            color = accent
                        )
                        Text(
                            text = Instant.ofEpochMilli(item.postedAtMs).atZone(ZoneId.systemDefault()).format(fmt),
                            fontFamily = font,
                            fontSize = 11.5.sp,
                            color = MiriaColors.SecondaryText
                        )
                    }
                    if (item.title.isNotBlank()) {
                        Text(
                            text = item.title,
                            fontFamily = font,
                            fontSize = 14.sp,
                            fontWeight = miriaWeight(FontWeight.Medium),
                            color = MiriaColors.BodyDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun categoryLabel(category: NotificationCategory): String = stringResource(
    when (category) {
        NotificationCategory.MESSAGING -> R.string.notif_cat_messaging
        NotificationCategory.EMAIL -> R.string.notif_cat_email
        NotificationCategory.DELIVERY -> R.string.notif_cat_delivery
        NotificationCategory.OTHER -> R.string.notif_cat_other
    }
)
